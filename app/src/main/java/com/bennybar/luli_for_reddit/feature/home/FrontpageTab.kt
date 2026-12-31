package com.bennybar.luli_for_reddit.feature.home

import kotlin.math.roundToInt
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.bennybar.luli_for_reddit.ui.pressMorphCorner
import com.bennybar.luli_for_reddit.ui.watchPress
import com.bennybar.luli_for_reddit.feature.feed.pressedPanelShape
import com.bennybar.luli_for_reddit.feature.feed.PanelThemeChoice
import com.bennybar.luli_for_reddit.feature.feed.PanelCorners
import com.bennybar.luli_for_reddit.feature.feed.PanelSwitch
import androidx.compose.runtime.mutableStateOf
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.key
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import com.bennybar.luli_for_reddit.feature.feed.Async
import com.bennybar.luli_for_reddit.feature.feed.MenuGroup
import com.bennybar.luli_for_reddit.feature.feed.MenuLabel
import com.bennybar.luli_for_reddit.feature.feed.TapGuard
import com.bennybar.luli_for_reddit.feature.feed.owner
import com.bennybar.luli_for_reddit.model.SubredditIcons
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.model.Multireddit
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.ui.subredditName
import androidx.compose.runtime.saveable.rememberSaveable
import com.bennybar.luli_for_reddit.ui.SearchIcon
import androidx.compose.material.icons.outlined.VideoLibrary
import com.bennybar.luli_for_reddit.feature.feed.openMediaBrowser
import com.bennybar.luli_for_reddit.feature.feed.rememberFabScroll
import com.bennybar.luli_for_reddit.feature.feed.FeedFab
import com.bennybar.luli_for_reddit.settings.HomeFab
import com.bennybar.luli_for_reddit.settings.postsTabKey
import com.bennybar.luli_for_reddit.state.userScopedKey
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import com.bennybar.luli_for_reddit.feature.feed.FeedUi
import com.bennybar.luli_for_reddit.feature.feed.rememberFeedController
import com.bennybar.luli_for_reddit.feature.feed.rememberFeedListState
import com.bennybar.luli_for_reddit.feature.feed.rememberHidingBar
import com.bennybar.luli_for_reddit.feature.feed.HidingTopBar
import com.bennybar.luli_for_reddit.feature.feed.CollapsingTitleBar
import com.bennybar.luli_for_reddit.feature.feed.rememberCollapsingTitle
import com.bennybar.luli_for_reddit.feature.feed.showTopPanel
import com.bennybar.luli_for_reddit.feature.feed.PanelButton
import com.bennybar.luli_for_reddit.feature.feed.PanelOuter
import com.bennybar.luli_for_reddit.feature.feed.PanelInner
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import kotlinx.coroutines.delay
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.feature.feed.GlassSurface
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import com.bennybar.luli_for_reddit.feature.feed.PostListView
import com.bennybar.luli_for_reddit.feature.feed.SearchPill
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.nav.searchMorphSource
import com.bennybar.luli_for_reddit.nav.searchMorphSourceText
import androidx.compose.foundation.layout.RowScope
import com.bennybar.luli_for_reddit.settings.PostDisplay
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.settings.TopBarMenuItem
import com.bennybar.luli_for_reddit.settings.topBarMenu

@Composable
internal fun currentUsername(): String {
    val session by app.session.state.collectAsStateWithLifecycle()
    return (session as? SessionState.LoggedIn)?.session?.username ?: ""
}

/** The Posts tab: the frontpage feed under its top bar (Full or Expandable mode). */
@Composable
internal fun FrontpageTab(selected: Boolean) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val username = currentUsername()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    // Settings → "Home tab shows r/all": plain r/all here, and Explore's All button opens the frontpage.
    val postsAll = settings.postsTabAll
    val mainKey = settings.postsTabKey
    val forYou = !postsAll && settings.forYouFeed
    val homeOn = !postsAll && settings.redditHomeAllowed && settings.redditHomeFeed
    val blend = forYou && settings.blendHome && settings.redditHomeAllowed
    val blendState by app.forYou.redditHome.blendState.collectAsStateWithLifecycle()
    val expandable = settings.topBarMode == TopBarMode.EXPANDABLE

    // Settings › Feed › Favorites on Home (#311): your favorite custom feeds and communities
    // in a picker under the title's ▾ (#333; was a second row of chips). One shows here in
    // place of the feed, which keeps its place for when you come back to it (its own row, or Back).
    val signedIn = username.isNotEmpty() && app.session.session?.anonymous == false
    // Settings › Open Ilay with (#559): a fresh start is on that one.
    val opensWith = remember(username, settings.favoritesOnHome) { HomeOpensWith.get(username) }
    val favorites = if (settings.favoritesOnHome && signedIn) rememberHomeFavorites { it == opensWith?.key } else HomeFavorites(emptyList(), emptyList())
    var favKey by rememberSaveable(username) { mutableStateOf(opensWith?.key) }
    val fav = shownFavorite(favKey, favorites, opensWith)
    // No longer a favorite: Ilay opens with the Home tab feed again. Not at once: right after an
    // account switch the lists are still the other account's.
    val gone = opensWith != null && shownFavorite(opensWith.key, favorites, opensWith) == null
    LaunchedEffect(username, gone) {
        if (gone) {
            delay(5_000)
            if (HomeOpensWith.get(username) == opensWith) HomeOpensWith.set(username, null)
        }
    }
    val feedKey = fav?.key ?: mainKey
    val mainTitle = if (postsAll) "r/all" else if (homeOn) "Home" else if (blend) "Blend" else if (forYou) "For You" else "Frontpage"
    val title = fav?.let { favoriteLabel(it) } ?: mainTitle

    // The top bar floats over the feed and follows the finger, in and out (#55).
    val homeListState = rememberFeedListState()
    // A favorite opens at its top; the feed's own list keeps where you were.
    val listState = if (fav == null) homeListState else key(fav.key) { rememberFeedListState() }
    BackHandler(enabled = selected && fav != null) { favKey = null }
    val scope = rememberCoroutineScope()
    // The title's ▾ (#333): Home or one of the favorites; "" from the sheet is Home.
    // The one Ilay opened with is there before the lists are (#559).
    val choices = favorites.all.ifEmpty { listOfNotNull(fav) }
    val pickFeed: (() -> Unit)? = if (choices.isEmpty()) null else ({
        scope.launch { showFavoritesSheet(mainTitle, choices, fav?.key)?.let { favKey = it.ifEmpty { null } } }
    })
    val bar = rememberHidingBar(listState)

    val fab = rememberFabScroll()
    var refreshRequests by remember { mutableIntStateOf(0) } // the Refresh floating button
    var hideReadRequests by remember { mutableIntStateOf(0) } // the Hide read posts floating button
    // Reloading starts a new list from the top; returning to the tab shows the bar too.
    val loaded = rememberFeedController(feedKey, onHome = true).ui.collectAsStateWithLifecycle().value is FeedUi.Data
    // (Only a switch to it, not Back from a post, which rebuilds the tab too: #238.)
    var wasSelected by rememberSaveable { mutableStateOf(selected) }
    LaunchedEffect(loaded, selected) {
        if (!loaded || (selected && !wasSelected)) bar.slide(0f)
        wasSelected = selected
    }

    // What the Search screen's field grows out of (#271). Only while this tab is the one
    // shown: Home can keep every tab composed, and a hidden one mustn't be the source.
    val searchSource = if (selected) Modifier.searchMorphSource() else Modifier
    // Its words travel into the field's (#285).
    val searchText = if (selected) Modifier.searchMorphSourceText() else Modifier

    // Full mode: Google-app style search bar with avatar.
    val actionRow: @Composable () -> Unit = {
        // The menu, without what's already in this bar (#78).
        FullTopBar(username, searchSource, searchText) { showFloatingToolbar(nav, username, { openMediaBrowser(nav, feedKey, listState) }, compact = true) }
    }
    // Full mode's title row, which scrolls with the feed (the feed insets it 7dp).
    val titleRow: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pickFeed == null) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            } else {
                // The title with a ▾, as Profile's name (#144): Home or a favorite (#333).
                Row(
                    Modifier
                        .weight(1f, fill = false)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Choose what Home shows", onClick = pickFeed),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = cs.onSurfaceVariant)
                }
            }
            if (fav == null && !homeOn && forYou) {
                Spacer(Modifier.width(8.dp))
                Text(
                    if (blend) blendSubtitle(blendState) else "On your phone", // short, so it fits beside the title (#176)
                    Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                )
            } else {
                Spacer(Modifier.weight(1f))
            }
        }
    }
    // Expandable (#214): the big title that folds into the bar as the feed scrolls.
    val statusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    val collapsing = rememberCollapsingTitle { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    // It folds first, then the folded bar slides away as before (#226): the hiding bar
    // inside it only sees the scroll the feed itself takes.
    Box(Modifier.fillMaxSize().clipToBounds().then(if (expandable) Modifier.nestedScroll(collapsing) else Modifier).nestedScroll(bar).nestedScroll(fab)) {
        // Its own list per feed: a favorite's state never mixes with the feed's.
        key(feedKey) { PostListView(
            feedKey = feedKey,
            postsTab = true,
            header = if (expandable) null else titleRow,
            topPadding = with(LocalDensity.current) { bar.height.toDp() },
            // Up with the bar as it slides away, stopping under the status bar (#473).
            barShift = { bar.drawnShift.roundToInt().coerceAtLeast(minOf(0, statusBarPx - bar.height)) },
            listState = listState,
            refreshRequests = refreshRequests,
            hideReadRequests = hideReadRequests,
            // Right under the bar when it's fully out, off the top when it's gone.
            floatingChipsY = if (!settings.floatingChips) null else bar::chipsY,
            onFloatingChipsHeight = { bar.chipsHeight = it },
        ) }
        if (expandable) HidingTopBar(bar, Modifier.statusBarsPadding(), fade = !settings.floatingChips) {
            CollapsingTitleBar(
                collapsing,
                title,
                subtitle = if (fav == null && !homeOn && forYou) (if (blend) blendSubtitle(blendState) else "On your phone") else null,
                hasNavigation = LocalSideBar.current != null,
                underStatusBar = false,
                navigation = { SideBarButton() },
                onTitleClick = pickFeed,
            ) {
                IconButton(onClick = { nav.push(Route.Search()) }, modifier = searchSource) { Icon(SearchIcon, "Search") }
                IconButton(onClick = { showFloatingToolbar(nav, username, { openMediaBrowser(nav, feedKey, listState) }) }) {
                    Icon(Icons.Rounded.MoreHoriz, "Toolbar")
                }
            }
        } else {
            HidingTopBar(bar, Modifier.statusBarsPadding(), fade = !settings.floatingChips) { actionRow() }
        }
        FeedFab(
            // The Full bar's own New post button already does it: not two of them.
            if (!expandable && settings.fullBarNewPost && settings.homeFab == HomeFab.NEW_POST) HomeFab.OFF else settings.homeFab,
            fab.expanded,
            settings.fabHideOnScroll,
            // In a favorite community, a new post goes there.
            onNewPost = { nav.push(Route.Submit(subreddit = fav?.takeIf { !it.multi }?.name)) },
            onSearch = { nav.push(Route.Search()) },
            onTop = { scope.launch { listState.animateScrollToItem(0) } },
            onRefresh = { refreshRequests++ },
            onHideRead = { hideReadRequests++ },
            onBrowseMedia = { openMediaBrowser(nav, feedKey, listState) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .aboveFloatingNav()
                .padding(end = 16.dp, bottom = 16.dp),
        )
    }
}

@Composable
private fun NewPostButton(onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = cs.primary, contentColor = cs.onPrimary),
    ) { Icon(Icons.Outlined.PostAdd, "New post", Modifier.size(22.dp)) }
}

/**
 * The Full top bar, Home's and Explore's (#172): ☰, the search bar (or the API usage), New
 * post if Settings has it there, and your picture, which opens [onAvatar]. [searchModifier]
 * goes on the search bar itself (the Posts tab's: where the Search screen's field grows from).
 */
@Composable
internal fun FullTopBar(username: String, searchModifier: Modifier = Modifier, textModifier: Modifier = Modifier, onAvatar: () -> Unit) {
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    if (!settings.fullBarNewPost && !settings.showApiUsage) {
        // Without the New post button, Gmail's (#146): a fully round bar with "Search
        // Reddit" in the middle, the ☰ and your picture beside it, outside (#164).
        RoundSearchBar(username, searchModifier, textModifier, onAvatar)
        return
    }
    Row(
        // With the ☰ here: the same spot as on the other tabs (#34).
        Modifier.fillMaxWidth().padding(
            start = if (LocalSideBar.current != null) 4.dp else 16.dp,
            // In line with the search screen's bar.
            top = 4.dp,
            end = if (LocalSideBar.current != null) 4.dp else 16.dp,
            bottom = 4.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SideBarButton()
        if (settings.showApiUsage) {
            ApiUsagePill(Modifier.weight(1f))
        } else {
            SearchPill("Search Reddit", onClick = { nav.push(Route.Search()) }, modifier = Modifier.weight(1f).then(searchModifier), labelModifier = textModifier)
        }
        if (settings.fullBarNewPost) {
            Spacer(Modifier.width(4.dp))
            NewPostButton { nav.push(Route.Submit()) }
        }
        BarAvatar(username, onAvatar)
    }
}

/** The Full bar as Gmail's (#146, #164): ☰, a fully round bar with "Search Reddit" in the middle, and your picture. */
@Composable
private fun RoundSearchBar(username: String, searchModifier: Modifier, textModifier: Modifier, onAvatar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val sideBar = LocalSideBar.current != null
    Row(
        Modifier.fillMaxWidth().padding(start = if (sideBar) 4.dp else 16.dp, top = 4.dp, end = if (sideBar) 4.dp else 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SideBarButton()
        Surface(
            Modifier.weight(1f).height(56.dp).then(searchModifier),
            shape = CircleShape,
            color = cs.surfaceContainerHigh,
        ) {
            Box(Modifier.fillMaxSize().clickable(onClickLabel = "Search Reddit") { nav.push(Route.Search()) }, contentAlignment = Alignment.Center) {
                Text("Search Reddit", textModifier, color = cs.onSurfaceVariant, fontSize = 16.sp, maxLines = 1)
            }
        }
        BarAvatar(username, onAvatar)
    }
}

/**
 * The Full bar on Inbox and Profile (#214): the ☰, the round search bar as on Posts and
 * Explore with that tab's [placeholder], and the tab's own buttons after it ([actions]).
 */
@Composable
internal fun TabSearchBar(
    placeholder: String,
    onSearch: () -> Unit,
    // Where the Search screen's field grows from, and its words (#295): the shown tab's.
    searchModifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sideBar = LocalSideBar.current != null
    Row(
        Modifier.fillMaxWidth().padding(start = if (sideBar) 4.dp else 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SideBarButton()
        // The same field as Home's bar at the moment: with its New post button, the pill
        // with a magnifier; without, Gmail's round one with the words in the middle.
        val settings by app.settings.state.collectAsStateWithLifecycle()
        if (settings.fullBarNewPost) {
            SearchPill(placeholder, onClick = onSearch, modifier = Modifier.weight(1f).then(searchModifier), labelModifier = textModifier)
        } else {
            Surface(Modifier.weight(1f).height(56.dp).then(searchModifier), shape = CircleShape, color = cs.surfaceContainerHigh) {
                Box(Modifier.fillMaxSize().clickable(onClickLabel = placeholder, onClick = onSearch), contentAlignment = Alignment.Center) {
                    Text(placeholder, textModifier, color = cs.onSurfaceVariant, fontSize = 16.sp, maxLines = 1)
                }
            }
        }
        actions()
    }
}

/**
 * Your picture at the Full bar's end. With the ☰ there it's small, as Gmail's, in a slot
 * as wide as the ☰'s, so the bar between them sits in the middle (#172).
 */
@Composable
private fun BarAvatar(username: String, onClick: () -> Unit) {
    if (LocalSideBar.current != null) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { ProfileAvatar(username, 32.dp, onClick) }
    } else {
        Spacer(Modifier.width(8.dp))
        ProfileAvatar(username, 44.dp, onClick)
    }
}

@Composable
private fun ProfileAvatar(username: String, size: Dp, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val me by app.feed.me.collectAsStateWithLifecycle()
    LaunchedEffect(username) { app.feed.loadMe() }
    LetterAvatar(
        username,
        size = size,
        container = cs.primaryContainer,
        content = cs.onPrimaryContainer,
        imageUrl = me?.iconUrl,
        fontSize = 16.sp,
        modifier = Modifier
            .semantics { contentDescription = "Your profile" }
            .clickable(role = Role.Button, onClick = onClick),
    )
}

/**
 * Shows live Reddit API rate-limit usage in place of the search bar
 * (power-user setting). Reddit allows ~100 requests/minute per OAuth client.
 */
@Composable
private fun ApiUsagePill(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val rl by app.rateLimit.collectAsStateWithLifecycle()
    val r = rl
    val label = if (r == null) "API usage · no calls yet" else "API ${r.used}/${r.total} · resets ${r.secondsLeft()}s"
    GlassSurface(modifier) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Speed, null, tint = cs.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(label, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = cs.onSurfaceVariant)
        }
    }
}

/**
 * Expandable top-bar mode: floats the full toolbar (search, new post,
 * display, profile) in from the top as a dismissible overlay — it never
 * displaces the feed.
 */
internal fun showFloatingToolbar(nav: AppNavigator, username: String, onBrowseMedia: (() -> Unit)?, compact: Boolean = false) {
    showTopPanel { close ->
        ToolbarPanel(
            username,
            compact = compact,
            onSearch = { close { nav.push(Route.Search()) } },
            onNewPost = { close { nav.push(Route.Submit()) } },
            // The Profile tab (always one of the tabs), at its top and showing your profile,
            // rather than a second copy of your page pushed over this one.
            onProfile = {
                close {
                    app.feed.tabReselect(3).value++
                    nav.openTabFromSideBar(3)
                }
            },
            onSettings = { close { nav.push(Route.Settings) } },
            // Only a feed has media to browse: not on Explore (#172).
            onBrowseMedia = onBrowseMedia?.let { { close(it) } },
        )
    }
}

/**
 * The top bar's panel: connected segments 3dp apart — search (with the
 * profile avatar), New post / Settings, Browse media, the feed layout as one
 * connected button group, and the autoplay switch, in the order and with the
 * buttons picked in Settings → Top bar menu (#108). Layout and autoplay
 * apply at once and leave the panel open, so the change is visible behind it.
 */
@Composable
private fun ToolbarPanel(
    username: String,
    compact: Boolean,
    onSearch: () -> Unit,
    onNewPost: () -> Unit,
    onProfile: () -> Unit,
    onSettings: () -> Unit,
    onBrowseMedia: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val seg = cs.surfaceContainerHigh
    // The panel's rows: Your profile needs an account, and two half-width buttons
    // next to each other share a row (New post / Settings, Your profile / Settings).
    val signedIn = app.session.session?.anonymous == false
    val rows = mutableListOf<MutableList<TopBarMenuItem>>()
    for (e in settings.topBarMenu(if (compact) TopBarMode.FULL else TopBarMode.EXPANDABLE)) {
        if (!e.shown || (e.item == TopBarMenuItem.PROFILE && !signedIn) || (e.item == TopBarMenuItem.BROWSE_MEDIA && onBrowseMedia == null)) continue
        val last = rows.lastOrNull()
        if (e.item.half && last != null && last.size == 1 && last[0].half) last += e.item else rows += mutableListOf(e.item)
    }
    Surface(shape = RoundedCornerShape(32.dp), color = cs.surfaceContainer, shadowElevation = 8.dp) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEachIndexed { r, row ->
                // The first and last rows round off the panel's outer corners.
                val top = if (r == 0) PanelOuter else PanelInner
                val bottom = if (r == rows.lastIndex) PanelOuter else PanelInner
                fun corners(j: Int) = PanelCorners(
                    topStart = if (j == 0) top else PanelInner,
                    topEnd = if (j == row.lastIndex) top else PanelInner,
                    bottomStart = if (j == 0) bottom else PanelInner,
                    bottomEnd = if (j == row.lastIndex) bottom else PanelInner,
                )
                if (row[0].half) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.forEachIndexed { j, item ->
                            val onClick = when (item) {
                                TopBarMenuItem.PROFILE -> onProfile
                                TopBarMenuItem.NEW_POST -> onNewPost
                                else -> onSettings
                            }
                            PanelButton(item.icon, item.label, Modifier.weight(1f), onClick, corners(j))
                        }
                    }
                } else when (row[0]) {
                    TopBarMenuItem.SEARCH -> {
                        val press = remember { MutableInteractionSource() }
                        Row(
                        Modifier
                            .fillMaxWidth()
                            .watchPress(press)
                            .clip(pressedPanelShape(press, corners(0)))
                            .background(seg)
                            .clickable(onClick = onSearch)
                            .padding(start = 16.dp, end = 8.dp)
                            .height(60.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(SearchIcon, null, tint = cs.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text("Search Reddit", Modifier.weight(1f), color = cs.onSurfaceVariant, maxLines = 1, fontSize = 16.sp)
                        ProfileAvatar(username, 44.dp, onProfile)
                    }
                    }
                    // The feed's images and videos, full screen, one after another (#103).
                    TopBarMenuItem.BROWSE_MEDIA ->
                        PanelButton(Icons.Outlined.VideoLibrary, "Browse media", Modifier.fillMaxWidth(), onBrowseMedia ?: {}, corners(0))
                    TopBarMenuItem.LAYOUT -> Column(
                        Modifier
                            .fillMaxWidth()
                            .background(seg, corners(0).shape())
                            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    ) {
                        Text(
                            "Layout",
                            Modifier.padding(start = 6.dp, top = 12.dp, bottom = 8.dp),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                        )
                        // Four to a row, so seven layouts keep readable labels (#284). One connected
                        // group (#357): only the group's own four corners are round, every inner
                        // corner small, rows as close as columns; a short last row fills the width.
                        val layoutRows = PostDisplay.entries.chunked(4)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { layoutRows.forEachIndexed { r, all ->
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            all.forEachIndexed { i, d ->
                                val firstRow = r == 0
                                val lastRow = r == layoutRows.lastIndex
                                val outer = 20.dp
                                val on = d == settings.postDisplay
                                // The pick morphs into a pill in the side bar's selected colour (#399), as
                                // the menus' picks do; pressed, a layout's inner corners round out.
                                val press = remember { MutableInteractionSource() }
                                val inner = pressMorphCorner(press, rest = PanelInner, pressed = outer)
                                val pill = 28.dp
                                fun corner(edge: Boolean) = if (on) pill else if (edge) outer else inner
                                val ts by animateDpAsState(corner(firstRow && i == 0), label = "layoutTs")
                                val te by animateDpAsState(corner(firstRow && i == all.lastIndex), label = "layoutTe")
                                val bs by animateDpAsState(corner(lastRow && i == 0), label = "layoutBs")
                                val be by animateDpAsState(corner(lastRow && i == all.lastIndex), label = "layoutBe")
                                val bg by animateColorAsState(if (on) cs.secondaryContainer else cs.surfaceContainerHighest, label = "layoutBg")
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .height(76.dp)
                                        .watchPress(press)
                                        .clip(RoundedCornerShape(topStart = ts, topEnd = te, bottomEnd = be, bottomStart = bs))
                                        .background(bg)
                                        // Pick-one for screen readers: "Calm, selected".
                                        .selectable(selected = on, role = Role.RadioButton) { app.settings.setPostDisplay(d) }
                                        .padding(horizontal = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    val fg = if (on) cs.onSecondaryContainer else cs.onSurface
                                    Icon(d.icon, null, Modifier.size(22.dp), tint = fg)
                                    Spacer(Modifier.height(6.dp))
                                    Text(d.label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        } }
                    }
                    TopBarMenuItem.AUTOPLAY ->
                        PanelSwitch(row[0].icon, row[0].label, settings.autoplayMedia, corners(0)) { app.settings.setAutoplayMedia(it) }
                    // System, Light or Dark (#370, #399).
                    TopBarMenuItem.DARK_MODE -> PanelThemeChoice(settings.themeMode, corners(0))
                    TopBarMenuItem.HIDE_READ ->
                        PanelSwitch(row[0].icon, row[0].label, settings.hideReadPosts, corners(0)) { app.settings.setHideReadPosts(it) }
                    else -> {}
                }
            }
        }
    }
}

/** Blend's header subtitle: what its Reddit Home source is contributing right now. */
private fun blendSubtitle(state: com.bennybar.luli_for_reddit.feature.foryou.RedditHomeEngine.BlendState?): String = when (state) {
    is com.bennybar.luli_for_reddit.feature.foryou.RedditHomeEngine.BlendState.Included ->
        if (state.count == 0) "Beta · no Reddit Home picks yet" else "Beta · ${state.count} Reddit Home pick${if (state.count == 1) "" else "s"}"
    com.bennybar.luli_for_reddit.feature.foryou.RedditHomeEngine.BlendState.Loading -> "Beta · Reddit Home loading…"
    is com.bennybar.luli_for_reddit.feature.foryou.RedditHomeEngine.BlendState.Unavailable ->
        if (state.signedOut) "Beta · Reddit Home signed out: showing For You" else "Beta · Reddit Home unavailable: showing For You"
    null -> "Your Reddit Home + For You · Beta"
}

/** One of Home's favorites (#311): a custom feed or a community, its feed key and picture. */
@androidx.compose.runtime.Immutable
internal data class HomeFavorite(val key: String, val name: String, val multi: Boolean, val icon: String? = null)

/** Your favorites once Reddit has answered: each kind null until its list is in. */
@androidx.compose.runtime.Immutable
internal data class HomeFavorites(val feeds: List<HomeFavorite>?, val communities: List<HomeFavorite>?) {
    val all = feeds.orEmpty() + communities.orEmpty()
}

/**
 * The favorite [key] stands for. The one Ilay opens with ([opensWith], #559) is there before
 * the lists are; once they are and it isn't in them (no longer a favorite, or deleted), null.
 */
internal fun shownFavorite(key: String?, favorites: HomeFavorites, opensWith: HomeFavorite?): HomeFavorite? =
    favorites.all.firstOrNull { it.key == key }
        ?: opensWith?.takeIf { it.key == key && (if (it.multi) favorites.feeds else favorites.communities) == null }

/** Settings › Open Ilay with (#559): the favorite Home starts on, each account's own; none is the Home tab feed. */
internal object HomeOpensWith {
    private fun prefKey(username: String) = userScopedKey(app.prefs, username, "home_opens_with")

    /** Null too while Favorites on Home is off. */
    fun get(username: String): HomeFavorite? {
        if (username.isEmpty() || !app.settings.value.favoritesOnHome) return null
        val saved = app.prefs.getStringList(prefKey(username))?.takeIf { it.size == 3 } ?: return null
        return HomeFavorite(saved[0], saved[1], multi = saved[2] == "1")
    }

    fun set(username: String, f: HomeFavorite?) {
        if (f == null) app.prefs.remove(prefKey(username))
        else app.prefs.setStringList(prefKey(username), listOf(f.key, f.name, if (f.multi) "1" else "0"))
    }
}

/**
 * Your favorite custom feeds, then your favorite communities (not profiles), for Home's picker (#311, #333).
 * [feedToo]: a custom feed (its key) that's there without a star, which only Reddit's site can give it (#559).
 */
internal fun homeFavorites(multis: List<Multireddit>, subs: List<Subreddit>, feedToo: (String) -> Boolean = { false }, owner: (Multireddit) -> String): List<HomeFavorite> =
    multis.map { it.isFavorited to HomeFavorite("m::${owner(it)}::${it.name}", it.displayName, multi = true, icon = it.iconUrl) }
        .filter { (starred, f) -> starred || feedToo(f.key) }.map { it.second } +
        subs.filter { it.userHasFavorited && !it.name.startsWith("u_") }.map { HomeFavorite(it.name, it.name, multi = false, icon = it.iconUrl) }

internal fun favoriteLabel(f: HomeFavorite): String = if (f.multi) f.name else subredditName("r/${f.name}")

/** Your favorites, from the lists Explore and the side bar already load (no requests of their own). */
@Composable
internal fun rememberHomeFavorites(feedToo: (String) -> Boolean): HomeFavorites {
    val vm = viewModel { SubscriptionsViewModel() }
    val subs by vm.subs.collectAsStateWithLifecycle()
    val multis by app.feed.multireddits.collectAsStateWithLifecycle()
    // After an account switch: that account's, as Explore does.
    val version by app.feed.version.collectAsStateWithLifecycle()
    LaunchedEffect(version) {
        if (vm.loadedFor != version) {
            vm.loadedFor = version
            vm.load(force = true)
        }
        app.feed.loadMultireddits()
    }
    return remember(subs, multis, feedToo) {
        HomeFavorites(
            feeds = (multis as? Async.Data)?.value?.let { m -> homeFavorites(m, emptyList(), feedToo) { it.owner() } },
            communities = (subs as? Async.Data)?.value?.let { s -> homeFavorites(emptyList(), s) { it.owner() } },
        )
    }
}

/**
 * The title's picker (#333, was a second row of chips): the feed itself, then each favorite,
 * the one shown tinted, as Profile's accounts (#144). Returns the pick's key ("" for the
 * feed), or null when dismissed.
 */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun showFavoritesSheet(mainTitle: String, favorites: List<HomeFavorite>, selected: String?): String? =
    Overlays.show { done ->
        val cs = MaterialTheme.colorScheme
        ModalBottomSheet(onDismissRequest = { done(null) }) {
            TapGuard {
                Column(Modifier.navigationBarsPadding()) {
                    MenuLabel("Show on Home")
                    MenuGroup {
                        item(mainTitle, com.bennybar.luli_for_reddit.ui.HomeFilledIcon, selected = selected == null) { done("") }
                        for (f in favorites) {
                            item(
                                favoriteLabel(f),
                                selected = f.key == selected,
                                leading = {
                                    LetterAvatar(
                                        f.name, 36.dp, cs.secondaryContainer, cs.onSecondaryContainer,
                                        imageUrl = f.icon ?: if (f.multi) null else SubredditIcons.icon(f.name),
                                        fontSize = 15.sp,
                                    )
                                },
                            ) { done(f.key) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
