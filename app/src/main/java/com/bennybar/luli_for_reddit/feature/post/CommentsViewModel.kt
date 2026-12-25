package com.bennybar.luli_for_reddit.feature.post

import com.bennybar.luli_for_reddit.ui.friendlyError
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.Translate
import com.bennybar.luli_for_reddit.data.COMMENT_SORTS
import com.bennybar.luli_for_reddit.data.GQL_MORE
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.Flair
import com.bennybar.luli_for_reddit.nav.NavCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A loaded thread: the post, its comment tree and per-view state. */
@Immutable
data class PostThread(
    val post: Post,
    val comments: List<Comment>,
    val collapsed: Set<String> = emptySet(), // collapsed comment ids
    val loadingMore: Set<String> = emptySet(), // "more" node fullnames being fetched
    /** Visible rows, depth-first (recomputed whenever the tree or collapse set changes). */
    val flat: List<Comment> = CommentTree.flatten(comments, collapsed),
)

@Immutable
data class ThreadUiState(
    val thread: PostThread? = null,
    val loading: Boolean = true,
    /** The first page is shown and the full one is on its way (a long thread). */
    val fullPagePending: Boolean = false,
    val refreshing: Boolean = false,
    val error: Throwable? = null,
    val sort: String = "",
    /** The languages Translate offers for this thread (the phone's and the second one, minus the thread's). */
    val translateTargets: List<String> = emptyList(),
    /** Shown translated into [translatedTo]: post ("title", "body") and comment (fullname) texts. Null: the original. */
    val translation: Map<String, String>? = null,
    val translatedTo: String? = null,
    val translating: Boolean = false,
    /** Comments translated one by one (their ⋯ menu): fullname → text, over the thread's translation. */
    val commentTranslations: Map<String, String> = emptyMap(),
) {
    /** The texts shown in place of the originals: the thread's translation and single comments'. */
    val shownTexts: Map<String, String>?
        get() = if (translation == null && commentTranslations.isEmpty()) null else (translation ?: emptyMap()) + commentTranslations
}

/** A user whose comments a thread leaves out (#453): [reason] "blocked" or "user" (hidden from their ⋯). */
data class HiddenAuthor(val name: String, val reason: String, val count: Int)

/**
 * [this] without the comments of users you've blocked or hidden the comments of (#453), each
 * with the replies under it, and who was left out how many times, for "N comments hidden · Why?".
 */
fun PostThread.withoutHiddenUsers(f: com.bennybar.luli_for_reddit.state.ContentFilters): Pair<PostThread, List<HiddenAuthor>> {
    if (f.users.isEmpty() && f.blocked.isEmpty()) return this to emptyList()
    val out = ArrayList<Comment>(flat.size)
    val hidden = LinkedHashMap<String, HiddenAuthor>()
    var skipBelow = -1 // the depth of the hidden comment whose replies are being skipped
    for (c in flat) {
        if (skipBelow >= 0) {
            if (c.depth > skipBelow) continue
            skipBelow = -1
        }
        val why = if (c.isMore) null else f.commentRule(c.author)
        if (why != null) {
            val k = c.author.lowercase()
            hidden[k] = HiddenAuthor(c.author, why, (hidden[k]?.count ?: 0) + 1)
            skipBelow = c.depth
            continue
        }
        out += c
    }
    return (if (hidden.isEmpty()) this else copy(flat = out)) to hidden.values.toList()
}

/** [this] with [texts] (ThreadUiState.translation) in place of the original post and comment texts. */
fun PostThread.translated(texts: Map<String, String>?): PostThread {
    if (texts == null) return this
    fun tr(c: Comment): Comment =
        if (c.isMore) c else c.copy(body = texts[c.fullname] ?: c.body, replies = c.replies.map(::tr))
    val comments = comments.map(::tr)
    return copy(
        post = post.copy(title = texts["title"] ?: post.title, selftext = texts["body"] ?: post.selftext),
        comments = comments,
        flat = CommentTree.flatten(comments, collapsed),
    )
}

/**
 * Comments in the first request. Reddit answers 30 in about half the time of
 * 100 (~0.5s vs ~1s, a third of the bytes), so the thread paints with these
 * and the full [FULL_PAGE] follows in the background.
 */
private const val FIRST_PAGE = 30
private const val FULL_PAGE = 100

/**
 * The thread screen's state (the Flutter CommentsController): loads the post +
 * comments (following a suggested sort, falling back to an offline copy),
 * and owns collapse / reply / edit / vote / delete / load-more on the tree.
 */
class CommentsViewModel(
    private val subreddit: String,
    private val postId: String,
    /** Set when viewing a single comment thread. */
    val focusCommentId: String?,
) : ViewModel() {
    private val _state = MutableStateFlow(ThreadUiState())
    val state: StateFlow<ThreadUiState> = _state

    // Empty until the first load seeds it from the user's default comment sort.
    private var sort = ""
    private var sortChosen = false // the user picked a sort for this thread
    private var loadJob: Job? = null
    // The tree changed locally (vote, reply, edit, load more…) since the first
    // page: the full page then must not replace it.
    private var touched = false
    // Counts loads (a new sort, a refresh): "more replies" asked for before one belong to the thread it replaced.
    private var loadGeneration = 0
    // The comments a refresh found on screen: they keep how you left them, collapsed or open.
    private var keptIds: Set<String> = emptySet()
    // The thread's language and every text translated so far, per target
    // language, kept while the original is shown.
    private var language: String? = null
    private val translations = HashMap<String, HashMap<String, String>>()
    // The language asked for last (null: the original): a translation that ends after
    // "Show original", or after another language was picked, is kept but not shown.
    private var wanted: String? = null

    init {
        load(showLoading = true)
    }

    /**
     * Your own top-level comments first (#344), under the sort the thread opened
     * with (yours by default, or the mods' suggested one); not under a sort you
     * picked for this thread, a time order, or a single comment's thread.
     */
    private fun arranged(comments: List<Comment>): List<Comment> =
        if (sortChosen || focusCommentId != null || CommentTree.isChronological(sort)) comments
        else CommentTree.ownFirst(comments, app.session.username)

    /** The first load, and whether the full page should follow (not for an offline copy or a focused thread). */
    private suspend fun build(): Pair<PostThread, Boolean> {
        // Seed from the user's default comment sort (changeSort overrides it).
        if (sort.isEmpty()) {
            sort = app.settings.value.defaultCommentSort
            // The feed's post knows the mods' suggested sort (AMAs: Q&A):
            // start with it rather than fetching twice.
            val suggested = NavCache.get<Post>(postId)?.suggestedSort
            if (!sortChosen && suggested != null && COMMENT_SORTS.any { it.first == suggested }) sort = suggested
        }
        val repo = app.repository
        // A focused (single-comment) thread is small: one full request.
        val paged = focusCommentId == null
        val limit = if (paged) FIRST_PAGE else FULL_PAGE
        var t = try {
            repo.getComments(subreddit, postId, sort, focusCommentId, limit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Saved for offline (Read later)? Show that copy instead of an error.
            val saved = if (focusCommentId == null) app.offline.read(postId) else null
            saved ?: throw e
            val th = withContext(Dispatchers.Default) { repo.parseThread(saved) }
            return PostThread(th.post, app.commentVotes.apply(arranged(th.comments))) to false
        }
        // Threads like AMAs set a suggested sort (Q&A, New). Follow it unless the
        // user picked a sort for this thread; it's only known once fetched.
        val suggested = t.suggestedSort
        if (!sortChosen && suggested != null && suggested != sort && COMMENT_SORTS.any { it.first == suggested }) {
            sort = suggested
            _state.update { it.copy(sort = sort) }
            t = repo.getComments(subreddit, postId, sort, focusCommentId, limit)
        }
        // Commenters' pictures come after, on their own request (#133).
        val avatarSort = sort
        val firstPage = t.comments
        viewModelScope.launch { app.authorAvatars.loadFor(postId, avatarSort, firstPage) }
        // A refresh (the thread is still on screen) keeps what you collapsed or opened by
        // hand: only comments new to it start collapsed by the rules.
        val old = _state.value.thread
        keptIds = old?.let { CommentTree.flatten(it.comments, emptySet()).mapTo(HashSet()) { c -> c.id } } ?: emptySet()
        val collapsed = (old?.collapsed ?: emptySet()) + startCollapsed(t.comments, skip = keptIds)
        // Fetch the full page only when the first one was cut short (it ends in
        // "load more" rows); a small thread is already complete. Not after GraphQL
        // (its "more" rows hold a cursor): it takes no limit, so the same page would come again.
        return withContext(Dispatchers.Default) {
            val thread = PostThread(t.post, app.commentVotes.apply(arranged(t.comments)), collapsed)
            thread to (paged && CommentTree.flatten(t.comments, emptySet()).any { it.isMore && it.moreChildren.firstOrNull()?.startsWith(GQL_MORE) != true })
        }
    }

    /**
     * Swaps in the full page under the first one. Same sort, so the comments
     * already on screen keep their place (rows are keyed by id) and the rest
     * appear below; collapse state carries over. Skipped once the user has
     * changed the tree, or if the request fails (the first page's "more"
     * rows still load the rest).
     */
    private suspend fun loadFullPage() {
        val full = try {
            app.repository.getComments(subreddit, postId, sort, null, FULL_PAGE)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        val cur = _state.value.thread ?: return
        if (touched) return
        // New comments start collapsed by the same rules as on first load.
        val autoMod = withContext(Dispatchers.Default) {
            val known = CommentTree.flatten(cur.comments, emptySet()).mapTo(HashSet()) { it.id }
            startCollapsed(full.comments, skip = known + keptIds)
        }
        if (touched) return
        // Collapse state from the latest thread: a toggle made while the full
        // page was being prepared must survive the swap.
        _state.update { s ->
            val latest = s.thread ?: return@update s
            s.copy(thread = PostThread(full.post, app.commentVotes.apply(arranged(full.comments)), latest.collapsed + autoMod))
        }
        // The first page's commenters have theirs (or are asked for): the rest now (#217).
        viewModelScope.launch { app.authorAvatars.loadRest(full.comments) }
    }

    private fun load(showLoading: Boolean) {
        loadJob?.cancel()
        loadGeneration++
        _state.update {
            if (showLoading) it.copy(loading = true, error = null, thread = null, sort = sort)
            else it.copy(refreshing = true, sort = sort)
        }
        loadJob = viewModelScope.launch {
            try {
                touched = false
                val started = android.os.SystemClock.elapsedRealtime()
                val (t, more) = build()
                // How long opening a thread takes (not a refresh of one on screen).
                if (showLoading) Analytics.threadLoaded(android.os.SystemClock.elapsedRealtime() - started)
                val shown = _state.value
                _state.value = ThreadUiState(
                    thread = t, loading = false, sort = sort, fullPagePending = more,
                    translateTargets = shown.translateTargets, translation = shown.translation, translatedTo = shown.translatedTo,
                )
                if (language == null) detectLanguage(t) else shown.translatedTo?.let(::translate)
                if (more) {
                    loadFullPage()
                    _state.update { it.copy(fullPagePending = false) }
                    _state.value.translatedTo?.let(::translate)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val shown = _state.value.thread
                if (!showLoading && shown != null) {
                    // A failed refresh keeps the thread (and its collapsed
                    // comments) readable; the error screen is for nothing loaded.
                    _state.update { it.copy(refreshing = false) }
                    app.navigatorOrNull?.showSnackbar("Couldn't refresh: ${friendlyError(e)}", actionLabel = "Retry", onAction = ::refresh)
                } else {
                    _state.value = ThreadUiState(thread = null, loading = false, error = e, sort = sort)
                }
            }
        }
    }

    /**
     * Offers Translate into the phone's language and the second one (Settings
     * → Translation), less the thread's own. With Settings → Auto-translate, a
     * thread in neither opens translated into the phone's.
     */
    private suspend fun detectLanguage(t: PostThread) {
        val ctx = app.context
        // The post and its first comments: a title alone is too short to be sure.
        val sample = (listOf(t.post.title, t.post.selftext) + t.comments.filter { !it.isMore }.take(5).map { it.body })
        val lang = Translate.detect(ctx, sample.joinToString("\n")) ?: return
        val targets = Translate.targets(ctx, lang)
        if (targets.isEmpty()) return
        language = lang
        _state.update { it.copy(translateTargets = targets) }
        val s = app.settings.value
        if (s.autoTranslate && !Translate.sameLanguage(s.translateSecondLanguage, lang) && Translate.primary in targets) translate(Translate.primary)
    }

    /** Shows the thread in [to], or the original when null. */
    fun translateTo(to: String?) {
        if (to == null) {
            wanted = null
            _state.update { it.copy(translation = null, translatedTo = null, translating = false) }
        } else {
            translate(to)
        }
    }

    /** Shows the thread translated into [to], translating what isn't yet (the post, comments loaded since). */
    private fun translate(to: String) {
        val from = language ?: return
        val t = _state.value.thread ?: return
        wanted = to
        val translations = translations.getOrPut(to) { HashMap() }
        val missing = buildMap {
            if ("title" !in translations) put("title", t.post.title)
            if ("body" !in translations && t.post.selftext.isNotEmpty()) put("body", t.post.selftext)
            for (c in CommentTree.flatten(t.comments, emptySet())) {
                if (!c.isMore && c.fullname !in translations && c.body.isNotEmpty()) put(c.fullname, c.body)
            }
        }
        if (missing.isEmpty()) {
            // Not translating: another language's request may still be running, and it won't say so.
            _state.update { it.copy(translating = false, translation = HashMap(translations), translatedTo = to) }
            return
        }
        _state.update { it.copy(translating = true) }
        viewModelScope.launch {
            val out = try {
                Translate.translate(app.context, missing.values.toList(), from, to)
            } catch (e: CancellationException) {
                throw e // leaving mid-translation isn't a failure to report
            } catch (e: Exception) {
                if (wanted != to) return@launch
                _state.update { it.copy(translating = false) }
                app.navigatorOrNull?.showSnackbar("Couldn't translate: ${e.message}")
                return@launch
            }
            if (out != null) {
                // A text edited while this ran isn't this one's to translate: the edit asked again.
                val now = _state.value.thread
                val bodies = now?.let { CommentTree.flatten(it.comments, emptySet()).associate { c -> c.fullname to c.body } }.orEmpty()
                missing.entries.zip(out).forEach { (asked, v) ->
                    val text = when (asked.key) {
                        "title" -> now?.post?.title
                        "body" -> now?.post?.selftext
                        else -> bodies[asked.key]
                    }
                    if (text == asked.value) translations[asked.key] = v
                }
            }
            // "Show original" (or another language) while this ran: kept for next time, not shown.
            if (wanted != to) return@launch
            if (out == null) {
                _state.update { it.copy(translating = false) }
                val ctx = app.context
                val settings = Translate.downloadSettings(ctx)
                if (Translate.needsDownload(ctx, from, to)) {
                    app.navigatorOrNull?.showSnackbar(
                        "Download ${Translate.languageName(from)} in your phone's Live Translate settings to translate it",
                        actionLabel = if (settings != null) "Open" else null,
                        onAction = { settings?.let(ctx::startActivity) },
                    )
                } else {
                    app.navigatorOrNull?.showSnackbar("Couldn't translate this post")
                }
                return@launch
            }
            _state.update { it.copy(translating = false, translation = HashMap(translations), translatedTo = to) }
        }
    }

    /**
     * One comment's ⋯ → Translate: in its own language's terms (a thread can
     * mix them); [pick] chooses when there are two languages to offer.
     */
    fun translateComment(fullname: String, pick: suspend (List<String>) -> String?) {
        if (fullname in _state.value.commentTranslations) {
            _state.update { it.copy(commentTranslations = it.commentTranslations - fullname) }
            return
        }
        val c = _state.value.thread?.let { t -> CommentTree.flatten(t.comments, emptySet()).firstOrNull { it.fullname == fullname } } ?: return
        viewModelScope.launch {
            val ctx = app.context
            val from = Translate.detect(ctx, c.body) ?: language
            if (from == null) return@launch snack("Couldn't tell which language this comment is in")
            val targets = Translate.targets(ctx, from)
            val to = when (targets.size) {
                0 -> return@launch snack(noTargets(from))
                1 -> targets.single()
                else -> pick(targets) ?: return@launch
            }
            val out = try {
                Translate.translate(ctx, listOf(c.body), from, to)?.single()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return@launch snack("Couldn't translate: ${e.message}")
            }
            if (out == null) return@launch snack("Couldn't translate this comment")
            _state.update { it.copy(commentTranslations = it.commentTranslations + (fullname to out)) }
        }
    }

    /**
     * Why there's nothing to translate [from] into: it's already in the phone's (and the
     * second) language, or the phone can't translate it and no service is set up.
     */
    private fun noTargets(from: String): String {
        val second = app.settings.value.translateSecondLanguage
        return if (Translate.sameLanguage(Translate.primary, from) && (second.isEmpty() || Translate.sameLanguage(second, from))) {
            "Nothing to translate it into: it's in your phone's language. Add a second language in Settings → Translation."
        } else {
            "Your phone can't translate ${Translate.languageName(from)}. Set up a translation service in Settings → Translation."
        }
    }

    private fun snack(text: String) {
        app.navigatorOrNull?.showSnackbar(text)
    }

    val currentSort: String get() = sort.ifEmpty { app.settings.value.defaultCommentSort }

    fun changeSort(s: String) {
        sort = s
        sortChosen = true
        load(showLoading = true)
    }

    /** Pull-to-refresh: keeps the current thread on screen until the new one is in. */
    fun refresh() = load(showLoading = _state.value.thread == null)

    private inline fun edit(block: (PostThread) -> PostThread) {
        _state.update { s -> s.thread?.let { s.copy(thread = block(it)) } ?: s }
    }

    private fun PostThread.withTree(comments: List<Comment>): PostThread {
        touched = true
        return copy(comments = comments, flat = CommentTree.flatten(comments, collapsed))
    }

    fun toggleCollapse(commentId: String) = edit { t ->
        val folded = CommentTree.folded(commentId)
        val next = when {
            // Expanding a comment also shows its folded replies.
            commentId in t.collapsed -> t.collapsed - commentId - folded
            folded in t.collapsed -> t.collapsed - folded
            // "Collapse only the replies": its own text stays (when it has replies to hide).
            app.settings.value.collapseRepliesOnly &&
                t.flat.firstOrNull { it.id == commentId }?.replies?.any { !it.isMore } == true -> t.collapsed + folded
            else -> t.collapsed + commentId
        }
        t.copy(collapsed = next, flat = CommentTree.flatten(t.comments, next))
    }

    /** Opens every collapsed or folded comment above [fullname], so its row is in the list (a search match in a collapsed chain). */
    fun expandTo(fullname: String) = edit { t ->
        val byName = CommentTree.flatten(t.comments, emptySet()).associateBy { it.fullname }
        var next = t.collapsed
        var parent = byName[fullname]?.let { byName[it.parentId] }
        while (parent != null) {
            next = next - parent.id - CommentTree.folded(parent.id)
            parent = byName[parent.parentId]
        }
        if (next.size == t.collapsed.size) t else t.copy(collapsed = next, flat = CommentTree.flatten(t.comments, next))
    }

    /** The untranslated text of a comment, or of the post ([fullname] its own): what its editor opens with. */
    fun originalText(fullname: String): String? {
        val t = _state.value.thread ?: return null
        if (fullname == t.post.fullname) return t.post.selftext
        return CommentTree.flatten(t.comments, emptySet()).firstOrNull { it.fullname == fullname }?.body
    }

    /** "Show N replies" under a folded comment. */
    fun unfold(commentId: String) = edit { t ->
        val next = t.collapsed - CommentTree.folded(commentId)
        t.copy(collapsed = next, flat = CommentTree.flatten(t.comments, next))
    }

    /**
     * The comments a thread opens with collapsed: AutoModerator's and pinned
     * bot comments (content filter), ones scoring below the "Collapse low-scoring comments" setting
     * (not your own), and with "Open threads collapsed" every top-level
     * comment's replies (folded: its own text stays). [skip]: ones already
     * shown, left as they are.
     */
    private fun startCollapsed(comments: List<Comment>, skip: Set<String> = emptySet()): Set<String> {
        val autoMod = app.contentFilters.value.collapseAutoMod
        val s = app.settings.value
        val below = s.collapseBelowScore
        val me = app.session.username
        val out = HashSet<String>()
        for (c in CommentTree.flatten(comments, emptySet())) {
            if (c.isMore || c.id in skip) continue
            when {
                // And every pinned comment (#216): bots' (#202), whatever their name
                // (u/qualityvote2), and the mods' notes, a tap away.
                autoMod && (c.author == "AutoModerator" || c.stickied) -> out += c.id
                below != null && c.score < below && !c.scoreHidden && !c.author.equals(me, ignoreCase = true) -> out += c.id
                s.collapseTopLevel && c.depth == 0 && c.replies.any { !it.isMore } -> out += CommentTree.folded(c.id)
            }
        }
        return out
    }

    /**
     * Splices a freshly-created reply into the tree under [parentFullname]
     * (the post's fullname → new top-level comment; else under that comment).
     */
    fun insertReply(parentFullname: String, reply: Comment) = edit { t ->
        if (parentFullname == t.post.fullname) t.withTree(listOf(reply) + t.comments)
        else t.withTree(CommentTree.insertReply(t.comments, parentFullname, reply))
    }

    fun applyEdit(fullname: String, newBody: String) {
        val key = if (fullname == _state.value.thread?.post?.fullname) "body" else fullname
        edit { t ->
            if (fullname == t.post.fullname) t.copy(post = t.post.copy(selftext = newBody)).also { touched = true }
            else t.withTree(CommentTree.update(t.comments, fullname) { it.copy(body = newBody) })
        }
        // Its translations are of the old text: dropped, and the new text translated when the thread is shown translated.
        translations.values.forEach { it.remove(key) }
        _state.update { it.copy(translation = it.translation?.minus(key), commentTranslations = it.commentTranslations - fullname) }
        _state.value.translatedTo?.let(::translate)
    }

    /** The post's new flair ([flair] null: none), in the header without a refresh. */
    fun applyFlair(flair: Flair?) = edit { t ->
        t.copy(post = t.post.copy(linkFlairText = flair?.text, linkFlair = flair?.label)).also { touched = true }
    }

    fun updateComment(fullname: String, change: (Comment) -> Comment) = edit { t ->
        t.withTree(CommentTree.update(t.comments, fullname, change))
    }

    fun removeComment(fullname: String) = edit { t -> t.withTree(CommentTree.remove(t.comments, fullname)) }

    fun loadMore(moreNode: Comment) {
        val s = _state.value.thread ?: return
        if (moreNode.moreChildren.isEmpty() || moreNode.fullname in s.loadingMore) return
        touched = true // the full page would drop this "more" row mid-load
        edit { it.copy(loadingMore = it.loadingMore + moreNode.fullname) }
        val generation = loadGeneration
        viewModelScope.launch {
            try {
                val flat = app.repository.getMoreComments(
                    s.post.fullname,
                    moreNode,
                    sort = currentSort, // expanded replies follow the thread's sort
                )
                // The thread was loaded again meanwhile (a new sort, a refresh): these belong to the
                // old one, and splicing them in would also keep the new one's full page out.
                if (generation != loadGeneration) {
                    edit { it.copy(loadingMore = it.loadingMore - moreNode.fullname) }
                    return@launch
                }
                val tree = withContext(Dispatchers.Default) {
                    CommentTree.replaceMore(_state.value.thread?.comments ?: s.comments, moreNode, app.commentVotes.apply(flat))
                }
                edit { it.withTree(tree).copy(loadingMore = it.loadingMore - moreNode.fullname) }
                viewModelScope.launch { app.authorAvatars.loadAuthors(flat) } // #217
                _state.value.translatedTo?.let(::translate)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                edit { it.copy(loadingMore = it.loadingMore - moreNode.fullname) }
                app.navigatorOrNull?.showSnackbar("Couldn't load more replies: ${friendlyError(e)}")
            }
        }
    }
}
