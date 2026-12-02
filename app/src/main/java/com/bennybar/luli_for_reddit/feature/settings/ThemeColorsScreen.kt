package com.bennybar.luli_for_reddit.feature.settings

import android.app.WallpaperManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.settings.ColorChoice
import com.bennybar.luli_for_reddit.settings.PaletteStyle
import com.bennybar.luli_for_reddit.settings.Settings
import com.bennybar.luli_for_reddit.settings.ThemeMode
import com.bennybar.luli_for_reddit.settings.colorChoice
import com.bennybar.luli_for_reddit.ui.theme.AppTheme
import com.bennybar.luli_for_reddit.ui.theme.isAppInDarkTheme
import kotlinx.coroutines.launch

/** The accent presets: Bloom lavender (the default) first. */
internal val ACCENT_SWATCHES = listOf(
    0xFF6750A4L, // Bloom lavender (default)
    0xFFEA4335L, // red
    0xFFFF7043L, // orange
    0xFFFFB300L, // amber
    0xFF34A853L, // green
    0xFF00897BL, // teal
    0xFF1E88E5L, // blue
    0xFF8E24AAL, // purple
    0xFFD81B60L, // pink
)

/** Settings → Theme & colours (#114): light or dark, the accent, the palette style, with a live preview. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeColorsScreen() {
    val nav = LocalNavigator.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Theme & colours") },
                navigationIcon = { IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            item("content") { ThemeColorsContent() }
        }
    }
}

/**
 * The page's controls, also the setup's Look step. Settings › Appearance shows the
 * same controls as rows of its own (#375), with its own sample post.
 */
@Composable
fun ThemeColorsContent(showPreview: Boolean = true) {
    val editingDark = remember { mutableStateOf<Boolean?>(null) }
    Column {
        if (showPreview) Box(Modifier.padding(horizontal = 16.dp)) { ThemePreview() }
        ThemeModeControls()
        ThemeAccentControls(editingDark)
    }
}

/** Light or dark, AMOLED black, and whether dark mode has colours of its own (#356). */
@Composable
fun ThemeModeControls() {
    val s by app.settings.state.collectAsStateWithLifecycle()
    val ctrl = app.settings
    Column(Modifier.padding(horizontal = 16.dp)) {
        Heading("Mode")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
            modes.forEachIndexed { i, (mode, label) ->
                SegmentedButton(
                    selected = s.themeMode == mode,
                    onClick = { ctrl.setThemeMode(mode) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                ) { Text(label) }
            }
        }
        SwitchTile("AMOLED black", AMOLED_SUBTITLE, Icons.Rounded.DarkMode, s.amoled, onChange = ctrl::setAmoled)
        SwitchTile("Different colours in dark mode", SEPARATE_DARK_SUBTITLE, Icons.Rounded.Contrast, s.separateDarkColors, onChange = ctrl::setSeparateDarkColors)
    }
}

internal const val AMOLED_SUBTITLE = "Pure black surfaces in dark mode"
internal const val SEPARATE_DARK_SUBTITLE = "Pick dark mode's colours on their own, like wallpaper colours in light and Monochrome in dark"

/**
 * Which mode's colours the accent and palette controls set (#356), and those setters.
 * [editingDark]: which mode they set, null until picked (the mode the app is in now);
 * kept by the caller so all the controls agree.
 */
internal class ColourTarget(
    val separate: Boolean,
    val editing: Boolean,
    val choice: ColorChoice,
    val swatchDark: Boolean,
    val seed: Long,
    val setDynamic: (Boolean) -> Unit,
    val setSeed: (Long) -> Unit,
    val setCustom: (Long) -> Unit,
    val setStyle: (PaletteStyle) -> Unit,
) {
    val accentHeading get() = if (!separate) "Accent colour" else if (editing) "Dark mode accent" else "Light mode accent"
    val paletteHeading get() = if (!separate) "Palette style" else if (editing) "Dark mode palette style" else "Light mode palette style"
}

@Composable
internal fun colourTarget(editingDark: MutableState<Boolean?>): ColourTarget {
    val s by app.settings.state.collectAsStateWithLifecycle()
    val ctrl = app.settings
    val dark = isAppInDarkTheme(s)
    val context = LocalContext.current
    // The wallpaper's main colour, for the style previews when its colours are on.
    val wallpaper = remember {
        runCatching { WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)?.primaryColor?.toArgb() }.getOrNull()
    }
    // "Different colours in dark mode" (#356): which mode's colours the controls pick,
    // shown in that mode's own swatches. Starts on the mode the app is in now.
    val editing = editingDark.value ?: dark
    val darkSet = s.separateDarkColors && editing
    val choice = s.colorChoice(darkSet)
    return ColourTarget(
        separate = s.separateDarkColors,
        editing = editing,
        choice = choice,
        swatchDark = if (s.separateDarkColors) editing else dark,
        seed = if (choice.useDynamicColor && wallpaper != null) wallpaper.toLong() and 0xFFFFFFFFL else choice.seedColor,
        setDynamic = if (darkSet) ctrl::setDarkUseDynamicColor else ctrl::setUseDynamicColor,
        setSeed = if (darkSet) ctrl::setDarkSeedColor else ctrl::setSeedColor,
        setCustom = if (darkSet) ctrl::setDarkCustomSeedColor else ctrl::setCustomSeedColor,
        setStyle = if (darkSet) ctrl::setDarkPaletteStyle else ctrl::setPaletteStyle,
    )
}

/**
 * The accent and the palette style; with "Different colours in dark mode", first the
 * Light mode / Dark mode switch they're for. Settings › Appearance shows each part as
 * a row of its own (#375); the theme page and setup show them together here.
 */
@Composable
fun ThemeAccentControls(editingDark: MutableState<Boolean?>) {
    val t = colourTarget(editingDark)
    Column(Modifier.padding(horizontal = 16.dp)) {
        if (t.separate) {
            // Which mode the accent and palette below are for.
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                listOf(false to "Light mode", true to "Dark mode").forEachIndexed { i, (isDark, label) ->
                    SegmentedButton(
                        selected = t.editing == isDark,
                        onClick = { editingDark.value = isDark },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(label) }
                }
            }
        }
        Heading(t.accentHeading)
        SwitchTile("Wallpaper colours", WALLPAPER_SUBTITLE, Icons.Rounded.Wallpaper, t.choice.useDynamicColor, onChange = t.setDynamic)
        if (!t.choice.useDynamicColor) ThemeAccentSwatches(editingDark, Modifier.padding(top = 4.dp))
        Heading(t.paletteHeading)
        ThemePaletteRow(editingDark)
    }
}

internal const val WALLPAPER_SUBTITLE = "Take the colours from your wallpaper"

/** The accent swatches, any colour (#84), and its hex code. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeAccentSwatches(editingDark: MutableState<Boolean?>, modifier: Modifier = Modifier) {
    val s by app.settings.state.collectAsStateWithLifecycle()
    val t = colourTarget(editingDark)
    val choice = t.choice
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    Column(modifier) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            for (c in ACCENT_SWATCHES) {
                SchemeSwatch(c, t.swatchDark, choice.paletteStyle, selected = choice.seedColor == c) { t.setSeed(c) }
            }
            // Any colour (#84): the last one picked, or a colour wheel until there is one.
            val custom = s.customSeedColor ?: choice.seedColor.takeIf { it !in ACCENT_SWATCHES }
            val customSelected = choice.seedColor !in ACCENT_SWATCHES
            val pick: () -> Unit = { scope.launch { pickCustomColor(custom ?: choice.seedColor)?.let(t.setCustom) } }
            if (custom != null) {
                Box(contentAlignment = Alignment.Center) {
                    SchemeSwatch(custom, t.swatchDark, choice.paletteStyle, selected = customSelected, onClick = pick)
                    if (!customSelected) Icon(Icons.Rounded.Colorize, "Custom colour", tint = Color.White)
                }
            } else {
                Box(
                    Modifier.size(56.dp).background(cs.surfaceContainerHighest, CircleShape).clickable(onClick = pick),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.Colorize, "Custom colour") }
            }
        }
        HexField(choice.seedColor) { t.setCustom(it) }
    }
}

/** How the colour spreads through the app, as Android's wallpaper styles. */
@Composable
fun ThemePaletteRow(editingDark: MutableState<Boolean?>) {
    val t = colourTarget(editingDark)
    Column {
        Text(
            "How the colour spreads through the app, as in Android's own wallpaper styles.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
            items(PaletteStyle.entries) { style ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp)) {
                    SchemeSwatch(t.seed, t.swatchDark, style, selected = t.choice.paletteStyle == style) { t.setStyle(style) }
                    Spacer(Modifier.height(6.dp))
                    Text(style.label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text,
        Modifier.padding(top = 22.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
}

/**
 * A colour as the scheme it makes, like Android's wallpaper styles: the top half its
 * primary, the bottom halves its secondary and tertiary. Ringed when it's the one in use.
 */
@Composable
private fun SchemeSwatch(seed: Long, dark: Boolean, style: PaletteStyle, selected: Boolean, size: Dp = 56.dp, onClick: () -> Unit) {
    val scheme = remember(seed, dark, style) { AppTheme.fromSeed(Color(seed.toInt()), dark, style) }
    val ring = MaterialTheme.colorScheme.onSurface
    Box(
        Modifier
            .size(size)
            .border(BorderStroke(if (selected) 3.dp else 0.dp, if (selected) ring else Color.Transparent), CircleShape)
            .padding(if (selected) 5.dp else 0.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2
            drawCircle(scheme.surfaceContainerHigh, r)
            drawArc(scheme.primary, 180f, 180f, true, Offset.Zero, Size(r * 2, r * 2))
            drawArc(scheme.secondary, 90f, 90f, true, Offset.Zero, Size(r * 2, r * 2))
            drawArc(scheme.tertiary, 0f, 90f, true, Offset.Zero, Size(r * 2, r * 2))
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = if (scheme.primary.luminance() > 0.5f) Color.Black else Color.White)
    }
}

/** Type a colour as #RRGGBB (#114); a full, valid one is applied at once. */
@Composable
private fun HexField(seed: Long, onColor: (Long) -> Unit) {
    fun hexOf(c: Long) = "#%06X".format(c and 0xFFFFFF)
    var text by remember { mutableStateOf(hexOf(seed)) }
    // Follow a swatch picked above, unless the field already says that colour.
    LaunchedEffect(seed) { if (parseHex(text) != seed) text = hexOf(seed) }
    OutlinedTextField(
        value = text,
        onValueChange = { v ->
            text = v.take(7)
            parseHex(text)?.let { if (it != seed) onColor(it) }
        },
        label = { Text("Hex colour") },
        singleLine = true,
        isError = text.length == 7 && parseHex(text) == null,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        shape = RoundedCornerShape(18.dp),
    )
}

/** "#RRGGBB" (or without the #) as an opaque ARGB colour; null unless it's exactly that. */
internal fun parseHex(text: String): Long? {
    val h = text.trim().removePrefix("#")
    if (h.length != 6 || !h.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return 0xFF000000L or h.toLong(16)
}

/** A small post in the colours being picked, so a choice shows before it's made elsewhere. */
@Composable
private fun ThemePreview() {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(cs.surfaceContainerLow, RoundedCornerShape(28.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).background(cs.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text("r", color = cs.onPrimaryContainer, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("r/earthporn", style = MaterialTheme.typography.labelLarge)
                Text("5h", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            Text(
                "OC",
                Modifier.background(cs.tertiaryContainer, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                color = cs.onTertiaryContainer,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Morning fog over the lake, after a week of rain", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(72.dp).background(cs.secondaryContainer, RoundedCornerShape(16.dp)))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = {}, contentPadding = PaddingValues(horizontal = 14.dp)) {
                Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("4.2k")
            }
            FilledTonalButton(onClick = {}) { Text("Comments") }
        }
    }
}

/** "Follow system · Lavender · Tonal spot": the Settings row's summary. */
internal fun themeSummary(s: Settings): String {
    val mode = when (s.themeMode) {
        ThemeMode.SYSTEM -> "Follow system"
        ThemeMode.LIGHT -> "Light"
        ThemeMode.DARK -> "Dark"
    }
    fun colours(c: ColorChoice) =
        "${if (c.useDynamicColor) "Wallpaper colours" else "#%06X".format(c.seedColor and 0xFFFFFF)} · ${c.paletteStyle.label}"
    val light = colours(s.colorChoice(false))
    // Dark mode's own colours (#356) after light mode's.
    return if (s.separateDarkColors) "$mode · $light · Dark: ${colours(s.colorChoice(true))}" else "$mode · $light"
}
