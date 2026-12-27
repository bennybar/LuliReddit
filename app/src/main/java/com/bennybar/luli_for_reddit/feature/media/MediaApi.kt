package com.bennybar.luli_for_reddit.feature.media

import com.bennybar.luli_for_reddit.ui.theme.corner
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import android.net.Uri
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animate
import androidx.compose.runtime.rememberCoroutineScope
import com.bennybar.luli_for_reddit.feature.home.BackSwipeEasing
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.isImageUrl
import com.bennybar.luli_for_reddit.core.isVideoUrl
import com.bennybar.luli_for_reddit.core.net.Redgifs
import com.bennybar.luli_for_reddit.core.resolveVideoUrl
import com.bennybar.luli_for_reddit.feature.feed.FeedMediaBrowser
import com.bennybar.luli_for_reddit.feature.feed.feedDecodeWidth
import com.bennybar.luli_for_reddit.feature.feed.rememberSizedRequest
import com.bennybar.luli_for_reddit.model.GalleryImage
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.MediaViewer
import com.bennybar.luli_for_reddit.nav.ViewerStack

/**
 * A video post's playable URL, without any network lookup: Reddit's own
 * stream when it hosts the video, a direct file link as-is, and otherwise
 * Reddit's mp4 copy of the embed (e.g. RedGifs), whose own URL is a web page.
 */
fun postVideoUrl(p: Post): String {
    (p.hlsUrl ?: p.fallbackVideoUrl)?.let { primary ->
        // Reddit gives each video several addresses; the players try the others when
        // this one won't play (#371: an HLS playlist answering 403).
        VideoFallbacks.remember(primary, listOfNotNull(p.dashUrl, p.fallbackVideoUrl))
        return primary
    }
    val direct = resolveVideoUrl(p.url)
    val uri = runCatching { Uri.parse(direct) }.getOrNull()
    if (uri != null && isVideoUrl(uri)) return direct
    return p.gifMp4Url ?: direct
}

/**
 * A video post Ilay can't play itself — a YouTube / Vimeo / other embed with
 * no Reddit-hosted copy or direct file. It opens in its own app or the
 * browser (it used to land on a "can't be played" error screen).
 */
fun isExternalVideo(p: Post): Boolean {
    if (p.type != PostType.VIDEO || p.hlsUrl != null || p.fallbackVideoUrl != null || p.gifMp4Url != null) return false
    if (Redgifs.id(p.url) != null) return false
    val u = runCatching { Uri.parse(resolveVideoUrl(p.url)) }.getOrNull() ?: return true
    return !isVideoUrl(u)
}

/** Where an external video plays, for its feed label ("YouTube"). */
fun externalVideoSource(p: Post): String {
    val d = p.domain.lowercase().removePrefix("www.").removePrefix("m.")
    return when {
        d == "youtu.be" || d.endsWith("youtube.com") -> "YouTube"
        d.endsWith("vimeo.com") -> "Vimeo"
        d.endsWith("twitch.tv") -> "Twitch"
        d.endsWith("streamable.com") -> "Streamable"
        else -> d.ifEmpty { "Video" }
    }
}

/**
 * Opens a video post full-screen. RedGifs clips are resolved to their HD
 * file (with sound) first, falling back to Reddit's silent mp4 copy.
 */
suspend fun openPostVideo(nav: AppNavigator, post: Post, thumb: String? = null) {
    if (isExternalVideo(post)) {
        nav.openExternal(post.url)
        return
    }
    var src = postVideoUrl(post)
    var download = post.fallbackVideoUrl ?: src
    // RedGifs' own file whatever else Reddit sends with the post, as the feed plays it (#469).
    if (Redgifs.id(post.url) != null) {
        // The lookup takes a moment: another tap meanwhile would open a second viewer over the first.
        if (!resolvingVideos.add(post.id)) return
        val hd = try {
            Redgifs.resolve(post.url)
        } finally {
            resolvingVideos.remove(post.id)
        }
        if (hd != null) {
            src = hd
            download = hd
        } else {
            // Say so, rather than leave it looking like the sound is broken (#323).
            nav.showSnackbar("Couldn't reach RedGifs, so this is Reddit's copy, which has no sound")
        }
    }
    // It grows out of the post's spot (#326), showing its still until the clip plays.
    nav.openVideo(
        src, title = post.title, downloadUrl = download, externalUrl = post.url,
        source = post.id, aspect = previewAspect(post), thumb = thumb ?: post.previewUrl,
    )
}

/** The RedGifs posts [openPostVideo] is looking up now, by id. Main thread only. */
private val resolvingVideos = HashSet<String>()

/**
 * Saves a post's media from its ⋯ menu (r/IlayFR): the files its viewer's Download
 * saves, so a post in the feed or Browse media needn't be opened first. The image (the
 * original when the post links to it, as Share as media sends), a gallery's images under one
 * dialog, the GIF's mp4, or the video (RedGifs in HD, with sound).
 */
suspend fun downloadPostMedia(post: Post) {
    when (post.type) {
        PostType.IMAGE -> saveMediaToGallery(
            if (isImageUrl(Uri.parse(post.url))) post.url else post.previewUrl ?: post.url, isVideo = false, title = post.title,
        )
        PostType.GIF -> if (post.gifMp4Url != null) saveMediaToGallery(post.gifMp4Url, isVideo = true, title = post.title)
            else saveMediaToGallery(post.url, isVideo = false, title = post.title)
        // One dialog and one message for them all, and Cancel stops the rest (#416).
        PostType.GALLERY -> saveAllMedia(post.gallery.map { it.url }, post.title)
        PostType.VIDEO -> {
            var download = post.fallbackVideoUrl ?: postVideoUrl(post)
            // RedGifs' own file whatever else Reddit sends with the post, as the viewer opens it (#469).
            if (Redgifs.id(post.url) != null) {
                Redgifs.resolve(post.url)?.let { download = it }
            }
            // As the viewer's Download: an HLS playlist only when it's Reddit's own (#261).
            if (".m3u8" in download && Uri.parse(download).host != "v.redd.it") {
                app.navigatorOrNull?.showSnackbar("This video can't be downloaded")
                return
            }
            saveMediaToGallery(download, isVideo = true, title = post.title)
        }
        PostType.SELF, PostType.LINK -> Unit
    }
}

/**
 * Downloads a media file to the folder picked in Settings, else the device
 * gallery's "Ilay" album, with a cancellable progress dialog showing
 * downloaded / total size.
 */
suspend fun saveMediaToGallery(url: String, isVideo: Boolean, title: String? = null) = saveMedia(url, isVideo, title)

/**
 * A gallery as a Material 3 carousel (#30), for the post screen: a large
 * image with the next ones peeking beside it, each opening the full-screen
 * viewer at that image. Feeds use it too unless Settings › Gallery carousel
 * in feeds is off (then [GalleryCarousel], one image at a time).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryM3Carousel(images: List<GalleryImage>, modifier: Modifier = Modifier, title: String? = null, height: Dp = 300.dp, cover: String? = null, standIn: String? = null, revealKey: String? = null) {
    if (images.isEmpty()) return
    // A spoiler / NSFW gallery (#165): each image has its own cover, so you can still
    // swipe through them; revealing one reveals them all.
    var shown by remember { mutableStateOf(false) }
    val covered = cover != null && !shown && (revealKey == null || revealKey !in RevealedMedia.ids)
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    val decodeWidth = feedDecodeWidth()
    val state = rememberCarouselState { images.size }
    // Follows the viewer opened from it (#433), so closing it lands on the image it shows.
    if (revealKey != null) LaunchedEffect(revealKey) {
        snapshotFlow { MediaSources.galleryAt }.collect { at ->
            if (at != null && at.first == revealKey && at.second in images.indices) state.animateScrollToItem(at.second)
        }
    }
    Column(modifier.fillMaxWidth()) {
        HorizontalMultiBrowseCarousel(
            state = state,
            preferredItemWidth = 280.dp,
            itemSpacing = 8.dp,
            // A fling moves several images, not one: long galleries go quicker.
            flingBehavior = CarouselDefaults.multiBrowseFlingBehavior(state),
            // The viewer grows out of the tapped image, and shrinks back into the image it
            // ends on if it shows, else into the carousel (#319).
            modifier = Modifier.fillMaxWidth().height(height).mediaSource(revealKey, RoundedCornerShape(corner(28.dp))),
        ) { i ->
            var failed by remember { mutableStateOf(false) }
            Box(
                Modifier
                    .fillMaxSize()
                    .mediaSource(revealKey?.let { "$it#$i" }, RoundedCornerShape(corner(28.dp)), inner = { carouselItemDrawInfo.maskRect })
                    .maskClip(RoundedCornerShape(corner(28.dp)))
                    .background(cs.surfaceContainerHighest)
                    .clickable { nav.openGallery(images, title, i, source = revealKey) },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    // The first image shows [standIn] (the Reddit Home card's photo) until it loads.
                    model = rememberSizedRequest(images[i].url, decodeWidth, if (i == 0) standIn else null),
                    contentDescription = "Image ${i + 1} of ${images.size}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(if (covered) Modifier.blur(24.dp) else Modifier),
                    onError = { failed = true },
                )
                if (failed) Icon(Icons.Outlined.BrokenImage, null, tint = cs.onSurfaceVariant)
                // The label fades as the image narrows to a peek, where it would be cut off.
                if (covered) MediaCover(
                    cover!!,
                    Modifier.graphicsLayer {
                        val info = carouselItemDrawInfo
                        // Gone below three quarters of the full width.
                        alpha = if (info.maxSize <= 0f) 1f else ((info.size / info.maxSize - 0.75f) * 4f).coerceIn(0f, 1f)
                    },
                ) { if (revealKey != null) RevealedMedia.ids.add(revealKey) else shown = true }
            }
        }
    }
}

/**
 * An inline, swipeable gallery preview with a page counter and dot indicator.
 * Tapping any image opens the full-screen viewer at that index. With
 * [height] it's a fixed-height (cover-cropped) banner instead of sizing to
 * the first image's aspect ratio.
 */
@Composable
fun GalleryCarousel(images: List<GalleryImage>, modifier: Modifier = Modifier, title: String? = null, height: Dp? = null, shape: Shape = RoundedCornerShape(corner(16.dp)), cover: String? = null, standIn: String? = null, revealKey: String? = null) {
    if (images.isEmpty()) return
    // A spoiler / NSFW gallery (#165): each image has its own cover, so you can still
    // swipe through them; revealing one reveals them all.
    var shown by remember { mutableStateOf(false) }
    val covered = cover != null && !shown && (revealKey == null || revealKey !in RevealedMedia.ids)
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    val first = images.first()
    val aspect = if (first.width != null && first.height != null && first.height > 0) {
        (first.width.toFloat() / first.height).coerceIn(0.5f, 2f)
    } else 16f / 9f
    val pager = rememberPagerState { images.size }
    // Follows the viewer opened from it (#433), so closing it lands on the image it shows.
    if (revealKey != null) LaunchedEffect(revealKey) {
        snapshotFlow { MediaSources.galleryAt }.collect { at ->
            if (at != null && at.first == revealKey && at.second in images.indices) pager.scrollToPage(at.second)
        }
    }
    val decodeWidth = feedDecodeWidth()
    val sized = if (height != null) modifier.fillMaxWidth().height(height) else modifier.fillMaxWidth().aspectRatio(aspect)
    // The viewer grows out of the card's image and shrinks back into it (#319).
    Box(sized.mediaSource(revealKey, shape).clip(shape)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { it }) { i ->
            var failed by remember { mutableStateOf(false) }
            Box(
                Modifier.fillMaxSize().background(cs.surfaceContainerHighest).clickable { nav.openGallery(images, title, i, source = revealKey) },
                contentAlignment = Alignment.Center,
            ) {
                // Gallery images are full size (often 12MP photos): decode at
                // screen width, the same request the feed's prefetcher warms.
                // AsyncImage, not SubcomposeAsyncImage: subcomposition is slow in a scrolling list.
                AsyncImage(
                    // The first image shows [standIn] (the Reddit Home card's photo) until it loads.
                    model = rememberSizedRequest(images[i].url, decodeWidth, if (i == 0) standIn else null),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().then(if (covered) Modifier.blur(24.dp) else Modifier),
                    onError = { failed = true },
                )
                if (failed) Icon(Icons.Outlined.BrokenImage, null, tint = cs.onSurfaceVariant)
                if (covered) MediaCover(cover!!) { if (revealKey != null) RevealedMedia.ids.add(revealKey) else shown = true }
            }
        }
        // Counter badge
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.54f), RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Collections, null, Modifier.size(14.dp), tint = Color.White)
            Spacer(Modifier.width(4.dp))
            Text(
                "${pager.currentPage + 1}/${images.size}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        // Dot indicator
        if (images.size > 1) {
            PagerDots(pager, images.size, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp), dot = 6.dp, inactive = Color.White.copy(alpha = 0.54f))
        }
    }
}

/**
 * Wraps media with a frosted blur + "NSFW" label until tapped to reveal.
 * When [blur] is false it renders [content] unchanged.
 *
 * Given Reddit's pre-blurred copy ([blurredImageUrl]) it just draws that:
 * a live blur re-renders the media on every frame, which is one of the most
 * expensive things a scrolling list can do. While covered, inline videos
 * inside don't autoplay ([LocalMediaCovered]).
 */
@Composable
fun NsfwBlur(
    blur: Boolean,
    modifier: Modifier = Modifier,
    blurredImageUrl: String? = null,
    label: String = "NSFW",
    // The media's own shape, so the cover's corners match it (#165).
    shape: Shape = RoundedCornerShape(16.dp),
    // The post's id: revealing it in the feed keeps it revealed on its post page
    // (and the other way) for the rest of the session.
    revealKey: String? = null,
    content: @Composable () -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    val revealed = shown || (revealKey != null && revealKey in RevealedMedia.ids)
    if (!blur || revealed) {
        Box(modifier) { content() }
        return
    }
    Box(modifier) {
        CompositionLocalProvider(LocalMediaCovered provides true) {
            // Without a pre-blurred copy, blur the media itself (RenderEffect).
            Box(if (blurredImageUrl == null) Modifier.blur(24.dp, BlurredEdgeTreatment(shape)) else Modifier) { content() }
        }
        Box(Modifier.matchParentSize().clip(shape)) {
            if (blurredImageUrl != null) {
                SubcomposeAsyncImage(
                    model = blurredImageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { Box(Modifier.fillMaxSize().background(Color.Black)) },
                    error = { Box(Modifier.fillMaxSize().background(Color.Black)) },
                )
            }
            MediaCover(label) { if (revealKey != null) RevealedMedia.ids.add(revealKey) else shown = true }
        }
    }
}

/** The "NSFW · tap to view" layer over covered media; a tap reveals it. */
@Composable
private fun MediaCover(label: String, labelModifier: Modifier = Modifier, onReveal: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.25f))
            .clickable(onClick = onReveal)
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Rounded.VisibilityOff, null, Modifier.size(32.dp), tint = Color.White)
        Spacer(Modifier.height(8.dp))
        Text("$label · tap to view", labelModifier, color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}

/**
 * Feed video: autoplays (muted unless Autoplay with sound) + looping while visible, pauses off-screen; tap = viewer.
 * [page] is the post's link: a RedGifs one plays RedGifs' own file, with sound (#310).
 * [silent]: a GIF's mp4, which has no sound, so no mute button (#323).
 */
@Composable
fun InlineVideo(url: String, height: Dp, onTap: () -> Unit, modifier: Modifier = Modifier, poster: String? = null, page: String? = null, silent: Boolean = false) =
    InlineVideoImpl(url, height, onTap, modifier, poster, page, silent)

/**
 * Whether [p] plays in its card by itself (with autoplay on and not blurred): a video
 * Ilay can play, or a GIF through Reddit's mp4 of it. A GIF used to show one still
 * frame until tapped (#323).
 */
fun playsInline(p: Post): Boolean = when (p.type) {
    PostType.VIDEO -> !isExternalVideo(p)
    PostType.GIF -> p.gifMp4Url != null
    else -> false
}

/**
 * The open media viewers, drawn over the current screen with a transparent
 * background (the Flutter build pushed them as a non-opaque route), so
 * swipe-to-dismiss fades to the feed underneath. Fades in over 220ms and out
 * over 180ms; system back closes the top one.
 */
@Composable
fun MediaViewerHost(stack: ViewerStack) {
    val nav = LocalNavigator.current
    val top = stack.entries.lastOrNull { !it.closing }
    // Re-registered whenever a viewer opens, so it outranks any back handler
    // the screen beneath added after app start.
    // A back swipe (#332) shrinks it toward where it opened from as the finger moves (or,
    // when it can't, scales it down a little); letting go closes it from there, cancelling
    // brings it back. 3-button Back sends no progress, so it just closes.
    val scope = rememberCoroutineScope()
    key(top?.id) {
        PredictiveBackHandler(enabled = top != null) { events ->
            val entry = top
            try {
                events.collect { entry?.back = it.progress }
                nav.closeViewer()
            } catch (e: CancellationException) {
                if (entry != null) scope.launch { animate(entry.back, 0f) { v, _ -> entry.back = v } }
                throw e
            }
        }
    }
    // The screen beneath stays composed, so pause its inline clip meanwhile.
    val covered = stack.entries.isNotEmpty()
    LaunchedEffect(covered) { app.media.inlinePlayer.setCovered(covered) }
    for (entry in stack.entries) {
        key(entry.id) {
            // A picture opened from its circle (#287), or from its spot in a card, the post or a
            // comment (#319), grows out of it and back instead of fading: when its spot still
            // shows (not scrolled away) and, on close, it isn't zoomed in. So do videos and GIFs (#326).
            val growth = remember(entry.id) {
                entry.viewer.takeIf { it !is MediaViewer.Feed }?.let { Growth(it) }
            }
            val grows = remember(entry.id) { growth?.spot() != null }
            val closing = entry.closing
            // After a back swipe that only scaled it down, it fades from there (#332).
            val growsBack = remember(closing) {
                if (closing) growth?.let { !it.zoomed && it.spot() != null && (grows || entry.back == 0f) } == true else grows
            }
            // A back swipe shrinks it toward its spot when it grew out of it and isn't zoomed in (#332).
            val backShrinks = { grows && growth?.zoomed == false }
            val back = { BackSwipeEasing.transform(entry.back) }
            if (growth != null) {
                // Its spot is hidden while it grows out and back (a gallery's follows its page), so
                // the picture never shows twice; a viewer that fades leaves its spot as it is.
                val moving = if (closing) growsBack else grows
                LaunchedEffect(moving) {
                    if (!moving) MediaSources.away = null
                    else snapshotFlow { growth.page }.collect { MediaSources.away = growth.spotKey() }
                }
                DisposableEffect(Unit) {
                    onDispose {
                        MediaSources.away = null
                        MediaSources.awayProgress = { 1f }
                    }
                }
            }
            AnimatedVisibility(
                visibleState = entry.visibility,
                enter = if (grows) EnterTransition.None else fadeIn(tween(220)),
                exit = if (growsBack) ExitTransition.None else fadeOut(tween(180)),
            ) {
                val growing = if (growth != null) transition.animateFloat(
                    transitionSpec = { tween(if (targetState == EnterExitState.Visible) 320 else 260, easing = FastOutSlowInEasing) },
                    label = "grow",
                ) { if (it == EnterExitState.Visible) 1f else 0f } else null
                val progress = {
                    if (growing != null && (if (entry.closing) growsBack else grows)) {
                        growing.value * (if (backShrinks()) 1f - BackShrink * back() else 1f)
                    } else 1f
                }
                if (growing != null) SideEffect { MediaSources.awayProgress = { growing.value } }
                // Swallows touches the viewer doesn't use, so they never reach the screen beneath.
                Box(
                    Modifier
                        .fillMaxSize()
                        // A back swipe that can't shrink it into its spot scales it down a little (#332).
                        .graphicsLayer {
                            val b = back()
                            if (b > 0f && !(growing != null && backShrinks())) {
                                scaleX = 1f - BackScale * b
                                scaleY = 1f - BackScale * b
                            }
                        }
                        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
                ) {
                    when (val v = entry.viewer) {
                        is MediaViewer.Image -> ImageViewer(v, progress, growth)
                        is MediaViewer.Gallery -> GalleryViewer(v, progress, growth)
                        is MediaViewer.Video -> VideoViewer(v, progress, growth)
                        is MediaViewer.Feed -> FeedMediaBrowser(v)
                    }
                }
            }
            if (entry.closing && entry.visibility.isIdle) {
                LaunchedEffect(Unit) { stack.entries.remove(entry) }
            }
        }
    }
}

/** How far toward its spot a full back swipe shrinks a viewer that grew out of it (#332). */
private const val BackShrink = 0.5f

/** How much a full back swipe scales down a viewer that can't shrink into its spot (#332). */
private const val BackScale = 0.1f

/**
 * Spoiler / NSFW posts revealed, by post id: one reveal covers the feed card and the post page.
 * Until a feed is refreshed, which covers them again (#535).
 */
object RevealedMedia {
    val ids = androidx.compose.runtime.mutableStateSetOf<String>()
}

/**
 * The communities marked NSFW whose page is open, under a post or Browse media too: Settings ›
 * Blur NSFW media › Also in NSFW communities, off, doesn't blur their posts meanwhile (#535).
 */
object OpenNsfwCommunities {
    val names = androidx.compose.runtime.mutableStateListOf<String>()
}

/** Whether [p] is covered for being NSFW (a spoiler is covered anyway). */
fun blursNsfw(p: Post, s: com.bennybar.luli_for_reddit.settings.Settings) =
    p.over18 && s.blurNsfw && (s.blurNsfwInCommunities || p.subreddit.lowercase() !in OpenNsfwCommunities.names)

/**
 * A pager's dots (#436): the current one stretches into a pill toward the next as you
 * swipe, and settles on it. Drawn from the pager's position, so a swipe redraws only this.
 */
@Composable
internal fun PagerDots(
    pager: androidx.compose.foundation.pager.PagerState,
    count: Int,
    modifier: Modifier = Modifier,
    dot: androidx.compose.ui.unit.Dp = 5.dp,
    gap: androidx.compose.ui.unit.Dp = 4.dp,
    active: Color = Color.White,
    inactive: Color = Color.White.copy(alpha = 0.45f),
) {
    androidx.compose.foundation.Canvas(modifier.size(width = dot * count + gap * (count - 1), height = dot)) {
        val d = dot.toPx()
        val step = d + gap.toPx()
        val r = androidx.compose.ui.geometry.CornerRadius(d / 2)
        for (i in 0 until count) drawCircle(inactive, d / 2, androidx.compose.ui.geometry.Offset(i * step + d / 2, d / 2))
        val p = (pager.currentPage + pager.currentPageOffsetFraction).coerceIn(0f, (count - 1).toFloat())
        val base = kotlin.math.floor(p)
        val f = p - base
        // The front reaches the next dot by halfway; the back follows in the second half.
        val start = base * step + (2 * f - 1).coerceAtLeast(0f) * step
        val end = base * step + (2 * f).coerceAtMost(1f) * step
        drawRoundRect(active, androidx.compose.ui.geometry.Offset(start, 0f), androidx.compose.ui.geometry.Size(end - start + d, d), r)
    }
}
