package com.bennybar.luli_for_reddit.feature.feed

import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.app
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import androidx.compose.material.icons.outlined.Settings

/** A custom feed (multireddit): its posts, with a shortcut to manage it. */
@Composable
fun MultiredditScreen(username: String, name: String) {
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val listState = rememberFeedListState()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val feedKey = "m::$username::$name"
    // A renamed feed keeps the old name in its address: its title comes from your list (#527).
    LaunchedEffect(Unit) { app.feed.loadMultireddits() }
    val mine = (app.feed.multireddits.collectAsStateWithLifecycle().value as? Async.Data)?.value
    val title = mine?.firstOrNull { it.name == name && it.owner().equals(username, ignoreCase = true) }?.displayName?.ifEmpty { null } ?: name
    val fab = rememberFabScroll()
    var refreshRequests by remember { mutableIntStateOf(0) } // the Refresh floating button
    var hideReadRequests by remember { mutableIntStateOf(0) } // the Hide read posts floating button
    // The top bar hides and comes back as on Home (#112).
    val bar = rememberHidingBar(listState)
    // Reloading (a sort change, too) starts a new list from the top: the bar comes back with it.
    val loaded = rememberFeedController(feedKey).ui.collectAsStateWithLifecycle().value is FeedUi.Data
    LaunchedEffect(loaded) { if (!loaded) bar.slide(0f) }
    // Home's floating button, as a feed like it (#493).
    Scaffold(
        floatingActionButton = {
            FeedFab(
                settings.homeFab,
                fab.expanded,
                settings.fabHideOnScroll,
                onNewPost = { nav.push(Route.Submit()) },
                onSearch = { nav.push(Route.Search()) },
                onTop = { scope.launch { listState.animateScrollToItem(0) } },
                onRefresh = { refreshRequests++ },
                onHideRead = { hideReadRequests++ },
                onBrowseMedia = { openMediaBrowser(nav, feedKey, listState) },
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { _ ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).clipToBounds().nestedScroll(bar).nestedScroll(fab)) {
            PostListView(
                feedKey = feedKey,
                topPadding = with(LocalDensity.current) { bar.height.toDp() },
                listState = listState,
                refreshRequests = refreshRequests,
                hideReadRequests = hideReadRequests,
                header = {
                    Text(
                        title,
                        Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                },
                floatingChipsY = if (!settings.floatingChips) null else bar::chipsY,
                onFloatingChipsHeight = { bar.chipsHeight = it },
            )
            HidingTopBar(bar, fade = !settings.floatingChips) {
                BloomTopBar(
                    title,
                    // Manage (or Copy), and the rest in the ⋯ menu, so the feed's name has room (#112).
                    actions = {
                        val mine = username.equals(app.session.username, ignoreCase = true)
                        if (mine) {
                            IconButton(onClick = { nav.push(Route.ManageMultireddit(username, name)) }) {
                                Icon(Icons.Rounded.Tune, "Manage")
                            }
                        } else if (!app.session.username.isEmpty()) {
                            // Someone's public feed: make your own copy of it (Reddit's "Copy custom feed").
                            IconButton(onClick = {
                                scope.launch {
                                    val e = editFeedDialog("Copy to your feeds", "Copy", name.replace('_', ' '), "", "private") ?: return@launch
                                    try {
                                        app.repository.copyMultireddit("/user/$username/m/$name", app.session.username, e.displayName)
                                        app.feed.loadMultireddits(force = true)
                                        nav.showSnackbar("Copied to your custom feeds")
                                    } catch (ex: Exception) {
                                        nav.showActionError("copy the feed", ex)
                                    }
                                }
                            }) { Icon(Icons.Rounded.ContentCopy, "Copy to your feeds") }
                        }
                        IconButton(onClick = {
                            showBarMenu(
                                listOf(
                                    MenuAction(Icons.Outlined.VideoLibrary, "Browse media") { openMediaBrowser(nav, feedKey, listState) },
                                    MenuAction(Icons.Outlined.Share, "Share link", half = true) { nav.share("https://www.reddit.com/user/$username/m/$name/") },
                                    MenuAction(Icons.Outlined.Settings, "Settings", half = true) { nav.push(Route.Settings) },
                                ),
                                quickSwitches = true,
                            )
                        }) { Icon(Icons.Rounded.MoreHoriz, "More") }
                    },
                )
            }
        }
    }
}
