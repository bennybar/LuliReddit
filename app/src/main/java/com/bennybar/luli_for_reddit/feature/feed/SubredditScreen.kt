package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.ui.rememberPressShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.bennybar.luli_for_reddit.ui.groupRowClip
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.em
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.collectAsState
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.bennybar.luli_for_reddit.settings.HeaderHeight
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.nav.searchMorphSource
import com.bennybar.luli_for_reddit.nav.searchMorphSourceText
import com.bennybar.luli_for_reddit.feature.home.SideBarButton
import com.bennybar.luli_for_reddit.feature.home.LocalSideBar
import com.bennybar.luli_for_reddit.feature.home.LocalTabShown
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.CircleShape
import com.bennybar.luli_for_reddit.feature.media.opensPicture
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import com.bennybar.luli_for_reddit.feature.markdown.RedditMarkdown
import com.bennybar.luli_for_reddit.ui.SearchIcon
import com.bennybar.luli_for_reddit.ui.subredditName
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.FilledTonalToggleButton
import com.bennybar.luli_for_reddit.ui.Loading
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.TextButton
import com.bennybar.luli_for_reddit.feature.settings.TextResult
import com.bennybar.luli_for_reddit.feature.settings.textDialog
import com.bennybar.luli_for_reddit.model.UserFlairChoice
import com.bennybar.luli_for_reddit.model.UserFlairSelector
import com.bennybar.luli_for_reddit.auth.SessionState
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.unit.Dp
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.media.OpenNsfwCommunities
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.data.TopTime
import com.bennybar.luli_for_reddit.feature.settings.PickOption
import com.bennybar.luli_for_reddit.feature.settings.pickOption
import com.bennybar.luli_for_reddit.settings.SubredditSort
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import androidx.compose.material.icons.outlined.Settings
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.ui.friendlyError
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import com.bennybar.luli_for_reddit.feature.home.SubscriptionsViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** A subreddit's about info (header + about sheet). */
class SubredditAboutViewModel(private val name: String) : ViewModel() {
    private val _about = MutableStateFlow<Async<Subreddit>>(seen[name.lowercase()]?.let { Async.Data(it) } ?: Async.Loading)
    val about: StateFlow<Async<Subreddit>> = _about

    /** Optimistic subscribe state. */
    val subOverride = MutableStateFlow<Boolean?>(null)

    /** This page's place in [OpenNsfwCommunities], from its about until the page is closed. */
    private var openNsfw: String? = null

    init {
        load()
        viewModelScope.launch {
            _about.collect {
                if ((it as? Async.Data)?.value?.over18 != true || openNsfw != null) return@collect
                openNsfw = name.lowercase()
                OpenNsfwCommunities.names += name.lowercase()
            }
        }
    }

    override fun onCleared() {
        openNsfw?.let { OpenNsfwCommunities.names -= it }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val fresh = app.repository.getSubredditAbout(name).also {
                    if (app.settings.value.trackHistory) app.recentSubreddits.visit(it)
                }
                seen[name.lowercase()] = fresh
                if ((_about.value as? Async.Data)?.value != fresh) _about.value = Async.Data(fresh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Keep the header from earlier this session rather than drop it.
                if (_about.value !is Async.Data) _about.value = Async.Error(e)
                // A quarantined or gated community refuses its about but can still be
                // joined (or left): whether you're in it comes from your subscriptions.
                val reason = (e as? RedditApiException)?.reason
                if (app.session.session?.anonymous == false && (reason == "quarantined" || reason == "gated")) {
                    runCatching { app.repository.getSubscribedSubreddits() }.getOrNull()?.let { subs ->
                        subOverride.value = subs.any { it.name.equals(name, ignoreCase = true) }
                    }
                }
            }
        }
    }

    /** A failed about (or a dropped connection): load it again. */
    fun retry() {
        _about.value = Async.Loading
        load()
    }

    companion object {
        /**
         * Abouts seen this session: a community opened again paints its header at once, then
         * refreshes it. On iPhone it slotted in above the cached posts a moment later and
         * pushed them down (measured on the simulator); the same order holds here.
         */
        private val seen = java.util.concurrent.ConcurrentHashMap<String, Subreddit>()
    }

    /** [done]: called once Reddit took it (the "Joined r/x" pill, #277), never on a failure. */
    fun toggleSub(name: String, currentlySubscribed: Boolean, done: ((Boolean) -> Unit)? = null) {
        val next = !currentlySubscribed
        subOverride.value = next
        app.scope.launch {
            try {
                app.repository.setSubscribed(name, next)
                // Explore, the side bar and Home's favorites show the new list.
                SubscriptionsViewModel.changed.value++
                done?.invoke(next)
            } catch (e: Exception) {
                subOverride.value = currentlySubscribed
                app.navigatorOrNull?.showActionError(if (next) "join" else "leave", e)
            }
        }
    }
}

@Composable
fun SubredditScreen(name: String) {
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val vm = viewModel(key = "sr_$name") { SubredditAboutViewModel(name) }
    val about by vm.about.collectAsStateWithLifecycle()
    val session by app.session.state.collectAsStateWithLifecycle()
    val anonymous = (session as? SessionState.LoggedIn)?.session?.anonymous != false
    val fab = rememberFabScroll()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val listState = rememberFeedListState()
    var refreshRequests by remember { mutableIntStateOf(0) } // the Refresh floating button
    var hideReadRequests by remember { mutableIntStateOf(0) } // the Hide read posts floating button
    // "Joined r/x" / "Left r/x" after the banner header's + / ✓ (#277), for a few seconds.
    var joinPill by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(joinPill) { if (joinPill != null) { delay(3_000); joinPill = null } }
    // The top bar hides and comes back as on Home (#112).
    val bar = rememberHidingBar(listState)
    // Reloading (a sort change, too) starts a new list from the top: the bar comes back with it.
    val loaded = rememberFeedController(name).ui.collectAsStateWithLifecycle().value is FeedUi.Data
    LaunchedEffect(loaded) { if (!loaded) bar.slide(0f) }
    // Expandable, Medium or Tall: the community's banner as the header, its icon and name
    // sliding into the bar as it folds (#257). Folded and the Full bar keep the plain bar.
    val bannerHeader = settings.topBarMode == TopBarMode.EXPANDABLE && settings.headerHeight != HeaderHeight.FOLDED
    val collapsing = rememberCollapsingTitle(extra = BANNER_EXTRA) { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    val openMenu = {
        showBarMenu(
            listOfNotNull(
                MenuAction(Icons.Outlined.Info, "About & rules", half = true) { scope.launch { showAbout(name, (about as? Async.Data)?.value) } },
                MenuAction(Icons.Outlined.VideoLibrary, "Browse media", half = true) { openMediaBrowser(nav, name, listState) },
                if (anonymous || name.lowercase() in setOf("all", "popular")) null
                else MenuAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to a custom feed") { scope.launch { showAddToCustomFeed(name) } },
                MenuAction(Icons.Outlined.Share, "Share", half = true) { nav.share("https://reddit.com/r/$name") },
                // Settings without leaving the community (#380). Short ones in pairs, as Home's (#398).
                MenuAction(Icons.Outlined.Settings, "Settings", half = true) { nav.push(Route.Settings) },
            ),
            quickSwitches = true,
        )
    }
    Scaffold(
        floatingActionButton = {
            FeedFab(
                settings.subredditFab ?: settings.homeFab,
                fab.expanded,
                settings.fabHideOnScroll,
                onNewPost = { nav.push(Route.Submit(name)) },
                onSearch = { nav.push(Route.Search(subreddit = name)) },
                onTop = { scope.launch { listState.animateScrollToItem(0) } },
                onRefresh = { refreshRequests++ },
                onHideRead = { hideReadRequests++ },
                onBrowseMedia = { openMediaBrowser(nav, name, listState) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { padding ->
        Box(Modifier.fillMaxSize().clipToBounds().then(if (bannerHeader) Modifier.nestedScroll(collapsing) else Modifier).nestedScroll(bar).nestedScroll(fab)) {
            // "Hide NSFW posts" would leave an NSFW subreddit's page empty: say why instead (#94).
            val hideNsfw = app.contentFilters.state.collectAsStateWithLifecycle().value.hidesNsfwInCommunities
            if (hideNsfw && (about as? Async.Data)?.value?.over18 == true) {
                Column(
                    Modifier.padding(padding).fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("This community is NSFW", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Its posts are hidden because Hide NSFW posts is on.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(onClick = { nav.push(Route.ContentFilters) }) { Text("Content filters") }
                }
            } else PostListView(
                feedKey = name,
                topPadding = with(LocalDensity.current) { bar.height.toDp() },
                listState = listState,
                refreshRequests = refreshRequests,
                hideReadRequests = hideReadRequests,
                header = {
                    when (val a = about) {
                        Async.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth().height(4.dp))
                        is Async.Error -> SubredditError(name, a.error, vm)
                        is Async.Data -> if (bannerHeader) SubredditAbout(a.value) else SubredditHeader(a.value, vm)
                    }
                },
                floatingChipsY = if (!settings.floatingChips) null else bar::chipsY,
                onFloatingChipsHeight = { bar.chipsHeight = it },
            )
            // Above the floating button, in the theme's inverse colours (#277).
            AnimatedVisibility(
                joinPill != null,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 92.dp),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                var last by remember { mutableStateOf("") }
                joinPill?.let { last = it }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface, contentColor = MaterialTheme.colorScheme.inverseOnSurface, shadowElevation = 6.dp) {
                    Text(last, Modifier.padding(horizontal = 18.dp, vertical = 10.dp), style = MaterialTheme.typography.labelLarge)
                }
            }
            HidingTopBar(bar, fade = !settings.floatingChips || (hideNsfw && (about as? Async.Data)?.value?.over18 == true)) {
                if (bannerHeader) {
                    BannerTitleBar(
                        collapsing, name, (about as? Async.Data)?.value, vm,
                        onSearch = { nav.push(Route.Search(subreddit = name)) }, onMenu = openMenu,
                        onJoined = { joined -> joinPill = if (joined) "Joined ${subredditName("r/$name")}" else "Left ${subredditName("r/$name")}" },
                        onTop = { scope.launch { listState.animateScrollToItem(0) } },
                    )
                } else if (settings.topBarMode == TopBarMode.FULL) {
                    // The Full bar, as on the tabs (#285): a round search bar that grows into
                    // the search page's field, its words with it.
                    FullSearchBar(
                        "Search in ${subredditName("r/$name")}",
                        onClick = { nav.push(Route.Search(subreddit = name)) },
                        pillModifier = Modifier.searchMorphSource(),
                        textModifier = Modifier.searchMorphSourceText(),
                        actions = { IconButton(onClick = openMenu) { Icon(Icons.Rounded.MoreHoriz, "More") } },
                    )
                } else BloomTopBar(
                    subredditName(name),
                    // Search, and the rest in the ⋯ menu: a row of five cropped the name (#112).
                    actions = {
                        IconButton(onClick = { nav.push(Route.Search(subreddit = name)) }, Modifier.searchMorphSource()) { Icon(SearchIcon, "Search") }
                        IconButton(onClick = openMenu) { Icon(Icons.Rounded.MoreHoriz, "More") }
                    },
                )
            }
        }
    }
}

/** The banner header's room under the bar's row: the banner, the icon over its foot, the name and members. */
internal val BANNER_EXTRA = 150.dp
internal const val BANNER = 136f // the banner's height under the status bar, dp
internal val ICON = 76.dp // the icon over the banner's foot (#268: bigger), 30dp in the bar
internal val NAME_GAP = 10.dp // the name under the banner's foot (#268: a little lower)
internal val ICON_OVER = 26.dp // how much of the icon is over the banner's foot: about a third (#277)
internal val JOIN = 40.dp // the + / ✓ button by the name (#277)
internal val BAR_ROW_TOP = 10.dp // the bar's row, under the status bar (CollapsingTitle's)

/**
 * A subreddit's header with Settings › Header height on Medium or Tall (#257), as a
 * messaging app's profile: the banner (or a band in the community's colour) behind the
 * bar's buttons, which sit in blurred circles (#268) to stay readable; the icon on the
 * left over the banner's foot, the name and members beside it. As the list scrolls, the
 * banner slides up with the name, so the name never runs over it (#268), and fades into
 * the bar's colour; the icon and name slide into the bar together.
 */
@Composable
private fun BannerTitleBar(
    state: CollapsingTitle, name: String, about: Subreddit?, vm: SubredditAboutViewModel,
    onSearch: () -> Unit, onMenu: () -> Unit, onJoined: (Boolean) -> Unit, onTop: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val sideBar = LocalSideBar.current != null
    // Without a banner or a colour of its own: the theme's soft accent, not a grey block.
    val band = about?.keyColor?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: cs.primaryContainer
    val icon = about?.iconUrl
    BannerHeaderBar(
        state,
        bannerUrl = about?.bannerUrl,
        band = band,
        name = subredditName("r/$name"),
        picture = { size ->
            // A tap opens the picture full screen (#279); a letter avatar has none.
            LetterAvatar(
                name, size, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = icon,
                modifier = if (icon != null) Modifier.opensPicture(icon, "r/$name") else Modifier,
            )
        },
        subtitle = about?.let { "${compactNumber(it.subscribers)} members" },
        onTop = onTop,
        leading = {
            if (sideBar) SideBarButton()
            else IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        },
        trailing = if (about == null) null else { enabled ->
            // Join as an icon by the name (#277): + to join, ✓ to leave; it never cuts the name.
            val override by vm.subOverride.collectAsStateWithLifecycle()
            val subscribed = override ?: about.userIsSubscriber ?: false
            val label = subredditName("r/$name")
            val press = rememberPressShape(JOIN / 2)
            FilledTonalIconToggleButton(
                checked = subscribed,
                onCheckedChange = { vm.toggleSub(about.name, subscribed, onJoined) },
                modifier = Modifier.size(JOIN).semantics { contentDescription = if (subscribed) "Leave $label" else "Join $label" },
                enabled = enabled,
                shape = press.shape,
                interactionSource = press.source,
            ) {
                AnimatedContent(
                    subscribed,
                    transitionSpec = { (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.5f) + fadeOut()) },
                    label = "join",
                ) { joined -> Icon(if (joined) Icons.Rounded.Check else Icons.Rounded.Add, null) }
            }
        },
    ) {
        // Search and ⋯ share one pill, spaced as on Posts (#282).
        // What the search page's field grows out of (#285).
        IconButton(onClick = onSearch, Modifier.searchMorphSource()) { Icon(SearchIcon, "Search") }
        IconButton(onClick = onMenu) { Icon(Icons.Rounded.MoreHoriz, "More") }
    }
}

/** A profile without a banner (#298): the open header's room for its big centred picture, name and karma. */
internal val CENTERED_EXTRA = 212.dp
private val BIG_PICTURE = 112.dp

/**
 * The banner header (a community's, #257, and a profile's, #293/#298): the banner (or [band])
 * behind the bar's buttons, which sit in blurred circles (#268) to stay readable; the
 * [picture] on the left over the banner's foot, the [name] and [subtitle] beside it. As the
 * list scrolls, the banner slides up with the name, so the name never runs over it (#268),
 * and fades into the bar's colour; the picture and name slide into the bar together.
 * [band] null: no banner and no band (a profile without one), the picture big and centred
 * with the name under it, both sliding into the bar the same way. [trailing] is the + / ✓
 * by the name (enabled while it shows); [onName] puts a ▾ after the name (your accounts).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun BannerHeaderBar(
    state: CollapsingTitle,
    bannerUrl: String?,
    band: Color?,
    name: String,
    picture: @Composable (Dp) -> Unit,
    subtitle: String?,
    leading: (@Composable () -> Unit)?,
    trailing: (@Composable (enabled: Boolean) -> Unit)?,
    onName: (() -> Unit)? = null,
    // A tap on the name once it's in the bar: back to the list's top (#431).
    onTop: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val p = state.progress
    val centered = band == null
    // The status bar's height even while a media viewer hides it: the header mustn't move
    // under the viewer, or a picture closing back into it lands in the wrong place (#318).
    val top = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    // A light banner gets dark icons, on it and in the status bar (#268); a picture's
    // lightness is known once it's loaded, the band's until then.
    var imageLight by remember(bannerUrl) { mutableStateOf<Boolean?>(null) }
    // Reddit's desktop banners are 4000 px wide and as little as 128 tall: filling this box
    // shows a sliver of one blown up several times (Reddit feedback, r/Howtomen). One that
    // would need more than 1.5× becomes a soft wash of its own colours, not a blurry zoom,
    // with the banner itself sharp across it at its own shape, as the website shows it (#294).
    var soft by remember(bannerUrl) { mutableStateOf(false) }
    val light = imageLight ?: ((band ?: cs.surface).luminance() > 0.5f)
    // The banner's icons until the banner has slid out from under the status bar (#298).
    val bannerLeaves = if (centered) 0.5f else BANNER / (BANNER + top.value)
    BannerStatusBar(light = light, shown = { state.progress < bannerLeaves })
    val onBanner = if (centered) cs.onSurface else androidx.compose.ui.graphics.lerp(if (light) Color.Black.copy(alpha = 0.87f) else Color.White, cs.onSurface, p)
    // Where the name and picture end up: after ← (or ☰), or at the start with neither.
    val barX = if (leading != null) 58.dp else 16.dp
    // The name's way from under the banner's foot (or the big picture) into the bar; the banner moves with it.
    val openNameTop = if (centered) bannerBarHeight(top) + BIG_PICTURE + 10.dp else top + BANNER.dp + NAME_GAP
    val nameTop = lerp(openNameTop, top + BAR_ROW_TOP + 10.dp, p)
    // All of it out past the screen's top once folded, sharp all the way: a fading banner
    // left a smear under the status bar (#298), a covered one a line (#268). It goes a little
    // faster than the name, so the name still never runs over it.
    val bannerShift = (top + BANNER.dp) * p
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val bannerPx = with(density) { (top + BANNER.dp).roundToPx() }
    // The status bar and the buttons' row: the part of the banner their colour follows.
    val barPx = with(density) { (top + BAR_ROW_TOP + 48.dp).toPx() }
    val request = rememberCoverRequest(if (centered) null else bannerUrl, feedDecodeWidth(), bannerPx)
    // The round buttons' places in the header, for the blurred banner behind them.
    var root by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val holes = remember { mutableStateMapOf<Int, Rect>() }
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(top + state.height).background(cs.surface).clipToBounds().onGloballyPositioned { root = it },
    ) {
        val width = maxWidth
        val boxW = with(density) { width.roundToPx() }
        if (band != null && p < 1f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(top + BANNER.dp)
                    .graphicsLayer { translationY = -bannerShift.toPx() }
                    .background(band),
            ) {
                if (request != null) {
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().then(if (soft) Modifier.blur(30.dp) else Modifier),
                        onSuccess = { s ->
                            soft = needsWash(s.result.image.width, s.result.image.height, boxW, bannerPx)
                            scope.launch { imageLight = isLight(s.result.image.toBitmap(), boxW, bannerPx, barPx / bannerPx) }
                        },
                    )
                    if (soft) {
                        // The same decoded picture, whole and sharp, under the status bar, down
                        // on the banner's foot: a strip of the wash under it read as a blurry
                        // seam between the banner and the page (#298).
                        AsyncImage(
                            model = request,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.BottomCenter,
                            modifier = Modifier.fillMaxSize().padding(top = top),
                        )
                    }
                }
            }
            // The banner again, blurred, only inside the buttons' circles (#268).
            if (request != null && holes.isNotEmpty()) {
                val shapes = holes.values.toList()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(top + BANNER.dp)
                        .drawWithContent {
                            // Each a circle or a pill: rounded by half its height.
                            val path = Path().apply { shapes.forEach { addRoundRect(RoundRect(it, CornerRadius(it.height / 2))) } }
                            clipPath(path) { this@drawWithContent.drawContent() }
                        }
                        .graphicsLayer { translationY = -bannerShift.toPx() },
                ) {
                    AsyncImage(
                        model = request,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().blur(16.dp),
                    )
                }
            }
        }
        // The picture and name, from over the banner's foot (or big and centred) into the bar after ←.
        // Big and centred, the picture is in the bar by 60% of the way, so the name coming up
        // from under it never runs over it (#298).
        val pp = if (centered) (p / 0.6f).coerceAtMost(1f) else p
        val openSize = if (centered) BIG_PICTURE else ICON
        val iconSize = lerp(openSize, 30.dp, pp)
        val iconX = lerp(if (centered) (width - BIG_PICTURE) / 2 else 16.dp, barX, pp)
        // About a third of it over the banner's foot (#277), the rest beside the name.
        val iconY = lerp(if (centered) bannerBarHeight(top) else top + BANNER.dp - ICON_OVER, top + BAR_ROW_TOP + 9.dp, pp)
        // The ring is a disc behind the icon, not a border over it: a border let the
        // picture's edge show around it (#268). None without a banner to set it off.
        val ring = if (centered) 0.dp else lerp(3.dp, 0.dp, pp)
        Box(
            Modifier
                .offset(iconX - ring, iconY - ring)
                .size(iconSize + ring * 2)
                .background(cs.surface, CircleShape)
                .padding(ring),
        ) {
            // Drawn at its open size and scaled: a picture asked for at each frame's size
            // reloaded as it moved, its plain colour showing until it came (#298).
            Box(
                Modifier
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .graphicsLayer {
                        val k = iconSize / openSize
                        scaleX = k
                        scaleY = k
                        transformOrigin = TransformOrigin(0f, 0f)
                    },
            ) { picture(openSize) }
        }
        // Centred under the big picture, it slides to the start; beside the picture over a banner.
        val nameStart = lerp(if (centered) 16.dp else 16.dp + ICON + 12.dp, barX + 40.dp, p)
        // Clear of the + / ✓ button open, of the bar's buttons once in the bar.
        val nameEnd = lerp(if (centered || trailing == null) 16.dp else 16.dp + JOIN + 8.dp, 104.dp, p)
        val fontSize = if (centered) (28f - 10f * p).sp else (26f - 8f * p).sp
        Box(
            Modifier.offset(y = nameTop).fillMaxWidth().padding(start = nameStart, end = nameEnd),
            contentAlignment = BiasAlignment(if (centered) -p else -1f, 0f),
        ) {
            if (onName == null) {
                Text(
                    name,
                    if (onTop != null && p > 0.9f) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Scroll to top", onClick = onTop) else Modifier,
                    fontSize = fontSize, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Switch or add account", onClick = onName),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, Modifier.weight(1f, fill = false), fontSize = fontSize, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = cs.onSurfaceVariant)
                }
            }
        }
        val fade = (1f - p * 2.5f).coerceAtLeast(0f)
        if (centered) {
            // Karma and + / ✓ on one line under the name, centred.
            Row(
                Modifier.offset(y = nameTop + 40.dp).fillMaxWidth().height(JOIN).graphicsLayer { alpha = fade },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                subtitle?.let { Text(it, color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium) }
                if (trailing != null) {
                    Spacer(Modifier.width(12.dp))
                    trailing(p < 0.4f)
                }
            }
        } else {
            if (trailing != null) {
                Box(Modifier.offset(width - 16.dp - JOIN, nameTop).graphicsLayer { alpha = fade }) { trailing(p < 0.4f) }
            }
            if (subtitle != null) {
                Text(
                    subtitle,
                    Modifier.offset(16.dp + ICON + 12.dp, nameTop + 36.dp).graphicsLayer { alpha = fade },
                    color = cs.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        // The bar's row, over the banner: blurred, lightly tinted circles keep the buttons readable on any picture.
        // Without a banner they're plain buttons, as on every other page (#307).
        CompositionLocalProvider(LocalContentColor provides onBanner) {
            Row(Modifier.padding(start = 4.dp, top = top + BAR_ROW_TOP, end = 4.dp).height(48.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val tint = if (centered) Color.Transparent
                else (if (light) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.25f)).let { it.copy(alpha = it.alpha * (1f - p)) }
                fun back(i: Int) = Modifier
                    .onGloballyPositioned { c -> root?.takeIf { it.isAttached }?.let { r -> holes[i] = r.localBoundingBoxOf(c) } }
                    .background(tint, CircleShape) // a circle, or a pill when wider
                leading?.let { Box(back(0)) { it() } }
                Spacer(Modifier.weight(1f))
                Row(back(1), content = actions)
            }
        }
    }
}

/**
 * Whether a [w]×[h] banner shows as a soft wash with the picture sharp across it (#294)
 * rather than filling its [boxW]×[boxH] box: only when filling would blow it up more than
 * 1.5× AND its shape is far from the box's. One near the box's shape fills it, status bar
 * and all, as a community's does (#305): fitted, it left the wash showing under the status bar.
 */
internal fun needsWash(w: Int, h: Int, boxW: Int, boxH: Int): Boolean {
    if (w <= 0 || h <= 0) return false
    val fill = maxOf(boxW.toFloat() / w, boxH.toFloat() / h)
    val fit = minOf(boxW.toFloat() / w, boxH.toFloat() / h)
    return boxH > h * 1.5f && fill / fit > 1.35f
}

/**
 * The status bar's icons dark over a light banner and light over a dark one while the
 * header is open (#268); the theme's again once it folds, and when the page goes.
 */
@Composable
internal fun BannerStatusBar(light: Boolean, shown: () -> Boolean) {
    val view = LocalView.current
    val controller = remember(view) {
        generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? Activity }
            ?.window?.let { WindowCompat.getInsetsController(it, view) }
    }
    // The theme's own icons (#291): from its colours, not read off the window, which may
    // still hold another banner page's (one leaving as this one comes, or one left behind
    // in another tab) and would then be "restored" white in light mode.
    val theme = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val open by remember { derivedStateOf(shown) }
    // Only while this page is the one showing: a page under another, or leaving, lets go.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed by lifecycle.currentStateFlow.collectAsState()
    // Its home tab showing, too: a tab left for another stays resumed (#328).
    val active = resumed.isAtLeast(Lifecycle.State.RESUMED) && LocalTabShown.current
    val owner = remember { Any() }
    LaunchedEffect(open, light, active, theme) {
        if (controller == null) return@LaunchedEffect
        if (active) {
            BannerBarOwner.current = owner
            controller.isAppearanceLightStatusBars = if (open) light else theme
        } else if (BannerBarOwner.current === owner) {
            BannerBarOwner.current = null
            controller.isAppearanceLightStatusBars = theme
        }
    }
    DisposableEffect(controller) {
        onDispose {
            // Another banner page may already own the bar: leave its icons alone.
            if (controller != null && BannerBarOwner.current === owner) {
                BannerBarOwner.current = null
                controller.isAppearanceLightStatusBars = theme
            }
        }
    }
}

/** The banner page whose header sets the status bar's icons now, if any (#291). */
private object BannerBarOwner {
    var current: Any? = null
}

/**
 * Whether a picture is light where the status bar and the buttons sit on it, from a sample
 * of its pixels (off the main thread: a hardware bitmap is copied to read them). The box is
 * filled by cropping (#291): only the part that shows counts, not the whole picture.
 */
internal suspend fun isLight(bitmap: Bitmap, boxW: Int, boxH: Int, topFraction: Float): Boolean = withContext(Dispatchers.Default) {
    val b = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
    val r = bannerSampleRect(b.width, b.height, boxW, boxH, topFraction)
    var sum = 0.0
    var n = 0
    for (yi in 0 until 6) for (xi in 0 until 12) {
        val x = (r.left + (xi + 0.5f) / 12f * r.width).toInt().coerceIn(0, b.width - 1)
        val y = (r.top + (yi + 0.5f) / 6f * r.height).toInt().coerceIn(0, b.height - 1)
        sum += ColorUtils.calculateLuminance(b.getPixel(x, y))
        n++
    }
    sum / n > 0.5
}

/**
 * With the banner header (#257): the description in a card, 3 lines then Show all. Join is
 * by the name in the header (#277), so without a description there's no card (#278).
 */
@Composable
private fun SubredditAbout(s: Subreddit) = AboutCard(s.description)

/** A banner header's description card (a community's, a user's #293): 3 lines then Show all; none without one. */
@Composable
internal fun AboutCard(description: String) {
    val cs = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    // Whether it runs past 3 lines, known from the last time this description was laid out:
    // changing the sort shows the posts in another list while they load, which builds the card
    // anew, and until its text measured itself again Show all was gone, jolting the chips (#456, #460).
    var long by remember(description) { mutableStateOf(AboutLong.known[description] == true) }
    if (description.isEmpty()) {
        Spacer(Modifier.height(4.dp))
        return
    }
    // The same text size and spacing collapsed and open (#277): RedditMarkdown's.
    val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 1.45.em)
    BloomCard(Modifier.padding(start = 10.dp, top = 4.dp, end = 10.dp, bottom = 4.dp).fillMaxWidth()) {
        // Show all / Show less grows and shrinks the card rather than jumping (#286).
        Column(Modifier.animateContentSize(tween(260, easing = FastOutSlowInEasing)).padding(start = 14.dp, top = 12.dp, end = 10.dp, bottom = 8.dp)) {
            // Reddit text, its links working, once it's all shown.
            if (open) RedditMarkdown(description, color = cs.onSurfaceVariant, fontSize = 15.sp)
            else Text(
                remember(description) { snippetMarkdown(description, cs.onSurfaceVariant) },
                color = cs.onSurfaceVariant,
                style = style,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = {
                    if (it.hasVisualOverflow) {
                        long = true
                        AboutLong.known[description] = true
                    }
                },
            )
            if (long) TextButton(onClick = { open = !open }, contentPadding = PaddingValues(horizontal = 0.dp)) {
                Text(if (open) "Show less" else "Show all")
            }
        }
    }
}

/** Descriptions found to run past [AboutCard]'s 3 lines, for this run of the app (#460). */
private object AboutLong {
    val known = HashMap<String, Boolean>()
}

/**
 * Private (403), banned (404) or quarantined (403): Reddit's reason, so the header says
 * why instead of vanishing. Join where you still can; Retry otherwise.
 */
@Composable
private fun SubredditError(name: String, error: Throwable, vm: SubredditAboutViewModel) {
    val cs = MaterialTheme.colorScheme
    val subscribed by vm.subOverride.collectAsStateWithLifecycle()
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        LetterAvatar(name, 52.dp, cs.secondaryContainer, cs.onSecondaryContainer)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(subredditName("r/$name"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(friendlyError(error), color = cs.onSurfaceVariant)
        }
        val on = subscribed
        if (on != null) {
            FilledTonalToggleButton(checked = on, onCheckedChange = { vm.toggleSub(name, on) }) { Text(if (on) "Joined" else "Join") }
        } else if ((error as? RedditApiException)?.reason == null) {
            TextButton(onClick = vm::retry) { Text("Retry") }
        }
    }
}

@Composable
private fun SubredditHeader(s: Subreddit, vm: SubredditAboutViewModel) {
    val cs = MaterialTheme.colorScheme
    val override by vm.subOverride.collectAsStateWithLifecycle()
    val subscribed = override ?: s.userIsSubscriber ?: false
    Column(Modifier.padding(start = 6.dp, top = 8.dp, end = 6.dp)) {
        if (s.bannerUrl != null) {
            val stripPx = with(LocalDensity.current) { 110.dp.roundToPx() }
            var soft by remember(s.bannerUrl) { mutableStateOf(false) } // as the banner header's
            val request = rememberCoverRequest(s.bannerUrl, feedDecodeWidth(), stripPx)
            Box(Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(20.dp))) {
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(if (soft) Modifier.blur(30.dp) else Modifier),
                    onSuccess = { r -> soft = stripPx > r.result.image.height * 1.5f },
                )
                // Sharp across the wash, at its own shape (#294).
                if (soft) AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            }
        }
        BloomCard(Modifier.padding(start = 4.dp, top = 10.dp, end = 4.dp, bottom = 4.dp).fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val nav = LocalNavigator.current
                    LetterAvatar(
                        s.name, 52.dp, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = s.iconUrl,
                        // A tap opens the picture full screen (#279).
                        modifier = s.iconUrl?.let { icon -> Modifier.opensPicture(icon, s.namePrefixed) } ?: Modifier,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(subredditName(s.namePrefixed), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("${compactNumber(s.subscribers)} members", color = cs.onSurfaceVariant)
                    }
                    // One toggle: its shape and fill change with the state, and it reads as on/off.
                    FilledTonalToggleButton(checked = subscribed, onCheckedChange = { vm.toggleSub(s.name, subscribed) }) {
                        Text(if (subscribed) "Joined" else "Join")
                    }
                }
                if (s.description.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    // Reddit text: its links open (#194).
                    RedditMarkdown(s.description, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private suspend fun showAbout(name: String, about: Subreddit?) {
    Overlays.show<Unit> { done ->
        val cs = MaterialTheme.colorScheme
        ModalBottomSheet(onDismissRequest = { done(null) }) {
            val session by app.session.state.collectAsStateWithLifecycle()
            val signedIn = (session as? SessionState.LoggedIn)?.session?.anonymous == false
            val rules by produceState<List<Pair<String, String>>?>(null) {
                value = runCatching { app.repository.getSubredditRules(name) }.getOrDefault(emptyList())
            }
            LazyColumn(Modifier.navigationBarsPadding().padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 24.dp)) {
                item {
                    Text(subredditName(name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    if (about != null && about.title.isNotEmpty()) {
                        Text(about.title, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (about != null) {
                        Text("${compactNumber(about.subscribers)} members", Modifier.padding(top = 4.dp), color = cs.onSurfaceVariant)
                    }
                    if (signedIn) YourFlair(name)
                    OwnSort(name)
                    if (about != null && about.description.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        RedditMarkdown(about.description)
                    }
                    Spacer(Modifier.height(18.dp))
                    SectionHeader("Rules")
                    Spacer(Modifier.height(4.dp))
                }
                val r = rules
                when {
                    r == null -> item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { Loading() }
                    }
                    r.isEmpty() -> item { Text("No rules listed.") }
                    else -> items(r.size) { i -> RuleTile(i, r[i].first, r[i].second, first = i == 0, last = i == r.lastIndex) }
                }
            }
        }
    }
}

/**
 * An expandable rule, a row of one connected group as Settings' (#398): round outer corners
 * only where the rules start and end, and a pressed row's inner corners round out.
 */
@Composable
private fun RuleTile(index: Int, title: String, description: String, first: Boolean, last: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier
            .padding(bottom = 2.dp)
            .groupRowClip(first, last)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { open = !open }
            .padding(horizontal = 16.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${index + 1}. $title", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
        }
        AnimatedVisibility(open) {
            if (description.isNotEmpty()) RedditMarkdown(description, Modifier.padding(bottom = 12.dp))
        }
    }
}

/** The sort r/[sub] opens with (#60), in place of Settings' default sort. Applies right away. */
@Composable
private fun OwnSort(sub: String) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val own = settings.subredditSorts[sub.lowercase()]
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Default sort: " + when {
                own == null -> "${settings.defaultSort.label} (from Settings)"
                own.sort.needsTime -> "${own.sort.label} · ${own.time.label}"
                else -> own.sort.label
            },
            Modifier.weight(1f),
            color = cs.onSurfaceVariant,
        )
        TextButton(onClick = {
            scope.launch {
                val pick = pickOption(
                    listOf(PickOption("", "Same as Settings (${settings.defaultSort.label})")) +
                        PostSort.entries.map { PickOption(it.path, it.label) },
                    own?.sort?.path ?: "",
                ) ?: return@launch
                val sort = PostSort.entries.find { it.path == pick }
                val time = if (sort?.needsTime == true) pickTopTime(own?.time ?: TopTime.DAY) ?: return@launch else TopTime.DAY
                app.settings.setSubredditSort(sub, sort?.let { SubredditSort(it, time) })
                app.feed.controller(sub).changeSort(sort ?: settings.defaultSort, time)
            }
        }) { Text("Change") }
    }
}

/**
 * Your user flair in r/[sub] (#31): what it is, and Change when the
 * community offers flair you can pick (No flair, a choice, or your own words
 * where a choice allows it).
 */
@Composable
private fun YourFlair(sub: String) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var version by remember { mutableStateOf(0) }
    val selector by produceState<Result<UserFlairSelector>?>(null, version) {
        value = runCatching { app.repository.getUserFlairSelector(sub) }
    }
    val s = selector?.getOrNull()
    Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        val current = s?.current
        if (current != null) {
            // Your flair as it shows beside your name: its colours and emoji (#405).
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text("Your flair: ", color = cs.onSurfaceVariant)
                com.bennybar.luli_for_reddit.feature.compose.FlairTemplateChip(current)
            }
        } else Text(
            when {
                selector == null -> "Your flair: …"
                s == null -> "Your flair: couldn't load"
                s.currentText != null -> "Your flair: ${s.currentText}"
                s.choices.isEmpty() -> "No user flair in this community"
                else -> "Your flair: none"
            },
            Modifier.weight(1f),
            color = cs.onSurfaceVariant,
        )
        if (s != null && s.choices.isNotEmpty()) {
            TextButton(onClick = {
                scope.launch {
                    if (pickUserFlair(sub, s)) version++
                }
            }) { Text("Change") }
        }
    }
}

private object NoFlair

/** Picks and sets your flair in [sub]; true if it changed. */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun pickUserFlair(sub: String, s: UserFlairSelector): Boolean {
    val picked = Overlays.show<Any> { done ->
        val cs = MaterialTheme.colorScheme
        // The menus' grouped rows with their press shapes, each choice drawn as the
        // flair itself, Reddit's colours and emoji (#405).
        ModalBottomSheet(onDismissRequest = { done(null) }) {
            Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 8.dp)) {
                Text(
                    "Your flair in r/$sub",
                    Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                MenuGroup {
                    item("No flair", selected = s.currentId == null && s.currentText == null, onClick = { done(NoFlair) })
                    for (c in s.choices) {
                        val drawn = c.text.isNotEmpty() || c.look.label != null
                        item(
                            title = c.look.label?.text ?: c.text.ifEmpty { "(write your own)" },
                            subtitle = if (c.editable) "You can change the text" else null,
                            selected = c.id == s.currentId,
                            onClick = { done(c) },
                            titleContent = if (drawn) ({ com.bennybar.luli_for_reddit.feature.compose.FlairTemplateChip(c.look) }) else null,
                        )
                    }
                }
            }
        }
    } ?: return false
    val choice = picked as? UserFlairChoice
    var text: String? = null
    if (choice != null && choice.editable) {
        val r = textDialog("Flair text", initial = if (choice.id == s.currentId) s.currentText ?: choice.text else choice.text) as? TextResult.Save
            ?: return false
        text = r.text.trim()
    }
    return try {
        app.repository.setUserFlair(sub, app.session.username, choice, text)
        app.navigatorOrNull?.showSnackbar(if (choice == null) "Flair removed" else "Flair set")
        true
    } catch (e: Exception) {
        app.navigatorOrNull?.showActionError("set your flair", e)
        false
    }
}

/**
 * The part of an [imgW]×[imgH] picture that shows at the top [topFraction] of a [boxW]×[boxH]
 * box it fills by cropping (centred, as ContentScale.Crop): what the status bar and the
 * buttons sit on (#291).
 */
internal fun bannerSampleRect(imgW: Int, imgH: Int, boxW: Int, boxH: Int, topFraction: Float): androidx.compose.ui.geometry.Rect {
    if (imgW <= 0 || imgH <= 0 || boxW <= 0 || boxH <= 0) return androidx.compose.ui.geometry.Rect(0f, 0f, imgW.toFloat(), imgH.toFloat())
    val scale = maxOf(boxW.toFloat() / imgW, boxH.toFloat() / imgH)
    val w = boxW / scale
    val h = boxH / scale
    val left = (imgW - w) / 2
    val top = (imgH - h) / 2
    return androidx.compose.ui.geometry.Rect(left, top, left + w, top + h * topFraction.coerceIn(0.05f, 1f))
}
