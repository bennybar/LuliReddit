package com.bennybar.luli_for_reddit.feature.home

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.DynamicFeed
import com.bennybar.luli_for_reddit.ui.subredditName
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.state.userScopedKey
import com.bennybar.luli_for_reddit.feature.feed.SectionHeader
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import com.bennybar.luli_for_reddit.feature.feed.Async
import com.bennybar.luli_for_reddit.core.compactNumber
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.rounded.DynamicFeed
import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.auth.SessionState
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DrawerState
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.outlined.StarBorder
import com.bennybar.luli_for_reddit.settings.SideBarItem
import androidx.compose.material3.MotionScheme
import com.bennybar.luli_for_reddit.feature.about.UpdateNoticeText
import com.bennybar.luli_for_reddit.feature.about.getUpdate
import com.bennybar.luli_for_reddit.feature.about.updateButtonLabel
import com.bennybar.luli_for_reddit.feature.about.maybeShowWhatsNew
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import com.bennybar.luli_for_reddit.feature.settings.confirmDialog
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.DrawerDefaults
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.UpdateChecker
import com.bennybar.luli_for_reddit.feature.inbox.InboxScreen
import com.bennybar.luli_for_reddit.feature.media.findActivity
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.ui.Overlays

/** Prefs flag: have we shown the one-time notifications suggestion? */
private const val NOTIF_PROMPTED_PREF = "notifyInboxPrompted"

private class NavItem(val off: ImageVector, val on: ImageVector, val label: String)

private val navItems = listOf(
    NavItem(Icons.Outlined.Home, Icons.Rounded.Home, "Posts"),
    NavItem(Icons.Outlined.Explore, Icons.Rounded.Explore, "Explore"),
    NavItem(Icons.Rounded.MailOutline, Icons.Rounded.Mail, "Inbox"),
    NavItem(Icons.Outlined.AccountCircle, Icons.Rounded.AccountCircle, "Profile"),
    NavItem(Icons.Outlined.Newspaper, Icons.Rounded.Newspaper, "Digest"), // 4: Settings › Show Digest in › Bottom tab
)

/**
 * The tabs shown, in order (by their index in [navItems], which never changes): the
 * Digest's after Explore when it's a tab, Inbox unless it's in Profile.
 */
internal fun tabOrder(s: com.bennybar.luli_for_reddit.settings.Settings, signedIn: Boolean): List<Int> = buildList {
    add(0)
    add(1)
    if (s.digestEnabled && s.digestPlace == 1 && signedIn) add(4)
    if (!s.inboxInProfile) add(2)
    add(3)
}

/** The home shell: Posts / Explore / Inbox / Profile tabs with the floating "Pop" pill nav. */
@Composable
fun HomeScreen() {
    val nav = LocalNavigator.current
    val context = LocalContext.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    // Screen stats: which tab, by its name only.
    LaunchedEffect(index) { com.bennybar.luli_for_reddit.core.Analytics.homeTab(navItems[index].label) }
    var chrome by rememberSaveable { mutableStateOf(true) }
    var lastExploreTap by remember { mutableLongStateOf(0L) }
    val unread by app.inbox.unreadCount.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val inboxReselect by app.feed.tabReselect(2).collectAsStateWithLifecycle()

    // Each time the home shell is created (app start, after signing in
    // again): GitHub update check, then the one-time notifications
    // suggestion. Saveable, so returning from a pushed screen or rotating
    // doesn't re-run it.
    var startupChecksDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (startupChecksDone) return@LaunchedEffect
        startupChecksDone = true
        maybeCheckUpdates(context)
        maybeShowWhatsNew()
        com.bennybar.luli_for_reddit.feature.about.maybeRepairMenuBug()
        maybeSuggestNotifications()
        maybeAnnounceIlaySubreddit()
    }

    // Inbox in Profile turned on while on Inbox: to Profile, where it now lives;
    // the Digest's tab gone while on it: to Posts.
    val signedIn = app.session.session?.anonymous == false
    val order = tabOrder(settings, signedIn)
    LaunchedEffect(order) {
        if (index !in order) index = if (index == 2) 3 else 0
    }
    val digestReselect by app.feed.tabReselect(4).collectAsStateWithLifecycle()

    // A notification tap asks for a tab (Inbox).
    val openTab by app.feed.openTab.collectAsStateWithLifecycle()
    LaunchedEffect(openTab) {
        openTab?.let {
            index = it
            chrome = true
            app.feed.openTab.value = null
        }
    }

    // Settings › Navigation: the bottom bar, the side bar, or both.
    val bottomBar = settings.navStyle != 1
    val sideBar = settings.navStyle != 0
    // Not saved with the back stack: a side-bar page opens with no transition (#118),
    // so Home leaves before the side bar finishes closing, and a saved state brought
    // it back open on the next tab picked (#136).
    val drawer = remember { DrawerState(DrawerValue.Closed) }
    val shellScope = rememberCoroutineScope()

    // Snackbars float above the floating nav while the shell is showing.
    DisposableEffect(nav, bottomBar) {
        nav.snackbarBottomPadding = if (bottomBar) 86.dp else 0.dp
        onDispose { nav.snackbarBottomPadding = 0.dp }
    }

    // Hide the nav while scrolling down, reveal on
    // scrolling up or reaching the top — any tab's main list. Mirrors
    // Flutter's UserScrollNotification handling: decide when the user's
    // drag direction changes and when scrolling settles (a fling landing);
    // near the top (≤ 4px) or overscrolling, always show.
    // It turns once the finger has gone 48dp one way, as the floating buttons do (#191,
    // #177), not on the first nudge: the two move together.
    val turnAfter = with(LocalDensity.current) { 48.dp.toPx() }
    val scrollConnection = remember(turnAfter) {
        object : NestedScrollConnection {
            // How far each tab's list is from its top, tracked from the
            // scroll deltas (lists start at the top; null = unknown). Snapshot state,
            // so whether Back leaves the app follows it (#230).
            val fromTop = mutableStateListOf<Float?>(0f, 0f, 0f, 0f, 0f)
            var direction = 0 // last user direction: -1 down the list, 1 up, 0 idle
            var travelDir = 0 // the way the finger is going now, and how far it has gone
            var travel = 0f

            fun nearTop() = (fromTop[index] ?: Float.MAX_VALUE) <= 4f

            fun update(dir: Int) {
                chrome = when {
                    nearTop() -> true
                    dir < 0 -> false
                    dir > 0 -> true
                    else -> chrome
                }
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    val dir = if (available.y < 0f) -1 else 1
                    if (dir != travelDir) {
                        travelDir = dir
                        travel = 0f
                    }
                    travel += kotlin.math.abs(available.y)
                    if (travel >= turnAfter && dir != direction) {
                        direction = dir
                        update(dir)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y > 0f) {
                    // Overscrolling at the top: keep the chrome shown.
                    fromTop[index] = 0f
                    chrome = true
                } else {
                    fromTop[index] = fromTop[index]?.let { (it - consumed.y).coerceAtLeast(0f) }
                    // A drag that starts at the top is still "near top" when
                    // its direction is first seen: leaving the top decides (#55).
                    if (direction != 0) update(direction)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // The scroll settled (drag released / fling landed).
                direction = 0
                travelDir = 0
                travel = 0f
                if (available.y > 0f) fromTop[index] = 0f
                update(0)
                return Velocity.Zero
            }
        }
    }

    // Back never leaves the app from here, unless "Back leaves the app" is on
    // (#206): then it leaves once there's nothing else to do (instead of
    // opening the side bar, or doing nothing). With the side bar on: to the top of
    // the page, then to Posts (#70), then it opens the side bar (so the edge
    // swipe that gesture navigation keeps for Back still brings it out; Back
    // again closes it). Otherwise,
    // on another tab it returns to Posts, on Posts it scrolls the feed to top
    // (a setting, on by default) or does nothing (the Home button / recents
    // leave instead).
    // Sheets, viewers and pushed screens register their own, later handlers,
    // which take precedence.
    // When Back would leave the app (Back leaves the app on, Posts, nothing left to do:
    // the conditions below), this handler steps aside and Android does it, with its own
    // predictive back-to-home animation (#230).
    val backLeaves by remember {
        derivedStateOf {
            settings.backLeavesApp && !drawer.isOpen && index == 0 && (scrollConnection.nearTop() || !settings.backScrollsToTop)
        }
    }
    // When Back returns to Posts from another tab, a back swipe previews it (#332): the tab
    // shrinks and fades a little over Posts as the finger moves, like Android's own back
    // preview; letting go switches, cancelling brings the tab back.
    val tabBack = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = !backLeaves) { events ->
        val toPosts = !drawer.isOpen && index != 0 && (!sideBar || scrollConnection.nearTop())
        try {
            events.collect { if (toPosts) tabBack.snapTo(it.progress) }
        } catch (e: CancellationException) {
            if (toPosts) shellScope.launch { tabBack.animateTo(0f) }
            throw e
        }
        if (drawer.isOpen) {
            shellScope.launch { drawer.close() }
        } else if (sideBar) {
            if (!scrollConnection.nearTop() && (index != 0 || app.settings.value.backScrollsToTop)) {
                if (index == 0) app.feed.frontpageBackSignal.value++ else app.feed.tabReselect(index).value++
                scrollConnection.fromTop[index] = 0f // that scroll isn't seen by the connection
                chrome = true
            } else if (index != 0) {
                index = 0
                chrome = true
            } else if (app.settings.value.backLeavesApp) {
                context.findActivity()?.moveTaskToBack(true)
            } else {
                shellScope.launch { drawer.open() }
            }
        } else if (index != 0) {
            index = 0
            chrome = true
        } else if (app.settings.value.backScrollsToTop && !(app.settings.value.backLeavesApp && scrollConnection.nearTop())) {
            app.feed.frontpageBackSignal.value++
            scrollConnection.fromTop[index] = 0f // that scroll isn't seen by the connection
            chrome = true
        } else if (app.settings.value.backLeavesApp) {
            // Like the system's own back on a launcher activity: to the background, state kept.
            context.findActivity()?.moveTaskToBack(true)
        }
        tabBack.snapTo(0f)
    }

    // Compose the other tabs one frame after the first paint (the Posts tab
    // shows first); they then stay alive like Flutter's IndexedStack.
    var allTabs by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        allTabs = true
    }

    val navOffset by animateFloatAsState(if (chrome) 0f else 1.4f, tween(220, easing = FastOutSlowInEasing), label = "nav")
    // For the tabs' floating buttons (LocalNavHidden): past 1 the nav only clears its shadow.
    val navHidden = remember { { navOffset.coerceIn(0f, 1f) } }

    fun selectTab(i: Int) {
        // Double-tapping Explore opens search, keyboard up.
        val now = System.currentTimeMillis()
        if (i == 1 && now - lastExploreTap < 400) {
            lastExploreTap = 0L
            nav.push(Route.Search())
            return
        }
        if (i == 1) lastExploreTap = now
        // Re-tapping the active tab scrolls it to top (Posts also refreshes).
        if (i == index) {
            if (i == 0) app.feed.frontpageScrollSignal.value++ else app.feed.tabReselect(i).value++
            scrollConnection.fromTop[i] = 0f // that scroll isn't seen by the connection
        } else {
            index = i
            chrome = true // always reveal chrome when switching tabs
        }
    }

    SideBarDrawer(drawer, sideBar, selected = index, current = null, unread = unread, onTab = ::selectTab) {
    // The tabs' floating buttons follow the nav down as it hides (aboveFloatingNav).
    CompositionLocalProvider(LocalNavHidden provides navHidden.takeIf { bottomBar }) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        KeepAliveTabs(
            selected = index,
            count = 5,
            composeAll = allTabs,
            backPreview = { BackSwipeEasing.transform(tabBack.value) },
            modifier = Modifier.fillMaxSize().nestedScroll(scrollConnection),
        ) { i ->
            when (i) {
                // Its feed runs under the status bar; it pads its own top bar.
                0 -> FrontpageTab(selected = index == 0)
                1 -> ExploreTab(selected = index == 1) // runs under the status bar, with its own fade (#127)
                2 -> InboxScreen(reselect = inboxReselect, selected = index == 2) // under the status bar, with its own fade (#246)
                // Only while it's a tab (it was built for everyone).
                4 -> if (4 in order) com.bennybar.luli_for_reddit.feature.digest.DigestScreen(tab = true, selected = index == 4, reselect = digestReselect)
                // Under the status bar with its banner header (#293); it pads itself otherwise.
                else -> ProfileTab(selected = index == 3)
            }
        }
        // No fade under the status bar here for Inbox and Profile (#74's): Inbox has its own
        // (#246), and Profile's bar sits at the very top, so it only shaded the search bar (#248).
        if (bottomBar) {
        // A fade from the page colour behind the nav, so the pill never sits
        // directly on a post of the same tone; it hides with the nav.
        val scrim = MaterialTheme.colorScheme.surface
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = (1f - navOffset).coerceIn(0f, 1f) }
                .background(Brush.verticalGradient(listOf(scrim.copy(alpha = 0f), scrim.copy(alpha = 0.92f))))
                .navigationBarsPadding()
                .height(130.dp),
        )
        FloatingNav(
            selected = index,
            unread = unread,
            order = order,
            inboxInProfile = settings.inboxInProfile,
            showLabels = settings.navLabels,
            outline = settings.navOutline,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .graphicsLayer { translationY = size.height * navOffset },
            onSelected = ::selectTab,
        )
        }
    }
    }
    }
}

/**
 * A page the side bar opened (#111), e.g. Settings or a subreddit: one of its
 * destinations rather than a page pushed on top. Its top bar shows ☰ (via
 * [LocalSideBar]), the side bar swipes out over it and marks it, and Back
 * returns to Posts. With the side bar turned off (say, in the Settings it
 * opened) it's a plain page again.
 */
@Composable
fun SideBarPage(route: Route, content: @Composable () -> Unit) {
    val nav = LocalNavigator.current
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val unread by app.inbox.unreadCount.collectAsStateWithLifecycle()
    val drawer = rememberDrawerState(DrawerValue.Closed)
    SideBarDrawer(drawer, settings.navStyle != 0, selected = -1, current = route, unread = unread, onTab = nav::openTabFromSideBar, content = content)
}

/**
 * The side bar over [content] when [enabled], for the home shell and for the
 * pages it opens: [selected] is the current tab (-1: none), [current] the
 * current page it opened (null: the home shell).
 */
@Composable
private fun SideBarDrawer(
    drawer: DrawerState,
    enabled: Boolean,
    selected: Int,
    current: Route?,
    unread: Int,
    onTab: (Int) -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    // The drawer opens with the theme's spatial spring: Expressive's bounce
    // carries it past the screen's edge and shows the page behind it (#41).
    // Standard (no bounce) for the drawer, Expressive again inside it.
    val motion = MaterialTheme.motionScheme
    // How far a back swipe has gone, 0 → 1, while it closes the side bar (#332).
    val backSwipe = remember { Animatable(0f) }
    LaunchedEffect(drawer.currentValue) { if (drawer.currentValue == DrawerValue.Closed) backSwipe.snapTo(0f) }
    val backShift = { BackSwipeEasing.transform(backSwipe.value) * BackSwipeShift }
    MaterialTheme(motionScheme = MotionScheme.standard()) {
        ModalNavigationDrawer(
            drawerState = drawer,
            gesturesEnabled = enabled,
            drawerContent = {
                if (enabled) {
                    // Composed after the page, so Back closes the side bar before
                    // the page's own Back handlers run. A back swipe slides the bar
                    // out with the finger (#332): letting go closes it from there,
                    // cancelling slides it back.
                    PredictiveBackHandler(drawer.isOpen) { events ->
                        try {
                            events.collect { backSwipe.snapTo(it.progress) }
                            scope.launch { drawer.close() }
                        } catch (e: CancellationException) {
                            scope.launch { backSwipe.animateTo(0f) }
                            throw e
                        }
                    }
                    MaterialTheme(motionScheme = motion) {
                        // A tab on the home shell switches in place, under the closing bar.
                        // Anything that opens another page waits for the bar to finish
                        // closing: those pages appear with no transition (#118), which
                        // would cut its slide short (#140).
                        SideBar(
                            selected, current, unread, open = drawer.targetValue == DrawerValue.Open, backShift = backShift,
                            onTab = { i ->
                                if (current == null) {
                                    scope.launch { drawer.close() }
                                    onTab(i)
                                } else {
                                    scope.launch { drawer.close(); onTab(i) }
                                }
                            },
                        ) { pick -> scope.launch { drawer.close(); pick() } }
                    }
                }
            },
        ) {
            MaterialTheme(motionScheme = motion) {
                // How far open it is: its offset, from where it rests closed (off the screen's edge) to 0.
                val closedAt = remember { floatArrayOf(0f) }
                val progress = remember(drawer) {
                    {
                        val x = drawer.currentOffset
                        if (x.isNaN()) 0f else {
                            if (x < closedAt[0]) closedAt[0] = x
                            // A back swipe's slide counts too, so the ☰ follows the bar (#332).
                            if (closedAt[0] == 0f) 0f else ((1f - x / closedAt[0]) * (1f - backShift())).coerceIn(0f, 1f)
                        }
                    }
                }
                CompositionLocalProvider(
                    LocalSideBar provides if (enabled) ({ scope.launch { drawer.open() } }) else null,
                    LocalSideBarProgress provides progress,
                    content = content,
                )
            }
        }
    }
}

/** An entry's icon, in the side bar and in Settings › Side bar entries: outlined, like an unselected tab's. */
internal val SideBarItem.icon: ImageVector
    get() = when (this) {
        SideBarItem.SAVED -> Icons.Outlined.BookmarkBorder
        SideBarItem.CUSTOM_FEEDS -> Icons.Outlined.DynamicFeed
        SideBarItem.HISTORY -> Icons.Rounded.History
        SideBarItem.OFFLINE -> Icons.Outlined.OfflinePin
        SideBarItem.DRAFTS -> Icons.Outlined.EditNote
        SideBarItem.SETTINGS -> Icons.Outlined.Settings
        SideBarItem.RECENTLY_VISITED -> Icons.Outlined.Schedule
        SideBarItem.FAVORITES -> Icons.Outlined.StarBorder
    }

/** Its page open: filled, as the selected tab's is (#129). History has no filled form. */
internal val SideBarItem.selectedIcon: ImageVector
    get() = when (this) {
        SideBarItem.SAVED -> Icons.Rounded.Bookmark
        SideBarItem.CUSTOM_FEEDS -> Icons.Rounded.DynamicFeed
        SideBarItem.HISTORY -> Icons.Rounded.History
        SideBarItem.OFFLINE -> Icons.Rounded.OfflinePin
        SideBarItem.DRAFTS -> Icons.Rounded.EditNote
        SideBarItem.SETTINGS -> Icons.Rounded.Settings
        SideBarItem.RECENTLY_VISITED -> Icons.Rounded.Schedule
        SideBarItem.FAVORITES -> Icons.Rounded.Star
    }

/**
 * The side bar (Settings › Navigation): the four tabs, then your stuff,
 * Settings and subreddits, as Settings › Side bar entries orders them (#109).
 * [onTab] and [onPick] close it and run the choice.
 */
@Composable
private fun SideBar(selected: Int, current: Route?, unread: Int, open: Boolean, backShift: () -> Float, onTab: (Int) -> Unit, onPick: (() -> Unit) -> Unit) {
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    val session by app.session.state.collectAsStateWithLifecycle()
    val s = (session as? SessionState.LoggedIn)?.session
    val anonymous = s?.anonymous != false
    val username = s?.username.takeUnless { anonymous }
    // Your avatar and karma: one request, the first time something shows them.
    val me by app.feed.me.collectAsStateWithLifecycle()
    LaunchedEffect(open) { if (open) app.feed.loadMe() }
    // The Explore tab's list, so these cost no requests of their own.
    val subs by viewModel { SubscriptionsViewModel() }.subs.collectAsStateWithLifecycle()
    val visited by app.recentSubreddits.state.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    // Your favorites as last loaded until the list comes (#444), so they don't pop in each time.
    val favKey = username?.let { userScopedKey(app.prefs, it, "sidebar_favorites") }
    val loadedFavs = remember(subs) { (subs as? Async.Data)?.value?.filter { it.userHasFavorited } }
    LaunchedEffect(loadedFavs, favKey) {
        if (loadedFavs != null && favKey != null) app.prefs.setStringList(favKey, loadedFavs.flatMap { listOf(it.name, it.iconUrl.orEmpty()) })
    }
    val favorites = loadedFavs ?: remember(favKey) {
        favKey?.let { app.prefs.getStringList(it) }.orEmpty().chunked(2).filter { it.size == 2 }
            .map { (name, icon) -> Subreddit(name, "r/$name", "", "", 0, icon.ifEmpty { null }, userHasFavorited = true) }
    }
    val recent = remember(visited) { visited.map { it.asSubreddit() } }
    val scope = rememberCoroutineScope()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    ModalDrawerSheet(
        Modifier
            .width(300.dp)
            // A back swipe slides it toward its edge (#332).
            .graphicsLayer { translationX = size.width * backShift() * (if (rtl) 1f else -1f) },
        // Its rows scroll on under the status bar, behind a soft fade (#347), not cut off at a
        // solid strip: the top inset is the list's own padding instead of the sheet's.
        windowInsets = DrawerDefaults.windowInsets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Start),
    ) {
      Box {
        Column(Modifier.verticalScroll(rememberScrollState()).statusBarsPadding().padding(horizontal = 12.dp)) {
            if (username == null) {
                Text("Ilay", Modifier.padding(start = 16.dp, top = 20.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Browsing without an account",
                    Modifier.padding(start = 16.dp, top = 2.dp, bottom = 16.dp),
                    color = cs.onSurfaceVariant,
                )
            } else {
                // Your name and karma beside your picture, a size up (#167).
                // Pressed, it squares off with a light fill like the rows below (#483); the fill is
                // its only press feedback, without a grey ripple over it.
                val press = com.bennybar.luli_for_reddit.ui.rememberPressShape(28.dp)
                val pressFill = sideBarPressFill(press.source)
                Row(
                    Modifier
                        .padding(top = 8.dp, bottom = 8.dp)
                        .fillMaxWidth()
                        .clip(press.shape)
                        .background(if (selected == 3) cs.secondaryContainer else pressFill)
                        // Stands in for the Profile row (#64).
                        .clickable(interactionSource = press.source, indication = null) { onTab(3) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LetterAvatar(username, 64.dp, cs.primaryContainer, cs.onPrimaryContainer, imageUrl = me?.iconUrl, fontSize = 26.sp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (settings.sideBarUserPrefix) "u/$username" else username,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        me?.let {
                            Text(
                                "${compactNumber(it.linkKarma + it.commentKarma)} karma",
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            for (i in tabOrder(settings, username != null)) {
                val item = navItems[i]
                if (i == 3 && username != null) continue
                SideBarRow(
                    label = { Text(item.label) },
                    icon = { Icon(if (i == selected) item.on else item.off, null) },
                    badge = if (i == 2 && unread > 0) ({ Text(if (unread > 99) "99+" else "$unread") }) else null,
                    selected = i == selected,
                    onClick = { onTab(i) },
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp, horizontal = 16.dp), color = cs.surfaceVariant)
            // The Digest, while it's on: first, as it's a daily read (with the tabs when it's one).
            if (settings.digestEnabled && settings.digestPlace != 1 && username != null) {
                SideBarRow(
                    label = { Text("Digest") },
                    icon = { Icon(if (current == Route.Digest) Icons.Rounded.Newspaper else Icons.Outlined.Newspaper, null) },
                    selected = current == Route.Digest,
                    onClick = { onPick { if (current != Route.Digest) nav.openFromSideBar(Route.Digest) } },
                )
            }
            var afterList = false // the last thing shown was a subreddit list
            for ((item, shown) in settings.sideBarItems) {
                if (!shown) continue
                when (item) {
                    // Its switch in Data & storage hides it on Explore too.
                    SideBarItem.RECENTLY_VISITED -> if (settings.showRecentlyVisited) {
                        SideBarSubs(
                            "Recently visited", recent, current, onPick,
                            empty = "Subreddits you open will show here".takeIf { settings.trackHistory }, visits = visited.map { it.visits },
                            // As on Explore (#280): long-press to take one off the list.
                            onLongClick = { sub ->
                                scope.launch {
                                    val name = subredditName(sub.namePrefixed)
                                    if (confirmDialog("Remove $name?", "It leaves Recently visited. Opening it again adds it back.", "Remove")) {
                                        app.recentSubreddits.remove(sub.name)
                                    }
                                }
                            },
                        )
                        afterList = recent.isNotEmpty() || settings.trackHistory
                    }
                    SideBarItem.FAVORITES -> {
                        SideBarSubs("Favorites", favorites, current, onPick)
                        afterList = favorites.isNotEmpty()
                    }
                    else -> {
                        val route = when (item) {
                            SideBarItem.SAVED -> if (anonymous) continue else Route.Saved
                            SideBarItem.CUSTOM_FEEDS -> if (anonymous) continue else Route.CustomFeeds
                            SideBarItem.HISTORY -> Route.History
                            SideBarItem.OFFLINE -> Route.Offline
                            SideBarItem.DRAFTS -> Route.Drafts
                            else -> Route.Settings
                        }
                        // Moved below a subreddit list: set apart from it.
                        if (afterList) HorizontalDivider(Modifier.padding(vertical = 12.dp, horizontal = 16.dp), color = cs.surfaceVariant)
                        afterList = false
                        SideBarRow(
                            label = { Text(item.label) },
                            icon = { Icon(if (route == current) item.selectedIcon else item.icon, null) },
                            selected = route == current,
                            onClick = { onPick { if (route != current) nav.openFromSideBar(route) } },
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        // The status bar's fade, as the feeds' (HidingTopBar), in the sheet's colour.
        val fade = DrawerDefaults.modalContainerColor
        Box(
            Modifier
                .fillMaxWidth()
                .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 40.dp)
                .background(
                    Brush.verticalGradient(
                        0f to fade.copy(alpha = 0.85f),
                        0.35f to fade.copy(alpha = 0.6f),
                        0.7f to fade.copy(alpha = 0.2f),
                        1f to fade.copy(alpha = 0f),
                    ),
                ),
        )
      }
    }
}

/** A side bar row whose pill squares off a little while pressed, as the app's buttons do (#477). */
@Composable
private fun SideBarRow(
    label: @Composable () -> Unit, icon: @Composable () -> Unit, selected: Boolean, onClick: () -> Unit,
    badge: (@Composable () -> Unit)? = null, modifier: Modifier = Modifier,
) {
    val press = com.bennybar.luli_for_reddit.ui.rememberPressShape(28.dp)
    NavigationDrawerItem(
        label = label, selected = selected, onClick = onClick, modifier = modifier, icon = icon, badge = badge,
        shape = press.shape, interactionSource = press.source,
        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = sideBarPressFill(press.source)),
    )
}

/**
 * An unselected side bar row has no fill, so its shape only showed in the ripple's quick
 * flash: a light fill while pressed (at least a tap's 160 ms) shows it squaring off. It
 * fades in and out (#483).
 */
@Composable
private fun sideBarPressFill(source: androidx.compose.foundation.interaction.InteractionSource): Color {
    val fill = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
    val pressed = com.bennybar.luli_for_reddit.ui.pressShown(source)
    val color by animateColorAsState(if (pressed) fill else fill.copy(alpha = 0f), MaterialTheme.motionScheme.fastEffectsSpec(), label = "sideBarPress")
    return color
}

/** A titled list of subreddits in the side bar (#63); when it has none, [empty], or nothing. */
@Composable
private fun SideBarSubs(
    title: String, subs: List<Subreddit>, current: Route?, onPick: (() -> Unit) -> Unit,
    empty: String? = null, visits: List<Int>? = null, onLongClick: ((Subreddit) -> Unit)? = null,
) {
    if (subs.isEmpty() && empty == null) return
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    SectionHeader(title, Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))
    if (subs.isEmpty()) {
        Text(empty.orEmpty(), Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 8.dp), color = cs.onSurfaceVariant)
    }
    for ((i, sub) in subs.withIndex()) {
        // A followed user is a subscription to their profile, u_<name>.
        val route = if (sub.name.startsWith("u_")) Route.User(sub.name.removePrefix("u_")) else Route.Subreddit(sub.name)
        SideBarRow(
            label = { Text(subredditName(sub.namePrefixed), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            icon = { LetterAvatar(sub.name, 28.dp, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = sub.iconUrl, fontSize = 13.sp) },
            // Recently visited: how often you opened it (#92).
            badge = visits?.getOrNull(i)?.let { { Text("$it", color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium) } },
            selected = route == current,
            onClick = { onPick { if (route != current) nav.openFromSideBar(route) } },
            // A drawer item has no long-press: caught before the item's own click sees the
            // touch, and the rest of that touch is swallowed so it doesn't also open.
            modifier = if (onLongClick == null) Modifier else Modifier.pointerInput(sub.name) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    // null: still held, unmoved, when the long-press time ran out.
                    val ended = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var over = false
                        while (!over) {
                            val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id }
                            over = c == null || !c.pressed || c.isConsumed || (c.position - down.position).getDistance() > viewConfiguration.touchSlop
                        }
                    }
                    if (ended == null) {
                        onLongClick(sub)
                        do {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            e.changes.forEach { it.consume() }
                        } while (e.changes.any { it.pressed })
                    }
                }
            },
        )
    }
}

/**
 * IndexedStack: every tab stays composed (state, scroll position, running
 * effects), but only the selected one is measured, placed and drawn.
 * While a back swipe previews going back to Posts ([backPreview] above 0, #332),
 * Posts is drawn beneath the selected tab, which shrinks and fades a little.
 */
@Composable
private fun KeepAliveTabs(
    selected: Int,
    count: Int,
    composeAll: Boolean,
    modifier: Modifier = Modifier,
    backPreview: () -> Float = { 0f },
    content: @Composable (Int) -> Unit,
) {
    val peeking by remember { derivedStateOf { backPreview() > 0f } }
    val corner = with(LocalDensity.current) { 28.dp.toPx() }
    val surface = MaterialTheme.colorScheme.surface
    Layout(
        content = {
            for (i in 0 until count) {
                // Some tabs draw on the shell's background, so the shrinking one gets its own
                // while it shows over Posts.
                val tabModifier = if (i != selected || selected == 0) Modifier else Modifier
                    .graphicsLayer {
                        val b = backPreview()
                        if (b <= 0f) return@graphicsLayer
                        scaleX = 1f - 0.1f * b
                        scaleY = 1f - 0.1f * b
                        shape = RoundedCornerShape(corner * b)
                        clip = true
                    }
                    .then(if (peeking) Modifier.background(surface) else Modifier)
                Box(Modifier.fillMaxSize().then(tabModifier)) {
                    if (composeAll || i == selected || (i == 0 && peeking)) CompositionLocalProvider(LocalTabShown provides (i == selected)) { content(i) }
                }
            }
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val p = measurables[selected].measure(constraints)
        val under = if (peeking && selected != 0) measurables[0].measure(constraints) else null
        layout(p.width, p.height) {
            under?.place(0, 0)
            p.place(0, 0)
        }
    }
}

/**
 * Compact floating nav: a centred pill of icon buttons; the current tab
 * expands into a filled primary pill with its label (when labels are on).
 * Outlined and lifted so it reads apart from the posts behind it. Dragging
 * a finger along it moves the selection from tab to tab.
 */
@Composable
private fun FloatingNav(
    selected: Int,
    unread: Int,
    order: List<Int>,
    inboxInProfile: Boolean,
    showLabels: Boolean,
    outline: Boolean,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() < 0.5f
    val shape = RoundedCornerShape(32.dp)
    val haptic = LocalHapticFeedback.current
    // Each tab's horizontal span in the row, for drag hit-testing.
    val spans = remember { arrayOfNulls<ClosedFloatingPointRange<Float>>(navItems.size) }
    // A tab that left the bar keeps no span to be dragged onto.
    LaunchedEffect(order) { for (i in spans.indices) if (i !in order) spans[i] = null }
    val current by rememberUpdatedState(selected)
    val select by rememberUpdatedState(onSelected)
    // The tab under a finger sliding along the bar (#432): it's highlighted as the finger
    // passes, and opened when the finger lifts. Opening each one passed loaded them all.
    var dragTo by remember { mutableStateOf<Int?>(null) }
    // Your picture as the Profile tab's icon, signed in (#219).
    val session by app.session.state.collectAsStateWithLifecycle()
    val me by app.feed.me.collectAsStateWithLifecycle()
    val signedIn = app.session.username.isNotEmpty()
    LaunchedEffect(session, signedIn) { if (signedIn) app.feed.loadMe() }
    val avatar = me?.iconUrl?.takeIf { signedIn }
    Box(modifier.navigationBarsPadding().padding(bottom = 20.dp)) {
        Surface(
            Modifier
                .height(64.dp)
                .shadow(14.dp, shape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f)),
            shape = shape,
            // Fully solid so it stays legible over images.
            color = if (dark) cs.surfaceContainerHigh else cs.surfaceContainer,
            border = if (outline) BorderStroke(1.dp, cs.outlineVariant) else null,
        ) {
            Row(
                Modifier
                    .pointerInput(Unit) {
                        // Only switch once the finger is inside another tab, so a
                        // tab growing under it can't bounce the selection back.
                        fun pick(x: Float) {
                            val i = spans.indexOfFirst { it != null && x in it }
                            if (i >= 0 && i != (dragTo ?: current)) {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                dragTo = i
                            }
                        }
                        detectHorizontalDragGestures(
                            onDragStart = { pick(it.x) },
                            onHorizontalDrag = { change, _ -> pick(change.position.x) },
                            onDragEnd = {
                                dragTo?.takeIf { it != current }?.let(select)
                                dragTo = null
                            },
                            onDragCancel = { dragTo = null },
                        )
                    }
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val digestUnread = if (4 in order) com.bennybar.luli_for_reddit.feature.digest.rememberDigestUnread() else 0
                // Inbox in Profile: no Inbox tab, and Profile carries its badge.
                for (i in order) {
                    val item = navItems[i]
                    NavButton(
                        item = item,
                        selected = (dragTo ?: selected) == i,
                        badge = when (i) {
                            (if (inboxInProfile) 3 else 2) -> unread
                            4 -> digestUnread
                            else -> 0
                        },
                        avatar = if (i == 3) avatar else null,
                        showLabel = showLabels,
                        onClick = { onSelected(i) },
                        modifier = Modifier.onPlaced { c ->
                            val x = c.positionInParent().x
                            spans[i] = x..(x + c.size.width)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NavButton(
    item: NavItem,
    selected: Boolean,
    badge: Int,
    avatar: String?,
    showLabel: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(if (selected) cs.onPrimary else cs.onSurfaceVariant, tween(250), label = "navFg")
    val pillColor by animateColorAsState(if (selected) cs.primary else cs.primary.copy(alpha = 0f), tween(250), label = "navBg")
    Row(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(pillColor)
            // A tab, for screen readers: "Inbox, tab, selected".
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            // The selected pill grows to fit its label with a little bounce.
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow))
            .padding(horizontal = if (selected && showLabel) 18.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon: @Composable () -> Unit = {
            if (avatar != null) {
                // Ringed in the tab's colour, so selected still reads as selected.
                AsyncImage(
                    avatar,
                    item.label,
                    Modifier.size(26.dp).clip(CircleShape).border(1.5.dp, contentColor, CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Icon(if (selected) item.on else item.off, item.label, Modifier.size(24.dp), tint = contentColor)
            }
        }
        if (badge > 0) {
            BadgedBox(badge = { Badge { Text(if (badge > 99) "99+" else "$badge") } }) { icon() }
        } else {
            icon()
        }
        if (selected && showLabel) {
            Spacer(Modifier.width(8.dp))
            Text(item.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = contentColor, maxLines = 1)
        }
    }
}

private suspend fun maybeCheckUpdates(context: android.content.Context) {
    if (!app.settings.value.checkUpdates) return
    // Once a week at most (#303): counted from the last launch check.
    val now = System.currentTimeMillis()
    if (app.settings.value.updateCheckWeekly && now - (app.prefs.getLong(LAST_UPDATE_CHECK) ?: 0) < 7 * 24 * 3_600_000L) return
    app.prefs.setLong(LAST_UPDATE_CHECK, now)
    val info = UpdateChecker.check() ?: return
    val download = Overlays.show<Boolean> { done ->
        AlertDialog(
            onDismissRequest = { done(null) },
            title = { Text("Update available — v${info.version}") },
            text = { UpdateNoticeText("A newer version of Ilay is available on GitHub.", info.notes) },
            dismissButton = { TextButton(onClick = { done(false) }) { Text("Later") } },
            confirmButton = { Button(onClick = { done(true) }) { Text(updateButtonLabel()) } },
        )
    }
    if (download == true) getUpdate(context, info)
}

private const val LAST_UPDATE_CHECK = "lastUpdateCheck"

/**
 * One-time, opt-in suggestion to enable inbox notifications (shown on an
 * early app open). Declining or enabling both mark it as handled so we never
 * nag again — it stays fully controllable in Settings either way.
 */
private suspend fun maybeSuggestNotifications() {
    val prefs = app.prefs
    if (prefs.getBool(NOTIF_PROMPTED_PREF) == true) return
    if (app.settings.value.notifyInbox) return
    prefs.setBool(NOTIF_PROMPTED_PREF, true)
    val enable = Overlays.show<Boolean> { done ->
        AlertDialog(
            onDismissRequest = { done(null) },
            icon = { Icon(Icons.Outlined.NotificationsActive, null) },
            title = { Text("Get notified of replies?") },
            text = {
                Text(
                    "Ilay can check your Reddit inbox in the background (about every 15 " +
                        "minutes) and notify you of replies, mentions and messages.\n\n" +
                        "It uses simple polling — no Firebase or tracking. You can change " +
                        "this anytime in Settings.",
                )
            },
            dismissButton = { TextButton(onClick = { done(false) }) { Text("Not now") } },
            confirmButton = { Button(onClick = { done(true) }) { Text("Enable") } },
        )
    }
    if (enable != true) return
    val granted = app.inbox.requestPermission()
    if (!granted) return
    app.settings.setNotifyInbox(true)
    app.inbox.pollInbox(false) // prime, don't notify for existing unread
    app.inbox.registerPolling()
}

/** How a back swipe's progress turns into movement: Material's predictive-back curve (#332). */
internal val BackSwipeEasing = CubicBezierEasing(0.1f, 0.1f, 0f, 1f)

/** How much of its width the side bar slides out under a full back swipe (#332). */
private const val BackSwipeShift = 0.6f
