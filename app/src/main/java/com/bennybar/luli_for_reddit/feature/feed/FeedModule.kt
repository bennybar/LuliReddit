package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.model.RedditUser
import com.bennybar.luli_for_reddit.AppContainer
import com.bennybar.luli_for_reddit.model.Multireddit
import com.bennybar.luli_for_reddit.state.UserScoped
import com.bennybar.luli_for_reddit.state.userScopedKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** An async value for a small shared list (loading / data / error). */
sealed interface Async<out T> {
    data object Loading : Async<Nothing>
    data class Data<T>(val value: T) : Async<T>
    data class Error(val error: Throwable) : Async<Nothing>
}

/**
 * Feed/home singletons: one [FeedController] per feed key (the frontpage
 * lives for the whole session; other feeds are kept in a small LRU so going
 * back repaints instantly), tab re-select signals, and the custom-feed list
 * shared by the Explore and You tabs.
 */
class FeedModule(private val c: AppContainer) : UserScoped {
    private var frontpage: FeedController? = null
    private val feeds = object : LinkedHashMap<String, FeedController>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, FeedController>?): Boolean {
            // Dropped from the cache but not disposed: a screen deeper in the
            // back stack may still hold it, and a disposed (cancelled) one would
            // leave that screen stuck loading. It's collected once unused.
            return size > MAX_FEEDS
        }
    }

    /** Bumped on account change: screens re-fetch their controller. */
    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version

    /** The controller for [key] ('' = frontpage, subreddit name, or `m::user::name`). */
    fun controller(key: String): FeedController {
        if (key.isEmpty()) return frontpage ?: FeedController("").also { frontpage = it }
        return feeds.getOrPut(key) { FeedController(key) }
    }

    /**
     * Bumped to ask the frontpage feed to scroll to top (or refresh if already
     * there) — e.g. when the Posts tab is tapped while already selected.
     */
    val frontpageScrollSignal = MutableStateFlow(0)

    /** Bumped by back on the Posts tab: scroll the frontpage feed to top (never refreshes). */
    val frontpageBackSignal = MutableStateFlow(0)

    /** A tab for the home shell to switch to (a notification tap opens Inbox); null once taken. */
    val openTab = MutableStateFlow<Int?>(null)

    private val reselect = HashMap<Int, MutableStateFlow<Int>>()

    /**
     * Bumped when a bottom-nav tab is re-tapped while already active, so that
     * tab's scrollable can scroll to top. Keyed by tab index (1 = Explore,
     * 2 = Inbox). (The Posts tab uses [frontpageScrollSignal], which also
     * refreshes when already at the top.)
     */
    fun tabReselect(tab: Int): MutableStateFlow<Int> = reselect.getOrPut(tab) { MutableStateFlow(0) }

    // --- Custom feeds (multireddits) ---

    private val _multis = MutableStateFlow<Async<List<Multireddit>>>(Async.Loading)
    val multireddits: StateFlow<Async<List<Multireddit>>> = _multis
    private var multisJob: Job? = null
    private var multisLoaded = false

    /** Loads the user's custom feeds once (or again with [force]). */
    fun loadMultireddits(force: Boolean = false) {
        if (!force && (multisLoaded || multisJob?.isActive == true)) return
        multisJob?.cancel()
        multisJob = c.scope.launch {
            if (_multis.value is Async.Error) _multis.value = Async.Loading
            try {
                _multis.value = Async.Data(c.repository.getMyMultireddits())
                multisLoaded = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _multis.value = Async.Error(e)
            }
        }
    }

    private val _me = MutableStateFlow<RedditUser?>(null)
    private var meJob: Job? = null
    private var meFresh = false

    /** Your own profile, for the avatars in the top bar and side bar. */
    val me: StateFlow<RedditUser?> = _me

    /**
     * Fetches [me] the first time something shows it, once per account and run. Until it comes,
     * your picture and karma as last loaded (#444): the side bar no longer waits for them.
     */
    fun loadMe() {
        val session = c.session.session?.takeIf { !it.anonymous } ?: return
        val key = userScopedKey(c.prefs, session.username, "me_cache")
        if (_me.value == null) {
            c.prefs.getStringList(key)?.takeIf { it.size == 4 }?.let { (name, icon, link, comment) ->
                _me.value = RedditUser(name, icon.ifEmpty { null }, linkKarma = link.toIntOrNull() ?: 0, commentKarma = comment.toIntOrNull() ?: 0, createdUtc = 0)
            }
        }
        if (meFresh || meJob?.isActive == true) return
        meJob = c.scope.launch {
            val user = runCatching { c.repository.getUserAbout(session.username) }.getOrNull() ?: return@launch
            _me.value = user
            meFresh = true
            c.prefs.setStringList(key, listOf(user.name, user.iconUrl.orEmpty(), user.linkKarma.toString(), user.commentKarma.toString()))
        }
    }

    override fun onUserChanged(username: String) {
        meJob?.cancel()
        _me.value = null
        meFresh = false
        frontpage?.dispose()
        frontpage = null
        feeds.values.forEach { it.dispose() }
        feeds.clear()
        multisJob?.cancel()
        multisLoaded = false
        _multis.value = Async.Loading
        _version.value++
    }

    companion object {
        private const val MAX_FEEDS = 12
    }
}
