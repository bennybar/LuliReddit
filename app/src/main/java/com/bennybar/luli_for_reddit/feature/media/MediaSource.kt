package com.bennybar.luli_for_reddit.feature.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.util.lerp
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.nav.MediaViewer
import kotlin.math.max

/**
 * Where a post's picture, a gallery's images and a comment's image are on screen now (#319):
 * the viewer grows out of that spot and shrinks back into it on close. A spot that's mostly
 * scrolled away (or gone) isn't used, and the viewer fades as before.
 */
object MediaSources {
    internal class Spot {
        var rect = Rect.Zero
        var radius = 0f // its corners
        var visible = 0f // the part of it inside its scrolling parents, 0..1
        var aspect = 0f // the picture's own width / height when the spot crops it and knows it
    }

    // Read and written on the main thread only (layout and the viewer's drawing).
    private val spots = HashMap<String, Spot>()

    internal fun put(key: String, spot: Spot) { spots[key] = spot }

    internal fun remove(key: String, spot: Spot) { if (spots[key] === spot) spots.remove(key) }

    /** [key]'s spot while at least half of it shows. */
    /**
     * The open gallery viewer's source and image (#433): the gallery it came from scrolls
     * along, so it ends on that image and the viewer shrinks back into it, not into a gap.
     */
    var galleryAt by mutableStateOf<Pair<String, Int>?>(null)

    internal fun shown(key: String?): Spot? = key?.let(spots::get)?.takeIf { it.visible >= 0.5f && it.rect.width > 0f && it.rect.height > 0f }

    /** A comment's image, found by its address (it opens through a link, #319). */
    fun urlKey(url: String) = "url:$url"

    /**
     * The spot a viewer is growing out of or shrinking into: it's hidden meanwhile, so the
     * picture doesn't show twice (the moving one and the one left in the card).
     */
    var away by mutableStateOf<String?>(null)

    /**
     * How far that viewer is out of its spot (0 = in it). At 0 the spot shows again: the
     * viewer's copy sits exactly over it then, so there's no blank frame as the viewer goes.
     */
    var awayProgress: () -> Float = { 1f }
}

/**
 * Marks this as the on-screen spot of the media [key] opens (#319), clipped to [shape].
 * [inner] is the part of it that shows, in its own coordinates (a carousel item's mask).
 * [aspect]: the picture's width / height when it's cropped here and the opener can't tell.
 */
@Composable
fun Modifier.mediaSource(key: String?, shape: Shape, aspect: Float = 0f, inner: (() -> Rect)? = null): Modifier {
    if (key == null) return this
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val spot = remember(key) { MediaSources.Spot() }
    spot.aspect = aspect
    DisposableEffect(key, spot) {
        MediaSources.put(key, spot)
        onDispose { MediaSources.remove(key, spot) }
    }
    return graphicsLayer { alpha = if (MediaSources.away == key && MediaSources.awayProgress() > 0f) 0f else 1f }.onGloballyPositioned { c ->
        val pos = c.positionInRoot()
        val full = inner?.invoke()?.let { Rect(pos + it.topLeft, it.size) } ?: Rect(pos, c.size.toSize())
        val shown = c.boundsInRoot().intersect(full)
        val area = full.width * full.height
        spot.rect = full
        spot.radius = (shape.createOutline(full.size, direction, density) as? Outline.Rounded)?.roundRect?.topLeftCornerRadius?.x ?: 0f
        spot.visible = if (area > 0f && shown.width > 0f && shown.height > 0f) shown.width * shown.height / area else 0f
    }
}

/** A spot a viewer grows out of: its rect and corners in root pixels, and the picture's width / height. */
internal class GrowSpot(val rect: Rect, val radius: Float, val aspect: Float)

/**
 * What a viewer and its host share while a picture, a video or a GIF grows out of its spot
 * (#319, #326): the gallery page shown (it shrinks back into that page's spot when the card
 * shows it, else the card's) and whether it's zoomed (then it fades instead).
 */
internal class Growth(private val viewer: MediaViewer) {
    var page by mutableIntStateOf((viewer as? MediaViewer.Gallery)?.initialIndex ?: 0)
    var zoomed = false

    fun spot(): GrowSpot? = when (val v = viewer) {
        is MediaViewer.Image -> when {
            // A community's or user's round picture (#287): taken as square.
            v.from.size == 4 -> Rect(v.from[0], v.from[1], v.from[0] + v.from[2], v.from[1] + v.from[3])
                .let { GrowSpot(it, it.width / 2, 1f) }
            else -> spotKey()?.let(MediaSources::shown)?.let { GrowSpot(it.rect, it.radius, v.aspect.takeIf { a -> a > 0f } ?: it.aspect.takeIf { a -> a > 0f } ?: it.rect.aspect) }
        }
        is MediaViewer.Gallery -> spotKey()?.let(MediaSources::shown)?.let { s ->
            val w = v.widths.getOrNull(page) ?: 0
            val h = v.heights.getOrNull(page) ?: 0
            GrowSpot(s.rect, s.radius, if (w > 0 && h > 0) w.toFloat() / h else s.rect.aspect)
        }
        // A video or GIF grows out of the card's or the post's clip or still (#326).
        is MediaViewer.Video -> spotKey()?.let(MediaSources::shown)?.let { GrowSpot(it.rect, it.radius, v.aspect.takeIf { a -> a > 0f } ?: it.rect.aspect) }
        else -> null
    }

    /** The MediaSources key of the spot it grows out of or into now, if one shows. */
    fun spotKey(): String? = when (val v = viewer) {
        is MediaViewer.Image -> if (v.from.isNotEmpty()) null else (v.source ?: MediaSources.urlKey(v.url)).takeIf { MediaSources.shown(it) != null }
        is MediaViewer.Gallery -> v.source?.let { src -> "$src#$page".takeIf { MediaSources.shown(it) != null } ?: src.takeIf { MediaSources.shown(it) != null } }
        is MediaViewer.Video -> v.source?.takeIf { MediaSources.shown(it) != null }
        else -> null
    }
}

private val Rect.aspect get() = width / height

/** A post's picture's width / height when Reddit gives it, else 0 (then the spot's shape is used). */
fun previewAspect(p: Post): Float {
    val w = p.previewWidth ?: return 0f
    val h = p.previewHeight ?: return 0f
    return if (w > 0 && h > 0) w.toFloat() / h else 0f
}

/**
 * Draws a full-screen, fitted picture as if it were still in [spot] at [p] = 0 (cropped to
 * it, with its corners) and fitted on the screen at [p] = 1. [origin] is where this layer
 * sits in the root before any drag.
 */
internal fun GraphicsLayerScope.growFrom(spot: GrowSpot, origin: Offset, p: Float) {
    if (p >= 1f) return
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f || spot.aspect <= 0f) return
    // The picture fitted on the screen…
    val fw: Float
    val fh: Float
    if (w / h > spot.aspect) { fh = h; fw = h * spot.aspect } else { fw = w; fh = w / spot.aspect }
    // …scaled to cover the spot, as the card crops it.
    val k0 = max(spot.rect.width / fw, spot.rect.height / fh)
    val k = lerp(k0, 1f, p)
    scaleX = k
    scaleY = k
    translationX = (spot.rect.center.x - origin.x - w / 2) * (1 - p)
    translationY = (spot.rect.center.y - origin.y - h / 2) * (1 - p)
    // The spot's window opening up into the whole picture.
    val cw = lerp(spot.rect.width / k0, w, p)
    val ch = lerp(spot.rect.height / k0, h, p)
    val r = spot.radius / k0 * (1 - p)
    shape = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
            Outline.Rounded(RoundRect(Rect(Offset((w - cw) / 2, (h - ch) / 2), Size(cw, ch)), CornerRadius(r)))
    }
    clip = true
}
