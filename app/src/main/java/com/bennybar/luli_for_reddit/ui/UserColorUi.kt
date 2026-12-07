package com.bennybar.luli_for_reddit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.app

/*
 * Users you've coloured (#406): their name on a pill of their colour in comments and
 * on posts. Set from their profile's ⋯ (Colour user).
 */

/** The colour you gave [username], or null. */
@Composable
fun userColor(username: String): Color? {
    val colors by app.userColors.colors.collectAsState()
    return colors[username.lowercase()]?.let(::rgbColor)
}

private fun rgbColor(rgb: Int) = Color(0xFF000000 or rgb.toLong())

/** Soft enough for the name's own colour to read on it, in light and dark themes. */
private fun pillFill(c: Color) = c.copy(alpha = 0.32f)

/** A coloured user's name on its pill; unchanged for anyone else. */
fun Modifier.userPill(c: Color?): Modifier =
    if (c == null) this else this.clip(CircleShape).background(pillFill(c)).padding(horizontal = 6.dp)

/** The same for a name inside a line of text (its background behind the name). */
fun userSpan(c: Color?): SpanStyle = if (c == null) SpanStyle() else SpanStyle(background = pillFill(c))

private val PRESETS = listOf(0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x00ACC1, 0x1E88E5, 0x5E35B1, 0xD81B60, 0x6D4C41, 0x757575)

private fun hueRgb(hue: Float): Int = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.75f, 0.9f)) and 0xFFFFFF

private fun hueOf(rgb: Int): Float = FloatArray(3).also { android.graphics.Color.colorToHSV(rgb or 0xFF000000.toInt(), it) }[0]

/** Colour u/[username]: a preset or any hue, or Remove. Saved on the device. */
@OptIn(ExperimentalMaterial3Api::class)
suspend fun pickUserColor(username: String) {
    val current = app.userColors.colors.value[username.lowercase()]
    val picked = Overlays.show<Int> { done ->
        val cs = MaterialTheme.colorScheme
        var pick by remember { mutableIntStateOf(current ?: PRESETS[5]) }
        var hue by remember { mutableFloatStateOf(hueOf(pick)) }
        ModalBottomSheet(onDismissRequest = { done(null) }) {
            Column(Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
                Text("Colour u/$username", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Their name shows on this colour in comments and on posts. Only on this device.",
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                Text(
                    "u/$username",
                    Modifier.padding(vertical = 16.dp).userPill(rgbColor(pick)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (rgb in PRESETS) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(rgbColor(rgb)).clickable {
                                pick = rgb
                                hue = hueOf(rgb)
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pick == rgb) Icon(Icons.Rounded.Check, "Picked", tint = Color.White)
                        }
                    }
                }
                Text("Any colour", Modifier.padding(top = 20.dp), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                // A hue slider over the rainbow it picks from.
                Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.fillMaxWidth().height(12.dp).clip(CircleShape)
                            .background(Brush.horizontalGradient((0..6).map { rgbColor(hueRgb(it * 60f)) })),
                    )
                    Slider(
                        value = hue,
                        onValueChange = {
                            hue = it
                            pick = hueRgb(it)
                        },
                        valueRange = 0f..360f,
                        colors = SliderDefaults.colors(
                            thumbColor = rgbColor(pick),
                            activeTrackColor = Color.Transparent,
                            inactiveTrackColor = Color.Transparent,
                        ),
                    )
                }
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (current != null) OutlinedButton(onClick = { done(-1) }) { Text("Remove") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { done(pick) }) { Text("Save") }
                }
            }
        }
    } ?: return
    app.userColors.set(username, picked.takeIf { it >= 0 })
}

/** "[name][rest]" with the name on its colour, for "u/name · 3h" lines. */
fun nameThen(name: String, rest: String, c: Color?): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        pushStyle(userSpan(c))
        append(name)
        pop()
        append(rest)
    }
