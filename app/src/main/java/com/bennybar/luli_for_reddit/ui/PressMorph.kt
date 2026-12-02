package com.bennybar.luli_for_reddit.ui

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
    val corner by animateDpAsState(if (shown) pressed else rest, MaterialTheme.motionScheme.fastSpatialSpec(), label = "pressMorph")
    return corner
}

/** [pressMorphCorner] as an evenly rounded shape. */
@Composable
fun pressMorphShape(interaction: InteractionSource, rest: Dp, pressed: Dp = rest * PRESSED_CORNER): Shape =
    RoundedCornerShape(pressMorphCorner(interaction, rest, pressed))
