package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.runtime.Immutable
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.foryou.HomeStatus
import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.data.TopTime
import com.bennybar.luli_for_reddit.model.Listing
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.ui.friendlyError
import com.bennybar.luli_for_reddit.settings.postsTabKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@Immutable
data class FeedState(
    val posts: List<Post>,
    val sort: PostSort,
    val time: TopTime,
    val after: String? = null,
    val loadingMore: Boolean = false,
    val moreFailed: Boolean = false, // the last next-page request failed: the footer offers Retry
    val hasPending: Boolean = false, // a fresh page is staged behind a "New posts" pill
    // The posts already read when they were loaded: For You's "Hide opened posts" hides only
    // these, so a post read while the list is up (Mark read on scroll) stays until the next
    // load, and scrolling back up finds it (#490).
    val readAtLoad: Set<String> = emptySet(),
    // Posts Reddit sent for this list, read and filtered ones included, and how many the
    // list may look through for posts to show before it stops and asks (#492).
    val lookedAt: Int = 0,
    val lookUntil: Int = LOOK_STEP,
    val lookStep: Int = LOOK_STEP,
) {
    val hasMore: Boolean get() = !after.isNullOrEmpty()

    /** Twice as far as the last time, up to [LOOK_STEP_MAX] posts a tap: 1,000, 2,000, 4,000. */
    fun lookingFurther(): FeedState {
        val step = (lookStep * 2).coerceAtMost(LOOK_STEP_MAX)
        return copy(lookStep = step, lookUntil = lookedAt + step)
    }

    /** [more] appended as the next page; those of them already in [read] count as read when loaded. */
    fun plusPage(more: List<Post>, after: String?, read: Set<String>): FeedState {
        // A post the list already has keeps what it was: read since it showed, it stays.
        val had = posts.mapTo(HashSet()) { it.id }
        val readNow = more.mapNotNullTo(HashSet()) { p -> p.id.takeIf { it in read && it !in had } }
        return copy(posts = posts + more, after = after, loadingMore = false, readAtLoad = if (readNow.isEmpty()) readAtLoad else readAtLoad + readNow)
    }
}

/** The feed's async state (Riverpod's AsyncValue<FeedState>). */
sealed interface FeedUi {
    data object Loading : FeedUi
    data class Error(val error: Throwable) : FeedUi
    data class Data(val state: FeedState) : FeedUi
}

/** Paging cursor of a page restored from disk (it has no real cursor). */
private const val RESTORED_PAGE = "restored"

/**
 * When read or filtered posts leave a list (almost) empty, it fetches on to find some, up to
 * this many posts at a time (#492): with everything read it went back through all of them,
 * a thousand posts, 100 at a time, for well over a minute.
 */
const val LOOK_STEP = 500
const val LOOK_STEP_MAX = 4000

/**
 * Feed for the frontpage (key == ""), a subreddit (key == name) or a
 * multireddit (key == "m::username::multiname"). Owned by [FeedModule], so it
 * outlives the screen (back navigation repaints instantly).
 */
/** How long a reload on coming back waits before trying again, each time (#393). */
private val RETRY_WAITS = listOf(3_000L, 10_000L)

/** A plain feed's last try: how long one request may take before it's asked once more (#492). */
private const val LAST_TRY_REQUEST_LIMIT = 15_000L

/** How old a community's saved first page may be to be shown while it loads (#512). */
private const val PAINT_SAVED_PAGE_FOR = 3 * 60 * 60_000L

class FeedController(val key: String) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _ui = MutableStateFlow<FeedUi>(FeedUi.Loading)
    val ui: StateFlow<FeedUi> = _ui

    private val subreddit: String? get() = key.ifEmpty { null }
    private val repo get() = app.repository

    // A subreddit can have its own default (#60), set in its About sheet.
    private val ownSort = app.settings.value.subredditSorts[key.lowercase()]
    var sort: PostSort = ownSort?.sort ?: app.settings.value.defaultSort
        private set
    var time: TopTime = ownSort?.time ?: TopTime.DAY
        private set
    private var started = false
    private var cacheConsulted = false
    private var showingCache = false // a cached page is on screen, fresh one in flight
    // The load gave up on Reddit and shows the saved page: it tries again when Android reports
    // a network (#428), rather than waiting for the keep time or a pull.
    @Volatile private var onSavedCopy = false
    // The network there was when a feed on its saved page began to watch: Android reports it at
    // once, and with it up and Reddit failing, loading again only failed again (three more tries).
    @Volatile private var networkAtWatch: android.net.Network? = null
    private val networkBack = object : android.net.ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: android.net.Network) {
            if (network == networkAtWatch) {
                networkAtWatch = null
                return
            }
            scope.launch(Dispatchers.Main) {
                if (onSavedCopy && !isBuilding && current != null) {
                    log("the network is back: loading again")
                    rebuild(showLoading = false, retry = true)
                }
            }
        }
    }
    private var paintedCache: Listing<Post>? = null // that page, kept while the load tries again (#393)
    // The cached page on screen was scrolled: its fresh page waits behind "New posts"
    // rather than replacing the list under the finger.
    private var scrolledOverCache = false

    // Bumped whenever the list is replaced (load, refresh, sort, "New posts"),
    // so a page that was in flight for the old list is dropped, not appended.
    private var generation = 0
    // The generation the last next-page request was made in (see rebuild's failure).
    private var moreGeneration = 0
    private var lastLoaded = 0L
    private var buildJob: Job? = null

    /** A multireddit feed key looks like `m::username::multiname`. */
    private val multi: Pair<String, String>? = run {
        if (!key.startsWith("m::")) return@run null
        val parts = key.split("::")
        if (parts.size != 3) null else parts[1] to parts[2]
    }

    private val isFrontpage get() = key.isEmpty()

    /**
     * When Ilay was last sent to the background, for "Refresh feed on open" (#312):
     * coming back after [AWAY] or more loads a new frontpage. Returning from a post
     * isn't coming back, and neither is a quick look at another app.
     */
    object AppAway {
        private const val AWAY = 60_000L
        private var since = 0L
        private var back = 0L

        init {
            androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
                override fun onStop(owner: androidx.lifecycle.LifecycleOwner) {
                    since = System.currentTimeMillis()
                    FeedLog.add("left the app")
                }
                override fun onStart(owner: androidx.lifecycle.LifecycleOwner) {
                    back = System.currentTimeMillis()
                    if (since > 0) FeedLog.add("back in the app after ${ago(back - since)}")
                    // Away a minute or more: the connections kept from before may have been cut
                    // silently while the phone slept, and a request on one just waited, up to the
                    // 30s read timeout, while a pull (a new request) came at once (#428). Idle ones
                    // only; nothing new is asked of Reddit.
                    // Off the main thread: closing a secure socket can write to the network, which
                    // Android doesn't allow there (#435).
                    if (since > 0 && back - since >= AWAY) app.scope.launch(Dispatchers.IO) {
                        runCatching { com.bennybar.luli_for_reddit.core.net.Http.client.connectionPool.evictAll() }
                    }
                }
            })
        }

        /** Just came back to the app (this resume is that return, not one from a post). */
        fun justBack(): Boolean = since > 0 && System.currentTimeMillis() - back < 3_000

        /** Starts watching (on the main thread, before the app first leaves). */
        fun watch() = Unit

        /** Back in the app, with the setting on, after leaving it since [loadedAt] for a minute or more. */
        fun backAfter(loadedAt: Long): Boolean =
            app.settings.value.refreshFeedOnOpen && since > loadedAt && back - since >= AWAY
    }

    /** How long a loaded frontpage is kept before returning to it loads a new one (Settings → Keep feed for). */
    private val keepMillis get() = app.settings.value.feedKeepMinutes * 60_000L
    // With the Posts tab on r/all (Settings) the frontpage is a plain pushed page.
    private val forYou get() = isFrontpage && !app.settings.value.postsTabAll && app.settings.value.forYouFeed

    /** For You with your Reddit Home blended in (it reads Home in the hidden browser too). */
    private val blendOn: Boolean
        get() {
            val s = app.settings.value
            return forYou && s.blendHome && s.redditHomeAllowed
        }

    /** Experimental Reddit Home (opt-in after a risk warning in Settings). */
    private val redditHome: Boolean
        get() {
            val s = app.settings.value
            return isFrontpage && !s.postsTabAll && s.redditHomeAllowed && s.redditHomeFeed
        }

    private val current: FeedState? get() = (_ui.value as? FeedUi.Data)?.state

    /** Settings › Feed › Feed activity (#470): each feed's loads, for a "didn't refresh" report. */
    private fun log(text: String) {
        val m = multi
        val name = when {
            !isFrontpage -> (if (m != null) "m/${m.second}" else "r/$key") + " ${sort.label}"
            redditHome -> "Reddit Home"
            blendOn -> "Blend"
            forYou -> "For You"
            else -> "Home ${sort.label}"
        }
        FeedLog.add("$name: $text")
    }

    // The frontpage watches the network all along; another feed only while it shows its saved
    // page (#470: a community feed opened before the network was up kept it until a pull).
    // Not for good: a feed dropped from FeedModule's cache is never disposed.
    private var watchingNetwork = false
    private fun watchNetwork(on: Boolean) {
        if (isFrontpage || on == watchingNetwork) return
        watchingNetwork = on
        runCatching {
            val cm = app.context.getSystemService(android.net.ConnectivityManager::class.java)
            if (on) {
                networkAtWatch = cm.activeNetwork
                cm.registerDefaultNetworkCallback(networkBack)
            } else {
                cm.unregisterNetworkCallback(networkBack)
            }
        }
    }

    /** The post Browse media (#103) was on when it closed: the list scrolls to it, then clears it. */
    val browsedTo = MutableStateFlow<String?>(null)

    /** After the Hide read posts button (#493): the post the list goes to once it shows without them. */
    var afterHideRead: String? = null

    /**
     * Home and For You open with the shuffling deck and deal their cards in,
     * rather than painting the last saved page and then swapping it out.
     */
    val deckMode: Boolean get() = redditHome || forYou

    init {
        // Every feed, not only the frontpage: with a favorite shown on Home (#311) there may
        // be no frontpage feed, and "Refresh feed on open" first heard of the app leaving
        // when it was asked, on the way back.
        AppAway.watch()
        if (isFrontpage) runCatching { app.context.getSystemService(android.net.ConnectivityManager::class.java).registerDefaultNetworkCallback(networkBack) }
        // Reddit Home deals its cards straight from the page; the full posts
        // (media, video, NSFW…) arrive moments later and replace them in place.
        if (isFrontpage) scope.launch {
            app.forYou.redditHome.upgrades.collect { full ->
                val byId = full.associateBy { it.id }
                val cur = current ?: return@collect
                if (cur.posts.none { it.id in byId }) return@collect
                _ui.value = FeedUi.Data(cur.copy(posts = cur.posts.map { byId[it.id] ?: it }))
            }
        }
    }

    /** First use: builds the feed (Riverpod builds a provider on first watch). */
    fun start() {
        if (started) return
        started = true
        log(if (app.restoredProcess) "opened after Android had ended the app" else "opened")
        if (app.restoredProcess && deckMode) {
            app.restoredProcess = false // once; a later frontpage (account switch) loads normally
            restoreOrBuild()
        } else {
            // A fresh start tries again too: the network may not be up yet (#393).
            rebuild(showLoading = deckMode, retry = true)
        }
    }

    /**
     * Back after Android killed the app in the background: Home / For You show
     * the page saved with the last load if it's younger than the "Keep feed for" time,
     * exactly as if the app had stayed open; otherwise they load as usual.
     */
    private fun restoreOrBuild() {
        _ui.value = FeedUi.Loading
        buildJob = scope.launch {
            val savedAt = runCatching {
                if (redditHome) app.forYou.redditHome.cachedFirstPageTime() else app.forYou.engine.cachedFirstPageTime()
            }.getOrNull()
            // "Refresh feed on open" (#312): a new feed, painted from the saved page first (build).
            val keep = !app.settings.value.refreshFeedOnOpen
            val page = if (keep && savedAt != null && System.currentTimeMillis() - savedAt < keepMillis) cachedFirstPage() else null
            if (page != null) {
                lastLoaded = savedAt!!
                log("showing the page saved ${ago(System.currentTimeMillis() - savedAt)} ago (Keep feed for ${app.settings.value.feedKeepMinutes} min)")
                if (redditHome) app.forYou.redditHome.status.value = HomeStatus.Saved(savedAt)
                // The saved page has no paging cursor: mark it so reaching its
                // end fetches more (see loadMore) instead of stopping there.
                _ui.value = FeedUi.Data(FeedState(page.items, sort, time, page.after ?: RESTORED_PAGE, readAtLoad = app.history.ids.value))
            } else {
                // Tries again too (#442): this is the morning open after Android ended the app
                // overnight, when the network may not be up yet. With one try, a failure showed
                // last night's saved page as if it were a load, kept for the "Keep feed for" time.
                rebuild(showLoading = true, retry = true)
            }
        }
    }

    /**
     * Returning to the frontpage (from a post, or the app from the
     * background): it keeps its posts for the "Keep feed for" time; after that it loads
     * anew, as on a fresh launch. Pull-to-refresh is the way to replace it
     * sooner.
     */
    fun refreshIfExpired() {
        if (isBuilding || current == null) {
            if (AppAway.justBack()) log(if (isBuilding) "back to the feed: a load is already running" else "back to the feed: nothing loaded yet")
            return
        }
        val age = System.currentTimeMillis() - lastLoaded
        if (age < keepMillis && !AppAway.backAfter(lastLoaded)) {
            if (AppAway.justBack()) {
                val onOpen = if (app.settings.value.refreshFeedOnOpen) "on" else "off"
                log("back to the feed: loaded ${ago(age)} ago, kept (Keep feed for ${app.settings.value.feedKeepMinutes} min, Refresh feed on open $onOpen)")
            }
            return
        }
        log("back to the feed: loaded ${ago(age)} ago, loading new posts")
        rebuild(showLoading = deckMode, retry = true)
    }

    fun dispose() {
        if (isFrontpage) runCatching { app.context.getSystemService(android.net.ConnectivityManager::class.java).unregisterNetworkCallback(networkBack) }
        watchNetwork(false)
        if (isFrontpage) app.forYou.redditHome.dispose()
        scope.cancel()
    }

    /**
     * "Hide read posts": drops posts already in history as each page arrives.
     * Filtering when fetched rather than live keeps a post you've just read
     * (or scrolled past) from vanishing under you; the next load skips it.
     * It covers For You too (#148); For You's own option hides them at the next
     * load too (FeedState.readAtLoad, #490). Reddit Home is left as Reddit sends it. Feeds only (front page,
     * custom feeds) unless "Also in subreddits" is on: browsing one subreddit
     * you often want to see what you've read.
     */
    private fun dropRead(listing: Listing<Post>): Listing<Post> {
        val s = app.settings.value
        if (redditHome || !s.hideReadPosts) return listing
        // The feed the Posts tab shows (r/all with that setting) counts as the front page here.
        val subreddit = key.isNotEmpty() && !key.startsWith("m::") && key != s.postsTabKey
        if (subreddit && !s.hideReadInSubreddits) return listing
        val read = app.history.ids.value
        if (read.isEmpty()) return listing
        return Listing(listing.items.filter { it.id !in read }, listing.after, listing.fromCache)
    }

    /**
     * The Hide read posts floating button (#99): takes the posts already in
     * history off the list on screen, here only (Reddit isn't told). Returns
     * the list as it was, for Undo; null when none of them was read.
     */
    fun hideRead(): List<Post>? {
        val cur = current ?: return null
        val read = app.history.ids.value
        val kept = cur.posts.filter { it.id !in read }
        if (kept.size == cur.posts.size) return null
        _ui.value = FeedUi.Data(cur.copy(posts = kept))
        return cur.posts
    }

    /** Undo of [hideRead]: the list as it was, plus any posts loaded since. */
    fun unhideRead(before: List<Post>) {
        val cur = current ?: return
        val had = before.mapTo(HashSet()) { it.id }
        _ui.value = FeedUi.Data(cur.copy(posts = before + cur.posts.filter { it.id !in had }))
    }

    /** The last page kept under 40% of its posts once read ones were hidden (#408). */
    private var thinPages = false

    /**
     * [big]: the list shows few of the posts it has (filters, hidden communities): the next
     * pages come 100 at a time rather than 25, one request in place of four (#408).
     */
    private suspend fun fetch(after: String? = null, big: Boolean = false, requestLimit: Long? = null): Pair<Listing<Post>, Int> {
        // Only past the first page: the first one's cached copy is filed under 25.
        val limit = if (after != null && (big || thinPages)) 100 else 25
        val raw = fetchRaw(after, limit, requestLimit)
        var looked = raw.items.size
        var page = dropRead(raw)
        thinPages = raw.items.isNotEmpty() && page.items.size * 10 < raw.items.size * 4
        // A page that was all read comes back empty, and an empty page never
        // asks for the next one: try a few more before giving up.
        var tries = 0
        while (page.items.isEmpty() && page.after != null && tries++ < 3) {
            val next = fetchRaw(page.after, 100, requestLimit)
            looked += next.items.size
            page = dropRead(next)
        }
        // A post you voted on, saved or opened keeps its own copy of the score, comment count
        // and saved state (PostOverrides): Reddit's fresh one replaces it, or the card showed
        // them as they were then. Not For You or Home: a page of theirs can carry a copy
        // fetched with an earlier page, older than a vote made since.
        if (!page.fromCache && !deckMode) {
            val overridden = app.postOverrides.state.value
            if (overridden.isNotEmpty()) for (p in page.items) if (p.id in overridden) app.postOverrides.syncFromServer(p)
        }
        return page to looked
    }

    /** [requestLimit]: how long this one request may take, else it fails as too slow (see [rebuild]). */
    private suspend fun fetchRaw(after: String?, limit: Int = 25, requestLimit: Long? = null): Listing<Post> {
        val loaded = current?.posts ?: emptyList()
        // Reddit Home (falls back to For You itself, with a notice) and For
        // You are ranked/loaded by the For You module.
        if (redditHome) return app.forYou.redditHome.page(after, loaded)
        if (forYou) return app.forYou.engine.page(after, loaded)
        val m = multi
        suspend fun get() = if (m != null) repo.getMultiPosts(m.first, m.second, sort = sort, time = time, after = after, limit = limit)
            else repo.getPosts(subreddit = subreddit, sort = sort, time = time, after = after, limit = limit)
        if (requestLimit == null) return get()
        val started = System.currentTimeMillis()
        kotlinx.coroutines.withTimeoutOrNull(requestLimit) { get() }?.let { page ->
            // In Feed activity, so a slow load shows which request held it up (#492).
            val took = System.currentTimeMillis() - started
            if (took >= 3_000) log("slow answer: ${page.items.size} posts in ${took / 1000} s")
            return page
        }
        if (requestLimit < LAST_TRY_REQUEST_LIMIT) throw java.io.IOException("Reddit took too long to answer")
        log("no answer in ${requestLimit / 1000} s: asking again")
        return kotlinx.coroutines.withTimeoutOrNull(requestLimit) { get() } ?: throw java.io.IOException("Reddit took too long to answer")
    }

    /** [maxAgeMillis]: a community's saved page older than that isn't used (Home's have their own times). */
    private suspend fun cachedFirstPage(maxAgeMillis: Long? = null): Listing<Post>? {
        // The last Home / For You page, minus posts opened since, while the
        // fresh one loads.
        if (redditHome) return runCatching { app.forYou.redditHome.cachedFirstPage() }.getOrNull()
        if (forYou) return runCatching { app.forYou.engine.cachedFirstPage() }.getOrNull()?.let(::dropRead)
        if (multi != null) return null
        return try {
            repo.cachedPosts(subreddit = subreddit, sort = sort, time = time, maxAgeMillis = maxAgeMillis)?.let(::dropRead)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    /** [lastTry] false: Reddit's saved copy instead of an answer throws, so [rebuild] tries again (#393). */
    private suspend fun build(lastTry: Boolean = true, requestLimit: Long? = null): FeedState {
        generation++
        // Paint the last cached page straight away on a cold open, before the
        // network answers: parsing a page costs milliseconds, the request costs
        // hundreds. Only once per feed — a refresh or sort change already has
        // intent behind it and shouldn't flash an older page.
        var cached: Listing<Post>? = null
        // In deck mode the saved page is only a fallback for a failed load, so
        // it's read only then (it used to delay every load by a disk read).
        if (!cacheConsulted && !deckMode) {
            cacheConsulted = true
            // Not a page saved days ago (#512): it looked like the feed, and scrolling it kept
            // the new posts behind "New posts". The loading view shows instead.
            cached = cachedFirstPage(maxAgeMillis = PAINT_SAVED_PAGE_FOR)
            paintedCache = cached
            if (cached != null) {
                showingCache = true
                scrolledOverCache = false
                _ui.value = FeedUi.Data(FeedState(cached.items, sort, time, cached.after, readAtLoad = app.history.ids.value))
            }
        }
        // A try after the saved page was painted: it's still the one on screen.
        if (cached == null && showingCache) cached = paintedCache
        val shownBefore = current?.posts?.mapTo(HashSet()) { it.id }
        // Retry once: a cold-start request can fail while the token is being
        // refreshed for the first time. Not when Reddit said to slow down (429):
        // For You's retry is six or more requests at once, straight back into it.
        val (listing, looked) = try {
            try {
                fetch(requestLimit = requestLimit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is com.bennybar.luli_for_reddit.core.net.RedditApiException && e.statusCode == 429) throw e
                fetch(requestLimit = requestLimit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keep the cached page rather than replacing it with an error: it's
            // still the most useful thing to show, and pull-to-refresh retries.
            // Painted on a fresh start, it stays up while the load tries again (#393).
            if (!lastTry && showingCache && !(e is com.bennybar.luli_for_reddit.core.net.RedditApiException && e.statusCode == 429)) throw e
            // With nothing on screen, a page saved too long ago to paint (#512) is still
            // better than an error on the last try.
            if (cached == null && (deckMode || (lastTry && current == null))) cached = cachedFirstPage()
            if (cached == null) throw e
            if (redditHome) app.forYou.redditHome.cachedFirstPageTime()?.let { app.forYou.redditHome.status.value = HomeStatus.Saved(it) }
            log("couldn't reach Reddit (${e.message ?: e.javaClass.simpleName}): showing the saved page")
            showingCache = false
            onSavedCopy = true
            watchNetwork(true)
            // Count the attempt as a load: otherwise every return to the feed
            // (refreshIfExpired) retried at once, swapping in the loading deck
            // and losing the scroll position each time while offline.
            lastLoaded = System.currentTimeMillis()
            return FeedState(cached.items, sort, time, cached.after, readAtLoad = app.history.ids.value)
        }
        // Reddit couldn't be reached and the client handed back its saved copy: with
        // the network still waking up (a morning open, #393) that looked like a fresh
        // load and nothing tried again. The saved posts stay up while it does.
        if (listing.fromCache && !lastTry) throw java.io.IOException("Reddit couldn't be reached; showing the saved copy")
        // The last try, still the saved copy: loaded again once the network is back (#428).
        onSavedCopy = listing.fromCache
        watchNetwork(listing.fromCache)
        log(
            if (listing.fromCache) "couldn't reach Reddit: showing the saved copy, loads again when the network is back"
            else "loaded ${listing.items.size} posts" + (shownBefore?.let { b -> ", ${listing.items.count { it.id !in b }} not on screen before" } ?: ""),
        )
        showingCache = false
        lastLoaded = System.currentTimeMillis()
        // The cached page was being scrolled: the fresh one waits behind "New posts"
        // (it replaced the list under the finger). With that button off in Settings there's
        // nothing to wait behind: the fresh page shows.
        if (cached != null && scrolledOverCache && app.settings.value.newPostsPill) {
            val shown = cached.items.mapTo(HashSet()) { it.id }
            val fresh = listing.items.any { it.id !in shown }
            if (fresh) {
                pending = listing.items
                pendingAfter = listing.after
            }
            return FeedState(cached.items, sort, time, cached.after, hasPending = fresh, readAtLoad = current?.readAtLoad ?: app.history.ids.value)
        }
        return FeedState(listing.items, sort, time, listing.after, readAtLoad = app.history.ids.value, lookedAt = looked)
    }

    /** The list was scrolled by hand (from the list view). */
    fun userScrolled() {
        if (showingCache) scrolledOverCache = true
    }

    /**
     * (Re)builds the feed. A newer build cancels an older one still in
     * flight (e.g. a quick second sort change), so a slow stale page can't
     * land on top of the newer list.
     */
    private fun rebuild(showLoading: Boolean, retry: Boolean = false): Job {
        buildJob?.cancel()
        // Neither Home nor Blend any more (switched to Best, For You…): close the
        // hidden browser now, not only when the feed itself goes away.
        if (isFrontpage && !redditHome && !blendOn) app.forYou.redditHome.dispose()
        val hadData = current != null
        if (showLoading) {
            _ui.value = FeedUi.Loading
            // The saved page that was painted is gone with the list (a sort or feed change, Retry):
            // kept, a failed load showed the old sort's posts under the new one.
            showingCache = false
            paintedCache = null
            scrolledOverCache = false
        }
        val job = scope.launch {
            // Starting or coming back to the app ([retry]), the network may still be waking up (#393):
            // after a night away the first try failed and the old posts stayed until a pull.
            val waits = if (retry) RETRY_WAITS.iterator() else emptyList<Long>().iterator()
            while (true) {
                try {
                    val lastTry = !waits.hasNext()
                    // A try with more to come gets a time limit (#428): a request that hangs rather
                    // than fails held the next try back for up to 30s. The last one takes its time.
                    // A plain feed's last try (a pull to refresh is one) gets a longer limit per request,
                    // with one more ask for a request that stalls (#492): a stalled one could hang for
                    // 30s, more than once in a load (80s).
                    val limit = if (redditHome || (lastTry && deckMode)) null else if (lastTry) LAST_TRY_REQUEST_LIMIT else if (deckMode) 15_000L else 8_000L
                    // A plain feed's limit is per request (#492): with Hide read posts a load can take
                    // several pages to find unread posts, about 10s in all, and timing the whole load
                    // threw it away and started over, twice (40s). For You / Home rank many requests
                    // at once: the whole load is timed.
                    val state = if (limit == null) build(lastTry) else if (!deckMode) build(lastTry, requestLimit = limit) else {
                        kotlinx.coroutines.withTimeoutOrNull(limit) { build(lastTry) }
                            ?: throw java.io.IOException("Reddit took too long to answer")
                    }
                    _ui.value = FeedUi.Data(state)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // The list stays, and its next page was dropped when this load began: clear
                    // its spinner, or it stayed for good and nothing paged again.
                    current?.let { if (it.loadingMore && moreGeneration != generation) _ui.value = FeedUi.Data(it.copy(loadingMore = false)) }
                    if (waits.hasNext()) {
                        val wait = waits.next()
                        log("try failed (${e.message ?: e.javaClass.simpleName}): trying again in ${wait / 1000} s")
                        delay(wait)
                        continue
                    }
                    log("load failed: ${e.message ?: e.javaClass.simpleName}")
                    // A failed pull-to-refresh keeps the posts on screen and says why.
                    if (!showLoading && hadData && current != null) {
                        app.navigatorOrNull?.showSnackbar(friendlyError(e))
                    } else {
                        _ui.value = FeedUi.Error(e)
                    }
                }
                break
            }
        }
        buildJob = job
        return job
    }

    val isBuilding: Boolean get() = buildJob?.isActive == true

    fun changeSort(sort: PostSort, time: TopTime? = null) {
        this.sort = sort
        if (time != null) this.time = time
        // Persist the frontpage sort + turn off the For You / Home feeds.
        if (isFrontpage) {
            val s = app.settings
            s.setDefaultSort(sort)
            s.setForYouFeed(false)
            s.setBlendHome(false)
            s.setRedditHomeFeed(false)
        }
        rebuild(showLoading = true)
    }

    /** Switches the frontpage to the "For You" feed (persisted). */
    fun selectForYou() {
        app.settings.setForYouFeed(true)
        app.settings.setBlendHome(false)
        rebuild(showLoading = true)
    }

    /** Switches the frontpage to Blend (Beta): For You ranking over your Reddit Home too (persisted). */
    fun selectBlend() {
        app.settings.setForYouFeed(true)
        app.settings.setBlendHome(true)
        rebuild(showLoading = true)
    }

    /** Switches the frontpage to the experimental Reddit Home (persisted). */
    fun selectRedditHome() {
        app.settings.setBlendHome(false)
        app.settings.setRedditHomeFeed(true)
        rebuild(showLoading = true)
    }

    /** Pull-to-refresh: reloads with the current list kept on screen. Returns when done. */
    suspend fun refresh() {
        started = true
        log("pull to refresh")
        rebuild(showLoading = deckMode || (current == null && _ui.value !is FeedUi.Error)).join()
    }

    /** Retry from the error view. */
    fun retry() {
        rebuild(showLoading = true)
    }

    // A freshly-fetched first page staged behind the "New posts" pill.
    private var pending: List<Post>? = null
    private var pendingAfter: String? = null

    /**
     * When returning to a stale feed, quietly fetch the first page. If it has
     * posts we're not already showing, stage them behind a "New posts" pill
     * instead of yanking the list out from under the user.
     */
    /**
     * A subreddit or custom feed opened again (#150): its posts are kept in
     * memory (FeedModule), so it showed the list from last time until a pull.
     * Older than [maxAgeMillis], it loads anew; the old list stays up meanwhile.
     */
    fun reloadIfOld(maxAgeMillis: Long = 5 * 60_000L) {
        // (A page staged behind "New posts" that long ago is old too: it goes with the list.)
        if (isBuilding || current == null) return
        val age = System.currentTimeMillis() - lastLoaded
        if (age < maxAgeMillis) return
        log("opened again: loaded ${ago(age)} ago, loading new posts")
        rebuild(showLoading = false)
    }

    /**
     * "Refresh feed on open" (#312) for a favorite shown on Home (#311): back in the app
     * after a minute or more, it loads anew as Home would. True when it did.
     */
    fun reloadIfBack(): Boolean {
        if (isBuilding || current == null || !AppAway.backAfter(lastLoaded)) {
            if (AppAway.justBack()) {
                val onOpen = if (app.settings.value.refreshFeedOnOpen) "on" else "off"
                log(if (isBuilding) "back in the app: a load is already running" else "back in the app: loaded ${ago(System.currentTimeMillis() - lastLoaded)} ago, not reloaded (Refresh feed on open $onOpen)")
            }
            return false
        }
        log("back in the app: loading new posts")
        rebuild(showLoading = false, retry = true)
        return true
    }

    fun refreshIfStale(maxAgeMillis: Long = 5 * 60_000L) {
        if (isBuilding || current == null) return
        // Settings › "New posts" button off (#292): nothing is staged, pull to refresh instead.
        if (!app.settings.value.newPostsPill) return
        // (A page already staged is checked again once it's old, and replaced.)
        val age = System.currentTimeMillis() - lastLoaded
        if (age < maxAgeMillis) {
            if (AppAway.justBack()) log("back: loaded ${ago(age)} ago, not checked for new posts")
            return
        }
        val gen = generation
        scope.launch {
            try {
                val listing = fetch().first
                lastLoaded = System.currentTimeMillis()
                if (gen != generation) return@launch
                val latest = current ?: return@launch
                val currentIds = latest.posts.mapTo(HashSet()) { it.id }
                // For You re-ranks rising posts every time, so "anything new" was
                // almost always true; it needs 3 new posts in the new top 10.
                val hasNew = if (forYou) {
                    listing.items.take(10).count { it.id !in currentIds } >= 3
                } else {
                    listing.items.any { it.id !in currentIds }
                }
                log(
                    when {
                        listing.fromCache -> "checked for new posts: couldn't reach Reddit"
                        hasNew -> "checked for new posts: some, behind the \"New posts\" button"
                        else -> "checked for new posts: none"
                    },
                )
                if (hasNew) {
                    pending = listing.items
                    pendingAfter = listing.after
                    _ui.value = FeedUi.Data(latest.copy(hasPending = true))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log("checked for new posts: failed (${e.message ?: e.javaClass.simpleName})")
            }
        }
    }

    /** Swaps the staged "New posts" page in (called when the pill is tapped). */
    fun applyPending() {
        val cur = current ?: return
        val p = pending ?: return
        generation++
        // (A page that was loading for the old list is dropped, so clear its spinner.)
        _ui.value = FeedUi.Data(cur.copy(posts = p, after = pendingAfter, hasPending = false, loadingMore = false, readAtLoad = app.history.ids.value, lookedAt = 0, lookUntil = LOOK_STEP, lookStep = LOOK_STEP))
        pending = null
        pendingAfter = null
    }

    /** "Look further back" (#492): twice as many more posts as the last time to look through for some to show. */
    fun lookFurther() {
        val cur = current ?: return
        log("look further back: from post ${cur.lookedAt}")
        _ui.value = FeedUi.Data(cur.lookingFurther())
    }

    /** [catchUp]: the list shows few of its posts, see [fetch]'s big. */
    fun loadMore(catchUp: Boolean = false) {
        val cur = current ?: return
        if (!cur.hasMore || cur.loadingMore) return
        // Paging off a cached page would be overwritten by the fresh one.
        if (showingCache) return
        val gen = generation
        moreGeneration = gen
        _ui.value = FeedUi.Data(cur.copy(loadingMore = true, moreFailed = false))
        scope.launch {
            try {
                // A restored page (no cursor): fetch a first page and continue
                // from it, skipping posts already shown.
                val restored = cur.after == RESTORED_PAGE
                val (listing, looked) = fetch(after = if (restored) null else cur.after, big = catchUp)
                if (gen != generation) return@launch // the list was replaced meanwhile
                // Read or filtered posts left little to show: what each look further found (#492).
                if (catchUp) log("looked further: ${listing.items.size} of $looked posts to show")
                // Append to the latest state, which may carry a staged "New posts" page.
                val latest = current ?: cur
                val shown = if (restored) latest.posts.mapTo(HashSet()) { it.id } else emptySet()
                val more = if (restored) listing.items.filter { it.id !in shown } else listing.items
                _ui.value = FeedUi.Data(latest.plusPage(more, listing.after, app.history.ids.value).let { it.copy(lookedAt = it.lookedAt + looked) })
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (gen != generation) return@launch
                val latest = current ?: cur
                _ui.value = FeedUi.Data(latest.copy(loadingMore = false, moreFailed = true))
            }
        }
    }
}

/**
 * The Hide read posts button (#493): the post to bring to the top, the first one left at or
 * below [top] (the first post showing when it was pressed). The list keeps its place by a
 * post's key: with [top] hidden it kept the row number instead, and the unread posts that
 * moved up above it were skipped. Null when [top] stays (the list keeps its place by
 * itself), isn't known, or nothing below it is left.
 */
internal fun firstLeftFrom(before: List<Post>, read: Set<String>, top: String?): String? {
    if (top == null || top !in read) return null
    val i = before.indexOfFirst { it.id == top }
    if (i < 0) return null
    for (j in i + 1 until before.size) if (before[j].id !in read) return before[j].id
    return null
}

/** "45 s", "12 min", "9 h 5 min" for Feed activity. */
private fun ago(ms: Long): String {
    val s = ms / 1000
    return when {
        s < 60 -> "$s s"
        s < 3600 -> "${s / 60} min"
        else -> "${s / 3600} h ${s % 3600 / 60} min"
    }
}
