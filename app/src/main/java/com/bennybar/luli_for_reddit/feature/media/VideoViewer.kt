package com.bennybar.luli_for_reddit.feature.media

import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.analytics.AnalyticsListener
import java.util.concurrent.atomic.AtomicInteger
import com.bennybar.luli_for_reddit.ui.LateLoading
import android.net.Uri
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import com.bennybar.luli_for_reddit.core.net.Redgifs
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bennybar.luli_for_reddit.ui.Loading
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.Protocol
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.Analytics
import java.io.File
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.bennybar.luli_for_reddit.core.RedditConstants
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.nav.MediaViewer
import kotlinx.coroutines.delay

/**
 * Videos over HTTP/1.1: a player with enough buffered stops reading but keeps its download
 * open, and over HTTP/2 OkHttp takes in up to 16 MB more of each such download, in memory. A
 * few paused or preloaded ones closed the app (OutOfMemoryError). HTTP/1.1 leaves it with the system.
 */
private val videoHttp by lazy { Http.client.newBuilder().protocols(listOf(Protocol.HTTP_1_1)).build() }

/**
 * An ExoPlayer on the shared OkHttp pool (warm connections to v.redd.it).
 * [audioFocus]: only the full-screen viewer takes audio focus — muted feed
 * autoplay must never pause the user's music.
 */
@OptIn(UnstableApi::class)
internal fun buildPlayer(context: Context, audioFocus: Boolean): ExoPlayer {
    val upstream = OkHttpDataSource.Factory(videoHttp).setUserAgent(RedditConstants.WEB_USER_AGENT)
    // One disk cache for the feed and the full-screen player: opening a clip
    // that was playing in the feed reuses its playlists and chunks (it used to
    // download everything again: ~1-2 s before the first frame), and a loop
    // doesn't re-download.
    val data = CacheDataSource.Factory()
        .setCache(videoCache(context))
        .setUpstreamDataSourceFactory(upstream)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    // Full screen steps quality up after 3 s buffered instead of ExoPlayer's
    // 10 s: Reddit clips are often shorter than that, so they stayed at the
    // 220-270p they started with. (Muted feed cards keep the default.)
    val tracks = if (audioFocus) {
        DefaultTrackSelector(context, AdaptiveTrackSelection.Factory(3_000, 25_000, 25_000, 0.7f))
    } else {
        DefaultTrackSelector(context)
    }
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(data))
        .setTrackSelector(tracks)
        // How much of a video is held in memory: ExoPlayer's own limit is over 100 MB each, of
        // the 256 MB an app gets on many phones. What's past it loads as it plays.
        .setLoadControl(
            DefaultLoadControl.Builder()
                .setTargetBufferBytes((if (audioFocus) 32 else 12) shl 20)
                .setPrioritizeTimeOverSizeThresholds(false)
                .build(),
        )
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            audioFocus,
        )
        .build()
        .also { p ->
            openPlayers.incrementAndGet()
            p.addAnalyticsListener(object : AnalyticsListener {
                override fun onPlayerReleased(eventTime: AnalyticsListener.EventTime) { openPlayers.decrementAndGet() }
            })
        }
}

/** Players not released yet, for crash reports. */
val openPlayers = AtomicInteger()

@UnstableApi
@Volatile private var sharedVideoCache: SimpleCache? = null

/** Played video, up to Settings → Video cache size (least recently used goes first). */
@OptIn(UnstableApi::class)
private fun videoCache(context: Context): SimpleCache = sharedVideoCache ?: synchronized(VideoCacheLock) {
    sharedVideoCache ?: SimpleCache(
        File(context.cacheDir, "video"),
        LeastRecentlyUsedCacheEvictor(app.settings.value.videoCacheMb.toLong() shl 20),
        StandaloneDatabaseProvider(context),
    ).also { sharedVideoCache = it }
}

private object VideoCacheLock

/** Empties the played-video cache (Settings → Clear cache). */
@OptIn(UnstableApi::class)
fun clearVideoCache(context: Context) {
    val cache = videoCache(context)
    cache.keys.toList().forEach(cache::removeResource)
}

/** v.redd.it HLS (HLSPlaylist.m3u8) or a progressive mp4 (DASH_720.mp4, imgur, RedGifs…). */
internal fun mediaItemFor(url: String): MediaItem =
    MediaItem.Builder().setUri(url).apply {
        val path = url.substringBefore('?').lowercase()
        if (path.endsWith(".m3u8")) setMimeType(MimeTypes.APPLICATION_M3U8)
        if (path.endsWith(".mpd")) setMimeType(MimeTypes.APPLICATION_MPD)
    }.build()

/** A clip's time, m:ss or h:mm:ss: the viewer's and Browse media's seek bars. */
internal fun videoTime(ms: Long): String {
    val total = (ms.coerceAtLeast(0)) / 1000
    val h = total / 3600
    val m = (total / 60) % 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** Full-screen video player, with sound unless Settings → Open videos muted. */
private const val MAX_VIDEO_ZOOM = 5f
internal const val DOUBLE_TAP_ZOOM = 2.5f

/** Keeps a zoomed video covering the screen: it pans at most to its edges. */
internal fun clampPan(pan: Offset, zoom: Float, width: Float, height: Float): Offset {
    val maxX = width * (zoom - 1f) / 2f
    val maxY = height * (zoom - 1f) / 2f
    return Offset(pan.x.coerceIn(-maxX, maxX), pan.y.coerceIn(-maxY, maxY))
}

/**
 * Pinch zooms a video ([zoom], 1 to 5×) and one finger pans it ([pan]) once zoomed in:
 * the full-screen viewer's, and Browse media's (#494).
 */
internal fun Modifier.videoPinchZoom(zoom: () -> Float, pan: () -> Offset, onChange: (zoom: Float, pan: Offset) -> Unit): Modifier =
    pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val event = awaitPointerEvent()
                // One finger only pans once zoomed in, so it doesn't take over other drags.
                if (event.changes.size > 1 || zoom() > 1f) {
                    val z = (zoom() * event.calculateZoom()).coerceIn(1f, MAX_VIDEO_ZOOM)
                    onChange(z, if (z <= 1f) Offset.Zero else clampPan(pan() + event.calculatePan(), z, size.width.toFloat(), size.height.toFloat()))
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (event.changes.any { it.pressed })
        }
    }

/**
 * [progress] and [growth]: a clip opened from its spot in a card or the post grows out of it
 * and back (#326), as a picture does (#319), its still standing in until it plays.
 */
@Composable
internal fun VideoViewer(route: MediaViewer.Video, progress: () -> Float = { 1f }, growth: Growth? = null) {
    ImmersiveMode()
    val context = LocalContext.current
    val rotation = rememberVideoRotation()
    val player = remember {
        buildPlayer(context, audioFocus = true).apply {
            // Settings › Loop videos (#156); a GIF always loops.
            repeatMode = if (route.gif || app.settings.value.loopVideos) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            // A GIF's mp4 has no sound, and Open videos muted plays none: it starts without
            // audio focus, so the user's music isn't stopped.
            if (route.gif || app.settings.value.viewerMuted) setAudioAttributes(audioAttributes, false)
            // Carry on from where the feed card was (its chunks are cached).
            setMediaItem(mediaItemFor(route.url), app.media.inlinePlayer.position(route.url) ?: 0L)
            prepare()
            playWhenReady = true
        }
    }
    var muted by remember { mutableStateOf(app.settings.value.viewerMuted) }
    // Muted, it gives up audio focus too, so the user's music keeps playing.
    LaunchedEffect(muted) {
        player.volume = if (muted) 0f else 1f
        player.setAudioAttributes(player.audioAttributes, !muted && !route.gif)
    }
    // Playback speed (#260): each video starts at 1×.
    var speed by remember { mutableFloatStateOf(1f) }
    var speedMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // The address playing now: Reddit's other ones are tried in turn when it fails (#371).
    var playingSrc by remember { mutableStateOf(route.url) }
    // A RedGifs clip's address was asked for again after it failed: once (and once more per Retry).
    var reresolved by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val nav = LocalNavigator.current
    // Swipe up or down to close, as the image and gallery viewers (not while zoomed in).
    var drag by remember { mutableFloatStateOf(0f) }
    val dragging by remember { derivedStateOf { abs(drag) >= 8f } }
    val density = LocalDensity.current
    val fadePx = with(density) { 500.dp.toPx() }
    val dismissPx = with(density) { 130.dp.toPx() }
    val flingPx = with(density) { 800.dp.toPx() }
    var ready by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) } // stopped at the end (Loop videos off)
    var aspect by remember { mutableFloatStateOf(0f) }
    // Settings › Open videos without controls (#365): just the video until a tap.
    var controls by remember { mutableStateOf(!app.settings.value.viewerControlsHidden) }
    var hideTick by remember { mutableIntStateOf(0) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                ended = state == Player.STATE_ENDED
                if (ended) controls = true
                if (state == Player.STATE_READY && !ready) {
                    ready = true
                    hideTick++
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
                }
            }

            override fun onPlayerError(e: PlaybackException) {
                Analytics.mediaError(player.currentMediaItem?.localConfiguration?.uri?.host, "video")
                val next = VideoFallbacks.next(route.url, playingSrc)
                if (next != null) {
                    playingSrc = next
                    player.setMediaItem(mediaItemFor(next), player.currentPosition.coerceAtLeast(0L))
                    player.prepare()
                    return
                }
                val page = route.externalUrl
                if (page != null && !reresolved && Redgifs.id(page) != null) {
                    // RedGifs' addresses stop working after a while, or on another network:
                    // ask for them again, once, before giving up.
                    reresolved = true
                    Redgifs.forget(page)
                    val at = player.currentPosition.coerceAtLeast(0L)
                    scope.launch {
                        val fresh = Redgifs.resolve(page)
                        if (fresh == null) {
                            error = videoErrorText(e.errorCode)
                            return@launch
                        }
                        playingSrc = fresh
                        player.setMediaItem(mediaItemFor(fresh), at)
                        player.prepare()
                    }
                    return
                }
                error = videoErrorText(e.errorCode)
            }
        }
        player.addListener(listener)
        // Owned from creation so leaving always releases it, even mid-load.
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // The screen stays on while the clip plays (#211): watching isn't touching.
    val view = LocalView.current
    DisposableEffect(view, playing) {
        view.keepScreenOn = playing
        onDispose { view.keepScreenOn = false }
    }

    // Pause in the background; resume if it was playing.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        var wasPlaying = false
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_PAUSE -> {
                    wasPlaying = player.playWhenReady
                    player.pause()
                }
                Lifecycle.Event.ON_RESUME -> if (wasPlaying) player.play()
                else -> {}
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    // Position for the time labels / scrubber, while the controls are up.
    LaunchedEffect(controls, ready) {
        while (controls && ready) {
            position = player.currentPosition
            duration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
            buffered = player.bufferedPosition
            delay(200)
        }
    }
    // Only auto-hide while playing; keep controls up when paused, and while the speed
    // menu is open (it goes with them).
    LaunchedEffect(controls, playing, hideTick, speedMenu) {
        if (controls && playing && !speedMenu) {
            delay(3000)
            controls = false
        }
    }

    fun seekBy(seconds: Int) {
        val max = player.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        player.seekTo((player.currentPosition + seconds * 1000L).coerceIn(0L, max))
        position = player.currentPosition
        hideTick++
    }

    val link = route.externalUrl ?: route.url
    val controlsAlpha by animateFloatAsState(if (controls && !dragging) 1f else 0f, tween(150), label = "videoControls")

    Box(Modifier.fillMaxSize()) {
        // The black comes with a clip growing out of its spot.
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = progress() * (1f - abs(drag) / fadePx).coerceIn(0f, 1f) }.background(Color.Black))
        val err = error
        if (err != null) {
            Column(
                Modifier.align(Alignment.Center).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.VideocamOff, null, Modifier.size(48.dp), tint = Color.White.copy(alpha = 0.54f))
                Spacer(Modifier.height(14.dp))
                Text(
                    err,
                    textAlign = TextAlign.Center,
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                )
                Spacer(Modifier.height(20.dp))
                // From its first address again (a RedGifs one is asked for again if it still fails).
                Button(onClick = {
                    error = null
                    reresolved = false
                    playingSrc = route.url
                    player.setMediaItem(mediaItemFor(route.url), player.currentPosition.coerceAtLeast(0L))
                    player.prepare()
                    player.play()
                }) {
                    Icon(Icons.Rounded.Replay, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Retry")
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { openExternally(context, link) }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open in browser")
                }
            }
        } else {
            // Tapping the video only toggles the overlay — it never changes play state.
            // Pinch zooms, one finger pans while zoomed. A double tap on the left or right
            // third seeks 10 s back or forward (#379); in the middle it zooms in or back out.
            var zoom by remember { mutableFloatStateOf(1f) }
            var flash by remember { mutableStateOf<SeekFlash?>(null) }
            fun seekIn(zone: TapZone) {
                flash = nextSeek(flash, zone, System.currentTimeMillis())
                seekBy(if (zone == TapZone.Back) -SEEK_STEP_SECONDS else SEEK_STEP_SECONDS)
            }
            LaunchedEffect(flash) {
                val shown = flash ?: return@LaunchedEffect
                delay(SEEK_CHAIN_MS + 250)
                if (flash == shown) flash = null
            }
            var pan by remember { mutableStateOf(Offset.Zero) }
            // Zoomed in, it fades on close instead of shrinking back.
            LaunchedEffect(zoom > 1f) { growth?.zoomed = zoom > 1f }
            Box(
                Modifier
                    .fillMaxSize()
                    // The drag goes back to the clip's spot with it on close, as a picture's does.
                    .graphicsLayer { translationY = drag * progress() }
                    // Pinch, pan, taps and the seek bar keep their gestures: this takes only a
                    // one-finger vertical drag nothing else used, and none once zoomed in.
                    .draggable(
                        orientation = Orientation.Vertical,
                        enabled = zoom <= 1f,
                        state = rememberDraggableState { d -> drag += d },
                        onDragStopped = { v ->
                            if (abs(drag) > dismissPx || abs(v) > flingPx) nav.closeViewer() else drag = 0f
                        },
                    )
                    .then(
                        if (growth == null) Modifier else Modifier.graphicsLayer {
                            val p = progress()
                            if (p >= 1f) return@graphicsLayer
                            // The viewer fills the window, so it sits at the root's origin.
                            growFrom(growth.spot() ?: return@graphicsLayer, Offset.Zero, p)
                        },
                    )
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { at ->
                                // Another tap right after a seek, on its side, seeks again.
                                val zone = tapZone(at.x, size.width.toFloat())
                                if (zoom <= 1f && continuesSeek(flash, zone, System.currentTimeMillis())) {
                                    seekIn(zone)
                                } else {
                                    controls = !controls
                                    if (controls) hideTick++
                                }
                            },
                            onDoubleTap = { at ->
                                val zone = tapZone(at.x, size.width.toFloat())
                                if (zoom <= 1f && zone != TapZone.Middle) {
                                    seekIn(zone)
                                } else if (zoom > 1f) {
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
                    .videoPinchZoom({ zoom }, { pan }) { z, p ->
                        zoom = z
                        pan = p
                    },
                contentAlignment = Alignment.Center,
            ) {
                // The spot's still until the first frame, so what grows isn't empty.
                if (!ready && route.thumb != null) {
                    AsyncImage(
                        model = remember(route.thumb) {
                            ImageRequest.Builder(context).data(route.thumb).placeholderMemoryCacheKey(MemoryCache.Key(route.thumb)).build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                AndroidView(
                    factory = { ctx -> TextureView(ctx).also { player.setVideoTextureView(it) } },
                    onRelease = { player.clearVideoTextureView(it) },
                    modifier = (if (aspect > 0f) Modifier.aspectRatio(aspect) else Modifier.fillMaxSize())
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = pan.x
                            translationY = pan.y
                        }
                        .alpha(if (ready) 1f else 0f),
                )
            }
            if (!ready) LateLoading(Modifier.align(Alignment.Center).graphicsLayer { alpha = if (progress() >= 1f) 1f else 0f }, color = Color.White)
            // "−10 s" / "+10 s" on the side that was double-tapped.
            flash?.let { f ->
                val back = f.zone == TapZone.Back
                Column(
                    Modifier
                        .align(if (back) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 32.dp)
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(if (back) Icons.Rounded.FastRewind else Icons.Rounded.FastForward, null, tint = Color.White)
                    Text(if (back) "−${f.seconds} s" else "+${f.seconds} s", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Playback controls overlay (tap the video to show/hide).
        if (err == null && ready && controlsAlpha > 0.01f) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = controlsAlpha * progress() }.background(Color.Black.copy(alpha = 0.26f))) {
                Row(
                    Modifier.align(Alignment.Center),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleBtn(Icons.Rounded.Replay10, "Back 10 seconds") { seekBy(-10) }
                    CircleBtn(
                        if (ended) Icons.Rounded.Replay else if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        if (ended) "Replay" else "Play/pause",
                        big = true,
                    ) {
                        // At the end (Loop videos off), from the start again.
                        if (ended) player.seekTo(0)
                        if (player.isPlaying) player.pause() else player.play()
                        hideTick++
                    }
                    CircleBtn(Icons.Rounded.Forward10, "Forward 10 seconds") { seekBy(10) }
                }
                // Bottom: time + draggable scrubber.
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(videoTime(position), color = Color.White, fontSize = 12.sp)
                    Scrubber(
                        position = position,
                        duration = duration,
                        buffered = buffered,
                        onSeek = { ms ->
                            player.seekTo(ms)
                            position = ms
                            hideTick++
                        },
                        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    )
                    Text(videoTime(duration), color = Color.White, fontSize = 12.sp)
                    Spacer(Modifier.width(4.dp))
                    SpeedButton(speed, onOpenChange = { speedMenu = it }) {
                        speed = it
                        player.setPlaybackSpeed(it)
                        hideTick++
                    }
                    // A GIF has no sound to turn on (#323).
                    if (!route.gif) IconButton(onClick = {
                        muted = !muted
                        hideTick++
                    }) {
                        Icon(
                            if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                            if (muted) "Unmute" else "Mute",
                            tint = Color.White,
                        )
                    }
                    RotateButton(rotation) { hideTick++ }
                }
            }
        }

        if (controls || err != null) {
            ViewerControls(
                title = route.title,
                sourceUrl = link,
                // A direct mp4 for saving; an HLS playlist only when it's Reddit's own,
                // whose mp4 the save finds from it (#261).
                downloadUrl = route.downloadUrl?.takeIf { ".m3u8" !in it || Uri.parse(it).host == "v.redd.it" },
                downloadIsVideo = true,
                modifier = if (err == null) Modifier.graphicsLayer { alpha = controlsAlpha * progress() } else Modifier,
            )
        }
        EdgeBack()
    }
}

/**
 * What the rotate button (#496) asks the activity for: landscape from portrait, so a wide
 * clip fills the screen with the phone's auto-rotate off; portrait from landscape, also
 * when auto-rotate turned it, so the button always does something.
 */
internal fun rotatedOrientation(landscapeNow: Boolean): Int =
    if (landscapeNow) ActivityInfo.SCREEN_ORIENTATION_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

/**
 * The orientation the rotate button (#496) turns the activity to. Leaving the viewer (or
 * Browse media's clip, [restore]) gives back the one it had, so the rest of the app never
 * stays stuck in landscape.
 */
internal class VideoRotation(private val activity: Activity?) {
    private val original = activity?.requestedOrientation

    fun toggle(landscapeNow: Boolean) {
        activity?.requestedOrientation = rotatedOrientation(landscapeNow)
    }

    fun restore() {
        if (activity != null && original != null && activity.requestedOrientation != original) activity.requestedOrientation = original
    }
}

@Composable
internal fun rememberVideoRotation(): VideoRotation {
    val context = LocalContext.current
    val rotation = remember { VideoRotation(context.findActivity()) }
    DisposableEffect(rotation) { onDispose { rotation.restore() } }
    return rotation
}

/** Turns the clip to landscape and back (#496): the viewer's and Browse media's controls. */
@Composable
internal fun RotateButton(rotation: VideoRotation, onTap: () -> Unit = {}) {
    // The activity handles rotation itself, so this recomposes in place: the player and its
    // position carry on.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    IconButton(
        onClick = {
            rotation.toggle(landscape)
            onTap()
        },
        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
    ) {
        Icon(
            if (landscape) Icons.Rounded.StayCurrentPortrait else Icons.Rounded.ScreenRotation,
            if (landscape) "Back to portrait" else "Rotate",
        )
    }
}

/** The playback speeds a video can play at (#260), as Sync offers. */
internal val VIDEO_SPEEDS = listOf(0.5f, 1f, 1.25f, 1.5f, 2f, 4f)

/** "0.5×", "1×", "1.25×", "2×". */
internal fun speedLabel(speed: Float): String =
    (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0')) + "×"

/**
 * The video's playback speed (#260): its label ("1×", "2×") in a small capsule that opens
 * the speeds. Shared by the full-screen viewer and Browse media. [onOpenChange] lets the
 * viewer keep its controls, and so the menu, up while it's open.
 */
@Composable
internal fun SpeedButton(speed: Float, onOpenChange: (Boolean) -> Unit = {}, onPick: (Float) -> Unit) {
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(open) { onOpenChange(open) }
    Box {
        Text(
            speedLabel(speed),
            Modifier
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(onClickLabel = "Playback speed") { open = true }
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .semantics { contentDescription = "Playback speed ${speedLabel(speed)}" },
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        DropdownMenu(open, onDismissRequest = { open = false }) {
            for (s in VIDEO_SPEEDS) {
                DropdownMenuItem(
                    text = { Text(speedLabel(s)) },
                    trailingIcon = if (s == speed) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null,
                    onClick = {
                        open = false
                        onPick(s)
                    },
                )
            }
        }
    }
}

@Composable
private fun CircleBtn(icon: ImageVector, description: String, big: Boolean = false, onTap: () -> Unit) {
    Box(
        Modifier
            .size(if (big) 72.dp else 56.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(if (big) 40.dp else 28.dp), tint = Color.White)
    }
}

/** An ~8dp thick progress bar you can tap or drag to seek. */
@Composable
internal fun Scrubber(position: Long, duration: Long, buffered: Long, onSeek: (Long) -> Unit, modifier: Modifier) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val played = dragFraction ?: if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val buf = if (duration > 0) (buffered.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Canvas(
        modifier
            .fillMaxWidth()
            .height(26.dp)
            // A seek bar for screen readers: position read out, and swipe up /
            // down (or "set progress") to seek.
            .semantics {
                contentDescription = "Video position"
                progressBarRangeInfo = ProgressBarRangeInfo(played, 0f..1f)
                if (duration > 0) {
                    setProgress { f ->
                        onSeek((f.coerceIn(0f, 1f) * duration).toLong())
                        true
                    }
                }
            }
            .pointerInput(duration) {
                detectTapGestures { o ->
                    if (duration > 0) onSeek(((o.x / size.width).coerceIn(0f, 1f) * duration).toLong())
                }
            }
            .pointerInput(duration) {
                fun frac(x: Float) = (x / size.width).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragFraction = frac(o.x) },
                    onHorizontalDrag = { change, _ -> dragFraction = frac(change.position.x) },
                    onDragEnd = {
                        val f = dragFraction
                        if (f != null && duration > 0) onSeek((f * duration).toLong())
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null },
                )
            },
    ) {
        val h = 8.dp.toPx()
        val top = (size.height - h) / 2
        val r = CornerRadius(h / 2, h / 2)
        drawRoundRect(Color.White.copy(alpha = 0.24f), Offset(0f, top), Size(size.width, h), r)
        drawRoundRect(Color.White.copy(alpha = 0.38f), Offset(0f, top), Size(size.width * buf, h), r)
        drawRoundRect(Color.White, Offset(0f, top), Size(size.width * played, h), r)
    }
}
