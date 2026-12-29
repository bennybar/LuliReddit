package com.bennybar.luli_for_reddit.feature.settings

import com.bennybar.luli_for_reddit.settings.TopBarMode
import com.bennybar.luli_for_reddit.ui.SearchIcon
import com.bennybar.luli_for_reddit.settings.HomeFab
import com.bennybar.luli_for_reddit.feature.home.tabOrder
import com.bennybar.luli_for_reddit.feature.home.SideBarButton
import com.bennybar.luli_for_reddit.feature.home.LocalSideBar
import com.bennybar.luli_for_reddit.feature.home.FullTopBar
import com.bennybar.luli_for_reddit.feature.home.FloatingNav
import com.bennybar.luli_for_reddit.feature.feed.FeedFab
import com.bennybar.luli_for_reddit.feature.feed.rememberCollapsingTitle
import com.bennybar.luli_for_reddit.feature.feed.CollapsingTitleBar
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import com.bennybar.luli_for_reddit.settings.showsCommentPictures
import com.bennybar.luli_for_reddit.state.LocalHideAuthorDots
import com.bennybar.luli_for_reddit.state.LocalAuthorIcons
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.R
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.feed.LocalFeedSideInset
import com.bennybar.luli_for_reddit.feature.feed.FloatingChipsSample
import com.bennybar.luli_for_reddit.feature.feed.PostCard
import com.bennybar.luli_for_reddit.feature.post.SampleCommentThread
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.FlairPart
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.model.GalleryImage
import com.bennybar.luli_for_reddit.model.UserFlair
import com.bennybar.luli_for_reddit.settings.PostDisplay

/**
 * Settings › Appearance's preview, in a group's Preview sheet (#288): a window into the
 * feed, not a shrunk card. The sample post is drawn by the feed's own [PostCard] at true
 * size, with the feed list's side inset and spacing, on the feed's background, so every
 * look option (layout, corners, text sizes, font, theme, icons, flair…) shows exactly as it
 * will. Up to about 40% of the screen, a taller card fading out at the bottom with its top
 * always readable. The sample is local (a bundled picture, no Reddit requests) and inert.
 *
 * [kind]: the post for the layout, colour and text options, a sample thread for the
 * comments' size, the floating chips for theirs.
 */
@Composable
fun AppearancePreview(kind: PreviewKind, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val post = remember { samplePost("android.resource://${context.packageName}/${R.drawable.appearance_preview_photo}") }
    val display by remember { app.settings.state }.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val max = LocalConfiguration.current.screenHeightDp.dp * 0.4f
    var clipped by remember { mutableStateOf(false) }
    Box(
        modifier
            .fillMaxWidth()
            .background(cs.background)
            // A layout or text size change grows or shrinks it smoothly.
            .animateContentSize(tween(250))
            .clearAndSetSemantics {
                contentDescription = when (kind) {
                    PreviewKind.POST, PreviewKind.LAYOUT -> "Preview of a post with these settings"
                    PreviewKind.COMMENTS -> "Preview of comments with these settings"
                    PreviewKind.CHIPS -> "Preview of the floating filter chips"
                    PreviewKind.NAVIGATION -> "Preview of Home's bars and floating button with these settings"
                }
            }
            // Look, don't touch: no votes, swipes, menus or opening the post.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            },
    ) {
        when (kind) {
            // Layout's sample is a gallery, so Gallery carousel shows in it (#427).
            PreviewKind.POST, PreviewKind.LAYOUT -> {
                val shown = if (kind == PreviewKind.LAYOUT) post.copy(type = PostType.GALLERY, gallery = List(3) { GalleryImage(post.url, 1200, 500) }) else post
                // The feed's own spacing above a post: Compact's rows sit closer (PostListView).
                val top = if (display.postDisplay == PostDisplay.COMPACT) 6.dp else 10.dp
                ClipHeight(max, onClipped = { clipped = it }) {
                    Box(Modifier.padding(start = FEED_SIDE_INSET, top = top, end = FEED_SIDE_INSET, bottom = 10.dp)) {
                        CompositionLocalProvider(LocalFeedSideInset provides FEED_SIDE_INSET) { PostCard(shown) }
                    }
                }
            }
            // The thread's own rows, in its style (Calm or cards), at the comments' size.
            PreviewKind.COMMENTS -> ClipHeight(max, onClipped = { clipped = it }) {
                // Profile pictures in comments (#395), as the post page passes them: None hides the
                // circle, and Pictures shows one (the sample's photo; its commenters have none).
                val pictures = if (display.showsCommentPictures) SAMPLE_COMMENTS.associate { it.author.lowercase() to post.url } else emptyMap()
                CompositionLocalProvider(
                    LocalAuthorIcons provides pictures,
                    LocalHideAuthorDots provides display.commentAvatarsHidden,
                ) {
                    Box(Modifier.padding(bottom = 6.dp)) { SampleCommentThread(SAMPLE_COMMENTS, post.author, display) }
                }
            }
            // The floating row over the top of a feed, as it's drawn there.
            PreviewKind.CHIPS -> Box(Modifier.fillMaxWidth().height(CHIPS_STAGE).clipToBounds()) {
                Box(Modifier.padding(start = FEED_SIDE_INSET, top = 34.dp, end = FEED_SIDE_INSET)) {
                    CompositionLocalProvider(LocalFeedSideInset provides FEED_SIDE_INSET) { PostCard(post) }
                }
                FloatingChipsSample(display.floatingChipsSolid, Modifier.padding(top = 6.dp))
            }
            // Home in small (#551): its own top bar, floating button and bottom bar over a post.
            PreviewKind.NAVIGATION -> Box(
                Modifier.fillMaxWidth().height(max.coerceAtMost(NAV_STAGE)).clipToBounds()
                    .consumeWindowInsets(WindowInsets.systemBars),
            ) {
                val expandable = display.topBarMode == TopBarMode.EXPANDABLE
                CompositionLocalProvider(LocalSideBar provides if (display.navStyle != 0) ({}) else null) {
                    Column {
                        if (expandable) CollapsingTitleBar(
                            rememberCollapsingTitle { true }, "Home",
                            hasNavigation = LocalSideBar.current != null, underStatusBar = false, navigation = { SideBarButton() },
                        ) {
                            IconButton(onClick = {}) { Icon(SearchIcon, null) }
                            IconButton(onClick = {}) { Icon(Icons.Rounded.MoreHoriz, null) }
                        } else FullTopBar(app.session.username) {}
                        Box(Modifier.padding(start = FEED_SIDE_INSET, top = 10.dp, end = FEED_SIDE_INSET)) {
                            CompositionLocalProvider(LocalFeedSideInset provides FEED_SIDE_INSET) { PostCard(post) }
                        }
                    }
                }
                val bottomBar = display.navStyle != 1
                FeedFab(
                    if (!expandable && display.fullBarNewPost && display.homeFab == HomeFab.NEW_POST) HomeFab.OFF else display.homeFab,
                    expanded = true, hideOnScroll = false,
                    onNewPost = {}, onSearch = {}, onTop = {}, onRefresh = {}, onHideRead = {}, onBrowseMedia = {},
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = if (bottomBar) 96.dp else 16.dp),
                )
                if (bottomBar) FloatingNav(
                    selected = 0, unread = 0, order = tabOrder(display, signedIn = true), inboxInProfile = display.inboxInProfile,
                    showLabels = display.navLabels, outline = display.navOutline, onSelected = {},
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
        if (clipped && kind != PreviewKind.CHIPS && kind != PreviewKind.NAVIGATION) {
            // The rest of a tall card fades into the stage instead of being cut hard.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, cs.background))),
            )
        }
    }
}

/** As the feed's list (PostListView): Compact's rows reach past it to the edges. */
private val FEED_SIDE_INSET = 7.dp

/** [content] at its true size, cut at [maxHeight] from the bottom when taller (never scaled). */
@Composable
private fun ClipHeight(maxHeight: Dp, onClipped: (Boolean) -> Unit, content: @Composable () -> Unit) {
    Layout(content, Modifier.clipToBounds()) { measurables, c ->
        val p = measurables.first().measure(c.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val maxPx = maxHeight.roundToPx()
        onClipped(p.height > maxPx)
        layout(c.maxWidth, minOf(p.height, maxPx)) { p.place(0, 0) }
    }
}

/**
 * A made-up post that shows most of a card in little height: one line of title, one
 * flair, one line of body and a wide photo.
 */
internal fun samplePost(photo: String) = Post(
    id = "appearance_preview",
    fullname = "t3_appearance_preview",
    title = "Morning fog over the lake",
    subreddit = "photography",
    subredditPrefixed = "r/photography",
    author = "ilay_preview",
    score = 1234,
    numComments = 84,
    upvoteRatio = 0.97,
    createdUtc = System.currentTimeMillis() - 2 * 3_600_000L,
    permalink = "/r/photography/comments/appearance_preview/",
    url = photo,
    domain = "i.redd.it",
    type = PostType.IMAGE,
    selftext = "Shot handheld at sunrise.",
    linkFlairText = "OC",
    linkFlair = UserFlair(listOf(FlairPart("OC"))),
    previewUrl = photo,
    previewMedUrl = photo,
    // About 2.4:1, so the stage stays low; the bundled 16:9 picture is cropped to it.
    previewWidth = 1200,
    previewHeight = 500,
)

/** What an Appearance group's preview shows: what its options change. */
enum class PreviewKind { POST, LAYOUT, COMMENTS, CHIPS, NAVIGATION }

/** The floating chips' stage: the row, over the top of a post as in a feed. */
private val CHIPS_STAGE = 118.dp

/** The bars' stage: room for a tall header, a post's top and the floating button over the bottom bar. */
private val NAV_STAGE = 380.dp

/** A comment and the poster's reply under it, for the comments' preview. */
private val SAMPLE_COMMENTS = listOf(
    Comment(
        id = "appearance_preview_c1",
        fullname = "t1_appearance_preview_c1",
        parentId = "t3_appearance_preview",
        author = "early_riser",
        body = "That light on the water is unreal. What time did you get there?",
        score = 212,
        // Upvoted, so Vote indicator shows on it (#400).
        likes = true,
        createdUtc = System.currentTimeMillis() - 90 * 60_000L,
        depth = 0,
    ),
    Comment(
        id = "appearance_preview_c2",
        fullname = "t1_appearance_preview_c2",
        parentId = "t1_appearance_preview_c1",
        author = "ilay_preview",
        body = "Just before six, the fog lifted twenty minutes later.",
        score = 87,
        createdUtc = System.currentTimeMillis() - 60 * 60_000L,
        depth = 1,
    ),
)
