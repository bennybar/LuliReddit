package com.bennybar.luli_for_reddit.feature.settings

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bennybar.luli_for_reddit.ui.groupRowClip
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** [this] with the item at [from] moved to [to]. */
internal fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().apply { add(to, removeAt(from)) }

/**
 * Where a row dragged [offset] px from its place [from] would land: past each neighbour once
 * it covers half of it. [heights] of the rows, [gap] between them.
 */
internal fun dropIndex(from: Int, offset: Float, heights: List<Int>, gap: Float): Int {
    var to = from
    var edge = 0f
    if (offset > 0) {
        while (to < heights.lastIndex && offset > edge + (heights[to + 1] + gap) / 2) edge += heights[++to] + gap
    } else {
        while (to > 0 && -offset > edge + (heights[to - 1] + gap) / 2) edge += heights[--to] + gap
    }
    return to
}

/**
 * A connected group of rows put in order by dragging the handle [row] is given (#556): the
 * dragged row lifts, the others make room, and [onChange] gets the new order when it's let go.
 * Screen readers get Move up and Move down on the handle.
 */
@Composable
internal fun <T> ReorderGroup(items: List<T>, id: (T) -> Any, onChange: (List<T>) -> Unit, row: @Composable (T, handle: @Composable () -> Unit) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val gap = with(LocalDensity.current) { 2.dp.toPx() }
    // Its own copy, so a dropped row is in its new place at once, not when the setting comes back.
    var order by remember { mutableStateOf(items) }
    LaunchedEffect(items) { order = items }
    val change by rememberUpdatedState(onChange)
    val heights = remember { mutableStateMapOf<Any, Int>() }
    var dragged by remember { mutableStateOf<Any?>(null) } // until it has settled
    var holding by remember { mutableStateOf(false) }
    var target by remember { mutableIntStateOf(0) }
    var offset by remember { mutableFloatStateOf(0f) }
    val settling = remember { arrayOfNulls<Job>(1) }

    fun move(from: Int, to: Int) {
        order = order.moved(from, to)
        change(order)
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        order.forEachIndexed { i, item ->
            val k = id(item)
            key(k) {
                val lifted = dragged == k
                val from = order.indexOfFirst { id(it) == dragged }
                // Making room for the dragged row. Let go, every row is in its real place.
                val shift = if (!holding || lifted) 0f else {
                    val space = (heights[dragged] ?: 0) + gap
                    val to = if (i in (from + 1)..target) -space else if (i in target until from) space else 0f
                    animateFloatAsState(to, label = "makeRoom").value
                }
                val out by animateFloatAsState(if (lifted) 1f else 0f, label = "lift")
                Box(
                    Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer { translationY = if (lifted) offset else shift }
                        .onSizeChanged { heights[k] = it.height }
                        .groupRowClip(i == 0, i == order.lastIndex, topOut = { out }, bottomOut = { out })
                        .background(if (lifted) cs.surfaceContainerHighest else cs.surfaceContainerHigh),
                ) {
                    row(item) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .pointerInput(k) {
                                    fun drop() {
                                        val at = order.indexOfFirst { id(it) == k }
                                        val to = target
                                        // The same spot on screen, counted from its new place.
                                        val passed = if (to > at) (at + 1..to) else (to until at)
                                        val jump = passed.sumOf { ((heights[id(order[it])] ?: 0) + gap).toDouble() }.toFloat()
                                        holding = false
                                        if (to != at) move(at, to)
                                        offset -= if (to > at) jump else -jump
                                        settling[0] = scope.launch {
                                            animate(offset, 0f) { v, _ -> offset = v }
                                            dragged = null
                                        }
                                    }
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            settling[0]?.cancel()
                                            offset = 0f
                                            target = order.indexOfFirst { id(it) == k }
                                            dragged = k
                                            holding = true
                                            haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                                        },
                                        onDragEnd = ::drop,
                                        onDragCancel = ::drop,
                                    ) { change, by ->
                                        change.consume()
                                        offset += by
                                        val to = dropIndex(order.indexOfFirst { id(it) == k }, offset, order.map { heights[id(it)] ?: 0 }, gap)
                                        if (to != target) {
                                            target = to
                                            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                        }
                                    }
                                }
                                .semantics {
                                    customActions = listOfNotNull(
                                        if (i > 0) CustomAccessibilityAction("Move up") { move(i, i - 1); true } else null,
                                        if (i < order.lastIndex) CustomAccessibilityAction("Move down") { move(i, i + 1); true } else null,
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.DragHandle, "Reorder", tint = cs.onSurfaceVariant) }
                    }
                }
            }
        }
    }
}
