package com.bennybar.luli_for_reddit.ui

import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * An on/off icon (save, favourite…) as a real Material 3 toggle: screen
 * readers hear its state, and its shape changes with it (round → squarer
 * when on). [tonal]: on a filled tonal container, for filters.
 */
@Composable
fun ToggleIcon(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    on: ImageVector,
    off: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    tonal: Boolean = false,
) {
    if (tonal) {
        FilledTonalIconToggleButton(checked, onCheckedChange, shapes = IconButtonDefaults.toggleableShapes(), modifier = modifier) {
            Icon(if (checked) on else off, description)
        }
    } else {
        IconToggleButton(checked, onCheckedChange, shapes = IconButtonDefaults.toggleableShapes(), modifier = modifier) {
            Icon(if (checked) on else off, description)
        }
    }
}

/** A switch's thumb: a tick when on, a cross when off (Material 3 Expressive). */
fun switchThumb(checked: Boolean): @Composable () -> Unit = {
    val cs = MaterialTheme.colorScheme
    // The tick is drawn in onPrimaryContainer on an onPrimary thumb. In the Monochrome palette
    // those two are the same white (light) or near-black (dark), so the tick vanished (#352):
    // then it takes the track's colour, which the thumb is made to stand out from.
    val tint = if (checked && tickHidden(cs.onPrimaryContainer, cs.onPrimary)) cs.primary else LocalContentColor.current
    Icon(if (checked) Icons.Rounded.Check else Icons.Rounded.Close, null, Modifier.size(SwitchDefaults.IconSize), tint = tint)
}

/** Too little contrast between the tick and its thumb to read it (WCAG ratio under 3). */
internal fun tickHidden(tick: Color, thumb: Color): Boolean {
    val a = tick.luminance() + 0.05f
    val b = thumb.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b) < 3f
}
