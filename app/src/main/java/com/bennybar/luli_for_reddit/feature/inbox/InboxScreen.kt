package com.bennybar.luli_for_reddit.feature.inbox

import com.bennybar.luli_for_reddit.ui.groupRowClip
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.bennybar.luli_for_reddit.feature.feed.FeedChip
import com.bennybar.luli_for_reddit.feature.feed.HidingTopBar
import com.bennybar.luli_for_reddit.feature.feed.rememberHidingBar
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.bennybar.luli_for_reddit.feature.home.LocalEdgeDrag
import com.bennybar.luli_for_reddit.feature.home.SideBarEdge
import com.bennybar.luli_for_reddit.feature.feed.rememberFabScroll
import com.bennybar.luli_for_reddit.feature.feed.CollapsingFab
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.bennybar.luli_for_reddit.ui.RefreshBox
import com.bennybar.luli_for_reddit.ui.Loading
import com.bennybar.luli_for_reddit.feature.home.SideBarButton
import com.bennybar.luli_for_reddit.feature.home.aboveFloatingNav
import com.bennybar.luli_for_reddit.feature.home.LocalSideBar
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.outlined.Notifications
import com.bennybar.luli_for_reddit.feature.home.SettingsButton
import com.bennybar.luli_for_reddit.feature.web.rememberWebSignIn
import com.bennybar.luli_for_reddit.feature.web.RedditWeb
import androidx.compose.material.icons.automirrored.outlined.Chat
import com.bennybar.luli_for_reddit.feature.feed.LoadMoreNearEnd
import com.bennybar.luli_for_reddit.feature.feed.SwipeSpec
import com.bennybar.luli_for_reddit.feature.feed.SwipeActions
import com.bennybar.luli_for_reddit.feature.feed.SwipePlace
import com.bennybar.luli_for_reddit.feature.feed.rememberSwipeGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.onSizeChanged
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.core.timeAgo
import com.bennybar.luli_for_reddit.feature.auth.BloomCard
import com.bennybar.luli_for_reddit.model.InboxItem
import com.bennybar.luli_for_reddit.model.InboxKind
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.NavCache
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.nav.searchMorphSource
import com.bennybar.luli_for_reddit.nav.searchMorphSourceText
import androidx.compose.foundation.layout.RowScope
import com.bennybar.luli_for_reddit.feature.home.TabSearchBar
import com.bennybar.luli_for_reddit.feature.feed.CollapsingTitleBar
import com.bennybar.luli_for_reddit.feature.feed.rememberCollapsingTitle
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.ui.friendlyError
import com.bennybar.luli_for_reddit.feature.post.confirmDelete
import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.ui.userName
import com.bennybar.luli_for_reddit.ui.subredditName
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import com.bennybar.luli_for_reddit.model.SubredditIcons
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

/** The Inbox tab. [reselect] bumps when the tab is re-tapped (scroll to top). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InboxScreen(
    reselect: Int,
    selected: Boolean = true,
    /** A page of its own, with ←. */
    pushed: Boolean = false,
    /**
     * Shown in place of your profile on the Profile tab (Settings › Inbox in Profile): its
     * envelope swaps to Inbox right there, and this brings the profile back (a person icon).
     */
    onShowProfile: (() -> Unit)? = null,
) {
    val nav = LocalNavigator.current
    val session by app.session.state.collectAsStateWithLifecycle()
    val anonymous = (session as? SessionState.LoggedIn)?.session?.anonymous == true
    val appBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surface,
    )
    val title: @Composable () -> Unit = {
        Text("Inbox", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
    }

    if (anonymous) {
        Scaffold(Modifier.statusBarsPadding(), topBar = { TopAppBar(title = title, navigationIcon = { SideBarButton() }, colors = appBarColors) }) { padding ->
            Box(Modifier.padding(padding)) {
                SignInPrompt("Sign in to see your messages, replies and mentions.")
            }
        }
        return
    }

    // Signed in on the web: Reddit's own notifications (a chip) and Chat.
    val webSignIn = rememberWebSignIn()
    // One row of chips (#246), each a page you can also swipe to: what were the tabs and,
    // under All, a second row of filters ("Messages" was in both).
    val pages = if (webSignIn) INBOX_PAGES + InboxPage("Reddit", REDDIT_TAB) else INBOX_PAGES
    val pager = rememberPagerState { pages.size }
    val lists = pages.map { rememberLazyListState() }
    // Never past the tabs there are: the pager can come back on, or still be on, the Reddit
    // tab when it's gone (another account), which crashed (#550).
    fun current() = pager.currentPage.coerceAtMost(pages.lastIndex)
    val scope = rememberCoroutineScope()

    // Opening Inbox reloads what's a minute old, and new mail (the badge going
    // up) reloads it at once (#150): it used to wait for a pull.
    val unread by app.inbox.unreadCount.collectAsStateWithLifecycle()
    var lastUnread by remember { mutableIntStateOf(unread) }
    var newMail by remember { mutableStateOf(false) }
    LaunchedEffect(unread) {
        if (unread > lastUnread) newMail = true
        lastUnread = unread
    }
    LaunchedEffect(selected, newMail) {
        if (!selected) return@LaunchedEffect
        app.inbox.refreshStale(if (newMail) 0L else 60_000L)
        newMail = false
    }

    val fab = rememberFabScroll()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val collapsing = rememberCollapsingTitle {
        val l = lists[current()]
        l.firstVisibleItemIndex == 0 && l.firstVisibleItemScrollOffset == 0
    }
    // The bar (and its chips) floats over the lists and slides away as they scroll, back
    // as you scroll up, over a softly faded status bar: as Posts and Explore (#246).
    val bar = rememberHidingBar(lists[current()])
    val expandable = pushed || settings.topBarMode != TopBarMode.FULL

    // Re-tapping the Inbox tab scrolls the current list to top.
    val initialReselect = remember { reselect }
    LaunchedEffect(reselect) {
        if (reselect != initialReselect) {
            lists[current()].animateScrollToItem(0)
            bar.slide(0f)
        }
    }
    // Another chip: the bar comes back out, over a list that may be anywhere, and the
    // big title opens over one at its top (the swipe there counted as a scroll).
    LaunchedEffect(pager.currentPage) {
        bar.slide(0f)
        val l = lists[current()]
        if (l.firstVisibleItemIndex == 0 && l.firstVisibleItemScrollOffset == 0) collapsing.expand()
    }

    val openSideBar = LocalSideBar.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val barActions: @Composable RowScope.() -> Unit = {
        if (onShowProfile != null) {
            IconButton(onClick = onShowProfile) { Icon(Icons.Outlined.AccountCircle, "Profile") }
        }
        if (webSignIn) {
            IconButton(onClick = { nav.push(Route.RedditWeb(RedditWeb.CHAT, "Chat")) }) {
                Icon(Icons.AutoMirrored.Outlined.Chat, "Reddit Chat")
            }
        }
        // Reddit's notifications are read-only here: nothing to mark.
        if (pages[current()].where != REDDIT_TAB) IconButton(onClick = {
            scope.launch {
                // Asked first: it's every tab's items, messages too, and one tap by the title.
                val ok = Overlays.show<Boolean> { done ->
                    AlertDialog(
                        onDismissRequest = { done(false) },
                        title = { Text("Mark everything in your inbox as read?") },
                        confirmButton = { Button(onClick = { done(true) }) { Text("Mark all read") } },
                        dismissButton = { TextButton(onClick = { done(false) }) { Text("Cancel") } },
                    )
                }
                if (ok != true) return@launch
                try {
                    app.inbox.markAllRead(pages[current()].where)
                } catch (e: Exception) {
                    nav.showSnackbar("Couldn't mark all read: ${friendlyError(e)}")
                }
            }
        }) { Icon(Icons.Outlined.MarkEmailRead, "Mark all read") }
        // The side bar always has Settings (#145).
        if (openSideBar == null) SettingsButton()
    }
    Scaffold(
        floatingActionButton = {
            CollapsingFab(
                Icons.Rounded.Edit,
                "New message",
                fab.expanded,
                onClick = { nav.push(Route.ComposeMessage()) },
                // Over the home shell's floating nav, down with it as it hides (the
                // Scaffold keeps it 16dp above the system bar).
                modifier = Modifier.aboveFloatingNav(),
            )
        },
    ) { _ ->
        // Expandable: scrolling a list folds the title first, then the bar slides away (#226).
        Box(Modifier.fillMaxSize().clipToBounds().then(if (expandable) Modifier.nestedScroll(collapsing) else Modifier).nestedScroll(bar)) {
        val barHeight = with(LocalDensity.current) { bar.height.toDp() }
        // A drag from the start edge goes to the side bar, which follows the finger (#158).
        SideBarEdge(Modifier.fillMaxSize()) {
        HorizontalPager(
            pager,
            Modifier.fillMaxSize().nestedScroll(fab),
            beyondViewportPageCount = 1,
            userScrollEnabled = !LocalEdgeDrag.current.value,
        ) { page ->
            Box(if (openSideBar == null) Modifier else Modifier.pointerInput(rtl) {
                // The side bar's own drag sits above the pager, which takes every
                // sideways drag first, even on the first section where it can only
                // stretch (#113). From the start edge the pager and rows step aside
                // and the side bar's own drag follows the finger (SideBarEdge, #158);
                // elsewhere on the first section, a drag toward it opens it after the
                // rows have seen it, so a row's swipe still wins there.
                val edge = 48.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val fromEdge = if (rtl) down.position.x > size.width - edge else down.position.x < edge
                    if (fromEdge || pager.canScrollBackward) return@awaitEachGesture
                    val pass = PointerEventPass.Main
                    // The down's own Main pass: a row's tap has consumed it by then.
                    awaitPointerEvent(pass)
                    val slop = viewConfiguration.touchSlop
                    var total = Offset.Zero
                    var change: PointerInputChange
                    do {
                        change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                        if (!change.pressed || change.isConsumed) return@awaitEachGesture
                        total += change.positionChange()
                    } while (total.getDistance() < slop)
                    if (!isSideBarDrag(total.x, total.y, rtl)) return@awaitEachGesture
                    change.consume()
                    openSideBar()
                    // Keep the rest of it, or the pager or list picks the drag back up.
                    while (true) {
                        change = awaitPointerEvent(pass).changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                    }
                }
            }) {
                if (pages[page].where == REDDIT_TAB) RedditNotificationsList(active = pager.currentPage == page, lists[page], barHeight)
                else InboxList(pages[page], lists[page], barHeight)
            }
        }
        }
        // Settings › Filter chips background (#360): transparent leaves the chips' row
        // without the bar's background, just the outlined chips, as the feeds' floating row.
        val solidChips = app.settings.state.collectAsStateWithLifecycle().value.floatingChipsSolid
        var chipsRowHeight by remember { mutableIntStateOf(0) }
        HidingTopBar(bar, Modifier.statusBarsPadding(), clearBelow = if (solidChips) 0 else chipsRowHeight) {
            Column {
                // Settings › Appearance › Top bar, as Posts and Explore (#214): Full, the
                // round search bar with Inbox's buttons after it; Expandable, the title.
                if (pushed) {
                    // A page of its own: its title, with ← (no search bar: that's the tabs').
                    CollapsingTitleBar(
                        collapsing, "Inbox", hasNavigation = true, underStatusBar = false,
                        navigation = {
                            IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                        },
                        actions = barActions,
                    )
                } else if (!expandable) {
                    TabSearchBar(
                        "Search Reddit", onSearch = { nav.push(Route.Search()) },
                        // As on the other tabs (#295): the field grows out of it, only while shown.
                        searchModifier = if (selected) Modifier.searchMorphSource() else Modifier,
                        textModifier = if (selected) Modifier.searchMorphSourceText() else Modifier,
                        actions = barActions,
                    )
                } else {
                    // Expandable: the big title that folds into the bar as the list scrolls.
                    CollapsingTitleBar(
                        collapsing, "Inbox", hasNavigation = openSideBar != null, underStatusBar = false,
                        navigation = { SideBarButton() }, actions = barActions,
                    )
                }
                InboxChips(
                    pages, pager.currentPage, unread, outline = if (solidChips) 0f else 1f,
                    modifier = Modifier.onSizeChanged { chipsRowHeight = it.height },
                ) { scope.launch { pager.animateScrollToPage(it) } }
            }
        }
        }
    }
}

/** A chip of Inbox's row (#246): Reddit's [where] list, only its [kinds] when set. */
private data class InboxPage(val label: String, val where: String, val kinds: Set<InboxKind>? = null)

/**
 * All, Unread, Replies, Mentions, Messages. Replies are All's comment and post
 * replies (Reddit lists those two apart); Mentions are Reddit's own list of them.
 * No Sent (#340): Messages' chats already show what you sent, with the replies.
 */
private val INBOX_PAGES = listOf(
    InboxPage("All", "inbox"),
    InboxPage("Unread", "unread"),
    InboxPage("Replies", "inbox", setOf(InboxKind.COMMENT_REPLY, InboxKind.POST_REPLY)),
    InboxPage("Mentions", "mentions"),
    InboxPage("Messages", "messages"),
)

/** The chips, the one picked kept in view as you swipe between them. */
@Composable
private fun InboxChips(
    pages: List<InboxPage>,
    current: Int,
    unread: Int,
    outline: Float,
    modifier: Modifier = Modifier,
    onPick: (Int) -> Unit,
) {
    val row = rememberLazyListState()
    LaunchedEffect(current) { row.animateScrollToItem((current - 1).coerceAtLeast(0)) }
    LazyRow(
        modifier.fillMaxWidth().padding(vertical = 8.dp),
        state = row,
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(pages, key = { _, p -> p.label }) { i, p ->
            FeedChip(if (p.where == "unread" && unread > 0) "Unread · $unread" else p.label, i == current, outline = outline) { onPick(i) }
        }
    }
}

/**
 * Whether a drag of ([dx], [dy]) px, as it leaves the touch slop, heads for
 * the side bar (toward the end edge, rightward in left-to-right layouts):
 * one the pager would have taken, sideways more than up or down.
 */
internal fun isSideBarDrag(dx: Float, dy: Float, rtl: Boolean): Boolean = (if (rtl) -dx else dx) > abs(dy)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InboxList(page: InboxPage, listState: LazyListState, top: Dp) {
    val where = page.where
    val nav = LocalNavigator.current
    val state by app.inbox.tab(where).collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(where) { app.inbox.ensureLoaded(where) }

    val items = remember(state.items, page.kinds) {
        page.kinds?.let { kinds -> state.items.filter { it.kind in kinds } } ?: state.items
    }

    // Load the next page as the end comes into view (asking again whenever a
    // page lands, so a filter showing few rows doesn't stall).
    LoadMoreNearEnd(listState, 4, page = state.items.size to state.after) { app.inbox.loadMore(where) }
    // A kind filter can leave too few rows to scroll (or none, and no list):
    // keep fetching, within a bound, until there's a screenful.
    LaunchedEffect(items.size, state.items.size, state.after, state.loadingMore, state.loading) {
        if (items.size < 10 && state.hasMore && !state.loading && !state.loadingMore && state.items.size < 500) {
            app.inbox.loadMore(where)
        }
    }

    // Under the floating bar ([top] tall): the rows start below it and run up under it.
    Column(Modifier.fillMaxSize()) {
        RefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    app.inbox.refreshAndWait(where)
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize(),
            indicatorPadding = top,
        ) {
            when {
                state.loading && state.items.isEmpty() -> Box(Modifier.fillMaxSize().padding(top = top), contentAlignment = Alignment.Center) {
                    Loading()
                }
                // A failed (re)load shows the error even over loaded items, as in
                // Flutter (its AsyncError replaced the list); pull to retry.
                state.error != null -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = top)) {
                    item {
                        Text(
                            "Could not load inbox.\n${friendlyError(state.error)}",
                            Modifier.fillMaxWidth().padding(32.dp),
                            textAlign = TextAlign.Center,
                        )
                        // A button too, as on iOS: the pull isn't an obvious way out of an error.
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Button(onClick = {
                                scope.launch {
                                    refreshing = true
                                    app.inbox.refreshAndWait(where)
                                    refreshing = false
                                }
                            }) { Text("Retry") }
                        }
                    }
                }
                items.isEmpty() -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = top)) {
                    item {
                        Spacer(Modifier.height(120.dp))
                        Text("Nothing here", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                }
                else -> {
                    // New items land above the first row, and the list kept its row in view, so
                    // they were off screen (#150): a list at its top stays at its top. Read as the
                    // new first item arrives, before the list lays it out.
                    val firstKey = items.first().fullname
                    val wasAtTop = remember(firstKey) {
                        Snapshot.withoutReadObservation { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
                    }
                    LaunchedEffect(firstKey) { if (wasAtTop) listState.scrollToItem(0) }
                    val me = app.session.username
                    val icons by app.authorAvatars.icons.collectAsStateWithLifecycle()
                    // Messages: one row per person (#315); the rest under Today and Earlier.
                    val people = remember(items, me, where) { if (where == "messages") conversations(items, me) else emptyList() }
                    val days = remember(items, where) { if (where == "messages") emptyList() else byDay(items, System.currentTimeMillis()) }
                    val swipes = rememberSwipeGroup()
                    LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = top + 4.dp, bottom = 130.dp),
                ) {
                    if (where == "messages") {
                        item(key = "people_top", contentType = "gap") { Spacer(Modifier.height(8.dp)) }
                        itemsIndexed(people, key = { _, p -> "with_${p.with.key}" }, contentType = { _, _ -> "person" }) { i, p ->
                            ConversationRow(p, icons, me, Modifier.groupRowClip(i == 0, i == people.lastIndex), SwipePlace(swipes, i)) {
                                nav.push(Route.Conversation(p.with.key))
                            }
                        }
                    }
                    for ((day, rows) in days) {
                        item(key = "day_${day.name}", contentType = "day") { DayHeader(day, first = day == days.first().first) }
                        itemsIndexed(rows, key = { _, it -> it.fullname }, contentType = { _, _ -> "inbox" }) { i, item ->
                            SwipeableInboxRow(item, icons, me, Modifier.groupRowClip(i == 0, i == rows.lastIndex), SwipePlace(swipes, i, day), onOpen = { open(nav, item) })
                        }
                    }
                    if (state.loadingMore) {
                        item(key = "loadingMore", contentType = "loading") {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                Loading()
                            }
                        }
                    }
                }
                }
            }
        }
    }
}

private fun open(nav: AppNavigator, item: InboxItem) {
    if (item.isNew) app.inbox.markRead(item.fullname)
    if (item.isMessage) {
        NavCache.put(item.fullname, item)
        nav.push(Route.MessageThread(item.fullname))
    } else {
        val (sub, postId) = item.postRef ?: return
        // Comment replies/mentions are t1_<id> → jump straight to that comment.
        val commentId = if (item.fullname.startsWith("t1_")) item.fullname.removePrefix("t1_") else item.contextCommentId
        nav.push(Route.Post(sub, postId, commentId))
    }
}

/** A subreddit's picture with [author]'s on its corner, ringed in the row's [bg] (#315, #321). */
@Composable
internal fun SubredditAuthorAvatar(sub: String, author: String, authorIcon: String?, bg: Color) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.size(44.dp)) {
        LetterAvatar(sub, 40.dp, cs.surfaceContainerHighest, cs.onSurfaceVariant, imageUrl = SubredditIcons.icon(sub))
        LetterAvatar(
            author, 24.dp, cs.surfaceContainerHighest, cs.onSurfaceVariant,
            Modifier.align(Alignment.BottomEnd).offset(2.dp, 2.dp).border(2.dp, bg, CircleShape),
            imageUrl = authorIcon,
        )
    }
}

@Composable
private fun DayHeader(day: InboxDay, first: Boolean) {
    Text(
        day.label,
        Modifier.padding(start = 28.dp, top = if (first) 6.dp else 18.dp, bottom = 8.dp),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

/**
 * Messages: swipe right = read/unread, swipe left = delete.
 * Comment replies/mentions: read/unread only (they can't be deleted).
 */
@Composable
private fun SwipeableInboxRow(item: InboxItem, icons: Map<String, String>, me: String, shape: Modifier, place: SwipePlace, onOpen: () -> Unit) {
    // The feed's swipe (fires once on release, then springs back). The Material
    // dismiss box left rows stuck half-way and could fire repeatedly.
    val cs = MaterialTheme.colorScheme
    val start = remember(item.fullname, item.isNew) {
        SwipeSpec(if (item.isNew) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread, Color(0xFF2E7D32)) {
            if (item.isNew) app.inbox.markRead(item.fullname) else app.inbox.markUnread(item.fullname)
        }
    }
    val end = remember(item.fullname, item.isMessage, cs.error) {
        // Deleting can't be undone, so the swipe asks first.
        if (item.isMessage) {
            SwipeSpec(Icons.Outlined.DeleteOutline, cs.error) {
                app.scope.launch { if (confirmDelete("message")) app.inbox.deleteMessage(item.fullname) }
            }
        } else null
    }
    SwipeActions(start = start, end = end, modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 2.dp), row = shape, place = place) { InboxRow(item, icons, me, onOpen) }
}

/**
 * One reply, mention or message (#315): who and where in one line, the title, a line of
 * the text. A reply or mention shows the subreddit's picture with its author's on the
 * corner; a message, its sender's. Unread: the row in the selected side-bar entry's
 * colour (#120), and a dot.
 */
@Composable
private fun InboxRow(item: InboxItem, icons: Map<String, String>, me: String, onTap: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg = if (item.isNew) cs.secondaryContainer else cs.surfaceContainerLow
    val mine = isMine(item, me)
    // Yours: the person or subreddit it went to.
    val toSub = mine && item.dest?.startsWith("#") == true
    val who = if (mine) item.dest?.removePrefix("#") ?: item.author else item.author
    LaunchedEffect(item.fullname) { if (!mine) app.authorAvatars.want(item.author, item.authorFullname) }
    val action = when {
        mine -> "You wrote to ${if (toSub) subredditName(who) else userName(who)}"
        item.kind == InboxKind.COMMENT_REPLY -> "replied" + (item.subreddit?.let { " · ${subredditName(it)}" } ?: "")
        item.kind == InboxKind.POST_REPLY -> "replied to your post"
        item.kind == InboxKind.MENTION -> "mentioned you"
        item.subreddit != null -> "messaged you · ${subredditName(item.subreddit)}"
        else -> "messaged you"
    }
    val title = if (item.isMessage) item.subject.ifEmpty { "(no subject)" } else item.linkTitle ?: ""
    val snippet = remember(item.body) { InboxSnippet.of(item.body) }
    Row(
        Modifier.fillMaxWidth().background(bg).clickable(onClick = onTap).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        val sub = item.subreddit.takeIf { !item.isMessage }
        if (sub != null) {
            SubredditAuthorAvatar(sub, item.author, icons[item.author.lowercase()], bg)
        } else {
            Box(Modifier.size(44.dp)) {
                LetterAvatar(
                    who, 40.dp, cs.surfaceContainerHighest, cs.onSurfaceVariant, Modifier.align(Alignment.Center),
                    imageUrl = if (mine) null else icons[item.author.lowercase()],
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildAnnotatedString {
                        if (!mine) {
                            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = cs.onSurface)) { append(userName(item.author)) }
                            append(" ")
                        }
                        append(action)
                    },
                    Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.5.sp,
                    color = cs.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Text(timeAgo(item.createdUtc), fontSize = 12.5.sp, color = cs.onSurfaceVariant)
            }
            if (title.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(2.dp))
            val media = snippet.media
            if (media != null) {
                // A reply that's only a GIF or a picture: its icon and the word, not the link (#313).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(media.icon, null, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(media.label, fontSize = 14.sp, color = cs.onSurfaceVariant)
                }
            } else {
                Text(snippet.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, color = cs.onSurfaceVariant)
            }
        }
        if (item.isNew) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.padding(top = 4.dp).size(10.dp).background(cs.primary, CircleShape))
        }
    }
}

/** One person's messages in the Messages list (#315): their newest, and how many are new. */
@Composable
private fun ConversationRow(p: Conversation, icons: Map<String, String>, me: String, shape: Modifier, place: SwipePlace, onTap: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg = if (p.unread > 0) cs.secondaryContainer else cs.surfaceContainerLow
    LaunchedEffect(p.with.key) { if (!p.with.isSubreddit) app.authorAvatars.want(p.with.name, p.accountId) }
    // Swipe right: their new messages read.
    val start = remember(p.with.key, p.unread) {
        if (p.unread > 0) SwipeSpec(Icons.Outlined.MarkEmailRead, Color(0xFF2E7D32)) { app.inbox.markReadMany(unreadIn(p.threads, me)) } else null
    }
    // Swipe left: the whole conversation deleted (#536), asking first as a message's does.
    val end = remember(p.threads, me, cs.error) {
        deletable(p.threads, me).takeIf { it.isNotEmpty() }?.let { names ->
            SwipeSpec(Icons.Outlined.DeleteOutline, cs.error) {
                app.scope.launch { if (confirmDelete("conversation")) app.inbox.deleteMessages(names) }
            }
        }
    }
    val last = p.latest
    val preview = remember(last.body) { (if (isMine(last, me)) "You: " else "") + inboxPreview(last.body) }
    SwipeActions(start = start, end = end, modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 2.dp), row = shape, place = place) {
        Row(
            Modifier.fillMaxWidth().background(bg).clickable(onClick = onTap).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (p.with.isSubreddit) {
                Box(Modifier.size(48.dp).background(cs.tertiaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Shield, null, tint = cs.onTertiaryContainer)
                }
            } else {
                LetterAvatar(p.with.name, 48.dp, cs.surfaceContainerHighest, cs.onSurfaceVariant, imageUrl = icons[p.with.name.lowercase()])
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (p.with.isSubreddit) subredditName(p.with.name) else userName(p.with.name),
                        Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        timeAgo(last.createdUtc),
                        fontSize = 12.5.sp,
                        fontWeight = if (p.unread > 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (p.unread > 0) cs.primary else cs.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        preview,
                        Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 14.sp,
                        color = if (p.unread > 0) cs.onSurface else cs.onSurfaceVariant,
                    )
                    if (p.unread > 0) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).background(cs.primary, CircleShape).padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (p.unread > 99) "99+" else "${p.unread}", color = cs.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/** Shown instead of the inbox while browsing without an account. */
@Composable
private fun SignInPrompt(message: String) {
    val scope = rememberCoroutineScope()
    BloomCard(Modifier.padding(16.dp).fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TravelExplore, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Text(
                    "Browsing without an account",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(message)
            Spacer(Modifier.height(12.dp))
            // Ends the anonymous session; the root then shows login (website sign-in only).
            Button(onClick = { scope.launch { app.session.logout() } }) {
                Icon(Icons.AutoMirrored.Rounded.Login, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign in")
            }
        }
    }
}

/** The Inbox pager key for Reddit's own notifications (website sign-in only). */
private const val REDDIT_TAB = "reddit"

/**
 * Reddit's own notifications (replies, mentions, upvote milestones…), read
 * from reddit.com when this tab is shown and kept a few minutes. A tap opens
 * the post or comment in Ilay; older ones are on reddit.com.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RedditNotificationsList(active: Boolean, listState: LazyListState, top: Dp) {
    val nav = LocalNavigator.current
    val state by app.redditNotifications.state.collectAsStateWithLifecycle()
    // Only when you're on this tab (the pager also builds its neighbour);
    // leaving it lets the hidden page close.
    LaunchedEffect(active) { if (active) app.redditNotifications.refresh() else app.redditNotifications.release() }
    DisposableEffect(Unit) { onDispose { app.redditNotifications.release() } }
    val data = state as? RedditNotifications.State.Data
    LoadMoreNearEnd(listState, 4, page = (data?.items?.size ?: 0) to data?.hasMore) { app.redditNotifications.loadMore() }
    val openWeb = { nav.push(Route.RedditWeb(RedditNotifications.URL, "Reddit notifications")) }
    var refreshing by remember { mutableStateOf(false) }
    LaunchedEffect(state) { if (state !is RedditNotifications.State.Loading) refreshing = false }

    RefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            app.redditNotifications.refresh(force = true)
        },
        modifier = Modifier.fillMaxSize(),
        indicatorPadding = top,
    ) {
        when (val s = state) {
            null, RedditNotifications.State.Loading -> Box(Modifier.fillMaxSize().padding(top = top), contentAlignment = Alignment.Center) {
                Loading()
            }
            is RedditNotifications.State.Failed -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = top)) {
                item {
                    Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (s.signedOut) "Your Reddit website sign-in has expired. Sign in again to see Reddit's notifications."
                            else "Couldn't load Reddit's notifications. Pull to try again.",
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = openWeb) { Text("Open on reddit.com") }
                    }
                }
            }
            is RedditNotifications.State.Data -> {
                val swipes = rememberSwipeGroup()
                // Under Today and Earlier, as the Inbox's other lists (#550).
                val days = remember(s.items) { byDay(s.items, System.currentTimeMillis()) { it.at } }
                LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = top + 4.dp, bottom = 130.dp),
            ) {
                if (s.items.isEmpty()) {
                    item(key = "empty") {
                        Spacer(Modifier.height(120.dp))
                        Text("No notifications", Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                }
                for ((day, rows) in days) {
                    item(key = "day_${day.name}", contentType = "day") { DayHeader(day, first = day == days.first().first) }
                    itemsIndexed(rows, key = { _, n -> n.id }, contentType = { _, _ -> "reddit" }) { i, n ->
                        // Swipe left: hidden on Reddit too (#536).
                        val error = MaterialTheme.colorScheme.error
                        val hide = remember(n, error) {
                            if (n.canHide) SwipeSpec(Icons.Outlined.VisibilityOff, error) { app.redditNotifications.hide(n) } else null
                        }
                        SwipeActions(
                            start = null,
                            end = hide,
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 2.dp),
                            row = Modifier.groupRowClip(i == 0, i == rows.lastIndex),
                            place = SwipePlace(swipes, i, day),
                        ) {
                            RedditNotificationRow(n) {
                                app.redditNotifications.opened(n)
                                n.link?.let(nav::openLink) ?: openWeb()
                            }
                        }
                    }
                }
                if (s.loadingMore) {
                    item(key = "loadingMore", contentType = "loading") {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { Loading() }
                    }
                } else if (!s.hasMore && s.items.isNotEmpty()) {
                    item(key = "older", contentType = "older") {
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            TextButton(onClick = openWeb) { Text("Older notifications on reddit.com") }
                        }
                    }
                }
            }
            }
        }
    }
}

/** One of Reddit's notifications, as the Inbox's other rows (#550): what it is, its title, its text. */
@Composable
private fun RedditNotificationRow(n: RedditNotification, onTap: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val (icon, label) = when {
        n.type == "POST_REPLY" -> Icons.Outlined.Forum to "Post reply"
        n.type == "COMMENT_REPLY" -> Icons.AutoMirrored.Rounded.Reply to "Comment reply"
        n.type.contains("MENTION") -> Icons.Rounded.AlternateEmail to "Mention"
        n.type.startsWith("UPVOTE") -> Icons.Rounded.ArrowUpward to "Upvotes"
        else -> Icons.Outlined.Notifications to "Reddit"
    }
    Row(
        Modifier.fillMaxWidth().background(if (n.unread) cs.secondaryContainer else cs.surfaceContainerLow)
            .clickable(onClick = onTap).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(40.dp).background(cs.surfaceContainerHighest, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(20.dp), tint = cs.primary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), fontSize = 12.5.sp, color = cs.onSurfaceVariant)
                if (n.at > 0) Text(timeAgo(n.at), fontSize = 12.5.sp, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.height(2.dp))
            Text(n.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (n.body.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(n.body, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, color = cs.onSurfaceVariant)
            }
        }
        if (n.unread) {
            Spacer(Modifier.width(10.dp))
            Box(Modifier.padding(top = 4.dp).size(10.dp).background(cs.primary, CircleShape))
        }
    }
}
