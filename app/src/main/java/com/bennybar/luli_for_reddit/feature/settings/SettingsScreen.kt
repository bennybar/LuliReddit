package com.bennybar.luli_for_reddit.feature.settings

import com.bennybar.luli_for_reddit.feature.feed.Tile
import androidx.compose.material.icons.outlined.Title
import com.bennybar.luli_for_reddit.ui.DataTableIcon
import androidx.compose.material.icons.rounded.FiberNew
import com.bennybar.luli_for_reddit.ui.groupRowClip
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.automirrored.rounded.Notes
import com.bennybar.luli_for_reddit.feature.about.UpdateNoticeText
import com.bennybar.luli_for_reddit.feature.about.getUpdate
import com.bennybar.luli_for_reddit.feature.about.updateButtonLabel
import com.bennybar.luli_for_reddit.feature.inbox.InboxNotifications
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Translate
import com.bennybar.luli_for_reddit.feature.media.findActivity
import com.bennybar.luli_for_reddit.core.AppLock
import com.bennybar.luli_for_reddit.askToUnlock
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.outlined.Folder
import android.provider.DocumentsContract
import com.bennybar.luli_for_reddit.ui.SearchIcon
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.AlternateEmail
import com.bennybar.luli_for_reddit.settings.HeaderHeight
import com.bennybar.luli_for_reddit.settings.CornerRoundness
import com.bennybar.luli_for_reddit.settings.HomeFab
import com.bennybar.luli_for_reddit.settings.ThreadFab
import com.bennybar.luli_for_reddit.settings.ThreadFabPosition
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.outlined.ModeComment
import androidx.compose.material.icons.rounded.ViewCarousel
import com.bennybar.luli_for_reddit.ui.PickOneMenu
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.Menu
import com.bennybar.luli_for_reddit.BuildConfig
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NoAdultContent
import com.bennybar.luli_for_reddit.feature.web.RedditWeb
import androidx.compose.material.icons.rounded.ManageAccounts
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.bennybar.luli_for_reddit.feature.feed.BloomTopBar
import com.bennybar.luli_for_reddit.feature.feed.collapsingHeader
import com.bennybar.luli_for_reddit.feature.feed.rememberPageHeader
import com.bennybar.luli_for_reddit.feature.feed.BarSearch
import com.bennybar.luli_for_reddit.feature.feed.rememberBarSearch
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Api
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Merge
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.ViewHeadline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Label
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.feature.inbox.RedditAppNotifications
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.auth.SessionState
import com.bennybar.luli_for_reddit.feature.home.ApiKeyNotice
import com.bennybar.luli_for_reddit.feature.home.HomeOpensWith
import com.bennybar.luli_for_reddit.feature.home.favoriteLabel
import com.bennybar.luli_for_reddit.feature.home.rememberHomeFavorites
import com.bennybar.luli_for_reddit.feature.home.shownFavorite
import androidx.compose.material.icons.outlined.Home
import com.bennybar.luli_for_reddit.core.Translate
import com.bennybar.luli_for_reddit.feature.media.clearVideoCache
import com.bennybar.luli_for_reddit.core.Backup
import com.bennybar.luli_for_reddit.core.RedditConstants
import com.bennybar.luli_for_reddit.core.UpdateChecker
import com.bennybar.luli_for_reddit.data.COMMENT_SORTS
import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.feature.media.MediaFolderSettingRow
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.feature.home.LocalSideBar
import com.bennybar.luli_for_reddit.feature.digest.DigestSize
import com.bennybar.luli_for_reddit.feature.digest.DigestOrder
import com.bennybar.luli_for_reddit.feature.digest.DigestNotifications
import com.bennybar.luli_for_reddit.feature.digest.setDigestNotify
import com.bennybar.luli_for_reddit.feature.digest.pickDigestTime
import com.bennybar.luli_for_reddit.feature.digest.digestCommunitiesLabel
import com.bennybar.luli_for_reddit.feature.digest.editDigestCommunities
import com.bennybar.luli_for_reddit.feature.digest.setDigestEnabled
import com.bennybar.luli_for_reddit.feature.digest.showDigestExplainer
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Place
import com.bennybar.luli_for_reddit.feature.home.SideBarButton
import androidx.compose.material.icons.rounded.Reorder
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.settings.CommentStyle
import com.bennybar.luli_for_reddit.settings.PostDisplay
import com.bennybar.luli_for_reddit.settings.AppFont
import com.bennybar.luli_for_reddit.settings.Settings
import com.bennybar.luli_for_reddit.settings.SwipeAction
import com.bennybar.luli_for_reddit.settings.ThemeMode
import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.settings.TopBarMenuItem
import com.bennybar.luli_for_reddit.settings.ReadDim
import com.bennybar.luli_for_reddit.settings.readDim
import com.bennybar.luli_for_reddit.settings.AutoplayMode
import com.bennybar.luli_for_reddit.settings.autoplayMode
import com.bennybar.luli_for_reddit.settings.topBarMenu
import com.bennybar.luli_for_reddit.ui.switchThumb
import com.bennybar.luli_for_reddit.ui.Overlays
import kotlinx.coroutines.CoroutineScope
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt
import com.bennybar.luli_for_reddit.core.AppIcon
import com.bennybar.luli_for_reddit.feature.post.SummaryPrompts
import com.bennybar.luli_for_reddit.ui.AppIconPreview
import androidx.compose.ui.draw.clip

/** Summary languages: the English name (what the AI is told) to its label. "" = the thread's own. */
private val SUMMARY_LANGUAGES = listOf(
    "" to "Same as the thread",
    "English" to "English",
    "Hebrew" to "Hebrew · עברית",
    "Spanish" to "Spanish · Español",
    "French" to "French · Français",
    "German" to "German · Deutsch",
    "Portuguese" to "Portuguese · Português",
    "Italian" to "Italian · Italiano",
    "Russian" to "Russian · Русский",
    "Arabic" to "Arabic · العربية",
    "Simplified Chinese" to "Chinese · 中文",
    "Japanese" to "Japanese · 日本語",
    "Hindi" to "Hindi · हिन्दी",
)

private val AI_MODELS = listOf("gpt-6.1-sol", "gpt-5.5", "gpt-5.4-mini", "gpt-5.4-nano")
internal val NAV_STYLES = listOf(
    "Bottom bar" to "The floating bar at the bottom",
    "Side bar" to "The ☰ at the top of each tab opens it, or swipe back from the top of Posts",
    "Both" to "The bottom bar, plus the side bar (☰, or swipe back from the top of Posts)",
)
private const val CUSTOM_MODEL = "\u0000custom"

// Where saved media goes (same prefs keys as the Flutter build). null = the
// gallery's "Ilay" album.

/** The main page's categories (#68), in groups: a section of the list, what's in it, its icon. */
// Each row of Settings lives in one of these (2.0.108's layout): what the Posts tab shows,
// what's read or hidden, how things look, how you get around, then threads and media.
private val SETTINGS_CATEGORIES = listOf(
    listOf(
        Triple("Feed", "Home tab feed, For You, sort", Icons.Outlined.DynamicFeed),
        Triple("Read & hidden", "Read posts, history, filters, NSFW", Icons.Outlined.VisibilityOff),
        Triple("Digest", "The day's notable posts from your communities", Icons.Outlined.Newspaper),
    ),
    // What things look like and how you get around, apart from what you read (#276).
    listOf(
        Triple("Appearance", "Theme, font, text sizes, post layout", Icons.Outlined.Palette),
        Triple("Navigation", "Bottom bar or side bar, top bar, Back", Icons.Outlined.Explore),
        Triple("Posts & comments", "Comments, swipes, thread buttons, links", Icons.Outlined.Forum),
        Triple("Media", "Autoplay, NSFW blur, saving", Icons.Outlined.PermMedia),
    ),
    listOf(
        Triple("Notifications", "Inbox alerts", Icons.Outlined.Notifications),
        Triple("Translation", "Languages and service", Icons.Outlined.Translate),
        Triple("AI", "Key and model, for summaries and Digest", Icons.Outlined.AutoAwesome),
    ),
    listOf(
        Triple("Data & storage", "Recently visited, cache, backup", DataTableIcon),
        Triple("Account", "Login, app lock, API usage, sign out", Icons.Outlined.ManageAccounts),
    ),
    listOf(Triple("About", "Version, updates, licenses", Icons.Outlined.Info)),
)

/** A category on Settings' main page: its icon on a circle, tinted by its group ([group]), from the theme (#540). */
@Composable
private fun CategoryTile(title: String, subtitle: String, icon: ImageVector, group: Int, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val (container, content) = when (group % 3) {
        0 -> cs.primaryContainer to cs.onPrimaryContainer
        1 -> cs.tertiaryContainer to cs.onTertiaryContainer
        else -> cs.secondaryContainer to cs.onSecondaryContainer
    }
    Tile(
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        leading = {
            Box(Modifier.size(40.dp).background(container, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = content)
            }
        },
        onClick = onClick,
    )
}

/** Settings: the categories, or the one [section] (a page of its own). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(section: String? = null) {
    val nav = LocalNavigator.current
    val listState = rememberLazyListState()
    // Opened from the side bar, as a page of its own: the big header with Expandable,
    // as Saved and History (#268). Settings itself pushed from elsewhere (the ⋯ panel, ←) looks
    // the same (#464); one section pushed on its own, the plain bar.
    val sideBar = LocalSideBar.current != null
    val header = rememberPageHeader(listState).takeIf { sideBar || section == null }
    // Search lives in the bar: with the big header a 🔍 that opens a field across it (#247),
    // with the Full bar the tabs' round search bar (#285).
    val queryState = remember { mutableStateOf("") }
    val barSearch = if (section == null) rememberBarSearch("Search settings", queryState) else null
    Scaffold(
        Modifier.collapsingHeader(header),
        topBar = {
            if (header != null || barSearch != null) BloomTopBar(section ?: "Settings", collapsing = header, search = barSearch)
            else TopAppBar(
                title = { Text(section ?: "Settings") },
                navigationIcon = {
                    // Opened from the side bar (#111): ☰ instead of ←.
                    if (sideBar) SideBarButton()
                    else IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        SettingsList(contentPadding = padding, section = section, listState = listState, barSearch = barSearch)
    }
}

/** One row of the settings list; [search] = its title + subtitle, null = not searchable. */
private class Entry(val key: String, val search: String?, val content: @Composable () -> Unit)

/**
 * The settings list — reusable both as the full Settings screen and embedded
 * (e.g. inside the You tab). Pass [embedded] when nesting in a scroll view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsList(
    modifier: Modifier = Modifier,
    embedded: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(),
    section: String? = null,
    listState: LazyListState = rememberLazyListState(),
    // The bar's search (#247): its text filters the list, and the list's own field goes.
    barSearch: BarSearch? = null,
) {
    val s by app.settings.state.collectAsStateWithLifecycle()
    val ctrl = app.settings
    val digestChosen by app.digest.chosen.collectAsStateWithLifecycle()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    var ownQuery by remember { mutableStateOf("") }
    val query = barSearch?.query ?: ownQuery
    // Appearance's group whose Preview sheet is open ("d:sub-…"), if any.
    var previewGroup by remember { mutableStateOf<String?>(null) }
    // Which mode Appearance's accent card sets with "Different colours in dark mode" (#356).
    val editingDarkColours = remember { mutableStateOf<Boolean?>(null) }

    // Secure-storage state, re-read after edits and account changes.
    var secureVersion by remember { mutableIntStateOf(0) }
    val session by app.session.state.collectAsStateWithLifecycle()
    // Settings › Open Ilay with (#559): your custom feeds and favorite communities to choose from.
    val me = app.session.username
    val homeFavorites = if (s.favoritesOnHome && me.isNotEmpty()) rememberHomeFavorites { true } else null
    var opensWith by remember(me, s.favoritesOnHome) { mutableStateOf(HomeOpensWith.get(me)) }
    var aiKeySet by remember { mutableStateOf(false) }
    var giphyKeySet by remember { mutableStateOf(false) }
    var azureKeySet by remember { mutableStateOf(false) }
    var deeplKeySet by remember { mutableStateOf(false) }
    var authMode by remember { mutableStateOf<String?>(null) }
    // Also bumped when the account signed in with an API key moves to the website sign-in.
    val accountsVersion by app.session.accountsVersion.collectAsStateWithLifecycle()
    LaunchedEffect(secureVersion, session, accountsVersion) {
        aiKeySet = !app.secureStore.openaiKey().isNullOrEmpty()
        giphyKeySet = !app.secureStore.giphyKey().isNullOrEmpty()
        azureKeySet = !app.secureStore.azureTranslatorKey().isNullOrEmpty()
        deeplKeySet = !app.secureStore.deeplKey().isNullOrEmpty()
        authMode = runCatching { app.secureStore.authMode() }.getOrNull()
    }
    val web = authMode == "web"
    // Notification access is granted in Android's settings: re-check on return.
    var redditAccess by remember { mutableStateOf(RedditAppNotifications.hasAccess(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { redditAccess = RedditAppNotifications.hasAccess(context) }
    val hiddenSubs by app.hiddenHomeSubs.ids.collectAsStateWithLifecycle()
    val filters by app.contentFilters.state.collectAsStateWithLifecycle()
    // What Ilay keeps in its cache folder: saved pages, images, videos.
    var cacheBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) { cacheBytes = withContext(Dispatchers.IO) { context.cacheDir.walk().filter { it.isFile }.sumOf { it.length() } } }
    var translationBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) { translationBytes = withContext(Dispatchers.IO) { Translate.cache.bytes() } }

    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { restoreData(context, uri) }
    }
    // Backups go to a folder picked once (#116); picking it (again) then backs up there.
    var backupFolder by remember { mutableStateOf(backupFolder(context)) }
    val pickBackupFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            app.prefs.setString(BACKUP_FOLDER, uri.toString())
            backupFolder = uri
            scope.launch { backupData(context, uri) }
        }
    }

    val all = buildList {
        fun section(title: String) = add(Entry("h:$title", null) { SectionHeader(title) })
        fun divider(k: String) = add(Entry("d:$k", null) { Spacer(Modifier.height(12.dp)) })
        fun tile(
            title: String,
            subtitle: String? = null,
            icon: ImageVector? = null,
            enabled: Boolean = true,
            titleColor: Color? = null,
            iconTint: Color? = null,
            leadingSpacer: Boolean = false,
            onClick: (() -> Unit)? = null,
        ) = add(Entry("t:$title", "$title ${subtitle ?: ""}") {
            SettingTile(title, subtitle, icon, enabled, titleColor, iconTint, leadingSpacer, onClick = onClick)
        })
        fun switch(title: String, subtitle: String?, icon: ImageVector, checked: Boolean, onChange: ((Boolean) -> Unit)?) =
            add(Entry("s:$title", "$title ${subtitle ?: ""}") { SwitchTile(title, subtitle, icon, checked, onChange = onChange) })
        fun launch(block: suspend CoroutineScope.() -> Unit): () -> Unit = { scope.launch(block = block) }

        // ---------------------------------------------------------------- Feed
        section("Feed")
        // What the Posts tab shows, and For You.
        tile("Default sort", s.defaultSort.label, Icons.AutoMirrored.Rounded.Sort, onClick = launch {
            pickOption(PostSort.entries.map { PickOption(it, it.label) }, s.defaultSort)?.let(ctrl::setDefaultSort)
        })
        switch(
            "Home tab shows r/all", "Instead of your frontpage, which Explore's All button opens then. For You, Blend and Reddit Home don't apply. Reddit has retired r/all: with the website sign-in it stays empty.",
            Icons.Rounded.Public, s.postsTabAll, ctrl::setPostsTabAll,
        )
        // Which feed the Posts tab shows: the same choice as the chips at its top, and
        // picking here does what tapping one does (saves it and reloads the feed). It
        // was two switches, "Home shows For You / Blend", which read like settings of
        // the Home chip and didn't reload anything.
        val homeOn = s.redditHomeAllowed
        val feedNow = when {
            homeOn && s.redditHomeFeed -> "home"
            homeOn && s.forYouFeed && s.blendHome -> "blend"
            s.forYouFeed -> "foryou"
            else -> "subs"
        }
        val feedOptions = buildList {
            add(PickOption("foryou", "For You", "Ranked on your phone from your subscriptions, what you engage with and more"))
            if (homeOn) add(PickOption("blend", "Blend (Beta)", "For You, with your Reddit Home's recommendations ranked in"))
            if (homeOn) add(PickOption("home", "Reddit Home", "Your reddit.com Home, as Reddit ranks it"))
            add(PickOption("subs", "Subscriptions", "Your subscriptions, sorted ${s.defaultSort.label}"))
        }
        tile(
            "Home tab feed",
            if (s.postsTabAll) "r/all, while Home tab shows r/all is on" else feedOptions.first { it.value == feedNow }.label,
            Icons.Rounded.AutoAwesome,
            onClick = launch {
                val pick = pickOption(feedOptions, feedNow) ?: return@launch
                if (pick == feedNow) return@launch
                val front = app.feed.controller("")
                when (pick) {
                    "foryou" -> front.selectForYou()
                    "blend" -> front.selectBlend()
                    "home" -> front.selectRedditHome()
                    else -> front.changeSort(s.defaultSort)
                }
            },
        )
        add(Entry("forYouDiscovery", "For You mix familiar discover new communities") {
            ForYouMixSlider(s.forYouDiscovery, ctrl::setForYouDiscovery)
        })
        tile("Manage \"For You\" subreddits", "Review and undo muted / show-less subreddits", Icons.Rounded.Tune) {
            nav.push(Route.ManageForYou)
        }
        val homeSubtitle = if (web) "Unofficial, against Reddit's terms. Shows your real reddit.com Home"
        else "Needs website sign-in"
        add(Entry("s:redditHome", "Reddit Home (experimental) $homeSubtitle") {
            SwitchTile(
                "Reddit Home (experimental)", homeSubtitle, Icons.Rounded.WarningAmber, s.redditHomeAllowed,
                accent = homeAmber(),
                onChange = if (!web && !s.redditHomeAllowed) null else { v ->
                    if (!v) ctrl.setRedditHomeAllowed(false)
                    else scope.launch { if (confirmRedditHome()) ctrl.setRedditHomeAllowed(true) }
                },
            )
        })
        if (s.redditHomeAllowed) {
            if (s.forYouFeed && s.blendHome) {
                val blendLabels = listOf("Mostly Ilay", "Balanced", "Mostly Reddit")
                val blendHints = listOf(
                    "Reddit's picks get a small nudge, no reserved spots",
                    "About 1 post in 5 is from your Reddit Home",
                    "About 1 in 3 from your Reddit Home, and they count more",
                )
                tile(
                    "Reddit ↔ Ilay",
                    "${blendLabels[s.blendReddit]}: ${blendHints[s.blendReddit].replaceFirstChar { it.lowercase() }}",
                    Icons.Rounded.Merge,
                    onClick = launch {
                        pickOption((0..2).map { PickOption(it, blendLabels[it], blendHints[it]) }, s.blendReddit)?.let(ctrl::setBlendReddit)
                    },
                )
            }
        }
        tile("Keep feed for", "Home / For You: ${keepLabel(s.feedKeepMinutes)}, then a new feed (pull down to refresh anytime)", Icons.Outlined.Timer, onClick = launch {
            pickOption(listOf(10, 30, 60, 180).map { PickOption(it, keepLabel(it)) }, s.feedKeepMinutes)
                ?.let(ctrl::setFeedKeepMinutes)
        })
        switch(
            "Refresh feed on open", "Home / For You: coming back to Ilay after a minute or more loads new posts, however long the feed is kept",
            Icons.Rounded.Refresh, s.refreshFeedOnOpen, ctrl::setRefreshFeedOnOpen,
        )
        tile("Feed activity", "When your feeds loaded, and why: copy it into a report if a feed shows old posts", Icons.Outlined.History) {
            nav.push(Route.FeedActivity)
        }
        switch(
            "\"New posts\" button", "Back on a feed that has newer posts, offer them with a button at the top. Off: pull down to refresh instead",
            Icons.Rounded.ArrowUpward, s.newPostsPill, ctrl::setNewPostsPill,
        )
        switch(
            "Favorites on Home", "Pick your favorite communities and custom feeds from Home's title (▾) to show them right there",
            Icons.Rounded.Star, s.favoritesOnHome, ctrl::setFavoritesOnHome,
        )
        if (homeFavorites != null) {
            val now = shownFavorite(opensWith?.key, homeFavorites, opensWith)
            tile(
                "Open Ilay with",
                when {
                    now != null -> favoriteLabel(now)
                    homeFavorites.all.isEmpty() -> "Home tab feed. Star a community or make a custom feed to choose it here"
                    else -> "Home tab feed"
                },
                Icons.Outlined.Home, enabled = homeFavorites.all.isNotEmpty(),
                onClick = launch {
                    val options = listOf(PickOption("", "Home tab feed")) + homeFavorites.all.map { PickOption(it.key, favoriteLabel(it)) }
                    val pick = pickOption(options, now?.key ?: "") ?: return@launch
                    opensWith = homeFavorites.all.firstOrNull { it.key == pick }
                    HomeOpensWith.set(me, opensWith)
                },
            )
        }
        divider("feed")

        // ---------------------------------------------------------------- Digest
        section("Digest")
        tile("How Digest works", "What it shows, how it picks, where you'll find it", Icons.Outlined.Info, onClick = launch {
            showDigestExplainer(ask = false)
        })
        switch(
            "Digest", "The posts that stood out today in the communities you choose",
            Icons.Outlined.Newspaper, s.digestEnabled,
        ) { on -> scope.launch { setDigestEnabled(on) } }
        if (s.digestEnabled) {
            tile("Communities", digestCommunitiesLabel(digestChosen), Icons.Outlined.Groups, onClick = launch { editDigestCommunities() })
            val size = DigestSize.of(s.digestSize)
            tile("Size", size.label, Icons.Outlined.Tune, onClick = launch {
                pickOption(DigestSize.entries.map { PickOption(it.ordinal, it.label, it.description) }, s.digestSize)
                    ?.let(ctrl::setDigestSize)
            })
            val places = listOf(
                PickOption(0, "Posts chip", "A Digest chip at the top of Posts, after your feeds"),
                PickOption(1, "Bottom tab", "A Digest tab after Explore; Inbox moves into Profile"),
                PickOption(2, "Menu only", "In the side bar and the Profile ⋯ menu"),
            )
            tile("Show Digest in", places.first { it.value == s.digestPlace }.label, Icons.Outlined.Place, onClick = launch {
                val place = pickOption(places, s.digestPlace) ?: return@launch
                // A fifth tab crowds the bar: Inbox moves into Profile, and they're told where it went.
                if (place == 1 && !s.inboxInProfile) {
                    infoDialog(
                        "Inbox moves to Profile",
                        "To keep the bottom bar uncluttered, Digest takes Inbox's place there, and Inbox moves into Profile: " +
                            "the envelope at the top of Profile opens it, with your unread count.\n\n" +
                            "You can bring it back as a tab in Settings › Navigation › Inbox in Profile.",
                        close = "Got it",
                    )
                    ctrl.setInboxInProfile(true)
                }
                val leftTab = s.digestPlace == 1 && place != 1
                ctrl.setDigestPlace(place)
                // No Digest tab any more: room for Inbox again, if they want it back.
                if (leftTab && s.inboxInProfile && confirmDialog(
                        "Bring Inbox back as a tab?",
                        "Digest no longer has a tab, so there's room for Inbox in the bottom bar again.",
                        "Bring it back", cancel = "Keep in Profile",
                    )
                ) ctrl.setInboxInProfile(false)
            })
            val sides = listOf(
                PickOption(0, "Left", "Swipe left to mark read; right keeps your own swipe"),
                PickOption(1, "Right", "Swipe right to mark read; left keeps your own swipe"),
                PickOption(2, "Both sides", "Either way marks read"),
            )
            tile("Swipe to mark read", sides.first { it.value == s.digestSwipe }.label, Icons.Rounded.DoneAll, onClick = launch {
                pickOption(sides, s.digestSwipe)?.let(ctrl::setDigestSwipe)
            })
            switch(
                "Show read posts", "Keep posts you've read in the digest, dimmed",
                Icons.Outlined.Visibility, s.digestShowRead, ctrl::setDigestShowRead,
            )
            // Never on by itself, even with a key set for summaries (owner's rule).
            switch(
                "Use AI",
                if (aiKeySet) "Your AI key picks and explains the posts. Sends titles, the start of text posts, their numbers and your top interests to your AI provider"
                else "Needs an AI key: Settings › AI",
                Icons.Outlined.AutoAwesome, s.digestAi && aiKeySet, if (aiKeySet || s.digestAi) ctrl::setDigestAi else null,
            )
            if (s.digestAi && aiKeySet) {
                val builds = listOf(
                    PickOption(1, "The day's first build", "And Rebuild. Refreshes go by the numbers, so they're quick"),
                    PickOption(0, "Every build", "Refreshes ask the AI about the new posts too (slower)"),
                )
                tile("Use AI for", builds.first { it.value == s.digestAiBuilds }.label, Icons.Outlined.Schedule, onClick = launch {
                    pickOption(builds, s.digestAiBuilds)?.let(ctrl::setDigestAiBuilds)
                })
                switch(
                    "AI picks the posts", "Off: the numbers pick, and the AI only writes",
                    Icons.Outlined.AutoAwesome, s.digestAiPick, ctrl::setDigestAiPick,
                )
                switch(
                    "AI explains each post", "Off: the line under a post is the numbers (\"3× a typical post\")",
                    Icons.AutoMirrored.Rounded.Notes, s.digestAiWhy, ctrl::setDigestAiWhy,
                )
                switch(
                    "Overview: Today in your communities", "A few sentences on what stood out today, on top of the digest",
                    Icons.AutoMirrored.Rounded.Notes, s.digestOverview, ctrl::setDigestOverview,
                )
                // Its own, or as AI summaries'.
                val sameAsSummaries = "\u0000"
                val langs = listOf(PickOption(sameAsSummaries, "Same as AI summaries")) + SUMMARY_LANGUAGES.map { PickOption(it.first, it.second) }
                val current = s.digestLanguage ?: sameAsSummaries
                tile("Digest language", langs.firstOrNull { it.value == current }?.label ?: current, Icons.Outlined.Translate, onClick = launch {
                    pickOption(langs, current)?.let { ctrl.setDigestLanguage(it.takeIf { v -> v != sameAsSummaries }) }
                })
            }
            switch(
                "Daily notification", "Builds your digest around the time below and tells you it's ready",
                Icons.Outlined.Notifications, s.digestNotify,
            ) { on -> scope.launch { setDigestNotify(on) } }
            if (s.digestNotify) {
                tile("Time", DigestNotifications.timeLabel(context, s.digestTime), Icons.Outlined.Schedule, onClick = launch { pickDigestTime() })
            }
            val orders = DigestOrder.entries.filter { it != DigestOrder.AI || s.digestAi }
            val order = DigestOrder.of(s.digestOrder).let { if (it in orders) it else DigestOrder.NOTABLE }
            tile("Order by", order.label, Icons.AutoMirrored.Rounded.Sort, onClick = launch {
                pickOption(orders.map { PickOption(it.ordinal, it.label, it.description) }, order.ordinal)?.let(ctrl::setDigestOrder)
            })
        }
        divider("digest")

        // ---------------------------------------------------------------- Read & hidden
        section("Read & hidden")
        // What counts as read and what it does, then what's kept out of your feeds.
        switch(
            "Track history", if (s.dimRead) "Remember and dim viewed posts (local only)" else "Remember viewed posts (local only)",
            Icons.Outlined.Visibility, s.trackHistory, ctrl::setTrackHistory,
        )
        if (s.trackHistory) {
            switch(
                "Save search history", "Keep your recent searches in Search (local only)",
                Icons.Rounded.History, s.saveSearchHistory, ctrl::setSaveSearchHistory,
            )
            tile(
                "Dim read posts",
                when (s.readDim) {
                    ReadDim.OFF -> "Off: read posts look like new ones"
                    ReadDim.CARD -> "Whole card"
                    ReadDim.TEXT -> "Text only: titles and text fade, images stay bright"
                },
                Icons.Outlined.Visibility,
                onClick = launch {
                    pickOption(
                        listOf(PickOption(ReadDim.CARD, "Whole card"), PickOption(ReadDim.TEXT, "Text only", "Images and videos stay bright"), PickOption(ReadDim.OFF, "Off", "History is still kept")),
                        s.readDim,
                    )?.let(ctrl::setReadDim)
                },
            )
        }
        // Nothing is marked read without history, so these would hide nothing new: one that's
        // on can still be turned off.
        val needsHistory = "Needs history tracking turned on"
        switch(
            "Hide read posts",
            if (s.trackHistory) "Skip posts you've already read when your front page, For You and custom feeds load or refresh" else needsHistory,
            Icons.Outlined.VisibilityOff, s.hideReadPosts, if (s.trackHistory || s.hideReadPosts) ctrl::setHideReadPosts else null,
        )
        if (s.hideReadPosts) {
            switch(
                "Also in subreddits", if (s.trackHistory) "Hide read posts when browsing a single subreddit too" else needsHistory,
                Icons.Outlined.VisibilityOff, s.hideReadInSubreddits, if (s.trackHistory || s.hideReadInSubreddits) ctrl::setHideReadInSubreddits else null,
            )
        }
        switch(
            "Mark read as you scroll",
            if (s.trackHistory) "A post you scroll past counts as read" else needsHistory,
            Icons.Rounded.DoneAll, s.markReadOnScroll, if (s.trackHistory) ctrl::setMarkReadOnScroll else null,
        )
        switch(
            "Hide opened posts in \"For You\"",
            if (s.trackHistory) "Posts you've opened or marked read leave For You when it next loads. Off: they stay" else needsHistory,
            Icons.Outlined.MarkEmailRead, s.autoHideReadForYou, if (s.trackHistory || s.autoHideReadForYou) ctrl::setAutoHideReadForYou else null,
        )
        divider("read-filters")
        tile("Content filters", "Hide posts by keyword, domain, flair or subreddit", Icons.Outlined.FilterAlt) {
            nav.push(Route.ContentFilters)
        }
        tile(
            "Hide posts for",
            "Posts you hide stay out of every feed for ${dayLabel(s.hiddenPostDays)}",
            Icons.Outlined.VisibilityOff,
            onClick = launch {
                pickOption(listOf(1, 3, 7, 30, 90).map { PickOption(it, dayLabel(it)) }, s.hiddenPostDays)
                    ?.let(ctrl::setHiddenPostDays)
            },
        )
        tile(
            "Hidden subreddits",
            "Hidden from your front page for 7 days" + (if (hiddenSubs.isEmpty()) " · none now" else " · ${hiddenSubs.size} now"),
            Icons.Rounded.DoNotDisturbOn,
        ) { showHiddenSubsDialog() }
        // Content filters' switch, here too: beside the blur is where people look for it (#94).
        switch(
            "Hide NSFW posts", "Remove them from feeds instead of blurring",
            Icons.Rounded.NoAdultContent, filters.hideNsfw, app.contentFilters::setHideNsfw,
        )
        if (filters.hideNsfw) {
            switch(
                "Also in search", "Hide NSFW posts and communities from search results too",
                Icons.Rounded.NoAdultContent, filters.hideNsfwInSearch, app.contentFilters::setHideNsfwInSearch,
            )
            switch(
                "Also in communities and custom feeds",
                "Hide NSFW posts on a community's or custom feed's own page too. Off: only in Home's feeds",
                Icons.Rounded.NoAdultContent, filters.hideNsfwInCommunities, app.contentFilters::setHideNsfwInCommunities,
            )
        }
        divider("read")

        // ---------------------------------------------------------------- Appearance
        section("Appearance")
        // Every choice is made right here, not in a sheet or on another page. A group's
        // Preview opens the sample with that group's options under it (#288): try them there.
        // Ordered by how much each changes a post: layout, colour, text, then the rest.
        val previewable = @Composable { key: String, title: String ->
            SettingsSubheading(title, onPreview = { previewGroup = key })
        }
        add(Entry("d:sub-layout", null) { previewable("d:sub-layout", "Layout") })
        // How posts look in feeds.
        add(Entry("t:Post display", "Post display ${s.postDisplay.label} layout cards compact calm mini classic default") {
            InlineChoice("Post layout", null, PostDisplay.entries.map { Choice(it, it.label, it.icon) }, s.postDisplay, onSelect = ctrl::setPostDisplay)
        })
        // Mini cards only (#389): the thumbnail leads, and the buttons slim down, as in Sync.
        if (s.postDisplay == PostDisplay.MINI) switch(
            "Thumbnail on the left", "Mini cards: the picture before the title, and smaller buttons",
            Icons.AutoMirrored.Rounded.ViewList, s.miniThumbLeft, ctrl::setMiniThumbLeft,
        )
        // How round posts' cards and media are (#283).
        add(Entry("t:Corner roundness", "Corner roundness ${s.cornerRoundness.label} round medium small square corners") {
            InlineChoice("Corner roundness", null, CornerRoundness.entries.map { Choice(it, it.label) }, s.cornerRoundness, onSelect = ctrl::setCornerRoundness)
        })
        // Icon, its first letter, or nothing (#343): Hidden drops the circle and the name moves left.
        add(Entry("t:Subreddit icons", "Subreddit icons community icon letter hidden hide posts") {
            val current = if (s.subredditIconsHidden) 2 else if (s.subredditIcons) 0 else 1
            InlineChoice(
                "Subreddit icons", null,
                listOf(Choice(0, "Icon"), Choice(1, "Letter"), Choice(2, "Hidden")), current,
                subtitle = when (current) {
                    0 -> "Each community's icon on posts"
                    1 -> "The community's first letter instead of its icon"
                    else -> "No icon on posts or the post page; the name moves left"
                },
                onSelect = { v ->
                    ctrl.setSubredditIconsHidden(v == 2)
                    if (v != 2) ctrl.setSubredditIcons(v == 0)
                },
            )
        })
        // Post flair (#359): off drops the flair chips from posts and the post page. The NSFW
        // and Spoiler labels aren't flair and stay (an "OC" flair is flair, and goes).
        switch(
            "Post flair", "The community's flair chip on posts and the post page. Off: hidden (NSFW and Spoiler labels stay)",
            Icons.Rounded.Sell, s.postFlairs, ctrl::setPostFlairs,
        )
        if (!s.subredditIconsHidden) switch(
            "Poster's picture on posts", "A small profile picture on the community's icon. One more Reddit request per page of posts",
            Icons.Rounded.AccountCircle, s.postAvatars, ctrl::setPostAvatars,
        )
        switch(
            "r/ and u/ before names", "Show \"r/pics\" and \"u/name\" on posts, comments and lists. Off: just \"pics\" and \"name\"",
            Icons.Rounded.Tag, s.subredditPrefix, ctrl::setSubredditPrefix,
        )
        // How much of a post's text feeds show (#186).
        add(Entry("t:Post text in feeds", "Post text in feeds layout's default 2 or 3 lines 5 lines 10 lines") {
            InlineChoice(
                "Post text in feeds", null,
                listOf(Choice(0, "Default"), Choice(5, "5 lines"), Choice(10, "10 lines")), s.postTextLines,
                subtitle = "Default: the layout's 2 or 3 lines", onSelect = ctrl::setPostTextLines,
            )
        })
        // On posts and the post page alike, and in the Layout preview (#427). Was under Media,
        // for feeds only.
        switch(
            "Gallery carousel", "Galleries show a big image with the next ones beside it, on posts and the post page. Off: one image at a time",
            Icons.Rounded.ViewCarousel, s.feedGalleryCarousel, ctrl::setFeedGalleryCarousel,
        )
        // Light / dark, AMOLED, wallpaper colours, the accent and the palette style (#114):
        // the Theme & colours page's controls, each a row of its own like the rest (#375).
        add(Entry("d:sub-colour", null) { previewable("d:sub-colour", "Colour") })
        add(Entry("t:Mode", "Theme & colours ${themeSummary(s)} mode dark light system") {
            InlineChoice(
                "Mode", null,
                listOf(Choice(ThemeMode.SYSTEM, "System"), Choice(ThemeMode.LIGHT, "Light"), Choice(ThemeMode.DARK, "Dark")),
                s.themeMode, onSelect = ctrl::setThemeMode,
            )
        })
        switch("AMOLED black", AMOLED_SUBTITLE, Icons.Rounded.DarkMode, s.amoled, ctrl::setAmoled)
        switch("Different colours in dark mode", SEPARATE_DARK_SUBTITLE, Icons.Rounded.Contrast, s.separateDarkColors, ctrl::setSeparateDarkColors)
        val colourTarget = colourTarget(editingDarkColours)
        // With "Different colours in dark mode", the rows after it set the mode picked here.
        if (s.separateDarkColors) add(Entry("t:Colours for", "Colours for light mode dark mode") {
            InlineChoice(
                "Colours for", null,
                listOf(Choice(false, "Light mode"), Choice(true, "Dark mode")), colourTarget.editing,
                subtitle = "The rows below set this mode's colours", onSelect = { editingDarkColours.value = it },
            )
        })
        switch("Wallpaper colours", WALLPAPER_SUBTITLE, Icons.Rounded.Wallpaper, colourTarget.choice.useDynamicColor, colourTarget.setDynamic)
        if (!colourTarget.choice.useDynamicColor) add(Entry("x:themeAccent", "Accent colour color custom hex") {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(colourTarget.accentHeading, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(10.dp))
                ThemeAccentSwatches(editingDarkColours)
            }
        })
        add(Entry("x:themePalette", "Palette style tonal spot vibrant expressive fruit salad rainbow neutral monochrome") {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
                Text(colourTarget.paletteHeading, style = MaterialTheme.typography.bodyLarge)
                ThemePaletteRow(editingDarkColours)
            }
        })
        add(Entry("d:sub-text", null) { previewable("d:sub-text", "Text") })
        add(Entry("t:App font", "App font ${s.appFont.label} ${AppFont.entries.joinToString(" ") { it.label }}") {
            InlineChoice("App font", Icons.Rounded.FontDownload, AppFont.entries.map { Choice(it, it.label) }, s.appFont, subtitle = s.appFont.description, onSelect = ctrl::setAppFont)
        })
        // One weight for post titles on cards and the post page (#378), or each style's own.
        add(Entry("t:Post titles", "Post titles title weight bold regular font weight post page header") {
            InlineChoice(
                "Post title weight", Icons.Rounded.FormatBold,
                listOf(Choice(0, "Style's own"), Choice(1, "Bold"), Choice(2, "Regular")), s.postTitleWeight,
                subtitle = when (s.postTitleWeight) {
                    1 -> "Bold on cards and the post page alike"
                    2 -> "Regular on cards and the post page alike"
                    else -> "As each style draws them: bold on cards; Calm's post page in regular"
                },
                onSelect = ctrl::setPostTitleWeight,
            )
        })
        tile("Font size", "${(s.textScale * 100).roundToInt()}% of normal", Icons.Rounded.FormatSize)
        // Found with its tile: a search for "font size" shows the slider too.
        add(Entry("fontSlider", "Font size ${(s.textScale * 100).roundToInt()}% of normal") {
            val sliderInteraction = remember { MutableInteractionSource() }
            val sliderState = remember { SliderState(s.textScale.toFloat(), 11, 0.8f..1.4f) }
            LaunchedEffect(s.textScale) { sliderState.value = s.textScale.toFloat() }
            Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("A", fontSize = 13.sp)
                Slider(
                    state = sliderState,
                    onValueChange = { ctrl.setTextScale((it * 20).roundToInt() / 20.0) },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    interactionSource = sliderInteraction,
                    // The percentage floats over the thumb while dragging, as in Flutter.
                    thumb = {
                        Label(
                            label = { PlainTooltip { Text("${(s.textScale * 100).roundToInt()}%") } },
                            interactionSource = sliderInteraction,
                        ) { SliderDefaults.Thumb(sliderInteraction) }
                    },
                )
                Text("A", fontSize = 22.sp)
            }
        })
        add(Entry("fontPreview", null) {
            Text(
                "The quick brown fox jumps over the lazy dog.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        })
        // #234: titles, post text and comments each on top of the app's size.
        add(Entry("t:Post titles size", "Post titles text size font bigger smaller") {
            TextScaleRow("Post titles", s.titleTextScale, ctrl::setTitleTextScale)
        })
        // #342: the post page draws its title much bigger than a card does; this sizes it on its own.
        add(Entry("t:Post page title size", "Post page title header comments view text size font bigger smaller") {
            TextScaleRow("Post page title", s.postPageTitleTextScale, ctrl::setPostPageTitleTextScale, 0.6f..1.4f)
        })
        add(Entry("t:Post text size", "Post text body description text size font bigger smaller") {
            TextScaleRow("Post text", s.postTextScale, ctrl::setPostTextScale)
        })
        val defaultSizes = s.textScale == 1.0 && s.titleTextScale == 1.0 && s.postTextScale == 1.0 && s.commentTextScale == 1.0 && s.postPageTitleTextScale == 1.0
        tile(
            "Reset text sizes",
            if (defaultSizes) "All at their normal size" else "The app's, titles', post text's and comments' back to normal",
            Icons.Rounded.RestartAlt,
            enabled = !defaultSizes,
            onClick = ctrl::resetTextScales,
        )
        // Its preview is a sample thread.
        add(Entry("d:sub-comments", null) { previewable("d:sub-comments", "Comments") })
        add(Entry("t:Comments size", "Comments text size font bigger smaller") {
            TextScaleRow("Comment body", s.commentTextScale, ctrl::setCommentTextScale)
        })
        // How comments look, with their sample thread (#400): moved here from Posts & comments.
        add(Entry("t:Comment style", "Comment style ${s.commentStyle.label} same as posts cards calm comments") {
            InlineChoice("Comment style", null, CommentStyle.entries.map { Choice(it, it.label) }, s.commentStyle, onSelect = ctrl::setCommentStyle)
        })
        // How round comments' cards and Calm thread containers are, in every comment style (#331),
        // with Comments so its sample thread shows it (#349).
        add(Entry("t:Comment corner roundness", "Comment corner roundness ${s.commentCornerRoundness.label} round medium small square corners comments") {
            InlineChoice("Comment corner roundness", null, CornerRoundness.entries.map { Choice(it, it.label) }, s.commentCornerRoundness, onSelect = ctrl::setCommentCornerRoundness)
        })
        // Pictures, the initial, or nothing beside commenters' names (#364, #369):
        // with Comments, a looks setting, so its sample thread shows it (#373).
        add(Entry("t:Profile pictures in comments", "Profile pictures in comments avatar initials none hide commenters") {
            val current = if (s.commentAvatarsHidden) 2 else if (s.commentAvatars) 0 else 1
            InlineChoice(
                "Profile pictures in comments", null,
                listOf(Choice(0, "Pictures"), Choice(1, "Initials"), Choice(2, "None")), current,
                subtitle = when (current) {
                    0 -> "Commenters' profile pictures beside their names. A few more Reddit requests per thread"
                    1 -> "The commenter's initial in a coloured circle instead of their picture"
                    else -> "Nothing beside commenters' names; the name moves left"
                },
                onSelect = { v ->
                    ctrl.setCommentAvatarsHidden(v == 2)
                    if (v != 2) ctrl.setCommentAvatars(v == 0)
                },
            )
        })
        // Glow (and on the thread's post too), the edge line it replaced, or nothing (#141);
        // was "Mark what you voted on" (#400).
        add(Entry("t:Vote indicator", "Vote indicator mark what you voted on glow edge line off upvote downvote") {
            val current = if (!s.voteEdge) 0 else if (s.voteGlow) 1 else 2
            InlineChoice(
                "Vote indicator", null,
                listOf(Choice(1, "Glow"), Choice(2, "Edge line"), Choice(0, "Off")), current,
                subtitle = when (current) {
                    1 -> "A soft glow in the vote's color on what you voted on, the post too"
                    2 -> "A line in the vote's color down the comment's side"
                    else -> "Nothing marks what you voted on"
                },
                onSelect = { v ->
                    ctrl.setVoteEdge(v != 0)
                    if (v != 0) ctrl.setVoteGlow(v == 1)
                },
            )
        })
        switch(
            "Comment buttons only on tap",
            if (s.tapToCollapse) "Vote, Reply and the rest show when you long-press a comment; the score stays by its time"
            else "Vote, Reply and the rest show when you tap a comment; the score stays by its time",
            Icons.Rounded.TouchApp, s.commentButtonsOnTap, ctrl::setCommentButtonsOnTap,
        )
        // …and theirs the floating chips.
        add(Entry("d:sub-chips", null) { previewable("d:sub-chips", "Floating filter chips") })
        switch(
            "Floating filter chips", "On Home, subreddits and custom feeds, show the chips under the top bar when you scroll back up",
            Icons.Rounded.FilterList, s.floatingChips, ctrl::setFloatingChips,
        )
        if (s.floatingChips) {
            // #91: the solid top-bar background of 2.0.58, or the outlined chips over the posts as before.
            add(Entry("t:Floating chips background", "Floating chips background transparent solid") {
                InlineChoice(
                    "Floating chips background", null,
                    listOf(Choice(false, "Transparent"), Choice(true, "Solid")), s.floatingChipsSolid,
                    subtitle = if (s.floatingChipsSolid) "On the top bar's background" else "Just the outlined chips, over the posts",
                    onSelect = ctrl::setFloatingChipsSolid,
                )
            })
        }
        // What a preview can't show, last: no Preview here.
        add(Entry("d:sub-other", null) { SettingsSubheading("Other") })
        // A sheet that doesn't leave the page; the launcher icon isn't in the preview.
        add(Entry("appIcon", "App icon launcher home screen colour") {
            val current = AppIcon.parse(s.appIcon)
            SettingTile("App icon", current.label, onClick = {
                scope.launch {
                    val picked = pickAppIcon(current) ?: return@launch
                    if (picked == current) return@launch
                    ctrl.setAppIcon(picked.key)
                    AppIcon.apply(context, picked)
                    nav.showSnackbar("App icon changed. Your home screen can take a few seconds to update.")
                }
            }, leading = { AppIconPreview(current, 24.dp) })
        })
        switch(
            "u/ before your name in the side bar", "Show \"u/you\" at the top of the side bar. Off: just \"you\"",
            Icons.Rounded.AlternateEmail, s.sideBarUserPrefix, ctrl::setSideBarUserPrefix,
        )
        divider("appearance")

        // ---------------------------------------------------------------- Navigation
        section("Navigation")
        // As Appearance (#551): short choices are made right here, and the Preview draws the bars
        // and buttons with these options under it. First what the preview shows, then the rest.
        add(Entry("d:sub-nav", null) { previewable("d:sub-nav", "Bars and buttons") })
        add(Entry("t:Navigation", "Navigation ${NAV_STYLES.joinToString(" ") { it.first }}") {
            val style = s.navStyle.coerceIn(0, 2)
            InlineChoice("Navigation", null, NAV_STYLES.mapIndexed { i, (l, _) -> Choice(i, l) }, style, subtitle = NAV_STYLES[style].second, onSelect = ctrl::setNavStyle)
        })
        if (s.navStyle != 1) {
            switch(
                "Bottom bar labels", "Show text labels under the navigation icons",
                Icons.AutoMirrored.Outlined.Label, s.navLabels, ctrl::setNavLabels,
            )
            switch(
                "Bottom bar outline", "A thin outline around the bottom bar. Off: just its shadow, Material 3 style",
                Icons.Rounded.CropFree, s.navOutline, ctrl::setNavOutline,
            )
        }
        add(Entry("t:Top bar", "Top bar ${TopBarMode.entries.joinToString(" ") { it.label }}") {
            InlineChoice(
                "Top bar", null,
                listOf(Choice(TopBarMode.FULL, "Full"), Choice(TopBarMode.EXPANDABLE, "Expandable")), s.topBarMode,
                subtitle = s.topBarMode.description, onSelect = ctrl::setTopBarMode,
            )
        })
        if (s.topBarMode == TopBarMode.EXPANDABLE) {
            add(Entry("t:Header height", "Header height ${HeaderHeight.entries.joinToString(" ") { it.label }}") {
                InlineChoice("Header height", null, HeaderHeight.entries.map { Choice(it, it.label) }, s.headerHeight, subtitle = s.headerHeight.description, onSelect = ctrl::setHeaderHeight)
            })
        }
        if (s.topBarMode == TopBarMode.FULL) {
            switch(
                "New post in the top bar", "A New post button beside your profile picture",
                Icons.Outlined.PostAdd, s.fullBarNewPost, ctrl::setFullBarNewPost,
            )
        }
        tile("Floating button on Home", s.homeFab.label, Icons.Rounded.Edit, onClick = launch {
            pickOption(HomeFab.entries.map { PickOption(it, it.label) }, s.homeFab)?.let(ctrl::setHomeFab)
        })
        // Subreddits' own button, or Home's (#300). -1 is "Same as Home" (null is a dismissed picker).
        tile(
            "Floating button in subreddits", s.subredditFab?.label ?: "Same as Home (${s.homeFab.label})", Icons.Rounded.Edit,
            onClick = launch {
                pickOption(
                    listOf(PickOption(-1, "Same as Home", s.homeFab.label)) + HomeFab.entries.map { PickOption(it.ordinal, it.label) },
                    s.subredditFab?.ordinal ?: -1,
                )?.let { ctrl.setSubredditFab(HomeFab.entries.getOrNull(it)) }
            },
        )
        switch(
            "Hide the floating button while scrolling",
            "It slips away as you scroll down and comes back on the way up, instead of just folding",
            Icons.Rounded.UnfoldLess, s.fabHideOnScroll, ctrl::setFabHideOnScroll,
        )
        add(Entry("d:sub-navrest", null) { SettingsSubheading("Menus, tabs and Back") })
        tile(
            "Top bar menu", "Choose and order the buttons in the menu " + if (s.topBarMode == TopBarMode.EXPANDABLE) "⋯ opens" else "your profile picture opens",
            Icons.Rounded.Tune,
        ) { showTopBarMenuSettings(s.topBarMode) }
        if (s.navStyle != 0) {
            tile(
                "Side bar entries",
                s.sideBarItems.filter { it.shown }.joinToString { it.item.label },
                Icons.Rounded.Reorder,
                onClick = ::showSideBarItems,
            )
        }
        tile(
            "Explore sections",
            s.exploreSections.filter { it.shown }.joinToString { it.section.label },
            Icons.Rounded.Explore,
            onClick = ::showExploreSections,
        )
        switch(
            "Inbox in Profile", "An envelope at the top of Profile shows Inbox right there, instead of Inbox being a tab",
            Icons.Rounded.MailOutline, s.inboxInProfile, ctrl::setInboxInProfile,
        )
        switch(
            "Saved tab in Profile", "Off: your saved posts and comments open only from their own page",
            Icons.Outlined.BookmarkBorder, s.savedInProfile, ctrl::setSavedInProfile,
        )
        switch(
            "Back scrolls Home to top", "On the Home tab, back scrolls the feed to the top",
            Icons.Rounded.VerticalAlignTop, s.backScrollsToTop, ctrl::setBackScrollsToTop,
        )
        switch(
            "Back leaves the app", "On the Home tab, once there's nothing else for back to do. Off: back never leaves the app",
            Icons.AutoMirrored.Rounded.ExitToApp, s.backLeavesApp, ctrl::setBackLeavesApp,
        )
        divider("navigation")

        // ---------------------------------------------------------------- Posts & comments
        section("Posts & comments")
        tile(
            "Default comment sort",
            COMMENT_SORTS.firstOrNull { it.first == s.defaultCommentSort }?.second ?: s.defaultCommentSort,
            Icons.Outlined.Forum,
            onClick = launch {
                pickOption(COMMENT_SORTS.map { PickOption(it.first, it.second) }, s.defaultCommentSort)
                    ?.let(ctrl::setDefaultCommentSort)
            },
        )
        switch(
            "Join button on posts", "The + / ✓ at the top of a post: + joins its community, ✓ leaves it",
            Icons.Rounded.GroupAdd, s.postJoinButton, ctrl::setPostJoinButton,
        )
        switch(
            "Tap a comment to collapse it",
            "Otherwise long-press. Comment text can't be selected while this is on",
            Icons.Rounded.UnfoldLess, s.tapToCollapse, ctrl::setTapToCollapse,
        )
        switch(
            "Collapse only the replies",
            "Collapsing a comment keeps its own text and hides its replies",
            Icons.Rounded.UnfoldLess, s.collapseRepliesOnly, ctrl::setCollapseRepliesOnly,
        )
        tile(
            "Collapse low-scoring comments",
            s.collapseBelowScore?.let { "Comments below $it points start collapsed" } ?: "Off",
            Icons.Rounded.UnfoldLess,
            onClick = launch {
                val choices = listOf<Int?>(null, 1, 0, -5, -10)
                pickOption(
                    choices.map { PickOption(it ?: Int.MIN_VALUE, if (it == null) "Off" else "Below $it points") },
                    s.collapseBelowScore ?: Int.MIN_VALUE,
                )?.let { ctrl.setCollapseBelowScore(it.takeIf { v -> v != Int.MIN_VALUE }) }
            },
        )
        // Collapsing AutoModerator and pinned bots (#202): here only, with the other collapse
        // options (it was also in Content filters, which read as a second, different switch).
        switch(
            "Collapse AutoModerator and pinned comments", "Start AutoModerator's comments, and every pinned comment (bots', mods' notes), collapsed",
            Icons.Outlined.SmartToy, filters.collapseAutoMod, app.contentFilters::setCollapseAutoMod,
        )
        switch(
            "Open threads collapsed",
            "Top-level comments show without their replies, each with a \"Show replies\" button",
            Icons.Rounded.UnfoldLess, s.collapseTopLevel, ctrl::setCollapseTopLevel,
        )
        switch(
            "Volume keys move between comments",
            "In a thread, volume down goes to the next top-level comment, volume up to the previous",
            Icons.AutoMirrored.Rounded.VolumeUp, s.volumeKeyNavigation, ctrl::setVolumeKeyNavigation,
        )
        switch("Swipe actions", "Swipe posts and comments sideways", Icons.Rounded.Swipe, s.swipeActions, ctrl::setSwipeActions)
        if (s.swipeActions) {
            tile(
                "Customize swipes",
                "Posts: ${s.swipePostStart.label} / ${s.swipePostEnd.label} · " +
                    "Comments: ${s.swipeCommentStart.label} / ${s.swipeCommentEnd.label}",
                leadingSpacer = true,
            ) { showSwipeSettings() }
        }
        switch(
            "Open links inside the app",
            "Web links open in an in-app browser tab instead of your browser app",
            Icons.Rounded.OpenInBrowser, s.inAppBrowser, ctrl::setInAppBrowser,
        )
        // Android's "Open by default" page for Ilay: where its links are turned on.
        tile(
            "Open reddit links in Ilay",
            "Reddit links can open in Ilay from Android's \"Open with\" chooser. Tap to make Ilay their default: " +
                "turn on its links under Open by default.",
            Icons.Rounded.Link,
        ) {
            runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }.onFailure { nav.showSnackbar("Couldn't open Android's settings: ${it.message}") }
        }
        divider("posts-threads")
        // The floating buttons in a thread.
        tile("Floating button in threads", s.threadFab.label, Icons.Outlined.ModeComment, onClick = launch {
            pickOption(ThreadFab.entries.map { PickOption(it, it.label) }, s.threadFab)?.let(ctrl::setThreadFab)
        })
        tile("Thread buttons position", s.threadFabPosition.label, Icons.Rounded.KeyboardArrowDown, onClick = launch {
            pickOption(ThreadFabPosition.entries.map { PickOption(it, it.label) }, s.threadFabPosition)?.let(ctrl::setThreadFabPosition)
        })
        switch(
            "Next comment button",
            "Jump to the next top-level comment in threads (long-press: the previous one)",
            Icons.Rounded.KeyboardArrowDown, s.threadJumpNext, ctrl::setThreadJumpNext,
        )
        switch(
            "Hide thread buttons while scrolling",
            "They step aside while your finger scrolls a thread and come back when it stops",
            Icons.Rounded.UnfoldLess, s.threadButtonsHideOnScroll, ctrl::setThreadButtonsHideOnScroll,
        )
        switch(
            "Reopen threads where you left off",
            "A thread you read before opens at the comment you were on, with Top to go back up",
            Icons.Rounded.History, s.resumeThreads, ctrl::setResumeThreads,
        )
        switch(
            "OP's comments button",
            "Show a button in threads to jump between comments by the original poster",
            Icons.Rounded.RecordVoiceOver, s.threadJumpOp, ctrl::setThreadJumpOp,
        )
        switch(
            "Your comments button",
            "Show a button in threads to jump between your own comments",
            Icons.Rounded.Person, s.threadJumpMine, ctrl::setThreadJumpMine,
        )
        switch(
            "New comments button",
            "In a thread you've read before, the \"X new\" button that steps through the comments added since",
            Icons.Rounded.FiberNew, s.threadJumpNew, ctrl::setThreadJumpNew,
        )
        switch(
            "Ask about this thread button",
            "Put questions about a thread to the AI. Shown once you've added an AI key",
            Icons.Outlined.Forum, s.threadAsk, ctrl::setThreadAsk,
        )
        switch(
            "OP and NEW badges",
            "Beside commenters' names: the post's author, and a dot on comments added since your last visit",
            Icons.Outlined.Label, s.commentBadges, ctrl::setCommentBadges,
        )
        switch(
            "User flairs in comments",
            "A commenter's flair in that community, beside their name",
            Icons.Outlined.Sell, s.userFlairsComments, ctrl::setUserFlairsComments,
        )
        switch(
            "User flairs on posts",
            "The poster's flair beside their name, on post cards and the post page",
            Icons.Outlined.Sell, s.userFlairsPosts, ctrl::setUserFlairsPosts,
        )
        divider("posts")

        // ---------------------------------------------------------------- Media
        section("Media")
        // Off, on Wi-Fi only, or always: the old switch plus the network (Reddit feedback).
        val autoplay = autoplayMode(s.autoplayMedia, s.autoplayWifiOnly)
        tile(
            "Autoplay videos",
            when (autoplay) {
                AutoplayMode.OFF -> "Off"
                AutoplayMode.WIFI -> "On Wi-Fi only: play videos${if (s.autoplaySound) "" else " muted"} as you scroll the feed"
                AutoplayMode.ALWAYS -> if (s.autoplaySound) "Play videos as you scroll the feed" else "Play videos muted as you scroll the feed"
            },
            Icons.Outlined.PlayCircleOutline,
            onClick = launch { pickOption(AutoplayMode.entries.map { PickOption(it, it.label) }, autoplay)?.let(ctrl::setAutoplayMode) },
        )
        if (s.autoplayMedia) {
            switch(
                "Autoplay with sound", "Feed videos start with sound; tap the speaker to mute one",
                Icons.AutoMirrored.Rounded.VolumeUp, s.autoplaySound, ctrl::setAutoplaySound,
            )
        }
        switch(
            "Open videos muted", "Full-screen videos start muted; tap the speaker for sound",
            Icons.AutoMirrored.Rounded.VolumeOff, s.viewerMuted, ctrl::setViewerMuted,
        )
        switch(
            "Open videos without controls", "Full-screen videos open showing just the video; tap it for the controls",
            Icons.Rounded.Fullscreen, s.viewerControlsHidden, ctrl::setViewerControlsHidden,
        )
        switch(
            "Loop videos", "Full-screen videos start over at the end. Off: they stop, with a replay button. GIFs always loop",
            Icons.Rounded.Repeat, s.loopVideos, ctrl::setLoopVideos,
        )
        switch("Blur NSFW media", "Tap to reveal blurred images", Icons.Rounded.BlurOn, s.blurNsfw, ctrl::setBlurNsfw)
        if (s.blurNsfw) {
            switch(
                "Also in NSFW communities", "Off: media isn't blurred while you're in a community marked NSFW",
                Icons.Rounded.BlurOn, s.blurNsfwInCommunities, ctrl::setBlurNsfwInCommunities,
            )
        }
        switch(
            "Data-saver thumbnails", "Load smaller preview images in feeds (faster, less data)",
            Icons.Outlined.Image, s.midResThumbnails, ctrl::setMidResThumbnails,
        )
        add(Entry("mediaFolder", "Save media to folder gallery") { MediaFolderSettingRow() })
        divider("media")

        // ---------------------------------------------------------------- Notifications
        section("Notifications")
        switch(
            "Inbox notifications",
            "Check for replies & messages in the background and notify you. Ilay checks Reddit itself, on a schedule.",
            Icons.Outlined.NotificationsActive, s.notifyInbox,
        ) { v -> scope.launch { toggleInboxNotifications(v) } }
        // How often (#188): less often saves battery and Reddit requests.
        if (s.notifyInbox) {
            val every = listOf(15, 30, 60, 180, 360).map { PickOption(it, InboxNotifications.intervalLabel(it)) }
            tile("Check every", InboxNotifications.intervalLabel(s.inboxCheckMinutes), Icons.Outlined.Schedule, onClick = launch {
                pickOption(every, s.inboxCheckMinutes)?.let {
                    ctrl.setInboxCheckMinutes(it)
                    app.inbox.registerPolling()
                }
            })
        }
        switch(
            "Open Reddit app notifications in Ilay",
            when {
                !s.redditAppNotifications -> "Replaces the official Reddit app's notifications with Ilay's, which open here. Needs notification access."
                redditAccess -> "Reddit app notifications now open in Ilay"
                else -> "Needs notification access: turn on Ilay in the next screen. If Android says \"Restricted setting\", open Ilay's App info → ⋮ → Allow restricted settings, then try again."
            },
            Icons.Outlined.NotificationsActive, s.redditAppNotifications && redditAccess,
        ) { v -> scope.launch { toggleRedditAppNotifications(v) } }
        tile("Notification activity", "What Ilay notified you about, what it couldn't, and why · Check now", Icons.Outlined.History) {
            nav.push(Route.NotificationActivity)
        }
        divider("notifications")

        // ---------------------------------------------------------------- Translation
        section("Translation")
        tile(
            "Second language",
            s.translateSecondLanguage.ifEmpty { null }?.let { "Translate also offers ${Translate.languageName(it)}" }
                ?: "Off: Translate offers your phone's language only",
            Icons.Rounded.Translate,
            onClick = launch {
                // A code typed before (pt-BR, yue…) stays in the list.
                val codes = (TRANSLATE_LANGUAGES + listOf(s.translateSecondLanguage).filter { it.isNotEmpty() })
                    .distinct().filter { it != Translate.primary }
                val options = listOf(PickOption("", "Off")) +
                    codes.map { PickOption(it, Translate.languageName(it), it.takeIf { c -> c !in TRANSLATE_LANGUAGES }) }.sortedBy { it.label } +
                    PickOption(OTHER_LANGUAGE, "Other…", "Type a language code, e.g. pt-BR, yue, zh-Hant")
                val picked = pickOption(options, s.translateSecondLanguage) ?: return@launch
                if (picked != OTHER_LANGUAGE) return@launch ctrl.setTranslateSecondLanguage(picked)
                val r = textDialog(
                    "Language code", initial = s.translateSecondLanguage.takeIf { it !in TRANSLATE_LANGUAGES }.orEmpty(),
                    hint = "e.g. pt-BR",
                    note = "A language code (ISO 639), with a region or script if you want one: pt-BR, es-MX, zh-Hant, yue.",
                ) as? TextResult.Save ?: return@launch
                val code = Translate.normalizeLanguageCode(r.text)
                    ?: return@launch nav.showSnackbar("\"${r.text.trim()}\" isn't a language code. Try one like pt-BR or yue.")
                if (code == Translate.primary) return@launch nav.showSnackbar("That's your phone's language: Translate always offers it.")
                ctrl.setTranslateSecondLanguage(code)
                // The phone translates only its own list of languages: the rest go to the translation service.
                if (!Translate.phoneCanTranslateInto(context, code)) {
                    nav.showSnackbar(
                        if (Translate.serviceReady()) "Your phone can't translate into ${Translate.languageName(code)}: your translation service will."
                        else "Your phone can't translate into ${Translate.languageName(code)}. Set up a translation service below for it.",
                    )
                }
            },
        )
        switch(
            "Auto-translate posts",
            "Posts in another language open translated",
            Icons.Rounded.Translate, s.autoTranslate, ctrl::setAutoTranslate,
        )
        switch(
            "Auto-translate titles in feeds",
            "Titles in another language, as they come on screen. What your phone can't translate goes to your translation service, which may charge for it",
            Icons.Outlined.Title, s.autoTranslateTitles, ctrl::setAutoTranslateTitles,
        )
        if ((s.autoTranslate || s.autoTranslateTitles) && s.translateSecondLanguage.isNotEmpty() && !Translate.sameLanguage(s.translateSecondLanguage, Translate.primary)) {
            val into = listOf(PickOption(false, Translate.languageName(Translate.primary), "Your phone's language"), PickOption(true, Translate.languageName(s.translateSecondLanguage), "Your second language"))
            tile("Auto-translate into", into.first { it.value == s.autoTranslateSecond }.label, Icons.Rounded.Translate, onClick = launch {
                pickOption(into, s.autoTranslateSecond)?.let(ctrl::setAutoTranslateSecond)
            })
        }
        tile(
            "Translation service",
            (when (s.translateService) { "azure" -> "Azure Translator"; "deepl" -> "DeepL"; else -> "Your AI service" }) +
                " · for languages your phone can't translate",
            Icons.Outlined.Dns,
            onClick = launch {
                pickOption(
                    listOf(
                        // Whatever AI summaries use: OpenAI, or any OpenAI-compatible base URL (#299).
                        PickOption(
                            "openai", "Your AI service",
                            "Your AI summaries key and base URL: OpenAI, or an OpenAI-compatible one like Grok, Groq or Gemini; each translation costs a little",
                        ),
                        PickOption("azure", "Azure Translator", "Your Azure key; 2 million characters a month free"),
                        PickOption("deepl", "DeepL", "Your DeepL API key"),
                    ),
                    s.translateService,
                )?.let(ctrl::setTranslateService)
            },
        )
        // Its key is the AI summaries' one, on the AI page: a way there, as Azure and DeepL have
        // their key here (r/IlayFR: "the 1st one is ticked but there is no set up option").
        if (s.translateService == "openai") {
            tile(
                "AI key",
                if (aiKeySet) "Set · change it in Settings › AI" else "Add your AI key in Settings › AI to translate with it",
                Icons.Outlined.Key,
                onClick = { nav.push(Route.SettingsSection("AI")) },
            )
        }
        if (s.translateService == "azure") {
            tile(
                "Azure Translator key",
                if (azureKeySet) "Key set — tap to change or remove" else "Add your Translator resource's key",
                Icons.Outlined.Key,
                onClick = launch {
                    val r = textDialog(
                        "Azure Translator key", secret = true, removable = azureKeySet,
                        note = "Stored securely on this device (never in backups). Translations send the text to Microsoft.",
                    ) ?: return@launch
                    when (r) {
                        TextResult.Remove -> app.secureStore.saveAzureTranslatorKey(null)
                        is TextResult.Save -> if (r.text.isNotBlank()) app.secureStore.saveAzureTranslatorKey(r.text.trim())
                    }
                    secureVersion++
                },
            )
            tile("Azure region", s.azureRegion.ifEmpty { "Global" }, Icons.Rounded.Link, onClick = launch {
                val r = textDialog(
                    "Azure region", initial = s.azureRegion, hint = "e.g. westeurope",
                    note = "Your Translator resource's location. Leave empty for a global resource.",
                ) as? TextResult.Save ?: return@launch
                ctrl.setAzureRegion(r.text.trim())
            })
        }
        if (s.translateService == "deepl") {
            tile(
                "DeepL key",
                if (deeplKeySet) "Key set — tap to change or remove" else "Add your DeepL API key (deepl.com › API)",
                Icons.Outlined.Key,
                onClick = launch {
                    val r = textDialog(
                        "DeepL key", secret = true, removable = deeplKeySet,
                        note = "Stored securely on this device (never in backups). Translations send the text to DeepL.",
                    ) ?: return@launch
                    when (r) {
                        TextResult.Remove -> app.secureStore.saveDeeplKey(null)
                        is TextResult.Save -> if (r.text.isNotBlank()) app.secureStore.saveDeeplKey(r.text.trim())
                    }
                    secureVersion++
                },
            )
        }
        // Translations already made: reopened threads show them at once, without asking the service again.
        tile(
            "Clear translation cache",
            translationBytes?.let { b ->
                (if (b < 1 shl 20) "${(b + 1023) / 1024} KB" else "%.1f MB".format(b / 1048576.0)) +
                    " of saved translations · threads you reopen show them at once"
            },
            Icons.Rounded.Cached,
            onClick = launch {
                withContext(Dispatchers.IO) { Translate.cache.clear() }
                translationBytes = 0
                nav.showSnackbar("Translation cache cleared")
            },
        )
        divider("translation")

        // ---------------------------------------------------------------- AI
        section("AI")
        // With a custom endpoint the key is that provider's (Groq, OpenRouter, a LiteLLM key…).
        val keyLabel = if (s.aiUseCustomUrl) "API key" else "OpenAI API key"
        tile(
            keyLabel,
            if (aiKeySet) "Key set — tap to change or remove" else "Add a key to enable thread summaries",
            Icons.Outlined.Key,
            onClick = launch {
                val r = textDialog(
                    keyLabel, hint = if (s.aiUseCustomUrl) "Your provider's API key" else "sk-…", secret = true, removable = aiKeySet,
                    note = "Stored securely on this device (never in backups). Summaries send the thread text to your AI endpoint.",
                ) ?: return@launch
                when (r) {
                    TextResult.Remove -> app.secureStore.saveOpenaiKey(null)
                    is TextResult.Save -> if (r.text.isNotBlank()) app.secureStore.saveOpenaiKey(r.text.trim())
                }
                secureVersion++
            },
        )
        tile("Model", s.aiModel, Icons.Outlined.SmartToy, enabled = aiKeySet, onClick = launch {
            // The presets are OpenAI's; any other provider's model is typed in.
            val presets = (AI_MODELS + listOfNotNull(s.aiModel.takeIf { it !in AI_MODELS })).map { PickOption(it, it) }
            val picked = pickOption(presets + PickOption(CUSTOM_MODEL, "Custom model…", "Type your provider's model ID"), s.aiModel)
                ?: return@launch
            if (picked != CUSTOM_MODEL) return@launch ctrl.setAiModel(picked)
            val r = textDialog(
                "Model ID", initial = s.aiModel, hint = "e.g. llama-3.3-70b-versatile",
                note = "Exactly as your provider names it.",
            ) as? TextResult.Save ?: return@launch
            if (r.text.isNotBlank()) ctrl.setAiModel(r.text.trim())
        })
        tile(
            "Summary style",
            SummaryPrompts.resolve(s.aiSummaryStyle, s.aiSummaryPrompt, s.aiPrompts).name,
            Icons.Rounded.AutoAwesome, enabled = aiKeySet,
            onClick = launch { pickSummaryStyle() },
        )
        // Your own summary prompts (and copies of the built-in ones), kept in backups.
        tile(
            "My prompts",
            when (s.aiPrompts.size) {
                0 -> "Write your own summary styles, or copy and change a built-in one"
                1 -> "1 prompt · add, edit or delete"
                else -> "${s.aiPrompts.size} prompts · add, edit or delete"
            },
            Icons.Rounded.Edit, enabled = aiKeySet,
            onClick = launch { manageMyPrompts() },
        )
        tile(
            "Summary language",
            SUMMARY_LANGUAGES.firstOrNull { it.first == s.aiSummaryLanguage }?.second ?: s.aiSummaryLanguage,
            Icons.Rounded.Translate, enabled = aiKeySet,
            onClick = launch {
                pickOption(SUMMARY_LANGUAGES.map { PickOption(it.first, it.second) }, s.aiSummaryLanguage)
                    ?.let(ctrl::setAiSummaryLanguage)
            },
        )
        tile(
            "Max thread size",
            "${(s.aiMaxChars / 1000.0).roundToInt()}k characters (~${(s.aiMaxChars / 4000.0).roundToInt()}k tokens)",
            Icons.Rounded.Straighten, enabled = aiKeySet,
            onClick = launch {
                pickOption(
                    listOf(50_000, 100_000, 200_000, 400_000).map {
                        PickOption(it, "${it / 1000}k characters", "~${(it / 4000.0).roundToInt()}k tokens")
                    },
                    s.aiMaxChars,
                )?.let(ctrl::setAiMaxChars)
            },
        )
        switch(
            "Custom API base URL", "Advanced — use an OpenAI-compatible endpoint (e.g. Groq, OpenRouter, LiteLLM)",
            Icons.Rounded.Dns, s.aiUseCustomUrl, ctrl::setAiUseCustomUrl,
        )
        if (s.aiUseCustomUrl) {
            tile("API base URL", s.aiBaseUrl, Icons.Rounded.Link, onClick = launch {
                val r = textDialog(
                    "API base URL", initial = s.aiBaseUrl, hint = "https://api.groq.com/openai/v1", keyboardType = KeyboardType.Uri,
                    note = "With or without /v1, as your provider shows it. Then set the Model to one of theirs.",
                ) as? TextResult.Save ?: return@launch
                if (r.text.isNotBlank()) ctrl.setAiBaseUrl(r.text.trim())
            })
        }
        divider("ai")

        // ---------------------------------------------------------------- Data & storage
        section("Data & storage")
        switch(
            "Recently visited", "List the subreddits you opened last on Explore and in the side bar",
            Icons.Rounded.History, s.showRecentlyVisited, ctrl::setShowRecentlyVisited,
        )
        // Its two options, only while it's on.
        if (s.showRecentlyVisited && s.trackHistory) {
            // Like Sync for Reddit's: the subreddits you open most stay on top (#92).
            tile(
                "Recently visited order", if (s.recentSubsByVisits) "Most visited first" else "Most recent first", Icons.Rounded.History,
                onClick = launch {
                    pickOption(
                        listOf(PickOption(false, "Most recent first"), PickOption(true, "Most visited first", "The subreddits you open most stay on top")),
                        s.recentSubsByVisits,
                    )?.let(ctrl::setRecentSubsByVisits)
                },
            )
            // How many it lists (#334): it remembers up to 100.
            tile(
                "Recently visited shown", recentShownLabel(s.recentSubsShown), Icons.Rounded.History,
                onClick = launch {
                    pickOption(RecentShownChoices.map { PickOption(it, recentShownLabel(it)) }, s.recentSubsShown)?.let(ctrl::setRecentSubsShown)
                },
            )
        }
        switch("Offline cache", "Show the last loaded content when offline", Icons.Rounded.CloudOff, s.offlineCache, ctrl::setOfflineCache)
        switch(
            "Cache subscriptions", "Keep your subreddit list in memory to speed up \"For You\"",
            Icons.Outlined.Dns, s.subsCacheEnabled, ctrl::setSubsCacheEnabled,
        )
        tile("Subscriptions cache time", "${s.subsCacheMinutes} minutes", Icons.Outlined.Timer, enabled = s.subsCacheEnabled, onClick = launch {
            pickOption(listOf(5, 10, 30, 60).map { PickOption(it, "$it minutes") }, s.subsCacheMinutes)
                ?.let(ctrl::setSubsCacheMinutes)
        })
        tile("Image cache size", "Up to ${s.imageCacheMb} MB · after restarting Ilay", Icons.Outlined.Image, onClick = launch {
            pickOption(listOf(256, 512, 1024, 2048).map { PickOption(it, "$it MB") }, s.imageCacheMb)
                ?.let(ctrl::setImageCacheMb)
        })
        tile("Video cache size", "Up to ${s.videoCacheMb} MB · after restarting Ilay", Icons.Outlined.VideoLibrary, onClick = launch {
            pickOption(listOf(100, 200, 500, 1000).map { PickOption(it, "$it MB") }, s.videoCacheMb)
                ?.let(ctrl::setVideoCacheMb)
        })
        tile("Clear cache", cacheBytes?.let { "${it shr 20} MB of saved pages, images and videos" }, Icons.Rounded.Cached, onClick = launch {
            app.client.clearCache()
            withContext(Dispatchers.IO) {
                SingletonImageLoader.get(context).let { it.memoryCache?.clear(); it.diskCache?.clear() }
                clearVideoCache(context)
                cacheBytes = context.cacheDir.walk().filter { it.isFile }.sumOf { it.length() }
            }
            nav.showSnackbar("Cache cleared")
        })
        tile("Back up data", "Export settings, For You model & history (no login/keys)", Icons.Rounded.Backup) {
            val folder = backupFolder
            if (folder != null) scope.launch { backupData(context, folder) }
            else runCatching { pickBackupFolder.launch(null) }.onFailure { scope.launch { backupData(context, null) } }
        }
        tile("Backup folder", backupFolder?.let(::folderLabel) ?: "Chosen on your first backup", Icons.Outlined.Folder) {
            runCatching { pickBackupFolder.launch(backupFolder) }.onFailure { nav.showSnackbar("Couldn't open the folder picker: ${it.message}") }
        }
        tile("Restore data", "Import a backup file", Icons.Rounded.Restore) {
            runCatching { pickBackup.launch(arrayOf("application/json", "application/octet-stream", "text/*")) }
                .onFailure { nav.showSnackbar("Restore failed: ${it.message}") }
        }
        divider("data")

        // ---------------------------------------------------------------- Account
        section("Account")
        tile(
            "Login method",
            if (web) "Website session (no API key) — unofficial" else "Reddit API key: Reddit is ending these in 2027",
            if (web) Icons.Rounded.Public else Icons.Rounded.Api,
            onClick = launch { showLoginMethodInfo(web) },
        )
        // Reddit is ending API keys: the way off one, as on the Posts tab's card.
        val username = (session as? SessionState.LoggedIn)?.session?.username
        if (authMode == "oauth" && !username.isNullOrEmpty()) {
            tile(
                "Switch to website sign-in",
                "Reddit is ending API keys: from January 12, 2027, fully in March 2027. Your settings and history stay.",
                Icons.Rounded.Public,
            ) { ApiKeyNotice.switchToWebsite(nav) }
        }
        if (web) {
            tile("Reddit account settings", "Reddit's own settings: Home recommendations, notifications, muted communities", Icons.Rounded.ManageAccounts) {
                nav.push(Route.RedditWeb(RedditWeb.SETTINGS, "Reddit settings"))
            }
        }
        switch(
            "App lock",
            if (AppLock.available) "Your phone's fingerprint, face or PIN to open Ilay, and again after a minute away"
            else "Set up a screen lock on your phone first",
            Icons.Outlined.Lock, s.appLock,
            // Turning it on asks once: it shows that unlocking works here.
            if (!AppLock.available && !s.appLock) null else { on ->
                if (!on) ctrl.setAppLock(false)
                else context.findActivity()?.askToUnlock("Turn on App lock") { ok ->
                    if (ok) {
                        AppLock.unlock()
                        ctrl.setAppLock(true)
                    }
                }
            },
        )
        tile(
            "Giphy API key",
            if (giphyKeySet) "Key set — tap to change or remove" else "Optional — enables the GIF picker",
            Icons.Rounded.Gif,
            onClick = launch {
                val r = textDialog("Giphy API key", secret = true, removable = giphyKeySet, note = "Stored securely on this device (never in backups).")
                    ?: return@launch
                when (r) {
                    TextResult.Remove -> app.secureStore.saveGiphyKey(null)
                    is TextResult.Save -> if (r.text.isNotBlank()) app.secureStore.saveGiphyKey(r.text.trim())
                }
                secureVersion++
            },
        )
        // Only the Full bar has a search bar to replace.
        if (s.topBarMode == TopBarMode.FULL) {
            switch(
                "Show API usage instead of search",
                "Replace the search bar on the Posts screen with your live Reddit API rate-limit usage",
                Icons.Rounded.Speed, s.showApiUsage, ctrl::setShowApiUsage,
            )
        }
        add(Entry("rateLimit", "API usage") { RateLimitTile() })
        tile(
            "Sign out and delete keys", "Signs you out of every account and deletes your saved keys. History and settings stay", Icons.Rounded.DeleteForever,
            titleColor = cs.error, iconTint = cs.error,
            onClick = launch {
                if (confirmDialog(
                        "Sign out and delete keys?",
                        "This signs you out of every account on this device and deletes your saved keys (AI, Giphy, Azure, DeepL, a Reddit client ID). Your history and settings stay. You'll need to sign in and add the keys again.",
                        "Sign out",
                    )
                ) {
                    app.secureStore.clearAll()
                    app.client.clearCache()
                    app.session.logout()
                }
            },
        )
        divider("account")

        // ---------------------------------------------------------------- About
        section("About")
        tile("What's new", "Ilay ${BuildConfig.VERSION_NAME} · what changed in each release", Icons.Rounded.NewReleases) { nav.push(Route.WhatsNew) }
        switch("Check for updates", "Check GitHub releases on launch", Icons.Rounded.SystemUpdate, s.checkUpdates, ctrl::setCheckUpdates)
        if (s.checkUpdates) {
            switch("Once a week at most", "Check on launch no more than once every 7 days", Icons.Rounded.SystemUpdate, s.updateCheckWeekly, ctrl::setUpdateCheckWeekly)
        }
        switch("Install updates in the app", "Ilay downloads the update and Android installs it; off: download it in your browser", Icons.Rounded.SystemUpdate, s.installUpdatesInApp, ctrl::setInstallUpdatesInApp)
        tile("Check now", icon = Icons.Rounded.Update, onClick = launch { checkUpdatesNow() })
        switch(
            "Send anonymous usage stats and crash reports",
            "Screens used, load times, errors and crashes, to Ilay's own server. Never your account or what you read",
            Icons.Outlined.Insights, s.analytics, ctrl::setAnalytics,
        )
        val inSub = com.bennybar.luli_for_reddit.feature.home.inIlaySubreddit()
        tile(
            "r/${com.bennybar.luli_for_reddit.feature.home.ILAY_SUBREDDIT}",
            if (inSub) "Ilay's subreddit: news, help and ideas. You're in" else "Ilay's subreddit: news, help and ideas. Tap to join",
            Icons.Outlined.Forum,
            onClick = launch { com.bennybar.luli_for_reddit.feature.home.joinIlaySubreddit() },
        )
        tile("Content & conduct policy", icon = Icons.Rounded.Gavel) { nav.push(Route.Policy) }
        tile("Open-source licenses", "Fonts: Google Sans, Plus Jakarta Sans, Unbounded (SIL OFL 1.1)", Icons.Rounded.Description, onClick = launch {
            val text = withContext(Dispatchers.IO) {
                fun read(f: String) = runCatching { context.assets.open(f).bufferedReader().use { it.readText() } }.getOrDefault("")
                "Google Sans\n\n" + read("OFL-GoogleSans.txt") + "\n\nPlus Jakarta Sans, Unbounded\n\n" + read("OFL.txt")
            }
            infoDialog("Licenses", text)
        })
        tile("Version", RedditConstants.APP_VERSION, Icons.Rounded.Info)
    }

    val q = query.trim().lowercase()
    val sections = all.map { it.key }.filter { it.startsWith("h:") }
    val shown = when {
        q.isNotEmpty() -> all.filter { it.search?.lowercase()?.contains(q) == true }
        // One section's rows.
        section != null -> all.dropWhile { it.key != "h:$section" }.drop(1).takeWhile { !it.key.startsWith("h:") }
        // The main page.
        else -> buildList {
            SETTINGS_CATEGORIES.forEachIndexed { i, group ->
                if (i > 0) add(Entry("d:group$i", null) { Spacer(Modifier.height(12.dp)) })
                for ((title, subtitle, icon) in group) {
                    if ("h:$title" !in sections) continue
                    add(Entry("c:$title", null) { CategoryTile(title, subtitle, icon, i) { nav.push(Route.SettingsSection(title)) } })
                }
            }
        }
    }

    // Rows sit in rounded containers, joined until a gap ("d:"): a row's outer
    // corners are round only where the container starts or ends (#68).
    val rowOf = @Composable { rows: List<Entry>, i: Int ->
        val e = rows[i]
        if (e.key.startsWith("d:")) {
            e.content()
        } else {
            val first = rows.getOrNull(i - 1)?.key?.startsWith("d:") != false
            val last = rows.getOrNull(i + 1)?.key?.startsWith("d:") != false
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = if (last) 0.dp else 2.dp)
                    .groupRowClip(first, last)
                    .background(cs.surfaceContainerLow),
            ) { e.content() }
        }
    }
    val row = @Composable { i: Int -> rowOf(shown, i) }

    val searchField = @Composable {
        TextField(
            value = query,
            onValueChange = { ownQuery = it },
            singleLine = true,
            placeholder = { Text("Search settings") },
            leadingIcon = { Icon(SearchIcon, null) },
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceContainerHigh,
                unfocusedContainerColor = cs.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
        )
    }
    val noResults = @Composable {
        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Text("No settings found") }
    }

    previewGroup?.let { group ->
        // The sample at true size on top, the group's own options under it: each change shows
        // at once. Built here, in the list's composition, so the rows see the live settings.
        val rows = all.dropWhile { it.key != group }.drop(1).takeWhile { !it.key.startsWith("d:sub-") && !it.key.startsWith("h:") }
        ModalBottomSheet(
            onDismissRequest = { previewGroup = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            AppearancePreview(APPEARANCE_PREVIEWS.getValue(group))
            HorizontalDivider(color = cs.outlineVariant)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 24.dp)) {
                rows.indices.forEach { rowOf(rows, it) }
            }
        }
    }
    if (embedded) {
        Column(modifier) {
            if (section == null) searchField()
            shown.indices.forEach { row(it) }
            if (q.isNotEmpty() && shown.isEmpty()) noResults()
        }
    } else {
        LazyColumn(modifier.fillMaxSize(), state = listState, contentPadding = contentPadding) {
            if (section == null && barSearch == null) item(key = "search") { searchField() }
            items(shown.size, key = { shown[it].key }) { row(it) }
            if (q.isNotEmpty() && shown.isEmpty()) item(key = "none") { noResults() }
            item(key = "bottom") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

private suspend fun pickAppIcon(current: AppIcon): AppIcon? = Overlays.show { done ->
    OverlaySheet<AppIcon>(done) { close ->
        Text(
            "App icon",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        )
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            for (icon in AppIcon.entries) {
                val selected = icon == current
                Column(
                    Modifier.clip(RoundedCornerShape(20.dp)).clickable { close(icon) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        Modifier.border(
                            width = 3.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = CircleShape,
                        ).padding(5.dp),
                    ) { AppIconPreview(icon, 56.dp) }
                    Text(
                        icon.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        Text(
            "Your home screen shows the new icon after a few seconds.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RateLimitTile() {
    val rl by app.rateLimit.collectAsStateWithLifecycle()
    SettingTile(
        "API usage",
        rl?.let { "${it.used}/${it.total} used this window · resets in ${it.secondsLeft()}s" }
            ?: "Reddit allows roughly 100 requests/minute. No data yet.",
        Icons.Rounded.Speed,
    )
}

/** "Save media to" sheet: true = gallery, false = choose a folder, null = dismissed. */

/**
 * Settings → Top bar menu (#108): which buttons [mode]'s menu panel shows, and their
 * order. Every change applies at once; Settings can't be hidden, so it's never a dead end.
 */
private fun showTopBarMenuSettings(mode: TopBarMode) {
    Overlays.launch { dismiss ->
        OverlaySheet<Unit>(done = { dismiss() }) { _ ->
            val s by app.settings.state.collectAsStateWithLifecycle()
            val entries = s.topBarMenu(mode)
            Text(
                "Top bar menu",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp),
            )
            Text(
                if (mode == TopBarMode.EXPANDABLE) "The panel the ⋯ button opens" else "The panel your profile picture opens",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp),
            )
            ReorderGroup(entries, { it.item }, { app.settings.setTopBarMenu(mode, it) }) { e, handle ->
                val always = e.item == TopBarMenuItem.SETTINGS
                SettingTile(
                    e.item.label,
                    when {
                        always -> "Always shown"
                        e.item == TopBarMenuItem.PROFILE -> "When signed in"
                        else -> null
                    },
                    e.item.icon,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                thumbContent = switchThumb(e.shown),
                                checked = e.shown,
                                enabled = !always,
                                onCheckedChange = { on ->
                                    app.settings.setTopBarMenu(mode, entries.map { if (it.item == e.item) it.copy(shown = on) else it })
                                },
                            )
                            handle()
                        }
                    },
                )
            }
            TextButton(
                onClick = { app.settings.setTopBarMenu(mode, null) },
                modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 12.dp),
            ) { Text("Reset to default") }
        }
    }
}

/** Picks what each swipe direction does, for posts and for comments. */
private fun showSwipeSettings() {
    Overlays.launch { dismiss ->
        OverlaySheet<Unit>(done = { dismiss() }) { _ ->
            val s by app.settings.state.collectAsStateWithLifecycle()
            // "Right"/"left" as the user sees them; mirrored in RTL languages.
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val startLabel = if (rtl) "Swipe left" else "Swipe right"
            val endLabel = if (rtl) "Swipe right" else "Swipe left"

            @Composable
            fun SwipeRow(label: String, key: String, value: SwipeAction, forPosts: Boolean) {
                val options = SwipeAction.entries.filter {
                    if (forPosts) it != SwipeAction.COLLAPSE
                    else it != SwipeAction.HIDE && it != SwipeAction.DISMISS && it != SwipeAction.HIDE_SUB
                }
                var open by remember { mutableStateOf(false) }
                SettingTile(label, trailing = {
                    Box {
                        TextButton(onClick = { open = true }) {
                            Icon(value.icon, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(value.label)
                            Icon(Icons.Rounded.ExpandMore, null)
                        }
                        PickOneMenu(open, { open = false }, options.map { it to it.label }, value, { a -> app.settings.setSwipeAction(key, a) }, icon = { it.icon })
                    }
                })
            }

            SectionHeader("Posts")
            SwipeRow(startLabel, "swipePostStart", s.swipePostStart, true)
            SwipeRow(endLabel, "swipePostEnd", s.swipePostEnd, true)
            SectionHeader("Comments")
            SwipeRow(startLabel, "swipeCommentStart", s.swipeCommentStart, false)
            SwipeRow(endLabel, "swipeCommentEnd", s.swipeCommentEnd, false)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** Amber for Reddit Home's caution (readable on light and dark surfaces). */
@Composable
internal fun homeAmber(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() > 0.5f) Color(0xFF9A6700) else Color(0xFFFFC94D)

/** What Reddit Home is (unofficial, can break) before turning it on. True to turn it on. */
internal suspend fun confirmRedditHome(): Boolean = Overlays.show<Boolean> { done ->
    val amber = homeAmber()
    AlertDialog(
        onDismissRequest = { done(false) },
        icon = { Icon(Icons.Rounded.WarningAmber, null, Modifier.size(40.dp), tint = amber) },
        title = { Text("About Reddit Home", textAlign = TextAlign.Center) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val body = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp)
                Text(
                    "Reddit Home shows your real reddit.com Home feed. Ilay loads reddit.com in a hidden browser " +
                        "with your website sign-in and reads which posts it shows.",
                    style = body,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "• Unofficial: Reddit's terms don't allow automated use of its site, so use it at your own discretion.",
                    style = body,
                )
                Spacer(Modifier.height(6.dp))
                Text("• It can stop working when Reddit changes its site. Ilay then shows For You.", style = body)
                Spacer(Modifier.height(6.dp))
                Text("• Website sign-in only; it talks only to reddit.com.", style = body)
            }
        },
        dismissButton = { TextButton(onClick = { done(false) }) { Text("Cancel") } },
        confirmButton = { Button(onClick = { done(true) }) { Text("Turn on") } },
    )
} == true

private suspend fun showLoginMethodInfo(isWeb: Boolean) = infoDialog(
    "Login method",
    if (isWeb) {
        "You're signed in with a website session (no API key).\n\n" +
            "This isn't Reddit's official API. It can stop working if Reddit changes their site, and Reddit may " +
            "consider it against their usage policy and restrict or ban accounts that use it. Use at your own risk.\n\n" +
            "Reddit stopped issuing API keys and is ending them in 2027, so this is the way to sign in to Ilay."
    } else {
        "You're signed in with your own Reddit API key.\n\n" +
            "Reddit is ending API keys: from January 12, 2027 it starts turning them off, and in March 2027 they stop " +
            "completely. Switch to the website sign-in (Settings → Account) to keep using Ilay; your settings, history " +
            "and drafts stay."
    },
)

private suspend fun toggleRedditAppNotifications(enable: Boolean) {
    app.settings.setRedditAppNotifications(enable)
    if (!enable) return
    if (!app.inbox.requestPermission()) {
        app.navigatorOrNull?.showSnackbar("Notification permission denied. Enable it in system settings.")
        app.settings.setRedditAppNotifications(false)
        return
    }
    val ctx = app.context
    if (!RedditAppNotifications.hasAccess(ctx)) ctx.startActivity(RedditAppNotifications.accessSettingsIntent(ctx))
}

private suspend fun toggleInboxNotifications(enable: Boolean) {
    val nav = app.navigatorOrNull
    if (!enable) {
        app.settings.setNotifyInbox(false)
        app.inbox.cancelPolling()
        return
    }
    if (!app.inbox.requestPermission()) {
        nav?.showSnackbar("Notification permission denied. Enable it in system settings to get inbox alerts.")
        return
    }
    app.settings.setNotifyInbox(true)
    // Prime the "seen" set with current unread so turning this on doesn't fire a
    // notification for every pre-existing item, then start the periodic poll.
    runCatching { app.inbox.pollInbox(notify = false) }
    app.inbox.registerPolling()
    nav?.showSnackbar("Inbox notifications on. Reddit is checked about every ${InboxNotifications.intervalLabel(app.settings.value.inboxCheckMinutes)}.")
}

private suspend fun checkUpdatesNow() {
    val nav = app.navigatorOrNull ?: return
    nav.showSnackbar("Checking…")
    val info = UpdateChecker.check()
    if (info == null) {
        nav.showSnackbar("You're on the latest version (${RedditConstants.APP_VERSION}).")
        return
    }
    nav.snackbar.currentSnackbarData?.dismiss()
    val download = Overlays.show<Boolean> { done ->
        AlertDialog(
            onDismissRequest = { done(false) },
            title = { Text("Update available — v${info.version}") },
            text = { UpdateNoticeText("A newer version is available on GitHub.", info.notes) },
            dismissButton = { TextButton(onClick = { done(false) }) { Text("Later") } },
            confirmButton = { Button(onClick = { done(true) }) { Text(updateButtonLabel()) } },
        )
    } == true
    if (download) getUpdate(nav.context, info)
}

private const val BACKUP_FOLDER = "backupFolderUri"

/** The backup folder picked before, while Ilay may still write there. */
private fun backupFolder(context: Context): Uri? {
    val uri = app.prefs.getString(BACKUP_FOLDER)?.let(Uri::parse) ?: return null
    return uri.takeIf { u -> context.contentResolver.persistedUriPermissions.any { it.uri == u && it.isWritePermission } }
}

/** "Download/Ilay" from a picked folder's tree id ("primary:Download/Ilay"). */
private fun folderLabel(uri: Uri): String =
    runCatching { DocumentsContract.getTreeDocumentId(uri).substringAfter(':').ifEmpty { "Internal storage" } }.getOrDefault(uri.toString())

/**
 * Writes the prefs backup into [folder] as `ilay-backup-<date>.json` (#116); without
 * one (no folder picker on the device), shares it as `ilay-backup.json` instead.
 */
private suspend fun backupData(context: Context, folder: Uri?) {
    try {
        val json = Backup.export(app.prefs)
        if (folder != null) {
            val name = "ilay-backup-${java.text.SimpleDateFormat("yyyy-MM-dd-HHmm", java.util.Locale.US).format(java.util.Date())}.json"
            withContext(Dispatchers.IO) {
                val dir = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
                val doc = DocumentsContract.createDocument(context.contentResolver, dir, "application/json", name)
                    ?: throw java.io.IOException("Couldn't create the file")
                context.contentResolver.openOutputStream(doc)!!.use { it.write(json.toByteArray()) }
            }
            app.navigatorOrNull?.showSnackbar("Backed up to ${folderLabel(folder)}/$name")
            return
        }
        val file = withContext(Dispatchers.IO) {
            File(context.cacheDir, "ilay-backup.json").apply { writeText(json) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Ilay backup")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        app.navigatorOrNull?.showSnackbar("Backup failed: ${e.message ?: e}")
    }
}

internal suspend fun restoreData(context: Context, uri: Uri) {
    try {
        val text = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
        } ?: return
        val n = Backup.import(app.prefs, text)
        reloadLocalData()
        infoDialog("Restore complete", "Imported $n settings. Restart Ilay to apply everything.", close = "OK")
    } catch (e: Exception) {
        app.navigatorOrNull?.showSnackbar("Restore failed: ${e.message ?: e}")
    }
}

/**
 * Re-reads everything a restore may have changed: settings, every per-account
 * store, and the session. ([com.bennybar.luli_for_reddit.AppContainer.start]
 * must not run twice, so this reloads the stores directly.)
 */
internal fun reloadLocalData() {
    app.settings.reload()
    // A restored icon choice only takes effect once its launcher entry is switched.
    AppIcon.apply(app.context, AppIcon.parse(app.settings.value.appIcon))
    val user = app.session.username
    listOf(
        app.postOverrides, app.commentVotes, app.redditNotifications, app.hiddenPosts, app.dismissedPosts, app.hiddenHomeSubs, app.summaries, app.history, app.threadVisits, app.contentFilters,
        app.offline, app.feed, app.post, app.forYou, app.inbox, app.media,
    ).forEach { it.onUserChanged(user) }
    app.session.reload()
}

/** "Keep feed for" choices: how long Home / For You keep their posts before returning to them loads new ones. */
private fun keepLabel(minutes: Int): String = when {
    minutes < 60 -> "$minutes minutes"
    minutes == 60 -> "1 hour"
    else -> "${minutes / 60} hours"
}

private fun dayLabel(days: Int): String = if (days == 1) "1 day" else "$days days"

/** For You's Familiar ↔ Discover mix: how often posts from communities you don't follow come up. */
@Composable
private fun ForYouMixSlider(value: Int, onChange: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    // Filled from the centre (Material 3 Expressive's centred track): 0 is
    // Balanced, so the fill shows which way and how far the mix leans.
    val state = remember { SliderState(value.toFloat(), 3, -2f..2f) }
    LaunchedEffect(value) { state.value = value.toFloat() }
    val v = state.value
    Column(Modifier.fillMaxWidth().padding(start = 56.dp, end = 24.dp, top = 8.dp, bottom = 4.dp)) {
        Text("For You mix", style = MaterialTheme.typography.bodyLarge)
        Text(
            when (v.roundToInt()) {
                -2 -> "Almost only your communities"
                -1 -> "Mostly your communities"
                1 -> "More from communities you don't follow"
                2 -> "Lots of new communities"
                else -> "Balanced: adapts to what you open (next refresh)"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant,
        )
        Slider(
            state = state,
            onValueChange = { state.value = it },
            onValueChangeFinished = { onChange(state.value.roundToInt()) },
            track = { SliderDefaults.CenteredTrack(it) },
        )
        Row {
            Text("Familiar", Modifier.weight(1f), fontSize = 12.sp, color = cs.onSurfaceVariant)
            Text("Discover", fontSize = 12.sp, color = cs.onSurfaceVariant)
        }
    }
}

private const val OTHER_LANGUAGE = "\u0000other"

/** Settings → Second language: the languages Ilay can translate into (phone or service). */
private val TRANSLATE_LANGUAGES = listOf(
    "ar", "bn", "de", "en", "es", "fr", "he", "hi", "id", "it", "ja", "ko", "nl", "pl", "pt", "ru", "th", "tr", "uk", "vi", "zh",
)

/** One of #234's text sizes: its name and percentage over a slider, 80% to 160%, in 5% steps. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TextScaleRow(label: String, value: Double, onChange: (Double) -> Unit, range: ClosedFloatingPointRange<Float> = 0.8f..1.6f) {
    // A step every 5%.
    val state = remember { SliderState(value.toFloat(), ((range.endInclusive - range.start) * 20).roundToInt() - 1, range) }
    LaunchedEffect(value) { state.value = value.toFloat() }
    Column(Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Text("${(value * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(state = state, onValueChange = { onChange((it * 20).roundToInt() / 20.0) })
    }
}

/** Appearance's and Navigation's groups that have a Preview, and what it shows for each (#288). */
private val APPEARANCE_PREVIEWS = mapOf(
    "d:sub-layout" to PreviewKind.LAYOUT,
    "d:sub-colour" to PreviewKind.POST,
    "d:sub-text" to PreviewKind.POST,
    "d:sub-comments" to PreviewKind.COMMENTS,
    "d:sub-chips" to PreviewKind.CHIPS,
    "d:sub-nav" to PreviewKind.NAVIGATION, // #551
)

/** Settings › Recently visited shown (#334): 0 lists all it remembers. */
private val RecentShownChoices = listOf(3, 5, 10, 15, 20, 0)

private fun recentShownLabel(n: Int) = if (n <= 0) "All" else "$n"
