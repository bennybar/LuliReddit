package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.material3.ripple
import com.bennybar.luli_for_reddit.ui.dropBelow
import com.bennybar.luli_for_reddit.feature.media.RevealedMedia
import com.bennybar.luli_for_reddit.ui.rememberPressShape
import com.bennybar.luli_for_reddit.ui.pressShown
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.Dp
import com.bennybar.luli_for_reddit.ui.RefreshBox
import com.bennybar.luli_for_reddit.ui.Loading
import com.bennybar.luli_for_reddit.core.timeAgoPhrase
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bennybar.luli_for_reddit.feature.digest.DigestView
import com.bennybar.luli_for_reddit.feature.digest.digestRows
import com.bennybar.luli_for_reddit.feature.digest.rememberDigestUnread
import com.bennybar.luli_for_reddit.feature.digest.rememberDigestView
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.bennybar.luli_for_reddit.ui.PRESSED_CORNER
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.size.Dimension
import coil3.size.Size
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.data.TopTime
import com.bennybar.luli_for_reddit.feature.foryou.DealIn
import com.bennybar.luli_for_reddit.feature.foryou.HomeLoadingDeck
import com.bennybar.luli_for_reddit.feature.foryou.HomeStatus
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.settings.PostDisplay
import com.bennybar.luli_for_reddit.settings.postsTabKey
import com.bennybar.luli_for_reddit.ui.ErrorView
import com.bennybar.luli_for_reddit.ui.Overlays
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import androidx.compose.foundation.layout.calculateStartPadding
import com.bennybar.luli_for_reddit.model.Post
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlin.math.roundToInt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity

/** The [FeedController] for [feedKey], re-fetched after an account switch. [onHome]: the Posts tab's. */
@Composable
fun rememberFeedController(feedKey: String, onHome: Boolean = false): FeedController {
    val version by app.feed.version.collectAsState()
    // Started right here (not in an effect) so the cached page can paint a frame sooner.
    // Not the Posts tab's while a link from another app is open over it (#430).
    val held = app.holdFrontpage && onHome && feedKey == app.homeStartKey
    val controller = remember(feedKey, version) { app.feed.controller(feedKey).also { if (!held) it.start() } }
    // Home shown after the link's screen (← or back into Ilay): it loads now.
    if (held) LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (app.linkScreenOpened) app.releaseFrontpage() }
    return controller
}

/**
 * Builds cards about a screen ahead (Flutter's 1200px cache extent; the
 * default is one item), so they're laid out and their images decoding before
 * they appear.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun rememberFeedListState(): LazyListState =
    rememberLazyListState(cacheWindow = remember { LazyLayoutCacheWindow(ahead = 440.dp, behind = 440.dp) })

/**
 * Scrollable list of posts for a feed key ('' = frontpage, subreddit name,
 * or `m::user::name`). [header] is rendered as the first scrolling item
 * (e.g. a big title).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PostListView(
    feedKey: String,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    topPadding: Dp = 0.dp, // room for a top bar floating over the list
    /** How far up (px) that bar has slid away: the refresh spinner follows it (#473). */
    barShift: () -> Int = { 0 },
    listState: LazyListState = rememberFeedListState(),
    /**
     * Past the chips in the list, a second row of them floats here (#73): where
     * it goes, given its height, so it moves with the top bar and leaves with it.
     */
    floatingChipsY: ((Int) -> Int)? = null,
    /** The floating row's height while it's there, 0 when it's gone: the bar leaves with it (#320). */
    onFloatingChipsHeight: (Int) -> Unit = {},
    /** Bumped to go to the top and refresh, with the spinner (the Refresh floating button, #90). */
    refreshRequests: Int = 0,
    /** Hosted by the Posts tab: its re-tap and Back signals, and Home's hidden subreddits, apply. */
    postsTab: Boolean = false,
    /** Bumped to take the posts you've read off the list, with Undo (the Hide read posts floating button, #99). */
    hideReadRequests: Int = 0,
) {
    val controller = rememberFeedController(feedKey, onHome = postsTab)
    val ui by controller.ui.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val view = rememberView()
    val scope = rememberCoroutineScope()
    val listPadding = remember(topPadding) { PaddingValues(start = 7.dp, top = topPadding, end = 7.dp, bottom = 130.dp) }
    var refreshing by remember { mutableStateOf(false) }
    val isFrontpage = feedKey.isEmpty()
    // With the Posts tab on r/all (Settings) the frontpage is a pushed page: plain, no For You / Blend / Home.
    val engines = isFrontpage && !settings.postsTabAll
    val homeMode = engines && settings.redditHomeAllowed && settings.redditHomeFeed
    // Home and For You load behind the shuffling deck.
    val deckMode = engines && (homeMode || settings.forYouFeed)
    // The loading deck was just showing: deal the first cards in.
    var dealHome by remember { mutableStateOf(false) }
    // The Digest's chip (Settings › Digest › Show Digest in › Posts chip): the digest in place of the feed.
    val digestChip = engines && postsTab && settings.digestEnabled && settings.digestPlace == 0 && app.session.session?.anonymous == false
    val showDigest = digestChip && app.digest.onPosts.collectAsStateWithLifecycle().value
    var digestView: DigestView? = null
    val chipsState = rememberLazyListState()
    val floatingChipsState = rememberLazyListState()
    val chipsIn: @Composable (LazyListState, Float) -> Unit = { state, outline -> Column {
        FeedChips(
            outline = outline,
            sort = controller.sort,
            time = controller.time,
            state = state,
            onPick = { s, t -> controller.changeSort(s, t) },
            isFrontpage = engines,
            forYou = settings.forYouFeed && engines,
            onForYou = controller::selectForYou,
            redditHome = homeMode,
            onRedditHome = if (settings.redditHomeAllowed) controller::selectRedditHome else null,
            blend = settings.forYouFeed && settings.blendHome && settings.redditHomeAllowed && engines,
            onBlend = if (settings.redditHomeAllowed) controller::selectBlend else null,
            digest = showDigest,
            onDigest = if (digestChip) ({ on: Boolean -> app.digest.onPosts.value = on }) else null,
        )
    } }
    // Under a fixed top bar (subreddits, custom feeds, #86) the floating row
    // follows the finger on its own, as Home's does with its bar: out as you
    // scroll down, back in as you scroll up. Home passes its own place for it.
    val ownFloat = floatingChipsY == null && !postsTab && settings.floatingChips
    var rowHeight by remember { mutableIntStateOf(0) }
    var chipsShift by remember { mutableFloatStateOf(0f) } // 0 = shown, -rowHeight = hidden
    var chipsSettling by remember { mutableStateOf<Job?>(null) }
    var chipsUp by remember { mutableStateOf(false) }
    val chipsScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) chipsSettling?.cancel()
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                chipsShift = (chipsShift + consumed.y).coerceIn(-rowHeight.toFloat(), 0f)
                if (consumed.y != 0f) chipsUp = consumed.y > 0f
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                // Don't rest half way: it finishes the way you were going.
                val to = if (chipsUp) 0f else -rowHeight.toFloat()
                if (chipsShift != to) {
                    chipsSettling?.cancel()
                    chipsSettling = scope.launch { animate(chipsShift, to, animationSpec = tween(200)) { v, _ -> chipsShift = v } }
                }
                return Velocity.Zero
            }
        }
    }
    val chipsAt: ((Int) -> Int)? = floatingChipsY ?: if (ownFloat) ({ _: Int -> chipsShift.roundToInt() }) else null
    // Floating: from the moment the list's row leaves its place until it's back
    // in it, the row on show is the floating one, so it looks like one row (#80).
    val floating = chipsAt != null
    val chipsY by rememberUpdatedState(chipsAt)
    // How far the list's row is past the floating one's spot, measured from where
    // that spot is now: the top bar moves, and a fixed line (the list's top
    // padding) swapped them with the row still below the bar, in Full mode
    // under its title, so the chips jumped up over it (#89). Null: not in view.
    val rowPast by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val row = info.visibleItemsInfo.firstOrNull { it.key == "sortbar" } ?: return@derivedStateOf null
            val rowY = row.offset - info.viewportStartOffset
            (chipsY?.invoke(rowHeight) ?: info.beforeContentPadding) - rowY
        }
    }
    // The bar is leaving while the list's row is still right under it, its own place (#362):
    // the first scroll down from the top, with no title row in the list. The bar goes faster
    // than the list (it takes the chips' height with it, #320), so the floating spot is
    // above the list's row and the row would just scroll up under the status bar's fade.
    // The floating row takes over then and leaves with the bar, as it does every other time.
    val barPlacedNoTitle by rememberUpdatedState(header == null && floatingChipsY != null)
    val leavingWithBar by remember(listState) {
        derivedStateOf {
            val place = chipsY ?: return@derivedStateOf false
            if (!barPlacedNoTitle) return@derivedStateOf false
            val info = listState.layoutInfo
            if (info.visibleItemsInfo.none { it.key == "sortbar" }) return@derivedStateOf false
            place(rowHeight) < info.beforeContentPadding
        }
    }
    val past by remember(listState) {
        derivedStateOf {
            // At the list's very top its row is in its own place, whatever the bar does. The
            // Expandable header folds and opens only there, and as it opened the bar grew a
            // frame before the list moved: the row counted as past, hid, and the floating
            // one sat under the bar's old height, behind it. No chips for a frame (#251).
            if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0) false
            else if (leavingWithBar) true
            else rowPast?.let { it > 0 } ?: (listState.layoutInfo.totalItemsCount > 0)
        }
    }
    // Fades in as it leaves the list's row, so it isn't there the moment they swap.
    val floatingOutline by remember(listState) {
        derivedStateOf {
            val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "sortbar" }
            val by = rowPast
            if (leavingWithBar) 1f
            else if (row == null || rowHeight == 0 || by == null) 1f else (by.toFloat() / rowHeight).coerceIn(0f, 1f)
        }
    }
    val isData = ui is FeedUi.Data || showDigest
    LaunchedEffect(past, floating) {
        if (!floating) return@LaunchedEffect
        val (from, to) = if (past) chipsState to floatingChipsState else floatingChipsState to chipsState
        to.scrollToItem(from.firstVisibleItemIndex, from.firstVisibleItemScrollOffset)
    }
    val chips: @Composable () -> Unit = {
        Box(
            Modifier
                .dropBelow() // the chips stay, as Inbox's: only the posts come down (#485)
                .onSizeChanged { rowHeight = it.height }
                .graphicsLayer { alpha = if (floating && isData && past) 0f else 1f },
        ) { chipsIn(chipsState, 0f) }
    }

    fun refresh(haptic: Boolean = true) {
        digestView?.let {
            if (haptic) Haptics.medium(view)
            it.refresh(manual = true)
            return
        }
        if (refreshing) return
        if (haptic) Haptics.medium(view)
        RevealedMedia.ids.clear() // blurred again (#535)
        scope.launch {
            refreshing = true
            try {
                controller.refresh()
            } finally {
                refreshing = false
            }
        }
    }

    LaunchedEffect(refreshRequests) {
        if (refreshRequests == 0 || controller.ui.value !is FeedUi.Data) return@LaunchedEffect
        listState.scrollToItem(0)
        refresh()
    }

    LaunchedEffect(hideReadRequests) {
        if (hideReadRequests == 0) return@LaunchedEffect
        // The first post card showing below the top padding, as Browse media opens on.
        val top = listState.layoutInfo.visibleItemsInfo.firstOrNull {
            (it.contentType as? String)?.startsWith("post_") == true && it.offset + it.size > 0
        }?.key as? String
        val shown = (controller.ui.value as? FeedUi.Data)?.state
        // The ones that are showing: a read post a filter already hid isn't one the button hides.
        // Counted first: with none, nothing is taken out (they went with no Undo).
        val rules = HideRules.now(feedKey, shown?.readAtLoad ?: emptySet())
        val hidden = shown?.posts?.distinctBy { it.id }?.count { it.id in app.history.ids.value && rules.why(it) == null } ?: 0
        val before = if (hidden == 0) null else controller.hideRead()
        if (before == null) {
            nav.showSnackbar("No read posts here")
            return@LaunchedEffect
        }
        controller.afterHideRead = firstLeftFrom(before, app.history.ids.value, top)
        nav.showSnackbar("Hid $hidden read post${if (hidden == 1) "" else "s"}", actionLabel = "Undo") { controller.unhideRead(before) }
    }

    // Returning to the feed after a pushed route (e.g. a post) is popped, or
    // to the app: the frontpage keeps its posts for 30 minutes, then loads
    // anew; other feeds stage fresh posts behind a "New posts" pill once
    // stale. (The first resume is this screen opening.)
    var resumedOnce by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        when {
            !resumedOnce -> {
                resumedOnce = true
                // Home kept in memory under a new screen (Android replaced it without ending
                // the app, e.g. swiped from recents on some phones): it was loaded long ago,
                // so it follows "Keep feed for" as a return would (#470). A new feed is loading.
                if (isFrontpage) controller.refreshIfExpired() else controller.reloadIfOld()
            }
            isFrontpage -> controller.refreshIfExpired()
            // A favorite shown on Home (#311) follows Home's "Refresh feed on open".
            postsTab && controller.reloadIfBack() -> Unit
            else -> controller.refreshIfStale()
        }
    }

    // A sort / feed change replaces the list: start the new one at the top.
    val isLoading = ui is FeedUi.Loading
    LaunchedEffect(isLoading) { if (isLoading) listState.scrollToItem(0) }
    // So does the Digest chip, either way (not on first showing: the list keeps its place).
    var digestShown by remember { mutableStateOf(showDigest) }
    LaunchedEffect(showDigest) {
        if (showDigest != digestShown) listState.scrollToItem(0)
        digestShown = showDigest
    }
    if (showDigest) digestView = rememberDigestView()

    if (postsTab) {
        // Posts tab only: respond to the "tap active tab" signal — scroll to
        // top, or refresh (with a visible spinner) when already there.
        // Keyed on the controller too: an account switch swaps it, and the
        // re-tap refresh must hit the current one.
        LaunchedEffect(listState, controller) {
            app.feed.frontpageScrollSignal.drop(1).collect {
                // No list yet (loading / error): ignore, as Flutter (whose
                // scroll controller is only attached to the loaded list).
                if (controller.ui.value !is FeedUi.Data) return@collect
                if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20) {
                    listState.animateScrollToItem(0)
                } else {
                    Haptics.medium(view)
                    refresh(haptic = false)
                }
            }
        }
        // Back on the Posts tab (Settings → Back scrolls Posts to top).
        LaunchedEffect(listState) {
            app.feed.frontpageBackSignal.drop(1).collect { listState.animateScrollToItem(0) }
        }
    }
    // Home (and Blend's Home posts): follow the card on screen in the hidden
    // reddit.com page, so Reddit's own "seen" tracking matches what was
    // actually read and the next load brings new posts. (Cards not on its
    // page are ignored there.)
    val blendMode = engines && settings.forYouFeed && settings.blendHome && settings.redditHomeAllowed
    if (homeMode || blendMode) LaunchedEffect(listState) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.firstOrNull { (it.contentType as? String)?.startsWith("post_") == true }?.key as? String
        }.distinctUntilChanged().collect { id -> if (id != null) app.forYou.redditHome.viewing(id) }
    }

    Box(modifier.fillMaxSize().then(if (ownFloat) Modifier.nestedScroll(chipsScroll) else Modifier)) {
        RefreshBox(
            isRefreshing = digestView?.refreshing ?: refreshing,
            onRefresh = { refresh() },
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = topPadding,
            // Under the chips, which stay put (#485): from under the row while it's in its place.
            indicatorShift = {
                val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "sortbar" }
                barShift() + if (row == null) 0 else (row.offset + rowHeight).coerceAtLeast(0)
            },
            contentDrops = false,
        ) {
            val dv = digestView
            if (dv != null) {
                LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (header != null) item(key = "header", contentType = "header") { header() }
                    item(key = "sortbar", contentType = "sortbar") { chips() }
                    digestRows(dv)
                }
            } else when (val u = ui) {
                FeedUi.Loading -> {
                    // Home (no saved page to show yet): the shuffling deck with a
                    // live count of posts found; its cards are then dealt in.
                    if (deckMode) SideEffect { dealHome = true }
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = listPadding, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (header != null) item(key = "header", contentType = "header") { header() }
                        item(key = "sortbar", contentType = "sortbar") { chips() }
                        if (deckMode) {
                            item(key = "deck") {
                                Column {
                                    Spacer(Modifier.height(58.dp))
                                    HomeLoadingDeck(forYou = !homeMode)
                                }
                            }
                        } else {
                            items(5, key = { "sk$it" }, contentType = { "skeleton" }) {
                                PostSkeleton()
                            }
                        }
                    }
                }
                is FeedUi.Error -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = topPadding)) {
                    if (header != null) item(key = "header", contentType = "header") { header() }
                    // The chips stay, so another sort or feed can be picked from here (with the
                    // other lists' side padding).
                    item(key = "sortbar", contentType = "sortbar") { Box(Modifier.padding(horizontal = 7.dp)) { chips() } }
                    item(key = "error") {
                        // A quarantined or gated subreddit: opt in right here.
                        val reason = (u.error as? RedditApiException)?.reason
                        val canOptIn by produceState(false, reason) { value = app.repository.canOptIn(reason) }
                        if (canOptIn && !feedKey.startsWith("m::")) {
                            ErrorView(u.error, Modifier.height(360.dp), retryLabel = "View anyway", onRetry = {
                                scope.launch {
                                    try {
                                        app.repository.optInSubreddit(feedKey, reason!!)
                                        controller.retry()
                                    } catch (e: Exception) {
                                        nav.showActionError("opt in", e)
                                    }
                                }
                            })
                        } else {
                            ErrorView(u.error, Modifier.height(360.dp), onRetry = controller::retry)
                        }
                    }
                }
                is FeedUi.Data -> FeedList(
                    postsTab = postsTab,
                    feedKey = feedKey,
                    state = u.state,
                    controller = controller,
                    listState = listState,
                    header = header,
                    homeMode = homeMode,
                    deckMode = deckMode,
                    dealHome = dealHome,
                    onDealt = { dealHome = false },
                    chips = chips,
                    chipsHeight = { if (settings.floatingChips) rowHeight else 0 },
                    listPadding = listPadding,
                    onRetry = { refresh() },
                )
            }
        }
        // Kept composed while it's not on show (placed off screen): made only once the list's
        // row went past, it missed a frame each time the two swapped, and as a header folds
        // slowly they swap back and forth, so the chips blinked (#242, #248).
        // The status bar's fade under the floating chips, not over them (#396), as the bar has it.
        if (floatingChipsY != null) StatusBarFade()
        if (chipsAt != null && isData) {
            var height by remember { mutableIntStateOf(0) }
            // Only the bar that places it (Home's, a subreddit's): its own float has no bar.
            if (floatingChipsY != null) {
                val report by rememberUpdatedState(onFloatingChipsHeight)
                LaunchedEffect(height) { report(height) }
                DisposableEffect(Unit) { onDispose { report(0) } }
            }
            val barColor = MaterialTheme.colorScheme.surface
            Box(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { height = it.height }
                    .offset { IntOffset(0, if (past) chipsAt(height) else -100_000) }
                    // The top bar's own surface, so posts don't show between the chips;
                    // it fades in with the outline, so the swap with the list's row doesn't show.
                    // Transparent (#91): just the outlined chips over the posts, as before 2.0.58.
                    .then(if (settings.floatingChipsSolid) Modifier.drawBehind { drawRect(barColor, alpha = floatingOutline) } else Modifier)
                    // The list's own side padding, so it's right over the list's row (#83).
                    .padding(horizontal = 7.dp),
                // On the solid background the chips need no outline to stand out (#132).
            ) { chipsIn(floatingChipsState, if (settings.floatingChipsSolid) 0f else floatingOutline) }
        }
        val pending = !showDigest && settings.newPostsPill && (ui as? FeedUi.Data)?.state?.hasPending == true
        if (pending) {
            NewPostsPill(
                Modifier.align(Alignment.TopCenter).padding(top = 8.dp + topPadding),
                onClick = {
                    controller.applyPending()
                    scope.launch { listState.animateScrollToItem(0) }
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FeedList(
    feedKey: String,
    postsTab: Boolean,
    state: FeedState,
    controller: FeedController,
    listState: LazyListState,
    header: (@Composable () -> Unit)?,
    homeMode: Boolean,
    deckMode: Boolean,
    dealHome: Boolean,
    onDealt: () -> Unit,
    chips: @Composable () -> Unit,
    /** The floating chips' height when they can float over the list (0 otherwise), in px. */
    chipsHeight: () -> Int,
    listPadding: PaddingValues,
    onRetry: () -> Unit,
) {
    val homeStatus = if (homeMode) app.forYou.redditHome.status.collectAsStateWithLifecycle().value else null
    val dismissible = feedKey.isEmpty() && deckMode
    // Home's hidden subreddits apply on the front page, and on the Posts tab when it shows r/all
    // (not to a favorite shown there, #311).
    val mainFeed = feedKey.isEmpty() || feedKey == app.settings.value.postsTabKey
    val frontpage = feedKey.isEmpty() || (postsTab && mainFeed)
    val posts = rememberShownPosts(feedKey, state.posts, state.readAtLoad)
    // Posts a rule left out, each once: a post repeated at a page boundary isn't hidden.
    val hidden = remember(state.posts, posts) { state.posts.mapTo(HashSet()) { it.id }.size - posts.size }

    // The first cards after the deck are dealt in once each, and only just after the list
    // lands: a card shown later (scrolled to, or rebuilt by Home's upgrade with another
    // content type) is never dealt again. (Calm often shows only one or two cards.)
    val dealt = remember(dealHome) { HashSet<String>() }
    if (dealHome) LaunchedEffect(Unit) { delay(1000); onDealt() }
    // A cached page scrolled by hand: its fresh page waits behind "New posts".
    LaunchedEffect(listState, controller) {
        snapshotFlow { listState.isScrollInProgress }.collect { if (it) controller.userScrolled() }
    }

    // Paging is triggered by reaching rows near the end. If the filters hide
    // (almost) everything loaded, there are no rows to reach and the list
    // can't scroll, so the feed stalled blank. Keep fetching instead, up to a
    // bound in case nothing ever matches: posts looked through, read ones included (#492).
    val lookedEnough = state.lookedAt >= state.lookUntil
    // (lookedAt too: a fresh first page the same as the saved one painted changed nothing else.)
    LaunchedEffect(posts.size, state.hasMore, state.loadingMore, state.lookedAt, state.lookUntil) {
        // (Not after a failed page: that would retry in a loop. The footer offers Retry.)
        if (posts.size < 10 && state.hasMore && !state.loadingMore && !state.moreFailed && !lookedEnough) controller.loadMore(catchUp = true)
    }

    // Page early, 10 cards from the end (a fast flick covers several cards in
    // less time than a page takes to arrive), and warm the image cache for
    // the cards just below the screen — same URL and decode size as the card.
    val context = LocalContext.current
    val decodeWidth = feedDecodeWidth()
    val prefetched = remember { HashSet<String>() }
    val latestPosts by rememberUpdatedState(posts)
    // Posts only: the one-time Digest offer under the chips.
    val offer = postsTab && mainFeed && com.bennybar.luli_for_reddit.feature.digest.rememberDigestOffer()
    // Posts only: Reddit is ending API keys, for an account signed in with one.
    val apiKeyNotice = postsTab && mainFeed && com.bennybar.luli_for_reddit.feature.home.rememberApiKeyNotice()
    val suspension = if (postsTab && mainFeed) com.bennybar.luli_for_reddit.feature.home.rememberSuspension() else null
    val headerCount = (if (header != null) 2 else 1) + (if (offer) 1 else 0) + (if (apiKeyNotice) 1 else 0) +
        (if (suspension != null) 1 else 0) // header + sort bar (+ the cards)
    // Back from Browse media (#103): the post it was on comes to the top.
    val firstPostRow by rememberUpdatedState(headerCount + if (homeStatus is HomeStatus.Saved || homeStatus is HomeStatus.FellBack) 1 else 0)
    // After the Hide read posts button (#493): once the list shows without them, to the first
    // post left below where it was. (Set straight away, the scroll used the old list's rows.)
    LaunchedEffect(posts) {
        controller.afterHideRead?.let {
            controller.afterHideRead = null
            controller.browsedTo.value = it
        }
    }
    LaunchedEffect(controller) {
        controller.browsedTo.filterNotNull().collect { id ->
            controller.browsedTo.value = null
            val i = latestPosts.indexOfFirst { it.id == id }
            if (i >= 0) {
                listState.scrollToItem(firstPostRow + i)
                // The top of the list sits under the floating chips: bring the card down
                // by the row's height, so its header stays visible (#107).
                val below = chipsHeight()
                if (below > 0) listState.scrollBy(-below.toFloat())
            }
        }
    }
    // 10 posts from the end = 11 rows counting the footer.
    // Not once it stopped looking for posts to show (#492): with none on screen, the end is
    // always near, and paging went on through every post.
    val stoppedLooking by rememberUpdatedState(posts.size < 10 && lookedEnough)
    LoadMoreNearEnd(listState, fromEnd = 11, page = state.posts.size to state.after, onLoadMore = { if (!stoppedLooking) controller.loadMore() })
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last ->
                val ps = latestPosts
                val postIndex = last - headerCount
                // Mini cards only show small thumbnails; not worth warming.
                val s = app.settings.value
                if (s.postDisplay == PostDisplay.MINI) return@collect
                val loader = SingletonImageLoader.get(context)
                for (p in ps.drop((postIndex + 1).coerceAtLeast(0)).take(8)) {
                    val url = feedImageUrl(p, s) ?: continue
                    if (!prefetched.add(url)) continue
                    loader.enqueue(
                        ImageRequest.Builder(context).data(url)
                            .size(Size(Dimension(decodeWidth), Dimension.Undefined)).build(),
                    )
                }
            }
    }

    // Load-time stats: the first posts on screen since the app started (once).
    if (posts.isNotEmpty()) LaunchedEffect(Unit) { com.bennybar.luli_for_reddit.core.Analytics.feedShown() }

    // Settings › Mark read on scroll (#201): a post counts as read once it has gone off the
    // top of the screen, scrolled past, not as soon as it has been on screen a second.
    LaunchedEffect(listState) {
        var prev = listState.firstVisibleItemIndex
        snapshotFlow { listState.firstVisibleItemIndex }.collect { first ->
            val s = app.settings.value
            if (first > prev && s.markReadOnScroll && s.trackHistory) {
                val ps = latestPosts
                for (row in prev until first) ps.getOrNull(row - firstPostRow)?.let(app.history::markViewed)
            }
            prev = first
        }
    }

    // Compact's flat rows (#284) reach past the list's side inset to the screen's edges,
    // and sit closer together.
    val display by remember { app.settings.state.map { it.postDisplay }.distinctUntilChanged() }.collectAsState(app.settings.value.postDisplay)
    val sideInset = listPadding.calculateStartPadding(androidx.compose.ui.unit.LayoutDirection.Ltr)
    CompositionLocalProvider(LocalFeedSideInset provides sideInset) {
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = listPadding,
        verticalArrangement = Arrangement.spacedBy(if (display == PostDisplay.COMPACT) 6.dp else 10.dp),
    ) {
        if (header != null) item(key = "header", contentType = "header") { header() }
        item(key = "sortbar", contentType = "sortbar") { chips() }
        if (apiKeyNotice) item(key = "api_key_notice", contentType = "api_key_notice") { com.bennybar.luli_for_reddit.feature.home.ApiKeyNoticeCard() }
        if (suspension != null) item(key = "suspended_notice", contentType = "suspended_notice") { com.bennybar.luli_for_reddit.feature.home.SuspendedNoticeCard(suspension) }
        if (offer) item(key = "digest_offer", contentType = "digest_offer") { com.bennybar.luli_for_reddit.feature.digest.DigestOfferCard() }
        // Not your live Home: say what this is instead (until the next load works).
        if (homeStatus is HomeStatus.Saved || homeStatus is HomeStatus.FellBack) {
            item(key = "homestatus", contentType = "homestatus") { HomeStatusStrip(homeStatus, onRetry) }
        }
        items(posts.size, key = { posts[it].id }, contentType = { "post_${posts[it].type}" }) { i ->
            val p = posts[i]
            if (deckMode && i < 3) {
                // The first cards after the loading deck are dealt in.
                val deal = remember(p.id) { dealHome && dealt.add(p.id) }
                DealIn(i, animate = deal) { CompositionLocalProvider(LocalDismissible provides dismissible, LocalFrontpage provides frontpage) { PostCard(p) } }
            } else {
                CompositionLocalProvider(LocalDismissible provides dismissible, LocalFrontpage provides frontpage) { PostCard(p) }
            }
        }
        item(key = "footer", contentType = "footer") {
            val muted = MaterialTheme.colorScheme.onSurfaceVariant
            Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                when {
                    state.loadingMore -> {
                        Loading()
                        // Looking for posts to show (#492): how far it got.
                        if (posts.size < 10 && state.lookedAt > 0) {
                            Text("Looked through ${"%,d".format(state.lookedAt)} posts…", Modifier.padding(top = 12.dp), color = muted)
                        }
                    }
                    state.moreFailed -> LoadMoreFailed(controller::loadMore)
                    // Stopped looking for posts to show (#492): say so, and offer more.
                    state.hasMore && posts.size < 10 && lookedEnough -> {
                        Text(
                            "Nothing ${if (posts.isEmpty()) "" else "more "}to show in the first ${"%,d".format(state.lookedAt)} posts: they're read or filtered out.",
                            Modifier.padding(horizontal = 32.dp),
                            color = muted, textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = controller::lookFurther, Modifier.padding(top = 8.dp)) { Text("Look further back") }
                    }
                    state.hasMore -> {}
                    // Reddit has retired r/all: with the website sign-in it comes back empty, not as an error.
                    posts.isEmpty() && feedKey.equals("all", ignoreCase = true) -> {
                        val nav = LocalNavigator.current
                        Text(
                            "Reddit has retired r/all, so it comes back empty.",
                            Modifier.padding(horizontal = 32.dp),
                            color = muted, textAlign = TextAlign.Center,
                        )
                        TextButton(onClick = { nav.openSubreddit("popular") }, Modifier.padding(top = 8.dp)) { Text("Open r/popular") }
                    }
                    else -> Text("— end —", color = muted)
                }
                if (hidden > 0) {
                    // Tap: why, and a way to show them again (#419).
                    val scope = rememberCoroutineScope()
                    Text(
                        "$hidden ${if (hidden == 1) "post" else "posts"} hidden · Why?",
                        Modifier.padding(top = 4.dp).clip(CircleShape)
                            .clickable(onClickLabel = "See why posts are hidden") { scope.launch { showHiddenPosts(feedKey, state.posts, state.readAtLoad) } }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
    }
}

/**
 * [posts] as the feed list shows them: without posts hidden or dismissed,
 * subreddits hidden from the front page, content filters (Hide NSFW
 * included) and, in For You, read posts when auto-hidden: the ones in
 * [readAtLoad], read before the list loaded them (#490). Browse media (#103)
 * shows the same posts.
 */
@Composable
internal fun rememberShownPosts(feedKey: String, posts: List<Post>, readAtLoad: Set<String>): List<Post> {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val isFrontpage = feedKey.isEmpty()
    // With the Posts tab on r/all (Settings) the frontpage is a plain page: no For You / Home.
    val engines = isFrontpage && !settings.postsTabAll
    val homeMode = engines && settings.redditHomeAllowed && settings.redditHomeFeed
    val deckMode = engines && (homeMode || settings.forYouFeed)
    val hiddenIds by app.hiddenPosts.ids.collectAsStateWithLifecycle()
    // Home / For You: posts dismissed with the "Dismiss" swipe (kept a day).
    val dismissedIds = if (isFrontpage && deckMode) app.dismissedPosts.ids.collectAsStateWithLifecycle().value else emptySet()
    // Subreddits hidden for 7 days: anywhere on the front page (Home, For You
    // and Best / Hot / New), and in the feed the Posts tab shows when it's r/all.
    val homeFeed = isFrontpage || feedKey == settings.postsTabKey
    val hiddenSubs = if (homeFeed) app.hiddenHomeSubs.ids.collectAsStateWithLifecycle().value else emptySet()
    val filters by app.contentFilters.state.collectAsStateWithLifecycle()
    // Auto-hide already-read items in the For You feed. Not live: a post read while
    // the list is up (Mark read on scroll) stays until the next load, else every post
    // vanished once scrolled past and you couldn't scroll back up to it (#490). Not in
    // Reddit Home: its recommended posts carry Reddit's reason too, and opening one
    // made it vanish on return.
    val seen: Set<String>? = if (settings.autoHideReadForYou && !homeMode) readAtLoad else null
    // A subreddit feed still shows that subreddit's own posts.
    val viewing = if (feedKey.isEmpty() || feedKey.startsWith("m::")) null else feedKey

    return remember(posts, seen, hiddenIds, dismissedIds, hiddenSubs, filters, viewing) {
        val rules = HideRules(seen, hiddenIds, dismissedIds, hiddenSubs, filters, viewing, HideRules.isPage(feedKey))
        // A page boundary can repeat a post that moved up meanwhile; the list
        // needs unique keys.
        posts.filter { rules.why(it) == null }.distinctBy { it.id }
    }
}

/** Why a feed leaves a post out (#419): the rules [rememberShownPosts] applies, in its order. */
internal sealed interface HiddenWhy {
    data object Read : HiddenWhy
    data object HiddenByYou : HiddenWhy
    data object Dismissed : HiddenWhy
    data class HiddenSub(val sub: String) : HiddenWhy
    data class Filter(val type: String, val value: String) : HiddenWhy
}

internal class HideRules(
    private val seen: Set<String>?,
    private val hiddenIds: Set<String>,
    private val dismissedIds: Set<String>,
    private val hiddenSubs: Set<String>,
    private val filters: com.bennybar.luli_for_reddit.state.ContentFilters,
    private val viewing: String?,
    private val page: Boolean = false,
) {
    fun why(p: Post): HiddenWhy? = when {
        // For You's read posts, when auto-hidden.
        seen != null && p.feedReason != null && p.id in seen -> HiddenWhy.Read
        // Posts you hid (Hide / swipe-to-hide).
        p.id in hiddenIds -> HiddenWhy.HiddenByYou
        p.id in dismissedIds -> HiddenWhy.Dismissed
        p.subreddit.lowercase() in hiddenSubs -> HiddenWhy.HiddenSub(p.subreddit.lowercase())
        // User content filters (keywords / domains / flairs / subreddits).
        filters.isEmpty -> null
        else -> filters.rule(p, viewingSubreddit = viewing, page = page)?.let { (t, v) -> HiddenWhy.Filter(t, v) }
    }

    companion object {
        /** A community or custom feed of its own (#535), not Home's feeds, r/popular or r/all. */
        fun isPage(feedKey: String) = feedKey.isNotEmpty() && feedKey.lowercase() !in setOf("popular", "all")

        /** The rules as they stand, for [feedKey] (what [rememberShownPosts] watches, read once). */
        fun now(feedKey: String, readAtLoad: Set<String>): HideRules {
            val settings = app.settings.value
            val isFrontpage = feedKey.isEmpty()
            val engines = isFrontpage && !settings.postsTabAll
            val homeMode = engines && settings.redditHomeAllowed && settings.redditHomeFeed
            val deckMode = engines && (homeMode || settings.forYouFeed)
            val homeFeed = isFrontpage || feedKey == settings.postsTabKey
            return HideRules(
                seen = if (settings.autoHideReadForYou && !homeMode) readAtLoad else null,
                hiddenIds = app.hiddenPosts.ids.value,
                dismissedIds = if (isFrontpage && deckMode) app.dismissedPosts.ids.value else emptySet(),
                hiddenSubs = if (homeFeed) app.hiddenHomeSubs.ids.value else emptySet(),
                filters = app.contentFilters.value,
                viewing = if (feedKey.isEmpty() || feedKey.startsWith("m::")) null else feedKey,
                page = isPage(feedKey),
            )
        }
    }
}

/**
 * Tappable pill shown when a fresh feed page is staged after returning to a
 * stale feed — applies it and scrolls to top.
 */
@Composable
private fun NewPostsPill(modifier: Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(modifier, shape = CircleShape, color = cs.primary, shadowElevation = 3.dp) {
        Row(
            Modifier.clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(16.dp), tint = cs.onPrimary)
            Spacer(Modifier.width(6.dp))
            Text("New posts", color = cs.onPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

private fun iconFor(s: PostSort): ImageVector = when (s) {
    PostSort.BEST -> Icons.Rounded.Star
    PostSort.HOT -> Icons.Rounded.LocalFireDepartment
    PostSort.NEWEST -> Icons.Rounded.Schedule
    PostSort.TOP -> Icons.Rounded.Leaderboard
    PostSort.RISING -> Icons.AutoMirrored.Rounded.TrendingUp
}

/**
 * The profile's sort: a round button that opens the list (no room beside its tabs for
 * [FeedChips]). Icon only, so the tabs keep their room (#324); the sort is in its label.
 */
@Composable
fun SortBar(
    sort: PostSort,
    time: TopTime,
    onPick: (PostSort, TopTime?) -> Unit,
    sorts: List<PostSort>,
) {
    val scope = rememberCoroutineScope()
    val label = "Sort: " + if (sort.needsTime) "${sort.label}, ${time.label}" else sort.label
    val press = rememberPressShape(20.dp)
    Box(
        Modifier.padding(horizontal = 6.dp).size(40.dp).clip(press.shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(press.source, ripple(), onClickLabel = label) { scope.launch { showSortSheet(sort, time, onPick, sorts) } }
            .semantics { contentDescription = label; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.Sort, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurface)
    }
}

/** [SortBar]'s width with its padding: kept on every profile tab so the tabs don't move (#324). */
val SortBarSlot = 52.dp

/**
 * The sort, with Top's time ranges in the same sheet (#181): New or Hot applies at once,
 * Top shows the time ranges under the sorts and picking one applies it.
 */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun showSortSheet(sort: PostSort, time: TopTime, onPick: (PostSort, TopTime?) -> Unit, sorts: List<PostSort>) {
    val pick = Overlays.show<Pair<PostSort, TopTime?>> { done ->
        var chosen by remember { mutableStateOf(sort) }
        ModalBottomSheet(onDismissRequest = { done(null) }) {
            TapGuard {
                Column(Modifier.navigationBarsPadding().animateContentSize()) {
                    MenuLabel("Sort posts by")
                    MenuGroup {
                        for (s in sorts) item(s.label, iconFor(s), selected = s == chosen) {
                            if (s.needsTime) chosen = s else done(s to null)
                        }
                    }
                    if (chosen.needsTime) {
                        MenuLabel("Time range")
                        MenuGroup {
                            for (t in TopTime.entries) item(t.label, iconFor(t), selected = sort.needsTime && t == time) { done(chosen to t) }
                        }
                    }
                }
            }
        }
    } ?: return
    onPick(pick.first, pick.second)
}

/** Top's time range (#181). */
@OptIn(ExperimentalMaterial3Api::class)
internal suspend fun pickTopTime(time: TopTime): TopTime? = Overlays.show<TopTime> { done ->
    ModalBottomSheet(onDismissRequest = { done(null) }) {
        TapGuard {
            Column(Modifier.navigationBarsPadding()) {
                MenuLabel("Top posts from")
                MenuGroup {
                    for (t in TopTime.entries) item(t.label, iconFor(t), selected = t == time) { done(t) }
                }
            }
        }
    }
}

private fun iconFor(t: TopTime): ImageVector = when (t) {
    TopTime.HOUR -> Icons.Rounded.Bolt
    TopTime.DAY -> Icons.Rounded.Today
    TopTime.WEEK -> Icons.Rounded.DateRange
    TopTime.MONTH -> Icons.Rounded.CalendarMonth
    TopTime.YEAR -> Icons.Rounded.HourglassEmpty
    TopTime.ALL -> Icons.Rounded.History
}

private sealed interface FeedChoice {
    data object Digest : FeedChoice
    data object ForYou : FeedChoice
    data object Blend : FeedChoice
    data object Home : FeedChoice
    data class Sort(val sort: PostSort) : FeedChoice
}

/**
 * A feed's sorts, and on the frontpage its For You / Blend / Home feeds, as
 * Material 3 Expressive filter chips (#53): one tap, and the tapped chip
 * morphs into a pill with a check. Top asks for its time range first. Picking
 * swaps the list for its loading state, which rebuilds this row, so the pick
 * shows for a moment before it's applied, or the morph would never be seen.
 */
@Composable
private fun FeedChips(
    outline: Float, // how much of an outline the chips have, 0 to 1
    sort: PostSort,
    time: TopTime,
    state: LazyListState,
    onPick: (PostSort, TopTime?) -> Unit,
    isFrontpage: Boolean,
    forYou: Boolean,
    onForYou: () -> Unit,
    redditHome: Boolean,
    onRedditHome: (() -> Unit)?, // null unless enabled in Settings
    blend: Boolean,
    onBlend: (() -> Unit)?, // null unless Reddit Home is enabled
    digest: Boolean = false, // the Digest is showing in place of the feed
    onDigest: ((Boolean) -> Unit)? = null, // null without the Digest chip
) {
    val scope = rememberCoroutineScope()
    // The feed under the Digest, when that's showing.
    val feed = when {
        redditHome -> FeedChoice.Home
        blend -> FeedChoice.Blend
        forYou -> FeedChoice.ForYou
        else -> FeedChoice.Sort(sort)
    }
    val current = if (digest) FeedChoice.Digest else feed
    val digestUnread = if (onDigest != null) rememberDigestUnread() else 0
    var picked by remember { mutableStateOf<FeedChoice?>(null) }
    var pickedTime by remember { mutableStateOf<TopTime?>(null) }

    fun choose(choice: FeedChoice, topTime: TopTime? = null, action: () -> Unit) {
        picked = choice
        pickedTime = topTime
        scope.launch {
            delay(240)
            action()
            picked = null
            pickedTime = null
        }
    }

    // Away from the Digest: back to the feed under it, or to another one.
    fun pick(chip: FeedChoice, topTime: TopTime? = null, changed: Boolean, action: () -> Unit) {
        if (changed) {
            choose(chip, topTime) {
                if (digest) onDigest?.invoke(false)
                action()
            }
        } else if (digest) {
            choose(chip, topTime) { onDigest?.invoke(false) }
        }
    }

    val shown = picked ?: current
    val chips = buildList {
        if (isFrontpage) {
            add(FeedChoice.ForYou)
            if (onBlend != null) add(FeedChoice.Blend)
            if (onRedditHome != null) add(FeedChoice.Home)
            if (onDigest != null) add(FeedChoice.Digest)
        }
        addAll(PostSort.entries.map { FeedChoice.Sort(it) })
    }
    // Keep the selected chip in view: Home's row can start with it off screen.
    LaunchedEffect(current) {
        val i = chips.indexOf(current)
        val info = state.layoutInfo
        val seen = info.visibleItemsInfo.find { it.index == i }
        if (seen == null || seen.offset < 0 || seen.offset + seen.size > info.viewportEndOffset) {
            state.animateScrollToItem((i - 1).coerceAtLeast(0))
        }
    }
    LazyRow(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        state = state,
        contentPadding = PaddingValues(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(chips, key = { it.toString() }) { chip ->
            val label = when (chip) {
                FeedChoice.ForYou -> "For You"
                FeedChoice.Blend -> "Blend · Beta"
                FeedChoice.Home -> "Home"
                FeedChoice.Digest -> if (digestUnread > 0) "Digest · $digestUnread" else "Digest"
                is FeedChoice.Sort ->
                    if (chip.sort.needsTime && chip == shown) "${chip.sort.label} · ${(pickedTime ?: time).label}" else chip.sort.label
            }
            FeedChip(label, chip == shown, outline) {
                if (picked != null) return@FeedChip
                when (chip) {
                    FeedChoice.Digest -> if (!digest) choose(chip) { onDigest?.invoke(true) }
                    FeedChoice.ForYou -> pick(chip, changed = chip != feed, action = onForYou)
                    FeedChoice.Blend -> pick(chip, changed = chip != feed) { onBlend?.invoke() }
                    FeedChoice.Home -> pick(chip, changed = chip != feed) { onRedditHome?.invoke() }
                    is FeedChoice.Sort -> if (chip.sort.needsTime) {
                        scope.launch {
                            val t = pickTopTime(time) ?: return@launch
                            pick(chip, t, changed = chip != feed || t != time) { onPick(chip.sort, t) }
                        }
                    } else {
                        pick(chip, changed = chip != feed) { onPick(chip.sort, null) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FeedChip(
    label: String,
    selected: Boolean,
    outline: Float = 0f,
    /** Always shown in place of the tick (Appearance's post layouts keep their icons, #351). */
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    // Held down, the chip's corners tighten part way and spring back (M3 Expressive's press morph, #361).
    val press = remember { MutableInteractionSource() }
    // At least a moment, so a quick tap shows too (#392).
    val pressed = pressShown(press)
    val rest = if (selected) 18.dp else 8.dp
    val corner by animateDpAsState(if (pressed) rest * PRESSED_CORNER else rest, MaterialTheme.motionScheme.fastSpatialSpec(), label = "chipCorner")
    // The tick sits inside the label, so it starts from the label's padding:
    // pull it out toward the chip's edge, where a chip's leading icon belongs (#57).
    val pull by animateDpAsState(if (selected || icon != null) 8.dp else 0.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "chipTick")
    FilterChip(
        selected = selected,
        onClick = onClick,
        interactionSource = press,
        label = {
            Row(
                Modifier.layout { measurable, constraints ->
                    val p = measurable.measure(constraints)
                    val px = pull.roundToPx()
                    layout(p.width - px, p.height) { p.place(-px, 0) }
                },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(icon, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                } else {
                    AnimatedVisibility(
                        selected,
                        enter = expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeIn(),
                        exit = shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()) + fadeOut(),
                    ) {
                        Row {
                            Icon(Icons.Rounded.Check, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                }
                Text(label)
            }
        },
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(corner),
        border = if (outline > 0f) BorderStroke(1.dp, cs.outlineVariant.copy(alpha = outline)) else null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = cs.surfaceContainerHigh,
            labelColor = cs.onSurface,
            selectedContainerColor = cs.secondaryContainer,
            selectedLabelColor = cs.onSecondaryContainer,
        ),
    )
}


/** "Saved Home from 2h ago · Refresh" / "Home couldn't load · showing For You · Retry". */
@Composable
private fun HomeStatusStrip(status: HomeStatus, onRetry: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val (icon, text) = when (status) {
        is HomeStatus.Saved -> Icons.Rounded.History to "Saved Home, from ${timeAgoPhrase(status.at)}"
        is HomeStatus.FellBack -> Icons.Rounded.CloudOff to
            if (status.signedOut) "Website sign-in expired · showing For You" else "Home couldn't load · showing For You"
        is HomeStatus.Live -> return
    }
    val signIn = status is HomeStatus.FellBack && status.signedOut
    Row(
        Modifier
            .padding(horizontal = 4.dp)
            .fillMaxWidth()
            .background(cs.secondaryContainer, RoundedCornerShape(18.dp))
            .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(18.dp), tint = cs.onSecondaryContainer)
        Spacer(Modifier.width(10.dp))
        Text(text, Modifier.weight(1f), fontSize = 13.sp, color = cs.onSecondaryContainer, maxLines = 2)
        TextButton(onClick = { if (signIn) nav.push(Route.WebLogin()) else onRetry() }) {
            Text(if (signIn) "Sign in" else if (status is HomeStatus.Saved) "Refresh" else "Retry")
        }
    }
}

/**
 * Settings › Appearance's sample of the floating filter chips: the feed's own chip row
 * (Best picked), on the top bar's surface when [solid], else outlined over what's under
 * it, as the floating row is drawn over a feed. Inert: picks do nothing.
 */
@Composable
internal fun FloatingChipsSample(solid: Boolean, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.surface
    Box(
        modifier
            .fillMaxWidth()
            .then(if (solid) Modifier.drawBehind { drawRect(barColor) } else Modifier)
            .padding(horizontal = 7.dp),
    ) {
        FeedChips(
            outline = if (solid) 0f else 1f,
            sort = PostSort.BEST,
            time = TopTime.DAY,
            state = rememberLazyListState(),
            onPick = { _, _ -> },
            isFrontpage = false,
            forYou = false,
            onForYou = {},
            redditHome = false,
            onRedditHome = null,
            blend = false,
            onBlend = null,
        )
    }
}
