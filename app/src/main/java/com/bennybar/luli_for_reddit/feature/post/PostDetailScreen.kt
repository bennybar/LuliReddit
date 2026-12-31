package com.bennybar.luli_for_reddit.feature.post

import androidx.compose.material3.ripple
import com.bennybar.luli_for_reddit.ui.rememberPressShape
import com.bennybar.luli_for_reddit.ui.nameThen
import com.bennybar.luli_for_reddit.ui.namePillContent
import com.bennybar.luli_for_reddit.ui.userPillText
import com.bennybar.luli_for_reddit.ui.userColor
import com.bennybar.luli_for_reddit.ui.userPill
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.FilledTonalIconButton
import com.bennybar.luli_for_reddit.feature.feed.CalmCountGroup
import com.bennybar.luli_for_reddit.feature.feed.voteStretch
import com.bennybar.luli_for_reddit.feature.feed.calmSegmentShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.Image
import com.bennybar.luli_for_reddit.feature.media.RevealedMedia
import com.bennybar.luli_for_reddit.feature.media.blursNsfw
import com.bennybar.luli_for_reddit.feature.media.playsInline
import com.bennybar.luli_for_reddit.feature.media.postVideoUrl
import com.bennybar.luli_for_reddit.feature.media.CommentVideoStills
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.rounded.Add
import com.bennybar.luli_for_reddit.feature.inbox.InboxSnippet
import com.bennybar.luli_for_reddit.feature.inbox.icon
import com.bennybar.luli_for_reddit.feature.feed.JOIN
import com.bennybar.luli_for_reddit.feature.feed.PosterBadge
import androidx.compose.foundation.layout.offset
import com.bennybar.luli_for_reddit.ui.theme.postTitleWeight
import com.bennybar.luli_for_reddit.ui.theme.corner
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import kotlin.math.sign
import com.bennybar.luli_for_reddit.ui.theme.ScaledText
import com.bennybar.luli_for_reddit.ui.theme.TextKind
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import com.bennybar.luli_for_reddit.state.LocalAuthorIcons
import com.bennybar.luli_for_reddit.state.LocalHideAuthorDots
import com.bennybar.luli_for_reddit.settings.showsCommentPictures
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.Brush
import com.bennybar.luli_for_reddit.ui.subredditName
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.bennybar.luli_for_reddit.feature.feed.rememberFabScroll
import com.bennybar.luli_for_reddit.feature.feed.CollapsingFab
import com.bennybar.luli_for_reddit.settings.ThreadFab
import com.bennybar.luli_for_reddit.settings.ThreadFabPosition
import androidx.compose.material3.FabPosition
import androidx.compose.material.icons.rounded.VerticalAlignTop
import com.bennybar.luli_for_reddit.settings.calmComments
import com.bennybar.luli_for_reddit.ui.ToggleIcon
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import com.bennybar.luli_for_reddit.ui.PickOneMenu
import com.bennybar.luli_for_reddit.ui.RefreshBox
import com.bennybar.luli_for_reddit.ui.Loading
import com.bennybar.luli_for_reddit.model.UserFlair
import com.bennybar.luli_for_reddit.feature.media.GalleryM3Carousel
import com.bennybar.luli_for_reddit.feature.media.MediaSources
import com.bennybar.luli_for_reddit.feature.media.mediaSource
import com.bennybar.luli_for_reddit.feature.media.previewAspect
import androidx.compose.foundation.layout.widthIn
import com.bennybar.luli_for_reddit.feature.feed.ReminderLine
import com.bennybar.luli_for_reddit.feature.reminders.PostReminders
import com.bennybar.luli_for_reddit.feature.feed.PollOptions
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FiberNew
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.TextUnit
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import kotlin.math.roundToInt
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.bennybar.luli_for_reddit.feature.media.rememberPauseWhileScrolling
import com.bennybar.luli_for_reddit.feature.media.LocalListScrolling
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.settings.PickOption
import com.bennybar.luli_for_reddit.feature.settings.pickOption
import androidx.compose.ui.unit.Dp
import com.bennybar.luli_for_reddit.core.Translate
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.core.redditPostRoute
import com.bennybar.luli_for_reddit.feature.feed.redditLinkLabel
import com.bennybar.luli_for_reddit.feature.feed.rememberCrosspost
import com.bennybar.luli_for_reddit.core.extractMediaLinks
import com.bennybar.luli_for_reddit.core.bodySegments
import com.bennybar.luli_for_reddit.core.BodySegment
import com.bennybar.luli_for_reddit.core.isGifUrl
import com.bennybar.luli_for_reddit.core.isVideoUrl
import com.bennybar.luli_for_reddit.core.fullDate
import com.bennybar.luli_for_reddit.core.timeAgo
import com.bennybar.luli_for_reddit.core.timeAgoPhrase
import com.bennybar.luli_for_reddit.data.COMMENT_SORTS
import com.bennybar.luli_for_reddit.feature.markdown.IconTooltip
import com.bennybar.luli_for_reddit.feature.markdown.RedditMarkdown
import com.bennybar.luli_for_reddit.feature.media.GalleryCarousel
import com.bennybar.luli_for_reddit.feature.media.NsfwBlur
import com.bennybar.luli_for_reddit.feature.media.InlineVideo
import com.bennybar.luli_for_reddit.feature.media.autoplayNow
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.Flair
import com.bennybar.luli_for_reddit.feature.compose.pickLinkFlair
import androidx.compose.runtime.produceState
import androidx.compose.material.icons.rounded.LocalOffer
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.NavCache
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.feature.feed.CalmFlair
import com.bennybar.luli_for_reddit.feature.feed.CalmGhost
import com.bennybar.luli_for_reddit.feature.feed.CalmPill
import com.bennybar.luli_for_reddit.feature.feed.CalmVoteGroup
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import com.bennybar.luli_for_reddit.feature.feed.avatarTones
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.model.SubredditIcons
import com.bennybar.luli_for_reddit.settings.PostDisplay
import com.bennybar.luli_for_reddit.settings.Settings
import com.bennybar.luli_for_reddit.settings.SwipeAction
import com.bennybar.luli_for_reddit.state.PostOverrides
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.ui.friendlyError
import com.bennybar.luli_for_reddit.ui.theme.LocalVoteColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.drop
import com.bennybar.luli_for_reddit.feature.feed.BloomTopBar
import com.bennybar.luli_for_reddit.feature.feed.rememberBarSearch
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.ui.userName

/** Depth-edge colors (rotate by nesting level). */
private val railColors = listOf(
    Color(0xFF9F8BE8),
    Color(0xFF62B5AA),
    Color(0xFFE0A55C),
    Color(0xFFD88FB4),
    Color(0xFF7E9BE0),
)

/** A post + threaded comments. The already-loaded Post, if any, is in NavCache under postId. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailScreen(subreddit: String, postId: String, focusCommentId: String?) {
    val nav = LocalNavigator.current
    val vm: CommentsViewModel = viewModel(key = "post:$subreddit/$postId/${focusCommentId.orEmpty()}") {
        CommentsViewModel(subreddit, postId, focusCommentId)
    }
    val ui by vm.state.collectAsStateWithLifecycle()
    val dwell: ThreadDwell = viewModel(key = "dwell:$postId/${focusCommentId.orEmpty()}") { ThreadDwell(postId) }
    val initialPost = remember(postId) { NavCache.get<Post>(postId) }
    val session by app.session.state.collectAsStateWithLifecycle()
    val username = remember(session) { app.session.username }
    val aiKey by app.post.aiKey.collectAsStateWithLifecycle()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    // Back from voting in this post's poll on Reddit: load the results.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (app.post.pollVoteOpened == postId) {
            app.post.pollVoteOpened = null
            vm.refresh()
        }
    }
    // Translated (Translate in the top bar, or Settings → Auto-translate).
    val translated = remember(ui.thread, ui.translation, ui.commentTranslations) { ui.thread?.translated(ui.shownTexts) }
    // Without the comments of users you've blocked or hidden (#453); Reddit's blocked list, once a run.
    val filters by app.contentFilters.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { app.contentFilters.syncBlocked() }
    val (thread, hiddenAuthors) = remember(translated, filters.users, filters.blocked) {
        translated?.withoutHiddenUsers(filters) ?: (null to emptyList())
    }
    val flat = thread?.flat ?: emptyList()
    val since = dwell.since
    dwell.post = thread?.post ?: initialPost

    LaunchedEffect(Unit) { app.post.refreshAiKey() }
    ThreadLifecycle(dwell, nav)

    // Build comments about a screen ahead, so scrolling shows ready-made rows
    // instead of composing them mid-frame.
    @OptIn(ExperimentalFoundationApi::class)
    val listState = rememberLazyListState(cacheWindow = LazyLayoutCacheWindow(ahead = 900.dp, behind = 300.dp))
    val scope = rememberCoroutineScope()
    // Reopens where you left off (#179); a link to one comment opens on that comment instead.
    var backNotice by remember { mutableStateOf(false) }
    // The "single thread" capsule, swiped away (#264).
    var pillDismissed by rememberSaveable { mutableStateOf(false) }
    if (focusCommentId == null) ThreadPosition(postId, listState, flat, settled = !ui.loading && !ui.fullPagePending) { backNotice = true }
    val haptic = LocalHapticFeedback.current

    // In-post comment search. Matches by fullname, not list position:
    // collapsing or loading more replies shifts positions.
    // The field is the bar's own search, as on Settings and History (#341).
    val queryState = remember { mutableStateOf("") }
    var matchIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var matchPos by remember { mutableIntStateOf(0) }
    var currentMatchId by remember { mutableStateOf<String?>(null) }
    // A comment to go to and highlight once its row is in the list (the effect is further down).
    var revealId by remember { mutableStateOf<String?>(null) }

    fun isNew(c: Comment) = since != null && !c.isMore && c.author != username && c.createdUtc > since

    /** [expand]: stepping to a match opens its collapsed thread; typing doesn't (each letter would open another). */
    fun scrollToMatch(expand: Boolean) {
        if (matchIds.isEmpty()) return
        currentMatchId = matchIds[matchPos]
        val ci = flat.indexOfFirst { it.fullname == currentMatchId }
        if (ci < 0) {
            if (!expand) return
            // Inside a collapsed thread: opened, and gone to once its row is in the list.
            vm.expandTo(matchIds[matchPos])
            revealId = matchIds[matchPos]
            return
        }
        scope.launch {
            val h = listState.layoutInfo.viewportSize.height
            listState.animateScrollToItem(ci + 1, -(h * 0.12f).toInt())
        }
    }

    // Every comment as shown, collapsed threads' too (search, Summarize and Ask go through
    // them all); not hidden users'.
    fun allComments(): List<Comment> = translated
        ?.let { it.copy(collapsed = emptySet(), flat = CommentTree.flatten(it.comments, emptySet())).withoutHiddenUsers(filters).first.flat }
        ?: emptyList()

    /** [keepPlace]: the thread changed under a search: the match you're on stays, and nothing scrolls. */
    fun runSearch(raw: String, keepPlace: Boolean = false) {
        val q = raw.trim().lowercase()
        val m = if (q.isEmpty()) emptyList() else allComments().filter { !it.isMore && it.body.lowercase().contains(q) }.map { it.fullname }
        matchIds = m
        if (keepPlace) {
            matchPos = m.indexOf(currentMatchId).coerceAtLeast(0)
            if (currentMatchId !in m) currentMatchId = m.firstOrNull()
            return
        }
        matchPos = 0
        currentMatchId = m.firstOrNull()
        if (m.isNotEmpty()) scrollToMatch(expand = false)
    }

    fun stepMatch(delta: Int) {
        if (matchIds.isEmpty()) return
        // The match typing stopped on is inside a collapsed thread, never shown: this step opens it.
        if (flat.any { it.fullname == matchIds[matchPos] }) matchPos = (matchPos + delta + matchIds.size) % matchIds.size
        scrollToMatch(expand = true)
    }

    // The bar holds on to these: through the latest, as the thread (`flat`) loads and changes.
    val step by rememberUpdatedState<(Int) -> Unit> { stepMatch(it) }
    val search by rememberUpdatedState<(String) -> Unit> { runSearch(it) }
    val barSearch = rememberBarSearch("Search comments", queryState, onSearch = { step(1) }) {
        val total = matchIds.size
        if (queryState.value.isNotBlank()) {
            Text(if (total == 0) "0/0" else "${matchPos + 1}/$total", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconTooltip("Previous") {
            IconButton(onClick = { step(-1) }, enabled = total > 0, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.KeyboardArrowUp, "Previous")
            }
        }
        IconTooltip("Next") {
            IconButton(onClick = { step(1) }, enabled = total > 0, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.KeyboardArrowDown, "Next")
            }
        }
    }
    // Typing searches; closing the field empties it, which clears the highlights.
    LaunchedEffect(barSearch) { snapshotFlow { queryState.value }.drop(1).collect { search(it) } }
    // More comments came in (or one was edited, or hidden) under a search: its matches again.
    LaunchedEffect(translated?.comments, filters.users, filters.blocked) {
        if (queryState.value.isNotBlank()) runSearch(queryState.value, keepPlace = true)
    }

    /**
     * Scrolls to the next comment below the current top that passes [match],
     * wrapping to the first when moving forward. False when none does. List
     * index 0 is the post header, so comment `ci` lives at list index `ci + 1`.
     */
    fun jumpNext(backwards: Boolean = false, match: (Comment) -> Boolean): Boolean {
        if (flat.isEmpty()) return false
        val topIndex = listState.firstVisibleItemIndex
        val hits = flat.indices.filter { !flat[it].isMore && match(flat[it]) }.map { it + 1 }
        if (hits.isEmpty()) return false
        val target = if (backwards) hits.lastOrNull { it < topIndex } ?: return false
        else hits.firstOrNull { it > topIndex } ?: hits.first()
        scope.launch { listState.animateScrollToItem(target) }
        return true
    }

    // The previous top-level comment; from the first one, the post itself (#322).
    fun prevTopLevel() {
        if (!jumpNext(backwards = true) { it.depth == 0 }) scope.launch { listState.animateScrollToItem(0) }
    }

    // Settings → Volume keys move between comments: while this thread is the
    // screen on top, the activity hands volume presses here.
    val latestJump = rememberUpdatedState<(Boolean) -> Boolean> { up -> jumpNext(backwards = up) { it.depth == 0 } }
    LifecycleResumeEffect(Unit) {
        val h: (Boolean) -> Boolean = { up -> latestJump.value(up) }
        VolumeKeys.handler = h
        onPauseOrDispose { if (VolumeKeys.handler === h) VolumeKeys.handler = null }
    }

    val actions = remember(vm, nav) { ThreadActions(vm, nav, scope) }
    actions.post = thread?.post ?: initialPost // New comment works while the comments load (#424)
    actions.flat = flat
    actions.translatedComments = ui.commentTranslations.keys
    // Snapshot state on actions, so the post header (inside the list, which skips
    // recomposing when nothing it takes changed) shows the button when the
    // language is detected after the thread. A revisit, with the commenters'
    // pictures already cached, had nothing else redraw it (#345).
    actions.translateButton = remember(ui.translateTargets, ui.translatedTo, ui.translating) {
        if (ui.translateTargets.isEmpty()) null else {
            { size -> TranslateButton(ui.translateTargets, ui.translatedTo, ui.translating, vm::translateTo, size) }
        }
    }

    // A reply just posted: once it's in the list, scroll to it and highlight
    // it for a moment (the search highlight).
    actions.reveal = { revealId = it }
    val latestFlat by rememberUpdatedState(flat)
    LaunchedEffect(revealId) {
        val id = revealId ?: return@LaunchedEffect
        // Keyed on the id only (clearing it at the start would cancel this
        // before it scrolls); wait for the row to appear in the list.
        val ci = withTimeoutOrNull(2_000) {
            snapshotFlow { latestFlat.indexOfFirst { it.fullname == id } }.first { it >= 0 }
        } ?: return@LaunchedEffect
        currentMatchId = id
        val h = listState.layoutInfo.viewportSize.height
        listState.animateScrollToItem(ci + 1, -(h * 0.25f).toInt())
        delay(1800)
        if (currentMatchId == id && !barSearch.open) currentMatchId = null
        revealId = null
    }
    // A link to one comment (#520): its thread opens on the post, often a long way above
    // it, so go to the comment once it's in, the same way. Once per opening.
    var focusShown by rememberSaveable { mutableStateOf(false) }
    if (focusCommentId != null && !focusShown) {
        LaunchedEffect(Unit) {
            val id = "t1_$focusCommentId"
            withTimeoutOrNull(20_000) { snapshotFlow { latestFlat.any { it.fullname == id } }.first { it } } ?: return@LaunchedEffect
            focusShown = true
            revealId = id
        }
    }

    val fab = rememberFabScroll()
    // Settings › Hide thread buttons while scrolling (#210): from a finger's drag until
    // the scroll (and its fling) stops; a jump button's own scroll doesn't count.
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    var fingerScroll by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) { if (dragged) fingerScroll = true }
    LaunchedEffect(listState.isScrollInProgress) { if (!listState.isScrollInProgress) fingerScroll = false }
    val hideButtons = settings.threadButtonsHideOnScroll && fingerScroll
    // The community above the post's title moves up into the bar as the page scrolls (#348):
    // the bar has no name of its own at rest, so it isn't shown twice side by side.
    val liftDistance = with(LocalDensity.current) { (if (settings.postDisplay.isCalm) 50.dp else 34.dp).toPx() }
    val lift = remember(listState, liftDistance) { CommunityLift(listState, liftDistance) }
    actions.lift = lift
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            BloomTopBar(
                "",
                titleContent = {
                    val post = thread?.post ?: initialPost
                    if (post == null) {
                        Text(if (subreddit == "_") "Post" else subredditName(subreddit), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else {
                        CommunityInBar(post, lift, calm = settings.postDisplay.isCalm)
                    }
                },
                navigation = {
                    IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                // Comment search (#341): the 🔍 opens the bar's field, as on Settings and History.
                // Both from the start, while the comments load (#424).
                search = barSearch.takeIf { thread != null || initialPost != null },
                actions = {
                    val post = thread?.post ?: initialPost
                    if (post != null) {
                        // Sort and your post's Edit are by the post itself (#402), so a long community
                        // name has room here; Sort is in ⋯ too, for when the post is scrolled away.
                        IconButton(onClick = {
                            showPostActionsSheet(post, onComment = actions::replyToPost, onSort = {
                                pickOption(COMMENT_SORTS.map { PickOption(it.first, it.second) }, vm.currentSort)?.let(vm::changeSort)
                            })
                        }) { Icon(Icons.Rounded.MoreVert, "More") }
                    }
                },
            )
        },
        floatingActionButtonPosition = when (settings.threadFabPosition) {
            ThreadFabPosition.LEFT -> FabPosition.Start
            ThreadFabPosition.MIDDLE -> FabPosition.Center
            ThreadFabPosition.RIGHT -> FabPosition.End
        },
        floatingActionButton = {
            // From the start, while the comments load (#424); the jumps come with them.
            val fabPost = thread?.post ?: initialPost
            if (fabPost != null) {
                // Settings › New comments button off (#401): no "X new" stepper.
                val newCount = remember(flat, since, username, settings.threadJumpNew) { if (settings.threadJumpNew) flat.count(::isNew) else 0 }
                val opAuthor = fabPost.author
                val hasOp = remember(flat, opAuthor, settings.threadJumpOp) {
                    settings.threadJumpOp && opAuthor.isNotEmpty() && opAuthor != "[deleted]" && flat.any { !it.isMore && it.author == opAuthor }
                }
                val hasMine = remember(flat, username, settings.threadJumpMine) {
                    settings.threadJumpMine && username.isNotEmpty() && flat.any { !it.isMore && it.author == username }
                }
                AnimatedVisibility(!hideButtons, enter = fadeIn(), exit = fadeOut()) { ThreadToolbar(
                    newCount = newCount,
                    hasOp = hasOp,
                    hasMine = hasMine,
                    hasComments = settings.threadJumpNext && thread?.comments?.isNotEmpty() == true, // the ↓ button (#121)
                    onPrevNew = { jumpNext(backwards = true, match = ::isNew) },
                    onNextNew = { jumpNext(match = ::isNew) },
                    onOp = { jumpNext { it.author == opAuthor } },
                    onPrevOp = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        jumpNext(backwards = true) { it.author == opAuthor }
                    },
                    onMine = { jumpNext { it.author == username } },
                    onPrevMine = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        jumpNext(backwards = true) { it.author == username }
                    },
                    button = settings.threadFab,
                    position = settings.threadFabPosition,
                    onComment = { actions.replyToPost() },
                    onTop = { scope.launch { listState.animateScrollToItem(0) } },
                    onSummarize = if (thread != null && !aiKey.isNullOrEmpty()) ({ showSummarySheet(thread.post, allComments()) }) else null,
                    onAsk = if (settings.threadAsk && thread != null && !aiKey.isNullOrEmpty()) ({ showAskSheet(thread.post, allComments()) { id ->
                        vm.expandTo(id) // a cited comment may be inside a collapsed thread
                        revealId = id
                    } }) else null,
                    onNext = { jumpNext { it.depth == 0 } },
                    onPrev = {
                        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        prevTopLevel()
                    },
                    onPrevTop = ::prevTopLevel,
                    expanded = fab.expanded,
                ) }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()).nestedScroll(fab)) {
            when {
                thread == null && ui.error != null && !ui.loading -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Could not load this post.\n${friendlyError(ui.error)}",
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = vm::refresh) { Text("Retry") }
                    }
                }
                // While the comments load, the post we already have (from the feed), in the same
                // list as the loaded page: it stays put when they arrive, rather than being built
                // again with its picture flashing (#424). The thread's list state: reading down the
                // post meanwhile isn't thrown back to the top (#388).
                else -> Column(Modifier.fillMaxSize()) {
                    RefreshBox(isRefreshing = ui.refreshing, onRefresh = vm::refresh, modifier = Modifier.weight(1f)) {
                        CommentList(
                            thread = thread,
                            hiddenAuthors = hiddenAuthors,
                            loadingPost = initialPost,
                            listState = listState,
                            username = username,
                            isNew = ::isNew,
                            currentMatchId = currentMatchId,
                            settings = settings,
                            actions = actions,
                        )
                    }
                }
            }
            BackWhereYouLeftOff(
                backNotice,
                listState,
                onTop = { backNotice = false; scope.launch { listState.animateScrollToItem(0) } },
                onDone = { backNotice = false },
            )
        }
    }
    // Over the bar and the list both: the community on its way from the post up into the bar (#348).
    (thread?.post ?: initialPost)?.let { CommunityTraveller(it, lift, calm = settings.postDisplay.isCalm) }
    // Over the traveller too: the name slid up across the capsule (#522). At the list's top.
    if (thread != null && focusCommentId != null) {
        Box(Modifier.fillMaxSize().offset { IntOffset(0, (lift.listTop - lift.origin.y).roundToInt()) }) {
            SingleThreadPill(
                visible = !pillDismissed,
                onShowAll = { nav.pop(); nav.push(Route.Post(subreddit, postId)) },
                onDismiss = { pillDismissed = true },
            )
        }
    }
    }
}

/**
 * Where you were in a thread (#179): reopening it scrolls back to the comment that was at
 * the top of the screen, once the comments are in, with "Top" to go back up ([onResumed]).
 * Saved as you leave, or when Android stops the app; at the top, it's forgotten.
 */
@Composable
private fun ThreadPosition(postId: String, listState: LazyListState, flat: List<Comment>, settled: Boolean, onResumed: () -> Unit) {
    // Settings › Reopen threads where you left off (#269): off, every thread opens at the top.
    val resumeAt = remember(postId) { if (app.settings.value.resumeThreads) app.threadVisits.lastPosition(postId) else null }
    // Once a visit: not again on coming back from a profile or a link opened from here.
    var resumed by rememberSaveable(postId) { mutableStateOf(resumeAt == null) }
    LaunchedEffect(flat, settled) {
        if (resumed || flat.isEmpty() || resumeAt == null) return@LaunchedEffect
        val i = flat.indexOfFirst { it.fullname == resumeAt.first }
        if (i < 0) {
            // A long thread shows its first page, then the full one: a comment further
            // down (where the jump buttons often lead, #223) is only in that. Until it's
            // in, wait; after, it's gone or folded away: the top, as before.
            if (settled) resumed = true
            return@LaunchedEffect
        }
        resumed = true
        listState.scrollToItem(i + 1, resumeAt.second) // the post's header is item 0
        onResumed()
    }
    fun save() {
        // Still loading: nothing new to save, and the last position stays.
        if (!resumed) return
        // The row at the top and how far it's scrolled past, from the same row (the
        // first of visibleItemsInfo can be the one above it, inside the list's padding).
        val index = listState.firstVisibleItemIndex
        val key = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.key as? String
        if (index == 0 || key == null || !key.startsWith("t1_")) {
            app.threadVisits.recordPosition(postId, null, 0)
        } else {
            app.threadVisits.recordPosition(postId, key, listState.firstVisibleItemScrollOffset)
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { save() }
    DisposableEffect(postId) { onDispose { save() } }
}

/**
 * "Back where you left off · Top", at the top of the thread for a few seconds or until you
 * scroll, or swipe it sideways (#264). It was a snackbar, which covered the thread's buttons
 * at the bottom (#223).
 */
@Composable
private fun BoxScope.BackWhereYouLeftOff(visible: Boolean, listState: LazyListState, onTop: () -> Unit, onDone: () -> Unit) {
    val dragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(visible, dragged) {
        if (!visible) return@LaunchedEffect
        if (dragged) onDone() else { delay(4000); onDone() }
    }
    AnimatedVisibility(visible, Modifier.align(Alignment.TopCenter).padding(top = 8.dp), enter = fadeIn(), exit = fadeOut()) {
        Surface(Modifier.swipeAway(onDone), shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, shadowElevation = 3.dp) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Back where you left off", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
                TextButton(onClick = onTop) { Text("Top") }
            }
        }
    }
}

/**
 * A floating capsule follows a sideways swipe and, swiped far or fast enough, goes (#264).
 * Drag deltas land on the state at once, so a swipe let go short of dismissing always
 * springs back (#269: launched per-delta updates could land after the spring-back started
 * and cancel it, leaving the capsule off to the side). The fade modulates alpha in place,
 * not through an offscreen layer, which cut the shadow off to a rectangle (#269).
 */
@Composable
private fun Modifier.swipeAway(onDismiss: () -> Unit): Modifier {
    var x by remember { mutableFloatStateOf(0f) }
    val far = with(LocalDensity.current) { 96.dp.toPx() }
    return graphicsLayer {
        translationX = x
        alpha = 1f - (abs(x) / (far * 2)).coerceIn(0f, 1f)
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }.draggable(
        rememberDraggableState { d -> x += d },
        Orientation.Horizontal,
        onDragStopped = { v ->
            if (abs(x) > far || abs(v) > 1500f) {
                val dir = if (x != 0f) sign(x) else sign(v)
                onDismiss()
                animate(x, dir * far * 3, v) { value, _ -> x = value }
            } else {
                animate(x, 0f, v) { value, _ -> x = value }
            }
        },
    )
}

/** Pause/resume reading time with the screen; learn when another screen covers it. */
@Composable
private fun ThreadLifecycle(dwell: ThreadDwell, nav: AppNavigator) {
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> dwell.resume()
                Lifecycle.Event.ON_PAUSE -> dwell.pause()
                // A pushed profile or subreddit covers the thread: learn from
                // what was read so far (backgrounding the app doesn't count).
                Lifecycle.Event.ON_STOP -> if (nav.controller.currentBackStackEntry !== owner) dwell.learn()
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
}

/**
 * Reading time in a thread, counted only while it's on screen and the app is
 * in the foreground — the strongest cheap signal there is: a post read for
 * two minutes is a far stronger "more like this" than one backed out of at
 * once. Each tier is awarded at most once per visit. Also remembers the
 * previous visit (for "new comments") and records this one.
 */
class ThreadDwell(postId: String) : androidx.lifecycle.ViewModel() {
    /** Previous visit to this thread (millis); null on the first. */
    val since: Long? = app.threadVisits.lastVisit(postId)
    var post: Post? = null
    private var startedAt: Long? = System.currentTimeMillis()
    private var accumulated = 0L
    private val awarded = HashSet<String>()

    init {
        // Remember the previous visit before recording this one: comments
        // posted since then are marked new.
        app.threadVisits.record(postId)
    }

    fun resume() {
        if (startedAt == null) startedAt = System.currentTimeMillis()
    }

    fun pause() {
        startedAt?.let { accumulated += System.currentTimeMillis() - it }
        startedAt = null
    }

    fun learn() {
        val p = post ?: return
        val running = startedAt?.let { System.currentTimeMillis() - it } ?: 0L
        val seconds = ((accumulated + running) / 1000).coerceIn(0, 600)
        val learner = app.forYou.learner
        if (seconds < 3) {
            if (awarded.isEmpty() && awarded.add("bounce")) learner.bounce(p)
            return
        }
        // 3s+ is real engagement (opening alone isn't: it may be a bounce).
        if (awarded.add("dwell")) learner.dwell(p)
        if (seconds >= 30 && awarded.add("read")) learner.read(p)
        if (seconds >= 120 && awarded.add("longRead")) learner.read(p, long = true)
    }

    override fun onCleared() {
        pause()
        learn()
    }
}

/**
 * Row actions for the comment list, in one stable object (rows stay skippable).
 * [vm] null: Settings › Appearance's sample thread, which draws real rows but never acts.
 */
@Stable
private class ThreadActions(val vm: CommentsViewModel?, val nav: AppNavigator, val scope: CoroutineScope) {
    var post: Post? = null
    var flat: List<Comment> = emptyList()

    fun toggle(c: Comment) { vm?.toggleCollapse(c.id) }
    fun unfold(c: Comment) { vm?.unfold(c.id) }

    fun loadMore(c: Comment) {
        val p = post ?: return
        // A "more" stub with no children ids is Reddit's "continue this
        // thread": the replies are too deep to fetch here, so open that
        // branch in single-comment focus mode.
        if (c.moreChildren.isEmpty() && c.parentId.startsWith("t1_")) {
            nav.openPost(p, focusCommentId = c.parentId.removePrefix("t1_"))
        } else {
            vm?.loadMore(c)
        }
    }

    /** Set by the screen: scroll to and briefly highlight a comment (a reply just posted). */
    var reveal: (String) -> Unit = {}

    private fun onReplied(parent: String, reply: Comment) {
        val p = post ?: return
        vm?.insertReply(parent, reply)
        // The new comment lands at the top of the thread or under its parent —
        // often off-screen, so it looked like nothing happened. Bring it in.
        reveal(reply.fullname)
        app.postOverrides.bumpComments(p, 1)
        // Commenting is the strongest engagement signal we have.
        app.forYou.learner.comment(p)
    }

    fun replyToPost() = replyToPost(null)

    /** [quote]: selected text, already a Markdown quote (#337). */
    fun replyToPost(quote: String?) {
        val p = post ?: return
        scope.launch { showReplySheet(p.fullname, parentDepth = -1, post = p, quote = quote)?.let { onReplied(p.fullname, it) } }
    }

    fun reply(c: Comment, quote: String? = null) {
        scope.launch { showReplySheet(c.fullname, c.depth, replyingTo = c.author, post = post, quote = quote)?.let { onReplied(c.fullname, it) } }
    }

    fun edit(c: Comment) {
        // The comment's own text: [c] may be showing a translation, which Save would post over it.
        scope.launch { showEditSheet(c.fullname, vm?.originalText(c.fullname) ?: c.body)?.let { vm?.applyEdit(c.fullname, it) } }
    }

    fun delete(c: Comment) {
        scope.launch {
            if (!confirmDelete("comment")) return@launch
            try {
                app.repository.deleteThing(c.fullname)
                vm?.removeComment(c.fullname)
                post?.let { app.postOverrides.bumpComments(it, -1) }
            } catch (e: Exception) {
                nav.showActionError("delete", e)
            }
        }
    }

    fun vote(c: Comment, dir: Int) {
        val current = PostOverrides.dirOf(c.likes)
        val target = if (current == dir) 0 else dir
        // Upvoting comments says you're into this thread's subreddit.
        if (target == 1) post?.let { app.forYou.learner.commentUpvote(it) }
        vm?.updateComment(c.fullname) {
            it.copy(score = it.score + target - current, likes = when (target) { 1 -> true; -1 -> false; else -> null })
        }
        app.commentVotes.setVote(c, target)
        scope.launch {
            try {
                app.repository.vote(c.fullname, target)
            } catch (e: Exception) {
                vm?.updateComment(c.fullname) { it.copy(score = c.score, likes = c.likes) }
                app.commentVotes.setVote(c, current)
                nav.showActionError("vote", e)
            }
        }
    }

    fun toggleSave(c: Comment) {
        val next = !c.saved
        vm?.updateComment(c.fullname) { it.copy(saved = next) }
        scope.launch {
            try {
                app.repository.setSaved(c.fullname, next)
            } catch (e: Exception) {
                vm?.updateComment(c.fullname) { it.copy(saved = !next) }
                nav.showActionError(if (next) "save" else "unsave", e)
            }
        }
    }

    fun shareImage(c: Comment) {
        val p = post ?: return
        showShareCommentImage(p, CommentTree.chainTo(flat, c))
    }

    /** ⋯ → Show parent (#558): over the thread; one that isn't in it (a link to a deep comment) opens as its own. */
    fun showParent(c: Comment) {
        val parent = flat.firstOrNull { it.fullname == c.parentId }
        if (parent != null) showParentComment(parent) { reveal(parent.fullname) }
        else post?.let { nav.openPost(it, focusCommentId = c.parentId.removePrefix("t1_")) }
    }

    fun share(c: Comment) = nav.share("https://reddit.com${c.permalink}")

    /** The post's Translate button, when it has languages to offer (set by the screen). */
    var translateButton: (@Composable (Dp) -> Unit)? by mutableStateOf(null)

    /** The community line's move into the bar (#348), set by the screen. */
    var lift: CommunityLift? = null

    /** Comments translated one by one (set by the screen). */
    var translatedComments: Set<String> = emptySet()

    /** ⋯ → Translate / Show original on one comment. */
    fun translate(c: Comment) {
        vm?.translateComment(c.fullname) { targets ->
            pickOption(targets.map { PickOption(it, "Translate to ${Translate.languageName(it)}") }, null)
        }
    }

    fun colour(c: Comment) {
        scope.launch { com.bennybar.luli_for_reddit.ui.pickUserColor(c.author) }
    }

    fun block(c: Comment) {
        scope.launch { confirmBlockUser(c.author) }
    }

    fun hideUser(c: Comment) {
        app.contentFilters.add("user", c.author)
        nav.showSnackbar("Comments from ${userName(c.author)} hidden", actionLabel = "Undo") {
            app.contentFilters.remove("user", c.author.trim().lowercase())
        }
    }

    fun report(c: Comment) {
        // The post's community: a comment read through GraphQL doesn't carry its own.
        scope.launch { showReportDialog(c.fullname, post?.subreddit ?: c.subreddit) }
    }

    fun mod(c: Comment, doneMsg: String, action: suspend (com.bennybar.luli_for_reddit.data.RedditRepository) -> Unit) {
        scope.launch {
            if (!modAction(doneMsg, action)) return@launch
            if (doneMsg.startsWith("Distinguished")) vm?.updateComment(c.fullname) { it.copy(distinguished = "moderator") }
            else if (doneMsg.startsWith("Undistinguished")) vm?.updateComment(c.fullname) { it.copy(distinguished = null) }
        }
    }
}

@Composable
private fun CommentList(
    thread: PostThread?, // null while it loads: [loadingPost] and a spinner
    hiddenAuthors: List<HiddenAuthor>,
    loadingPost: Post?,
    listState: LazyListState,
    username: String,
    isNew: (Comment) -> Boolean,
    currentMatchId: String?,
    settings: Settings,
    actions: ThreadActions,
) {
    val flat = thread?.flat ?: emptyList()
    // Animated images in the thread pause while it scrolls (see rememberPauseWhileScrolling).
    val scrolling = remember(listState) { { listState.isScrollInProgress } }
    val found by app.authorAvatars.icons.collectAsState()
    // Your own picture is known without asking: a reply you just posted has it too (#215).
    val me by app.feed.me.collectAsState()
    LaunchedEffect(username, settings.showsCommentPictures) { if (username.isNotEmpty() && settings.showsCommentPictures) app.feed.loadMe() }
    val icons = remember(found, me, username) {
        val mine = me?.iconUrl?.takeIf { username.isNotEmpty() && username.lowercase() !in found }
        if (mine == null) found else found + (username.lowercase() to mine)
    }
    // Quote in the post text's selection menu (#337): a reply to the post.
    val quoteToPost = remember(actions, username) {
        if (username.isEmpty()) null else { text: String -> quoteForReply(text).takeIf { it.isNotEmpty() }?.let { actions.replyToPost(it) }; Unit }
    }
    // Which Calm row is swiped out of its thread, for its neighbours' corners (#339).
    val detached = remember { SwipeDetachState() }
    CompositionLocalProvider(
        LocalListScrolling provides scrolling,
        LocalAuthorIcons provides if (settings.showsCommentPictures) icons else emptyMap(),
        LocalHideAuthorDots provides settings.commentAvatarsHidden,
        LocalQuoteToPost provides quoteToPost,
        LocalSwipeDetachState provides detached,
        LocalCommunityLift provides actions.lift,
    ) {
        LazyColumn(
            Modifier.fillMaxSize().then(actions.lift?.let { l -> Modifier.placedAs { l.listTop = it.pos.y } } ?: Modifier),
            state = listState,
            // Room for the floating buttons, so the last comment clears them.
            contentPadding = PaddingValues(top = 6.dp, bottom = 160.dp),
        ) {
            val post = thread?.post ?: loadingPost
            if (post != null) item(key = "header", contentType = "header") {
                Column {
                    // Translate sits on the post, with its share / save.
                    PostHeader(post, fresh = thread != null, translate = actions.translateButton.takeIf { thread != null }, vm = actions.vm)
                    // Contest mode (#204): why the order looks random and the scores are missing.
                    // In the header's item, so the comments stay where scrolling expects them.
                    if (thread?.post?.contestMode == true) ContestNotice()
                }
            }
            if (thread == null) {
                item(key = "loading", contentType = "loading") {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Loading() }
                }
            } else if (flat.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Text("No comments yet") }
                }
            } else if (settings.calmComments) {
                // Calm: one container per top-level thread, drawn as contiguous
                // rows (still one lazy item per comment) whose first / last
                // rows round the container's top / bottom.
                itemsIndexed(flat, key = { _, c -> c.fullname }, contentType = { _, c -> if (c.isMore) "more" else "comment" }) { i, c ->
                    val first = i == 0 || c.depth == 0
                    val last = i == flat.lastIndex || flat[i + 1].depth == 0
                    val rails = CalmRails(c.depth, prev = if (i == 0) 0 else flat[i - 1].depth, next = if (i == flat.lastIndex) 0 else flat[i + 1].depth)
                    val highlighted = currentMatchId == c.fullname
                    // The rows either side in the same container: one swiped out rounds the corners facing it (#339).
                    val prevKey = if (first) null else flat[i - 1].fullname
                    val nextKey = if (last) null else flat[i + 1].fullname
                    Box(Modifier.animateItem(commentFadeIn, commentMove, commentFadeOut)) {
                        if (c.isMore) {
                            CalmThreadRow(first, last, highlighted, prevKey, nextKey) {
                                Box(Modifier.fillMaxWidth().calmRails(rails)) {
                                    MoreRow(c, loading = c.fullname in thread.loadingMore, onClick = { actions.loadMore(c) }, start = calmIndent(c.depth) - 6.dp)
                                }
                            }
                        } else {
                            val folded = CommentTree.folded(c.id) in thread.collapsed && c.id !in thread.collapsed
                            // The row draws its own slice of the container, so a swipe slides it out whole (#331).
                            CalmCommentRow(
                                comment = c,
                                // Folded replies under it carry the lines on.
                                rails = if (folded) CalmRails(rails.depth, rails.prev, next = rails.depth) else rails,
                                first = first,
                                last = last,
                                highlighted = highlighted,
                                prevKey = prevKey,
                                nextKey = nextKey,
                                isNew = isNew(c),
                                isOwn = username.isNotEmpty() && c.author == username,
                                opAuthor = thread.post.author,
                                collapsed = c.id in thread.collapsed,
                                settings = settings,
                                actions = actions,
                                below = if (!folded) null else {
                                    { Box(Modifier.fillMaxWidth().calmRails(CalmRails(rails.depth, prev = rails.depth, rails.next))) { FoldedReplies(c, actions, start = calmIndent(c.depth) - 6.dp) } }
                                },
                            )
                        }
                    }
                }
            } else {
                items(flat, key = { it.fullname }, contentType = { if (it.isMore) "more" else "comment" }) { c ->
                    Box(Modifier.animateItem(commentFadeIn, commentMove, commentFadeOut)) {
                    if (c.isMore) {
                        MoreRow(c, loading = c.fullname in thread.loadingMore, onClick = { actions.loadMore(c) })
                    } else {
                        Column {
                            CommentTile(
                                comment = c,
                                highlighted = currentMatchId == c.fullname,
                                isNew = isNew(c),
                                isOwn = username.isNotEmpty() && c.author == username,
                                opAuthor = thread.post.author,
                                collapsed = c.id in thread.collapsed,
                                settings = settings,
                                actions = actions,
                            )
                            if (CommentTree.folded(c.id) in thread.collapsed && c.id !in thread.collapsed) FoldedReplies(c, actions)
                        }
                    }
                    }
                }
            }
            // "3 comments hidden · Why?" (#453), as a feed's hidden posts (#419).
            if (thread != null && hiddenAuthors.isNotEmpty()) item(key = "hiddenComments", contentType = "hiddenComments") {
                val n = hiddenAuthors.sumOf { it.count }
                Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "$n ${if (n == 1) "comment" else "comments"} hidden · Why?",
                        Modifier.clip(CircleShape)
                            .clickable(onClickLabel = "See why comments are hidden") { actions.scope.launch { com.bennybar.luli_for_reddit.feature.feed.showHiddenComments(hiddenAuthors) } }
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

// Collapsing / expanding a thread (#273): its replies fade out / in and the comments
// below slide up / down, instead of the list jumping. animateItem only runs on changes.
private val commentFadeIn = androidx.compose.animation.core.tween<Float>(220)
private val commentFadeOut = androidx.compose.animation.core.tween<Float>(160)
private val commentMove = androidx.compose.animation.core.spring(
    stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
    visibilityThreshold = androidx.compose.ui.unit.IntOffset.VisibilityThreshold,
)

/** Where volume presses go while a thread is on screen (Settings → Volume keys move between comments). */
object VolumeKeys {
    /** up = volume up; true if it moved. Null when no thread is showing. */
    @Volatile var handler: ((up: Boolean) -> Boolean)? = null
}

/** "Show 12 replies" under a top-level comment opened folded (Settings → Open threads collapsed). */
@Composable
private fun FoldedReplies(c: Comment, actions: ThreadActions, start: Dp = 8.dp) {
    val n = remember(c) { CommentTree.replyCount(c) }
    // Calm: past the comment's rails, in line with its text, as "N more replies" (#508).
    TextButton(onClick = { actions.unfold(c) }, modifier = Modifier.padding(start = start)) {
        Icon(Icons.Rounded.UnfoldMore, null, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (n == 1) "Show 1 reply" else "Show $n replies")
    }
}

/**
 * Single-comment view (from an inbox reply / permalink): "Show all" opens the whole thread.
 * A floating capsule like "Back where you left off" (#253), not a full-width banner: it takes
 * no room in the thread and stays while you scroll; swipe it sideways to put it away (#264).
 */
@Composable
private fun BoxScope.SingleThreadPill(visible: Boolean, onShowAll: () -> Unit, onDismiss: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    AnimatedVisibility(
        visible,
        Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
    ) {
        Surface(Modifier.swipeAway(onDismiss), shape = CircleShape, color = cs.secondaryContainer, shadowElevation = 3.dp) {
            Row(Modifier.padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Viewing a single thread", style = MaterialTheme.typography.labelLarge, color = cs.onSecondaryContainer)
                TextButton(onClick = onShowAll) { Text("Show all") }
            }
        }
    }
}

@Composable
private fun CommentSortMenu(vm: CommentsViewModel, button: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        button { open = true }
        PickOneMenu(open, { open = false }, COMMENT_SORTS, vm.currentSort, vm::changeSort)
    }
}

/** A post header button's start and end corners at rest (#402). */
private class PostHeaderCorners(val start: Dp, val end: Dp)

/** Your post's Edit (#402): tonal like Join, its corners squaring off part way while pressed. */
@Composable
private fun HeaderEditButton(onClick: () -> Unit, corners: PostHeaderCorners) {
    val press = remember { MutableInteractionSource() }
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(JOIN),
        shape = calmSegmentShape(corners.start, corners.end, JOIN / 2, on = false, interaction = press),
        interactionSource = press,
    ) { Icon(Icons.Rounded.Edit, "Edit or delete", Modifier.size(20.dp)) }
}

/** Edit (self posts), edit flair (where the sub has post flair) / delete for your own post. */
@Composable
private fun OwnPostMenu(post: Post, vm: CommentsViewModel, nav: AppNavigator, button: @Composable (open: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // Loaded up front so "Edit flair" only shows where the sub has post flair (#88).
    val flairs by produceState(emptyList<Flair>(), post.subreddit) { value = app.repository.getLinkFlairs(post.subreddit) }
    Box {
        button { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            // Image and gallery posts can carry body text too, and Reddit lets you edit it (#88).
            if (post.isSelf || post.selftext.isNotBlank()) {
                DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = {
                    open = false
                    // The post's own text: [post] may be showing a translation, which Save would post over it.
                    scope.launch { showEditSheet(post.fullname, vm.originalText(post.fullname) ?: post.selftext)?.let { vm.applyEdit(post.fullname, it) } }
                })
            }
            if (flairs.isNotEmpty()) {
                DropdownMenuItem(text = { Text("Edit flair") }, leadingIcon = { Icon(Icons.Rounded.LocalOffer, null) }, onClick = {
                    open = false
                    scope.launch {
                        // Its template by text; one with your own words, or set by a mod, matches none (no check, not "No flair").
                        val current = post.linkFlairText?.let { t -> flairs.find { it.text == t } ?: Flair("", t) }
                        val pick = pickLinkFlair(post.subreddit, flairs, current) ?: return@launch
                        try {
                            app.repository.setPostFlair(post.subreddit, post.fullname, pick.flair)
                            vm.applyFlair(pick.flair)
                            nav.showSnackbar(if (pick.flair == null) "Flair removed" else "Flair set")
                        } catch (e: Exception) {
                            nav.showActionError("change the flair", e)
                        }
                    }
                })
            }
            DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = {
                open = false
                scope.launch {
                    if (!confirmDelete("post")) return@launch
                    try {
                        app.repository.deleteThing(post.fullname)
                        nav.pop()
                    } catch (e: Exception) {
                        nav.showActionError("delete", e)
                    }
                }
            })
        }
    }
}

/**
 * Two levels, like WhatsApp's (#72): a row for moving through the thread,
 * [↑ N new ↓] [OP] [your comment] [summarize] [ask] [● next/prev top-level], over a big
 * New comment button that folds as you scroll.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreadToolbar(
    newCount: Int,
    hasOp: Boolean,
    hasMine: Boolean,
    hasComments: Boolean,
    onPrevNew: () -> Unit,
    onNextNew: () -> Unit,
    onOp: () -> Unit,
    onPrevOp: () -> Unit,
    onMine: () -> Unit,
    onPrevMine: () -> Unit,
    button: ThreadFab, // the big button under the row (#90)
    position: ThreadFabPosition,
    onComment: () -> Unit,
    onTop: () -> Unit,
    onSummarize: (() -> Unit)?,
    onAsk: (() -> Unit)?,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onPrevTop: () -> Unit,
    expanded: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val on = cs.onSurface

    @Composable
    fun btn(icon: ImageVector, tip: String, onLongClick: (() -> Unit)? = null, onClick: () -> Unit) {
        IconTooltip(tip) {
            if (onLongClick != null) {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .combinedClickable(onClick = onClick, onLongClick = onLongClick, onClickLabel = tip),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, tip, Modifier.size(24.dp), tint = on)
                }
            } else {
                IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) { Icon(icon, tip, Modifier.size(24.dp), tint = on) }
            }
        }
    }

    val align = when (position) {
        ThreadFabPosition.LEFT -> Alignment.Start
        ThreadFabPosition.MIDDLE -> Alignment.CenterHorizontally
        ThreadFabPosition.RIGHT -> Alignment.End
    }
    Column(horizontalAlignment = align, verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (newCount > 0 || hasOp || hasMine || onSummarize != null || onAsk != null || hasComments) Surface(color = cs.surfaceContainerHigh, shape = CircleShape, shadowElevation = 3.dp) {
        Row(Modifier.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (newCount > 0) {
                // The new-comments stepper, on its own tonal segment.
                Row(
                    Modifier.height(48.dp).clip(CircleShape).background(on.copy(alpha = 0.08f)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    btn(Icons.Rounded.KeyboardArrowUp, "Previous new comment", onClick = onPrevNew)
                    Text("$newCount new", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = on)
                    btn(Icons.Rounded.KeyboardArrowDown, "Next new comment", onClick = onNextNew)
                }
            }
            if (hasOp) btn(Icons.Rounded.RecordVoiceOver, "OP's comments (long-press for previous)", onLongClick = onPrevOp, onClick = onOp)
            if (hasMine) btn(Icons.Rounded.Person, "Your comments (long-press for previous)", onLongClick = onPrevMine, onClick = onMine)
            onSummarize?.let { btn(Icons.Rounded.AutoAwesome, "Summarize thread", onClick = it) }
            onAsk?.let { btn(Icons.Rounded.Forum, "Ask about this thread", onClick = it) }
            if (hasComments) {
                // Its partner (#322): the previous top-level comment, or from the first, the post.
                btn(Icons.Rounded.KeyboardArrowUp, "Previous top-level comment", onClick = onPrevTop)
                // The main action: a filled accent circle. Tap for next
                // top-level comment, long-press for previous.
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .combinedClickable(onClick = onNext, onLongClick = onPrev, onClickLabel = "Next top-level comment"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Next top-level comment (long-press for previous)", tint = cs.onPrimary)
                }
            }
        }
    }
    when (button) {
        ThreadFab.NEW_COMMENT -> CollapsingFab(NewCommentIcon, button.label, expanded, onClick = onComment)
        ThreadFab.SCROLL_TOP -> CollapsingFab(Icons.Rounded.VerticalAlignTop, button.label, expanded, onClick = onTop)
        ThreadFab.OFF -> {}
    }
    }
}

// ---------------------------------------------------------------------------
// Post header
// ---------------------------------------------------------------------------

/**
 * The post itself. [fresh]: the post as just fetched with its comments
 * (seeds the shared overrides so the feed card reflects it when you go back);
 * false for the feed's copy shown while loading, which can be stale.
 */
@Composable
private fun PostHeader(post: Post, fresh: Boolean, translate: (@Composable (Dp) -> Unit)? = null, vm: CommentsViewModel? = null) {
    // A crosspost whose original the thread left out fills in once it's fetched.
    val p = rememberCrosspost(post)
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(p) { if (fresh) app.postOverrides.syncFromServer(p) }
    val overrides by app.postOverrides.state.collectAsState()
    val ov = overrides[p.id]
    val likes = if (ov != null) ov.likes else p.likes
    val score = ov?.score ?: p.score
    val saved = ov?.saved ?: p.saved
    val numComments = ov?.numComments ?: p.numComments

    fun vote(dir: Int) {
        val o = app.postOverrides
        val current = PostOverrides.dirOf(o.effective(p).likes)
        val target = if (current == dir) 0 else dir
        o.setVote(p, target)
        // Same learning as a vote on the card.
        val learner = app.forYou.learner
        learner.vote(p, current, target)
        scope.launch {
            try {
                app.repository.vote(p.fullname, target)
            } catch (e: Exception) {
                learner.vote(p, target, current)
                o.setVote(p, current)
                nav.showActionError("vote", e)
            }
        }
    }

    fun toggleSave() {
        val o = app.postOverrides
        val next = !o.effective(p).saved
        o.setSaved(p, next)
        val learner = app.forYou.learner
        learner.save(p, next)
        if (next) PostReminders.offer(p) else PostReminders.cancel(p.id)
        scope.launch {
            try {
                app.repository.setSaved(p.fullname, next)
            } catch (e: Exception) {
                o.setSaved(p, !next)
                learner.save(p, !next)
                nav.showActionError(if (next) "save" else "unsave", e)
            }
        }
    }

    val settings by app.settings.state.collectAsState()
    // Settings → Mark what you voted on: the comments' glow on the post too (#141).
    val votes = LocalVoteColors.current
    val glow = if (!settings.voteEdge || !settings.voteGlow) null else when (likes) {
        true -> votes.up
        false -> votes.down
        null -> null
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    if (settings.postDisplay.isCalm) {
        CalmPostHeader(p, fresh, score, likes, saved, numComments, ::vote, ::toggleSave, translate, Modifier.voteGlow(glow, rtl, fadeTop = true), settings.postPageTitleTextScale.toFloat(), vm)
        return
    }
    val own = vm != null && app.session.username.isNotEmpty() && p.author == app.session.username

    Column(Modifier.fillMaxWidth().voteGlow(glow, rtl, fadeTop = true).padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp)) {
        // Your post's Edit at the end of the community's lines (#402), a round button.
        Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
        Text(
            subredditName(p.subredditPrefixed),
            Modifier.liftedAway(LocalCommunityLift.current, LiftPart.NAME).clickable { nav.openSubreddit(p.subreddit) },
            fontWeight = FontWeight.Bold,
            color = cs.primary,
        )
        LocalCommunityLift.current?.let { l ->
            val style = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold, color = cs.primary)
            SideEffect { l.headerStyle = style }
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                nameThen(userName(p.author), "", userColor(p.author)),
                Modifier.weight(1f, fill = false).clip(CircleShape).clickable { nav.openUser(p.author) },
                inlineContent = namePillContent(userName(p.author), userColor(p.author), 12.sp) { nav.openUser(p.author) },
                fontSize = 12.sp,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            PostAge(p, 12.sp)
            p.authorFlair?.takeIf { settings.userFlairsPosts }?.let {
                Spacer(Modifier.width(6.dp))
                FlairChip(it)
            }
        }
        }
        if (own) OwnPostMenu(p, vm!!, nav) { open -> HeaderEditButton(open, PostHeaderCorners(JOIN / 2, JOIN / 2)) }
        }
        Spacer(Modifier.height(12.dp))
        // Settings › Post page title (#342) on top of the titles' size.
        val titleStyle = MaterialTheme.typography.titleLarge
        ScaledText(TextKind.TITLE) { Text(p.title, style = titleStyle.copy(fontSize = titleStyle.fontSize * settings.postPageTitleTextScale.toFloat(), fontWeight = postTitleWeight(settings.postTitleWeight, FontWeight.Bold), lineHeight = 1.3.em)) }
        // Settings › Post flair off (#359): none on the post page either.
        p.linkFlair?.takeIf { settings.postFlairs }?.let {
            Spacer(Modifier.height(8.dp))
            com.bennybar.luli_for_reddit.feature.feed.Flair(it, from = p)
        }
        p.crosspostFrom?.let { from ->
            Spacer(Modifier.height(8.dp))
            // A tap opens the original post and its comments (#100).
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable(enabled = p.crosspostId != null, onClickLabel = "Open the original post") {
                        nav.push(Route.Post(from, p.crosspostId!!))
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Repeat, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text("Crossposted from ${subredditName(from)}", fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
        }
        ReminderLine(p)
        Spacer(Modifier.height(12.dp))
        PostMedia(p, nav)
        PollOptions(p)
        // Gallery/image/link posts can carry a body too — show it whenever
        // there's selftext, not only for pure self-posts.
        PostBody(p)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The feed's pill: each arrow has its own press (#443); this page had its own copy, still sharing one.
            com.bennybar.luli_for_reddit.feature.feed.VotePill(score, likes, onUp = { vote(1) }, onDown = { vote(-1) })
            Spacer(Modifier.width(8.dp))
            // The comment count, and the comments' sort joined to it (#402): it was in the bar.
            val sortPress = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            val pill = com.bennybar.luli_for_reddit.ui.pressMorphShape(sortPress, 18.dp)
            Row(
                Modifier
                    .height(36.dp)
                    .clip(pill)
                    .border(1.dp, cs.outlineVariant, pill)
                    .padding(start = 12.dp, end = if (vm != null) 0.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Chat, null, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(compactNumber(numComments), style = MaterialTheme.typography.labelLarge)
                if (vm != null) {
                    Spacer(Modifier.width(8.dp))
                    VerticalDivider(Modifier.height(20.dp), color = cs.outlineVariant)
                    CommentSortMenu(vm) { open ->
                        IconButton(onClick = open, modifier = Modifier.size(40.dp, 36.dp), interactionSource = sortPress) {
                            Icon(Icons.AutoMirrored.Rounded.Sort, "Sort comments", Modifier.size(20.dp), tint = cs.onSurfaceVariant)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            translate?.invoke(24.dp)
            ToggleIcon(saved, { toggleSave() }, Icons.Rounded.Bookmark, Icons.Rounded.BookmarkBorder, "Save")
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
    }
}

/**
 * A row of [leading] children from the start and the rest from the end, vertically centred.
 * When they don't all fit, child [droppable] is left out rather than pushing the last ones
 * off the edge (#467).
 */
@Composable
private fun ActionRow(modifier: Modifier, leading: Int, droppable: Int, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content, modifier) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        val shown = if (placeables.sumOf { it.width } > width && droppable < placeables.size) placeables.indices - droppable else placeables.indices.toList()
        val height = shown.maxOfOrNull { placeables[it].height } ?: 0
        layout(width, height) {
            var x = 0
            for (i in shown.filter { it < leading }) {
                val pl = placeables[i]
                pl.place(x, (height - pl.height) / 2)
                x += pl.width
            }
            var end = width
            for (i in shown.filter { it >= leading }.reversed()) {
                val pl = placeables[i]
                end -= pl.width
                pl.place(end, (height - pl.height) / 2)
            }
        }
    }
}

/**
 * The Calm post header: subreddit avatar + [r/sub / u/author · age] + a
 * Join pill, a 24sp regular title, the flair pill, media (radius 22) and
 * the connected vote group, then the comment count.
 */
@Composable
private fun CalmPostHeader(
    p: Post,
    fresh: Boolean,
    score: Int,
    likes: Boolean?,
    saved: Boolean,
    numComments: Int,
    vote: (Int) -> Unit,
    toggleSave: () -> Unit,
    translate: (@Composable (Dp) -> Unit)?,
    glow: Modifier,
    titleScale: Float, // Settings › Post page title (#342)
    vm: CommentsViewModel?,
) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val signedIn = app.session.username.isNotEmpty()
    val settings by app.settings.state.collectAsState()
    // Membership (and the icon, when the feed hadn't one) come from the subreddit's about,
    // asked at once, while the comments load too (#424): the loading page's header and the
    // loaded one share the one request.
    val about by androidx.compose.runtime.produceState<Subreddit?>(null, p.subreddit) {
        value = CommunityAbout.get(p.subreddit).await()
    }
    // The card's icon, already loaded, so it shows at once rather than reloading (#424).
    val iconUrl = p.subredditIcon ?: SubredditIcons.icon(p.subreddit) ?: about?.iconUrl
    // Saveable: the header is a list item, and a plain remember forgot it once scrolled away.
    var joinedOverride by rememberSaveable(p.subreddit) { mutableStateOf<Boolean?>(null) }
    // Until the about answers, the subscriptions already loaded say it: Join showed only
    // with the comments, popping in beside the name (#424).
    val known = remember(p.subreddit) {
        app.repository.loadedSubscriptions?.let { subs -> subs.any { it.name.equals(p.subreddit, ignoreCase = true) } }
    }
    val joined = joinedOverride ?: about?.userIsSubscriber ?: known
    // The bar's copy of the community (#348) uses this icon too: no second request for it.
    val lift = LocalCommunityLift.current
    LaunchedEffect(lift, iconUrl) { iconUrl?.let { lift?.iconUrl = it } }

    Column(Modifier.fillMaxWidth().then(glow).padding(start = 20.dp, top = 4.dp, end = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Settings › Subreddit icons: Letter keeps the circle, Hidden drops it (#343).
            val icons = app.settings.value
            if (!icons.subredditIconsHidden) {
                Box {
                    LetterAvatar(
                        p.subreddit,
                        size = 40.dp,
                        container = cs.secondaryContainer,
                        content = cs.onSecondaryContainer,
                        imageUrl = iconUrl?.takeIf { icons.subredditIcons },
                        // It goes up into the bar as the page scrolls (#348); the poster's
                        // picture on it stays with the post.
                        modifier = Modifier.liftedAway(lift, LiftPart.ICON).clickable { nav.openSubreddit(p.subreddit) },
                    )
                    // The poster's picture on the community's, as on the cards (#306).
                    if (icons.postAvatars) {
                        PosterBadge(
                            p, 18.dp, cs.surface,
                            Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp)
                                .then(if (lift != null) Modifier.placedAs { lift.headerBadge = it } else Modifier),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                // Bolder (#417), and the bar's copy takes the same weight, so it doesn't jump as it lands.
                val nameWeight = FontWeight.SemiBold
                Text(
                    subredditName(p.subredditPrefixed.ifEmpty { p.subreddit }),
                    Modifier.liftedAway(lift, LiftPart.NAME).clickable { nav.openSubreddit(p.subreddit) },
                    fontSize = 15.sp,
                    fontWeight = nameWeight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                lift?.let { l ->
                    val style = LocalTextStyle.current.withColor(LocalContentColor.current).copy(fontSize = 15.sp, fontWeight = nameWeight)
                    SideEffect { l.headerStyle = style }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        nameThen(userName(p.author), "", userColor(p.author)),
                        Modifier.weight(1f, fill = false).clip(CircleShape).clickable { nav.openUser(p.author) },
                        inlineContent = namePillContent(userName(p.author), userColor(p.author), 12.5.sp) { nav.openUser(p.author) },
                        fontSize = 12.5.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    PostAge(p, 12.5.sp)
                    p.authorFlair?.takeIf { settings.userFlairsPosts }?.let {
                        Spacer(Modifier.width(6.dp))
                        FlairChip(it)
                    }
                }
            }
            val own = vm != null && signedIn && p.author == app.session.username
            val showJoin = signedIn && joined != null && settings.postJoinButton
            if (showJoin || own) Spacer(Modifier.width(8.dp))
            // Your post's Edit joined to Join, like the vote buttons (#402): Join's inner corners
            // round out once you're in, as a voted segment's do. Alone, each is round.
            if (showJoin && joined != null) {
                val joinPress = remember { MutableInteractionSource() }
                val joinShape = calmSegmentShape(JOIN / 2, if (own) 6.dp else JOIN / 2, JOIN / 2, on = joined, interaction = joinPress)
                // + to join, ✓ to leave, as on the community page (#277, #306); hidden with
                // Settings › Posts & comments › Join button on posts (#383).
                val label = subredditName(p.subredditPrefixed.ifEmpty { "r/${p.subreddit}" })
                FilledTonalIconToggleButton(
                    checked = joined,
                    onCheckedChange = { next ->
                        joinedOverride = next
                        app.scope.launch {
                            try {
                                app.repository.setSubscribed(p.subreddit, next)
                                com.bennybar.luli_for_reddit.feature.home.SubscriptionsViewModel.changed.value++
                                // One tap leaves, so leaving can be undone (#383).
                                if (!next) nav.showSnackbar("Left $label", actionLabel = "Undo") {
                                    joinedOverride = true
                                    app.scope.launch {
                                        try {
                                            app.repository.setSubscribed(p.subreddit, true)
                                            com.bennybar.luli_for_reddit.feature.home.SubscriptionsViewModel.changed.value++
                                        } catch (e: Exception) {
                                            joinedOverride = false
                                            nav.showActionError("join", e)
                                        }
                                    }
                                }
                            } catch (e: Exception) {
                                joinedOverride = !next
                                nav.showActionError(if (next) "join" else "leave", e)
                            }
                        }
                    },
                    modifier = Modifier.size(JOIN).semantics { contentDescription = if (joined) "Leave $label" else "Join $label" },
                    shape = joinShape,
                    interactionSource = joinPress,
                ) {
                    AnimatedContent(
                        joined,
                        transitionSpec = { (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.5f) + fadeOut()) },
                        label = "join",
                    ) { j -> Icon(if (j) Icons.Rounded.Check else Icons.Rounded.Add, null) }
                }
            }
            if (own) {
                if (showJoin) Spacer(Modifier.width(2.dp))
                OwnPostMenu(p, vm!!, nav) { open -> HeaderEditButton(open, PostHeaderCorners(if (showJoin) 6.dp else JOIN / 2, JOIN / 2)) }
            }
        }
        ScaledText(TextKind.TITLE) {
            Text(
                p.title,
                Modifier.padding(top = 14.dp),
                fontSize = 24.sp * titleScale,
                fontWeight = postTitleWeight(settings.postTitleWeight, FontWeight.Normal),
                lineHeight = 1.2.em,
                letterSpacing = (-0.01).em,
            )
        }
        p.linkFlair?.takeIf { settings.postFlairs }?.let { CalmFlair(it, Modifier.padding(top = 8.dp), from = p) }
        p.crosspostFrom?.let { from ->
            Spacer(Modifier.height(8.dp))
            // A tap opens the original post and its comments (#100).
            Row(
                Modifier
                    .clip(CircleShape)
                    .clickable(enabled = p.crosspostId != null, onClickLabel = "Open the original post") {
                        nav.push(Route.Post(from, p.crosspostId!!))
                    }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Repeat, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text("Crossposted from ${subredditName(from)}", fontSize = 12.sp, color = cs.onSurfaceVariant)
            }
        }
        ReminderLine(p)
        Spacer(Modifier.height(12.dp))
        PostMedia(p, nav, radius = 22.dp)
        PollOptions(p)
        PostBody(p)
        // Share is the first to go when the row runs out of room (Translate showing, a narrow
        // phone, big text): it's in the ⋯ menu too, and Save, pushed off the edge, wasn't (#467).
        ActionRow(Modifier.padding(top = 12.dp), leading = 2, droppable = if (translate != null) 3 else 2) {
            CalmVoteGroup(score, likes, onUp = { vote(1) }, onDown = { vote(-1) }, height = 40.dp, iconSize = 19.dp, hPad = 14.dp)
            Box(Modifier.padding(start = 8.dp)) {
                if (vm != null) {
                    // The comments' sort joined to their count (#402): it was in the bar.
                    CommentSortMenu(vm) { open ->
                        CalmCountGroup(Icons.Outlined.Chat, compactNumber(numComments), Icons.AutoMirrored.Rounded.Sort, "Sort comments", open, height = 40.dp, iconSize = 18.dp, hPad = 14.dp)
                    }
                } else {
                    CalmPill(Icons.Outlined.Chat, compactNumber(numComments), onClick = null, height = 40.dp, iconSize = 18.dp, hPad = 14.dp)
                }
            }
            translate?.invoke(20.dp)
            CalmGhost(Icons.Rounded.Share, "Share", cs.onSurfaceVariant, {
                app.forYou.learner.share(p)
                nav.share("https://reddit.com${p.permalink}", subject = p.title)
            }, size = 40.dp, iconSize = 20.dp)
            CalmGhost(
                if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                if (saved) "Unsave" else "Save",
                if (saved) cs.primary else cs.onSurfaceVariant,
                toggleSave,
                size = 40.dp,
                iconSize = 20.dp,
            )
        }
        Text(
            "${compactNumber(numComments)} comments",
            Modifier.padding(top = 16.dp, bottom = 10.dp),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

private fun openMedia(p: Post, nav: AppNavigator) {
    when (p.type) {
        // It grows out of the picture at the top of the post (#319).
        PostType.IMAGE -> nav.openImage(p.previewUrl ?: p.url, p.title, thumb = p.previewUrl ?: p.url, source = p.id, aspect = previewAspect(p))
        // A GIF and a video grow out of theirs too (#326).
        PostType.GIF -> if (p.gifMp4Url != null) {
            nav.openVideo(
                p.gifMp4Url, p.title, downloadUrl = p.gifMp4Url, externalUrl = p.url, gif = true,
                source = p.id, aspect = previewAspect(p), thumb = p.previewUrl ?: p.url,
            )
        } else {
            nav.openImage(p.url, p.title, source = p.id, aspect = previewAspect(p))
        }
        PostType.GALLERY -> nav.openGallery(p.gallery, p.title, source = p.id)
        PostType.VIDEO -> nav.openPostVideo(p, thumb = p.previewUrl)
        // A link to a Reddit post (e.g. a crosspost whose original didn't load) opens in Ilay.
        // A share link (Post.shareLink) whose original didn't load is resolved on tap.
        PostType.LINK -> if (p.shareLink) nav.openLink(p.url) else redditPostRoute(p.url)?.let(nav::push) ?: nav.openInBrowser(p.url)
        PostType.SELF -> {}
    }
}

/**
 * [url] at full size, showing [standIn] (a picture already in memory) until it's in. Without
 * transformations Coil keys its memory by the URL alone, as the cards' requests are.
 */
@Composable
private fun rememberStandInRequest(url: String, standIn: String?): coil3.request.ImageRequest {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(url, standIn) {
        coil3.request.ImageRequest.Builder(context).data(url)
            .apply { if (standIn != null && standIn != url) placeholderMemoryCacheKey(standIn) }
            .build()
    }
}

@Composable
private fun PostMedia(p: Post, nav: AppNavigator, radius: androidx.compose.ui.unit.Dp = 16.dp) {
    if (p.type == PostType.SELF) return
    val shape = RoundedCornerShape(corner(radius)) // Settings › Corner roundness (#283)
    val cs = MaterialTheme.colorScheme
    val blurNsfw by app.settings.state.collectAsState()
    val blur = blursNsfw(p, blurNsfw) || p.spoiler
    val label = if (blursNsfw(p, blurNsfw)) "NSFW" else "Spoiler"
    // The picture the card this page opened from showed, already in memory: shown until this
    // one's own is in, instead of a blank. A Reddit Home card's photo is the page's copy, at
    // another URL than the full post's, so without it the photo loaded twice: blank on
    // opening, and blank again when the thread's copy of the post replaced the card's.
    val standIn = remember(p.id) { NavCache.get<Post>(p.id)?.let { it.previewMedUrl ?: it.previewUrl } }
    if (p.type == PostType.GALLERY && p.gallery.isNotEmpty()) {
        // A spoiler / NSFW gallery covers each image, as in the feed (#229, #165): it still
        // swipes, and the first tap reveals them all.
        val cover = if (blur) label else null
        Box(Modifier.padding(bottom = 12.dp)) {
            // Settings › Appearance › Gallery carousel, as on the cards (#427).
            if (p.gallery.size > 1 && blurNsfw.feedGalleryCarousel) GalleryM3Carousel(p.gallery, title = p.title, cover = cover, standIn = standIn, revealKey = p.id)
            else GalleryCarousel(p.gallery, title = p.title, shape = shape, cover = cover, standIn = standIn, revealKey = p.id)
        }
        return
    }
    if (p.type == PostType.LINK) {
        // The link's own picture (a news article's), as its card in the list has it (#130).
        val preview = p.previewUrl
        if (preview != null) {
            val w = p.previewWidth
            val h = p.previewHeight
            val aspect = if (w != null && h != null && h > 0) (w.toFloat() / h).coerceIn(0.5f, 2f) else 16f / 9f
            NsfwBlur(blur, Modifier.padding(bottom = 8.dp), blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = label, shape = shape) {
                AsyncImage(
                    model = rememberStandInRequest(preview, standIn),
                    contentDescription = p.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(shape)
                        .background(cs.surfaceContainerHighest)
                        .clickable { openMedia(p, nav) },
                )
            }
        }
        val inApp = remember(p.url) { redditLinkLabel(p) }
        OutlinedButton(onClick = { openMedia(p, nav) }, modifier = Modifier.padding(bottom = 12.dp)) {
            Icon(if (inApp != null) Icons.Rounded.Link else Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(inApp ?: p.domain, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        return
    }
    val url = p.previewUrl
        ?: (if (p.type == PostType.IMAGE || p.type == PostType.GIF) p.url else null)
        ?: p.gallery.firstOrNull()?.url
    val w = p.previewWidth
    val h = p.previewHeight
    val aspect = if (w != null && h != null && h > 0) (w.toFloat() / h).coerceIn(0.5f, 2f) else 16f / 9f
    // A GIF moves here as in the feed, through Reddit's mp4 of it, instead of one still frame
    // (#323), and a video plays as in the feed (#418), under Settings › Autoplay; a spoiler
    // or NSFW one once revealed.
    val clip = when (p.type) {
        PostType.GIF -> p.gifMp4Url
        PostType.VIDEO -> if (playsInline(p)) postVideoUrl(p).takeIf { it.isNotEmpty() && !it.lowercase().endsWith(".gif") } else null
        else -> null
    }
    if (clip != null && (!blur || p.id in RevealedMedia.ids) && autoplayNow(blurNsfw)) {
        // The full-screen player grows out of it and back (#326).
        BoxWithConstraints(Modifier.padding(bottom = 12.dp).fillMaxWidth().mediaSource(p.id, shape).clip(shape)) {
            androidx.compose.runtime.key(p.id) {
                InlineVideo(clip, height = maxWidth / aspect, onTap = { openMedia(p, nav) }, poster = url, page = p.url, silent = p.type == PostType.GIF)
            }
        }
        return
    }
    NsfwBlur(blur, Modifier.padding(bottom = 12.dp), blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = label, shape = shape) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .mediaSource(p.id, shape)
                .clip(shape)
                .background(cs.surfaceContainerHighest)
                .clickable { openMedia(p, nav) },
            contentAlignment = Alignment.Center,
        ) {
            if (url != null) {
                AsyncImage(
                    model = rememberStandInRequest(url, standIn),
                    contentDescription = p.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = rememberPauseWhileScrolling(),
                )
            }
            if (p.type == PostType.VIDEO) {
                Box(Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.54f)).padding(14.dp)) {
                    Icon(Icons.Rounded.PlayArrow, "Play", Modifier.size(36.dp), tint = Color.White)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Comments
// ---------------------------------------------------------------------------

/** "Load more replies" node — a light indented row, not a card. */
@Composable
private fun MoreRow(c: Comment, loading: Boolean, onClick: () -> Unit, start: Dp? = null) {
    val cs = MaterialTheme.colorScheme
    val indent = (c.depth.coerceIn(0, 6) * 8).dp
    Box(Modifier.fillMaxWidth().padding(start = start ?: (10.dp + indent), end = 10.dp, bottom = 8.dp)) {
        TextButton(onClick = onClick, enabled = !loading) {
            if (loading) {
                Loading(Modifier.size(24.dp), color = LocalContentColor.current)
            } else {
                Icon(Icons.Rounded.AddCircleOutline, null, Modifier.size(18.dp), tint = cs.primary)
            }
            Spacer(Modifier.width(8.dp))
            Text(if (c.moreChildren.isEmpty()) "Continue thread →" else if (c.moreCount > 0) "${c.moreCount} more replies" else "More replies")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CommentTile(
    comment: Comment,
    highlighted: Boolean,
    isNew: Boolean, // posted since the user's last visit to this thread
    isOwn: Boolean,
    opAuthor: String,
    collapsed: Boolean,
    settings: Settings,
    actions: ThreadActions,
) {
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val haptic = LocalHapticFeedback.current
    val nav = LocalNavigator.current
    val tapToCollapse = settings.tapToCollapse
    val depth = comment.depth
    val indent = (depth.coerceIn(0, 6) * 8).dp
    val isMod = comment.distinguished == "moderator"
    val nameColor = when {
        isMod -> Color(0xFF4CAF50)
        isOwn -> cs.primary
        // The theme's softer tone, so a name stands apart from the text under it (#185).
        else -> cs.secondary
    }
    val edge = railColors[(depth - 1).coerceIn(0, railColors.size - 1)].copy(alpha = 0.9f)
    // Settings → Mark what you voted on: a glow, or an edge on the other side.
    val voteEdge = if (!settings.voteEdge) null else when (comment.likes) {
        true -> votes.up
        false -> votes.down
        null -> null
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = RoundedCornerShape(com.bennybar.luli_for_reddit.ui.theme.commentCorner(14.dp)) // Settings › Comment corner roundness (#331)
    val toggle = { actions.toggle(comment) }
    // Comment buttons only on tap (#239): a tap shows or hides them (a long-press when
    // a tap collapses), so long-press still collapses for everyone else.
    val buttonsOnTap = settings.commentButtonsOnTap
    var buttonsShown by rememberSaveable(comment.id) { mutableStateOf(false) }
    val showButtons = !buttonsOnTap || buttonsShown
    val reveal = { buttonsShown = !buttonsShown }
    val revealOnLongPress = buttonsOnTap && tapToCollapse

    /** What a swipe on this comment does, per Settings → Swipe actions. */
    fun swipe(a: SwipeAction): SwipeSpec? = when (a) {
        SwipeAction.UPVOTE -> SwipeSpec(a.icon, votes.up) { actions.vote(comment, 1) }
        SwipeAction.DOWNVOTE -> SwipeSpec(a.icon, votes.down) { actions.vote(comment, -1) }
        SwipeAction.SAVE -> SwipeSpec(a.icon, cs.primary) { actions.toggleSave(comment) }
        SwipeAction.REPLY -> SwipeSpec(a.icon, cs.tertiary) { actions.reply(comment) }
        SwipeAction.COLLAPSE -> SwipeSpec(a.icon, cs.secondary) { toggle() }
        SwipeAction.TRANSLATE -> SwipeSpec(a.icon, cs.secondary) { actions.translate(comment) }
        SwipeAction.HIDE, SwipeAction.DISMISS, SwipeAction.HIDE_SUB, SwipeAction.NONE -> null
    }

    SwipeActions(
        enabled = settings.swipeActions,
        start = swipe(settings.swipeCommentStart),
        end = swipe(settings.swipeCommentEnd),
        actionInset = PaddingValues(start = 10.dp + indent, end = 10.dp, bottom = 8.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 10.dp + indent, end = 10.dp, bottom = 8.dp)
                .shadow(1.dp, shape, ambientColor = Color.Black.copy(alpha = 0.05f), spotColor = Color.Black.copy(alpha = 0.08f))
                .clip(shape)
                // A light tint of the accent over the card (10%: 18% was still too dark with a dark
                // accent, #448): primaryContainer is dark in some light
                // palettes (Monochrome), and the text keeps the card's colours (#442).
                .background(if (highlighted) cs.primary.copy(alpha = 0.10f).compositeOver(cs.surfaceContainerLow) else cs.surfaceContainerLow)
                .then(if (highlighted) Modifier.border(1.5.dp, cs.primary, shape) else Modifier)
                .voteGlow(voteEdge.takeIf { settings.voteGlow }, rtl)
                // Colored depth edge (only on replies), full height — drawn,
                // not laid out, so it costs no extra layout pass.
                .drawBehind {
                    val w = 4.dp.toPx()
                    if (depth > 0) drawRect(edge, Offset(if (rtl) size.width - w else 0f, 0f), Size(w, size.height))
                    if (voteEdge != null && !settings.voteGlow) drawRect(voteEdge, Offset(if (rtl) 0f else size.width - w, 0f), Size(w, size.height))
                }
                .padding(start = if (depth > 0) 4.dp else 0.dp),
        ) {
            // Long-press collapses the whole subtree; tap re-expands a collapsed
            // comment (so a tap can't accidentally collapse) unless tap-to-collapse is on.
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (collapsed || tapToCollapse) {
                                // A light tick as it folds or unfolds, as a long press gives (#482).
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                toggle()
                            } else if (buttonsOnTap) reveal()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            if (revealOnLongPress && !collapsed) reveal() else toggle()
                        },
                    )
                    .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Everything but the end items, so a collapsed one's pill doesn't take the name's
                // or the flair's room (#434): a weighted spacer shared it with them.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    // Tapping the avatar/name opens the commenter's profile.
                    // The name is measured first and never gives way: the flair (weighted,
                    // so it gets what's left) is what truncates (#96). Without a flair the name
                    // does, so a NEW badge at the end isn't cut to "NE" (#412).
                    Row(
                        Modifier
                            .then(if (comment.authorFlair == null || !settings.userFlairsComments) Modifier.weight(1f, fill = false) else Modifier)
                            // A pill while pressed, not a rectangle (#463).
                            .clip(CircleShape)
                            .clickable(enabled = comment.author != "[deleted]") { nav.openUser(comment.author) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!LocalHideAuthorDots.current) {
                            AuthorDot(comment.author, 20)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            userName(comment.author),
                            Modifier.userPill(userColor(comment.author)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = userColor(comment.author)?.let(::userPillText) ?: nameColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (settings.commentBadges && comment.author == opAuthor && comment.author != "[deleted]") {
                        Spacer(Modifier.width(6.dp))
                        Badge("OP", cs.primaryContainer, cs.onPrimaryContainer, 10.sp)
                    }
                    if (comment.stickied) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.PushPin, "Pinned", Modifier.size(14.dp), tint = cs.primary)
                    }
                    comment.authorFlair?.takeIf { settings.userFlairsComments }?.let {
                        Spacer(Modifier.width(6.dp))
                        FlairChip(it, Modifier.weight(1f, fill = false))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("· ${timeAgo(comment.createdUtc)}", fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1)
                    // The row with the score is hidden: the score sits here (#239), fading in and
                    // out as the buttons hide and show (#244).
                    if (buttonsOnTap) AnimatedVisibility(!showButtons, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                        Text(
                            "  · " + (if (comment.scoreHidden) "–" else compactNumber(comment.score)) + " points",
                            fontSize = 12.5.sp,
                            color = when (comment.likes) { true -> votes.up; false -> votes.down; null -> cs.onSurfaceVariant },
                            maxLines = 1,
                        )
                    }
                }
                // New since your last visit: a dot at the row's end (#415), before a collapsed one's ↕.
                val newDot = isNew && settings.commentBadges
                if (newDot) NewDot()
                if (collapsed) {
                    if (newDot) Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.UnfoldMore, "Expand", Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                }
            }
            if (!collapsed) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .then(commentBodyTap(tapToCollapse, buttonsOnTap, revealOnLongPress, toggle, reveal))
                        .padding(horizontal = 12.dp),
                ) {
                    // Plain text, not selectable: a selectable paragraph is far
                    // heavier to build while scrolling through hundreds of
                    // comments (and swallows taps for tap-to-collapse).
                    // "Copy text" is in the ⋯ menu.
                    ScaledText(TextKind.COMMENT) { BodyWithMedia(comment.body, comment.media, nav, maxMedia = 3) }
                }
                if (!buttonsOnTap) {
                    CommentActionsRow(comment, isOwn, actions)
                } else {
                    // Shown and hidden with a slide and fade, not a jump (#244).
                    AnimatedVisibility(showButtons, enter = commentButtonsIn, exit = commentButtonsOut) { CommentActionsRow(comment, isOwn, actions) }
                    AnimatedVisibility(!showButtons, enter = commentButtonsIn, exit = commentButtonsOut) { Spacer(Modifier.height(8.dp)) }
                }
            } else {
                // Its words without the markdown, as Calm's (#434): "***Right.**" showed as typed.
                val snippet = remember(comment.body) { InboxSnippet.of(comment.body) }
                // In the comment's own text style and size (Settings › text size), only greyed (#434).
                ScaledText(TextKind.COMMENT) {
                    Text(
                        snippet.media?.label ?: snippet.text,
                        Modifier.padding(start = 40.dp, end = 12.dp, bottom = 8.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, bg: Color, fg: Color, size: androidx.compose.ui.unit.TextUnit) {
    Text(
        text,
        Modifier.clip(CircleShape).background(bg).padding(horizontal = 6.dp, vertical = 3.dp),
        fontSize = size,
        fontWeight = FontWeight.ExtraBold,
        color = fg,
        maxLines = 1,
        style = SlimChipText,
    )
}

/**
 * A chip's own line height, hugging its text (#415): the inherited one (24sp, for body
 * text) made OP and flair chips about twice the height of their words.
 */
internal val SlimChipText = androidx.compose.ui.text.TextStyle(
    lineHeight = 14.sp,
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center,
        androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

/** A comment added since your last visit (#415): a small dot at the header's end, in place of a "NEW" label. */
@Composable
private fun NewDot() {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.padding(start = 6.dp).size(8.dp).clip(CircleShape).background(cs.tertiary)
            .semantics { contentDescription = "New" },
    )
}

/**
 * Settings → Mark comments you voted on (#122): the vote's colour glows softly from
 * the comment's top corner (the end side), fading in and out with the vote; post
 * cards too (#173). A still gradient, drawn: nothing to lay out or animate while
 * scrolling.
 */
@Composable
internal fun Modifier.voteGlow(color: Color?, rtl: Boolean, fadeTop: Boolean = false): Modifier {
    var last by remember { mutableStateOf(color ?: Color.Transparent) }
    if (color != null) last = color
    val shown by animateFloatAsState(if (color != null) 1f else 0f, tween(350), label = "voteGlow")
    if (shown == 0f) return this
    return drawBehind {
        // Gone by the comment's bottom edge, so it never stops in a line against the next one.
        val radius = minOf(size.height, size.width * 0.9f).coerceAtLeast(1f)
        val glow = Brush.radialGradient(
            listOf(last.copy(alpha = 0.34f * shown), last.copy(alpha = 0.10f * shown), Color.Transparent),
            center = Offset(if (rtl) 0f else size.width, 0f),
            radius = radius,
        )
        if (!fadeTop) {
            drawRect(glow)
            return@drawBehind
        }
        // Calm's rows have no card: fade in from the row's top too, so it doesn't stop
        // in a line against the comment above (#141). Only voted rows pay for the layer.
        val fade = minOf(32.dp.toPx(), size.height * 0.45f)
        drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint())
        drawRect(glow)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), startY = 0f, endY = fade), blendMode = BlendMode.DstIn)
        drawContext.canvas.restore()
    }
}

/**
 * A user's flair in this community, next to their name (#31): its text, with its emoji drawn
 * inline. A slim pill, as coloured names (#415); grey was too faint, so it's in the accent again.
 */
@Composable
internal fun FlairChip(flair: UserFlair, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val (text, emoji) = com.bennybar.luli_for_reddit.feature.feed.rememberFlairText(flair)
    // Beside a long name there may be next to no room left: then no chip, rather than an
    // empty one or a lone "…" (#193). An image-only flair needs less than one with words.
    if (flair.parts.none { !it.text.isNullOrBlank() || it.emojiUrl != null }) return // blank: nothing to show
    val wordless = flair.parts.all { it.text.isNullOrBlank() }
    // Cut short, a tap shows it whole (#209).
    var cut by remember { mutableStateOf(false) }
    var full by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier) {
        if (maxWidth < if (wordless) 30.dp else 52.dp) return@BoxWithConstraints
        Text(
            text,
            // Lightly tinted, as post flairs are (#131).
            Modifier.widthIn(max = 200.dp).clip(CircleShape)
                .then(if (cut) Modifier.clickable { full = true } else Modifier)
                .background(cs.secondaryContainer).padding(horizontal = 7.dp, vertical = 3.dp),
            fontSize = 11.sp,
            color = cs.onSecondaryContainer,
            style = SlimChipText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            inlineContent = emoji,
            onTextLayout = { cut = it.hasVisualOverflow },
        )
        DropdownMenu(expanded = full, onDismissRequest = { full = false }) {
            Text(
                text,
                Modifier.widthIn(max = 280.dp).padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                inlineContent = emoji,
            )
        }
    }
}

@Composable
private fun CommentActionsRow(c: Comment, isOwn: Boolean, actions: ThreadActions) {
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val up = c.likes == true
    val down = c.likes == false
    var menu by remember { mutableStateOf(false) }

    @Composable
    // [vote] 1 / -1: a vote arrow, which stretches when cast (#515).
    fun small(icon: ImageVector, desc: String, tint: Color, on: Boolean = false, vote: Int = 0, onClick: () -> Unit) {
        IconButton(onClick = onClick, modifier = Modifier.size(36.dp)) {
            Icon(icon, desc, Modifier.size(18.dp).then(if (vote != 0) Modifier.voteStretch(on, vote > 0) else Modifier), tint = tint)
        }
    }

    // Deep in a thread the row is narrow: "Reply" loses its word so ⋯ stays on screen (#215).
    // Only when it doesn't fit, measured (#434): a fixed width dropped it from the 4th level
    // with room to spare, and kept it at large font sizes when there wasn't.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val score = if (c.scoreHidden) "–" else compactNumber(c.score)
    // Padding, ↑ ↓, Reply's icon and padding, Collapse, Save, ⋯.
    val compact = !wordsFit(maxWidth, 8.dp + 36.dp * 2 + 38.dp + 36.dp * 3, score to 12.sp, "Reply" to 12.5.sp)
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        small(Icons.Rounded.ArrowUpward, "Upvote", if (up) votes.up else cs.onSurfaceVariant, up, vote = 1) { actions.vote(c, 1) }
        Text(
            if (c.scoreHidden) "–" else compactNumber(c.score),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (up) votes.up else if (down) votes.down else cs.onSurfaceVariant,
        )
        small(Icons.Rounded.ArrowDownward, "Downvote", if (down) votes.down else cs.onSurfaceVariant, down, vote = -1) { actions.vote(c, -1) }
        TextButton(
            onClick = { actions.reply(c) },
            contentPadding = PaddingValues(horizontal = 8.dp),
            modifier = Modifier.heightIn(min = 36.dp),
            colors = androidx.compose.material3.ButtonDefaults.textButtonColors(contentColor = cs.onSurfaceVariant),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Reply, if (compact) "Reply" else null, Modifier.size(16.dp))
            if (!compact) {
                Spacer(Modifier.width(6.dp))
                Text("Reply", fontSize = 12.5.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        small(Icons.Rounded.UnfoldLess, "Collapse thread", cs.onSurfaceVariant) { actions.toggle(c) }
        small(
            if (c.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            if (c.saved) "Unsave" else "Save",
            if (c.saved) cs.primary else cs.onSurfaceVariant,
            c.saved,
        ) { actions.toggleSave(c) }
        Box {
            small(Icons.Rounded.MoreHoriz, "More", cs.onSurfaceVariant) { menu = true }
            DropdownMenuPopup(expanded = menu, onDismissRequest = { menu = false }) {
                CommentMenuItems(c, isOwn, actions) { f ->
                    menu = false
                    f()
                }
            }
        }
    }
    }
}

/**
 * A comment's text in a sheet, to select any part of it and copy that (#198).
 * [onQuote] (signed in): the selection's menu also has Quote, which closes the
 * sheet and hands over the selected text (#337).
 */
@OptIn(ExperimentalMaterial3Api::class)
private fun showSelectText(body: String, onQuote: ((String) -> Unit)? = null) {
    Overlays.launch { done ->
        // Full height inside, so it opens half way up and drags up to the whole screen (#363);
        // before, it was only as tall as the comment, a thin strip with the menu over it.
        ModalBottomSheet(onDismissRequest = done, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)) {
            Column(
                Modifier.fillMaxWidth().fillMaxHeight().verticalScroll(rememberScrollState()).navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            ) {
                Text("Select text", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Long press a word, then drag to choose", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                RedditMarkdown(
                    body,
                    selectable = true,
                    onQuote = onQuote?.let { quote -> { text: String -> done(); quote(text) } },
                )
            }
        }
    }
}

/** " · 3h" after the author's name; a tap shows the full date and time, another the age again (#557). */
@Composable
private fun PostAge(p: Post, fontSize: TextUnit) {
    var full by rememberSaveable(p.id) { mutableStateOf(false) }
    val context = LocalContext.current
    Text(
        " · ${if (full) fullDate(context, p.createdUtc) else timeAgo(p.createdUtc)}",
        Modifier.clip(CircleShape).clickable(onClickLabel = if (full) "Show age" else "Show date") { full = !full },
        fontSize = fontSize,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

/** The comment [c] answers, in a sheet over the thread (#558); [onGo] leads to it. */
@OptIn(ExperimentalMaterial3Api::class)
private fun showParentComment(c: Comment, onGo: () -> Unit) {
    Overlays.launch { done ->
        ModalBottomSheet(onDismissRequest = done) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            ) {
                // The button up here: under a long comment it was far below.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(userName(c.author), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(timeAgoPhrase(c.createdUtc), "${compactNumber(c.score)} points".takeIf { !c.scoreHidden }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    FilledTonalButton(onClick = { done(); onGo() }) { Text("Go to comment") }
                }
                Spacer(Modifier.height(12.dp))
                ScaledText(TextKind.COMMENT) { BodyWithMedia(c.body, c.media, LocalNavigator.current, maxMedia = 3) }
            }
        }
    }
}

/** The comment ⋯ menu's entries; [pick] closes the menu then runs the action. */
@Composable
private fun ColumnScope.CommentMenuItems(
    c: Comment,
    isOwn: Boolean,
    actions: ThreadActions,
    withSave: Boolean = false,
    pick: (() -> Unit) -> Unit,
) {
    // Material 3 Expressive menu groups: share-ish actions, then block,
    // then moderator actions. Your own comment's Edit / Delete come first (#203).
    val groups = buildList<@Composable ColumnScope.() -> Unit> {
        if (isOwn) {
            add {
                DropdownMenuItem(text = { Text("Edit") }, leadingIcon = { Icon(Icons.Outlined.Edit, null) }, onClick = { pick { actions.edit(c) } })
                DropdownMenuItem(text = { Text("Delete") }, leadingIcon = { Icon(Icons.Outlined.Delete, null) }, onClick = { pick { actions.delete(c) } })
            }
        }
        add {
            // When it was written, in full: the row only has room for "3h" (#557).
            Text(
                fullDate(LocalContext.current, c.createdUtc),
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (c.parentId.startsWith("t1_")) DropdownMenuItem(text = { Text("Show parent") }, leadingIcon = { Icon(Icons.Outlined.ArrowUpward, null) }, onClick = { pick { actions.showParent(c) } }) // #558
            if (withSave) DropdownMenuItem(text = { Text(if (c.saved) "Unsave" else "Save") }, leadingIcon = { Icon(if (c.saved) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder, null) }, onClick = { pick { actions.toggleSave(c) } })
            DropdownMenuItem(
                text = { Text(if (c.fullname in actions.translatedComments) "Show original" else "Translate") },
                leadingIcon = { Icon(Icons.Outlined.Translate, null) },
                onClick = { pick { actions.translate(c) } },
            )
            DropdownMenuItem(text = { Text("Copy text") }, leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) }, onClick = { pick { copyToClipboard(c.body) } })
            // Part of it (#198), as iOS's: long press stays collapse.
            DropdownMenuItem(
                text = { Text("Select text") },
                leadingIcon = { Icon(Icons.Outlined.SelectAll, null) },
                onClick = {
                    pick {
                        // Quote (#337): reply to this comment with the selection quoted.
                        val quote = if (app.session.username.isEmpty()) null else { text: String ->
                            quoteForReply(text).takeIf { it.isNotEmpty() }?.let { actions.reply(c, it) }
                            Unit
                        }
                        showSelectText(c.body, quote)
                    }
                },
            )
            if (c.permalink.isNotEmpty()) DropdownMenuItem(text = { Text("Share") }, leadingIcon = { Icon(Icons.Outlined.Share, null) }, onClick = { pick { actions.share(c) } })
            DropdownMenuItem(text = { Text("Share as image") }, leadingIcon = { Icon(Icons.Outlined.Image, null) }, onClick = { pick { actions.shareImage(c) } })
        }
        if (!isOwn && c.author != "[deleted]") {
            add {
                DropdownMenuItem(text = { Text("Report") }, leadingIcon = { Icon(Icons.Outlined.Flag, null) }, onClick = { pick { actions.report(c) } }) // #221, as iOS
                DropdownMenuItem(text = { Text("Colour ${userName(c.author)}") }, leadingIcon = { Icon(Icons.Outlined.Palette, null) }, onClick = { pick { actions.colour(c) } }) // #407
                // Their comments left out of every thread, here only (#453); undone from "N comments hidden · Why?".
                DropdownMenuItem(
                    // A word joiner after "u/": a long name wraps whole, not after the slash.
                    text = { Text("Hide comments from ${userName(c.author).replace("/", "/\u2060")}") },
                    leadingIcon = { Icon(Icons.Outlined.VisibilityOff, null) },
                    onClick = { pick { actions.hideUser(c) } },
                )
                DropdownMenuItem(text = { Text("Block ${userName(c.author)}") }, leadingIcon = { Icon(Icons.Outlined.Block, null) }, onClick = { pick { actions.block(c) } })
            }
        }
        // Moderators of this community (the post says so) can act on comments too.
        if (actions.post?.canModPost == true) {
            add {
                DropdownMenuItem(text = { Text("Approve") }, leadingIcon = { Icon(Icons.Outlined.CheckCircle, null) }, onClick = { pick { actions.mod(c, "Approved") { it.modApprove(c.fullname) } } })
                DropdownMenuItem(text = { Text("Remove") }, leadingIcon = { Icon(Icons.Outlined.RemoveCircle, null) }, onClick = { pick { actions.mod(c, "Removed") { it.modRemove(c.fullname) } } })
                DropdownMenuItem(
                    text = { Text("Remove as spam") },
                    leadingIcon = { Icon(Icons.Outlined.Report, null) },
                    onClick = { pick { actions.mod(c, "Removed as spam") { it.modRemove(c.fullname, spam = true) } } },
                )
                if (isOwn) {
                    val distinguished = c.distinguished == "moderator"
                    DropdownMenuItem(
                        text = { Text(if (distinguished) "Undistinguish" else "Distinguish as mod") },
                        leadingIcon = { Icon(Icons.Outlined.Shield, null) },
                        onClick = {
                            pick {
                                actions.mod(c, if (distinguished) "Undistinguished" else "Distinguished") {
                                    it.modDistinguish(c.fullname, if (distinguished) "no" else "yes")
                                }
                            }
                        },
                    )
                }
            }
        }
    }
    groups.forEachIndexed { i, group ->
        if (i > 0) Spacer(Modifier.height(MenuDefaults.GroupSpacing))
        DropdownMenuGroup(shapes = MenuDefaults.groupShape(i, groups.size)) { group() }
    }
}

// ---------------------------------------------------------------------------
// Calm comments
// ---------------------------------------------------------------------------

private val CalmRadius = 24.dp

/** The rails' spacing (#166): each one this far from the last, the first this far from the container's edge. */
private val CalmRailStep = 12.dp

/** Where a Calm comment's text starts at [depth]: past its rails. */
private fun calmIndent(depth: Int) = 16.dp + CalmRailStep * depth.coerceIn(0, 8)

/** A row's rails: its [depth] and its neighbours', so each line runs on unbroken and has round ends where it starts and stops. */
@Immutable
private class CalmRails(val depth: Int, val prev: Int, val next: Int)

/**
 * Draws a row's [rails]: one line per ancestor, joined row to row (#166). On what the
 * row's content draws, not the row: a swipe slides the comment over a background that
 * would hide them, and the lines go with it (#175). Drawn, not laid out (no extra
 * layout pass per depth).
 */
private fun Modifier.calmRails(rails: CalmRails) = drawBehind {
    val w = 2.5.dp.toPx()
    val inset = 6.dp.toPx() // where a line starts or stops, so its round end shows
    for (l in 0 until rails.depth.coerceAtMost(8)) {
        val x = (CalmRailStep * (l + 1)).toPx()
        val cx = if (layoutDirection == LayoutDirection.Rtl) size.width - x else x
        // A line starts on its first reply and stops on the last one under it.
        val top = if (rails.prev <= l) inset else -w
        val bottom = if (rails.next <= l) size.height - inset else size.height + w
        // A soft colour per depth, as the cards style's edges (#166).
        drawLine(railColors[l % railColors.size], Offset(cx, top), Offset(cx, bottom), w, StrokeCap.Round)
    }
}

/**
 * One row of a Calm thread container (surfaceContainerLow, radius 24, 12dp
 * side margin): [first] rounds the top and adds the container's top inset,
 * [last] rounds the bottom and leaves the 10dp gap to the next thread. Its
 * content draws the rails ([calmRails]). While its comment is swiped
 * ([LocalSwipeDetach], #331), its slice comes loose: [CalmSliceShape] opens a
 * gap above and below it and rounds its corners, drawn, not laid out, so the
 * list doesn't re-measure while it animates. The rows either side ([prevKey],
 * [nextKey]) round the corners that face it as it goes (#339).
 */
@Composable
private fun CalmThreadRow(
    first: Boolean,
    last: Boolean,
    highlighted: Boolean,
    prevKey: String? = null,
    nextKey: String? = null,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val r = com.bennybar.luli_for_reddit.ui.theme.commentCorner(CalmRadius) // Settings › Comment corner roundness (#331)
    val detach = LocalSwipeDetach.current
    val neighbours = LocalSwipeDetachState.current
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = if (last) 10.dp else 0.dp)
            .graphicsLayer {
                val own = detach()
                // Read here, in the draw phase: a neighbour's swipe only redraws this row.
                val top = maxOf(own, neighbours?.of(prevKey) ?: 0f)
                val bottom = maxOf(own, neighbours?.of(nextKey) ?: 0f)
                shape = CalmSliceShape(first, last, r, own, top, bottom)
                clip = true
            }
            // The highlight (search match, a reply just posted) fills the whole slice, the
            // container's top / bottom inset included, so it reaches the rounded edges (#353):
            // drawn after that padding it stopped 6dp short of a thread's first / last card edge.
            .background(com.bennybar.luli_for_reddit.feature.feed.calmCardColor().let { if (highlighted) cs.primary.copy(alpha = 0.10f).compositeOver(it) else it })
            .padding(top = if (first) 6.dp else 0.dp, bottom = if (last) 6.dp else 0.dp),
    ) { content() }
}

/** The gap a swiped Calm row opens above and below its slice (#331). */
private val CalmDetachGap = 4.dp

/**
 * A Calm row's slice of its thread container: [first] / [last] round its top / bottom.
 * [detach] (0 to 1) insets its open edges by up to [CalmDetachGap], so a swiped row reads as a
 * card of its own (#331). [roundTop] / [roundBottom] (0 to 1) round its open edges: its own
 * swipe, or the row beside it coming loose (#339). At 0 it's the plain container slice.
 */
private class CalmSliceShape(
    val first: Boolean,
    val last: Boolean,
    val radius: Dp,
    val detach: Float,
    val roundTop: Float = detach,
    val roundBottom: Float = detach,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { radius.toPx() }
        val gap = with(density) { CalmDetachGap.toPx() } * detach
        val top = if (first) 0f else gap
        val bottom = size.height - if (last) 0f else gap
        val half = ((bottom - top) / 2).coerceAtLeast(0f)
        val rt = CornerRadius((if (first) r else r * roundTop).coerceAtMost(half))
        val rb = CornerRadius((if (last) r else r * roundBottom).coerceAtMost(half))
        return Outline.Rounded(RoundRect(0f, top, size.width, bottom, rt, rt, rb, rb))
    }
}

/**
 * A Calm comment row inside its thread container: 2dp neutral rails per
 * depth (OP's own rail tinted primary), avatar 24 + name + OP + age, the
 * body, and a small ↑ score ↓ · Reply · Collapse · ⋯ row (save in ⋯).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalmCommentRow(
    comment: Comment,
    rails: CalmRails,
    first: Boolean,
    last: Boolean,
    highlighted: Boolean,
    isNew: Boolean,
    isOwn: Boolean,
    opAuthor: String,
    collapsed: Boolean,
    settings: Settings,
    actions: ThreadActions,
    below: (@Composable () -> Unit)? = null,
    prevKey: String? = null,
    nextKey: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val haptic = LocalHapticFeedback.current
    val nav = LocalNavigator.current
    val tapToCollapse = settings.tapToCollapse
    val depth = comment.depth.coerceIn(0, 8)
    val isOp = comment.author == opAuthor && comment.author != "[deleted]"
    val nameColor = when {
        comment.distinguished == "moderator" -> Color(0xFF4CAF50)
        isOwn -> cs.primary
        // The theme's softer tone, so a name stands apart from the text under it (#185).
        else -> cs.secondary
    }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val toggle = { actions.toggle(comment) }
    val up = comment.likes == true
    // Comment buttons only on tap (#239): a tap shows or hides them (a long-press when
    // a tap collapses), so long-press still collapses for everyone else.
    val buttonsOnTap = settings.commentButtonsOnTap
    var buttonsShown by rememberSaveable(comment.id) { mutableStateOf(false) }
    val showButtons = !buttonsOnTap || buttonsShown
    val reveal = { buttonsShown = !buttonsShown }
    val revealOnLongPress = buttonsOnTap && tapToCollapse
    val down = comment.likes == false
    val voteEdge = if (!settings.voteEdge) null else if (up) votes.up else if (down) votes.down else null

    fun swipe(a: SwipeAction): SwipeSpec? = when (a) {
        SwipeAction.UPVOTE -> SwipeSpec(a.icon, votes.up) { actions.vote(comment, 1) }
        SwipeAction.DOWNVOTE -> SwipeSpec(a.icon, votes.down) { actions.vote(comment, -1) }
        SwipeAction.SAVE -> SwipeSpec(a.icon, cs.primary) { actions.toggleSave(comment) }
        SwipeAction.REPLY -> SwipeSpec(a.icon, cs.tertiary) { actions.reply(comment) }
        SwipeAction.COLLAPSE -> SwipeSpec(a.icon, cs.secondary) { toggle() }
        SwipeAction.TRANSLATE -> SwipeSpec(a.icon, cs.secondary) { actions.translate(comment) }
        SwipeAction.HIDE, SwipeAction.DISMISS, SwipeAction.HIDE_SUB, SwipeAction.NONE -> null
    }

    // The row's slice of its thread container slides out whole, the action's pill in the
    // space it leaves (#331): the swipe wraps the container row, not just the comment.
    SwipeActions(
        enabled = settings.swipeActions,
        start = swipe(settings.swipeCommentStart),
        end = swipe(settings.swipeCommentEnd),
        actionInset = PaddingValues(
            start = 12.dp,
            end = 12.dp,
            top = if (first) 0.dp else CalmDetachGap,
            bottom = if (last) 10.dp else CalmDetachGap,
        ),
        detachKey = comment.fullname,
    ) {
    CalmThreadRow(first, last, highlighted, prevKey, nextKey) {
    Column {
        Column(
            Modifier
                .fillMaxWidth()
                .calmRails(rails)
                // This marks your vote.
                .drawBehind {
                    val w = 2.dp.toPx()
                    val top = 10.dp.toPx()
                    val bottom = size.height - 2.dp.toPx()
                    if (voteEdge != null && !settings.voteGlow) {
                        val x = 6.dp.toPx() + w
                        drawRect(voteEdge, Offset(if (rtl) x - w else size.width - x, top), Size(w, (bottom - top).coerceAtLeast(0f)))
                    }
                }
                .voteGlow(voteEdge.takeIf { settings.voteGlow }, rtl, fadeTop = true)
                .padding(start = calmIndent(depth), top = 10.dp, end = 16.dp, bottom = 8.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (collapsed || tapToCollapse) {
                                // A light tick as it folds or unfolds, as a long press gives (#482).
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                toggle()
                            } else if (buttonsOnTap) reveal()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            if (revealOnLongPress && !collapsed) reveal() else toggle()
                        },
                    )
                    // The Expand pill's height either way, so collapsing doesn't shift the row (#434).
                    .heightIn(min = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Everything but the end items, so a collapsed one's pill doesn't take the name's
                // or the flair's room (#434): a weighted spacer shared it with them.
                Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    // The name is measured first and never gives way: the flair (weighted,
                    // so it gets what's left) is what truncates (#96). Without a flair the name
                    // does, so a NEW badge at the end isn't cut to "NE" (#412).
                    Row(
                        Modifier
                            .then(if (comment.authorFlair == null || !settings.userFlairsComments) Modifier.weight(1f, fill = false) else Modifier)
                            // A pill while pressed, not a rectangle (#463).
                            .clip(CircleShape)
                            .clickable(enabled = comment.author != "[deleted]") { nav.openUser(comment.author) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!LocalHideAuthorDots.current) {
                            AuthorDot(comment.author, 24)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            comment.author,
                            Modifier.userPill(userColor(comment.author)),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold, // #524
                            color = userColor(comment.author)?.let(::userPillText) ?: nameColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isOp && settings.commentBadges) {
                        Spacer(Modifier.width(6.dp))
                        Badge("OP", cs.primaryContainer, cs.onPrimaryContainer, 10.sp)
                    }
                    if (comment.stickied) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.PushPin, "Pinned", Modifier.size(14.dp), tint = cs.primary)
                    }
                    comment.authorFlair?.takeIf { settings.userFlairsComments }?.let {
                        Spacer(Modifier.width(6.dp))
                        FlairChip(it, Modifier.weight(1f, fill = false))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("· ${timeAgo(comment.createdUtc)}", fontSize = 13.sp, color = cs.onSurfaceVariant, maxLines = 1)
                    // The row with the score is hidden: the score sits here (#239), fading in and
                    // out as the buttons hide and show (#244).
                    if (buttonsOnTap) AnimatedVisibility(!showButtons, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                        Text(
                            "  · " + (if (comment.scoreHidden) "–" else compactNumber(comment.score)) + " points",
                            fontSize = 13.sp,
                            color = when (comment.likes) { true -> votes.up; false -> votes.down; null -> cs.onSurfaceVariant },
                            maxLines = 1,
                        )
                    }
                }
                // New since your last visit: a dot at the row's end (#415), before a collapsed one's pill.
                val newDot = isNew && settings.commentBadges
                if (newDot) NewDot()
                // It grows in where the row ends, rather than jumping there (#434).
                AnimatedVisibility(collapsed, enter = fadeIn() + scaleIn(initialScale = 0.6f), exit = fadeOut() + scaleOut(targetScale = 0.6f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (newDot) Spacer(Modifier.width(6.dp))
                        CollapsePill(Icons.Rounded.UnfoldMore, "Expand", toggle)
                    }
                }
            }
            if (collapsed) {
                // Pictures, GIFs and videos read as their icon and word, not their link (#377), as in the Inbox.
                val snippet = remember(comment.body) { InboxSnippet.of(comment.body) }
                val media = snippet.media
                if (media != null) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(media.icon, null, Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        ScaledText(TextKind.COMMENT) { Text(media.label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), color = cs.onSurfaceVariant) }
                    }
                } else {
                    // In the comment's own text style and size (Settings › text size), only greyed (#434).
                    ScaledText(TextKind.COMMENT) {
                        Text(
                            snippet.text,
                            Modifier.padding(top = 4.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                return@Column
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .then(commentBodyTap(tapToCollapse, buttonsOnTap, revealOnLongPress, toggle, reveal)),
            ) {
                ScaledText(TextKind.COMMENT) { BodyWithMedia(comment.body, comment.media, nav, maxMedia = 3) }
            }
            // ↑ score ↓ · Reply · Collapse · ⋯ — small, 32dp targets. Deep in a thread the row
            // is narrow: the words go, the icons stay, so ⋯ (Edit, Delete…) isn't pushed off
            // the edge (#215: a reply you'd just posted, often the deepest, had none).
            // Shown and hidden with a slide and fade, not a jump (#244).
            if (buttonsOnTap) AnimatedVisibility(showButtons, enter = commentButtonsIn, exit = commentButtonsOut) { CalmCommentButtons(comment, isOwn, actions, toggle) }
            else CalmCommentButtons(comment, isOwn, actions, toggle)
        }
        below?.invoke()
    }
    }
    }
}

/** Calm's ↑ score ↓ · Reply · Collapse · ⋯ under a comment. */
@Composable
private fun CalmCommentButtons(comment: Comment, isOwn: Boolean, actions: ThreadActions, toggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val up = comment.likes == true
    val down = comment.likes == false
    var menu by remember { mutableStateOf(false) }
            // The words go only when they don't fit, measured (#434), not from a fixed width.
            BoxWithConstraints(Modifier.fillMaxWidth()) {
            val score = if (comment.scoreHidden) "–" else compactNumber(comment.score)
            // ↑ ↓, the gap, Reply's icon and padding, Collapse's icon and padding, the saved mark, ⋯.
            val icons = 32.dp * 2 + 6.dp + 36.dp + 42.dp + (if (comment.saved) 16.dp else 0.dp) + 32.dp
            val compact = !wordsFit(maxWidth, icons, score to 12.5.sp, "Reply" to 12.5.sp, "Collapse" to 12.sp)
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                val muted = cs.onSurfaceVariant
                // A vote colours its arrow and the score, with no circle behind it (#141).
                Box(Modifier.size(32.dp).clip(CircleShape).clickable { actions.vote(comment, 1) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowUpward, "Upvote", Modifier.size(16.dp).voteStretch(up, true), tint = if (up) votes.up else muted)
                }
                Text(
                    if (comment.scoreHidden) "–" else compactNumber(comment.score),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (up) votes.up else if (down) votes.down else muted,
                )
                Box(Modifier.size(32.dp).clip(CircleShape).clickable { actions.vote(comment, -1) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowDownward, "Downvote", Modifier.size(16.dp).voteStretch(down, false), tint = if (down) votes.down else muted)
                }
                Spacer(Modifier.width(6.dp))
                Row(
                    Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { actions.reply(comment) }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Reply, if (compact) "Reply" else null, Modifier.size(16.dp), tint = muted)
                    if (!compact) {
                        Spacer(Modifier.width(4.dp))
                        Text("Reply", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = muted)
                    }
                }
                Spacer(Modifier.weight(1f))
                if (comment.saved) Icon(Icons.Rounded.Bookmark, "Saved", Modifier.size(16.dp), tint = cs.primary)
                CollapsePill(Icons.Rounded.UnfoldLess, "Collapse", toggle, compact)
                Box {
                    Box(Modifier.size(32.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MoreHoriz, "More", Modifier.size(16.dp), tint = muted)
                    }
                    DropdownMenuPopup(expanded = menu, onDismissRequest = { menu = false }) {
                        CommentMenuItems(comment, isOwn, actions, withSave = true) { f ->
                            menu = false
                            f()
                        }
                    }
                }
            }
            }
}

/** What a tap on a comment's text does: collapse, show its buttons (#239) or nothing. */
@OptIn(ExperimentalFoundationApi::class)
private fun commentBodyTap(tapToCollapse: Boolean, buttonsOnTap: Boolean, revealOnLongPress: Boolean, toggle: () -> Unit, reveal: () -> Unit): Modifier = when {
    revealOnLongPress -> Modifier.combinedClickable(indication = null, interactionSource = null, onClick = toggle, onLongClick = reveal)
    tapToCollapse -> Modifier.clickable(indication = null, interactionSource = null, onClick = toggle)
    buttonsOnTap -> Modifier.clickable(indication = null, interactionSource = null, onClick = reveal)
    else -> Modifier
}

/** Calm thread's collapse / expand control: a labelled tonal pill, easy to spot and hit. */
@Composable
private fun CollapsePill(icon: ImageVector, label: String, onClick: () -> Unit, compact: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val press = rememberPressShape(14.dp)
    Row(
        Modifier
            .padding(start = 4.dp)
            .height(28.dp)
            .clip(press.shape)
            .background(cs.secondaryContainer)
            .clickable(press.source, ripple(), onClickLabel = label, onClick = onClick)
            .padding(start = 8.dp, end = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // [compact]: just the icon, in a narrow row.
        Icon(icon, if (compact) label else null, Modifier.size(16.dp), tint = cs.onSecondaryContainer)
        if (!compact) {
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.onSecondaryContainer)
        }
    }
}

/** Reddit's contest mode note (#204), as reddit.com shows it above the comments. */
@Composable
private fun ContestNotice() {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier
            .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.EmojiEvents, null, tint = cs.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text("Contest mode is on", style = MaterialTheme.typography.titleSmall)
            Text("Comments are in random order, and their scores are hidden from everyone but the moderators", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
    }
}

/**
 * A post's text with the images / GIFs / videos in it shown inline (uploaded
 * ones via `media_metadata`, and linked i.redd.it / preview.redd.it /
 * v.redd.it / imgur …), as comments do — they used to show as bare links.
 */
@Composable
private fun PostBody(p: Post) {
    if (p.selftext.isEmpty()) return
    // A spoiler's text stays covered until tapped (#204), as on reddit.com.
    var shown by rememberSaveable(p.id) { mutableStateOf(!p.spoiler) }
    if (!shown) return com.bennybar.luli_for_reddit.feature.feed.SpoilerTextCover { shown = true }
    ScaledText(TextKind.POST_TEXT) {
        BodyWithMedia(p.selftext, p.bodyMedia, LocalNavigator.current, maxMedia = 10, selectable = true, onQuote = LocalQuoteToPost.current)
    }
}

/** The post page's reply-to-the-post with selected text quoted (#337); null when signed out. */
private val LocalQuoteToPost = staticCompositionLocalOf<((String) -> Unit)?> { null }

/**
 * The community line above the post's title going up into the top bar (#348): how far,
 * 0 at rest to 1 once that line has scrolled [distancePx] (under the bar), read in draw
 * lambdas so scrolling redraws only what moves, never the list. A page opened already
 * scrolled starts at 1. [iconUrl]: the Calm header's community icon, for the bar.
 *
 * In between, the line itself travels (the reporter's follow-up): the header's name and
 * icon hide, a copy over everything slides and scales from where they are toward the
 * bar's name and icon, and at 1 the bar's own copy shows. Where each is comes from
 * their layout (in root coordinates), so it lands exactly, whatever the sizes and text scale.
 */
@Stable
internal class CommunityLift(private val listState: LazyListState, private val distancePx: Float) {
    var iconUrl by mutableStateOf<String?>(null)

    /**
     * [post]'s community icon: the header's, or while that hasn't been on screen (back from a
     * profile opened further down, #544) the one already known.
     */
    fun icon(post: Post): String? = iconUrl ?: post.subredditIcon ?: SubredditIcons.icon(post.subreddit)
    /** The header's community text style, and the bar's title style: the traveller turns one into the other. */
    var headerStyle by mutableStateOf(TextStyle.Default)
    var barStyle by mutableStateOf(TextStyle.Default)
    /** Where each copy is, in root coordinates (read in draw/layout only). */
    var headerName by mutableStateOf<Placed?>(null)
    var headerIcon by mutableStateOf<Placed?>(null)
    var barName by mutableStateOf<Placed?>(null)
    var barIcon by mutableStateOf<Placed?>(null)
    var origin by mutableStateOf(Offset.Zero)
    /** The poster's picture on the header's icon, and the list's top (the bar's bottom), for the traveller (#417). */
    var headerBadge by mutableStateOf<Placed?>(null)
    var listTop by mutableStateOf(0f)

    fun progress(): Float =
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / distancePx).coerceIn(0f, 1f)

    /** The header's letter size against the bar's (#417), when both are known in sp. */
    fun fontRatio(): Float? {
        val h = headerStyle.fontSize
        val b = barStyle.fontSize
        return if (h.isSp && b.isSp && b.value > 0f) h.value / b.value else null
    }

    fun from(part: LiftPart) = if (part == LiftPart.NAME) headerName else headerIcon
    fun to(part: LiftPart) = if (part == LiftPart.NAME) barName else barIcon
    /** Both ends known: the part can travel. Else the old fade is the fallback. */
    fun travels(part: LiftPart) = from(part) != null && to(part) != null
}

internal enum class LiftPart { NAME, ICON }

/** A style that keeps its colour off the screen it was read on (the traveller draws outside both). */
private fun TextStyle.withColor(content: Color): TextStyle = if (color.isSpecified) this else copy(color = content)

internal data class Placed(val pos: Offset, val size: IntSize)

private fun Modifier.placedAs(set: (Placed) -> Unit): Modifier =
    onGloballyPositioned { set(Placed(it.positionInRoot(), it.size)) }

private val LocalCommunityLift = staticCompositionLocalOf<CommunityLift?> { null }

/** The header's copy: in its place at rest, hidden while the traveller carries it up (a fade if it can't). */
private fun Modifier.liftedAway(lift: CommunityLift?, part: LiftPart): Modifier =
    if (lift == null) this else this
        .placedAs { if (part == LiftPart.NAME) lift.headerName = it else lift.headerIcon = it }
        .graphicsLayer {
            val p = lift.progress()
            alpha = if (lift.travels(part)) (if (p > 0f) 0f else 1f) else 1f - p
        }

/**
 * The bar's copy of the community (#348): nothing until the traveller lands, then the
 * name (and in Calm the icon), which opens the community (#322) once it's shown.
 * Calm has the icon too (none with Settings › Subreddit icons › Hidden, #343).
 */
@Composable
private fun CommunityInBar(post: Post, lift: CommunityLift, calm: Boolean) {
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    val settings by app.settings.state.collectAsState()
    val shown by remember(lift) { derivedStateOf { lift.progress() > 0.5f } }
    val barStyle = LocalTextStyle.current.withColor(LocalContentColor.current)
    SideEffect { lift.barStyle = barStyle }
    fun Modifier.landed(part: LiftPart) = graphicsLayer {
        val p = lift.progress()
        alpha = if (lift.travels(part)) (if (p >= 1f) 1f else 0f) else p
    }
    Row(
        if (shown) Modifier.clickable { nav.openSubreddit(post.subreddit) } else Modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (calm && !settings.subredditIconsHidden) {
            DisposableEffect(lift) { onDispose { lift.barIcon = null } }
            LetterAvatar(
                post.subreddit,
                size = 28.dp,
                container = cs.secondaryContainer,
                content = cs.onSecondaryContainer,
                imageUrl = lift.icon(post)?.takeIf { settings.subredditIcons },
                modifier = Modifier.placedAs { lift.barIcon = it }.landed(LiftPart.ICON),
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            subredditName(post.subredditPrefixed.ifEmpty { post.subreddit }),
            Modifier.placedAs { lift.barName = it }.landed(LiftPart.NAME),
            // The header's weight, as the traveller has (#417): the bar's own flashed in as it landed.
            fontWeight = lift.headerStyle.fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The community on its way up (#348): drawn over the bar and the list, moving and scaling
 * from the header's copy (which follows the scroll) to the bar's as the page scrolls, the
 * name's style turning from the header's into the bar's. Only while it travels: at rest
 * and at 1 the real copies show. Reads where things are only in layout and draw.
 */
@Composable
private fun CommunityTraveller(post: Post, lift: CommunityLift, calm: Boolean) {
    val cs = MaterialTheme.colorScheme
    val settings by app.settings.state.collectAsState()
    fun Modifier.travel(part: LiftPart) = this
        // Laid out at the overlay's corner, then moved and scaled where it is.
        .layout { m, c ->
            // As wide as the copy it is at that moment: the header's (in the bar's text,
            // which is drawn smaller, so wider before scaling) turning into the bar's.
            val a = lift.from(part)
            val b = lift.to(part)
            val max = when {
                a == null || a.size.width <= 0 -> null
                part == LiftPart.ICON || b == null || b.size.height <= 0 -> a.size.width
                else -> {
                    // Room to spare: the two styles' letters aren't exactly in proportion, and
                    // a name that fits in both places mustn't get an ellipsis on the way.
                    val k = lift.fontRatio() ?: (a.size.height.toFloat() / b.size.height)
                    (maxOf(a.size.width / k, b.size.width.toFloat()) * 1.25f).roundToInt().coerceAtLeast(1)
                }
            }
            val placeable = m.measure(if (max != null) Constraints(maxWidth = max) else c.copy(minWidth = 0, minHeight = 0))
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        .graphicsLayer {
            val p = lift.progress()
            val a = lift.from(part)
            val b = lift.to(part)
            if (a == null || b == null || p <= 0f || p >= 1f || a.size.height == 0) {
                alpha = 0f
                return@graphicsLayer
            }
            alpha = 1f
            transformOrigin = TransformOrigin(0f, 0f)
            val s = 1f + (b.size.height.toFloat() / a.size.height - 1f) * p
            scaleX = s
            scaleY = s
            translationX = a.pos.x + (b.pos.x - a.pos.x) * p - lift.origin.x
            translationY = a.pos.y + (b.pos.y - a.pos.y) * p - lift.origin.y
        }
    Box(Modifier.fillMaxSize().placedAs { lift.origin = it.pos }) {
        if (calm && !settings.subredditIconsHidden) {
            LetterAvatar(
                post.subreddit,
                size = 40.dp,
                container = cs.secondaryContainer,
                content = cs.onSecondaryContainer,
                imageUrl = lift.icon(post)?.takeIf { settings.subredditIcons },
                modifier = Modifier.travel(LiftPart.ICON),
            )
            // The poster's picture stays over the icon as it goes up (#417): a copy of the
            // header's, where it is, cut off under the bar as the real one is.
            if (settings.postAvatars) {
                PosterBadge(
                    post, 18.dp, cs.surface,
                    Modifier.graphicsLayer {
                        val p = lift.progress()
                        val b = lift.headerBadge
                        if (b == null || p <= 0f || p >= 1f || !lift.travels(LiftPart.ICON)) {
                            alpha = 0f
                            return@graphicsLayer
                        }
                        alpha = 1f
                        translationX = b.pos.x - lift.origin.x
                        translationY = b.pos.y - lift.origin.y
                        val cut = lift.listTop - b.pos.y
                        if (cut > 0f) {
                            clip = true
                            shape = object : androidx.compose.ui.graphics.Shape {
                                override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: androidx.compose.ui.unit.Density) =
                                    androidx.compose.ui.graphics.Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, cut, size.width, size.height))
                            }
                        }
                    },
                )
            }
        }
        val name = subredditName(post.subredditPrefixed.ifEmpty { post.subreddit })
        // One text, in the bar's style, started at the header's height: two copies fading
        // across each other showed doubled while it moved. Its colour turns from the header's
        // to the bar's in steps (a recomposition of this text alone, not per frame).
        val step by remember(lift) { derivedStateOf { (lift.progress() * 10f).roundToInt() / 10f } }
        val from = lift.headerStyle.color
        val to = lift.barStyle.color
        Text(
            name,
            Modifier.travel(LiftPart.NAME).graphicsLayer {
                // The bar's text is bigger than the header's: start it at the header's letter
                // size, centred in the header's line, and grow it to the bar's (#417). Scaling
                // by the lines' heights instead started it too big (the header's 15sp sits in
                // a 24sp line, the bar's 22sp in a 28sp one), so it shrank as it landed.
                val a = lift.headerName
                val b = lift.barName
                if (a != null && b != null && b.size.height > 0 && a.size.height > 0) {
                    transformOrigin = TransformOrigin(0f, 0f)
                    val p = lift.progress()
                    val from = lift.fontRatio() ?: (a.size.height.toFloat() / b.size.height)
                    val glyph = from + (1f - from) * p // the letters' size, against the bar's
                    val outer = 1f + (b.size.height.toFloat() / a.size.height - 1f) * p // travel()'s
                    val k = glyph / outer
                    scaleX = k
                    scaleY = k
                    translationY = (a.size.height - b.size.height * k) / 2f
                }
            },
            color = if (from.isSpecified && to.isSpecified) androidx.compose.ui.graphics.lerp(from, to, step) else Color.Unspecified,
            // The letters' spacing too, from the header's to the bar's, in the same steps (#449):
            // the bar's tighter spacing from the start made the name squeeze as it took off.
            style = lift.barStyle.copy(
                fontWeight = lift.headerStyle.fontWeight,
                letterSpacing = (lift.headerStyle.spacingEm() + (lift.barStyle.spacingEm() - lift.headerStyle.spacingEm()) * step).em,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** The letter spacing as a share of the font size (em), whichever unit the style gives it in. */
private fun TextStyle.spacingEm(): Float = when {
    letterSpacing.isEm -> letterSpacing.value
    letterSpacing.isSp && fontSize.isSp && fontSize.value > 0f -> letterSpacing.value / fontSize.value
    else -> 0f
}

/**
 * A post / comment body in reading order: markdown text, with each image,
 * GIF or video drawn where it appears (a paragraph that's only a media link
 * shows as that media, not as the link).
 */
@Composable
private fun BodyWithMedia(
    body: String,
    media: Map<String, String>,
    nav: AppNavigator,
    maxMedia: Int,
    selectable: Boolean = false,
    onQuote: ((String) -> Unit)? = null,
) {
    val segments = remember(body, media) { bodySegments(body, media, maxMedia) }
    for (seg in segments) {
        when (seg) {
            is BodySegment.Text -> RedditMarkdown(seg.markdown, selectable = selectable, onQuote = onQuote)
            is BodySegment.Media -> CommentMedia("", listOf(seg.uri), nav, max = 1)
        }
    }
}

/**
 * Inline previews for any media linked in a comment body (images, gifs,
 * videos), so comments don't just show a bare URL that opens a browser.
 * [extra]: media resolved from media_metadata, shown first.
 */
@Composable
private fun CommentMedia(body: String, extra: List<android.net.Uri>, nav: AppNavigator, max: Int = 3) {
    val links = remember(body, extra) { (extra + extractMediaLinks(body)).distinct().take(max) } // capped: link-heavy comments can't blow up the list
    if (links.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    Column(Modifier.padding(top = 8.dp)) {
        for (uri in links) {
            val video = isVideoUrl(uri)
            // The picture's own width / height, once in: it's cropped here (#319).
            var aspect by remember(uri) { mutableFloatStateOf(0f) }
            Box(
                Modifier
                    .padding(bottom = 8.dp)
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    // A picture opens full screen growing out of here (#319); not a video's or GIF's.
                    .mediaSource(
                        MediaSources.urlKey(uri.toString()).takeIf { !video && !isGifUrl(uri) },
                        RoundedCornerShape(12.dp),
                        aspect = aspect,
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { nav.openLink(uri.toString()) },
                contentAlignment = Alignment.Center,
            ) {
                if (video) {
                    // A Reddit-hosted video shows its first frame, in its own shape (#385).
                    val redditId = uri.takeIf { it.host?.lowercase() == "v.redd.it" }?.pathSegments?.firstOrNull()
                    val still by produceState(redditId?.let { CommentVideoStills.cached(it) }, redditId) {
                        if (value == null && redditId != null) value = CommentVideoStills.load(redditId)
                    }
                    val frame = still?.frame
                    // It plays in place as feed videos do (#441): muted, looping, one at a time, while on
                    // screen, per Settings › Autoplay media. A Reddit one once its shape is known, so
                    // the comment doesn't change height under it.
                    val settings by app.settings.state.collectAsState()
                    val clip = remember(uri, redditId) {
                        when {
                            redditId != null -> "https://v.redd.it/$redditId/HLSPlaylist.m3u8"
                            (uri.path ?: "").lowercase().endsWith(".gifv") -> uri.toString().replace(Regex("(?i)\\.gifv"), ".mp4")
                            else -> uri.toString()
                        }
                    }
                    if (autoplayNow(settings) && (redditId == null || still != null)) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val h = still?.let { (maxWidth / it.aspect.coerceIn(0.3f, 3f)).coerceAtMost(260.dp) } ?: 200.dp
                            if (frame != null) Image(frame.asImageBitmap(), null, Modifier.fillMaxWidth().height(h).background(Color.Black), contentScale = ContentScale.Fit)
                            InlineVideo(clip, height = h, onTap = { nav.openLink(uri.toString()) }, silent = redditId == null)
                        }
                    } else if (frame != null) {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val h = (maxWidth / still!!.aspect.coerceIn(0.3f, 3f)).coerceAtMost(260.dp)
                            Image(
                                frame.asImageBitmap(), null,
                                Modifier.fillMaxWidth().height(h).background(Color.Black),
                                contentScale = ContentScale.Fit,
                            )
                        }
                        Icon(Icons.Rounded.PlayCircleFilled, "Play", Modifier.size(48.dp), tint = Color.White.copy(alpha = 0.9f))
                    } else {
                        Box(Modifier.fillMaxWidth().height(120.dp).background(cs.surfaceContainerHighest))
                        Icon(Icons.Rounded.PlayCircleFilled, "Play", Modifier.size(48.dp), tint = cs.onSurface.copy(alpha = 0.8f))
                    }
                } else {
                    var failed by remember(uri) { mutableStateOf(false) }
                    var loaded by remember(uri) { mutableStateOf(false) }
                    val pauseWhileScrolling = rememberPauseWhileScrolling()
                    if (failed) {
                        Box(Modifier.fillMaxWidth().height(60.dp).background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
                            Text("Could not load media", fontSize = 12.sp, color = cs.onSurfaceVariant)
                        }
                    } else {
                        AsyncImage(
                            model = uri.toString(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onSuccess = {
                                loaded = true
                                pauseWhileScrolling(it)
                                val s = it.painter.intrinsicSize
                                if (s.width > 0f && s.height > 0f) aspect = s.width / s.height
                            },
                            onError = { failed = true },
                            // A 120dp placeholder only while loading; then the image's own height (max 260).
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (loaded) 0.dp else 120.dp, max = 260.dp)
                                .then(if (loaded) Modifier else Modifier.background(cs.surfaceContainerHighest)),
                        )
                    }
                    if (isGifUrl(uri)) {
                        Text(
                            "GIF",
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.54f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Small colored avatar with the author's initial (color derived from name), or their
 * profile picture once it's known (#133), drawn over it.
 */
@Composable
private fun AuthorDot(name: String, size: Int) {
    val clean = name.removePrefix("u/")
    val deleted = clean.isEmpty() || clean.startsWith("[")
    // Soft tones like the other placeholders (#168).
    val (tone, onTone) = avatarTones(clean)
    val icon = if (deleted) null else LocalAuthorIcons.current[clean.lowercase()]
    Box(Modifier.size(size.dp).clip(CircleShape).background(if (deleted) MaterialTheme.colorScheme.outline else tone), contentAlignment = Alignment.Center) {
        Text(
            if (deleted) "?" else clean.first().uppercase(),
            color = if (deleted) Color.White else onTone,
            fontWeight = FontWeight.Bold,
            fontSize = (size * 0.5f).sp,
            lineHeight = (size * 0.5f).sp,
        )
        if (icon != null) {
            val px = with(LocalDensity.current) { size.dp.roundToPx() }
            AsyncImage(
                model = com.bennybar.luli_for_reddit.feature.feed.rememberSizedRequest(icon, px),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Translate: with one language to offer, a toggle (it / the original);
 * with two (the phone's and Settings → Second language), a menu.
 */
@Composable
internal fun TranslateButton(targets: List<String>, shownIn: String?, busy: Boolean, onPick: (String?) -> Unit, size: Dp = 24.dp) {
    var menu by remember { mutableStateOf(false) }
    val label = if (shownIn != null) "Show original" else "Translate"
    Box {
        IconTooltip(label) {
            IconButton(
                onClick = {
                    when {
                        targets.size > 1 -> menu = true
                        shownIn != null -> onPick(null)
                        else -> onPick(targets.single())
                    }
                },
                enabled = !busy,
            ) {
                if (busy) Loading(Modifier.size(size - 4.dp))
                else Icon(Icons.Rounded.Translate, label, Modifier.size(size), tint = if (shownIn != null) MaterialTheme.colorScheme.primary else LocalContentColor.current)
            }
        }
        DropdownMenu(menu, onDismissRequest = { menu = false }) {
            for (t in targets) {
                DropdownMenuItem(
                    text = { Text("Translate to ${Translate.languageName(t)}") },
                    trailingIcon = { if (t == shownIn) Icon(Icons.Rounded.Check, null) },
                    onClick = { menu = false; onPick(t) },
                )
            }
            if (shownIn != null) DropdownMenuItem(text = { Text("Show original") }, onClick = { menu = false; onPick(null) })
        }
    }
}

/** Comment buttons only on tap (#239): how they come and go (#244). */
private val commentButtonsIn = fadeIn() + expandVertically(expandFrom = Alignment.Top)
private val commentButtonsOut = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top)

/**
 * Settings › Appearance's sample thread: the real comment rows, in the style threads use
 * (Calm containers or the cards style), drawn with an inert [ThreadActions] — no view
 * model, so nothing loads and nothing a row would do can run (the preview takes no
 * touches either). [comments] in thread order, with their depths.
 */
@Composable
internal fun SampleCommentThread(comments: List<Comment>, opAuthor: String, settings: Settings) {
    val nav = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val actions = remember(nav, scope) { ThreadActions(null, nav, scope) }
    Column(Modifier.padding(top = 6.dp)) {
        comments.forEachIndexed { i, c ->
            if (settings.calmComments) {
                val first = i == 0 || c.depth == 0
                val last = i == comments.lastIndex || comments[i + 1].depth == 0
                val rails = CalmRails(c.depth, prev = if (i == 0) 0 else comments[i - 1].depth, next = if (i == comments.lastIndex) 0 else comments[i + 1].depth)
                CalmCommentRow(c, rails, first, last, highlighted = false, isNew = false, isOwn = false, opAuthor = opAuthor, collapsed = false, settings = settings, actions = actions)
            } else {
                CommentTile(c, highlighted = false, isNew = false, isOwn = false, opAuthor = opAuthor, collapsed = false, settings = settings, actions = actions)
            }
        }
    }
}

/**
 * A community's about for the post page (#424), shared by the header shown while the comments
 * load and the loaded one, so opening a post asks once. Kept a minute: membership can change.
 */
private object CommunityAbout {
    private val asked = HashMap<String, Pair<Long, kotlinx.coroutines.Deferred<Subreddit?>>>()

    fun get(name: String): kotlinx.coroutines.Deferred<Subreddit?> = synchronized(this) {
        val key = name.lowercase()
        val now = System.currentTimeMillis()
        asked[key]?.takeIf { now - it.first < 60_000 }?.second
            ?: app.scope.async { runCatching { app.repository.getSubredditAbout(name) }.getOrNull() }
                .also { asked[key] = now to it }
    }
}

/**
 * Whether [words] (text to its size) fit in [width] beside [fixed] (icons, padding): the
 * comment buttons' words show only then (#434), at whatever font size is set.
 */
@Composable
private fun wordsFit(width: Dp, fixed: Dp, vararg words: Pair<String, androidx.compose.ui.unit.TextUnit>): Boolean {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer(cacheSize = 8)
    val density = LocalDensity.current
    // SemiBold: the widest the rows use, so it never overflows by a hair.
    val px = words.sumOf { (w, size) ->
        measurer.measure(w, TextStyle(fontSize = size, fontWeight = FontWeight.SemiBold), maxLines = 1).size.width
    }
    return width >= fixed + with(density) { px.toDp() }
}
