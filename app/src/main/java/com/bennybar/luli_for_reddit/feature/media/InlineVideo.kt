package com.bennybar.luli_for_reddit.feature.media

import com.bennybar.luli_for_reddit.ui.Loading
import androidx.media3.common.C
import androidx.media3.common.AudioAttributes
import android.content.Context
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import coil3.compose.AsyncImage
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.Analytics
import androidx.media3.common.PlaybackException
import com.bennybar.luli_for_reddit.settings.Settings
import com.bennybar.luli_for_reddit.settings.autoplayAllowed
import com.bennybar.luli_for_reddit.settings.autoplayMode
import com.bennybar.luli_for_reddit.core.net.Redgifs
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/**
 * Whether the current network is unmetered (Wi-Fi), for Autoplay "On Wi-Fi
 * only". Compose state, so feeds recompose when it changes; true until known.
 */
object Unmetered {
    var now by mutableStateOf(true)
        private set
    private var watching = false

    fun watch(context: Context) {
        if (watching) return
        watching = true
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java) ?: return
        fun of(caps: android.net.NetworkCapabilities?) = caps == null ||
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_TEMPORARILY_NOT_METERED)
        now = of(cm.getNetworkCapabilities(cm.activeNetwork))
        runCatching {
            cm.registerDefaultNetworkCallback(
                object : android.net.ConnectivityManager.NetworkCallback() {
                    override fun onCapabilitiesChanged(network: android.net.Network, caps: android.net.NetworkCapabilities) {
                        now = of(caps)
                    }
                },
                android.os.Handler(android.os.Looper.getMainLooper()),
            )
        }
    }
}

/** Whether feed videos autoplay right now (Settings › Autoplay videos, and the network). */
fun autoplayNow(s: Settings) = autoplayAllowed(autoplayMode(s.autoplayMedia, s.autoplayWifiOnly), Unmetered.now)

/** True under a cover (e.g. an unrevealed NSFW blur): inline videos don't autoplay there. */
val LocalMediaCovered = compositionLocalOf { false }

/** A card counts as on screen (and may play) once this much of it is visible. */
private const val VISIBLE_THRESHOLD = 0.6f

/**
 * One ExoPlayer shared by every inline feed video. Each [InlineVideo] reports
 * how much of it is on screen; the most visible one past the threshold gets
 * the player, every other card shows its poster. One decoder for the whole
 * feed — instead of one per nearby card competing while scrolling, which is
 * what made long feeds stutter. Positions are remembered per URL, so a clip
 * scrolled away and back resumes where it was. Main thread only.
 */
class InlineVideoPool(private val context: Context) {
    private class Candidate(var url: String, var fraction: Float, var muted: Boolean, var page: String?)
    private val scope = MainScope()

    private var player: ExoPlayer? = null
    private val candidates = LinkedHashMap<Any, Candidate>()
    private val positions = object : LinkedHashMap<String, Long>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?) = size > 64
    }
    private var activeUrl: String? = null
    // The address actually playing: a fallback of [activeUrl]'s when Reddit refused it (#371).
    private var activeSrc: String? = null
    private var foreground = true

    /** A full-screen viewer is open over the feed (it stays composed beneath). */
    private var covered = false

    private val _active = MutableStateFlow<Any?>(null)

    /** The key of the card currently holding the player. */
    val active: StateFlow<Any?> = _active
    private val _firstFrame = MutableStateFlow(false)

    /** The active clip has drawn its first frame (until then the surface is blank). */
    val firstFrame: StateFlow<Boolean> = _firstFrame
    private val _videoSize = MutableStateFlow(VideoSize.UNKNOWN)
    val videoSize: StateFlow<VideoSize> = _videoSize
    private val _ready = MutableStateFlow(false)

    /** The active clip is prepared (the mute toggle shows from here). */
    val ready: StateFlow<Boolean> = _ready
    private val _failed = MutableStateFlow(false)

    /** The active clip can't be played here: its card goes back to the poster, with a play button. */
    val failed: StateFlow<Boolean> = _failed
    // The clip whose RedGifs address was asked for again after it failed: once each time it gets the player.
    private var reresolved: String? = null

    init {
        // Pause with the app; resume the active clip on return.
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                foreground = false
                player?.pause()
            }

            override fun onStart(owner: LifecycleOwner) {
                foreground = true
                // Not under App lock's screen: [appUnlocked] resumes it.
                if (_active.value != null && !covered && !com.bennybar.luli_for_reddit.core.AppLock.locked) player?.play()
            }
        })
    }

    fun appUnlocked() {
        if (_active.value != null && !covered) player?.play()
    }

    /** Pauses the feed clip while a media viewer covers it; resumes after. */
    fun setCovered(value: Boolean) {
        if (covered == value) return
        covered = value
        if (value) player?.pause() else if (foreground && _active.value != null) player?.play()
    }

    private fun player(): ExoPlayer = player ?: buildPlayer(context, audioFocus = false).also { p ->
        p.repeatMode = Player.REPEAT_MODE_ONE
        p.volume = 0f
        p.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() {
                _firstFrame.value = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                _videoSize.value = videoSize
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) _ready.value = true
            }

            override fun onPlayerError(error: PlaybackException) {
                Analytics.mediaError(p.currentMediaItem?.localConfiguration?.uri?.host, "video")
                // Reddit refused this address (#371): its next one for the same video.
                val url = activeUrl ?: return
                VideoFallbacks.next(url, activeSrc ?: url)?.let {
                    start(p, it, url)
                    return
                }
                val key = _active.value
                val page = key?.let { candidates[it]?.page }
                if (page != null && activeSrc != url && reresolved != url && Redgifs.id(page) != null) {
                    // RedGifs' addresses stop working after a while, or on another network:
                    // ask for them again, once; Reddit's copy if that fails too.
                    reresolved = url
                    Redgifs.forget(page)
                    scope.launch {
                        val src = Redgifs.resolve(page, hd = false) ?: url
                        if (activeUrl == url && _active.value == key) start(p, src, url)
                    }
                    return
                }
                // Nothing left to try: the poster again, rather than a spinner for good.
                _firstFrame.value = false
                _ready.value = false
                _failed.value = true
            }
        })
        player = p
    }

    fun report(key: Any, url: String, fraction: Float, muted: Boolean, page: String? = null) {
        val c = candidates[key]
        if (c == null) {
            candidates[key] = Candidate(url, fraction, muted, page)
        } else {
            if (c.url == url && c.fraction == fraction) return
            c.url = url
            c.fraction = fraction
        }
        recompute()
    }

    fun remove(key: Any) {
        if (candidates.remove(key) != null) recompute()
    }

    fun setMuted(key: Any, muted: Boolean) {
        candidates[key]?.muted = muted
        if (_active.value == key) player?.let { sound(it, muted) }
    }

    /**
     * Muted clips play silently alongside your music; one with sound takes
     * audio focus like any player (pauses for a call, stops other audio).
     */
    private fun sound(p: ExoPlayer, muted: Boolean) {
        p.volume = if (muted) 0f else 1f
        p.setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
            !muted,
        )
    }

    /** Where the feed's clip for [url] is (or was left), for the full-screen viewer to continue. */
    fun position(url: String): Long? = if (url == activeUrl) player?.currentPosition else positions[url]

    fun attach(view: TextureView) = player().setVideoTextureView(view)
    fun detach(view: TextureView) {
        player?.clearVideoTextureView(view)
    }

    private fun recompute() {
        val current = _active.value
        val eligible = candidates.entries.filter { it.value.fraction > VISIBLE_THRESHOLD }
        var best = eligible.maxByOrNull { it.value.fraction }
        // Hysteresis: keep the playing card while it's (about) as visible as the best.
        val cur = eligible.firstOrNull { it.key == current }
        if (cur != null && best != null && cur.value.fraction >= best.value.fraction - 0.05f) best = cur
        val bestKey = best?.key
        if (bestKey == current && best?.value?.url == activeUrl) return

        val p = player
        activeUrl?.let { url -> p?.let { positions[url] = it.currentPosition } }
        if (best == null) {
            _active.value = null
            activeUrl = null
            _ready.value = false
            _firstFrame.value = false
            _failed.value = false
            // Nothing on screen: free the decoder, keep the player for the next card.
            p?.stop()
            p?.clearMediaItems()
            return
        }
        val c = best.value
        val pl = player()
        _ready.value = false
        _firstFrame.value = false
        _failed.value = false
        reresolved = null
        _videoSize.value = VideoSize.UNKNOWN
        activeUrl = c.url
        _active.value = bestKey
        sound(pl, c.muted)
        val page = c.page
        if (page != null && Redgifs.id(page) != null) {
            // A RedGifs clip (#310): Reddit's copy ([Candidate.url]) is silent, so play
            // RedGifs' own mobile file, which has the sound; Reddit's copy if that fails.
            val url = c.url
            // The card before it stops here: it went on playing (and sounding) in this card
            // until the lookup came back.
            pl.stop()
            pl.clearMediaItems()
            scope.launch {
                val src = Redgifs.resolve(page, hd = false) ?: url
                if (activeUrl == url && _active.value == bestKey) start(pl, src, url)
            }
        } else {
            start(pl, c.url, c.url)
        }
    }

    private fun start(pl: ExoPlayer, src: String, url: String) {
        activeSrc = src
        pl.setMediaItem(mediaItemFor(src), positions[url] ?: 0L)
        pl.prepare()
        pl.playWhenReady = foreground && !covered
    }
}

/**
 * Feed video: autoplays (muted, unless Autoplay with sound) + looping while visible, pauses off-screen;
 * tap = viewer. The player is attached only once the card is mostly on
 * screen (not when it's built: the list composes cards ahead of the
 * viewport). Respects Settings › autoplay media.
 */
@Composable
internal fun InlineVideoImpl(url: String, height: Dp, onTap: () -> Unit, modifier: Modifier, poster: String?, page: String?, silent: Boolean = false) {
    val settings by remember { app.settings.state }.collectAsStateWithLifecycle()
    val covered = LocalMediaCovered.current
    val canPlay = autoplayNow(settings) && !covered
    val pool = remember { app.media.inlinePlayer }
    val key = remember { Any() }
    // Muted unless Settings › Autoplay with sound.
    var muted by remember { mutableStateOf(!settings.autoplaySound) }
    val currentUrl by rememberUpdatedState(url)
    val active by pool.active.collectAsStateWithLifecycle()
    val isActive = active === key
    val poolFailed by pool.failed.collectAsStateWithLifecycle()
    // It can't be played here: the poster and a play button, as with autoplay off (a tap opens the viewer).
    val failed = isActive && poolFailed

    DisposableEffect(pool, key) { onDispose { pool.remove(key) } }
    LaunchedEffect(canPlay) { if (!canPlay) pool.remove(key) }

    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .clickable(onClick = onTap)
            .then(
                if (canPlay) {
                    Modifier.onGloballyPositioned { coords ->
                        val h = coords.size.height
                        val visible = if (h > 0 && coords.isAttached) coords.boundsInWindow().height / h else 0f
                        // Quantized, so scrolling doesn't recompute on every pixel.
                        pool.report(key, currentUrl, (visible * 20).roundToInt() / 20f, muted, page)
                    }
                } else Modifier,
            ),
    ) {
        // The poster stays underneath; the video fades in on top once it has a frame.
        if (poster != null) {
            AsyncImage(poster, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.07f)))
        }
        if (!canPlay || failed) {
            Box(
                Modifier.align(Alignment.Center).size(56.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.PlayArrow, "Play", Modifier.size(34.dp), tint = Color.White) }
        }
        if (isActive) {
            val firstFrame by pool.firstFrame.collectAsStateWithLifecycle()
            val ready by pool.ready.collectAsStateWithLifecycle()
            val size by pool.videoSize.collectAsStateWithLifecycle()
            val alpha by animateFloatAsState(if (firstFrame) 1f else 0f, tween(150), label = "inlineFade")
            AndroidView(
                factory = { ctx -> TextureView(ctx).also(pool::attach) },
                onRelease = pool::detach,
                modifier = Modifier
                    .coverLayout(size)
                    .graphicsLayer { this.alpha = alpha },
            )
            if (!firstFrame && !failed) {
                // White, as in the full-screen player (#272).
                Loading(Modifier.align(Alignment.Center).size(40.dp), color = Color.White)
            }
            // Mute / unmute toggle; a GIF has no sound to turn on.
            if (ready && !silent) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable {
                            muted = !muted
                            pool.setMuted(key, muted)
                        }
                        .padding(7.dp),
                ) {
                    Icon(
                        if (muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        if (muted) "Unmute" else "Mute",
                        Modifier.size(18.dp),
                        tint = Color.White,
                    )
                }
            }
        }
    }
}

/** Sizes the video to cover the slot (like BoxFit.cover), centred and cropped by the parent. */
private fun Modifier.coverLayout(video: VideoSize): Modifier = layout { measurable, constraints ->
    val cw = constraints.maxWidth
    val ch = constraints.maxHeight
    val aspect = if (video.width > 0 && video.height > 0) video.width * video.pixelWidthHeightRatio / video.height else 0f
    val (w, h) = when {
        aspect <= 0f || cw == Constraints.Infinity || ch == Constraints.Infinity -> cw to ch
        cw.toFloat() / ch > aspect -> cw to (cw / aspect).roundToInt()
        else -> (ch * aspect).roundToInt() to ch
    }
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(cw, ch) { placeable.place((cw - w) / 2, (ch - h) / 2) }
}
