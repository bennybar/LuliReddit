package com.bennybar.luli_for_reddit.feature.foryou

import com.bennybar.luli_for_reddit.model.FlairPart
import com.bennybar.luli_for_reddit.model.UserFlair
import com.bennybar.luli_for_reddit.core.Analytics
import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import android.webkit.WebView
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebViewClient
import com.bennybar.luli_for_reddit.AppContainer
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.isTrue
import com.bennybar.luli_for_reddit.core.int
import com.bennybar.luli_for_reddit.core.str
import com.bennybar.luli_for_reddit.core.net.loadWebSessionCookies
import com.bennybar.luli_for_reddit.model.Listing
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.model.SubredditIcons
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlin.coroutines.resume

/** The page shows the logged-out site: the website session has expired. */
class HomeSignedOutException : Exception("Your Reddit website sign-in has expired")

/** The page didn't open (offline, refused) or opened without any posts. */
class HomeUnavailableException : Exception("Reddit Home didn't open")

/**
 * One post as reddit.com's Home page shows it — enough for a feed card
 * straight away (the full post is fetched in the background).
 */
data class PagePost(
    val id: String, // t3_…
    val title: String,
    val subreddit: String,
    val subredditIcon: String?,
    val author: String,
    val score: Int,
    val comments: Int,
    val createdUtc: Long,
    val type: String, // text | image | video | gallery | link | crosspost | …
    val permalink: String,
    val href: String,
    val domain: String,
    val image: String?,
    /** The image's size, when the page gives it: Calm shapes the photo by it at once, not when the full post comes. */
    val imageWidth: Int? = null,
    val imageHeight: Int? = null,
    val body: String,
    val flair: String?,
    val nsfw: Boolean,
    val spoiler: Boolean,
    /** Reddit's "why you're seeing this", when it shows one. */
    val reason: String?,
    /** Reddit offers "Show fewer posts like this" for it (recommended posts). */
    val canShowFewer: Boolean,
) {
    /** A feed card's worth of [Post]: replaced by the full post once fetched. */
    fun toPost(): Post {
        val bare = id.removePrefix("t3_")
        val sub = subreddit.removePrefix("r/")
        val vreddit = android.net.Uri.parse(href).takeIf { it.host == "v.redd.it" && it.pathSegments.isNotEmpty() }
        val postType = when (type) {
            "text" -> PostType.SELF
            "image" -> PostType.IMAGE
            "gallery" -> PostType.GALLERY
            "video" -> PostType.VIDEO
            "link" -> PostType.LINK
            else -> if (image != null) PostType.IMAGE else PostType.SELF
        }
        val covered = nsfw || spoiler
        return Post(
            id = bare,
            fullname = id,
            title = title,
            subreddit = sub,
            subredditPrefixed = "r/$sub",
            // The icon the full post will bring (remembered from earlier posts), so it
            // doesn't load twice; else the page's, without the query string as the API
            // gives Reddit's own icons to the website sign-in.
            subredditIcon = SubredditIcons.icon(sub) ?: subredditIcon?.let(::apiStyleIcon),
            author = author,
            score = score,
            numComments = comments,
            upvoteRatio = null,
            createdUtc = createdUtc,
            permalink = permalink,
            url = href.ifEmpty { "https://www.reddit.com$permalink" },
            domain = domain,
            type = postType,
            isSelf = postType == PostType.SELF,
            selftext = body,
            over18 = nsfw,
            spoiler = spoiler,
            linkFlairText = flair,
            // The page's flair is only words.
            linkFlair = flair?.let { UserFlair(listOf(FlairPart(text = it))) },
            feedReason = reason,
            // A spoiler / NSFW card's photo on the page is Reddit's blurred copy: it's
            // the cover, not the photo, or revealing it shows the blur again.
            previewUrl = image.takeUnless { covered },
            previewMedUrl = image.takeUnless { covered },
            blurredPreviewUrl = image.takeIf { covered },
            previewWidth = imageWidth,
            previewHeight = imageHeight,
            hlsUrl = vreddit?.let { "https://v.redd.it/${it.pathSegments.first()}/HLSPlaylist.m3u8" },
        )
    }

    companion object {
        /**
         * A Reddit-hosted icon (styles.redditmedia.com) as the website sign-in's API gives it:
         * without the query (`GqlSearch`'s post data strips it). Others as they are.
         */
        fun apiStyleIcon(url: String): String =
            if (runCatching { java.net.URI(url).host }.getOrNull() == "styles.redditmedia.com") url.substringBefore("?") else url

        internal fun parse(o: JsonElement?): PagePost? {
            val id = o["id"].str()?.takeIf { it.startsWith("t3_") } ?: return null
            return PagePost(
                id = id,
                title = o["title"].str().orEmpty().trim(),
                subreddit = o["sub"].str().orEmpty(),
                subredditIcon = o["subIcon"].str()?.ifEmpty { null },
                author = o["author"].str().orEmpty().ifEmpty { "[deleted]" },
                score = o["score"].str()?.toIntOrNull() ?: 0,
                comments = o["comments"].str()?.toIntOrNull() ?: 0,
                createdUtc = runCatching { java.time.OffsetDateTime.parse(o["created"].str().orEmpty().replace("+0000", "+00:00")).toInstant().toEpochMilli() }.getOrDefault(0L),
                type = o["type"].str().orEmpty(),
                permalink = o["permalink"].str().orEmpty(),
                href = o["href"].str().orEmpty(),
                domain = o["domain"].str().orEmpty(),
                image = o["img"].str()?.ifEmpty { null },
                imageWidth = o["imgW"].int()?.takeIf { it > 0 },
                imageHeight = o["imgH"].int()?.takeIf { it > 0 },
                body = o["body"].str().orEmpty(),
                flair = o["flair"].str()?.ifEmpty { null },
                nsfw = o["nsfw"].isTrue(),
                spoiler = o["spoiler"].isTrue(),
                reason = o["reason"].str()?.ifEmpty { null },
                canShowFewer = o["fewer"].isTrue(),
            )
        }
    }
}

/**
 * Reads the user's real reddit.com Home feed — Reddit's own ranking and
 * recommendations — by loading the site in a hidden WebView with the user's
 * own website session, the way their browser would, and reading the posts the
 * page shows, in order. Promoted posts are skipped.
 *
 * EXPERIMENTAL and opt-in (Settings → Reddit Home): this is not an official
 * API. It uses no Reddit app credentials and doesn't disguise itself — it is
 * a browser view of the user's own Home — but automated reading of the site
 * is against Reddit's User Agreement, and it breaks whenever Reddit changes
 * its page. Callers fall back to For You when it yields nothing.
 *
 * Every WebView call runs on the main thread, one at a time ([busy]).
 */
class RedditHomeLoader(private val context: Context) {
    private var view: WebView? = null
    private var cookies: String? = null // the session the hidden browser was opened with
    private val seen = HashSet<String>()
    private val busy = Mutex()
    // The current page load: whether it failed, and when it finished.
    @Volatile private var loadFailed = false
    @Volatile private var loadFinishedAt: Long? = null

    /**
     * Ids (bare) of the posts on the hidden page now that Reddit offers "Show
     * fewer" for. Only those can take it: a card from an earlier page (one
     * saved before the app was closed) isn't on this one.
     */
    @Volatile var showFewerIds: Set<String> = emptySet()
        private set

    /**
     * The next posts: on a [restart] (first page / refresh) the first ~10 as
     * soon as they render, otherwise up to [want] more. [cookieHeader] is the
     * active account's session. Throws [HomeSignedOutException] when the page
     * shows the logged-out site.
     */
    suspend fun next(
        restart: Boolean,
        cookieHeader: String,
        want: Int = 25,
        // How many a restart waits for. The page has 3 at once and the rest 2–4s later:
        // Home's first page takes the 3 (the list asks for more itself); Blend wants 10.
        firstTarget: Int = 10,
        onProgress: ((Int) -> Unit)? = null, // running count, for the UI
        onPosts: ((List<PagePost>) -> Unit)? = null, // each read's new posts, as soon as they're read
    ): List<PagePost> = withContext(Dispatchers.Main) {
        busy.withLock {
            if (view == null || cookieHeader != cookies) {
                // First use, or the account changed: (re)open with its session.
                disposeNow()
                seen.clear()
                open(cookieHeader)
            } else if (restart) {
                // Refresh: reload the page in the already-open browser instead of
                // tearing it down and re-setting every cookie. Mark the old document so
                // its posts aren't read as the new page's.
                seen.clear()
                showFewerIds = emptySet()
                eval("document.documentElement.setAttribute('data-ilay-old','1')")
                loadFailed = false
                loadFinishedAt = null
                view?.loadUrl(HOME)
            }

            // A refresh hands back the first posts as soon as they render; the feed
            // pages for more on its own as you scroll.
            val target = if (restart) firstTarget else want
            val fresh = ArrayList<PagePost>()
            val deadline = System.currentTimeMillis() + 15_000
            var lastGrowth = System.currentTimeMillis()
            var lastScroll = 0L
            while (System.currentTimeMillis() < deadline) {
                val page = read()
                if (page?.signedOut == true) throw HomeSignedOutException()
                if (seen.isEmpty() && page?.posts.isNullOrEmpty() && givesUp(loadFailed, loadFinishedAt, System.currentTimeMillis())) {
                    throw HomeUnavailableException()
                }
                val before = fresh.size
                for (p in page?.posts ?: emptyList()) {
                    if (seen.add(p.id)) fresh.add(p)
                }
                val grew = fresh.size > before
                if (grew) {
                    val got = page!!.posts
                    showFewerIds = showFewerIds + got.filter { it.canShowFewer }.map { it.id.removePrefix("t3_") }
                    // First, so their full posts are asked for before the round trip below.
                    onPosts?.invoke(fresh.subList(before, fresh.size).toList())
                    onProgress?.invoke(fresh.size)
                    // Read: the page leaves them out of the next read (see READ_POSTS).
                    markRead(got.map { it.id })
                }
                if (fresh.size >= target) break
                val now = System.currentTimeMillis()
                if (grew) lastGrowth = now
                // Nothing new for a while after posts had appeared: end of the feed.
                // (Before any appear, the page is still loading — keep waiting.) Once
                // a batch has been flowing, a shorter quiet spell is enough.
                val quiet = if (fresh.isNotEmpty()) 4_000 else 6_000
                if (seen.isNotEmpty() && now - lastGrowth >= quiet) break
                // Out of rendered posts: scroll so the page loads its next batch, at
                // most every second.
                if (page != null && seen.isNotEmpty() && !grew && now - lastScroll >= 1_000) {
                    lastScroll = now
                    eval("window.scrollTo(0, document.body.scrollHeight);")
                }
                // Check often: posts appear well before the whole page has loaded.
                delay(100)
            }
            fresh
        }
    }

    /**
     * Scrolls the hidden page to [postId] (what the user is looking at in Ilay),
     * so Reddit's own "seen" tracking follows what was actually on screen.
     * Skipped while a page load is running.
     */
    suspend fun scrollTo(postId: String) = withContext(Dispatchers.Main) {
        if (!busy.tryLock()) return@withContext
        try {
            eval("(function(){var e=document.getElementById('$postId');if(e)e.scrollIntoView({block:'center'});})()")
        } finally {
            busy.unlock()
        }
    }

    /**
     * Picks "Show fewer posts like this" in the post's own ⋯ menu on the hidden
     * page — the same action as on reddit.com. False if it isn't offered there.
     */
    suspend fun showFewer(postId: String): Boolean = withContext(Dispatchers.Main) {
        busy.withLock {
            // The menu's items may only be rendered once it has been opened:
            // open it (off screen, in the hidden page) and look again.
            repeat(4) { attempt ->
                val r = eval(
                    """
                    (function(){
                      var p = document.getElementById('$postId');
                      var m = p && p.querySelector('shreddit-post-overflow-menu');
                      if (!m) return 'gone';
                      var li = m.shadowRoot && m.shadowRoot.querySelector('#post-overflow-showFewer');
                      if (!li) {
                        var b = (m.shadowRoot && m.shadowRoot.querySelector('button')) || m.querySelector('button');
                        if (b && $attempt === 0) b.click();
                        return 'none';
                      }
                      (li.querySelector('[role="menuitem"]') || li).click();
                      return 'ok';
                    })()
                    """.trimIndent(),
                )
                if (r?.contains("ok") == true) return@withLock true
                if (r?.contains("gone") == true) return@withLock false
                delay(400)
            }
            false
        }
    }

    // pauseTimers() stops the JavaScript timers of every WebView in the app (sign-in, the
    // web screen), not only this one. So whenever the page goes away while they're paused
    // (its renderer killed in the background, the feed closed), they're resumed first:
    // resume() then had no view to do it with, and they stayed paused.
    private var timersPaused = false

    /** The app went to the background: stop the hidden page's timers and work. */
    fun pause() {
        val v = view ?: return
        v.onPause()
        v.pauseTimers()
        timersPaused = true
    }

    fun resume() {
        view?.resumeTimers()
        if (view != null) timersPaused = false
        view?.onResume()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun open(cookieHeader: String) {
        cookies = cookieHeader
        // Creating the first WebView starts Chromium on the main thread (100–300ms):
        // let the app's first frame and the loading deck draw before that.
        awaitFrame()
        // Then a quiet moment, but not for long: while the app starts and the deck animates
        // the main thread is rarely idle, and this waited seconds (once, most of a minute).
        withTimeoutOrNull(100) {
            suspendCancellableCoroutine { cont ->
                Looper.myQueue().addIdleHandler { if (cont.isActive) cont.resume(Unit); false }
            }
        }
        loadWebSessionCookies(cookieHeader)

        val v = WebView(context.applicationContext)
        v.settings.javaScriptEnabled = true
        v.settings.domStorageEnabled = true
        // Ilay loads its own images for the cards; the hidden page doesn't
        // need to download any, which gets its posts on screen sooner.
        v.settings.blockNetworkImage = true
        // Keep navigation inside the hidden view, and skip what the page
        // doesn't need to list its posts: autoplaying videos (dozens of
        // streams) and fonts. Reddit's own scripts, checks and events load.
        v.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                val url = request?.url ?: return null
                return if (isSkippable(url)) EMPTY_RESPONSE() else null
            }

            override fun onPageFinished(view: WebView, url: String?) {
                if (this@RedditHomeLoader.view === view) loadFinishedAt = System.currentTimeMillis()
            }

            // The page couldn't load (offline, refused): next() stops waiting for it.
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: android.webkit.WebResourceError) {
                if (this@RedditHomeLoader.view === view && request.isForMainFrame) loadFailed = true
            }

            // The page's renderer died (crashed, or killed for memory). Unhandled,
            // Android kills Ilay with it; instead drop this page, and the next
            // Home load opens a new one.
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                if (this@RedditHomeLoader.view === view) {
                    this@RedditHomeLoader.view = null
                    cookies = null
                    if (timersPaused) {
                        view.resumeTimers()
                        timersPaused = false
                    }
                }
                view.destroy()
                return true
            }
        }
        // A real viewport, so the page lays out and "scroll to bottom" loads more.
        v.layout(0, 0, 1080, 2400)
        view = v
        // Don't wait for the whole page to load: next() reads posts as soon as
        // they're in the page.
        loadFailed = false
        loadFinishedAt = null
        v.loadUrl(HOME)
    }

    private suspend fun eval(js: String, timeout: Long = 2_000): String? {
        val v = view ?: return null
        // While the page is reloading, the WebView can drop a script's result
        // callback entirely; without a timeout that hung a refresh forever on
        // "Opening your Home…" (the deadline check never ran again).
        return withTimeoutOrNull(timeout) {
            suspendCancellableCoroutine { cont ->
                v.evaluateJavascript(js) { if (cont.isActive) cont.resume(it) }
            }
        }
    }

    private class PageRead(val posts: List<PagePost>, val signedOut: Boolean)

    /**
     * The posts on the page not read yet, or null while a reload is still showing the
     * previous page. It ran ten times a second over every post on the page, decoding
     * them all on the main thread: hundreds after a few batches, while you scrolled.
     * Now the page hands over only new ones ([markRead]), decoded off the main thread.
     */
    private suspend fun read(): PageRead? = try {
        // The 2s is for a reload, which can drop the callback. Once the page has loaded, its own
        // script inserting a batch can hold a read up for over 2s: timing out there threw the
        // read away and ran it again.
        val r = eval(READ_POSTS, if (loadFinishedAt == null) 2_000 else 5_000)
        if (r == null || r == "null") null
        else withContext(Dispatchers.Default) {
            // evaluateJavascript returns the script's string result JSON-quoted.
            val json = AppJson.parseToJsonElement(AppJson.parseToJsonElement(r).str() ?: "null")
            PageRead(
                posts = json["posts"].arr()?.mapNotNull { PagePost.parse(it) } ?: emptyList(),
                signedOut = json["signedOut"].isTrue(),
            )
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        PageRead(emptyList(), false) // page between documents
    }

    /**
     * Marks [ids] (t3_…) as read on the page, so the next read skips them. Only once
     * they've arrived here: a read whose result got lost reads them again (and
     * [seen] keeps them from counting twice).
     */
    private suspend fun markRead(ids: List<String>) {
        if (ids.isEmpty()) return
        val list = ids.joinToString(",") { "'" + it.filter { c -> c.isLetterOrDigit() || c == '_' } + "'" }
        eval("[$list].forEach(function(i){var e=document.getElementById(i);if(e)e.setAttribute('data-ilay-r','1');})")
    }

    private fun disposeNow() {
        val v = view
        view = null
        cookies = null
        showFewerIds = emptySet()
        v?.stopLoading()
        if (v != null && timersPaused) {
            v.resumeTimers()
            timersPaused = false
        }
        v?.destroy()
    }

    suspend fun dispose() = withContext(Dispatchers.Main) { busy.withLock { disposeNow() } }

    companion object {
        private const val HOME = "https://www.reddit.com/"

        /**
         * Whether reading Home gives up before any post appears, instead of waiting
         * out the 15s deadline (offline, a broken page): the page failed to load, or
         * finished loading 5s ago without a single post (posts come in its HTML).
         */
        internal fun givesUp(loadFailed: Boolean, finishedAt: Long?, now: Long): Boolean =
            loadFailed || (finishedAt != null && now - finishedAt >= 5_000)

        // Only downloads that never change what the feed shows: autoplaying
        // video and fonts. Reddit's own events must go through — Home learns
        // from them which posts were seen, and without them a refresh kept
        // serving the same feed.
        private val SKIP_HOSTS = setOf("v.redd.it", "packaged-media.redd.it", "fonts.gstatic.com")
        private val SKIP_EXT = listOf(".mp4", ".m3u8", ".mpd", ".m4s", ".ts", ".woff", ".woff2", ".ttf", ".webm")

        /** Video and fonts: not needed to read the feed's posts. */
        internal fun isSkippable(url: android.net.Uri): Boolean {
            val host = url.host?.lowercase() ?: return false
            if (host in SKIP_HOSTS) return true
            val path = url.path?.lowercase() ?: return false
            return SKIP_EXT.any { path.endsWith(it) }
        }

        @Suppress("FunctionName")
        private fun EMPTY_RESPONSE() = WebResourceResponse("text/plain", "utf-8", 204, "No Content", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))

        // The feed's posts, in page order, as cards: Reddit's site renders each
        // post as a <shreddit-post id="t3_…" post-title=… score=…> with its body
        // snippet, media preview and flair in named slots, and the
        // recommendation reason / "Show fewer" option on its ⋯ menu. Ads are
        // separate elements. signedOut: the page is the logged-out site (the
        // session expired). Only posts not marked read yet (data-ilay-r, see
        // markRead). Returns null while the previous document is still
        // showing during a reload. (Element and attribute names as of 2026-10.)
        private const val READ_POSTS = """
(function () {
  if (document.documentElement.getAttribute('data-ilay-old')) return null;
  var app = document.querySelector('shreddit-app');
  var signedOut = !!app && app.getAttribute('user-logged-in') !== 'true';
  var posts = Array.from(document.querySelectorAll('shreddit-post'))
    .filter(function (e) { return !e.hasAttribute('promoted') && !e.hasAttribute('data-ilay-r') && (e.id || '').indexOf('t3_') === 0; })
    .map(function (e) {
      function slot(n) { return e.querySelector('[slot="' + n + '"]'); }
      var media = slot('post-media-container');
      var img = media && media.querySelector('img');
      var body = slot('text-body');
      var flair = slot('post-flair');
      var credit = slot('credit-bar');
      var subIcon = credit && credit.querySelector('img');
      var menu = e.querySelector('shreddit-post-overflow-menu');
      var reason = '', fewer = false;
      try {
        var rc = JSON.parse((menu && menu.getAttribute('recommendation-context-json')) || '{}');
        // Recommended (not from a subscription): Reddit offers "Show fewer" on these.
        fewer = !!(rc && rc.recommendationSource) && rc.recommendationSource.indexOf('subscribed') !== 0;
        if (rc && rc.content && !rc.isContextHidden) {
          var doc = JSON.parse(rc.content.richtext || '{}').document || [];
          reason = doc.map(function (p) { return (p.c || []).map(function (c) { return c.t || ''; }).join(''); }).join(' ').trim();
        }
      } catch (x) {}
      return {
        id: e.id, title: e.getAttribute('post-title') || '',
        sub: e.getAttribute('subreddit-prefixed-name') || '', author: e.getAttribute('author') || '',
        subIcon: subIcon ? (subIcon.getAttribute('src') || '') : '',
        score: e.getAttribute('score') || '0', comments: e.getAttribute('comment-count') || '0',
        created: e.getAttribute('created-timestamp') || '', type: e.getAttribute('post-type') || '',
        permalink: e.getAttribute('permalink') || '', href: e.getAttribute('content-href') || '',
        domain: e.getAttribute('domain') || '',
        img: img ? (img.getAttribute('src') || '') : '',
        imgW: img ? (parseInt(img.getAttribute('width'), 10) || img.naturalWidth || 0) : 0,
        imgH: img ? (parseInt(img.getAttribute('height'), 10) || img.naturalHeight || 0) : 0,
        body: body ? (body.innerText || '').trim().slice(0, 400) : '',
        flair: flair ? (flair.innerText || '').trim() : '',
        nsfw: e.hasAttribute('nsfw'), spoiler: e.hasAttribute('spoiler'),
        reason: reason, fewer: fewer
      };
    });
  return JSON.stringify({ signedOut: signedOut, posts: posts });
})();
"""
    }
}

/** What the Home feed is showing (a strip under its sort bar says so, unless it's live). */
sealed interface HomeStatus {
    /** Your live Reddit Home, loaded at [at]. */
    data class Live(val at: Long) : HomeStatus

    /** The Home page saved at [at]: back after Android closed Ilay, or Home couldn't load. */
    data class Saved(val at: Long) : HomeStatus

    /** For You instead, because Home couldn't load; [signedOut]: the website sign-in expired. */
    data class FellBack(val signedOut: Boolean) : HomeStatus
}

/**
 * Full posts asked for while Reddit's page is still being read: each batch of ids as soon
 * as the page shows it, one request at a time. A page whose full posts are in when the read
 * ends is shown complete at once, rather than as page cards the full posts replace a moment
 * later (flair, icons and sizes changing under the reader).
 */
class EarlyFullPosts(
    private val scope: CoroutineScope,
    private val fetch: suspend (List<String>) -> List<Post>,
) {
    private val pending = ArrayList<String>()
    private val asked = HashSet<String>()
    private val got = HashMap<String, Post>() // by fullname
    private var failed = false
    private val inFlight = HashSet<Job>()

    /** When the first of them was asked for (debug timing). */
    @Volatile var firstAskedAt: Long? = null
        private set

    /** Each answer's posts, as they come (the first cards' pictures are warmed with them). */
    @Volatile var onArrive: ((List<Post>) -> Unit)? = null

    /** Asks for the posts (fullnames) not asked for yet. */
    fun add(ids: List<String>) {
        synchronized(this) { for (id in ids) if (asked.add(id)) pending.add(id) }
        pump()
    }

    private fun pump() {
        val jobs = ArrayList<Job>()
        synchronized(this) {
            while (inFlight.size < PARALLEL && !failed && pending.isNotEmpty()) {
                val batch = pending.take(CHUNK)
                repeat(batch.size) { pending.removeAt(0) }
                if (firstAskedAt == null) firstAskedAt = System.currentTimeMillis()
                lateinit var job: Job
                job = scope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
                    val result = runCatching { fetch(batch) }.getOrNull()
                    synchronized(this@EarlyFullPosts) {
                        if (result != null) for (p in result) got["t3_${p.id}"] = p else failed = true
                        inFlight.remove(job)
                    }
                    if (result != null) onArrive?.invoke(result)
                    pump()
                }
                inFlight.add(job)
                jobs.add(job)
            }
        }
        jobs.forEach { it.start() }
    }

    /** What [wait] found: the full posts in (by fullname), and whether every one was answered. */
    data class Answer(val posts: Map<String, Post>, val complete: Boolean)

    /**
     * The full posts in for [ids] after waiting at most [deadlineMs] for all of them, and
     * whether every one was answered. One the API leaves out (removed) is just absent; a
     * failed request leaves it incomplete. Reddit's page shows its first few posts well
     * before the rest, so even an incomplete answer usually has the cards on screen.
     */
    suspend fun wait(ids: List<String>, deadlineMs: Long): Answer {
        add(ids)
        val end = System.currentTimeMillis() + deadlineMs
        while (true) {
            synchronized(this) {
                if (failed) return Answer(HashMap(got), false)
                if (inFlight.isEmpty() && pending.isEmpty()) return Answer(HashMap(got), true)
            }
            if (System.currentTimeMillis() >= end) return synchronized(this) { Answer(HashMap(got), false) }
            delay(15)
        }
    }

    /** Stops asking: a refresh or a later page doesn't need them. */
    fun cancel() {
        val jobs = synchronized(this) {
            failed = true
            inFlight.toList().also { inFlight.clear() }
        }
        jobs.forEach { it.cancel() }
    }

    companion object {
        /**
         * At most this many posts per request, and this many requests at once: the page shows
         * ~25 posts at once after its first few, and one request for all of them took ~700 ms
         * (measured on iPhone), over the deadline; three of ~9 come back in about half that.
         */
        const val CHUNK = 9
        const val PARALLEL = 3
    }
}

/** A batch read from the page, with its full posts on their way. */
internal class HomeBatch(val page: List<PagePost>, val full: EarlyFullPosts)

/** Debug builds only: when each step of a Home page landed, to measure first paint. */
private fun homeTrace(step: String, started: Long) {
    if (com.bennybar.luli_for_reddit.BuildConfig.DEBUG) {
        android.util.Log.d("IlayHome", "$step +${System.currentTimeMillis() - started}ms")
    }
}

/** Experimental Reddit Home (headless WebView), falling back to For You. */
class RedditHomeEngine internal constructor(private val c: AppContainer, private val m: ForYouModule) {
    private val _progress = MutableStateFlow(0)

    /** Posts found so far while the first page loads (for the loading deck). */
    val progress: StateFlow<Int> = _progress

    /** What the Home feed shows now (live, saved page, For You fallback); null before the first load. */
    val status = MutableStateFlow<HomeStatus?>(null)

    private val _upgrades = MutableSharedFlow<List<Post>>(extraBufferCapacity = 8)

    /**
     * Full posts for cards first shown from the page alone (the feed swaps
     * them in by id, keeping its order).
     */
    val upgrades: SharedFlow<List<Post>> = _upgrades

    private val _showFewer = MutableStateFlow<Set<String>>(emptySet())

    /** Post ids (bare) Reddit offers "Show fewer posts like this" for. */
    val showFewerIds: StateFlow<Set<String>> = _showFewer

    private var loader: RedditHomeLoader? = null

    // This load fell back to For You (Reddit Home couldn't be read); paging
    // continues with For You until the next refresh.
    @Volatile private var fellBack = false
    @Volatile private var loadGen = 0 // bumped by each first-page Home load
    @Volatile private var savedFirst: List<Post>? = null // the saved first page, until the next batch joins it
    @Volatile private var homeEmpty = 0 // consecutive empty "more" batches from Reddit Home

    // The next batch, read ahead while the user scrolls the current one, with its full
    // posts asked for as it's read.
    private var prefetch: Deferred<HomeBatch>? = null
    private var prefetchFull: EarlyFullPosts? = null
    private var viewJob: Job? = null

    suspend fun page(after: String?, loaded: List<Post>): Listing<Post> {
        if (after == null) fellBack = false
        return if (fellBack) m.engine.page(after, loaded) else homePage(after, loaded)
    }

    private suspend fun homePage(after: String?, loaded: List<Post>): Listing<Post> {
        val firstPage = after == null
        val started = System.currentTimeMillis()
        try {
            val store = c.secureStore
            if (store.authMode() != "web") throw IllegalStateException("Reddit Home needs website sign-in")
            // With a current token_v2: an expired one fails the first load after a while away.
            val cookie = c.client.freshWebCookie() ?: ""
            val l = loader ?: RedditHomeLoader(c.context).also { loader = it }
            if (firstPage) {
                loadGen++
                savedFirst = null
                _progress.value = 0
                prefetch?.cancel()
                prefetch = null
                prefetchFull?.cancel()
                prefetchFull = null
            }
            val ahead = if (firstPage) null else prefetch?.takeIf { !it.isCancelled }?.let { runCatching { it.await() }.getOrNull() }
            val page: List<PagePost>
            val full: EarlyFullPosts
            if (firstPage) {
                val f = earlyFullPosts()
                full = f
                // The first cards' pictures (icon, photo, poster) load while the deck still
                // shows: from the page's posts as soon as it shows them, then from their full
                // posts. They were only asked for once the cards had landed.
                val firstIds = java.util.Collections.synchronizedList(ArrayList<String>())
                f.onArrive = { posts -> warm(posts.filter { firstIds.contains(it.fullname) }) }
                page = l.next(restart = true, cookieHeader = cookie, firstTarget = 1, onProgress = { n -> _progress.value = n }, onPosts = { posts ->
                    if (f.firstAskedAt == null) homeTrace("first posts read", started)
                    val first = posts.take((WARMED_CARDS - firstIds.size).coerceAtLeast(0))
                    firstIds += first.map { it.id }
                    warm(first.map { it.toPost() })
                    f.add(posts.map { it.id })
                })
                homeTrace("page read (${page.size})", started)
            } else if (ahead != null) {
                page = ahead.page
                full = ahead.full
            } else {
                val f = earlyFullPosts()
                full = f
                page = l.next(restart = false, cookieHeader = cookie, onPosts = { posts -> f.add(posts.map { it.id }) })
            }
            prefetch = null
            prefetchFull = null
            if (page.isEmpty()) {
                full.cancel()
                if (firstPage) throw IllegalStateException("No posts found on Reddit Home")
                // One empty batch can just be the page still setting up its "load
                // more"; only two in a row end the feed.
                return Listing(emptyList(), after = if (++homeEmpty >= 2) null else "home")
            }
            homeEmpty = 0
            _showFewer.value = l.showFewerIds
            // The full posts (media, video, flair, NSFW) were asked for while the page was
            // read: when they're in within a moment, the cards come complete at once. Else
            // cards straight from the page now, and the full posts in the background.
            val gen = loadGen
            val user = c.session.username
            // The first page is now the page's first 3 posts, on screen at once: a little longer
            // for their full posts, so they don't paint from the page and then change.
            val (got, complete) = full.wait(page.map { it.id }, if (firstPage) FIRST_FULL_POSTS_DEADLINE_MS else FULL_POSTS_DEADLINE_MS)
            // The ones in (the first few, which the page shows well before the rest: the
            // cards on screen) come complete; page cards for the others, which the requests
            // in flight complete a moment later, below the fold.
            val cards = page.map { p -> got[p.id]?.let { withCard(it, p) } ?: p.toPost() }
            if (complete) {
                homeTrace("full posts ready", started)
                if (user.isNotEmpty() && c.session.username == user && gen == loadGen) {
                    saveHome(user, page.mapNotNull { p -> got[p.id]?.let { withCard(it, p) } }, firstPage)
                }
            } else {
                homeTrace("full posts in: ${got.size}/${page.size}", started)
                c.scope.launch { upgrade(page, firstPage, gen, early = full) }
            }
            // Read the next batch ahead, its full posts too, so reaching the end doesn't
            // wait and the next page comes complete.
            val next = earlyFullPosts()
            prefetchFull = next
            prefetch = c.scope.async {
                HomeBatch(l.next(restart = false, cookieHeader = cookie, onPosts = { posts -> next.add(posts.map { it.id }) }), next)
            }
            homeTrace("painted (${cards.size})", started)
            if (firstPage) {
                trackLoad("ok", cards.size, started)
                status.value = HomeStatus.Live(System.currentTimeMillis())
            }
            return Listing(cards, after = "home")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!firstPage) throw e // a failed page keeps its cursor; retry
            // Reddit changed its page, the session expired, or the site refused:
            // show For You rather than an empty feed, and say so.
            fellBack = true
            trackLoad(if (e is HomeSignedOutException) "signin_expired" else "fell_back", 0, started)
            status.value = HomeStatus.FellBack(signedOut = e is HomeSignedOutException)
            return m.engine.page(null, loaded)
        }
    }

    /** One Blend read of your Reddit Home. */
    sealed interface BlendResult {
        /** Full posts, in Reddit's order. */
        data class Posts(val posts: List<Post>) : BlendResult
        /** Home had nothing new this time (the page may still be setting up). */
        data object Empty : BlendResult
        /** A network or page error: worth trying again on the next page. */
        data object Failed : BlendResult
        /** No website sign-in, or it expired: Blend is For You until you sign in. */
        data object SignedOut : BlendResult
    }

    /** What Blend's Home source is doing, for the Blend header. */
    sealed interface BlendState {
        data object Loading : BlendState
        /** [count] Reddit Home posts placed in this feed so far. */
        data class Included(val count: Int) : BlendState
        data class Unavailable(val signedOut: Boolean) : BlendState
    }

    val blendState = MutableStateFlow<BlendState?>(null)

    // Blend reads run on the app scope (a page may stop waiting for one; it
    // keeps going and the next page takes it), so they're tracked here and
    // cancelled on refresh, when the feed closes and on account changes; a
    // result from before that ([blendGen]) is thrown away.
    @Volatile private var blendGen = 0
    private var blendPending: Deferred<BlendResult>? = null // being read for the next page
    private var blendActive: Deferred<BlendResult>? = null // handed to the page being built
    // Home didn't open for Blend: not asked again until the next refresh (each
    // retry used to wait out the whole read again).
    @Volatile private var blendDown = false

    /** Stops every Blend read (refresh, feed closed, account change). */
    fun cancelBlend() {
        blendGen++
        blendPending?.cancel()
        blendActive?.cancel()
        blendPending = null
        blendActive = null
    }

    /**
     * The Home read for this page: a fresh one on the first page (older reads
     * are cancelled), else the one already loading in the background.
     */
    fun blendBatch(first: Boolean): Deferred<BlendResult> {
        if (first) {
            cancelBlend()
            blendDown = false
        }
        if (blendDown) return CompletableDeferred(BlendResult.Failed)
        val pending = blendPending
        blendPending = null
        val gen = blendGen
        val batch = if (!first && pending != null) pending else c.scope.async { blendCandidates(first, gen) }
        blendActive = batch
        return batch
    }

    /** The page stopped waiting for [batch]: the next page takes it. */
    fun blendKeep(batch: Deferred<BlendResult>) {
        blendPending = batch
    }

    /** A batch arrived: start reading the next one now, so the next page doesn't wait. */
    fun blendPrefetch() {
        val gen = blendGen
        blendPending = c.scope.async { blendCandidates(first = false, gen = gen) }
    }

    /**
     * One read of your Reddit Home as full posts (Reddit's "why" kept as
     * their reason), for For You to rank with everything else.
     */
    private suspend fun blendCandidates(first: Boolean, gen: Int): BlendResult {
        val user = c.session.username
        return try {
            val store = c.secureStore
            if (store.authMode() != "web") return BlendResult.SignedOut
            // With a current token_v2: an expired one fails the first load after a while away.
            val cookie = c.client.freshWebCookie() ?: ""
            val l = loader ?: RedditHomeLoader(c.context).also { loader = it }
            val page = l.next(restart = first, cookieHeader = cookie)
            if (gen != blendGen || c.session.username != user) return BlendResult.Failed // superseded
            if (page.isEmpty()) return BlendResult.Empty
            _showFewer.value = l.showFewerIds
            val full = c.repository.getPostsByIds(page.map { it.id })
            if (gen != blendGen || c.session.username != user) return BlendResult.Failed
            // Each keeps what its page card had (as Home's cards do): Reddit's reason, and the photo.
            val cards = page.associateBy { it.id.removePrefix("t3_") }
            BlendResult.Posts(full.map { p -> cards[p.id]?.let { withCard(p, it) } ?: p })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: HomeSignedOutException) {
            BlendResult.SignedOut
        } catch (_: HomeUnavailableException) {
            if (gen == blendGen) blendDown = true
            BlendResult.Failed
        } catch (_: Exception) {
            BlendResult.Failed
        }
    }

    /** Anonymous: whether a Home load worked, how many posts and how long (coarse ranges). */
    private fun trackLoad(outcome: String, posts: Int, started: Long) {
        val ms = System.currentTimeMillis() - started
        val seconds = when {
            ms < 2_000 -> "<2"
            ms < 5_000 -> "2-5"
            ms < 10_000 -> "5-10"
            else -> "10+"
        }
        Analytics.track("home_loaded", mapOf("outcome" to outcome, "posts" to Analytics.bucket(posts, 0, 9), "seconds" to seconds))
    }

    /** Fetches the full posts for [page] and hands them to the feed. */
    private suspend fun upgrade(page: List<PagePost>, firstPage: Boolean, gen: Int, early: EarlyFullPosts? = null) {
        // The account these cards belong to: a switch mid-request must not give
        // its posts (or its saved Home page) to the next account. Likewise a
        // newer Home load ([gen]) makes these cards old: an upgrade finishing
        // after it must not overwrite the newer cards or saved page.
        val user = c.session.username
        fun stale() = c.session.username != user || gen != loadGen
        // A failed fetch left cards without media (empty galleries); try again
        // a couple of times before leaving them as they are.
        var full: List<Post>? = null
        // The requests already in flight first, not the same posts asked for again (that
        // came about a second later than they did).
        if (early != null) {
            val (got, complete) = early.wait(page.map { it.id }, 15_000L)
            if (complete) full = page.mapNotNull { got[it.id] }
        }
        for (wait in listOf(0L, 2_000L, 5_000L)) {
            if (full != null) break
            delay(wait)
            full = runCatching { c.repository.getPostsByIds(page.map { it.id }) }.getOrNull()
            if (full != null || stale()) break
        }
        if (full == null || stale()) return
        val byId = page.associateBy { it.id.removePrefix("t3_") }
        val posts = full.map { p -> byId[p.id]?.let { withCard(p, it) } ?: p }
        _upgrades.emit(posts)
        if (user.isNotEmpty()) saveHome(user, posts, firstPage)
    }

    /**
     * Saves the Home page for a restore or a failed load: the first page, then once more
     * with the batch after it, since the first page is only the 3 posts the page has at once.
     */
    private fun saveHome(user: String, posts: List<Post>, firstPage: Boolean) {
        val all = if (firstPage) posts else (savedFirst ?: return) + posts
        savedFirst = if (firstPage) posts else null
        launchIo { saveForYouPage(c.context, user, all, c.repository::rawPost, feed = "home") }
    }

    /** The full post [p] keeping what its page [card] had: Reddit's reason, and the photo. */
    private fun withCard(p: Post, card: PagePost): Post {
        // The card keeps the photo it already showed (the page's copy of the same
        // picture): Reddit's own preview URL differs, so the card loaded it again. A
        // gallery shows it under its first image until that loads.
        // Not a spoiler / NSFW card's: that's the blurred copy.
        val keep = card.image.takeUnless { card.nsfw || card.spoiler }
        return p.copy(feedReason = card.reason ?: p.feedReason, previewMedUrl = keep ?: p.previewMedUrl)
    }

    private fun earlyFullPosts() = EarlyFullPosts(c.scope) { ids -> c.repository.getPostsByIds(ids) }

    /** Into Coil's caches, as the cards will ask for them: the photo at the feed's width, and the icon. */
    private fun warm(posts: List<Post>) {
        if (posts.isEmpty()) return
        val s = com.bennybar.luli_for_reddit.app.settings.value
        val loader = coil3.SingletonImageLoader.get(c.context)
        val width = c.context.resources.displayMetrics.widthPixels
        for (p in posts) {
            com.bennybar.luli_for_reddit.feature.feed.feedImageUrl(p, s)?.let { url ->
                loader.enqueue(
                    coil3.request.ImageRequest.Builder(c.context).data(url)
                        .size(coil3.size.Size(coil3.size.Dimension(width), coil3.size.Dimension.Undefined)).build(),
                )
            }
            p.subredditIcon?.takeIf { s.subredditIcons && !s.subredditIconsHidden }?.let { loader.enqueue(coil3.request.ImageRequest.Builder(c.context).data(it).build()) }
        }
    }

    private fun launchIo(block: suspend () -> Unit) = c.scope.launch(Dispatchers.IO) { block() }

    companion object {
        /** How long a page waits, once read, for full posts still on their way before it shows the page's own cards instead. */
        const val FULL_POSTS_DEADLINE_MS = 500L
        const val FIRST_FULL_POSTS_DEADLINE_MS = 1_000L

        /** How many of the first cards get their pictures warmed while the deck shows. */
        const val WARMED_CARDS = 4
    }

    /**
     * The user is looking at [postId] in Ilay: follow it in the hidden page so
     * Reddit's "seen" tracking matches (debounced; skipped while loading).
     */
    fun viewing(postId: String) {
        val l = loader ?: return
        viewJob?.cancel()
        viewJob = c.scope.launch {
            delay(800)
            l.scrollTo("t3_$postId")
        }
    }

    /** "Show fewer posts like this" on reddit.com for [post]. True if Reddit took it. */
    suspend fun showFewer(post: Post): Boolean {
        val l = loader ?: return false
        val ok = runCatching { l.showFewer(post.fullname) }.getOrDefault(false)
        _showFewer.update { it - post.id }
        return ok
    }

    /** The app went to the background / came back: pause the hidden page meanwhile. */
    fun onAppBackground() {
        loader?.pause()
    }

    fun onAppForeground() {
        loader?.resume()
    }

    /** The last Home page, minus posts opened since, while the fresh one loads. */
    suspend fun cachedFirstPage(): Listing<Post>? {
        val user = c.session.username
        if (user.isEmpty()) return null
        val posts = loadForYouPage(c.context, user, c.history.ids.value, feed = "home") ?: return null
        return Listing(posts, after = null)
    }

    suspend fun cachedFirstPageTime(): Long? = c.session.username.takeIf { it.isNotEmpty() }?.let { savedPageTime(c.context, it, "home") }

    /** Closes the hidden browser (the feed went away). */
    fun dispose() {
        cancelBlend()
        prefetch?.cancel()
        prefetch = null
        _showFewer.value = emptySet()
        val l = loader ?: return
        loader = null
        c.scope.launch { l.dispose() }
    }
}
