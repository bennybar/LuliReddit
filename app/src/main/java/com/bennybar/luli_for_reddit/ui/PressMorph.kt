package com.bennybar.luli_for_reddit.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/** How far a pressed control's corners go: about half, so it squares off but never fully (#361). */
const val PRESSED_CORNER = 0.5f

/**
 * M3 Expressive's press morph (#361): while [interaction] is pressed the corner goes from
 * [rest] toward square ([pressed]) and springs back on release. Only the pressed control
 * recomposes while it animates.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun pressMorphCorner(interaction: InteractionSource, rest: Dp, pressed: Dp = rest * PRESSED_CORNER): Dp {
    val isPressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (isPressed) pressed else rest, MaterialTheme.motionScheme.fastSpatialSpec(), label = "pressMorph")
    return corner
}

/** [pressMorphCorner] as an evenly rounded shape. */
@Composable
fun pressMorphShape(interaction: InteractionSource, rest: Dp, pressed: Dp = rest * PRESSED_CORNER): Shape =
    RoundedCornerShape(pressMorphCorner(interaction, rest, pressed))
