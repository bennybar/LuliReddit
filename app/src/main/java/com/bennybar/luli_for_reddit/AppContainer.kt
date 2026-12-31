package com.bennybar.luli_for_reddit

import com.bennybar.luli_for_reddit.state.RecentSubreddits
import com.bennybar.luli_for_reddit.settings.postsTabKey
import com.bennybar.luli_for_reddit.feature.home.HomeOpensWith
import com.bennybar.luli_for_reddit.feature.inbox.RedditNotifications
import android.content.Context
import com.bennybar.luli_for_reddit.auth.AuthRepository
import com.bennybar.luli_for_reddit.auth.SessionManager
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.core.net.RateLimit
import com.bennybar.luli_for_reddit.core.net.RedditClient
import com.bennybar.luli_for_reddit.core.net.ResponseCache
import com.bennybar.luli_for_reddit.core.LauncherShortcuts
import com.bennybar.luli_for_reddit.core.storage.Prefs
import com.bennybar.luli_for_reddit.core.storage.SecureStore
import com.bennybar.luli_for_reddit.data.RedditRepository
import com.bennybar.luli_for_reddit.feature.feed.FeedModule
import com.bennybar.luli_for_reddit.feature.foryou.ForYouModule
import com.bennybar.luli_for_reddit.feature.inbox.InboxModule
import com.bennybar.luli_for_reddit.feature.media.MediaModule
import com.bennybar.luli_for_reddit.feature.post.PostModule
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.settings.SettingsStore
import com.bennybar.luli_for_reddit.state.ContentFiltersStore
import com.bennybar.luli_for_reddit.state.Drafts
import com.bennybar.luli_for_reddit.state.ExpiringIds
import com.bennybar.luli_for_reddit.state.SummaryStore
import com.bennybar.luli_for_reddit.state.HistoryStore
import com.bennybar.luli_for_reddit.state.OfflineStore
import com.bennybar.luli_for_reddit.state.CommentVotes
import com.bennybar.luli_for_reddit.state.PostOverrides
import com.bennybar.luli_for_reddit.state.ThreadVisits
import com.bennybar.luli_for_reddit.state.UserScoped
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** The app's singletons (manual DI). Reach it with the global [app]. */
class AppContainer(val context: Context) {
    /** Lives as long as the process (background work, stores). */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /**
     * This process was started to restore the app after Android killed it in
     * the background (not a fresh launch): feeds show their saved page if it's
     * still fresh rather than loading anew.
     */
    @Volatile var restoredProcess = false

    /**
     * Opened for a link from another app (#430): the Posts tab's feed waits until Home is
     * actually shown, rather than loading under the post for nobody.
     */
    @Volatile var holdFrontpage = false
    /** A link's screen was opened: Home showing after that means you went there. */
    @Volatile var linkScreenOpened = false

    /** The feed Home starts on: Settings › Open Ilay with (#559), else the Home tab feed. */
    val homeStartKey: String get() = HomeOpensWith.get(session.username)?.key ?: settings.value.postsTabKey

    /** Loads the held Posts-tab feed now (Home shown, or the link didn't open a screen). */
    fun releaseFrontpage() {
        if (!holdFrontpage) return
        holdFrontpage = false
        feed.controller(homeStartKey).start()
    }

    val prefs = Prefs(context).also { com.bennybar.luli_for_reddit.model.SubredditIcons.attach(it) }
    val secureStore = SecureStore(context)
    val settings = SettingsStore(prefs)
    val authRepository = AuthRepository(secureStore)
    val session = SessionManager(secureStore, authRepository, prefs, scope)

    /** Latest Reddit API rate-limit snapshot. */
    val rateLimit = MutableStateFlow<RateLimit?>(null)

    val client = RedditClient(
        store = secureStore,
        auth = authRepository,
        cache = ResponseCache(context.cacheDir),
        onRateLimit = { rateLimit.value = it },
        cacheEnabled = { settings.value.offlineCache },
    )
    val repository = RedditRepository(client)

    // Shared, per-account local state.
    val postOverrides = PostOverrides()
    val commentVotes = CommentVotes()
    val authorAvatars = com.bennybar.luli_for_reddit.state.AuthorAvatars()
    /** Reddit's own notification list (website sign-in), read like Home. */
    val redditNotifications = RedditNotifications(this)
    /**
     * Posts hidden with Hide (also hidden on Reddit). Kept on the device too —
     * Home's id-fetched posts and saved first pages don't honour Reddit's
     * hidden flag, so a session-only set let them reappear after a restart.
     */
    val hiddenPosts = ExpiringIds(prefs, "hiddenPostIds") { settings.value.hiddenPostDays * 24L * 60 * 60_000L }
    /** Posts swiped away from Home / For You ("Dismiss"), for a day. */
    /** Posts you follow from here (#554), for their menu's Unfollow. Kept half a year: a thread is quiet by then. */
    val followedPosts = ExpiringIds(prefs, "followedPosts") { 180 * 24 * 60 * 60_000L }
    val dismissedPosts = ExpiringIds(prefs, "dismissedPosts") { 24 * 60 * 60_000L }
    /** Subreddits hidden from Home / For You for a week (lowercase names). */
    val hiddenHomeSubs = ExpiringIds(prefs, "hiddenHomeSubs") { 7 * 24 * 60 * 60_000L }
    val summaries = SummaryStore(context)
    val history = HistoryStore(prefs, scope)
    val recentSubreddits = RecentSubreddits(prefs, { settings.value.recentSubsByVisits }, { settings.value.recentSubsShown })
    val threadVisits = ThreadVisits(prefs, settings)
    val contentFilters = ContentFiltersStore(prefs)
    val offline = OfflineStore(context, prefs, repository)
    val drafts = Drafts(prefs) { session.username }
    /** Users you've coloured (#406), on this device. */
    val userColors = com.bennybar.luli_for_reddit.state.UserColors(prefs)
    val savedSearches = com.bennybar.luli_for_reddit.state.SavedSearches(prefs) { session.username }
    val notificationLog = com.bennybar.luli_for_reddit.feature.inbox.NotificationLog(prefs)

    // Feature modules (each owns its feature's singletons).
    val feed by lazy { FeedModule(this) }
    val post by lazy { PostModule(this) }
    val forYou by lazy { ForYouModule(this) }
    val inbox by lazy { InboxModule(this) }
    val media by lazy { MediaModule(this) }
    val digest by lazy { com.bennybar.luli_for_reddit.feature.digest.DigestModule(this) }

    /** The identity whose per-account stores are loaded (after a login/switch settles). */
    val loadedIdentity = MutableStateFlow<String?>(null)

    /** Set by IlayActivity while it's alive. */
    @Volatile var navigatorOrNull: AppNavigator? = null
    val navigator: AppNavigator get() = navigatorOrNull ?: error("No activity")

    private val userScoped: List<UserScoped>
        get() = listOf(postOverrides, commentVotes, redditNotifications, hiddenPosts, dismissedPosts, followedPosts, hiddenHomeSubs, summaries, history, recentSubreddits, threadVisits, contentFilters, offline, feed, post, forYou, inbox, media, digest)

    /** Called once by [IlayApp] after [app] is assigned (modules may use it). */
    fun start() {
        // Load per-account stores for the logged-out identity right away, so
        // they're usable before the session finishes loading.
        userScoped.forEach { it.onUserChanged("") }
        settings.state.map { it.subsCacheEnabled to it.subsCacheMinutes }.distinctUntilChanged().let { flow ->
            scope.launch {
                flow.collect { (on, minutes) ->
                    repository.subsCacheEnabled = on
                    repository.subsCacheTtlMillis = minutes * 60_000L
                }
            }
        }
        // A new "Hide posts for" time applies at once (a shorter one un-hides now).
        scope.launch { settings.state.map { it.hiddenPostDays }.distinctUntilChanged().drop(1).collect { hiddenPosts.refresh() } }
        // Recently visited takes a new order or length at once.
        scope.launch { settings.state.map { it.recentSubsByVisits to it.recentSubsShown }.distinctUntilChanged().drop(1).collect { recentSubreddits.refresh() } }
        // The launcher's long-press menu: Home and the subreddits you open most (#317).
        LauncherShortcuts.start(context, scope, recentSubreddits.mostVisited)
                // On any account change (switch, or logout then login as someone else):
        // re-read auth config and reload everything that belongs to an account.
        scope.launch {
            var previous: String? = null
            session.state.collect { s ->
                client.invalidateAuthConfig()
                // A full logout drops back to the logged-out identity (bare keys),
                // so the previous account's stores don't stay loaded.
                val identity = when (s) {
                    is SessionState.LoggedIn -> s.session.identity
                    // Only a real logout (has_account cleared) — not a transient
                    // keystore read failure, which must keep everything loaded.
                    SessionState.LoggedOut -> if (session.hasAccount) return@collect else ""
                    SessionState.Loading -> return@collect
                }
                if (identity != previous) {
                    if (previous != null) repository.clearSubsCache()
                    val first = previous == null
                    previous = identity
                    val username = (s as? SessionState.LoggedIn)?.session?.username ?: ""
                    // start() already loaded the logged-out identity.
                    if (!(first && identity.isEmpty())) userScoped.forEach { it.onUserChanged(username) }
                }
                loadedIdentity.value = identity
            }
        }
        // A website sign-in of the account already signed in with an API key replaces
        // its login without a new identity: the state above stays equal and doesn't
        // emit, so re-read the auth mode when the stored accounts change.
        scope.launch { session.accountsVersion.drop(1).collect { client.invalidateAuthConfig() } }
    }
}

lateinit var appInstance: AppContainer

/** The app's singletons. */
val app: AppContainer get() = appInstance
