package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import com.bennybar.luli_for_reddit.settings.BrowseMediaKind
import androidx.compose.material.icons.rounded.Pause
import kotlinx.coroutines.flow.MutableStateFlow
import com.bennybar.luli_for_reddit.feature.media.videoTime
import com.bennybar.luli_for_reddit.feature.media.VideoFallbacks
import com.bennybar.luli_for_reddit.feature.media.Scrubber
import kotlinx.coroutines.delay
import androidx.media3.common.C
import androidx.compose.runtime.mutableLongStateOf
import com.bennybar.luli_for_reddit.feature.media.SpeedButton
import com.bennybar.luli_for_reddit.feature.media.RotateButton
import com.bennybar.luli_for_reddit.feature.media.VideoRotation
import com.bennybar.luli_for_reddit.feature.media.rememberVideoRotation
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.rounded.Replay
import android.content.Context
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import coil3.compose.AsyncImage
import coil3.size.Dimension
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.core.net.Redgifs
import com.bennybar.luli_for_reddit.core.timeAgo
import com.bennybar.luli_for_reddit.feature.media.EdgeBack
import com.bennybar.luli_for_reddit.feature.media.ImmersiveMode
import com.bennybar.luli_for_reddit.feature.media.LocalMediaCovered
import com.bennybar.luli_for_reddit.feature.media.NsfwBlur
import com.bennybar.luli_for_reddit.feature.media.ViewerControls
import com.bennybar.luli_for_reddit.feature.media.ZoomableImage
import com.bennybar.luli_for_reddit.feature.media.DOUBLE_TAP_ZOOM
import com.bennybar.luli_for_reddit.feature.media.clampPan
import com.bennybar.luli_for_reddit.feature.media.videoPinchZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import com.bennybar.luli_for_reddit.feature.media.buildPlayer
import com.bennybar.luli_for_reddit.feature.media.isExternalVideo
import com.bennybar.luli_for_reddit.feature.media.mediaItemFor
import com.bennybar.luli_for_reddit.feature.media.postVideoUrl
import com.bennybar.luli_for_reddit.feature.media.autoplayNow
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.MediaViewer
import com.bennybar.luli_for_reddit.ui.Loading
import com.bennybar.luli_for_reddit.ui.theme.rememberColorScheme
import com.bennybar.luli_for_reddit.ui.Overlays
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch

/**
 * A post Browse media shows (#103): images, GIFs, galleries and the videos
 * Ilay plays itself. Text and link posts, and YouTube-style embeds that only
 * play in their own app, are skipped.
 */
fun isBrowsableMedia(p: Post): Boolean = when (p.type) {
    PostType.IMAGE, PostType.GIF -> true
    PostType.GALLERY -> p.gallery.isNotEmpty()
    PostType.VIDEO -> !isExternalVideo(p)
    PostType.SELF, PostType.LINK -> false
}

/**
 * The first page: the first media post at or below [topId] in [shown] (the
 * feed as listed). With none below it yet, the page after the last one (the
 * loading page), which then pages more in.
 */
fun mediaStartIndex(shown: List<Post>, topId: String?, kind: BrowseMediaKind = BrowseMediaKind.ALL): Int {
    val top = shown.indexOfFirst { it.id == topId }.coerceAtLeast(0)
    return shown.subList(0, top).count { isBrowsableMedia(it, kind) }
}

/** A post Browse media shows with [kind] picked (#468): a gallery is images, a GIF goes with videos. */
fun isBrowsableMedia(p: Post, kind: BrowseMediaKind): Boolean = isBrowsableMedia(p) && when (kind) {
    BrowseMediaKind.ALL -> true
    BrowseMediaKind.IMAGES -> p.type == PostType.IMAGE || p.type == PostType.GALLERY
    BrowseMediaKind.VIDEOS -> p.type == PostType.VIDEO || p.type == PostType.GIF
}

/**
 * When Browse media asks the feed for its next page: a few media posts
 * before the end, so a page is in by the time you get there. A page can
 * bring no media at all (a run of text posts, everything filtered, or the
 * request failed); after [MAX_BARREN] of those in a row it stops asking,
 * rather than walking a text-only feed to its end.
 */
class MediaPaging {
    private var mediaAtRequest = -1

    /** Requests in a row that brought no new media. */
    var barren = 0
        private set

    /** Whether to load more now, with the viewer on [page] of [mediaCount]; counts it as a request if so. */
    fun shouldLoad(page: Int, mediaCount: Int, hasMore: Boolean, loadingMore: Boolean): Boolean {
        if (!hasMore || loadingMore || barren >= MAX_BARREN || page < mediaCount - LOOKAHEAD) return false
        // Not loading any more: the last request (if any) is in. Did it bring media?
        if (mediaAtRequest >= 0) barren = if (mediaCount > mediaAtRequest) 0 else barren + 1
        if (barren >= MAX_BARREN) return false
        mediaAtRequest = mediaCount
        return true
    }

    companion object {
        const val LOOKAHEAD = 3
        const val MAX_BARREN = 5
    }
}

/** What Browse media pages through: a feed's posts, or a search's results. */
private class BrowseFeed(
    val posts: List<Post>,
    /** The first page is in. */
    val ready: Boolean,
    val hasMore: Boolean,
    val loadingMore: Boolean,
    /** Set on close to the post it ended on; the list scrolls to it. */
    val browsedTo: MutableStateFlow<String?>,
    /** The feed's posts read before it loaded them, which For You hides (#490). */
    val readAtLoad: Set<String> = emptySet(),
    val loadMore: () -> Unit,
)

@Composable
private fun rememberBrowseFeed(feedKey: String): BrowseFeed {
    if (feedKey == SearchBrowse.KEY) {
        // Gone (Android ended the app while it was open): nothing to show.
        val vm = remember { SearchBrowse.vm?.get() } ?: return remember { BrowseFeed(emptyList(), true, false, false, MutableStateFlow(null)) {} }
        val s by vm.state.collectAsStateWithLifecycle()
        return BrowseFeed(s.posts, !s.loading, !s.postsAfter.isNullOrEmpty(), s.loadingMore, vm.browsedTo, loadMore = vm::loadMorePosts)
    }
    if (feedKey.startsWith(PagedBrowse.PREFIX)) {
        val source = remember { PagedBrowse.sources[feedKey]?.get() } ?: return remember { BrowseFeed(emptyList(), true, false, false, MutableStateFlow(null)) {} }
        val s by source.state.collectAsStateWithLifecycle()
        return BrowseFeed(s.items, !s.loading, s.hasMore, s.loadingMore, source.browsedTo, loadMore = source::loadMore)
    }
    val controller = rememberFeedController(feedKey)
    val ui by controller.ui.collectAsStateWithLifecycle()
    val state = (ui as? FeedUi.Data)?.state
    return BrowseFeed(state?.posts ?: emptyList(), state != null, state?.hasMore == true, state?.loadingMore == true, controller.browsedTo, state?.readAtLoad ?: emptySet(), controller::loadMore)
}

/**
 * Browse media over search results (r/IlayFR): the open Search screen's results, so a
 * search like nsfw:yes or a flair's posts can be paged through as a feed can.
 */
internal object SearchBrowse {
    const val KEY = "search::"
    var vm: java.lang.ref.WeakReference<SearchViewModel>? = null
}

/** Browse media over a profile's posts (#465): a [PagedSource] list, as search's results are. */
internal object PagedBrowse {
    const val PREFIX = "paged::"
    val sources = HashMap<String, java.lang.ref.WeakReference<PagedSource<Post>>>()
}

/** Opens Browse media on [source]'s posts, at the first one showing in [listState]. */
internal fun openPagedMediaBrowser(nav: AppNavigator, key: String, source: PagedSource<Post>, listState: LazyListState) {
    val feedKey = PagedBrowse.PREFIX + key
    PagedBrowse.sources[feedKey] = java.lang.ref.WeakReference(source)
    val top = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key != "__footer" && it.offset + it.size > 0 }?.key as? String
    nav.viewers.open(MediaViewer.Feed(feedKey, top))
}

/** Opens Browse media on [vm]'s post results, at the post at the top of [listState]. */
internal fun openSearchMediaBrowser(nav: AppNavigator, vm: SearchViewModel, listState: LazyListState) {
    SearchBrowse.vm = java.lang.ref.WeakReference(vm)
    openMediaBrowser(nav, SearchBrowse.KEY, listState)
}

/** Opens Browse media on [feedKey] at the post at the top of its list ([listState]). */
fun openMediaBrowser(nav: AppNavigator, feedKey: String, listState: LazyListState) {
    // The first post card still showing below the list's top padding (the top bar).
    val top = listState.layoutInfo.visibleItemsInfo.firstOrNull {
        (it.contentType as? String)?.startsWith("post_") == true && it.offset + it.size > 0
    }?.key as? String
    nav.viewers.open(MediaViewer.Feed(feedKey, top))
}

/**
 * The browser's one player, handed from page to page: only the settled
 * page's clip is loaded, the others show their poster. One decoder for the
 * whole browser, as the feed's [com.bennybar.luli_for_reddit.feature.media.InlineVideoPool].
 */
@OptIn(UnstableApi::class)
private class BrowserVideo(context: Context, muted: Boolean, private val scope: CoroutineScope) {
    // Muted, it doesn't take audio focus, so the user's music keeps playing.
    val player = buildPlayer(context, audioFocus = !muted).apply {
        repeatMode = Player.REPEAT_MODE_ONE
        volume = if (muted) 0f else 1f
    }

    /** The post whose clip is loaded. */
    var owner by mutableStateOf<String?>(null)
    var firstFrame by mutableStateOf(false)
    var aspect by mutableFloatStateOf(0f)
    var failed by mutableStateOf(false)
    var ended by mutableStateOf(false) // stopped at the end (Loop videos off, #156)
    var playing by mutableStateOf(false)
    /** Paused by the user (#465): coming back to the app leaves it paused. */
    var paused by mutableStateOf(false)
        private set
    var muted by mutableStateOf(muted)
        private set
    private var primaryUrl: String? = null // the address the clip started at
    private var playingUrl: String? = null // that one, or the fallback playing now
    /** A GIF's mp4, which has no sound: no audio focus, and no mute button (#323). */
    var silent by mutableStateOf(false)
        private set
    private var redgifsPage: String? = null // the clip's RedGifs link, when it is one
    private var reresolved = false // its address was asked for again after it failed: once
    /** Playback speed (#260): each clip starts at 1×. */
    var speed by mutableFloatStateOf(1f)
        private set

    init {
        player.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrame = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Analytics.mediaError(player.currentMediaItem?.localConfiguration?.uri?.host, "video")
                // The clip's next address before giving up, as the feed and the full-screen
                // viewer do: Reddit's DASH or mp4 copy (#371), RedGifs' SD file (#469).
                val next = primaryUrl?.let { VideoFallbacks.next(it, playingUrl ?: it) }
                if (next != null) {
                    playingUrl = next
                    player.setMediaItem(mediaItemFor(next), player.currentPosition.coerceAtLeast(0L))
                    player.prepare()
                    return
                }
                val page = redgifsPage
                if (page != null && !reresolved) {
                    // RedGifs' addresses stop working after a while, or on another network:
                    // ask for them again, once, before giving up.
                    reresolved = true
                    Redgifs.forget(page)
                    val id = owner
                    scope.launch {
                        val fresh = Redgifs.resolve(page)
                        if (owner != id) return@launch
                        if (fresh == null) {
                            failed = true
                            return@launch
                        }
                        primaryUrl = fresh
                        playingUrl = fresh
                        player.setMediaItem(mediaItemFor(fresh), player.currentPosition.coerceAtLeast(0L))
                        player.prepare()
                    }
                    return
                }
                failed = true
            }

            override fun onPlaybackStateChanged(state: Int) {
                ended = state == Player.STATE_ENDED
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        })
    }

    /** From the start again, after it stopped at the end. */
    fun replay() {
        paused = false
        player.seekTo(0)
        player.play()
    }

    fun togglePause() {
        when {
            ended -> replay()
            paused -> player.play()
            else -> player.pause()
        }
        paused = !ended && !paused
    }

    fun changeSpeed(s: Float) {
        speed = s
        player.setPlaybackSpeed(s)
    }

    fun toggleMute() {
        muted = !muted
        player.volume = if (muted) 0f else 1f
        player.setAudioAttributes(player.audioAttributes, !muted && !silent)
    }

    /** Plays [p]'s clip until cancelled (its page is no longer the settled one), then frees the decoder. */
    suspend fun play(p: Post) {
        // RedGifs: its HD file with sound, as the full-screen viewer plays it
        // (Reddit's own mp4 copy is silent); a GIF plays Reddit's mp4 of it. RedGifs
        // first, whatever else Reddit sends with the post, as the feed does (#469).
        val url = when {
            Redgifs.id(p.url) != null -> Redgifs.resolve(p.url) ?: p.gifMp4Url ?: postVideoUrl(p)
            p.type == PostType.GIF -> p.gifMp4Url ?: return
            else -> postVideoUrl(p)
        }
        owner = p.id
        primaryUrl = url
        playingUrl = url
        redgifsPage = p.url.takeIf { Redgifs.id(it) != null }
        reresolved = false
        // A GIF's mp4 plays alongside the user's music; a clip with sound takes audio focus.
        silent = redgifsPage == null && p.type == PostType.GIF
        player.setAudioAttributes(player.audioAttributes, !muted && !silent)
        firstFrame = false
        failed = false
        ended = false
        paused = false
        aspect = 0f
        changeSpeed(1f)
        // Settings › Loop videos (#156); a GIF always loops.
        player.repeatMode = if (p.type == PostType.GIF || app.settings.value.loopVideos) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        // Carry on from where the feed card was (its chunks are cached).
        player.setMediaItem(mediaItemFor(url), app.media.inlinePlayer.position(url) ?: 0L)
        player.prepare()
        player.playWhenReady = true
        try {
            awaitCancellation()
        } finally {
            // The next page may have taken the player already.
            if (owner == p.id) {
                owner = null
                player.stop()
                player.clearMediaItems()
            }
        }
    }
}

private fun isVideoPost(p: Post) = p.type == PostType.VIDEO || (p.type == PostType.GIF && p.gifMp4Url != null)

/**
 * Browse media (#103): the feed's media posts full screen, one per page;
 * swipe up for the next, down for the previous. Same posts, order and
 * filters as the list, and it pages the feed in as you near the end. Tap
 * shows / hides the post's details and actions; closing puts the list at
 * the last post viewed.
 */
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FeedMediaBrowser(route: MediaViewer.Feed) {
    ImmersiveMode()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val feed = rememberBrowseFeed(route.feedKey)
    // Posts marked read here (Mark read on scroll) stay in the list: For You hides only the
    // ones read before it loaded (#490). Dropping the one showing moved the pager on to the
    // next, which was marked read and dropped in turn, through all the media; and Back from
    // a profile or community opened here found its post gone and started at the first.
    val shown = rememberShownPosts(route.feedKey, feed.posts, feed.readAtLoad)
    val kind = settings.browseMediaKind
    val media = remember(shown, kind) { shown.filter { isBrowsableMedia(it, kind) } }
    val start = remember { mediaStartIndex(shown, route.startId, kind) }
    // Another kind picked: stay on the post that was showing, or go to the next one of that kind.
    var keepPost by remember { mutableStateOf<String?>(null) }
    // One page past the last media post: loading more, or the end.
    val pager = rememberPagerState(initialPage = start) { media.size + 1 }
    // Screen width, the feed's decode size: the card's image is then already
    // in the memory cache (same URL and size) and the page paints at once.
    val decodeWidth = feedDecodeWidth()
    val decodeSize = remember(decodeWidth) { coil3.size.Size(Dimension(decodeWidth), Dimension.Undefined) }

    val video = remember { BrowserVideo(context, muted = app.settings.value.viewerMuted, scope) }
    DisposableEffect(video) { onDispose { video.player.release() } }
    // The screen stays on while a clip plays (#211): watching isn't touching.
    val view = LocalView.current
    DisposableEffect(view, video.playing) {
        view.keepScreenOn = video.playing
        onDispose { view.keepScreenOn = false }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { video.player.pause() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (video.owner != null && !video.paused) video.player.play() }
    val rotation = rememberVideoRotation()

    var overlay by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }
    LaunchedEffect(pager.currentPage) { zoomed = false }

    // A settled page counts as viewing its media, as opening it from the card
    // does (For You engagement); and the list returns to it on close.
    val settled = media.getOrNull(pager.settledPage)
    val lastViewed = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(settled?.id) {
        val p = settled ?: return@LaunchedEffect
        // A clip turned to landscape (#496) goes back once paged away from.
        rotation.restore()
        lastViewed.value = p.id
        nav.viewers.browsingPostId = p.id
        app.forYou.learner.viewMedia(p)
        // Settings › Mark read on scroll (#480): a post seen here counts as read too, as one
        // scrolled past in the feed does, so Hide read posts skips it later.
        val s = app.settings.value
        if (s.markReadOnScroll && s.trackHistory) app.history.markViewed(p)
    }
    // Closed on the post it opened on, the list is already there: scrolling
    // it to the top would jump it, after the browser has gone, by the gap
    // above the card, and under the floating chips (#107).
    val startPost = remember { media.getOrNull(start)?.id }
    DisposableEffect(feed.browsedTo) {
        onDispose { lastViewed.value?.takeIf { it != startPost }?.let { feed.browsedTo.value = it } }
    }

    LaunchedEffect(kind) {
        val id = keepPost ?: return@LaunchedEffect
        keepPost = null
        pager.scrollToPage(mediaStartIndex(shown, id, kind))
    }

    val paging = remember { MediaPaging() }
    LaunchedEffect(pager.currentPage, media.size, feed.ready, feed.hasMore, feed.loadingMore) {
        if (!feed.ready) return@LaunchedEffect
        if (paging.shouldLoad(pager.currentPage, media.size, feed.hasMore, feed.loadingMore)) feed.loadMore()
    }

    // Swipe down past the first post to dismiss, as the other viewers do.
    var pull by remember { mutableFloatStateOf(0f) }
    val dismissPx = with(density) { 130.dp.toPx() }
    val flingPx = with(density) { 800.dp.toPx() }
    val pullDown = remember(nav) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // Back up after pulling down: undo the pull before paging.
                if (pull <= 0f || available.y >= 0f) return Offset.Zero
                val used = maxOf(available.y, -pull)
                pull += used
                return Offset(0f, used)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                // Only the first page leaves a downward drag unused.
                if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
                pull += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull == 0f) return Velocity.Zero
                if (pull > dismissPx || available.y > flingPx) nav.closeViewer()
                else animate(pull, 0f, animationSpec = tween(200)) { v, _ -> pull = v }
                return available
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = (1f - pull / (dismissPx * 4)).coerceIn(0f, 1f) }.background(Color.Black))
        VerticalPager(
            pager,
            Modifier
                .fillMaxSize()
                .nestedScroll(pullDown)
                .graphicsLayer { translationY = pull }
                // TalkBack: page with actions rather than a swipe.
                .semantics {
                    customActions = listOf(
                        CustomAccessibilityAction("Next post") {
                            scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                            true
                        },
                        CustomAccessibilityAction("Previous post") {
                            scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
                            true
                        },
                    )
                },
            beyondViewportPageCount = 1, // the next and previous pages load ahead
            // The end page's key changes as media comes in (#507): a fixed one was followed to the
            // new end, which asked for more, through the whole feed. Now the pager stays put, on
            // the first new post.
            key = { if (it < media.size) media[it].id else "end-${media.size}" },
            userScrollEnabled = !zoomed,
        ) { i ->
            val p = media.getOrNull(i)
            if (p == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (!feed.ready || feed.loadingMore || (feed.hasMore && paging.barren < MediaPaging.MAX_BARREN)) {
                        Loading(color = Color.White)
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                if (media.isEmpty()) "No images or videos here" else "That's all the media here",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 16.sp,
                            )
                            Spacer(Modifier.height(16.dp))
                            FilledTonalButton(onClick = { nav.closeViewer() }) { Text("Close") }
                        }
                    }
                }
            } else {
                val onTap = { overlay = !overlay }
                val onZoom = { z: Boolean -> if (i == pager.currentPage) zoomed = z }
                val active = i == pager.settledPage
                Box(Modifier.fillMaxSize().semantics { contentDescription = p.title }) {
                    NsfwBlur(blurOf(p, settings), Modifier.fillMaxSize(), blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = blurLabel(p, settings)) {
                        when {
                            p.type == PostType.GALLERY -> GalleryPage(p, decodeSize, onTap, onZoom)
                            isVideoPost(p) -> VideoPage(p, active, video, decodeWidth, autoplayNow(settings), onTap, onZoom)
                            else -> ZoomableImage(p.previewUrl ?: p.url, onTap, onZoom, decodeSize = decodeSize)
                        }
                    }
                }
            }
        }

        // Always black, as the page is (#476): its menus and the post's ⋯ sheet too, whatever the theme.
        val black = rememberColorScheme(settings.copy(amoled = true), dark = true)
        DisposableEffect(black) {
            Overlays.colorScheme = black
            onDispose { Overlays.colorScheme = null }
        }
        val current = media.getOrNull(pager.currentPage)
        val overlayAlpha by animateFloatAsState(if (overlay && pull == 0f) 1f else 0f, tween(150), label = "browserOverlay")
        if (overlayAlpha > 0.01f) {
            ViewerControls(title = null, sourceUrl = null, modifier = Modifier.alpha(overlayAlpha)) {
                // All media, only images or only videos & GIFs (#468); kept for next time.
                Box {
                    var open by remember { mutableStateOf(false) }
                    com.bennybar.luli_for_reddit.feature.media.RoundBtn(Icons.Rounded.FilterList, "Show: ${kind.label}") { open = true }
                    MaterialTheme(colorScheme = black) { DropdownMenu(open, onDismissRequest = { open = false }) {
                        for (k in BrowseMediaKind.entries) {
                            DropdownMenuItem(
                                text = { Text(k.label) },
                                trailingIcon = if (k == kind) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null,
                                onClick = {
                                    open = false
                                    if (k == kind) return@DropdownMenuItem
                                    keepPost = current?.id ?: media.lastOrNull()?.id
                                    app.settings.setBrowseMediaKind(k)
                                },
                            )
                        }
                    } }
                }
            }
            if (current != null) {
                MaterialTheme(colorScheme = black) {
                    PostOverlay(
                        current,
                        video.takeIf { isVideoPost(current) },
                        rotation,
                        Modifier
                            .align(Alignment.BottomCenter)
                            .alpha(overlayAlpha)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xC0000000))))
                            // The bars are hidden, but keep clear of the gesture bar and a camera cutout.
                            .windowInsetsPadding(
                                WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                            ),
                    )
                }
            }
        }
        EdgeBack()
    }
}

/** A gallery: swipe sideways through its images, with an "i / n" counter and dots. */
@Composable
private fun GalleryPage(p: Post, decodeSize: coil3.size.Size, onTap: () -> Unit, onZoom: (Boolean) -> Unit) {
    val images = p.gallery
    val pager = rememberPagerState { images.size }
    LaunchedEffect(pager.currentPage) { onZoom(false) }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1, key = { it }) { j ->
            ZoomableImage(images[j].url, onTap, { z -> if (j == pager.currentPage) onZoom(z) }, decodeSize = decodeSize)
        }
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
                .padding(top = 60.dp)
                .background(Color.Black.copy(alpha = 0.54f), CircleShape)
                // Room around the count and the dots (#436): it was tight against both.
                .padding(horizontal = 16.dp, vertical = 7.dp)
                .semantics { contentDescription = "Image ${pager.currentPage + 1} of ${images.size}" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${pager.currentPage + 1} / ${images.size}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            // Dots for a short gallery; a long one has only the count.
            if (images.size in 2..12) {
                com.bennybar.luli_for_reddit.feature.media.PagerDots(pager, images.size, Modifier.padding(top = 5.dp))
            }
        }
    }
}

/**
 * A video (or a GIF's mp4): the poster, and once its page has settled the
 * shared player on top. Autoplays per Settings › Autoplay media; with it off,
 * a play button starts it.
 */
@Composable
private fun VideoPage(p: Post, active: Boolean, video: BrowserVideo, decodeWidth: Int, autoplay: Boolean, onTap: () -> Unit, onZoom: (Boolean) -> Unit) {
    // Under an NSFW / spoiler cover it waits for the reveal.
    val covered = LocalMediaCovered.current
    var started by remember { mutableStateOf(false) }
    val play = active && !covered && (autoplay || started)
    if (play) LaunchedEffect(p.id) { video.play(p) }
    val mine = video.owner == p.id
    // Pinch and double tap zoom, one finger pans while zoomed, as in the full-screen viewer
    // (#494); zoomed, the pager stops paging. Back to whole when paged away.
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(active) { if (!active) { zoom = 1f; pan = Offset.Zero } }
    val zoomChanged by rememberUpdatedState(onZoom)
    LaunchedEffect(zoom > 1f) { zoomChanged(zoom > 1f) }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { at ->
                        if (zoom > 1f) {
                            zoom = 1f
                            pan = Offset.Zero
                        } else {
                            zoom = DOUBLE_TAP_ZOOM
                            val center = Offset(size.width / 2f, size.height / 2f)
                            pan = clampPan((center - at) * (zoom - 1f), zoom, size.width.toFloat(), size.height.toFloat())
                        }
                    },
                )
            }
            .videoPinchZoom({ zoom }, { pan }) { z, o ->
                zoom = z
                pan = o
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                translationX = pan.x
                translationY = pan.y
            },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = rememberSizedRequest(p.previewUrl, decodeWidth),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            if (mine) {
                AndroidView(
                    factory = { ctx -> TextureView(ctx).also(video.player::setVideoTextureView) },
                    onRelease = video.player::clearVideoTextureView,
                    modifier = (if (video.aspect > 0f) Modifier.aspectRatio(video.aspect) else Modifier.fillMaxSize())
                        .graphicsLayer { alpha = if (video.firstFrame) 1f else 0f },
                )
            }
        }
        when {
            // Stopped at the end (Loop videos off, #156): play it again.
            mine && video.ended -> Box(
                Modifier
                    .size(72.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClickLabel = "Replay", onClick = video::replay),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Replay, "Replay", Modifier.size(40.dp), tint = Color.White) }
            mine && video.failed -> Text(
                "This video can't be played in the app",
                Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(horizontal = 16.dp, vertical = 8.dp),
                color = Color.White,
            )
            !autoplay && !started -> Box(
                Modifier
                    .size(72.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    .clickable { started = true },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.PlayArrow, "Play", Modifier.size(40.dp), tint = Color.White) }
            play && !(mine && video.firstFrame) -> Loading(color = Color.White)
        }
    }
}

/**
 * The post over its media: subreddit, author, age, the title (tap for all of
 * it) and its actions. The actions are the card's own ([PostActions]), so a
 * vote or save shows everywhere at once.
 */
/**
 * The clip's time and the full-screen viewer's seek bar (an r/IlayFR request), while the
 * overlay shows: tap or drag it to jump. Not until the clip knows its length.
 */
@Composable
private fun BrowserSeekBar(video: BrowserVideo, rotation: VideoRotation) {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    LaunchedEffect(video) {
        while (true) {
            position = video.player.currentPosition
            duration = video.player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            buffered = video.player.bufferedPosition
            delay(200)
        }
    }
    // The clip's own controls sit on this row (#465): on the actions' row they pushed
    // Share and ⋯ off the screen.
    val iconColors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)
    Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        val pausedNow = video.paused || video.ended
        IconButton(onClick = video::togglePause, shapes = IconButtonDefaults.shapes(), colors = iconColors) {
            Icon(if (pausedNow) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, if (pausedNow) "Play" else "Pause")
        }
        if (duration > 0L) {
            Text(videoTime(position), color = Color.White, fontSize = 12.sp)
            Scrubber(
                position = position,
                duration = duration,
                buffered = buffered,
                onSeek = { ms ->
                    video.player.seekTo(ms)
                    position = ms
                },
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
            )
            Text(videoTime(duration), color = Color.White, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
        } else {
            Spacer(Modifier.weight(1f))
        }
        SpeedButton(video.speed, onPick = video::changeSpeed)
        if (!video.silent) IconButton(onClick = video::toggleMute, shapes = IconButtonDefaults.shapes(), colors = iconColors) {
            Icon(
                if (video.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                if (video.muted) "Unmute" else "Mute",
            )
        }
        RotateButton(rotation)
    }
}

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PostOverlay(p: Post, video: BrowserVideo?, rotation: VideoRotation, modifier: Modifier) {
    val nav = LocalNavigator.current
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val actions = remember(p, nav) { PostActions(p, nav) }
    val ov by rememberOverride(p)
    val likes = if (ov != null) ov!!.likes else p.likes
    val score = ov?.score ?: p.score
    val saved = ov?.saved ?: p.saved
    val numComments = ov?.numComments ?: p.numComments
    var expanded by remember(p.id) { mutableStateOf(false) }
    val white = Color.White
    val iconColors = IconButtonDefaults.iconButtonColors(contentColor = white)
    Column(modifier.fillMaxWidth().padding(start = 16.dp, top = 56.dp, end = 8.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                // With or without r/ and u/, as the setting has it everywhere else (#458).
                com.bennybar.luli_for_reddit.ui.subredditName(p.subredditPrefixed.ifEmpty { p.subreddit }, settings.subredditPrefix),
                Modifier.clickable(onClickLabel = "Open subreddit", onClick = actions::openSubreddit),
                color = white,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
            Text(
                " · ${com.bennybar.luli_for_reddit.ui.userName(p.author, settings.subredditPrefix)}",
                Modifier.weight(1f, fill = false).clickable(onClickLabel = "Open profile", onClick = actions::openAuthor),
                color = white.copy(alpha = 0.8f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(" · ${timeAgo(p.createdUtc)}", color = white.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1)
            // The poster's flair, as on the cards (#415), and the post's under the title (r/IlayFR).
            p.authorFlair?.takeIf { settings.userFlairsPosts }?.let {
                Spacer(Modifier.width(6.dp))
                com.bennybar.luli_for_reddit.feature.post.FlairChip(it, Modifier.weight(1f, fill = false))
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            p.title,
            Modifier
                .padding(end = 8.dp)
                .clickable(onClickLabel = if (expanded) "Show less" else "Show the whole title") { expanded = !expanded },
            color = white,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = if (expanded) 12 else 3,
            overflow = TextOverflow.Ellipsis,
        )
        p.linkFlair?.takeIf { settings.postFlairs }?.let { CalmFlair(it, Modifier.padding(top = 6.dp), from = p) }
        Spacer(Modifier.height(8.dp))
        if (video != null && video.owner == p.id) BrowserSeekBar(video, rotation)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VotePill(score, likes, onUp = { actions.vote(1) }, onDown = { actions.vote(-1) })
            Row(
                Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                    .clickable(onClickLabel = "Open comments", onClick = actions::openDetail)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${compactNumber(numComments)} comments" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Chat, null, Modifier.size(18.dp), tint = white)
                Spacer(Modifier.width(6.dp))
                Text(compactNumber(numComments), color = white)
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = actions::toggleSave, shapes = IconButtonDefaults.shapes(), colors = iconColors) {
                Icon(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (saved) "Unsave" else "Save")
            }
            IconButton(onClick = actions::share, shapes = IconButtonDefaults.shapes(), colors = iconColors) {
                Icon(Icons.Rounded.Share, "Share")
            }
            IconButton(onClick = actions::more, shapes = IconButtonDefaults.shapes(), colors = iconColors) {
                Icon(Icons.Rounded.MoreVert, "More")
            }
        }
    }
}
