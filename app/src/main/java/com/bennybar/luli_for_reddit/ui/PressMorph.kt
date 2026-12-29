package com.bennybar.luli_for_reddit.ui

import androidx.compose.ui.unit.lerp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.interaction.MutableInteractionSource
import android.os.SystemClock
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** How far a pressed control's corners go: about half, so it squares off but never fully (#361). */
const val PRESSED_CORNER = 0.5f

/**
 * The least time a tap shows as pressed (#376). In a scrolling list Compose reports a
 * quick tap's press only as the finger lifts, right before its release, so without
 * this the morph never got a frame: only a long press showed it.
 */
const val MIN_PRESS_SHOWN_MS = 160L

/** How much longer a press released at [releasedAt] (started at [pressedAt]) stays shown. */
internal fun pressHoldMillis(pressedAt: Long, releasedAt: Long, min: Long = MIN_PRESS_SHOWN_MS): Long =
    (min - (releasedAt - pressedAt)).coerceIn(0, min)

/**
 * M3 Expressive's press morph (#361): while [interaction] is pressed the corner goes from
 * [rest] toward square ([pressed]) and springs back on release. A tap stays pressed for
 * at least [MIN_PRESS_SHOWN_MS] so it's seen; a press cancelled by a scroll lets go at
 * once. The tap's action isn't delayed. Only the pressed control recomposes while it animates.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun pressMorphCorner(interaction: InteractionSource, rest: Dp, pressed: Dp = rest * PRESSED_CORNER): Dp {
    val corner by animateDpAsState(if (pressShown(interaction)) pressed else rest, MaterialTheme.motionScheme.fastSpatialSpec(), label = "pressMorph")
    return corner
}

/**
 * Whether [interaction] shows as pressed: as `collectIsPressedAsState`, but a tap stays
 * pressed for at least [MIN_PRESS_SHOWN_MS] (#376), so a quick one is seen too.
 */
@Composable
fun pressShown(interaction: InteractionSource): Boolean {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(interaction) {
        coroutineScope {
            var pressedAt = 0L
            var letGo: Job? = null
            interaction.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        letGo?.cancel()
                        pressedAt = SystemClock.uptimeMillis()
                        shown = true
                    }
                    is PressInteraction.Release -> {
                        letGo?.cancel()
                        val hold = pressHoldMillis(pressedAt, SystemClock.uptimeMillis())
                        letGo = launch {
                            delay(hold)
                            shown = false
                        }
                    }
                    is PressInteraction.Cancel -> {
                        letGo?.cancel()
                        shown = false
                    }
                }
            }
        }
    }
    return shown
}

/** [pressMorphCorner] as an evenly rounded shape. */
@Composable
fun pressMorphShape(interaction: InteractionSource, rest: Dp, pressed: Dp = rest * PRESSED_CORNER): Shape =
    RoundedCornerShape(pressMorphCorner(interaction, rest, pressed))

/**
 * A row of a connected group (Settings, Inbox, History, Drafts, Explore, Search…): its outer
 * corners round only where the group starts ([first]) or ends ([last]). Pressed, its inner
 * corners round out like the group's outer ones (M3 Expressive, #392).
 */
@Composable
fun Modifier.groupRowClip(
    first: Boolean, last: Boolean, outer: Dp = 24.dp, inner: Dp = 4.dp,
    // How far a swipe has rounded its top and bottom out, 0 to 1 (#543): read as it's drawn.
    topOut: () -> Float = { 0f }, bottomOut: () -> Float = { 0f },
): Modifier {
    val press = remember { MutableInteractionSource() }
    val c = pressMorphCorner(press, rest = inner, pressed = outer)
    val top = if (first) outer else c
    val bottom = if (last) outer else c
    return watchPress(press).graphicsLayer {
        val t = lerp(top, outer, topOut())
        val b = lerp(bottom, outer, bottomOut())
        shape = RoundedCornerShape(t, t, b, b)
        clip = true
    }
}

/**
 * Feeds a row's presses into [interaction], whatever control inside takes the tap
 * (#392): it only watches. As a click in a scrolling list does, a touch that turns into a
 * scroll within 100 ms never shows as pressed.
 */
fun Modifier.watchPress(interaction: MutableInteractionSource): Modifier = pointerInput(interaction) {
    // How a touch ends: lifted, or taken by a scroll (or gone).
    suspend fun AwaitPointerEventScope.end(id: PointerId): Boolean {
        while (true) {
            val c = awaitPointerEvent(PointerEventPass.Final).changes.firstOrNull { it.id == id } ?: return false
            if (!c.pressed) return true
            // The touch's own down comes by here too, taken by the row's control: not a scroll.
            if (c.isConsumed && !c.changedToDownIgnoreConsumed()) return false
        }
    }
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val early = withTimeoutOrNull(100L) { end(down.id) }
        if (early == false) return@awaitEachGesture
        val press = PressInteraction.Press(down.position)
        interaction.tryEmit(press)
        val lifted = early ?: end(down.id)
        interaction.tryEmit(if (lifted) PressInteraction.Release(press) else PressInteraction.Cancel(press))
    }
}

/** A button's press morph (#404): give the button [source] as its interactionSource and [shape] as its shape. */
class PressShape(val source: MutableInteractionSource, val shape: Shape)

/** [PressShape] for a button whose corners are [rest] (half its height for a round one). */
@Composable
fun rememberPressShape(rest: Dp): PressShape {
    val source = remember { MutableInteractionSource() }
    return PressShape(source, pressMorphShape(source, rest))
}
