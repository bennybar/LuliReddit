package com.bennybar.luli_for_reddit

import com.bennybar.luli_for_reddit.feature.auth.SETUP_DONE
import com.bennybar.luli_for_reddit.feature.auth.needsSetup
import com.bennybar.luli_for_reddit.feature.auth.SetupScreen
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.Easing
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import com.bennybar.luli_for_reddit.feature.feed.CustomFeedsScreen
import com.bennybar.luli_for_reddit.feature.about.WhatsNewScreen
import android.view.KeyEvent
import android.view.View
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.core.view.OneShotPreDrawListener
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavController
import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.toRoute
import com.bennybar.luli_for_reddit.auth.OAuthFlow
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.core.isRedditHost
import com.bennybar.luli_for_reddit.core.redditUrlInText
import com.bennybar.luli_for_reddit.core.LauncherShortcuts
import com.bennybar.luli_for_reddit.core.routeForRedditUrl
import com.bennybar.luli_for_reddit.core.isShareLink
import com.bennybar.luli_for_reddit.core.resolveShareLink
import com.bennybar.luli_for_reddit.core.isRedditMediaHost
import com.bennybar.luli_for_reddit.feature.post.VolumeKeys
import com.bennybar.luli_for_reddit.feature.auth.LoginScreen
import com.bennybar.luli_for_reddit.feature.auth.WebLoginScreen
import com.bennybar.luli_for_reddit.feature.compose.SubmitScreen
import com.bennybar.luli_for_reddit.feature.feed.HistoryScreen
import com.bennybar.luli_for_reddit.feature.post.SummariesScreen
import com.bennybar.luli_for_reddit.feature.feed.ManageMultiredditScreen
import com.bennybar.luli_for_reddit.feature.feed.MultiredditScreen
import com.bennybar.luli_for_reddit.feature.feed.OfflineScreen
import com.bennybar.luli_for_reddit.feature.feed.SavedScreen
import com.bennybar.luli_for_reddit.feature.feed.SearchScreen
import com.bennybar.luli_for_reddit.feature.feed.FrontpageScreen
import com.bennybar.luli_for_reddit.feature.feed.SubredditScreen
import com.bennybar.luli_for_reddit.settings.postsTabKey
import com.bennybar.luli_for_reddit.feature.feed.UserScreen
import com.bennybar.luli_for_reddit.feature.home.HomeScreen
import com.bennybar.luli_for_reddit.feature.home.SideBarPage
import com.bennybar.luli_for_reddit.nav.SIDE_BAR_PAGE
import com.bennybar.luli_for_reddit.feature.compose.DraftsScreen
import com.bennybar.luli_for_reddit.feature.inbox.NotificationActivityScreen
import com.bennybar.luli_for_reddit.feature.inbox.ComposeMessageScreen
import com.bennybar.luli_for_reddit.feature.inbox.MessageThreadScreen
import com.bennybar.luli_for_reddit.feature.inbox.ConversationScreen
import com.bennybar.luli_for_reddit.feature.media.MediaViewerHost
import com.bennybar.luli_for_reddit.feature.post.PostDetailScreen
import com.bennybar.luli_for_reddit.feature.settings.ContentFiltersScreen
import com.bennybar.luli_for_reddit.feature.settings.ManageForYouScreen
import com.bennybar.luli_for_reddit.feature.settings.PolicyScreen
import com.bennybar.luli_for_reddit.feature.settings.SettingsScreen
import com.bennybar.luli_for_reddit.feature.web.RedditWebScreen
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.LocalScreenTransition
import com.bennybar.luli_for_reddit.nav.LocalSearchOpenedFrom
import com.bennybar.luli_for_reddit.nav.LocalSharedTransition
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.nav.ScreenTransition
import com.bennybar.luli_for_reddit.nav.ViewerStack
import com.bennybar.luli_for_reddit.ui.OverlayHost
import com.bennybar.luli_for_reddit.ui.theme.IlayTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.AppLock
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder

/** Once per process (the activity can be recreated). */
private var appStartTracked = false

/** Set once the first IlayActivity of this process has been created. */
private var activityCreatedInProcess = false

class IlayActivity : ComponentActivity() {
    /** The latest incoming deep link (VIEW or share intent), consumed by the UI. */
    private val pendingLink = MutableStateFlow<Uri?>(null)
    private var lastLink: String? = null
    private var lastLinkAt = 0L
    private var lastInboxSync = System.currentTimeMillis()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        com.bennybar.luli_for_reddit.feature.digest.DigestNotifications.reschedule(this, keep = true)
        com.bennybar.luli_for_reddit.feature.media.Unmetered.watch(applicationContext)
        // Keep the splash up until the stored session is read (one keystore read).
        splash.setKeepOnScreenCondition { app.session.state.value == SessionState.Loading }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        // Restored after Android killed the app in the background (a swipe
        // away from Recents starts fresh, with no saved state).
        // (Only the first activity of the process: a later recreation, e.g. a
        // configuration change, also has saved state but a live process.)
        if (savedInstanceState != null && !activityCreatedInProcess) app.restoredProcess = true
        activityCreatedInProcess = true
        if (savedInstanceState == null) {
            trackAppStarted()
            // Reopened from Recents after the process died: the launch intent is
            // the old one (e.g. a notification tap) — don't replay it.
            if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) handleIntent(intent)
            // Opened for a link from another app (#430): no feed loading under it for nobody.
            val link = pendingLink.value
            if (link != null && link != HOME_SHORTCUT) app.holdFrontpage = true else prestartFrontpage()
        }
        setContent {
            val settings by app.settings.state.collectAsStateWithLifecycle()
            // With App lock on, no picture of what was open in Recents either.
            LaunchedEffect(settings.appLock) { setRecentsScreenshotEnabled(!settings.appLock) }
            IlayTheme(settings) { AppRoot(pendingLink) }
        }
        com.bennybar.luli_for_reddit.feature.media.keepStatusBarSpace(findViewById(android.R.id.content))
        // Load-time stats: from the process starting to the first frame (once per process).
        OneShotPreDrawListener.add(window.decorView) { Analytics.firstFrameDrawn() }
    }

    // Settings → Volume keys move between comments: a thread on screen takes
    // volume up / down (press and release both, so the volume doesn't change),
    // unless a media viewer is open — its video keeps the volume keys.
    private fun volumeNavigation(keyCode: Int): ((Boolean) -> Boolean)? {
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) return null
        if (!app.settings.value.volumeKeyNavigation || app.navigatorOrNull?.viewers?.isOpen == true) return null
        return VolumeKeys.handler
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val h = volumeNavigation(keyCode) ?: return super.onKeyDown(keyCode, event)
        h(keyCode == KeyEvent.KEYCODE_VOLUME_UP)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean =
        if (volumeNavigation(keyCode) != null) true else super.onKeyUp(keyCode, event)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    /**
     * Anonymous: which login method this install uses (in app_started and as
     * the login_method user property). Sent from the activity,
     * not Application.onCreate — that also runs for the background inbox poll,
     * which would count as a launch every 15 minutes.
     */
    private fun trackAppStarted() {
        if (appStartTracked) return
        appStartTracked = true
        app.scope.launch {
            val method = Analytics.loginMethod()
            Analytics.setLoginMethod(method)
            // Which frontpage feed this install uses (and whether Reddit Home is
            // allowed at all), to see how many actually use Home.
            val s = app.settings.value
            val feed = when {
                s.postsTabAll -> "all"
                s.redditHomeAllowed && s.redditHomeFeed -> "home"
                s.forYouFeed && s.blendHome && s.redditHomeAllowed -> "blend"
                s.forYouFeed -> "for_you"
                else -> "frontpage"
            }
            Analytics.track("app_started", mapOf("login_method" to method, "feed" to feed, "home_allowed" to s.redditHomeAllowed))
        }
    }

    /**
     * Starts loading the frontpage (For You's sources, or Reddit Home's hidden
     * browser) as soon as the stored session is read, while the splash and
     * first frame are still being set up, instead of when Home first composes.
     * Not in Application.onCreate: that also runs for the background inbox poll.
     */
    private fun prestartFrontpage() {
        app.scope.launch {
            val s = app.session.state.first { it != SessionState.Loading } as? SessionState.LoggedIn ?: return@launch
            // After the account's stores are loaded: that also resets the feeds.
            app.loadedIdentity.first { it == s.session.identity }
            app.feed.controller(app.settings.value.postsTabKey).start()
        }
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (app.inbox.handleLaunchIntent(intent)) return
        // The launcher's Home shortcut (#317): back to Home from wherever the app was.
        if (intent.action == LauncherShortcuts.ACTION_HOME) {
            pendingLink.value = HOME_SHORTCUT
            return
        }
        // "Open in Ilay" in another app's share sheet: the link is in the text.
        val shared = intent.action == Intent.ACTION_SEND
        val uri = (if (shared) redditUrlInText(intent.getStringExtra(Intent.EXTRA_TEXT))?.let(Uri::parse) else intent.data)
        if (uri == null) {
            // Posted: at a cold start the navigator only exists once the first frame is composed.
            if (shared) window.decorView.post { app.navigatorOrNull?.showSnackbar("No Reddit link in what you shared") }
            return
        }
        if (!shared && intent.action != Intent.ACTION_VIEW || !isRedditHost(uri.host)) return
        // Dedupe: the same link can arrive twice in a row (cold start +
        // resume) — but tapping it again later must still open it.
        val now = System.currentTimeMillis()
        if (uri.toString() == lastLink && now - lastLinkAt < 2_000) return
        lastLink = uri.toString()
        lastLinkAt = now
        pendingLink.value = uri
    }

    override fun onPause() {
        super.onPause()
        OAuthFlow.onAppPaused()
    }

    override fun onStart() {
        super.onStart()
        // Settings › App lock: nothing of Ilay's shows under the lock's window as it opens.
        val locked = AppLock.locked
        findViewById<View>(android.R.id.content).visibility = if (locked) View.INVISIBLE else View.VISIBLE
        if (locked) startActivity(Intent(this, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION))
        app.forYou.redditHome.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        // The hidden Reddit Home page keeps running its scripts otherwise.
        app.forYou.redditHome.onAppBackground()
        app.forYou.flush() // For You's batched stats: Android may end the app from here
        Analytics.flushPostsOpened()
    }

    override fun onResume() {
        super.onResume()
        OAuthFlow.onAppResumed()
        // Re-read the keystore to restore auth after background/resume.
        app.session.reload()
        // Re-sync the inbox (items read elsewhere show as read), at most every 2 minutes.
        val now = System.currentTimeMillis()
        if (now - lastInboxSync > 2 * 60_000) {
            lastInboxSync = now
            app.inbox.onAppResumed()
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppRoot(pendingLink: MutableStateFlow<Uri?>) {
    val context = LocalContext.current
    val controller = rememberNavController()
    val scope = rememberCoroutineScope()
    val viewers = rememberSaveable(saver = ViewerStack.Saver) { ViewerStack() }
    val navigator = remember(controller) { AppNavigator(context, controller, scope, viewers) }
    DisposableEffect(navigator) {
        app.navigatorOrNull = navigator
        onDispose { if (app.navigatorOrNull === navigator) app.navigatorOrNull = null }
    }
    // Another IlayActivity (Summarize, or a link opened in another app's task) took the
    // navigator's place and cleared it when it closed: this one is in front again.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { app.navigatorOrNull = navigator }
    val session by app.session.state.collectAsStateWithLifecycle()
    val link by pendingLink.collectAsStateWithLifecycle()

    if (session == SessionState.Loading) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    val loggedIn = session is SessionState.LoggedIn
    // A transient keystore read failure can momentarily read as logged out;
    // don't bounce a known account to the login screen.
    // Asked again when the accounts change: Sign in, while the login can't be read, leaves [session] as it was.
    val accounts by app.session.accountsVersion.collectAsStateWithLifecycle()
    val showHome = remember(session, accounts) { loggedIn || app.session.hasAccount }
    // A fresh install starts with the setup (#114), then sign-in.
    val start: Route = remember { if (showHome) Route.Home else if (needsSetup()) Route.Setup else Route.Login }

    LaunchedEffect(showHome) {
        val route = controller.currentDestination?.route.orEmpty()
        val atLogin = route.contains("Login") || route.contains("Setup")
        // Someone who already has an account never sees the setup, even after signing out.
        if (showHome && needsSetup()) app.prefs.setBool(SETUP_DONE, true)
        if (showHome && atLogin) navigator.resetTo(Route.Home)
        if (!showHome && !atLogin) navigator.resetTo(Route.Login)
    }
    LaunchedEffect(link, showHome) {
        val uri = link ?: return@LaunchedEffect
        if (!showHome) return@LaunchedEffect
        // Clearing the link re-keys this effect, so the work (a share link
        // resolves over the network) runs on the navigator's scope, not here.
        pendingLink.value = null
        if (uri == HOME_SHORTCUT) {
            navigator.resetTo(Route.Home)
            return@LaunchedEffect
        }
        navigator.scope.launch {
            // Share links (/r/<sub>/s/<code>) redirect to the real post first.
            val target = if (isShareLink(uri)) resolveShareLink(uri) ?: uri else uri
            val route = if (isRedditMediaHost(target.host)) null else routeForRedditUrl(target)
            // Its own screen: Back from it returns to the app the link came from (#430).
            if (route != null) navigator.pushFromLink(route) else {
                // The viewer over Home, or the browser: Home is what's left, so it loads.
                app.releaseFrontpage()
                // i.redd.it / v.redd.it / preview.redd.it: straight into the viewer.
                if (isRedditMediaHost(target.host)) navigator.openLink(target.toString())
                // A reddit page Ilay can't show (wiki, settings…): the browser,
                // keeping whatever was open here.
                else navigator.openInBrowser(target)
            }
        }
    }

    // Screen stats: the kind of screen shown ("Subreddit", "Post"), never what's on it.
    DisposableEffect(controller) {
        val listener = androidx.navigation.NavController.OnDestinationChangedListener { _, dest, _ ->
            Analytics.route(dest.route?.substringBefore('/')?.substringBefore('?')?.substringAfterLast('.'))
        }
        controller.addOnDestinationChangedListener(listener)
        onDispose { controller.removeOnDestinationChangedListener(listener) }
    }
    LaunchedEffect(viewers) {
        snapshotFlow { viewers.entries.lastOrNull { !it.closing }?.viewer?.let { it::class.simpleName + "Viewer" } }
            .distinctUntilChanged().collect { Analytics.viewer(it) }
    }

    CompositionLocalProvider(LocalNavigator provides navigator) {
        // A Surface (not a plain background) so content colour = onSurface everywhere.
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { Box(Modifier.fillMaxSize()) {
            // Around the NavHost for the search field's morph (#271, nav/SearchMorph.kt).
            SharedTransitionLayout { CompositionLocalProvider(LocalSharedTransition provides this) {
            NavHost(
                navController = controller,
                startDestination = start,
                // A fast full-width slide: the new page slides in from the
                // right over a slight parallax of the old one. The back gesture
                // scrubs the reverse (linear, so the page stays under the finger).
                // Search instead fades in over the page, from the top, like Gmail's (#77).
                // The side bar's pages switch in place, as its tabs do (#118).
                enterTransition = {
                    if (targetState.isSideBarPage()) EnterTransition.None
                    else if (targetState.destination.hasRoute<Route.Search>()) searchIn(Emphasized)
                    else slideInHorizontally(tween(300, easing = Emphasized)) { it }
                },
                exitTransition = {
                    if (targetState.isSideBarPage()) ExitTransition.None
                    else if (targetState.destination.hasRoute<Route.Search>()) ExitTransition.KeepUntilTransitionsFinished
                    else slideOutHorizontally(tween(300, easing = Emphasized)) { -it / 4 }
                },
                popEnterTransition = {
                    if (initialState.isSideBarPage() || initialState.destination.hasRoute<Route.Search>()) EnterTransition.None
                    else slideInHorizontally(tween(300, easing = Emphasized)) { -it / 4 }
                },
                popExitTransition = {
                    if (initialState.isSideBarPage()) ExitTransition.None
                    else if (initialState.destination.hasRoute<Route.Search>()) searchOut(Emphasized)
                    else slideOutHorizontally(tween(300, easing = Emphasized)) { it }
                },
                predictivePopEnterTransition = {
                    if (initialState.destination.hasRoute<Route.Search>()) EnterTransition.None
                    else slideInHorizontally(tween(300, easing = LinearEasing)) { -it / 4 }
                },
                predictivePopExitTransition = {
                    if (initialState.destination.hasRoute<Route.Search>()) searchOut(LinearEasing)
                    else slideOutHorizontally(tween(300, easing = LinearEasing)) { it }
                },
            ) {
                screen<Route.Login> { LoginScreen() }
                screen<Route.Setup> { SetupScreen() }
                screen<Route.WebLogin> { WebLoginScreen(it.toRoute<Route.WebLogin>().clearFirst) }
                screen<Route.Home> {
                    // Reddit refused the saved Client ID while browsing without an account:
                    // a way to sign in instead of feeds that can only fail.
                    val accessEnded by app.authRepository.accessEnded.collectAsStateWithLifecycle()
                    if (accessEnded && (session as? SessionState.LoggedIn)?.session?.anonymous == true) {
                        com.bennybar.luli_for_reddit.feature.home.SignInToKeepUsing()
                    } else {
                        HomeScreen()
                    }
                }
                screen<Route.Settings> { SettingsScreen() }
                screen<Route.ThemeColors> { com.bennybar.luli_for_reddit.feature.settings.ThemeColorsScreen() }
                screen<Route.SettingsSection> { SettingsScreen(it.toRoute<Route.SettingsSection>().title) }
                screen<Route.ManageForYou> { ManageForYouScreen() }
                screen<Route.ContentFilters> { ContentFiltersScreen() }
                screen<Route.Policy> { PolicyScreen() }
                screen<Route.WhatsNew> { WhatsNewScreen() }
                screen<Route.CustomFeeds> { CustomFeedsScreen() }
                screen<Route.History> { HistoryScreen() }
                screen<Route.Summaries> { SummariesScreen() }
                screen<Route.Inbox> {
                    // Runs under the status bar, with its own fade (#246).
                    com.bennybar.luli_for_reddit.feature.inbox.InboxScreen(reselect = 0, pushed = true)
                }
                screen<Route.Digest> { com.bennybar.luli_for_reddit.feature.digest.DigestScreen() }
                screen<Route.Saved> { SavedScreen() }
                screen<Route.Offline> { OfflineScreen() }
                screen<Route.NotificationActivity> { NotificationActivityScreen() }
                screen<Route.FeedActivity> { com.bennybar.luli_for_reddit.feature.feed.FeedActivityScreen() }
                screen<Route.Drafts> { DraftsScreen() }
                screen<Route.RedditWeb> { val r = it.toRoute<Route.RedditWeb>(); RedditWebScreen(r.url, r.title) }
                screen<Route.Search> {
                    val r = it.toRoute<Route.Search>()
                    // The entry just under Search's own, remembered: popping Search changes the
                    // controller's "previous" mid-transition. Not the controller's "previous": coming
                    // back to Search with a back swipe draws it while the page over it is still on
                    // the stack, which made Search its own "previous" and Back from it a plain fade (#446).
                    val from = remember {
                        val stack = controller.currentBackStack.value
                        stack.getOrNull(stack.indexOfFirst { e -> e.id == it.id } - 1)?.id
                    }
                    CompositionLocalProvider(LocalSearchOpenedFrom provides from) { SearchScreen(r.subreddit, r.query, r.sort, r.time) }
                }
                screen<Route.Submit> { SubmitScreen(it.toRoute<Route.Submit>().subreddit) }
                screen<Route.MessageThread> { MessageThreadScreen(it.toRoute<Route.MessageThread>().fullname) }
                screen<Route.Conversation> { ConversationScreen(it.toRoute<Route.Conversation>().key) }
                screen<Route.ComposeMessage> { ComposeMessageScreen(it.toRoute<Route.ComposeMessage>().to) }
                screen<Route.Subreddit> { SubredditScreen(it.toRoute<Route.Subreddit>().name) }
                screen<Route.Frontpage> { FrontpageScreen() }
                screen<Route.User> { UserScreen(it.toRoute<Route.User>().username) }
                screen<Route.Multireddit> { val r = it.toRoute<Route.Multireddit>(); MultiredditScreen(r.username, r.name) }
                screen<Route.ManageMultireddit> {
                    val r = it.toRoute<Route.ManageMultireddit>(); ManageMultiredditScreen(r.username, r.name)
                }
                screen<Route.Post> {
                    val r = it.toRoute<Route.Post>(); PostDetailScreen(r.subreddit, r.postId, r.focusCommentId)
                }
            }
            } }
            BackWhileOpening(controller, navigator)
            // Media viewers: a transparent overlay above the current screen.
            MediaViewerHost(viewers)
            OverlayHost()
            SnackbarHost(
                navigator.snackbar,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = navigator.snackbarBottomPadding),
            )
        } }
    }
}


private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Opened from the side bar (AppNavigator.openFromSideBar). */
private fun NavBackStackEntry.isSideBarPage() = savedStateHandle.get<Boolean>(SIDE_BAR_PAGE) == true

private fun searchIn(easing: Easing) =
    fadeIn(tween(200)) + expandVertically(tween(300, easing = easing), Alignment.Top) { it / 6 }

private fun searchOut(easing: Easing) =
    fadeOut(tween(200)) + shrinkVertically(tween(300, easing = easing), Alignment.Top) { it / 6 }

/** A destination drawn on an opaque surface, so sliding pages never show through. */
private inline fun <reified T : Route> NavGraphBuilder.screen(
    noinline content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable<T> { entry ->
    // For the search field's morph (#271): this screen's transition, and which entry it is.
    val screen = remember(this, entry) { ScreenTransition(this, entry.id) }
    CompositionLocalProvider(LocalScreenTransition provides screen) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
            // Opened from the side bar (#111): one of its destinations, with the side bar over it.
            // Opened for a link from another app (#430): Back returns to that app, leaving what
            // was open in Ilay as it was. First, so the screen's own Back (a search field…) wins.
            // The bar's ← still goes to Home, the way into the app.
            val fromLink = remember(entry) { entry.savedStateHandle.get<Boolean>(com.bennybar.luli_for_reddit.nav.FROM_LINK) == true }
            if (fromLink) {
                val activity = androidx.activity.compose.LocalActivity.current
                val nav = LocalNavigator.current
                androidx.activity.compose.BackHandler {
                    // Its own task (the usual case): to the back, so the other app shows.
                    // Inside the other app's task: finishing returns to it.
                    if (activity?.isTaskRoot == true) activity.moveTaskToBack(true) else activity?.finish()
                    nav.pop()
                }
            }
            val sideBarRoute = remember(entry) { if (entry.savedStateHandle.get<Boolean>(SIDE_BAR_PAGE) == true) entry.toRoute<T>() else null }
            if (sideBarRoute != null) SideBarPage(sideBarRoute) { content(entry) } else content(entry)
        }
    }
}

/**
 * A back swipe that starts while a page is still sliding in (#525) just goes back, with no
 * preview under the finger: NavHost's preview then runs on top of the unfinished opening,
 * with the two pages' slides swapped. On from the navigation itself, not from the page's first
 * composition (a swipe can come before it), until the page has settled (NavHost resumes its
 * entry then). Added after NavHost's own handler, so it wins; the pages' come later still.
 */
@Composable
private fun BackWhileOpening(controller: NavController, navigator: AppNavigator) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher ?: return
    DisposableEffect(controller, dispatcher) {
        var top: NavBackStackEntry? = null
        val back = object : OnBackPressedCallback(false) {
            // The page may settle under a finger that's still swiping: that swipe stays ours.
            private var swiping = false
            fun update() {
                val settled = top?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true
                isEnabled = swiping || (!settled && controller.previousBackStackEntry != null)
            }
            override fun handleOnBackStarted(backEvent: BackEventCompat) { swiping = true }
            override fun handleOnBackCancelled() { swiping = false; update() }
            override fun handleOnBackPressed() { swiping = false; navigator.pop(); update() }
        }
        val settle = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) back.update() }
        val opened = NavController.OnDestinationChangedListener { _, _, _ ->
            top?.lifecycle?.removeObserver(settle)
            top = controller.currentBackStackEntry?.also { it.lifecycle.addObserver(settle) }
            back.update()
        }
        dispatcher.addCallback(back)
        controller.addOnDestinationChangedListener(opened)
        onDispose {
            controller.removeOnDestinationChangedListener(opened)
            top?.lifecycle?.removeObserver(settle)
            back.remove()
        }
    }
}

/** [IlayActivity.pendingLink]'s stand-in for the launcher's Home shortcut. */
private val HOME_SHORTCUT: Uri = Uri.parse("ilay-shortcut://home")
