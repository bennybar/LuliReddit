package com.bennybar.luli_for_reddit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.app

/*
 * Users you've coloured (#406): their name on a pill of their colour in comments and
 * on posts, in a darker or lighter shade of it (#407). Set from their profile's ⋯, or a
 * comment's or post's ⋯ (Colour user).
 */

/** The colour you gave [username], or null. */
@Composable
fun userColor(username: String): Color? {
    val colors by app.userColors.colors.collectAsState()
    return colors[username.lowercase()]?.let(::rgbColor)
}

private fun rgbColor(rgb: Int) = Color(0xFF000000 or rgb.toLong())

/** The name on its pill: a darker shade of a light colour, a lighter one of a dark colour (#407). */
fun userPillText(c: Color): Color = if (c.luminance() > 0.4f) lerp(c, Color.Black, 0.7f) else lerp(c, Color.White, 0.85f)

/** A coloured user's name on its pill (give its text [userPillText]); unchanged for anyone else. */
fun Modifier.userPill(c: Color?): Modifier =
    if (c == null) this else this.clip(CircleShape).background(c).padding(horizontal = 6.dp)

private const val NAME_PILL = "userNamePill"

/** [name] in a line of text: on its pill when [c] is set (see [namePillContent]). */
fun AnnotatedString.Builder.appendName(name: String, c: Color?) {
    if (c == null) append(name) else appendInlineContent(NAME_PILL, name)
}

/** "[name][rest]" for "u/name · 3h" lines; give the Text [namePillContent] too. */
fun nameThen(name: String, rest: String, c: Color?): AnnotatedString = buildAnnotatedString {
    appendName(name, c)
    append(rest)
}

/**
 * The pill for a name added with [appendName] (#407): a slot in the line, sized to the
 * name, so the line still ends in "…" when it's long. [onClick]: the name's own tap.
 */
@Composable
fun namePillContent(name: String, c: Color?, fontSize: TextUnit, fontWeight: FontWeight? = null, onClick: (() -> Unit)? = null): Map<String, InlineTextContent> {
    if (c == null) return emptyMap()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = TextStyle(fontSize = fontSize, fontWeight = fontWeight)
    val width = remember(name, fontSize, fontWeight, density) {
        with(density) { (measurer.measure(name, style, maxLines = 1).size.width + 12.dp.toPx()).toSp() }
    }
    return mapOf(
        NAME_PILL to InlineTextContent(Placeholder(width, fontSize * 1.35f, PlaceholderVerticalAlign.TextCenter)) {
            Box(
                Modifier.fillMaxSize().clip(CircleShape).background(c)
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                // Its own line height, centred: the line's (often taller) one put the name low (#407).
                Text(
                    name,
                    color = userPillText(c),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    style = style.copy(
                        lineHeight = fontSize * 1.35f,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
                    ),
                )
            }
        },
    )
}

private val PRESETS = listOf(0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x00ACC1, 0x1E88E5, 0x5E35B1, 0xD81B60, 0x6D4C41, 0x757575)

private fun hsvRgb(h: Float, s: Float, v: Float): Int = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)) and 0xFFFFFF

private fun hsvOf(rgb: Int): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(rgb or 0xFF000000.toInt(), it) }

private fun hex(rgb: Int) = "%06X".format(rgb and 0xFFFFFF)

/** Colour u/[username]: a preset, any colour (shade square, hue bar, hex code), or Remove. Saved on the device. */
@OptIn(ExperimentalMaterial3Api::class)
suspend fun pickUserColor(username: String) {
    val current = app.userColors.colors.value[username.lowercase()]
    val picked = Overlays.show<Int> { done ->
        val cs = MaterialTheme.colorScheme
        val start = current ?: PRESETS[5]
        val hsv0 = remember { hsvOf(start) }
        var hue by remember { mutableFloatStateOf(hsv0[0]) }
        var sat by remember { mutableFloatStateOf(hsv0[1]) }
        var value by remember { mutableFloatStateOf(hsv0[2]) }
        var hexText by remember { mutableStateOf(hex(start)) }
        val pick = hsvRgb(hue, sat, value)
        fun setRgb(rgb: Int, fromHex: Boolean = false) {
            val h = hsvOf(rgb)
            // A grey has no hue: keep the bar where it is.
            if (h[1] > 0f) hue = h[0]
            sat = h[1]
            value = h[2]
            if (!fromHex) hexText = hex(rgb)
        }
        fun setHsv(h: Float = hue, s: Float = sat, v: Float = value) {
            hue = h; sat = s; value = v
            hexText = hex(hsvRgb(h, s, v))
        }
        ModalBottomSheet(onDismissRequest = { done(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 16.dp)) {
                Text("Colour u/$username", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Their name shows on this colour in comments and on posts. Only on this device.",
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                val c = rgbColor(pick)
                Text(
                    "u/$username",
                    Modifier.padding(vertical = 16.dp).userPill(c),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = userPillText(c),
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (rgb in PRESETS) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(rgbColor(rgb)).clickable { setRgb(rgb) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (pick == rgb) Icon(Icons.Rounded.Check, "Picked", tint = userPillText(rgbColor(rgb)))
                        }
                    }
                }
                Text("Any colour", Modifier.padding(top = 20.dp, bottom = 8.dp), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
                // Saturation across, brightness down, for the hue below.
                val pure = rgbColor(hsvRgb(hue, 1f, 1f))
                fun Offset.sv(w: Float, h: Float) = setHsv(s = (x / w).coerceIn(0f, 1f), v = 1f - (y / h).coerceIn(0f, 1f))
                Canvas(
                    Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(16.dp))
                        .pointerInput(Unit) { detectTapGestures { it.sv(size.width.toFloat(), size.height.toFloat()) } }
                        .pointerInput(Unit) { detectDragGestures { ch, _ -> ch.position.sv(size.width.toFloat(), size.height.toFloat()) } },
                ) {
                    drawRect(Brush.horizontalGradient(listOf(Color.White, pure)))
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                    val at = Offset(sat * size.width, (1f - value) * size.height)
                    drawCircle(Color.White, 10.dp.toPx(), at, style = Stroke(3.dp.toPx()))
                    drawCircle(Color.Black.copy(alpha = 0.4f), 12.dp.toPx(), at, style = Stroke(1.dp.toPx()))
                }
                fun Offset.hue(w: Float) = setHsv(h = (x / w).coerceIn(0f, 1f) * 360f)
                Canvas(
                    Modifier.padding(top = 12.dp).fillMaxWidth().height(28.dp).clip(CircleShape)
                        .pointerInput(Unit) { detectTapGestures { it.hue(size.width.toFloat()) } }
                        .pointerInput(Unit) { detectDragGestures { ch, _ -> ch.position.hue(size.width.toFloat()) } },
                ) {
                    drawRect(Brush.horizontalGradient((0..6).map { rgbColor(hsvRgb(it * 60f, 1f, 1f)) }))
                    drawCircle(Color.White, size.height / 2 - 3.dp.toPx(), Offset(hue / 360f * size.width, size.height / 2), style = Stroke(3.dp.toPx()))
                }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = hexText,
                        onValueChange = { t ->
                            val clean = t.removePrefix("#").filter { it.isLetterOrDigit() }.take(6).uppercase()
                            hexText = clean
                            if (clean.length == 6) clean.toIntOrNull(16)?.let { setRgb(it, fromHex = true) }
                        },
                        modifier = Modifier.width(160.dp),
                        label = { Text("Hex code") },
                        prefix = { Text("#") },
                        singleLine = true,
                        isError = hexText.length != 6 || hexText.toIntOrNull(16) == null,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, keyboardType = KeyboardType.Ascii),
                        shape = RoundedCornerShape(18.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(40.dp).clip(CircleShape).background(c))
                }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (current != null) OutlinedButton(onClick = { done(-1) }) { Text("Remove") }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { done(pick) }) { Text("Save") }
                }
            }
        }
    } ?: return
    app.userColors.set(username, picked.takeIf { it >= 0 })
}
