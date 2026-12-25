package com.bennybar.luli_for_reddit.feature.home

import com.bennybar.luli_for_reddit.ui.rememberPressShape
import com.bennybar.luli_for_reddit.ui.groupRowClip
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ButtonDefaults
import com.bennybar.luli_for_reddit.feature.feed.calmSegmentShape
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.ripple
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import com.bennybar.luli_for_reddit.ui.SearchIcon
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.feature.feed.HidingTopBar
import com.bennybar.luli_for_reddit.feature.feed.CollapsingTitleBar
import com.bennybar.luli_for_reddit.feature.feed.rememberCollapsingTitle
import com.bennybar.luli_for_reddit.feature.feed.rememberHidingBar
import com.bennybar.luli_for_reddit.feature.feed.rememberSizedRequest
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import com.bennybar.luli_for_reddit.settings.ExploreSection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.produceState
import com.bennybar.luli_for_reddit.feature.settings.confirmDialog
import androidx.compose.foundation.background
import com.bennybar.luli_for_reddit.ui.subredditName
import com.bennybar.luli_for_reddit.state.RecentSubreddit
import com.bennybar.luli_for_reddit.ui.ToggleIcon
import com.bennybar.luli_for_reddit.ui.PickOneMenu
import com.bennybar.luli_for_reddit.ui.ConnectedGap
import com.bennybar.luli_for_reddit.ui.RefreshBox
import com.bennybar.luli_for_reddit.ui.Loading
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.feature.feed.Async
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import com.bennybar.luli_for_reddit.feature.feed.Tile
import com.bennybar.luli_for_reddit.feature.feed.SectionHeader
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.nav.searchMorphSource
import com.bennybar.luli_for_reddit.nav.searchMorphSourceText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** The user's subscriptions (favourites first, then A–Z, from the repository). */
class SubscriptionsViewModel : ViewModel() {
    private val _subs = MutableStateFlow<Async<List<Subreddit>>>(Async.Loading)
    val subs: StateFlow<Async<List<Subreddit>>> = _subs
    private var job: Job? = null

    /** The account generation the list was loaded for (reload after a switch). */
    var loadedFor = app.feed.version.value

    init {
        load()
        // A join, leave or follow on another page (a community's, a profile's): the list again.
        viewModelScope.launch { changed.drop(1).collect { load() } }
    }

    companion object {
        /** Bumped after a join, leave or follow anywhere: Explore, the side bar and Home's favorites reload. */
        val changed = MutableStateFlow(0)
    }

    /** A star flipped: shown at once, before Reddit answers; the reload after puts the row in its place. */
    fun setFavorite(name: String, favorite: Boolean) {
        val list = (_subs.value as? Async.Data)?.value ?: return
        _subs.value = Async.Data(list.map { if (it.name == name) it.copy(userHasFavorited = favorite) else it })
    }

    fun load(force: Boolean = false): Job {
        job?.cancel()
        return viewModelScope.launch {
            if (_subs.value !is Async.Data) _subs.value = Async.Loading
            try {
                _subs.value = Async.Data(app.repository.getSubscribedSubreddits(force))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A loaded list stays: a reload after a join elsewhere failing blanked Explore and the side bar.
                if (_subs.value !is Async.Data) _subs.value = Async.Error(e)
            }
        }.also { job = it }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExploreTab(selected: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    // What the Search screen's field grows out of, as on Posts (#295). Only while this tab
    // is shown: a kept-alive hidden tab mustn't be the source.
    val searchSource = if (selected) Modifier.searchMorphSource() else Modifier
    val searchText = if (selected) Modifier.searchMorphSourceText() else Modifier
    val nav = LocalNavigator.current
    val vm = viewModel { SubscriptionsViewModel() }
    val subs by vm.subs.collectAsStateWithLifecycle()
    val visited by app.recentSubreddits.state.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val session by app.session.state.collectAsStateWithLifecycle()
    val anonymous = (session as? SessionState.LoggedIn)?.session?.anonymous == true
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // "Recommended for you" (#157): picked on the phone from what For You learned, then
    // each one's icon and members (/api/info is refused, 403); again whenever the
    // subscriptions reload (a Join takes one off).
    var joined by remember { mutableStateOf(emptySet<String>()) }
    val hideNsfw = app.contentFilters.state.collectAsStateWithLifecycle().value.hideNsfw
    val recommended by produceState(emptyList<Subreddit>(), subs, anonymous, hideNsfw) {
        val list = (subs as? Async.Data)?.value
        if (list == null || anonymous) {
            value = emptyList()
            return@produceState
        }
        // Up to 10, as a carousel (#161); each looked up once a session, so coming back to
        // Explore costs no requests.
        val names = app.forYou.recommendedCommunities(list.mapTo(HashSet()) { it.name.lowercase() }, limit = 10)
        val info = coroutineScope {
            names.map { n ->
                async { recommendedInfo[n] ?: runCatching { app.repository.getSubredditAbout(n) }.getOrNull()?.also { recommendedInfo[n] = it } }
            }.awaitAll()
        }
        value = info.filterNotNull().filter { it.userIsSubscriber != true && !(hideNsfw && it.over18) }
    }
    // "Popular communities": Reddit's list, loaded at most once a day; only while the
    // section is shown. Signed out too (without Join).
    val showPopularSubs = settings.exploreSections.any { it.section == ExploreSection.POPULAR_COMMUNITIES && it.shown }
    val popularSubs by produceState(emptyList<Subreddit>(), showPopularSubs) {
        value = if (showPopularSubs) app.repository.getPopularSubreddits() else emptyList()
    }
    val join: (Subreddit) -> Unit = { sub ->
        joined = joined + sub.name.lowercase()
        scope.launch {
            try {
                app.repository.setSubscribed(sub.name, true)
                vm.load(force = true)
            } catch (e: Exception) {
                joined = joined - sub.name.lowercase()
                nav.showActionError("join", e)
            }
        }
    }
    // The top bar floats over the list and follows the finger, and follows Settings ›
    // Appearance › Top bar like Home's (#162): Expandable, a title with search; Full, the
    // round search bar, with the title scrolling under it.
    val expandable = settings.topBarMode == TopBarMode.EXPANDABLE
    val bar = rememberHidingBar(listState)
    val sideBar = LocalSideBar.current != null
    var query by rememberSaveable { mutableStateOf("") }
    var recentAll by rememberSaveable { mutableStateOf(false) } // Recently visited: all of it, not the first few (#162)
    var favOnly by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf("default") } // default | name | subscribers
    var refreshing by remember { mutableStateOf(false) }

    // Re-tapping the Explore tab scrolls back to top.
    LaunchedEffect(listState) {
        app.feed.tabReselect(1).drop(1).collect {
            listState.animateScrollToItem(0)
            bar.slide(0f)
        }
    }
    // After an account switch: that account's subscriptions and custom feeds.
    val version by app.feed.version.collectAsStateWithLifecycle()
    LaunchedEffect(version) {
        if (vm.loadedFor != version) {
            vm.loadedFor = version
            vm.load(force = true)
        }
        // Custom feeds row (shared with the You tab).
        app.feed.loadMultireddits()
    }
    val multis by app.feed.multireddits.collectAsStateWithLifecycle()

    // The star toggle: favouriting reorders the list, so reload it after.
    fun toggleFavorite(s: Subreddit) {
        val next = !s.userHasFavorited
        vm.setFavorite(s.name, next)
        scope.launch {
            try {
                app.repository.setSubredditFavorite(s.name, next)
                vm.load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                vm.setFavorite(s.name, !next)
                nav.showActionError(if (next) "favorite" else "unfavorite", e)
            }
        }
    }

    // Expandable (#214): the big title that folds into the bar as the list scrolls.
    val collapsing = rememberCollapsingTitle { listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 }
    // It folds first, then the folded bar slides away as before (#226).
    Box(Modifier.fillMaxSize().clipToBounds().then(if (expandable) Modifier.nestedScroll(collapsing) else Modifier).nestedScroll(bar)) {
    val barHeight = with(LocalDensity.current) { bar.height.toDp() }
    RefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                try {
                    vm.load(force = true).join()
                } finally {
                    refreshing = false
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
        indicatorPadding = barHeight,
    ) {
        // Under the bar; with it away, under a softly faded status bar (#127).
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(top = barHeight, bottom = 130.dp)) {
            // The sections in Settings' order (#161). Popular & All and Custom feeds can go
            // anywhere; the filter sits above the first list of your communities.
            // Popular and All are sections of their own (#171): next to each other they're a
            // connected pair (#35), round outer corners and tight inner ones; apart, a button each.
            val shown = settings.exploreSections.filter { it.shown }.map { it.section }
            val popularAt = shown.indexOf(ExploreSection.POPULAR)
            val allAt = shown.indexOf(ExploreSection.ALL)
            // Next to each other in either order (#450): the pair, in the order picked.
            val paired = popularAt >= 0 && allAt >= 0 && kotlin.math.abs(popularAt - allAt) == 1
            val allFirst = allAt < popularAt
            fun LazyListScope.feeds(popular: Boolean, all: Boolean) {
                item(key = if (popular) "popular" else "all") {
                    Row(Modifier.padding(start = 12.dp, top = 12.dp, end = 12.dp)) {
                        val count = if (popular && all) 2 else 1
                        // Connected, their inner corners tightening when pressed as the vote buttons' (#404).
                        val firstPress = remember { MutableInteractionSource() }
                        val lastPress = remember { MutableInteractionSource() }
                        val first = calmSegmentShape(26.dp, if (count == 1) 26.dp else 8.dp, 26.dp, false, firstPress)
                        val last = calmSegmentShape(if (count == 1) 26.dp else 8.dp, 26.dp, 26.dp, false, lastPress)
                        @Composable
                        fun RowScope.PopularButton(shape: Shape, press: MutableInteractionSource) {
                            OutlinedButton(
                                onClick = { nav.openSubreddit("popular") },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 52.dp),
                                shape = shape,
                                interactionSource = press,
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Popular")
                            }
                        }
                        @Composable
                        fun RowScope.AllButton(shape: Shape, press: MutableInteractionSource) {
                            // With the Posts tab on r/all (Settings), this one opens the frontpage instead.
                            val postsAll = settings.postsTabAll
                            OutlinedButton(
                                onClick = { if (postsAll) nav.push(Route.Frontpage) else nav.openSubreddit("all") },
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 52.dp),
                                shape = shape,
                                interactionSource = press,
                            ) {
                                Icon(if (postsAll) com.bennybar.luli_for_reddit.ui.HomeFilledIcon else Icons.Rounded.Public, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (postsAll) "Frontpage" else "All")
                            }
                        }
                        when {
                            count == 1 && popular -> PopularButton(first, firstPress)
                            count == 1 -> AllButton(first, firstPress)
                            !allFirst -> {
                                PopularButton(first, firstPress)
                                Spacer(Modifier.width(ConnectedGap))
                                AllButton(last, lastPress)
                            }
                            else -> {
                                AllButton(first, firstPress)
                                Spacer(Modifier.width(ConnectedGap))
                                PopularButton(last, lastPress)
                            }
                        }
                    }
                }
            }
            fun LazyListScope.customFeeds() {
                // Custom feeds (multireddits), with "New feed" at the end (signed in).
                val multiList = (multis as? Async.Data)?.value.orEmpty()
                if (multiList.isNotEmpty() || !anonymous) {
                    item(key = "multis") {
                        Column(Modifier.inSection(first = true, last = true)) {
                            Row(Modifier.padding(start = 16.dp, top = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                SectionHeader("Custom feeds", Modifier.weight(1f))
                                if (!anonymous) TextButton(onClick = { nav.push(Route.CustomFeeds) }) { Text("See all") }
                            }
                            LazyRow(
                                Modifier.height(48.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                items(multiList, key = { it.path.ifEmpty { it.name } }) { m ->
                                    val press = rememberPressShape(16.dp)
                                    AssistChip(
                                        interactionSource = press.source,
                                        onClick = {
                                            val parts = m.path.split('/').filter { it.isNotEmpty() }
                                            val user = if (parts.size >= 4) parts[1] else currentUser()
                                            nav.push(Route.Multireddit(user, m.name))
                                        },
                                        label = { Text(m.displayName.ifEmpty { m.name }) },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.DynamicFeed, null, Modifier.size(18.dp), tint = cs.onSecondaryContainer)
                                        },
                                        shape = press.shape,
                                        border = null,
                                        colors = AssistChipDefaults.assistChipColors(containerColor = cs.surfaceContainerHigh),
                                    )
                                }
                                if (!anonymous) {
                                    item(key = "new_multi") {
                                        val press = rememberPressShape(16.dp)
                                        AssistChip(
                                            interactionSource = press.source,
                                            onClick = { scope.launch { createMulti(currentUser()) } },
                                            label = { Text("New feed") },
                                            leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = cs.onSecondaryContainer) },
                                            shape = press.shape,
                                            border = null,
                                            colors = AssistChipDefaults.assistChipColors(containerColor = cs.surfaceContainerHigh),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            fun LazyListScope.place(section: ExploreSection) {
                when (section) {
                    ExploreSection.POPULAR -> if (!paired) feeds(popular = true, all = false) else if (!allFirst) feeds(popular = true, all = true)
                    ExploreSection.ALL -> if (!paired) feeds(popular = false, all = true) else if (allFirst) feeds(popular = true, all = true)
                    ExploreSection.CUSTOM_FEEDS -> customFeeds()
                    // The ones you haven't joined, up to 10.
                    ExploreSection.POPULAR_COMMUNITIES -> {
                        val mine = (subs as? Async.Data)?.value?.mapTo(HashSet()) { it.name.lowercase() }.orEmpty() + joined
                        communityCarousel(
                            "popularSubs", "Popular communities",
                            popularSubs.filter { it.name.lowercase() !in mine && !(hideNsfw && it.over18) }.take(10),
                            { nav.openSubreddit(it.name) },
                            if (anonymous) null else join,
                        )
                    }
                    else -> {}
                }
            }
            val order = settings.exploreSections.filter { it.shown }.map { it.section }
            val filterAt = order.indexOfFirst { it.isCommunityList }.let { if (it < 0) order.size else it }
            order.take(filterAt).forEach { place(it) }
            // Full top bar: the title scrolls with the list, as Home's does.
            if (!expandable) item(key = "title") {
                Row(Modifier.padding(start = 16.dp, top = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Explore",
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    // The side bar always has Settings (#145).
                    if (LocalSideBar.current == null) SettingsButton()
                }
            }
            item(key = "filter") {
                // One connected group, as calm style's votes (#170): the field, whose filter
                // icon opens the sort (no second, look-alike button), and Favorites only
                // attached at its end, morphing as the vote buttons do.
                Row(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp).height(IntrinsicSize.Min)) {
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Filter your communities", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { SortMenu(sort) { sort = it } },
                        singleLine = true,
                        shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 6.dp, bottomEnd = 6.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = cs.surfaceContainerHigh,
                            unfocusedContainerColor = cs.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                    )
                    Spacer(Modifier.width(3.dp))
                    val interaction = remember { MutableInteractionSource() }
                    val bg by animateColorAsState(if (favOnly) cs.primary else cs.surfaceContainerHigh, label = "favBg")
                    val fg by animateColorAsState(if (favOnly) cs.onPrimary else cs.onSurfaceVariant, label = "favFg")
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .width(56.dp)
                            .clip(calmSegmentShape(6.dp, 28.dp, 28.dp, favOnly, interaction))
                            .background(bg)
                            .toggleable(favOnly, interaction, ripple(), role = Role.Switch) { favOnly = it },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(if (favOnly) Icons.Rounded.Star else Icons.Rounded.StarBorder, "Favorites only", tint = fg)
                    }
                }
            }
            when (val s = subs) {
                Async.Loading -> item(key = "loading") {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Loading() }
                }
                is Async.Error -> item(key = "error") {
                    if (anonymous) {
                        SignInPrompt(
                            "Sign in to see the communities you've joined. You can still search and open any subreddit.",
                        )
                    } else {
                        Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Couldn't load your communities.", textAlign = TextAlign.Center)
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { vm.load() }) { Text("Retry") }
                        }
                    }
                }
                is Async.Data -> subscriptionSections(
                    list = s.value,
                    sections = order.drop(filterAt),
                    place = { place(it) },
                    recommended = recommended.filter { it.name.lowercase() !in joined },
                    onJoin = join,
                    query = query,
                    favOnly = favOnly,
                    sort = sort,
                    // Settings can hide the section (and the side bar's).
                    visited = if (settings.showRecentlyVisited) visited else emptyList(),
                    // A followed user is a subscription to their profile, u_<name>.
                    onOpen = { if (it.name.startsWith("u_")) nav.openUser(it.name.removePrefix("u_")) else nav.openSubreddit(it.name) },
                    onStar = ::toggleFavorite,
                    // A favorite's picture: a long press offers to take it off Favorites.
                    onUnfavorite = { sub ->
                        scope.launch {
                            if (confirmDialog("Remove ${subredditName(sub.namePrefixed)} from Favorites?", "It stays in your communities.", "Remove")) toggleFavorite(sub)
                        }
                    },
                    recentAll = recentAll,
                    onRecentAll = { recentAll = !recentAll },
                    onClearRecent = { app.recentSubreddits.clear() },
                    onRemoveRecent = { sub ->
                        scope.launch {
                            val name = subredditName(sub.namePrefixed)
                            if (confirmDialog("Remove $name?", "It leaves Recently visited. Opening it again adds it back.", "Remove")) {
                                app.recentSubreddits.remove(sub.name)
                            }
                        }
                    },
                )
            }
            // Still loading (or failed): the sections placed after the lists show anyway.
            if (subs !is Async.Data) order.drop(filterAt).filter { !it.isCommunityList }.forEach { place(it) }
        }
    }
    if (expandable) {
        HidingTopBar(bar, Modifier.statusBarsPadding()) {
            CollapsingTitleBar(collapsing, "Explore", hasNavigation = sideBar, underStatusBar = false, navigation = { SideBarButton() }) {
                IconButton(onClick = { nav.push(Route.Search()) }, modifier = searchSource) { Icon(SearchIcon, "Search communities & posts") }
                // The side bar always has Settings (#145).
                if (!sideBar) SettingsButton()
            }
        }
    } else {
        HidingTopBar(bar, Modifier.statusBarsPadding()) {
            // Home's Full bar (#172): your picture opens its menu, less Browse media (a feed's).
            FullTopBar(currentUser(), searchSource, searchText) { showFloatingToolbar(nav, currentUser(), null, compact = true) }
        }
    }
    }
}

/**
 * One rounded container per section (#162), drawn by its items: the first rounds the
 * top (with the gap above it), the last the bottom.
 */
@Composable
private fun Modifier.inSection(first: Boolean, last: Boolean): Modifier {
    val r = 24.dp
    return padding(start = 12.dp, top = if (first) 12.dp else 0.dp, end = 12.dp)
        .fillMaxWidth()
        .clip(RoundedCornerShape(if (first) r else 0.dp, if (first) r else 0.dp, if (last) r else 0.dp, if (last) r else 0.dp))
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .padding(bottom = if (last) 8.dp else 0.dp)
}

/**
 * A row of a list in Explore (#170): a segment of its own, 2dp from the next, its outer
 * corners round only where the list starts or ends, as History's and Settings' rows.
 */
@Composable
private fun Modifier.segment(first: Boolean, last: Boolean): Modifier =
    padding(start = 12.dp, end = 12.dp, bottom = if (last) 0.dp else 2.dp)
        .fillMaxWidth()
        .groupRowClip(first, last)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)

private fun currentUser(): String = app.session.username

/** Recommended communities' details, looked up once a session (#161). */
private val recommendedInfo = java.util.concurrent.ConcurrentHashMap<String, Subreddit>()

private fun LazyListScope.subscriptionSections(
    list: List<Subreddit>,
    sections: List<ExploreSection>,
    place: LazyListScope.(ExploreSection) -> Unit,
    recommended: List<Subreddit>,
    onJoin: (Subreddit) -> Unit,
    query: String,
    favOnly: Boolean,
    sort: String,
    visited: List<RecentSubreddit>,
    onOpen: (Subreddit) -> Unit,
    onStar: (Subreddit) -> Unit,
    onUnfavorite: (Subreddit) -> Unit,
    recentAll: Boolean,
    onRecentAll: () -> Unit,
    onClearRecent: () -> Unit,
    onRemoveRecent: (Subreddit) -> Unit,
) {
    val q = query.trim().lowercase()
    val active = q.isNotEmpty() || favOnly || sort != "default"
    // Each list sits under its header, a segment per row (#170), as History's days.
    fun header(key: String, title: String) = item(key = "h_$key") {
        SectionHeader(title, Modifier.padding(start = 28.dp, top = 20.dp, end = 16.dp, bottom = 8.dp))
    }
    fun rows(section: String, subs: List<Subreddit>) =
        itemsIndexed(subs, key = { _, it -> "${section}_${it.name}" }, contentType = { _, _ -> "sub" }) { i, sub ->
            Box(Modifier.segment(first = i == 0, last = i == subs.lastIndex)) { SubredditRow(sub, onOpen, onStar) }
        }
    fun note(key: String, text: String) = item(key = key) {
        Box(Modifier.segment(first = true, last = true).padding(24.dp), contentAlignment = Alignment.Center) { Text(text) }
    }

    if (active) {
        // The results under their own headers (#170), as History's days: your favorites,
        // then (while typing) Recently visited ones, then the rest of your subscriptions.
        // Each community once, where it's listed first.
        fun sorted(l: List<Subreddit>) = when (sort) {
            "name" -> l.sortedBy { it.name.lowercase() }
            "subscribers" -> l.sortedByDescending { it.subscribers }
            else -> l
        }
        val working = list.filter { (q.isEmpty() || it.name.lowercase().contains(q)) && (!favOnly || it.userHasFavorited) }
        val favs = sorted(working.filter { it.userHasFavorited })
        val favNames = favs.mapTo(HashSet()) { it.name.lowercase() }
        val byName = list.associateBy { it.name.lowercase() }
        val recent = if (q.isEmpty() || favOnly) emptyList() else sorted(
            visited.filter { it.name.lowercase().contains(q) && it.name.lowercase() !in favNames }
                .map { byName[it.name.lowercase()] ?: it.asSubreddit() },
        )
        val recentNames = recent.mapTo(HashSet()) { it.name.lowercase() }
        val rest = sorted(working.filter { it.name.lowercase() !in favNames && it.name.lowercase() !in recentNames })
        if (favs.isEmpty() && recent.isEmpty() && rest.isEmpty()) {
            header("count", "No matches")
            note("nomatch", "Nothing you've joined or visited lately has that name")
            return
        }
        if (favs.isNotEmpty()) {
            header("favs", "Favorites")
            rows("favs", favs)
        }
        if (recent.isNotEmpty()) {
            header("recent", "Recently visited")
            itemsIndexed(recent, key = { _, it -> "recent_${it.name}" }, contentType = { _, _ -> "sub" }) { i, sub ->
                Box(Modifier.segment(first = i == 0, last = i == recent.lastIndex)) {
                    SubredditRow(sub, onOpen, if (sub.name.lowercase() in byName) onStar else null)
                }
            }
        }
        if (rest.isNotEmpty()) {
            header("subs", "Subscriptions")
            rows("all", rest)
        }
        return
    }

    // Default view: the sections in Settings' order (#161), then the rest.
    val byName = list.associateBy { it.name.lowercase() }
    val recent = visited.map { byName[it.name.lowercase()] ?: it.asSubreddit() }
    val visits = visited.associate { it.name.lowercase() to it.visits }
    // A hidden Favorites or Following leaves its communities in the rest, so none goes missing.
    val showFavs = ExploreSection.FAVORITES in sections
    val showFollowing = ExploreSection.FOLLOWING in sections
    val favs = if (showFavs) list.filter { it.userHasFavorited } else emptyList()
    // The users you follow (their profiles, u_<name>) get their own section.
    val (following, rest) = list.filter { !(showFavs && it.userHasFavorited) }.partition { showFollowing && it.name.startsWith("u_") }
    for (section in sections) when (section) {
        ExploreSection.RECENTLY_VISITED -> if (recent.isNotEmpty()) {
            // The first few, and Show all (#162); short lists show whole.
            val folds = recent.size > 4
            val shown = if (folds && !recentAll) recent.take(3) else recent
            // "Clear" empties just this list; post history stays (History has its own clear).
            item(key = "h_recent") {
                Row(Modifier.padding(start = 28.dp, top = 8.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("Recently visited", Modifier.weight(1f))
                    TextButton(onClick = onClearRecent) { Text("Clear") }
                }
            }
            // No star on ones you aren't subscribed to. Long-press: remove just this one (#123).
            // Show all / Show less: the rows fade in and out and the rest moves, not a jump (#244).
            itemsIndexed(shown, key = { _, it -> "recent_${it.name}" }, contentType = { _, _ -> "sub" }) { i, sub ->
                Box(Modifier.animateItem().segment(first = i == 0, last = !folds && i == shown.lastIndex)) {
                    SubredditRow(sub, onOpen, if (sub.name.lowercase() in byName) onStar else null, visits = visits[sub.name.lowercase()]) { onRemoveRecent(sub) }
                }
            }
            if (folds) item(key = "recent_more") {
                Box(Modifier.animateItem().segment(first = false, last = true).padding(horizontal = 8.dp)) {
                    TextButton(onClick = onRecentAll, Modifier.fillMaxWidth()) { Text(if (recentAll) "Show less" else "Show all ${recent.size}") }
                }
            }
        }
        // Communities you engage with in For You but haven't joined (#157), as a carousel (#161)
        // of cards with their banners (#162).
        ExploreSection.RECOMMENDED -> communityCarousel("recommended", "Recommended for you", recommended, onOpen, onJoin)
        // Your favorites as a row of their pictures (#162); a long press offers to unfavorite.
        ExploreSection.FAVORITES -> if (favs.isNotEmpty()) {
            item(key = "favs", contentType = "favorites") {
                Column(Modifier.inSection(first = true, last = true)) {
                    SectionHeader("Favorites", Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 6.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(favs, key = { it.name }) { sub -> FavoriteBubble(sub, onOpen, onUnfavorite) }
                    }
                }
            }
        }
        ExploreSection.FOLLOWING -> if (following.isNotEmpty()) {
            header("following", "Following")
            rows("following", following)
        }
        else -> place(section)
    }
    if (rest.isEmpty() && favs.isEmpty() && following.isEmpty()) {
        header("subs", "Subscriptions")
        note("none", "You have no subscriptions yet")
    } else if (rest.isNotEmpty()) {
        header("subs", if (favs.isEmpty() && following.isEmpty()) "Subscriptions" else "Communities")
        rows("rest", rest)
    }
}

/** A section of community cards in a sideways row (Recommended for you, Popular communities); none when empty. */
private fun LazyListScope.communityCarousel(key: String, title: String, subs: List<Subreddit>, onOpen: (Subreddit) -> Unit, onJoin: ((Subreddit) -> Unit)?) {
    if (subs.isEmpty()) return
    item(key = key, contentType = "carousel") {
        Column(Modifier.inSection(first = true, last = true)) {
            SectionHeader(title, Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 10.dp))
            // Moves as the post galleries do (#170): the cards narrow as they reach the edge.
            // A carousel needs its height: the card's, at the text size in use.
            val type = MaterialTheme.typography
            val text = with(LocalDensity.current) { type.titleSmall.lineHeight.toDp() + type.bodySmall.lineHeight.toDp() }
            val state = rememberCarouselState { subs.size }
            HorizontalMultiBrowseCarousel(
                state = state,
                preferredItemWidth = 156.dp,
                itemSpacing = 8.dp,
                contentPadding = PaddingValues(horizontal = 12.dp),
                flingBehavior = CarouselDefaults.multiBrowseFlingBehavior(state),
                modifier = Modifier.fillMaxWidth().height(26.dp + 60.dp + 8.dp + text + 12.dp + if (onJoin != null) 50.dp else 0.dp),
            ) { i ->
                // A narrow card at the edge shows its name and Join cut off, as its picture is:
                // a peek at what's next (#478).
                CommunityCard(subs[i], onOpen, onJoin, Modifier.fillMaxSize().maskClip(RoundedCornerShape(20.dp)))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * A community card (#161): the community's banner (#162; a tint when it has none) with
 * its picture over it, its name and members, and Join (not when signed out).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CommunityCard(sub: Subreddit, onOpen: (Subreddit) -> Unit, onJoin: ((Subreddit) -> Unit)?, modifier: Modifier) {
    val cs = MaterialTheme.colorScheme
    val card = cs.surfaceContainerHigh
    Box(modifier.background(card).clickable { onOpen(sub) }) {
        Box(Modifier.fillMaxWidth().height(56.dp).background(cs.secondaryContainer)) {
            val px = with(LocalDensity.current) { 156.dp.roundToPx() }
            sub.bannerUrl?.let { AsyncImage(rememberSizedRequest(it, px), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        }
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, top = 26.dp, end = 12.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LetterAvatar(
                sub.name, 60.dp, cs.secondaryContainer, cs.onSecondaryContainer,
                // A ring of the card's colour lifts it off the banner.
                Modifier.border(3.dp, card, CircleShape),
                imageUrl = sub.iconUrl,
            )
            Spacer(Modifier.height(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(subredditName(sub.namePrefixed), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${compactNumber(sub.subscribers)} members", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (onJoin != null) {
                    Spacer(Modifier.height(10.dp))
                    // M3 Expressive's button shapes: it squares off a little while pressed (#361).
                    FilledTonalButton(onClick = { onJoin(sub) }, modifier = Modifier.height(40.dp), shapes = ButtonDefaults.shapes()) { Text("Join") }
                }
            }
        }
    }
}

/** A favorite in the Favorites row (#162): its picture and name; tap opens, long press offers to unfavorite. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteBubble(sub: Subreddit, onOpen: (Subreddit) -> Unit, onUnfavorite: (Subreddit) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = { onOpen(sub) }, onLongClick = { onUnfavorite(sub) })
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LetterAvatar(sub.name.removePrefix("u_"), 56.dp, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = sub.iconUrl)
        Spacer(Modifier.height(6.dp))
        Text(sub.name.removePrefix("u_"), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SortMenu(sort: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        // Tinted while a sort other than the default is on.
        IconButton(onClick = { open = true }) {
            Icon(Icons.Rounded.FilterList, "Sort", tint = if (sort == "default") LocalContentColor.current else MaterialTheme.colorScheme.primary)
        }
        PickOneMenu(open, { open = false }, listOf("default" to "Default", "name" to "Name A–Z", "subscribers" to "Most subscribers"), sort, onPick)
    }
}

@Composable
internal fun SubredditRow(s: Subreddit, onOpen: (Subreddit) -> Unit, onStar: ((Subreddit) -> Unit)? = null, visits: Int? = null, onLongClick: (() -> Unit)? = null) {
    val cs = MaterialTheme.colorScheme
    Tile(
        title = { Text(subredditName(s.namePrefixed)) },
        subtitle = {
            val members = "${compactNumber(s.subscribers)} ${if (s.name.startsWith("u_")) "followers" else "members"}"
            // Recently visited: how often you opened it (#92).
            Text(if (visits == null) members else "$members · $visits ${if (visits == 1) "visit" else "visits"}")
        },
        leading = {
            LetterAvatar(s.name, 40.dp, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = s.iconUrl)
        },
        trailing = onStar?.let {
            {
                ToggleIcon(s.userHasFavorited, { _ -> it(s) }, Icons.Rounded.Star, Icons.Rounded.StarBorder, "Favorite")
            }
        },
        onClick = { onOpen(s) },
        onLongClick = onLongClick,
    )
}
