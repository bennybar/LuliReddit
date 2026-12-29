package com.bennybar.luli_for_reddit.data

import com.bennybar.luli_for_reddit.model.flairOf
import com.bennybar.luli_for_reddit.model.UserFlairSelector
import com.bennybar.luli_for_reddit.model.UserFlairChoice
import android.net.Uri
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.bool
import com.bennybar.luli_for_reddit.core.double
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.isTrue
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import com.bennybar.luli_for_reddit.core.net.RedditClient
import com.bennybar.luli_for_reddit.core.net.await
import com.bennybar.luli_for_reddit.core.net.uploadToCatbox
import com.bennybar.luli_for_reddit.core.obj
import com.bennybar.luli_for_reddit.core.redditPostRoute
import com.bennybar.luli_for_reddit.core.resolveShareLink
import com.bennybar.luli_for_reddit.core.str
import com.bennybar.luli_for_reddit.core.int
import com.bennybar.luli_for_reddit.feature.post.CommentTree
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.Flair
import com.bennybar.luli_for_reddit.model.InboxItem
import com.bennybar.luli_for_reddit.model.Listing
import com.bennybar.luli_for_reddit.model.Multireddit
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.RedditUser
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.model.SubredditIcons
import com.bennybar.luli_for_reddit.model.SubredditRule
import com.bennybar.luli_for_reddit.model.reportParams
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** A thread: the post, its comment tree and the mods' suggested sort (e.g. "qa"). */
data class Thread(val post: Post, val comments: List<Comment>, val suggestedSort: String?)

/** The most comments one "more replies" request asks for. */
private const val MORE_LIMIT = 500

/** How many hidden comments one tap fetches one by one, when a page doesn't reach them. */
private const val MORE_BATCH = 10

/** Reddit refuses the website sign-in a media upload (see [RedditRepository.uploadMediaAsset]). */
const val WEB_UPLOAD_REFUSED = "Reddit doesn't take photo or video uploads with the website sign-in. Post a link to the file instead, or sign in with an API key."

private const val POPULAR_SUBS_KEY = "popularCommunities"
private const val POPULAR_SUBS_AT_KEY = "popularCommunitiesAt"
private val POPULAR_SUBS_FIELDS = setOf(
    "display_name", "display_name_prefixed", "title", "subscribers", "community_icon", "icon_img",
    "banner_background_image", "banner_img", "over18",
)

/** An uploaded media asset: its public S3 url and Reddit asset id (= media_id). */
data class MediaAsset(val url: String, val assetId: String)

/** A suspended account's end of suspension, in epoch seconds (null: permanent), #500. */
data class Suspension(val endsAtSeconds: Double?)

/**
 * Every Reddit endpoint the app uses. Parsing mirrors the Flutter build
 * one-to-one; JSON work happens off the main thread.
 */
class RedditRepository(val client: RedditClient) {

    // Short-lived cache of the subscription list — it's expensive (up to 5
    // sequential paged requests) and hit on every For You build. Config is
    // pushed in from settings.
    @Volatile private var subsCache: List<Subreddit>? = null
    @Volatile private var subsCacheAt: Long = 0
    @Volatile var subsCacheEnabled: Boolean = true
    @Volatile var subsCacheTtlMillis: Long = 10 * 60_000L

    // The raw JSON of recently parsed posts (bounded), so a ranked For You
    // page or an offline thread can be saved and painted instantly next time.
    private val rawPosts = object : LinkedHashMap<String, JsonElement>(256, 0.75f, false) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, JsonElement>?) = size > 800
    }

    fun rawPost(id: String): JsonElement? = synchronized(rawPosts) { rawPosts[id] }

    // Crossposts whose listing left out the original (Post.missingCrosspostParent),
    // rebuilt around it once it's fetched, by post id. Cards and the thread
    // header read this, so the post fills in where it's shown and the list
    // itself never moves.
    private val crosspostsFlow = MutableStateFlow<Map<String, Post>>(emptyMap())
    val crossposts: StateFlow<Map<String, Post>> = crosspostsFlow

    // The originals' raw JSON by fullname, so a reloaded page rebuilds its
    // crossposts at once. Null: asked for (in flight, or Reddit didn't return it).
    private val crosspostParents = HashMap<String, JsonElement?>()
    // Share links (Post.shareLink) by URL, resolved to the fullname of the post
    // they redirect to, so a reloaded page needn't resolve them again. Null: in
    // flight; "": not a post, or it couldn't be resolved (not tried again).
    private val shareLinkTargets = HashMap<String, String?>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Rebuilds [children] (crossposts missing their original, with their raw
     * JSON) as if `crosspost_parent_list` had been there: at once from the
     * originals already known, the rest after one request for all of them.
     * A share-link post becomes a crosspost of the post its link resolves to.
     * Failures are silent: the card keeps its in-app link to the original.
     */
    private fun fillCrossposts(children: List<Pair<Post, JsonElement>>) {
        if (children.isEmpty()) return
        fun parentOf(post: Post): String? =
            post.crosspostParent ?: synchronized(shareLinkTargets) { shareLinkTargets[post.url] }?.ifEmpty { null }
        fun rebuild() {
            val merged = children.mapNotNull { (post, raw) ->
                val fullname = parentOf(post) ?: return@mapNotNull null
                val parent = synchronized(crosspostParents) { crosspostParents[fullname] } ?: return@mapNotNull null
                post.id to Post.withCrosspostParent(raw, parent, fullname)
            }
            if (merged.isEmpty()) return
            // Kept for a For You page or an offline thread saved from here.
            synchronized(rawPosts) { for ((id, raw) in merged) if (id in rawPosts) rawPosts[id] = raw }
            val posts = merged.map { (id, raw) -> id to Post.fromData(raw) }
            crosspostsFlow.update { it + posts }
        }
        rebuild()
        val unresolved = synchronized(shareLinkTargets) {
            children.filter { it.first.shareLink }.map { it.first.url }.distinct().filter { it !in shareLinkTargets }
                .onEach { shareLinkTargets[it] = null }
        }
        fun wanted() = synchronized(crosspostParents) {
            children.mapNotNull { parentOf(it.first) }.distinct().filter { it !in crosspostParents }.take(100)
                .onEach { crosspostParents[it] = null }
        }
        val known = wanted()
        if (unresolved.isEmpty() && known.isEmpty()) return
        scope.launch {
            if (unresolved.isNotEmpty()) {
                // Each is a redirect on www.reddit.com (no sign-in); a few at a time.
                val gate = Semaphore(4)
                val targets = unresolved.map { url ->
                    async { url to gate.withPermit { resolveShareLink(Uri.parse(url))?.let { redditPostRoute(it.toString()) } } }
                }.awaitAll()
                synchronized(shareLinkTargets) { for ((url, route) in targets) shareLinkTargets[url] = route?.let { "t3_${it.postId}" } ?: "" }
            }
            // The originals the share links resolved to join the same request.
            val ids = known + wanted()
            if (ids.isEmpty()) return@launch
            try {
                // Reddit's /by_id (or PostsByIds) takes them all in one go.
                val parents = getPostsByIds(ids)
                synchronized(crosspostParents) {
                    for (p in parents) rawPost(p.id)?.let { crosspostParents[p.fullname] = it }
                }
                rebuild()
            } catch (_: Exception) {
                // Asked again with the next page that has them.
                synchronized(crosspostParents) { ids.forEach { crosspostParents.remove(it) } }
            }
        }
    }

    fun parsePostListing(json: JsonElement, fromCache: Boolean = false): Listing<Post> {
        val data = json["data"]
        val posts = mutableListOf<Post>()
        val crossposts = mutableListOf<Pair<Post, JsonElement>>()
        for (c in data["children"].arr() ?: emptyList()) {
            if (c["kind"].str() != "t3") continue
            val raw = c["data"] ?: continue
            val post = Post.fromData(raw)
            posts.add(post)
            if (post.missingCrosspostParent) crossposts.add(post to raw)
            synchronized(rawPosts) {
                rawPosts.remove(post.id)
                rawPosts[post.id] = raw
            }
        }
        fillCrossposts(crossposts)
        return Listing(posts, data["after"].str(), fromCache)
    }

    private suspend fun <T> parse(block: () -> T): T = withContext(Dispatchers.Default) { block() }

    /** Posts by fullname (t3_…), in the order given (Reddit reorders and drops removed ones). */
    suspend fun getPostsByIds(fullnames: List<String>): List<Post> {
        if (fullnames.isEmpty()) return emptyList()
        if (client.isWebMode()) {
            // /by_id.json is refused for the website sign-in (Reddit Home, Blend).
            val data = client.gql("PostsByIds", GQL_POSTS_BY_IDS, postsByIdsVariables(fullnames))
            val byId = parse {
                (data["postsInfoByIds"].arr() ?: emptyList()).filter(::gqlIsPost).associate { n ->
                    val raw = gqlPostData(n.obj()!!)
                    val post = Post.fromData(raw)
                    // Kept like a listing's, e.g. for a Home page saved for offline.
                    synchronized(rawPosts) {
                        rawPosts.remove(post.id)
                        rawPosts[post.id] = raw
                    }
                    "t3_${post.id}" to post
                }
            }
            return fullnames.mapNotNull { byId[it] }
        }
        val json = client.get("/by_id/${fullnames.joinToString(",")}", mapOf("limit" to fullnames.size, "sr_detail" to true))
        val byId = parse { parsePostListing(json).items.associateBy { "t3_${it.id}" } }
        return fullnames.mapNotNull { byId[it] }
    }

    private fun postsQuery(sort: PostSort, time: TopTime, after: String?, limit: Int, srDetail: Boolean = true): Map<String, Any?> =
        // sr_detail: each post carries its subreddit's icon for the card. About half a listing's
        // size: left out where every post is from the one community (its icon is remembered).
        linkedMapOf<String, Any?>("limit" to limit).apply {
            if (srDetail) put("sr_detail", true)
            if (after != null) put("after", after)
            if (sort.needsTime) put("t", time.param)
        }

    /** Frontpage (subreddit == null) or a specific subreddit's posts. */
    suspend fun getPosts(
        subreddit: String? = null,
        sort: PostSort = PostSort.BEST,
        time: TopTime = TopTime.DAY,
        after: String? = null,
        limit: Int = 25,
    ): Listing<Post> {
        val base = if (subreddit == null) "" else "/r/$subreddit"
        return orGql("feed", {
            val res = client.getResult("$base/${sort.path}", postsQuery(sort, time, after, limit, srDetail = !isOneCommunity(subreddit)))
            parse { parsePostListing(res.json, res.fromCache) }
        }) {
            // Reddit's app loads a feed page as post ids, then the posts by id
            // (its page sizes: 6 first, then 24).
            var cursor = after
            // The website's Home feed under Best mixes in recommended posts from communities
            // you haven't joined; Best keeps to the ones you have, as with the API (#499).
            // Unknown subscriptions keep the feed as it comes.
            val joined = if (subreddit == null && sort == PostSort.BEST) {
                runCatching { getSubscribedSubreddits() }.getOrNull()?.map { it.name.lowercase() }?.toSet()?.takeIf { it.isNotEmpty() }
            } else null
            // The recommended ones are dropped by the community named in the feed, before their posts
            // are asked for, and pages are gathered until there's a screenful (#531): a page of 6
            // or 24 mostly recommended left a post or two, two requests each time. Not for long:
            // a slow connection shows the few it has.
            val started = System.currentTimeMillis()
            var ids = emptyList<String>()
            // PostsByIds drops removed posts, so a page can come back empty
            // while the feed goes on: skip ahead a few pages, not end it there.
            for (i in 0 until 5) {
                val (operation, hash, vars) = gqlFeedQuery(subreddit, sort, time, cursor) ?: throw RedditApiException(403)
                val page = gqlFeedPosts(client.gql(operation, hash, vars))
                ids = ids + page.filter { (_, community) -> joined == null || community == null || community in joined }.map { it.first }
                cursor = page.lastOrNull()?.first
                if (joined != null && cursor != null && i < 4 && ids.size < 10 &&
                    (ids.isEmpty() || System.currentTimeMillis() - started < 3_000)
                ) continue
                val posts = getPostsByIds(ids.distinct()).let { all -> if (joined == null) all else all.filter { it.subreddit.lowercase() in joined } }
                if (posts.isNotEmpty() || cursor == null) return@orGql Listing(posts, cursor)
                ids = emptyList()
            }
            Listing(emptyList(), null)
        }
    }

    /** One community's own listing (not the frontpage, r/a+b, r/popular or r/all): its posts share one icon. */
    private fun isOneCommunity(subreddit: String?): Boolean =
        subreddit != null && '+' !in subreddit && subreddit.lowercase() !in setOf("popular", "all", "friends", "mod")

    /** The last cached first page for exactly this feed, or null (to paint instantly). */
    suspend fun cachedPosts(
        subreddit: String? = null,
        sort: PostSort = PostSort.BEST,
        time: TopTime = TopTime.DAY,
        limit: Int = 25,
        maxAgeMillis: Long? = null,
    ): Listing<Post>? {
        val base = if (subreddit == null) "" else "/r/$subreddit"
        val json = client.cached("$base/${sort.path}", postsQuery(sort, time, null, limit, srDetail = !isOneCommunity(subreddit)), maxAgeMillis) ?: return null
        val listing = parse { parsePostListing(json, fromCache = true) }
        return listing.takeIf { it.items.isNotEmpty() }
    }

    suspend fun getComments(
        subreddit: String,
        postId: String,
        sort: String = "confidence",
        focusCommentId: String? = null,
        limit: Int = 100,
    ): Thread {
        val raw = getCommentsRaw(subreddit, postId, sort, focusCommentId, limit)
        return parse { parseThread(raw) }
    }

    /** The raw comments response — kept as-is for offline reading. */
    suspend fun getCommentsRaw(
        subreddit: String,
        postId: String,
        sort: String = "confidence",
        focusCommentId: String? = null,
        limit: Int = 100,
    ): JsonElement {
        // `_` (or empty) means the subreddit is unknown (e.g. a redd.it link).
        val unknown = subreddit.isEmpty() || subreddit == "_"
        val path = if (unknown) "/comments/$postId" else "/r/$subreddit/comments/$postId"
        val query = linkedMapOf<String, Any?>("sort" to sort, "limit" to limit)
        // Focus on a single comment (permalink / inbox reply): Reddit returns
        // that comment's thread with a few parents for context.
        if (focusCommentId != null) {
            query["comment"] = focusCommentId
            query["context"] = 3
        }
        return orGql("thread", { client.get(path, query) }) {
            // Reddit's app loads the post by id and its comments side by side.
            coroutineScope {
                val post = async { client.gql("PostsByIds", GQL_POSTS_BY_IDS, postsByIdsVariables(listOf("t3_$postId"))) }
                val forest = async {
                    client.gql("PostComments", GQL_POST_COMMENTS, postCommentsVariables("t3_$postId", sort, focusCommentId, null))
                }
                val p = post.await()["postsInfoByIds"][0].obj()?.takeIf(::gqlIsPost) ?: throw Exception("This post isn't available")
                val trees = forest.await()["postInfoById"]["commentForest"]["trees"].arr() ?: emptyList()
                parse { gqlThreadData(gqlPostData(p), trees) }
            }
        }
    }

    /** Parses a comments response (live or saved offline). */
    fun parseThread(body: JsonElement): Thread {
        val postData = body[0]["data"]["children"][0]["data"]
        val post = Post.fromData(postData!!)
        if (post.missingCrosspostParent) fillCrossposts(listOf(post to postData))
        val suggested = postData["suggested_sort"].str()
        val comments = (body[1]["data"]["children"].arr() ?: emptyList())
            .filter { it.obj() != null }
            .map { Comment.fromChild(it, 0) }
        return Thread(post, comments, suggested?.ifEmpty { null })
    }

    /** Expands a "load more comments" node (flat list, rendered at [depth]). */
    suspend fun getMoreComments(
        linkFullname: String,
        moreNode: Comment,
        sort: String = "confidence",
    ): List<Comment> {
        val childrenIds = moreNode.moreChildren
        val depth = moreNode.depth
        // A "more" row from the GraphQL fallback: continue it by its cursor.
        childrenIds.singleOrNull()?.takeIf { it.startsWith(GQL_MORE) }?.let { more ->
            val (parent, cursor) = more.removePrefix(GQL_MORE).split(' ', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            val data = client.gql("PostComments", GQL_POST_COMMENTS, postCommentsVariables(linkFullname, sort, null, cursor))
            val trees = data["postInfoById"]["commentForest"]["trees"].arr() ?: emptyList()
            return parse { gqlCommentThings(trees, linkFullname, moreParent = parent).map { Comment.fromChild(it, depth) } }
        }
        // Reddit answers /api/morechildren with a 403 since late October 2026
        // (#59), so the hidden replies come from the thread itself.
        val postId = linkFullname.removePrefix("t3_")
        suspend fun fetch(focus: String?): List<Comment> {
            val raw = getCommentsRaw("", postId, sort, focus, MORE_LIMIT)
            return parse { CommentTree.flatten(parseThread(raw).comments, emptySet()) }
        }
        val parent = moreNode.parentId
        val page = if (parent.startsWith("t1_")) {
            val all = fetch(parent.removePrefix("t1_"))
            CommentTree.flatten(all.find { it.fullname == parent }?.replies ?: emptyList(), emptySet())
        } else {
            fetch(null)
        }
        // Not the row itself coming back: a "more" row takes its first child's id.
        if (page.any { !it.isMore && it.id in childrenIds }) return page
        // Past what one page holds (a huge thread): fetch some of the hidden
        // comments one by one, and leave the rest on the row.
        val batch = childrenIds.take(MORE_BATCH).flatMap { id ->
            val all = fetch(id)
            CommentTree.flatten(listOfNotNull(all.find { it.id == id }), emptySet())
        }
        val rest = childrenIds.drop(MORE_BATCH)
        if (rest.isEmpty()) return batch
        return batch + moreNode.copy(moreChildren = rest, moreCount = (moreNode.moreCount - MORE_BATCH).coerceAtLeast(rest.size))
    }

    suspend fun getSubredditAbout(name: String): Subreddit =
        // Its icon is remembered for the cards: its own listing comes without it.
        Subreddit.fromData(client.get("/r/$name/about")["data"]!!).also { SubredditIcons.remember(it.name, it.iconUrl, overwrite = false) }

    /**
     * Explore's "Popular communities": Reddit's list of them, loaded at most once a day
     * and kept in prefs (it changes slowly; Reddit usage stays light). A failed load keeps
     * the last list. Only the fields the cards show are stored.
     */
    suspend fun getPopularSubreddits(): List<Subreddit> {
        val prefs = app.prefs
        val cached = prefs.getString(POPULAR_SUBS_KEY)?.let { runCatching { kotlinx.serialization.json.Json.parseToJsonElement(it).arr() }.getOrNull() }
        val fresh = System.currentTimeMillis() - (prefs.getLong(POPULAR_SUBS_AT_KEY) ?: 0) < 24 * 3600_000L
        if (cached != null && fresh) return cached.map(Subreddit::fromData)
        val loaded = try {
            val json = client.get("/subreddits/popular", linkedMapOf("limit" to 25))
            (json["data"]["children"].arr() ?: emptyList()).mapNotNull { c ->
                c["data"].obj()?.let { d -> kotlinx.serialization.json.JsonObject(d.filterKeys { it in POPULAR_SUBS_FIELDS }) }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return cached?.map(Subreddit::fromData).orEmpty()
        }
        prefs.setString(POPULAR_SUBS_KEY, JsonArray(loaded).toString())
        prefs.setLong(POPULAR_SUBS_AT_KEY, System.currentTimeMillis())
        return loaded.map(Subreddit::fromData)
    }

    /** Subreddit rules as (title, description) pairs. */
    suspend fun getSubredditRules(name: String): List<Pair<String, String>> =
        (client.get("/r/$name/about/rules")["rules"].arr() ?: emptyList()).mapNotNull { r ->
            r.obj() ?: return@mapNotNull null
            (r["short_name"].str() ?: "").trim() to (r["description"].str() ?: "").trim()
        }

    suspend fun getUserAbout(username: String): RedditUser =
        RedditUser.fromData(client.get("/user/$username/about")["data"]!!)

    /** [where] ∈ submitted | upvoted | downvoted | hidden (post listings); [sort] (and [time] for Top) only for submitted. */
    suspend fun getUserPosts(
        username: String,
        where: String = "submitted",
        after: String? = null,
        limit: Int = 25,
        sort: PostSort? = null,
        time: TopTime? = null,
    ): Listing<Post> {
        val json = client.get(
            "/user/$username/$where",
            linkedMapOf<String, Any?>("limit" to limit, "after" to after, "sr_detail" to true, "sort" to sort?.path, "t" to time?.param),
        )
        return parse { parsePostListing(json) }
    }

    suspend fun getUserComments(username: String, after: String? = null, sort: PostSort? = null, time: TopTime? = null): Listing<Comment> {
        val json = client.get(
            "/user/$username/comments",
            linkedMapOf<String, Any?>("limit" to 25, "after" to after, "sort" to sort?.path, "t" to time?.param),
        )
        return parse {
            val data = json["data"]
            Listing(
                (data["children"].arr() ?: emptyList()).filter { it["kind"].str() == "t1" }.map { Comment.fromChild(it, 0) },
                data["after"].str(),
            )
        }
    }

    /** Saved items are mixed posts (t3) and comments (t1), in original order. */
    suspend fun getUserSaved(username: String, after: String? = null, limit: Int = 25): Listing<Any> {
        val json = client.get("/user/$username/saved", linkedMapOf<String, Any?>("limit" to limit, "after" to after, "sr_detail" to true))
        return parse {
            val data = json["data"]
            val crossposts = mutableListOf<Pair<Post, JsonElement>>()
            Listing(
                (data["children"].arr() ?: emptyList()).mapNotNull { c ->
                    when (c["kind"].str()) {
                        "t3" -> c["data"]?.let { raw -> Post.fromData(raw).also { if (it.missingCrosspostParent) crossposts.add(it to raw) } }
                        "t1" -> Comment.fromChild(c, 0)
                        else -> null
                    }
                },
                data["after"].str(),
            ).also { fillCrossposts(crossposts) }
        }
    }

    suspend fun searchPosts(
        query: String,
        subreddit: String? = null,
        after: String? = null,
        sort: String = "relevance",
        time: String = "all",
    ): Listing<Post> {
        if (client.isWebMode()) {
            // The posts come from the results themselves: /by_id.json is refused too.
            val (nodes, next) = gqlSearch(
                client.gql("SearchPosts", GQL_SEARCH_POSTS, searchPostsVariables(query, subreddit, after, sort, time)),
                "posts",
            )
            return parse { Listing(nodes.map { Post.fromData(gqlPostData(it)) }, next) }
        }
        val base = if (subreddit == null) "/search" else "/r/$subreddit/search"
        val q = linkedMapOf<String, Any?>("q" to query, "type" to "link", "sort" to sort, "t" to time, "limit" to 25, "sr_detail" to true)
        if (subreddit != null) q["restrict_sr"] = true
        if (after != null) q["after"] = after
        val json = client.get(base, q)
        return parse { parsePostListing(json) }
    }

    suspend fun searchSubreddits(query: String): List<Subreddit> {
        if (client.isWebMode()) {
            val vars = buildJsonObject {
                put("query", query.trim().replace(Regex("^/?r/", RegexOption.IGNORE_CASE), ""))
                put("productSurface", "android")
                put("first", 25)
            }
            val (nodes, _) = gqlSearch(client.gql("CommunityPickerSearchPaginated", GQL_SEARCH_COMMUNITIES, vars), "communities")
            return nodes.filter { it["__typename"].str() == "Subreddit" && it["name"].str() != null }
                .map { Subreddit.fromData(gqlSubredditData(it)) }
                .distinctBy { it.name } // the list's keys: one twice crashes it
        }
        val json = client.get("/subreddits/search", linkedMapOf("q" to query, "limit" to 25))
        return (json["data"]["children"].arr() ?: emptyList()).mapNotNull { it["data"]?.let(Subreddit::fromData) }.distinctBy { it.name }
    }

    /**
     * Communities named like [query], for suggestions while typing (#190). The website
     * sign-in has no autocomplete (404): it uses the community picker's search, as Reddit's app.
     */
    suspend fun subredditSuggestions(query: String): List<Subreddit> {
        val q = query.trim().removePrefix("r/")
        val found = if (client.isWebMode()) {
            searchSubreddits(q)
        } else {
            val json = client.get(
                "/api/subreddit_autocomplete_v2",
                linkedMapOf("query" to q, "limit" to 10, "include_over_18" to false, "include_profiles" to false, "typeahead_active" to true),
            )
            (json["data"]["children"].arr() ?: emptyList()).mapNotNull { c ->
                c["data"]?.takeIf { c["kind"].str() == "t5" }?.let(Subreddit::fromData)
            }
        }
        // No NSFW ones while typing (a full search still finds them). Names starting with
        // what's typed first, then the biggest.
        return found.filter { !it.over18 }.distinctBy { it.name }
            .sortedWith(compareBy<Subreddit> { !it.name.startsWith(q, ignoreCase = true) }.thenByDescending { it.subscribers })
            .take(6)
    }

    suspend fun searchUsers(query: String): List<RedditUser> {
        if (client.isWebMode()) {
            val vars = buildJsonObject {
                put("query", query)
                put("productSurface", "android")
                put("pageSize", 25)
            }
            val (nodes, _) = gqlSearch(client.gql("SearchPeople", GQL_SEARCH_PEOPLE, vars), "authors")
            return nodes.filter { it["__typename"].str() == "Redditor" && it["name"].str() != null }
                .map { RedditUser.fromData(gqlUserData(it)) }
                .distinctBy { it.name }
        }
        val json = client.get("/search", linkedMapOf("q" to query, "type" to "user", "limit" to 25))
        return (json["data"]["children"].arr() ?: emptyList()).mapNotNull { it["data"]?.let(RedditUser::fromData) }.distinctBy { it.name }
    }

    /** Drops the in-memory subscription cache (e.g. on account switch). */
    fun clearSubsCache() {
        subsCache = null
        subsLoading = null // one in flight was for before
        subsCacheAt = 0
        subsGeneration++
    }

    // Bumped by clearSubsCache: a load that started before it is the account before's.
    @Volatile private var subsGeneration = 0

    /** The subscriptions loaded last (Explore loads them), without asking Reddit; null before. */
    val loadedSubscriptions: List<Subreddit>? get() = subsCache

    /** Subscriptions: favourites first, then alphabetical. */
    suspend fun getSubscribedSubreddits(force: Boolean = false): List<Subreddit> {
        val cached = subsCache
        if (!force && subsCacheEnabled && cached != null &&
            System.currentTimeMillis() - subsCacheAt < subsCacheTtlMillis
        ) return cached
        // One request at a time: For You and the Posts tab both ask at a cold start. A forced
        // reload starts its own.
        if (!force) subsLoading?.takeIf { it.isActive }?.let { return it.await() }
        val loading = scope.async { loadSubscriptions() }
        if (!force) subsLoading = loading
        return loading.await()
    }

    private var subsLoading: kotlinx.coroutines.Deferred<List<Subreddit>>? = null

    private suspend fun loadSubscriptions(): List<Subreddit> {
        val generation = subsGeneration
        val result = mutableListOf<Subreddit>()
        var after: String? = null
        // Reddit caps at 100/page; loop a few pages for heavy subscribers.
        for (i in 0 until 5) {
            val json = client.get("/subreddits/mine/subscriber", linkedMapOf<String, Any?>("limit" to 100, "after" to after))
            val data = json["data"]
            for (c in data["children"].arr() ?: emptyList()) c["data"]?.let { result.add(Subreddit.fromData(it)) }
            after = data["after"].str() ?: break
        }
        // Icons for Reddit Home cards of communities no post has shown yet, as the website
        // sign-in's posts give them (without the query); a post's own URL wins.
        val web = client.isWebMode()
        for (s in result) SubredditIcons.remember(s.name, if (web) s.iconUrl?.substringBefore("?") else s.iconUrl, overwrite = false)
        result.sortWith(compareBy<Subreddit> { !it.userHasFavorited }.thenBy { it.name.lowercase() })
        if (generation == subsGeneration) {
            subsCache = result
            subsCacheAt = System.currentTimeMillis()
        }
        return result
    }

    suspend fun setSubredditFavorite(subredditName: String, favorite: Boolean) {
        client.post("/api/favorite", mapOf("sr_name" to subredditName, "make_favorite" to "$favorite"))
        subsCache = null // favourite flag changed
        subsLoading = null
    }

    // --- Moderation (requires mod permission on the thing's subreddit) ---

    suspend fun modApprove(fullname: String) { client.post("/api/approve", mapOf("id" to fullname)) }

    suspend fun modRemove(fullname: String, spam: Boolean = false) {
        client.post("/api/remove", mapOf("id" to fullname, "spam" to "$spam"))
    }

    suspend fun modLock(fullname: String, lock: Boolean) {
        client.post(if (lock) "/api/lock" else "/api/unlock", mapOf("id" to fullname))
    }

    /** how: 'yes' (mod), 'no', or 'admin'. [sticky] pins a top comment. */
    suspend fun modDistinguish(fullname: String, how: String = "yes", sticky: Boolean = false) {
        client.post("/api/distinguish", mapOf("id" to fullname, "how" to how, "sticky" to "$sticky", "api_type" to "json"))
    }

    /** dir: 1 upvote, -1 downvote, 0 clear. */
    suspend fun vote(fullname: String, dir: Int) {
        orGql("vote", { client.post("/api/vote", mapOf("id" to fullname, "dir" to "$dir", "rank" to "10")) }) {
            val post = fullname.startsWith("t3_")
            val state = when (dir) { 1 -> "UP"; -1 -> "DOWN"; else -> "NONE" }
            gqlMutation(
                if (post) "UpdatePostVoteState" else "UpdateCommentVoteState",
                if (post) GQL_POST_VOTE else GQL_COMMENT_VOTE,
                if (post) "updatePostVoteState" else "updateCommentVoteState",
            ) { put(if (post) "postId" else "commentId", fullname); put("voteState", state) }
        }
    }

    /**
     * Website sign-in: [rest], or when Reddit's edge refuses it (403, as it
     * did for search and /by_id) the same thing through GraphQL ([gql]). A
     * 403 with a reason (a private, quarantined or gated subreddit) is
     * Reddit's own answer, not the edge's page.
     */
    /**
     * Users' profile pictures by account id (t2_…), up to 100 a request (#185): lowercased
     * name → picture. On the API host with either sign-in: www answers 404 (#501).
     */
    suspend fun getUserIcons(ids: List<String>): Map<String, String> {
        val json = client.getApi("/api/user_data_by_account_ids", linkedMapOf("ids" to ids.joinToString(",")))
        return parseUserIcons(json)
    }

    // Kinds of request ([orGql]'s kind) whose REST form Reddit refused with the
    // website sign-in: later ones go straight to GraphQL, without first losing a
    // round trip to the same 403 (Countly: about 2,000 a day, most feed pages).
    private val restRefused: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private suspend fun <T> orGql(kind: String, rest: suspend () -> T, gql: suspend () -> T): T {
        if (kind in restRefused && client.isWebMode()) return gql()
        try {
            return rest()
        } catch (e: RedditApiException) {
            if (e.statusCode != 403 || e.reason != null || !client.isWebMode()) throw e
            restRefused += kind
            return gql()
        }
    }

    /** A GraphQL mutation taking `input` (built by [input]), whose result is [field]. */
    private suspend fun gqlMutation(operation: String, hash: String, field: String, input: JsonObjectBuilder.() -> Unit) {
        gqlCheckOk(client.gql(operation, hash, buildJsonObject { putJsonObject("input", input) })[field])
    }

    /**
     * Opts in to a quarantined or gated ([reason]) subreddit so its posts load.
     * Only quarantine has an OAuth API; the website sign-in uses GraphQL,
     * like Reddit's app.
     */
    suspend fun optInSubreddit(name: String, reason: String) {
        if (!client.isWebMode()) {
            client.post("/api/quarantine_option", mapOf("sr_name" to name, "accept" to "true"))
            return
        }
        if (reason == "gated") {
            gqlMutation("UpdateOptInToGatedSubreddit", GQL_OPT_IN_GATED, "optInToGatedSubreddit") { put("subredditName", name) }
        } else {
            val id = client.gql("SubredditInfoByName", GQL_SUBREDDIT_INFO, subredditInfoVariables(name))["subredditInfoByName"]["id"].str()
                ?: throw Exception("r/$name wasn't found")
            gqlMutation("UpdateOptInToQuarantinedSubreddit", GQL_OPT_IN_QUARANTINED, "updateSubredditQuarantineOptInState") {
                put("subredditId", id); put("optInState", "OPTED_IN")
            }
        }
    }

    /** Whether [reason] (a refused subreddit's) is one the user can opt in to here. */
    suspend fun canOptIn(reason: String?): Boolean =
        reason == "quarantined" || (reason == "gated" && client.isWebMode())

    suspend fun setSubscribed(subredditName: String, subscribe: Boolean) {
        client.post("/api/subscribe", mapOf("action" to if (subscribe) "sub" else "unsub", "sr_name" to subredditName))
        subsCache = null // subscription set changed
        subsLoading = null
    }

    suspend fun setSaved(fullname: String, saved: Boolean) {
        orGql("save", { client.post(if (saved) "/api/save" else "/api/unsave", mapOf("id" to fullname)) }) {
            val post = fullname.startsWith("t3_")
            gqlMutation(
                if (post) "UpdatePostSaveState" else "UpdateCommentSaveState",
                if (post) GQL_POST_SAVE else GQL_COMMENT_SAVE,
                if (post) "updatePostSaveState" else "updateCommentSaveState",
            ) { put(if (post) "postId" else "commentId", fullname); put("saveState", if (saved) "SAVED" else "NONE") }
        }
    }

    /** Reddit tells you about new comments on a post you follow (#554). Website sign-in only. */
    suspend fun setPostFollowed(fullname: String, follow: Boolean) =
        gqlCheckOk(client.webGql("UpdatePostFollowState", buildJsonObject { put("postId", fullname); put("followState", if (follow) "FOLLOWED" else "UNFOLLOWED") })["updatePostFollowState"])

    // --- Participate: reply / submit / edit / delete ---

    private fun apiErrors(body: JsonElement?): List<String> =
        (body["json"]["errors"].arr() ?: emptyList()).map { e ->
            val list = e.arr()
            if (list != null && list.size > 1) (list[1] as? JsonPrimitive)?.content ?: list[1].toString() else e.toString()
        }

    private fun throwIfErrors(body: JsonElement?) {
        val first = (body["json"]["errors"].arr() ?: emptyList()).firstOrNull() ?: return
        val list = first.arr()
        // Reddit's [code, message, field]: the code and field let a composer say what to fix.
        if (list != null && list.size > 1) {
            throw RedditFormException(
                code = (list[0] as? JsonPrimitive)?.content ?: "",
                message = (list[1] as? JsonPrimitive)?.content ?: list[1].toString(),
                field = list.getOrNull(2)?.let { (it as? JsonPrimitive)?.content },
            )
        }
        throw Exception(apiErrors(body).first())
    }

    /** Replies to [parentFullname] (t3_ post or t1_ comment); returns the new comment at [depth]. */
    suspend fun reply(parentFullname: String, text: String, richtextJson: String? = null, depth: Int = 0): Comment {
        val data = linkedMapOf<String, Any?>("api_type" to "json", "thing_id" to parentFullname)
        if (richtextJson != null) data["richtext_json"] = richtextJson else data["text"] = text
        val res = client.post("/api/comment", data)
        throwIfErrors(res)
        val thing = res["json"]["data"]["things"][0] ?: return postedReply(parentFullname, depth)
        val c = Comment.fromChild(thing, depth)
        // A website session gets the legacy reply format: id + rendered HTML,
        // no author, body or timestamp. Fill those in from what was sent, or
        // the new comment shows up blank (it looked like the reply vanished).
        if (c.body.isNotEmpty() && c.author != "[deleted]") return c
        // The comment as Reddit has it, by its id: your flair in the community too, which
        // the filled-in copy below can't know (#521).
        try {
            val info = client.getApi("/api/info", mapOf("id" to c.fullname))["data"]["children"][0]
            if (info != null) Comment.fromChild(info, depth).takeIf { it.body.isNotEmpty() }?.let { return it }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
        return c.copy(
            author = app.session.username,
            body = text,
            parentId = c.parentId.ifEmpty { parentFullname },
            createdUtc = System.currentTimeMillis(),
            score = 1,
            likes = true,
        )
    }

    /**
     * A reply Reddit took without sending it back (no errors, no comment: one with an
     * image from a website session, #220): your newest comment under [parentFullname].
     * It can take Reddit a moment to list it, so a second look follows. Not found, it
     * still says it was posted: "failed" invited a duplicate.
     */
    private suspend fun postedReply(parentFullname: String, depth: Int): Comment {
        val me = app.session.username
        repeat(2) { attempt ->
            if (attempt > 0) delay(1500)
            val mine = try {
                getUserComments(me, sort = PostSort.NEWEST).items
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            mine.take(5).firstOrNull { it.parentId == parentFullname }?.let { return it.copy(depth = depth) }
        }
        throw Exception("Your reply was posted, but Reddit didn't send it back. Pull to refresh the thread to see it.")
    }

    /** Reddit's answer when a subreddit doesn't allow images in comments. */
    private fun isImageRefusal(message: String?): Boolean {
        val m = message?.lowercase() ?: return false
        return "image" in m || "media" in m || "richtext" in m || "not allowed" in m
    }

    /**
     * A comment reply with an inline image hosted by Reddit via the richtext
     * API (as the official app does). Subreddits that disallow comment images
     * reject it, so fall back to Catbox and drop a link into the comment.
     */
    suspend fun replyWithImage(
        parentFullname: String,
        text: String,
        bytes: ByteArray,
        filename: String,
        mimeType: String,
        depth: Int = 0,
    ): Comment {
        suspend fun viaCatbox(): Comment {
            val url = uploadToCatbox(bytes, filename)
            return reply(parentFullname, if (text.isEmpty()) url else "$text\n\n$url", depth = depth)
        }
        // Reddit wouldn't take the image (upload failed): host it on Catbox.
        val asset = try {
            uploadMediaAsset(bytes, filename, mimeType)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return viaCatbox()
        }
        return try {
            val doc = buildJsonObject {
                putJsonArray("document") {
                    if (text.isNotEmpty()) {
                        addJsonObject {
                            put("e", "par")
                            putJsonArray("c") { addJsonObject { put("e", "text"); put("t", text) } }
                        }
                    }
                    addJsonObject { put("e", "img"); put("id", asset.assetId) }
                }
            }
            reply(parentFullname, text, richtextJson = doc.toString(), depth = depth)
        } catch (e: RedditApiException) {
            // Only when the subreddit refuses images in comments. Anything else
            // (rate limit, locked thread, a network error after Reddit may have
            // accepted it) is reported as-is: falling back then published the
            // image on Catbox and could post the comment twice.
            if (!isImageRefusal(e.message)) throw e
            viaCatbox()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e is java.io.IOException || !isImageRefusal(e.message)) throw e
            viaCatbox()
        }
    }

    /** Edits the body of your own post (selftext) or comment. Returns the new body. */
    suspend fun editText(thingFullname: String, text: String): String {
        throwIfErrors(client.post("/api/editusertext", mapOf("api_type" to "json", "thing_id" to thingFullname, "text" to text)))
        return text
    }

    suspend fun deleteThing(fullname: String) { client.post("/api/del", mapOf("id" to fullname)) }

    /**
     * Submits a text, link or image post (upload images first with
     * [uploadImage]). Returns the new post id.
     */
    suspend fun submitPost(
        subreddit: String,
        title: String,
        kind: String, // 'self' | 'link' | 'image'
        text: String? = null,
        url: String? = null,
        nsfw: Boolean = false,
        spoiler: Boolean = false,
        sendReplies: Boolean = true,
        flair: Flair? = null,
        /** A text post's body as Reddit's richtext (photos or videos in it, [InlineMedia]), instead of [text]. */
        richtextJson: String? = null,
    ): String {
        val data = linkedMapOf<String, Any?>("api_type" to "json", "sr" to subreddit, "title" to title, "kind" to kind)
        if (kind == "self") {
            if (richtextJson != null) data["richtext_json"] = richtextJson else data["text"] = text ?: ""
        }
        if (kind == "link" || kind == "image") {
            data["url"] = url ?: ""
            if (!text.isNullOrEmpty()) data["text"] = text
        }
        if (flair != null) {
            data["flair_id"] = flair.id
            data["flair_text"] = flair.text
        }
        data["nsfw"] = "$nsfw"
        data["spoiler"] = "$spoiler"
        data["sendreplies"] = "$sendReplies"
        val res = client.post("/api/submit", data)
        throwIfErrors(res)
        val id = res["json"]["data"]["id"].str()
        // Image posts are created asynchronously: Reddit answers with a
        // websocket URL, not the id. No errors means it was posted (treating it
        // as a failure invited a duplicate post).
        if (id == null && kind == "image") return ""
        return id ?: throw Exception("Reddit did not return the new post.")
    }

    // --- Inbox / messages ---

    /** [where] ∈ inbox | unread | messages | sent | comments | mentions. */
    suspend fun getInbox(where: String = "inbox", after: String? = null, limit: Int = 25): Listing<InboxItem> {
        val json = client.get("/message/$where", linkedMapOf<String, Any?>("limit" to limit, "after" to after))
        return parse {
            val data = json["data"]
            // Reddit can list an item twice on one page; the list's keys must be unique, or it crashes.
            Listing((data["children"].arr() ?: emptyList()).map { InboxItem.fromChild(it) }.distinctBy { it.fullname }, data["after"].str())
        }
    }

    /** One page of 100 (Reddit's max): the badge shows "99+" beyond that. */
    suspend fun getUnreadCount(): Int = getInbox(where = "unread", limit = 100).items.size

    suspend fun markRead(fullname: String) { client.post("/api/read_message", mapOf("id" to fullname)) }
    suspend fun markAllRead() { client.post("/api/read_all_messages") }
    suspend fun markUnread(fullname: String) { client.post("/api/unread_message", mapOf("id" to fullname)) }

    /** Deletes a private message (t4_ only; comment replies can't be deleted). */
    suspend fun deleteMessage(fullname: String) { client.post("/api/del_msg", mapOf("id" to fullname)) }

    /** Replies to a message or inbox comment (thing_id = t4_/t1_ fullname). */
    suspend fun sendReply(parentFullname: String, text: String) {
        throwIfErrors(client.post("/api/comment", mapOf("api_type" to "json", "thing_id" to parentFullname, "text" to text)))
    }

    /** On the API host: with the website sign-in, www's /api/compose answers 401. */
    suspend fun composeMessage(to: String, subject: String, text: String) {
        throwIfErrors(client.postApi("/api/compose", mapOf("api_type" to "json", "to" to to, "subject" to subject, "text" to text)))
    }

    /**
     * Uploads media to Reddit's media store: lease from Reddit, then S3 POST.
     * Returns the public S3 url (link/image/video posts) and the asset id
     * (= media_id, needed for galleries and richtext images).
     */
    suspend fun uploadMediaAsset(bytes: ByteArray, filename: String, mimeType: String): MediaAsset {
        // Images lease under their real format, without a filepath (#296, see MediaUpload).
        var data = bytes
        var type = if (mimeType.startsWith("video/")) mimeType else MediaUpload.imageMimeType(bytes, mimeType)
        // Reddit takes no HEIC: it goes up as a JPEG.
        if (type == "image/heic") {
            data = withContext(Dispatchers.Default) {
                val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: throw Exception("Couldn't read the image.")
                java.io.ByteArrayOutputStream()
                    .also { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
                    .toByteArray()
            }
            type = "image/jpeg"
        }
        val name = MediaUpload.fileName(filename, type)
        // The API host: the website's /api/media/asset.json refuses the website
        // session (403), its token_v2 is taken there (as iOS does). Should that be
        // refused too, say so instead of "HTTP 403".
        val lease = try {
            client.postApi("/api/media/asset.json", MediaUpload.leaseParams(name, type))
        } catch (e: RedditApiException) {
            if (e.statusCode == 403 && client.isWebMode()) throw Exception(WEB_UPLOAD_REFUSED)
            throw e
        }
        val args = MediaUpload.uploadForm(lease)
        val action = args["action"].str() ?: throw Exception("Could not get an upload lease.")
        val form = MultipartBody.Builder().setType(MultipartBody.FORM)
        for (f in args["fields"].arr() ?: emptyList()) {
            val field = f["name"].str() ?: continue
            form.addFormDataPart(field, (f["value"] as? JsonPrimitive)?.content ?: "")
        }
        form.addFormDataPart("file", name, data.toRequestBody())
        val uploadUrl = if (action.startsWith("http")) action else "https:$action"
        val xml = Http.client.await(Request.Builder().url(uploadUrl).post(form.build()).build())
            .use { withContext(Dispatchers.IO) { it.body.string() } }
        val location = MediaUpload.xmlTag(xml, "Location") ?: throw Exception("Upload failed (no location).")
        // An image lease can come without its asset: the uploaded file's key is its media id.
        val assetId = lease["asset"]["asset_id"].str() ?: MediaUpload.xmlTag(xml, "Key") ?: ""
        return MediaAsset(location, assetId)
    }

    suspend fun uploadImage(bytes: ByteArray, filename: String, mimeType: String): String =
        uploadMediaAsset(bytes, filename, mimeType).url

    /** Uploads a photo, GIF or video for a text post's body; returns its line for the body ([InlineMedia]). */
    suspend fun uploadInlineMedia(bytes: ByteArray, filename: String, mimeType: String): String {
        val asset = uploadMediaAsset(bytes, filename, mimeType)
        if (asset.assetId.isEmpty()) throw Exception("Reddit didn't take the file.")
        // Images lease under their real format (see uploadMediaAsset): a GIF by its bytes.
        val type = if (mimeType.startsWith("video/")) mimeType else MediaUpload.imageMimeType(bytes, mimeType)
        return InlineMedia.markdown(InlineMedia.kind(type), asset.assetId)
    }

    /** A Markdown body (with [InlineMedia] lines) as Reddit's richtext JSON, by Reddit's own converter. */
    suspend fun richtextJson(markdown: String): String {
        // The API host: www.reddit.com has no such endpoint (404) for the website session.
        val res = client.postApi("/api/convert_rte_body_format", InlineMedia.convertParams(markdown))
        val output = res["output"]
        if (output == null || output["document"].arr() == null) throw Exception("Reddit couldn't read the post's text.")
        return output.toString()
    }

    /**
     * What [subreddit] takes and asks of a new post: its About (post types, submit
     * text, OC tag) and its post requirements (title and body rules, required flair).
     * Either can fail on its own (a private community, one without requirements):
     * what's missing reads as no rule.
     */
    suspend fun getPostRules(subreddit: String): PostRules {
        val about = runCatching { client.get("/r/$subreddit/about")["data"] }.getOrNull()
        // ".json": the website session's www host 404s these paths without it (as user_flair_v2).
        val req = runCatching { client.get("/api/v1/$subreddit/post_requirements.json") }.getOrNull()
        if (about == null && req == null) throw Exception("Couldn't load r/$subreddit's rules.")
        return PostRules.parse(about, req)
    }

    /**
     * Your post just made in [subreddit] titled [title], for posts Reddit answers
     * without an id (an image post is made after the answer): your newest posts,
     * a few tries while it appears. Null when it doesn't show up.
     */
    suspend fun findMyNewPost(subreddit: String, title: String, since: Long): Post? {
        val me = app.session.username.ifEmpty { return null }
        repeat(4) { attempt ->
            if (attempt > 0) kotlinx.coroutines.delay(2_000)
            val found = runCatching { getUserPosts(me, limit = 5, sort = PostSort.NEWEST).items }.getOrNull().orEmpty()
                .firstOrNull { it.subreddit.equals(subreddit, true) && it.title == title && it.createdUtc >= since - 60_000 }
            if (found != null) return found
        }
        return null
    }

    /** Marks your post [postId] (id36) in [subreddit] as original content (the community's OC tag). */
    suspend fun setOriginalContent(subreddit: String, postId: String) {
        throwIfErrors(
            client.post(
                "/api/set_original_content",
                linkedMapOf("id" to postId, "fullname" to "t3_$postId", "should_set_oc" to "true", "executed" to "false", "r" to subreddit),
            ),
        )
    }

    // --- Post actions: hide / report / block / crosspost ---

    suspend fun setHidden(fullname: String, hidden: Boolean) {
        client.post(if (hidden) "/api/hide" else "/api/unhide", mapOf("id" to fullname))
    }

    /** Reports [fullname]; [subRule] sends [reason] as one of [subreddit]'s own rules (#325). */
    suspend fun report(fullname: String, reason: String, subreddit: String? = null, subRule: Boolean = false) {
        client.post("/api/report", reportParams(fullname, reason, subreddit, subRule))
    }

    private val reportRulesCache = java.util.concurrent.ConcurrentHashMap<String, List<SubredditRule>>()

    /** A sub's rules for the Report dialog, fetched once per sub per app run (#325). */
    suspend fun getReportRules(subreddit: String): List<SubredditRule> {
        val key = subreddit.lowercase()
        reportRulesCache[key]?.let { return it }
        return SubredditRule.listFrom(client.get("/r/$subreddit/about/rules")).also { reportRulesCache[key] = it }
    }

    /**
     * Your account's suspension (#500): null when it isn't suspended, else when it ends
     * (epoch seconds; null when Reddit gives no end, a permanent suspension).
     */
    suspend fun getSuspension(): Suspension? {
        val json = client.get(if (client.isWebMode()) "/api/me.json" else "/api/v1/me")
        val me = json["data"].obj() ?: json
        if (me["is_suspended"].bool() != true) return null
        return Suspension(me["suspension_expiration_utc"].double())
    }

    /** Reports a user to Reddit's admins (#221). */
    suspend fun reportUser(username: String, reason: String) {
        client.post("/api/report_user", mapOf("user" to username, "reason" to reason))
    }

    /** Blocks a user (you stop seeing their posts/comments/messages). */
    suspend fun blockUser(username: String) { client.post("/api/block_user", mapOf("name" to username)) }

    /** Unblocks a user (#472): Reddit takes it as dropping them from your "enemy" list, named by your account. */
    suspend fun unblockUser(username: String) {
        // Your own profile has your id with either sign-in (the website's has no /api/v1/me id).
        val me = client.get("/user/${app.session.username}/about")["data"]["id"].str() ?: error("Couldn't read your account")
        client.post("/api/unfriend", mapOf("name" to username, "type" to "enemy", "container" to "t2_$me"))
    }

    /** The users you've blocked (#453): their names. */
    suspend fun getBlockedUsers(): List<String> =
        client.get("/prefs/blocked")["data"]["children"].arr()?.mapNotNull { it["name"].str() } ?: emptyList()

    suspend fun submitCrosspost(
        subreddit: String,
        title: String,
        crosspostFullname: String,
        nsfw: Boolean = false,
        spoiler: Boolean = false,
    ): String {
        val res = client.post(
            "/api/submit",
            linkedMapOf(
                "api_type" to "json", "sr" to subreddit, "title" to title, "kind" to "crosspost",
                "crosspost_fullname" to crosspostFullname, "nsfw" to "$nsfw", "spoiler" to "$spoiler",
                "sendreplies" to "true",
            ),
        )
        throwIfErrors(res)
        return res["json"]["data"]["id"].str() ?: throw Exception("Crosspost failed.")
    }

    // --- Flair ---

    /**
     * Your user flair in [subreddit] (from its About, which carries it for the
     * signed-in user) and the choices it offers (user_flair_v2; empty when it
     * has none for you, or won't let you pick).
     */
    suspend fun getUserFlairSelector(subreddit: String): UserFlairSelector {
        val about = client.get("/r/$subreddit/about")["data"]
        val choices = try {
            // ".json": the website session's www host 404s this path without it.
            client.get("/r/$subreddit/api/user_flair_v2.json").arr().orEmpty().mapNotNull { c ->
                UserFlairChoice(
                    id = c["id"].str() ?: return@mapNotNull null,
                    text = c["text"].str()?.trim().orEmpty(),
                    editable = c["text_editable"].isTrue(),
                    look = Flair.fromJson(c),
                )
            }
        } catch (_: Exception) {
            emptyList() // 403: no user flair here for you
        }
        val currentText = about["user_flair_text"].str()?.replace(Regex(":[\\w-]+:"), "")?.trim()?.ifEmpty { null }
        val currentId = about["user_flair_template_id"].str()?.ifEmpty { null }
        // Your flair as it looks: About has its richtext and colours too (#405).
        val label = flairOf(about["user_flair_richtext"].arr(), about["user_flair_text"].str())
        val current = if (currentText == null && label == null) null else Flair(
            id = currentId ?: "",
            text = currentText ?: label?.text.orEmpty(),
            backgroundColor = about["user_flair_background_color"].str()?.removePrefix("#")?.takeIf { it.length == 6 }?.toIntOrNull(16),
            lightText = about["user_flair_text_color"].str() == "light",
            label = label,
        )
        return UserFlairSelector(currentText = currentText, currentId = currentId, choices = choices, current = current)
    }

    /**
     * Sets your user flair in [subreddit] ([choice] null: no flair). [text]: your words, for an editable choice.
     * On the API host: with the website sign-in, www answers this with "page not found" (#510).
     */
    suspend fun setUserFlair(subreddit: String, username: String, choice: UserFlairChoice?, text: String?) {
        val data = linkedMapOf<String, Any?>("api_type" to "json", "name" to username)
        if (choice != null) {
            data["flair_template_id"] = choice.id
            if (choice.editable && text != null) data["text"] = text
        }
        throwIfErrors(client.postApi("/r/$subreddit/api/selectflair", data))
    }

    /** The post flairs you can pick in [subreddit] (v2: with colours, emoji and editable text; ".json" as for user flair). */
    suspend fun getLinkFlairs(subreddit: String): List<Flair> = try {
        loadLinkFlairs(subreddit)
    } catch (_: Exception) {
        emptyList() // subreddit may have no flairs / no permission
    }

    /** As [getLinkFlairs], but a failed request throws (the composer retries it). A 403 / 404 is "no flairs". */
    suspend fun loadLinkFlairs(subreddit: String): List<Flair> = try {
        (client.get("/r/$subreddit/api/link_flair_v2.json").arr() ?: emptyList()).map(Flair::fromJson).filter { it.text.isNotEmpty() }
    } catch (e: RedditApiException) {
        if (e.statusCode == 403 || e.statusCode == 404) emptyList() else throw e
    }

    /** Sets the flair of your post [postFullname] in [subreddit] ([flair] null: no flair; its text is yours for an editable one). API host, as [setUserFlair]. */
    suspend fun setPostFlair(subreddit: String, postFullname: String, flair: Flair?) {
        throwIfErrors(client.postApi("/r/$subreddit/api/selectflair", postFlairForm(postFullname, flair)))
    }

    // --- Gallery & video submission ---

    /** Submits a gallery post from already-uploaded media ids (asset_ids). */
    suspend fun submitGalleryPost(
        subreddit: String,
        title: String,
        mediaIds: List<String>,
        text: String = "",
        nsfw: Boolean = false,
        spoiler: Boolean = false,
        sendReplies: Boolean = true,
        flair: Flair? = null,
        /** Per image, in the order of [mediaIds]: its caption and link (empty: none). */
        captions: List<String> = emptyList(),
        links: List<String> = emptyList(),
        originalContent: Boolean = false,
    ): String {
        val body = buildJsonObject {
            put("sr", subreddit)
            put("submit_type", "subreddit")
            put("api_type", "json")
            put("show_error_list", true)
            put("title", title)
            put("text", text)
            put("spoiler", spoiler)
            put("nsfw", nsfw)
            put("kind", "self")
            put("original_content", originalContent)
            put("post_to_twitter", false)
            put("sendreplies", sendReplies)
            put("validate_on_submit", true)
            if (flair != null) {
                put("flair_id", flair.id)
                put("flair_text", flair.text)
            }
            put("items", buildJsonArray {
                mediaIds.forEachIndexed { i, id ->
                    addJsonObject {
                        put("caption", captions.getOrNull(i).orEmpty())
                        put("outbound_url", links.getOrNull(i).orEmpty())
                        put("media_id", id)
                    }
                }
            })
        }
        val res = client.postJson("/api/submit_gallery_post.json", body.toString())
        throwIfErrors(res)
        // The new post: its id, or the link Reddit sends instead ("" when neither).
        return res["json"]["data"]["id"].str()?.removePrefix("t3_")
            ?: res["json"]["data"]["url"].str()?.let { Regex("/comments/([a-z0-9]+)").find(it)?.groupValues?.get(1) }
            ?: ""
    }

    /** Submits a video (or video-gif) post from S3 urls returned by [uploadMediaAsset]. */
    suspend fun submitVideoPost(
        subreddit: String,
        title: String,
        videoUrl: String,
        posterUrl: String,
        isGif: Boolean = false,
        text: String = "",
        nsfw: Boolean = false,
        spoiler: Boolean = false,
        sendReplies: Boolean = true,
        flair: Flair? = null,
    ): String {
        val data = linkedMapOf<String, Any?>(
            "api_type" to "json", "sr" to subreddit, "title" to title,
            "kind" to if (isGif) "videogif" else "video", "url" to videoUrl, "video_poster_url" to posterUrl,
        )
        if (text.isNotEmpty()) data["text"] = text
        if (flair != null) {
            data["flair_id"] = flair.id
            data["flair_text"] = flair.text
        }
        data["nsfw"] = "$nsfw"
        data["spoiler"] = "$spoiler"
        data["sendreplies"] = "$sendReplies"
        val res = client.post("/api/submit", data)
        throwIfErrors(res)
        return res["json"]["data"]["id"].str() ?: ""
    }

    // --- Multireddits ---

    suspend fun getMyMultireddits(): List<Multireddit> =
        (client.get("/api/multi/mine", mapOf("expand_srs" to true)).arr() ?: emptyList())
            .mapNotNull { it["data"]?.let(Multireddit::fromData) }
            .sortedBy { it.displayName.lowercase() }

    suspend fun getMultiPosts(
        username: String,
        multiname: String,
        sort: PostSort = PostSort.HOT,
        time: TopTime = TopTime.DAY,
        after: String? = null,
        limit: Int = 25,
    ): Listing<Post> {
        val res = client.getResult("/user/$username/m/$multiname/${sort.path}", postsQuery(sort, time, after, limit))
        return parse { parsePostListing(res.json, res.fromCache) }
    }

    suspend fun createMultireddit(
        username: String,
        name: String,
        subreddits: List<String> = emptyList(),
        visibility: String = "private",
        description: String = "",
    ) {
        val multipath = "/user/$username/m/$name"
        val model = buildJsonObject {
            put("display_name", name)
            put("subreddits", JsonArray(subreddits.map { buildJsonObject { put("name", it) } }))
            put("visibility", visibility)
            put("description_md", description)
        }
        throwIfErrors(
            client.post("/api/multi$multipath", mapOf("model" to model.toString(), "multipath" to multipath, "api_type" to "json")),
        )
    }

    suspend fun deleteMultireddit(multipath: String) { client.delete("/api/multi${multiPath(multipath)}") }

    /** Renames / re-describes a custom feed, or makes it public or private (its communities stay). */
    suspend fun updateMultireddit(multi: Multireddit, displayName: String, description: String, visibility: String) {
        val multipath = multiPath(multi.path)
        val model = buildJsonObject {
            put("display_name", displayName)
            put("description_md", description)
            put("visibility", visibility)
            put("subreddits", JsonArray(multi.subreddits.map { buildJsonObject { put("name", it) } }))
        }
        throwIfErrors(client.putForm("/api/multi$multipath", mapOf("model" to model.toString(), "multipath" to multipath, "api_type" to "json")))
    }

    /** Copies someone's (public) custom feed into yours as [displayName]. */
    suspend fun copyMultireddit(fromPath: String, username: String, displayName: String) {
        val name = displayName.lowercase().replace(Regex("[^a-z0-9_]+"), "_").trim('_').take(50).ifEmpty { "feed" }
        throwIfErrors(
            client.post(
                "/api/multi/copy",
                mapOf("from" to fromPath.trimEnd('/'), "to" to "/user/$username/m/$name", "display_name" to displayName, "api_type" to "json"),
            ),
        )
    }

    /** Adds [subreddit] to a custom feed, in the form Reddit documents (#368). */
    suspend fun addSubredditToMulti(multipath: String, subreddit: String) {
        val (path, form) = addToMultiRequest(multipath, subreddit)
        throwIfErrors(client.putForm(path, form))
    }

    suspend fun removeSubredditFromMulti(multipath: String, subreddit: String) {
        client.delete("/api/multi${multiPath(multipath)}/r/${subreddit.removePrefix("r/").trim()}")
    }

    /**
     * [Agent D] One private-message conversation (root + replies) by any
     * message id in it, for opening a thread from a notification.
     */
    suspend fun getMessageThread(id: String): InboxItem? {
        val json = client.get("/message/messages/${id.removePrefix("t4_")}")
        return parse { json["data"]["children"].arr()?.firstOrNull()?.let { InboxItem.fromChild(it) } }
    }

    companion object {
        /** /api/selectflair's form for a post's flair; the text only for an editable template, as for user flair. */
        fun postFlairForm(postFullname: String, flair: Flair?): Map<String, Any?> {
            val data = linkedMapOf<String, Any?>("api_type" to "json", "link" to postFullname)
            if (flair != null) {
                data["flair_template_id"] = flair.id
                if (flair.editable) data["text"] = flair.text
            }
            return data
        }
    }
}

/**
 * A custom feed's path as the multi API takes it, "/user/x/m/name": Reddit's own
 * `path` ends in "/", and passed as it was, adding to a feed from its Manage screen
 * went to ".../m/name//r/sub" and failed (#368).
 */
internal fun multiPath(path: String): String = "/" + path.trim('/')

/** PUT /api/multi/{multipath}/r/{srname}: its path and documented form (model = {"name": srname}). */
internal fun addToMultiRequest(multipath: String, subreddit: String): Pair<String, Map<String, Any?>> {
    val path = multiPath(multipath)
    val sr = subreddit.removePrefix("r/").trim()
    return "/api/multi$path/r/$sr" to mapOf(
        "model" to buildJsonObject { put("name", sr) }.toString(),
        "multipath" to path,
        "srname" to sr,
        "api_type" to "json",
    )
}

/** [RedditRepository.getUserIcons]' answer: lowercased name → picture; none for a user without one. */
internal fun parseUserIcons(json: JsonElement?): Map<String, String> {
    val out = HashMap<String, String>()
    json.obj()?.values?.forEach { u ->
        val name = u["name"].str() ?: return@forEach
        val img = u["profile_img"].str()?.replace("&amp;", "&")?.takeIf { it.startsWith("http") } ?: return@forEach
        out[name.lowercase()] = img
    }
    return out
}
