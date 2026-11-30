package com.bennybar.luli_for_reddit.feature.home

import androidx.compose.foundation.layout.statusBarsPadding
import com.bennybar.luli_for_reddit.feature.feed.BannerBar
import com.bennybar.luli_for_reddit.settings.HeaderHeight
import com.bennybar.luli_for_reddit.feature.feed.rememberCollapsingTitle
import com.bennybar.luli_for_reddit.feature.feed.CollapsingTitleBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material.icons.rounded.MailOutline
import com.bennybar.luli_for_reddit.feature.feed.MenuGroup
import com.bennybar.luli_for_reddit.feature.feed.MenuLabel
import com.bennybar.luli_for_reddit.settings.SideBarItem

import com.bennybar.luli_for_reddit.feature.feed.UserProfileBody
import androidx.compose.material.icons.rounded.EditNote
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.feature.feed.BloomCard
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import com.bennybar.luli_for_reddit.feature.feed.Tile
import com.bennybar.luli_for_reddit.feature.feed.MenuAction
import com.bennybar.luli_for_reddit.feature.feed.showBarMenu
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.outlined.Settings
import com.bennybar.luli_for_reddit.feature.feed.SectionHeader
import com.bennybar.luli_for_reddit.feature.feed.TapGuard
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.nav.searchMorphSource
import com.bennybar.luli_for_reddit.nav.searchMorphSourceText
import com.bennybar.luli_for_reddit.ui.SearchIcon
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.ui.Overlays
import kotlinx.coroutines.launch

/**
 * The Profile tab: your profile (Posts, Comments, Saved, Upvoted) under a
 * bar with the account switcher and Settings, and a "Your stuff" row for
 * what's kept on this device. Browsing without an account: sign in, plus
 * your stuff.
 */
@Composable
internal fun ProfileTab(selected: Boolean = true) {
    val nav = LocalNavigator.current
    // What the Search screen's field grows out of, as on Posts (#295); only while shown.
    val searchSource = if (selected) Modifier.searchMorphSource() else Modifier
    val searchText = if (selected) Modifier.searchMorphSourceText() else Modifier
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val session by app.session.state.collectAsStateWithLifecycle()
    val s = (session as? SessionState.LoggedIn)?.session
    val username = s?.username ?: ""
    val anonymous = s?.anonymous ?: false

    // Expandable: the big "Profile" title, as the other tabs' (#247). It folds first as a list
    // scrolls; it opens again once the profile header is all back (a list's top).
    val profileHeader = remember { mutableFloatStateOf(0f) }
    val signedOutList = rememberLazyListState()
    val collapsing = rememberCollapsingTitle {
        if (anonymous || username.isEmpty()) signedOutList.firstVisibleItemIndex == 0 && signedOutList.firstVisibleItemScrollOffset == 0
        else profileHeader.floatValue == 0f
    }
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val expandable = settings.topBarMode != TopBarMode.FULL
    val signedOut = anonymous || username.isEmpty()
    // Settings › Inbox in Profile: the envelope shows Inbox right here in place of your
    // profile (no page on top), its person icon brings the profile back; so does
    // re-tapping the Profile tab or Home's "Your profile". Each keeps its state meanwhile.
    var showInbox by rememberSaveable { mutableStateOf(false) }
    val panes = rememberSaveableStateHolder()
    val profileReselect by app.feed.tabReselect(3).collectAsStateWithLifecycle()
    val initialReselect = remember { profileReselect }
    LaunchedEffect(profileReselect) { if (profileReselect != initialReselect) showInbox = false }
    if (showInbox && settings.inboxInProfile && !signedOut) {
        panes.SaveableStateProvider("inbox") {
            com.bennybar.luli_for_reddit.feature.inbox.InboxScreen(reselect = 0, selected = selected, onShowProfile = { showInbox = false })
        }
        return
    }
    val openInbox = { showInbox = true }
    // Expandable, Medium or Tall: your profile with the community page's header (#293), your
    // banner under the status bar and your name in place of the "Profile" title.
    val bannerHeader = !signedOut && expandable && settings.headerHeight != HeaderHeight.FOLDED
    panes.SaveableStateProvider("profile") {
    Column(
        Modifier.fillMaxSize()
            .then(if (bannerHeader) Modifier else Modifier.statusBarsPadding())
            .then(if (expandable && !bannerHeader) Modifier.nestedScroll(collapsing) else Modifier),
    ) {
        val sideBar = LocalSideBar.current != null
        if (bannerHeader) {
            // The bar's buttons are drawn over the banner by the profile below.
        } else if (settings.topBarMode == TopBarMode.FULL) {
            // As Posts and Explore (#214): the round search bar, here for your own posts
            // (Reddit's search finds posts by author, not comments), then the ⋯ menu.
            TabSearchBar(
                if (signedOut) "Search Reddit" else "Search your posts",
                onSearch = { nav.push(if (signedOut) Route.Search() else Route.Search(query = "author:$username")) },
                searchModifier = searchSource,
                textModifier = searchText,
            ) {
                // The side bar always has Settings (#138).
                if (signedOut) {
                    if (!sideBar) SettingsButton()
                } else {
                    if (settings.inboxInProfile) InboxButton(openInbox)
                    YourStuffMenu()
                }
            }
        } else CollapsingTitleBar(
            collapsing, "Profile", hasNavigation = sideBar, underStatusBar = false,
            navigation = { SideBarButton() },
        ) {
            if (!signedOut && settings.inboxInProfile) InboxButton(openInbox)
            // As the other tabs' (#228): your own posts, or Reddit signed out.
            IconButton(onClick = { nav.push(if (signedOut) Route.Search() else Route.Search(query = "author:$username")) }, modifier = searchSource) {
                Icon(SearchIcon, if (signedOut) "Search Reddit" else "Search your posts")
            }
            if (signedOut) {
                // The side bar always has Settings (#138).
                if (LocalSideBar.current == null) SettingsButton()
            } else {
                YourStuffMenu()
            }
        }
        if (anonymous || username.isEmpty()) {
            LazyColumn(Modifier.fillMaxSize(), state = signedOutList, contentPadding = PaddingValues(bottom = 130.dp)) {
                item(key = "signin") {
                    SignInPrompt(
                        "You're browsing without an account. Sign in to vote, comment, save, see your inbox and get your own frontpage.",
                    )
                }
                item(key = "yours_header") { SectionHeader("Your stuff", Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp)) }
                item(key = "history") {
                    NavTile(Icons.Rounded.History, "History", "Recently viewed (stored on this device)") { nav.push(Route.History) }
                }
                item(key = "offline") {
                    NavTile(Icons.Rounded.OfflinePin, "Read later", "Threads saved for offline reading") { nav.push(Route.Offline) }
                }
                item(key = "summaries") {
                    NavTile(Icons.Rounded.AutoAwesome, "Summaries", "Posts you summarized with AI, and their summaries") { nav.push(Route.Summaries) }
                }
            }
        } else {
            // A drag from the start edge opens the side bar, following the finger, not the next list (#158).
            SideBarEdge(Modifier.weight(1f)) {
                UserProfileBody(
                    username, Modifier.fillMaxSize(), app.feed.tabReselect(3),
                    onSwitchAccount = { scope.launch { showAccountSheet(username, context) } },
                    headerOffsetState = profileHeader,
                    bannerBar = if (!bannerHeader) null else BannerBar(
                        leading = if (sideBar) ({ SideBarButton() }) else null,
                        actions = {
                            if (settings.inboxInProfile) InboxButton(openInbox)
                            IconButton(onClick = { nav.push(Route.Search(query = "author:$username")) }, modifier = searchSource) {
                                Icon(SearchIcon, "Search your posts")
                            }
                            YourStuffMenu()
                        },
                    ),
                )
            }
        }
    }
    }
}

/** Settings › Inbox in Profile: the envelope showing Inbox in the tab, with its unread count. */
@Composable
private fun InboxButton(onClick: () -> Unit) {
    val unread by app.inbox.unreadCount.collectAsStateWithLifecycle()
    IconButton(onClick = onClick) {
        BadgedBox(badge = { if (unread > 0) Badge { Text(if (unread > 99) "99+" else "$unread") } }) {
            Icon(Icons.Rounded.MailOutline, "Inbox")
        }
    }
}

/**
 * The ⋯ menu (#144): History, Read later, Drafts, Summaries and saved search, and
 * Settings. With the side bar on, the ones it already shows are left out (#139);
 * it always has Settings (#138).
 */
@Composable
private fun YourStuffMenu() {
    val nav = LocalNavigator.current
    val changes by app.drafts.changes.collectAsStateWithLifecycle()
    val drafts = remember(changes) { app.drafts.list().size }
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val sideBar = LocalSideBar.current != null
    val inSideBar = if (!sideBar) emptySet() else settings.sideBarItems.filter { it.shown }.map { it.item }.toSet()
    val actions = listOfNotNull(
        MenuAction(Icons.Rounded.Newspaper, "Digest", half = true) { nav.push(Route.Digest) }.takeIf { settings.digestEnabled && settings.digestPlace != 1 && !sideBar },
        MenuAction(Icons.Rounded.History, "History", half = true) { nav.push(Route.History) }.takeIf { SideBarItem.HISTORY !in inSideBar },
        MenuAction(Icons.Rounded.OfflinePin, "Read later", half = true) { nav.push(Route.Offline) }.takeIf { SideBarItem.OFFLINE !in inSideBar },
        MenuAction(Icons.Rounded.EditNote, if (drafts == 0) "Drafts" else "Drafts · $drafts", half = true) { nav.push(Route.Drafts) }.takeIf { SideBarItem.DRAFTS !in inSideBar },
        MenuAction(Icons.Rounded.AutoAwesome, "Summaries", half = true) { nav.push(Route.Summaries) },
        MenuAction(Icons.Outlined.BookmarkBorder, "Search saved", half = true) { nav.push(Route.Saved) }.takeIf { SideBarItem.SAVED !in inSideBar },
        MenuAction(Icons.Outlined.Settings, "Settings", half = true) { nav.push(Route.Settings) }.takeIf { !sideBar },
    )
    IconButton(onClick = { showBarMenu(actions) }) { Icon(Icons.Rounded.MoreHoriz, "More") }
}

@Composable
private fun NavTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Tile(
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        leading = { Icon(icon, null) },
        onClick = onClick,
    )
}

/** Asks for a name and creates a custom feed (holding [subreddits]); true if it was created. */
internal suspend fun createMulti(username: String, subreddits: List<String> = emptyList()): Boolean {
    val name = Overlays.show<String> { done ->
        var text by remember { mutableStateOf("") }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        AlertDialog(
            onDismissRequest = { done(null) },
            title = { Text("New custom feed") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Feed name") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardActions = KeyboardActions(onDone = { done(text.trim()) }),
                    modifier = Modifier.focusRequester(focus),
                )
            },
            dismissButton = { TextButton(onClick = { done(null) }) { Text("Cancel") } },
            confirmButton = { Button(onClick = { done(text.trim()) }) { Text("Create") } },
        )
    }
    if (name.isNullOrEmpty()) return false
    return try {
        app.repository.createMultireddit(username, name, subreddits)
        app.feed.loadMultireddits(force = true)
        true
    } catch (e: Exception) {
        app.navigatorOrNull?.showSnackbar("Could not create feed: ${(e.message ?: e.toString()).removePrefix("Exception: ")}")
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
private suspend fun showAccountSheet(current: String, context: android.content.Context) {
    // What to do once the sheet has closed.
    val action = Overlays.show<AccountAction> { done ->
        val cs = MaterialTheme.colorScheme
        val version by app.session.accountsVersion.collectAsStateWithLifecycle()
        val accounts by produceState(listOf(current), version) { value = app.session.accounts().ifEmpty { listOf(current) } }
        // Each account's picture (#144), fetched once a run; a failed one is tried next time.
        val icons by produceState(accountIcons.toMap(), accounts) {
            for (a in accounts) {
                if (a in accountIcons) continue
                runCatching { app.repository.getUserAbout(a) }.onSuccess { accountIcons[a] = it.iconUrl }
            }
            value = accountIcons.toMap()
        }
        // Removing another account confirms over the sheet (Cancel returns to it).
        val sheetScope = rememberCoroutineScope()
        ModalBottomSheet(onDismissRequest = { done(null) }) {
            TapGuard {
                // As every menu (#181): your accounts in one group, the current one tinted;
                // adding one and logging out in another.
                Column(Modifier.navigationBarsPadding()) {
                    MenuLabel("Accounts")
                    MenuGroup {
                        for (a in accounts) {
                            val isCurrent = a == current
                            item(
                                "u/$a",
                                selected = isCurrent,
                                leading = { LetterAvatar(a, 36.dp, cs.primaryContainer, cs.onPrimaryContainer, imageUrl = icons[a]) },
                                trailing = if (isCurrent) null else ({
                                    IconButton(onClick = { sheetScope.launch { confirmRemove(a) } }) { Icon(Icons.Rounded.Close, "Remove") }
                                }),
                                onClick = if (isCurrent) null else ({ done(AccountAction.Switch(a)) }),
                            )
                        }
                    }
                    MenuGroup {
                        item("Add account", Icons.Rounded.PersonAddAlt1) { done(AccountAction.Add) }
                        item("Log out of u/$current", Icons.AutoMirrored.Rounded.Logout, danger = true) { done(AccountAction.Remove(current)) }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    } ?: return
    when (action) {
        is AccountAction.Switch -> app.session.switchAccount(action.username)
        is AccountAction.Remove -> confirmRemove(action.username)
        AccountAction.Add -> addAccount(context)
    }
}

/** The accounts' pictures for the sheet, by name (null: none set). */
private val accountIcons = mutableMapOf<String, String?>()

private sealed interface AccountAction {
    data class Switch(val username: String) : AccountAction
    data class Remove(val username: String) : AccountAction
    data object Add : AccountAction
}

private suspend fun addAccount(context: android.content.Context) {
    try {
        if (app.session.authMode() == "web") {
            // Match the current method: website-session add with fresh cookies
            // (the web login screen signs the new account in and reports
            // "Could not add account: …" itself — this push returns at once).
            app.navigator.push(Route.WebLogin(clearFirst = true))
        } else {
            app.session.addAccount(context)
        }
    } catch (e: Exception) {
        app.navigatorOrNull?.showSnackbar("Could not add account: ${(e.message ?: e.toString()).removePrefix("Exception: ")}")
    }
}

private suspend fun confirmRemove(username: String) {
    val ok = Overlays.show<Boolean> { done ->
        AlertDialog(
            onDismissRequest = { done(null) },
            title = { Text("Log out of u/$username?") },
            text = {
                Text("This removes the account from this device. Your saved API credentials stay so you can add it again.")
            },
            dismissButton = { TextButton(onClick = { done(false) }) { Text("Cancel") } },
            confirmButton = { Button(onClick = { done(true) }) { Text("Log out") } },
        )
    }
    if (ok == true) app.session.removeAccount(username)
}

/**
 * Shown where an account is needed while browsing without one: explains it
 * and offers to sign in (which goes back to the login screen).
 */
@Composable
fun SignInPrompt(message: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    BloomCard(modifier.padding(16.dp).fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TravelExplore, null, tint = cs.primary)
                Spacer(Modifier.width(10.dp))
                Text("Browsing without an account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(message)
            Spacer(Modifier.height(12.dp))
            // Ends the anonymous session; the app then shows login (the
            // Client ID stays filled in).
            Button(onClick = { scope.launch { app.session.logout() } }) {
                Icon(Icons.AutoMirrored.Rounded.Login, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign in")
            }
        }
    }
}
