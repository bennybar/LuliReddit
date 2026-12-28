package com.bennybar.luli_for_reddit.feature.post

import com.bennybar.luli_for_reddit.feature.feed.roundedWhileOut
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bennybar.luli_for_reddit.feature.feed.SwipeBackground
import com.bennybar.luli_for_reddit.feature.feed.detectSwipeDrags
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * How far the row being swiped has come loose from its neighbours (#331): 0 at rest,
 * 1 while dragged. A Calm thread row reads it (in the draw phase) to open small gaps
 * above and below its slice of the container and round its corners, so the slice
 * slides out like a card of its own and re-joins when it springs back.
 */
val LocalSwipeDetach = compositionLocalOf<() -> Float> { { 0f } }

/**
 * Which row of a list is swiped out of its Calm thread, and how far (0 to 1), so the rows
 * either side can round the corners that face it (#339). One per comment list.
 */
@Stable
class SwipeDetachState {
    private var key by mutableStateOf<String?>(null)
    private var amount by mutableFloatStateOf(0f)

    /** How far the row [k] is out; 0 for any other. Read it in the draw phase. */
    fun of(k: String?): Float = if (k != null && k == key) amount else 0f

    internal fun set(k: String, v: Float) {
        if (v > 0f) {
            key = k
            amount = v
        } else if (key == k) {
            key = null
            amount = 0f
        }
    }
}

val LocalSwipeDetachState = staticCompositionLocalOf<SwipeDetachState?> { null }

/** One side of a swipe: what it shows while dragging, and what it does. */
@Immutable
class SwipeSpec(val icon: ImageVector, val color: Color, val onTrigger: () -> Unit)

/**
 * Wraps [content] with horizontal swipe actions. [start] fires when swiping
 * from the start edge toward the end (rightward in left-to-right languages,
 * leftward in Hebrew/Arabic), [end] the other way. A null side does nothing.
 * Reveals the action's pill as you drag and fires on release past the
 * threshold. [content] slides whole, its card with it; a Calm row's slice of
 * its thread container comes loose first ([LocalSwipeDetach]), and with a
 * [detachKey] its neighbours hear of it too ([LocalSwipeDetachState]). One with a
 * margin around its card passes it as [actionInset]. [corner]: how round a connected
 * group's row gets as it comes out of the group.
 */
@Composable
fun SwipeActions(
    enabled: Boolean,
    start: SwipeSpec?,
    end: SwipeSpec?,
    modifier: Modifier = Modifier,
    actionInset: PaddingValues = PaddingValues(0.dp),
    detachKey: String? = null,
    corner: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    if (!enabled || (start == null && end == null)) {
        Box(modifier) { content() }
        return
    }
    val density = LocalDensity.current
    val threshold = with(density) { 64.dp.toPx() }
    // Far enough for the pill to take real space, with the row still in view.
    val maxDrag = LocalWindowInfo.current.containerSize.width * 0.45f
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val startSpec by rememberUpdatedState(start)
    val endSpec by rememberUpdatedState(end)
    var dx by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    var settling by remember { mutableStateOf<Job?>(null) }
    val detach = remember { Animatable(0f) }
    val detached = remember(detach) { { detach.value } }
    val neighbours = LocalSwipeDetachState.current
    val key by rememberUpdatedState(detachKey)
    // Scrolled away mid-animation: its neighbours mustn't stay rounded.
    DisposableEffect(neighbours) { onDispose { key?.let { neighbours?.set(it, 0f) } } }

    /** Moves the row's detach to [target], telling its neighbours as it goes. */
    suspend fun detachTo(target: Float, spec: AnimationSpec<Float>) {
        detach.animateTo(target, spec) { key?.let { neighbours?.set(it, value) } }
    }

    /**
     * Springs the row back into place, the pill closing behind it, and re-joins it as it
     * lands: about a quarter second in all, with no bounce (#339; it took about a second).
     */
    fun settle() {
        settling = scope.launch {
            launch { detachTo(0f, tween(durationMillis = 140, delayMillis = 110)) }
            animate(dx, 0f, animationSpec = spring(stiffness = Spring.StiffnessMedium)) { v, _ -> dx = v }
        }
    }

    /** The action for a drag of [d]: rightward is "start" in LTR, "end" in RTL. */
    fun specFor(d: Float) = if ((d > 0) != rtl) startSpec else endSpec

    Box(
        modifier.pointerInput(rtl, maxDrag) {
            var fired = false
            detectSwipeDrags(
                onDragStart = {
                    settling?.cancel()
                    scope.launch { detachTo(1f, tween(160)) }
                },
                onDragEnd = {
                    if (abs(dx) >= threshold) specFor(dx)?.onTrigger?.invoke()
                    settle()
                    fired = false
                },
                onDragCancel = {
                    settle()
                    fired = false
                },
            ) { change, amount ->
                val next = (dx + amount).coerceIn(-maxDrag, maxDrag)
                // A side with no action doesn't move.
                if (specFor(next) == null && next != 0f) return@detectSwipeDrags
                change.consume()
                dx = next
                if (!fired && abs(dx) >= threshold) {
                    fired = true
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                } else if (fired && abs(dx) < threshold) {
                    fired = false
                }
            }
        },
    ) {
        val spec = if (dx == 0f) null else specFor(dx)
        if (spec != null && abs(dx) > 2f) {
            SwipeBackground(spec.icon, spec.color, dx, threshold, abs(dx) >= threshold, actionInset)
        }
        Box(Modifier.absoluteOffset { IntOffset(dx.roundToInt(), 0) }.roundedWhileOut(corner) { dx }) {
            CompositionLocalProvider(LocalSwipeDetach provides detached) { content() }
        }
    }
}
