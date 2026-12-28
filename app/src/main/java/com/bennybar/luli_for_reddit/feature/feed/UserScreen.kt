package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Palette
import com.bennybar.luli_for_reddit.ui.pickUserColor
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.bennybar.luli_for_reddit.nav.searchMorphSource
import com.bennybar.luli_for_reddit.settings.HeaderHeight
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.ui.SearchIcon
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import kotlinx.coroutines.delay
import androidx.compose.runtime.MutableFloatState
import com.bennybar.luli_for_reddit.ui.subredditName
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.Flow
import androidx.compose.material3.ToggleButton
import com.bennybar.luli_for_reddit.ui.Loading
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.foundation.clickable
import com.bennybar.luli_for_reddit.feature.media.opensPicture
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.data.TopTime
import kotlin.math.roundToInt
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.ui.theme.LocalVoteColors
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.core.routeForRedditUrl
import com.bennybar.luli_for_reddit.core.timeAgo
import com.bennybar.luli_for_reddit.feature.post.confirmBlockUser
import com.bennybar.luli_for_reddit.feature.post.unblockUser
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import com.bennybar.luli_for_reddit.feature.post.showReportDialog
import androidx.compose.material.icons.outlined.Flag
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.RedditUser
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.ui.friendlyError
import com.bennybar.luli_for_reddit.ui.ErrorView
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material3.TextButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.bennybar.luli_for_reddit.ui.userName

/** A suspended or deleted account: its page says only that (no lists, nothing to retry). */
private class UserGone(message: String) : Exception(message)

class UserAboutViewModel(private val username: String) : ViewModel() {
    private val _about = MutableStateFlow<Async<RedditUser>>(Async.Loading)
    val about: StateFlow<Async<RedditUser>> = _about

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _about.value = try {
                val user = app.repository.getUserAbout(username)
                // A suspended account still answers, with only its name (no join date):
                // say so, not "0 karma, joined 1970".
                if (user.createdUtc == 0L) Async.Error(UserGone("u/$username has been suspended.")) else Async.Data(user)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Reddit's 404: no such account, or a deleted one.
                Async.Error(if ((e as? RedditApiException)?.statusCode == 404) UserGone("u/$username doesn't exist or has been deleted.") else e)
            }
        }
    }

    /** A failed about (or a dropped connection): load it again. */
    fun retry() {
        _about.value = Async.Loading
        load()
    }
}

/** A user's profile: header + Posts / Comments (and your own Saved / Upvoted / Downvoted) tabs. */
@Composable
fun UserScreen(username: String) {
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val me = currentSessionUsername()
    val isSelf = me.isNotEmpty() && me.equals(username, ignoreCase = true)
    val blocked = username.lowercase() in app.contentFilters.state.collectAsStateWithLifecycle().value.blocked
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val posts = remember { ProfilePosts() }
    // Expandable, Medium or Tall: the community page's header, the banner under the status
    // bar and the bar's buttons over it (#293); Folded and the Full bar keep the plain bar.
    val bannerHeader = settings.topBarMode == TopBarMode.EXPANDABLE && settings.headerHeight != HeaderHeight.FOLDED
    val actions: @Composable RowScope.() -> Unit = {
        val share = { nav.share("https://reddit.com/user/$username") }
        // Their posts, as your Profile's search finds yours; the search page grows out of it (#285).
        if (bannerHeader) {
            IconButton(onClick = { nav.push(Route.Search(query = "author:$username")) }, Modifier.searchMorphSource()) {
                Icon(SearchIcon, "Search u/$username's posts")
            }
        }
        // Your own page has only Share; anyone else's actions go in ⋯, like a
        // subreddit's, instead of four icons crowding the name (#275).
        if (isSelf) {
            IconButton(onClick = share) { Icon(Icons.Outlined.Share, "Share") }
        } else {
            IconButton(onClick = {
                showBarMenu(
                    listOfNotNull(
                        MenuAction(Icons.Rounded.MailOutline, "Send message") { nav.push(Route.ComposeMessage(to = username)) },
                        // The banner header has it in the bar; here it's in the menu.
                        if (bannerHeader) null else MenuAction(SearchIcon, "Search posts") { nav.push(Route.Search(query = "author:$username")) },
                        // Their media posts, paged through as a feed's (#465).
                        MenuAction(Icons.Outlined.VideoLibrary, "Browse media") {
                            posts.source?.let { openPagedMediaBrowser(nav, "u_$username", it, posts.listState) }
                        },
                        MenuAction(Icons.Outlined.Share, "Share", onClick = share),
                        // #406
                        MenuAction(Icons.Outlined.Palette, "Colour user") { scope.launch { pickUserColor(username) } },
                        // #221
                        MenuAction(Icons.Outlined.Flag, "Report user") {
                            scope.launch { showReportDialog("u/$username") { app.repository.reportUser(username, it) } }
                        },
                        // Unblocked here too (#472): the website was the only way back.
                        if (blocked) MenuAction(Icons.Rounded.Block, "Unblock user") { scope.launch { unblockUser(username) } }
                        else MenuAction(Icons.Rounded.Block, "Block user") { scope.launch { confirmBlockUser(username) } },
                    ),
                )
            }) { Icon(Icons.Rounded.MoreHoriz, "More") }
        }
    }

    if (bannerHeader) {
        Scaffold(containerColor = MaterialTheme.colorScheme.surface) { _ ->
            UserProfileBody(
                username, Modifier.fillMaxSize(),
                bannerBar = BannerBar(
                    leading = { IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                    actions = actions,
                ),
                posts = posts,
            )
        }
        return
    }
    Scaffold(
        topBar = { BloomTopBar("u/$username", actions = actions) },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        UserProfileBody(username, Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()), posts = posts)
    }
}

/**
 * A profile's header and its Posts / Comments (and your own Saved / Upvoted / Downvoted)
 * lists: the user screen, and the Profile tab ([onSwitchAccount]: a ▾ after your
 * name opens the accounts, #144).
 */
@Composable
fun UserProfileBody(
    username: String,
    modifier: Modifier = Modifier,
    scrollTop: Flow<Int>? = null, // each new value: the list and header back to the top
    onSwitchAccount: (() -> Unit)? = null,
    // How far the header is slid away (0 = all shown, only at a list's top): the Profile
    // tab's big title opens again only then (#247).
    headerOffsetState: MutableFloatState = rememberSaveable { mutableFloatStateOf(0f) },
    // The community page's header (#293): the banner under the status bar, this bar's
    // buttons over it. Null: the plain header under the screen's own bar.
    bannerBar: BannerBar? = null,
    // The Posts tab's list, for the bar's Browse media (#465).
    posts: ProfilePosts? = null,
) {
    val scope = rememberCoroutineScope()
    val vm = viewModel(key = "user_$username") { UserAboutViewModel(username) }
    val about by vm.about.collectAsStateWithLifecycle()
    val me = currentSessionUsername()
    val isSelf = me.isNotEmpty() && me.equals(username, ignoreCase = true)
    // Reddit answers a blocked user's lists with "no permission" (#472): say so, with Unblock.
    val blocked = !isSelf && username.lowercase() in app.contentFilters.state.collectAsStateWithLifecycle().value.blocked
    val repo = app.repository

    // Your Saved tab can be turned off: Saved has its own page too (#330).
    val savedInProfile = app.settings.state.collectAsStateWithLifecycle().value.savedInProfile
    val tabs = buildList {
        add("Posts")
        add("Comments")
        if (isSelf) {
            if (savedInProfile) add("Saved")
            add("Upvoted")
            add("Downvoted")
        }
    }
    // A new tab list (the Saved tab turned on or off) starts again on the first tab.
    val pager = key(tabs.size) { rememberPagerState { tabs.size } }
    // Your own lists reload on every return from a post (scores and votes
    // you just changed); others' after the usual five minutes.
    val staleAfter = if (isSelf) 30_000L else 5 * 60_000L
    // Posts and comments, newest first like reddit.com; Hot and Top too.
    var sort by rememberSaveable { mutableStateOf(PostSort.NEWEST) }
    var time by rememberSaveable { mutableStateOf(TopTime.ALL) }
    val sortKey = if (sort.needsTime) "${sort.path}_${time.param}" else sort.path
    val sortTime = time.takeIf { sort.needsTime }
    val hideNsfw = app.contentFilters.state.collectAsStateWithLifecycle().value.hideNsfw

    // The header (and the Profile tab's row under it) slides away as a list
    // scrolls down and comes back once it's back at the top; the tabs stay.
    // On each list, inside its pull-to-refresh: the header comes back before
    // a pull refreshes.
    var headerHeight by remember { mutableIntStateOf(0) }
    var headerOffset by headerOffsetState
    // Whether the list under the header is at its top, as the last scroll found it: the
    // banner header (#293) opens again only then, and after the part under it is all back.
    // Saved: back from a post it was true again, and with no description under the banner
    // to slide away the header opened over a list still scrolled down (#529).
    var listAtTop by rememberSaveable { mutableStateOf(true) }
    val collapse = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0) return Offset.Zero
                val next = (headerOffset + available.y).coerceAtLeast(-headerHeight.toFloat())
                val used = next - headerOffset
                headerOffset = next
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < 0) listAtTop = false
                if (available.y <= 0) return Offset.Zero
                listAtTop = true
                val next = (headerOffset + available.y).coerceAtMost(0f)
                val used = next - headerOffset
                headerOffset = next
                return Offset(0f, used)
            }
        }
    }
    val user = (about as? Async.Data)?.value
    // The community page's header (#298: the same one, not a look-alike): it folds first as a
    // list scrolls, the picture and name sliding into the bar, then the rest slides away.
    val title = rememberCollapsingTitle(extra = userHeaderExtra(user), foldOffTop = false) { listAtTop && headerOffset == 0f }
    val listModifier = if (bannerBar == null) Modifier.nestedScroll(collapse) else Modifier.nestedScroll(title).nestedScroll(collapse)
    // The name in the folded bar takes you back up too (#431), as the Profile tab's reselect.
    val tapTop = remember { MutableStateFlow(0) }
    val toTop = remember(scrollTop) { if (scrollTop == null) tapTop else merge(scrollTop, tapTop.drop(1)) }
    LaunchedEffect(toTop) { toTop.drop(1).collect { headerOffset = 0f; listAtTop = true } }
    // Another tab's list may be anywhere: found out at its next scroll.
    LaunchedEffect(pager.currentPage) { listAtTop = false }

    val cs = MaterialTheme.colorScheme
    // "Followed u/x" / "Unfollowed u/x" after the round Follow, as Join's pill (#277).
    var followPill by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(followPill) { if (followPill != null) { delay(3_000); followPill = null } }

    Box(modifier) {
    Column(Modifier.fillMaxSize()) {
        if (bannerBar != null) {
            UserHeaderBar(
                title, username, user, canFollow = !isSelf && me.isNotEmpty(), onSwitchAccount, bannerBar,
                onFollowed = { on -> followPill = "${if (on) "Followed" else "Unfollowed"} ${userName(username)}" },
                onTop = { tapTop.value++ },
            )
        }
        // A deleted (Reddit's 404) or suspended account has no lists either: just say so.
        val gone = (about as? Async.Error)?.error as? UserGone
        if (gone != null) {
            ErrorView(gone.message, Modifier.weight(1f), icon = Icons.Rounded.PersonOff)
        } else {
        Column(
            Modifier.clipToBounds().layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                headerHeight = p.height
                val offset = headerOffset.roundToInt().coerceAtLeast(-p.height)
                layout(p.width, p.height + offset) { p.place(0, offset) }
            },
        ) {
            when (val a = about) {
                Async.Loading -> Box(Modifier.fillMaxWidth().height(96.dp), contentAlignment = Alignment.Center) {
                    Loading()
                }
                is Async.Error -> Row(Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Could not load profile: ${friendlyError(a.error)}", Modifier.weight(1f))
                    TextButton(onClick = vm::retry) { Text("Retry") }
                }
                // Under the banner header, only the user's description, as a community's (#277).
                is Async.Data -> if (bannerBar != null) {
                    if (a.value.description.isNotBlank()) {
                        Column {
                            AboutCard(a.value.description)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                } else ProfileHeader(a.value, canFollow = !isSelf && me.isNotEmpty(), onSwitchAccount)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            StableTabRow(tabs, pager.currentPage, Modifier.weight(1f)) { i ->
                scope.launch { pager.animateScrollToPage(i) }
            }
            // On the tabs without a sort its place folds away smoothly, giving the tabs the
            // room (#327); they're laid out from the start, so they still never move (#324).
            androidx.compose.animation.AnimatedVisibility(
                visible = tabs[pager.currentPage] == "Posts" || tabs[pager.currentPage] == "Comments",
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.expandHorizontally(expandFrom = Alignment.Start),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.shrinkHorizontally(shrinkTowards = Alignment.Start),
            ) {
                Box(Modifier.width(SortBarSlot), contentAlignment = Alignment.Center) {
                    SortBar(
                        sort,
                        time,
                        onPick = { s, t ->
                            sort = s
                            if (t != null) time = t
                        },
                        sorts = listOf(PostSort.NEWEST, PostSort.HOT, PostSort.TOP),
                    )
                }
            }
        }
        if (blocked) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.Block, null, Modifier.size(40.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Text("${userName(username)} is blocked", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text("You don't see their posts and comments.", color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Button(onClick = { scope.launch { unblockUser(username) } }) { Text("Unblock") }
            }
        } else
        // A drag from the start edge is the side bar's on the Profile tab (#158).
        HorizontalPager(pager, Modifier.weight(1f), beyondViewportPageCount = 0, userScrollEnabled = !com.bennybar.luli_for_reddit.feature.home.LocalEdgeDrag.current.value, key = { tabs[it] }) { page ->
            when (tabs[page]) {
                "Posts" -> PagedList(
                    // "Hide NSFW posts" (Content filters) applies to profiles too (#94), and to
                    // the Saved / Upvoted / Downvoted tabs below.
                    rememberPagedSource("u_${username}_posts_$sortKey${if (hideNsfw) "_sfw" else ""}") { a ->
                        repo.getUserPosts(username, after = a, sort = sort, time = sortTime)
                            .let { if (hideNsfw) it.copy(items = it.items.filter { p -> !p.over18 }) else it }
                    }.also { posts?.source = it },
                    // Saved, so the list is where it was on the way back from a post (#529).
                    listState = posts?.let { p -> rememberSaveable(sortKey, hideNsfw, saver = LazyListState.Saver) { LazyListState() }.also { p.listState = it } },
                    itemKey = Post::id,
                    listModifier = listModifier,
                    scrollTop = toTop,
                    emptyLabel = "No posts yet",
                    staleAfterMillis = staleAfter,
                ) { PostCard(it) }
                "Comments" -> { val swipes = rememberSwipeGroup(); PagedList(
                    rememberPagedSource("u_${username}_comments_$sortKey") { a ->
                        repo.getUserComments(username, after = a, sort = sort, time = sortTime)
                    },
                    itemKey = Comment::fullname,
                    listModifier = listModifier,
                    scrollTop = toTop,
                    emptyLabel = "No comments yet",
                    staleAfterMillis = staleAfter,
                    // Connected rows as the Inbox's (#321).
                    itemSpacing = 0.dp,
                    rowContent = { c, i, n -> ProfileCommentRow(c, i, n, swipes) },
                ) }
                "Saved" -> PagedList(
                    rememberPagedSource("u_${username}_saved${if (hideNsfw) "_sfw" else ""}") { a ->
                        repo.getUserSaved(username, after = a)
                            .let { if (hideNsfw) it.copy(items = it.items.filter { i -> !(if (i is Post) i.over18 else (i as Comment).over18) }) else it }
                    },
                    itemKey = { if (it is Post) it.fullname else (it as Comment).fullname },
                    listModifier = listModifier,
                    scrollTop = toTop,
                    emptyLabel = "Nothing saved",
                    staleAfterMillis = staleAfter,
                    contentType = { if (it is Post) "post" else "comment" },
                ) { item -> if (item is Post) PostCard(item) else ProfileCommentCard(item as Comment) }
                "Upvoted" -> PagedList(
                    rememberPagedSource("u_${username}_upvoted${if (hideNsfw) "_sfw" else ""}") { a ->
                        repo.getUserPosts(username, where = "upvoted", after = a)
                            .let { if (hideNsfw) it.copy(items = it.items.filter { p -> !p.over18 }) else it }
                    },
                    itemKey = Post::id,
                    listModifier = listModifier,
                    scrollTop = toTop,
                    emptyLabel = "Nothing upvoted",
                    staleAfterMillis = staleAfter,
                ) { PostCard(it) }
                else -> PagedList(
                    rememberPagedSource("u_${username}_downvoted${if (hideNsfw) "_sfw" else ""}") { a ->
                        repo.getUserPosts(username, where = "downvoted", after = a)
                            .let { if (hideNsfw) it.copy(items = it.items.filter { p -> !p.over18 }) else it }
                    },
                    itemKey = Post::id,
                    listModifier = listModifier,
                    scrollTop = toTop,
                    emptyLabel = "Nothing downvoted",
                    staleAfterMillis = staleAfter,
                ) { PostCard(it) }
            }
        }
        }
    }
    if (bannerBar != null) {
        // Above the bottom bar, in the theme's inverse colours, as Join's.
        AnimatedVisibility(
            followPill != null,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp),
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
        ) {
            var last by remember { mutableStateOf("") }
            followPill?.let { last = it }
            Surface(shape = CircleShape, color = cs.inverseSurface, contentColor = cs.inverseOnSurface, shadowElevation = 6.dp) {
                Text(last, Modifier.padding(horizontal = 18.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    }
}

@Composable
internal fun currentSessionUsername(): String {
    val session by app.session.state.collectAsStateWithLifecycle()
    return (session as? com.bennybar.luli_for_reddit.auth.SessionState.LoggedIn)?.session?.username ?: ""
}

@Composable
private fun ProfileHeader(user: RedditUser, canFollow: Boolean, onSwitchAccount: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    // Following a user is subscribing to their profile (u_<name>): their posts
    // then show in your Best / Hot / New and For You, like a subreddit's.
    var following by remember(user.name) { mutableStateOf(user.following) }
    var busy by remember { mutableStateOf(false) }
    Row(Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        LetterAvatar(
            user.name, 60.dp, cs.primaryContainer, cs.onPrimaryContainer, imageUrl = user.iconUrl,
            // A tap opens the picture full screen (#279).
            modifier = user.iconUrl?.let { icon -> Modifier.opensPicture(icon, "u/${user.name}") } ?: Modifier,
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            if (onSwitchAccount == null) {
                Text(userName(user.name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            } else {
                // Your name, with a ▾: the accounts (#144), as WhatsApp's.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Switch or add account", onClick = onSwitchAccount),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(userName(user.name), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = cs.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                "${compactNumber(user.linkKarma)} post · ${compactNumber(user.commentKarma)} comment karma",
                color = cs.onSurfaceVariant,
            )
            Text(
                "Joined ${SimpleDateFormat("MMM yyyy", LocalConfiguration.current.locales[0]).format(Date(user.createdUtc))}",
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
            )
        }
        if (canFollow) {
            val toggle: () -> Unit = {
                val next = !following
                following = next
                busy = true
                scope.launch {
                    try {
                        app.repository.setSubscribed("u_${user.name}", next)
                        // Explore, the side bar and Home's favorites show the new list.
                        com.bennybar.luli_for_reddit.feature.home.SubscriptionsViewModel.changed.value++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        following = !next
                        nav.showActionError(if (next) "follow" else "unfollow", e)
                    } finally {
                        busy = false
                    }
                }
            }
            // One toggle: its shape and fill change with the state, and it reads as on/off.
            ToggleButton(checked = following, onCheckedChange = { toggle() }, enabled = !busy) {
                Text(if (following) "Following" else "Follow")
            }
        }
    }
}

/** Opens a comment's permalink (its thread, focused on it). */
internal fun openPermalink(nav: AppNavigator, permalink: String) {
    if (permalink.isEmpty()) return
    routeForRedditUrl(Uri.parse("https://reddit.com$permalink"))?.let(nav::push)
}

@Composable
private fun ProfileCommentCard(comment: Comment) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    // Your votes from threads (this list is Reddit's copy from when it loaded).
    val votes by app.commentVotes.state.collectAsStateWithLifecycle()
    val vote = votes[comment.id]
    val likes = if (vote != null) vote.likes else comment.likes
    val voteColors = LocalVoteColors.current
    BloomCard(Modifier.fillMaxWidth(), onClick = { openPermalink(nav, comment.permalink) }) {
        Column(Modifier.padding(14.dp)) {
            if (comment.linkTitle.isNotEmpty()) {
                Text(comment.linkTitle, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            }
            Text(
                "${subredditName(comment.subreddit)} · ${compactNumber(vote?.score ?: comment.score)} pts · ${timeAgo(comment.createdUtc)}",
                fontSize = 12.sp,
                color = when (likes) { true -> voteColors.up; false -> voteColors.down; null -> cs.onSurfaceVariant },
            )
            Spacer(Modifier.height(6.dp))
            Text(comment.body.replace('\n', ' '), maxLines = 4, overflow = TextOverflow.Ellipsis, color = cs.onSurface)
        }
    }
}

/**
 * The profile's tabs (#324): they scroll only as far as needed to show the picked tab, and
 * otherwise stay put. Material's scrollable tab row re-centres the picked tab on every
 * switch, so the whole row slid sideways as you moved between them.
 */
@Composable
private fun StableTabRow(tabs: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var viewport by remember { mutableIntStateOf(0) }
    // Each tab's span and its label's span, in the scrolled content's pixels.
    val tabSpans = remember(tabs) { mutableStateMapOf<Int, IntRange>() }
    val textSpans = remember(tabs) { mutableStateMapOf<Int, IntRange>() }
    fun span(c: LayoutCoordinates): IntRange? {
        val r = root ?: return null
        if (!r.isAttached || !c.isAttached) return null
        val x = r.localPositionOf(c, Offset.Zero).x.toInt()
        return x..(x + c.size.width)
    }
    LaunchedEffect(selected, viewport, tabSpans[selected]) {
        val b = tabSpans[selected] ?: return@LaunchedEffect
        val target = when {
            b.first < scroll.value -> b.first
            b.last > scroll.value + viewport -> b.last - viewport
            else -> return@LaunchedEffect
        }
        scroll.animateScrollTo(target)
    }
    Box(modifier.background(cs.surface).onSizeChanged { viewport = it.width }) {
        // Drawn first, so the indicator sits on top of it, as on Search (#335).
        HorizontalDivider(Modifier.align(Alignment.BottomCenter), color = cs.surfaceVariant)
        Box(Modifier.horizontalScroll(scroll).onPlaced { root = it }) {
            Row {
                tabs.forEachIndexed { i, t ->
                    Tab(
                        selected = i == selected,
                        onClick = { onSelect(i) },
                        modifier = Modifier.onPlaced { c -> span(c)?.let { tabSpans[i] = it } },
                        selectedContentColor = cs.primary,
                        unselectedContentColor = cs.onSurfaceVariant,
                        text = {
                            Text(t, maxLines = 1, modifier = Modifier.onPlaced { c -> span(c)?.let { textSpans[i] = it } })
                        },
                    )
                }
            }
            // The indicator under the picked tab's label, the same pill as Search's tab row,
            // moving with the theme's bouncy spatial spring as it does there (#335).
            textSpans[selected]?.let { b ->
                val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Dp>()
                val left by animateDpAsState(with(density) { b.first.toDp() }, spec, label = "tabIndicatorLeft")
                val width by animateDpAsState(with(density) { (b.last - b.first).toDp() }, spec, label = "tabIndicatorWidth")
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = left).width(width).height(3.dp)
                        .background(cs.primary, RoundedCornerShape(3.dp)),
                )
            }
        }
    }
}

/** The profile's Posts list, handed from its tab up to the bar's Browse media (#465). */
class ProfilePosts {
    var source: PagedSource<Post>? = null
    var listState = LazyListState()
}
