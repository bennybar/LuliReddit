package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.ui.pressMorphCorner
import com.bennybar.luli_for_reddit.ui.PRESSED_CORNER
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.Outline
import androidx.compose.material3.ripple
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.bennybar.luli_for_reddit.feature.post.voteGlow
import com.bennybar.luli_for_reddit.ui.SearchIcon
import androidx.compose.material3.IconButtonDefaults
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.bennybar.luli_for_reddit.feature.home.LocalSideBar
import com.bennybar.luli_for_reddit.feature.home.SideBarButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.size.Dimension
import coil3.size.Size
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.settings.TopBarMode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// Shared Material 3 "Bloom" building blocks for the feed / home screens
// (the Flutter theme's component overrides: framed filled cards radius 28,
// stadium chips/buttons, pill search fields, flat surface app bars).

val BloomCardShape = RoundedCornerShape(28.dp)

/**
 * A Bloom card: filled `surfaceContainerLow`, radius 28, no elevation, with
 * optional tap / long-press (the whole card is the ink target).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BloomCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = BloomCardShape,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    // Your vote's glow from the top end corner (#173), as on comments.
    glow: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val clickable = onClick != null || onLongClick != null
    // Pressed or long-pressed, a card's corners square off partway (M3 Expressive, #392).
    val press = remember { MutableInteractionSource() }
    val k = if (clickable) pressMorphCorner(press, rest = 1.dp, pressed = PRESSED_CORNER.dp).value else 1f
    val drawn = if (k == 1f) shape else remember(shape, k) { ScaledCornerShape(shape, k) }
    var m = modifier.clip(drawn).background(color).voteGlow(glow, rtl)
    if (clickable) {
        m = m.combinedClickable(interactionSource = press, indication = ripple(), onClick = { onClick?.invoke() }, onLongClick = onLongClick)
    }
    Column(m, content = content)
}

/** [base] with each corner's radius times [k] (a press morph on any rounded card). */
private class ScaledCornerShape(private val base: RoundedCornerShape, private val k: Float) : Shape {
    override fun createOutline(size: androidx.compose.ui.geometry.Size, layoutDirection: LayoutDirection, density: Density): Outline {
        fun r(c: CornerSize) = c.toPx(size, density) * k
        return RoundedCornerShape(r(base.topStart), r(base.topEnd), r(base.bottomEnd), r(base.bottomStart))
            .createOutline(size, layoutDirection, density)
    }
}

/**
 * Flutter's GlassSurface on Android: a solid Material surface
 * (`surfaceContainerHigh` unless [color] is given), clipped to [shape].
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    color: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    content: @Composable () -> Unit,
) {
    Surface(modifier, shape = shape, color = color, content = content)
}

/**
 * Ignores pointer input for a short window after it first appears, so the
 * gesture that opened a sheet (a tap or a press-and-hold) can't "fall
 * through" and trigger the item under the finger.
 */
@Composable
fun TapGuard(durationMs: Long = 300, content: @Composable () -> Unit) {
    var ignore by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(durationMs)
        ignore = false
    }
    Box(
        if (!ignore) Modifier else Modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                }
            }
        },
    ) { content() }
}

/**
 * Pixel width to decode full-width feed images at: the screen's width.
 * Without it every image decodes at its source size (a direct i.redd.it link
 * can be 4000px wide for a card a tenth of that), which drops frames while
 * scrolling and evicts the rest of the image cache.
 */
@Composable
fun feedDecodeWidth(): Int {
    val density = LocalDensity.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    return remember(density, widthDp) { (widthDp * density.density).toInt().coerceAtLeast(1) }
}

/** A Coil request for [url] decoded at most [widthPx] wide (never upscaled). */
@Composable
fun rememberSizedRequest(url: String?, widthPx: Int, standIn: String? = null): ImageRequest? {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(url, widthPx, standIn) {
        url?.let {
            ImageRequest.Builder(context).data(it).size(Size(Dimension(widthPx), Dimension.Undefined))
                // [standIn]: an image already in memory (the Reddit Home card's photo while the
                // full post's copy loads), shown until [url] is ready and cross-faded, never a
                // blank. Without transformations Coil keys memory by the URL alone.
                .apply { if (standIn != null && standIn != it) placeholderMemoryCacheKey(standIn) }
                .build()
        }
    }
}

/**
 * A Coil request for [url] decoded to cover a [widthPx] × [heightPx] box (cropped to it).
 * A subreddit banner is far wider than its box: decoded to the width alone, too few rows
 * were left for the box's height and it was stretched blurry (Reddit feedback, r/Howtomen).
 */
@Composable
fun rememberCoverRequest(url: String?, widthPx: Int, heightPx: Int): ImageRequest? {
    val context = androidx.compose.ui.platform.LocalContext.current
    return remember(url, widthPx, heightPx) {
        url?.let { ImageRequest.Builder(context).data(it).size(widthPx, heightPx).scale(coil3.size.Scale.FILL).build() }
    }
}

/** Haptics with Flutter's Android mapping (HapticFeedback.* → View constants). */
object Haptics {
    fun medium(view: View) = view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    fun selection(view: View) = view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
}

@Composable
fun rememberView(): View = LocalView.current

// The comment author dots' palette: mid tones that carry white text in light and dark.
private val avatarPalette = listOf(
    Color(0xFF7C5CE0),
    Color(0xFF4FA89B),
    Color(0xFFC77E4A),
    Color(0xFFC46A96),
    Color(0xFF5B82CE),
    Color(0xFF5FA85A),
)

/** A colour picked from [name] by a stable hash, so a name keeps its colour everywhere. */
fun avatarColor(name: String): Color {
    var h = 0
    for (ch in name) h = (h * 31 + ch.code) and 0x7fffffff
    return avatarPalette[h % avatarPalette.size]
}

/**
 * A placeholder's colours (#168), like WhatsApp's: [name]'s colour faint behind its
 * letter in a deeper shade, and in a dark theme deep behind a lighter letter.
 */
@Composable
fun avatarTones(name: String): Pair<Color, Color> {
    val c = avatarColor(name)
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(c, Color.Black, 0.6f) to lerp(c, Color.White, 0.55f)
    else lerp(c, Color.White, 0.8f) to lerp(c, Color.Black, 0.3f)
}

/**
 * Circle avatar showing [imageUrl] or the first letter of [name]. The letter sits
 * on a colour picked from the name (#105, softened in #168), so subreddits and users
 * without an icon still stand apart; [container] backs the image while it loads.
 */
@Composable
fun LetterAvatar(
    name: String,
    size: Dp,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    imageUrl: String? = null,
    fontSize: androidx.compose.ui.unit.TextUnit = (size.value * 0.42f).sp,
    shape: androidx.compose.ui.graphics.Shape = CircleShape,
) {
    val letter = imageUrl == null && name.isNotEmpty()
    val (tone, onTone) = avatarTones(name)
    Box(
        modifier.size(size).clip(shape).background(if (letter) tone else container),
        contentAlignment = Alignment.Center,
    ) {
        if (imageUrl != null) {
            val px = with(LocalDensity.current) { size.roundToPx() }
            val context = androidx.compose.ui.platform.LocalContext.current
            // Always a still image: some subreddit icons are animated GIFs,
            // and every animated avatar redraws the list on its own 25–33fps
            // clock, out of step with the scroll, which drops frames.
            // The icon this avatar last showed: when its URL changes for the same owner (a
            // Home card's icon once the full post comes), it stays until the new one is in.
            // A list row reused for another post starts afresh, so it's never another's icon.
            var shown by remember { mutableStateOf<String?>(null) }
            val request = remember(imageUrl, px) {
                ImageRequest.Builder(context).data(imageUrl)
                    .size(Size(Dimension(px * 2), Dimension.Undefined))
                    .decoderFactory(coil3.decode.BitmapFactoryDecoder.Factory())
                    .memoryCacheKeyExtra("still", "1")
                    .apply { shown?.takeIf { it != imageUrl }?.let { placeholderMemoryCacheKey(coil3.memory.MemoryCache.Key(it, mapOf("still" to "1"))) } }
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.size(size),
                onSuccess = { shown = imageUrl },
            )
        } else {
            Text(
                if (name.isNotEmpty()) name.first().uppercase() else "?",
                color = if (letter) onTone else content,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
            )
        }
    }
}

/** Primary-coloured section label ("Favorites", "Custom feeds", …). */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        title,
        modifier,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
    )
}

/** Flat Bloom app bar: surface background, headlineSmall w700 title, back arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloomTopBar(
    title: String,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    titleContent: (@Composable () -> Unit)? = null,
    showBack: Boolean = true,
    // In place of ☰ / ←, e.g. a selection's × (#180): it lines up where they sit.
    navigation: (@Composable () -> Unit)? = null,
    // The page's big header (#247, see rememberPageHeader): the title starts big under the
    // buttons and folds into the bar, as on the tabs.
    collapsing: CollapsingTitle? = null,
    // The page's search in the bar (#247, WhatsApp's): a 🔍 among the actions that opens a
    // field across the bar, in place of a full-width box under the title.
    search: BarSearch? = null,
) {
    if (search == null) {
        BloomTopBarRow(title, actions, titleContent, showBack, navigation, collapsing)
        return
    }
    androidx.activity.compose.BackHandler(enabled = search.open) { search.close() }
    // Folded while searching, and kept so: a short result list is "at the top" too (#423).
    LaunchedEffect(search.open, collapsing) {
        collapsing?.held = search.open
        if (search.open) collapsing?.fold()
    }
    // Settings › Top bar › Full: the page's bar is the tabs' Full one (#285), a round search
    // bar between the ☰ / ← and the page's buttons, in place of its title.
    val full = collapsing == null && titleContent == null &&
        app.settings.state.collectAsStateWithLifecycle().value.topBarMode == TopBarMode.FULL
    Box {
        if (full) {
            FullSearchBar(
                search.placeholder,
                onClick = { search.open = true },
                pillModifier = Modifier.onGloballyPositioned { search.origin = it.boundsInRoot() },
                showBack = showBack,
                navigation = navigation,
                actions = actions,
            )
        } else {
            BloomTopBarRow(title, {
                IconButton(
                    onClick = { search.open = true },
                    // Where the field grows from (#285).
                    modifier = Modifier.onGloballyPositioned { search.origin = it.boundsInRoot() },
                    shapes = IconButtonDefaults.shapes(),
                ) { Icon(SearchIcon, search.placeholder) }
                actions()
            }, titleContent, showBack, navigation, collapsing)
        }
        BarSearchRow(search, collapsing != null, full)
    }
}

/**
 * The Full bar on a page (#285): its ☰ / ←, the round search bar as the tabs' with
 * [placeholder] in the middle ([pillModifier] on the bar, [textModifier] on its words), and
 * the page's buttons.
 */
@Composable
fun FullSearchBar(
    placeholder: String,
    onClick: () -> Unit,
    pillModifier: Modifier = Modifier,
    textModifier: Modifier = Modifier,
    showBack: Boolean = true,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(cs.surface)
            .windowInsetsPadding(TopAppBarDefaults.windowInsets.add(WindowInsets(top = 2.dp)))
            .height(64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (navigation != null) navigation()
        else if (showBack && LocalSideBar.current != null) SideBarButton()
        else if (showBack) IconButton(onClick = { nav.pop() }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        Surface(
            Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
                .height(56.dp)
                .then(pillModifier),
            shape = CircleShape,
            color = cs.surfaceContainerHigh,
        ) {
            Box(Modifier.fillMaxSize().clickable(onClickLabel = placeholder, onClick = onClick), contentAlignment = Alignment.Center) {
                Text(placeholder, textModifier, color = cs.onSurfaceVariant, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

/**
 * A page's search in its top bar (#247): [open] while its field shows across the bar,
 * [query] the page's own filter text, cleared on close.
 */
@androidx.compose.runtime.Stable
class BarSearch internal constructor(
    val placeholder: String,
    private val queryState: androidx.compose.runtime.MutableState<String>,
    private val openState: androidx.compose.runtime.MutableState<Boolean>,
) {
    var open: Boolean
        get() = openState.value
        set(v) { openState.value = v }
    var query: String
        get() = queryState.value
        set(v) { queryState.value = v }

    /** The 🔍 (or the Full bar's search bar), in the window: where the field grows from (#285). */
    internal var origin by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)

    /** The keyboard's search key; a page's own buttons after the field, e.g. a thread's 2/5 ↑ ↓ (#341). */
    internal var onSearch: (() -> Unit)? = null
    internal var trailing: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null

    fun close() {
        open = false
        query = ""
    }
}

/**
 * [query] is the page's filter text; the field stays open across a rotation while it has some.
 * [onSearch] runs on the keyboard's search key, [trailing] sits after the field.
 */
@Composable
fun rememberBarSearch(
    placeholder: String,
    query: androidx.compose.runtime.MutableState<String>,
    onSearch: (() -> Unit)? = null,
    trailing: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
): BarSearch {
    val open = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(query.value.isNotEmpty()) }
    return remember(placeholder, query, open) { BarSearch(placeholder, query, open) }.also {
        it.onSearch = onSearch
        it.trailing = trailing
    }
}

/**
 * The field across the bar's button row, as WhatsApp's (#285): a filled pill with its ←
 * inside, growing out of the 🔍 where it is (or the Full bar's search bar, [full]) and
 * shrinking back into it.
 */
@Composable
private fun BarSearchRow(search: BarSearch, collapsing: Boolean, full: Boolean) {
    val cs = MaterialTheme.colorScheme
    val p by androidx.compose.animation.core.animateFloatAsState(
        if (search.open) 1f else 0f,
        androidx.compose.animation.core.tween(300, easing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)),
        label = "barSearch",
    )
    if (!search.open && p == 0f) return
    val row = if (collapsing) {
        // As CollapsingTitleBar's row: 10dp under the status bar, 48dp tall, and 8dp more
        // of the bar's colour under the field, so the list doesn't run up against it (#409).
        Modifier.statusBarsPadding().padding(top = 10.dp).height(56.dp)
    } else {
        Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets.add(WindowInsets(top = 2.dp))).height(64.dp)
    }
    // The row in the window, to place the pill's start at the 🔍.
    var me by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(search.open) { if (search.open) focus.requestFocus() else focusManager.clearFocus() }
    Box(Modifier.fillMaxWidth().then(row).onGloballyPositioned { me = it.boundsInRoot() }) {
        // Over the bar's title and buttons.
        Box(Modifier.matchParentSize().graphicsLayer { alpha = (p * 2f).coerceAtMost(1f) }.background(cs.surface))
        val pillHeight = if (full) 56.dp else 48.dp // the Full bar's search bar's height; else WhatsApp's
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val w = constraints.maxWidth.toFloat()
                    val h = constraints.maxHeight.toFloat()
                    val margin = 8.dp.toPx()
                    val ph = pillHeight.toPx()
                    // Under a collapsing title the field keeps to the buttons' row, at the top.
                    val top = if (collapsing) 0f else (h - ph) / 2
                    val to = androidx.compose.ui.geometry.Rect(margin, top, w - margin, top + ph)
                    val origin = search.origin
                    val base = me
                    val from = if (origin != null && base != null) origin.translate(-base.left, -base.top)
                    else androidx.compose.ui.geometry.Rect(w - margin - 48.dp.toPx(), (h - 48.dp.toPx()) / 2, w - margin, (h + 48.dp.toPx()) / 2)
                    val r = androidx.compose.ui.geometry.lerp(from, to, p)
                    val placeable = measurable.measure(
                        androidx.compose.ui.unit.Constraints.fixed(r.width.roundToInt().coerceAtLeast(0), r.height.roundToInt().coerceAtLeast(0)),
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(r.left.roundToInt(), r.top.roundToInt()) }
                }
                .clip(CircleShape)
                .background(cs.surfaceContainerHigh),
        ) {
            // Laid out at the open width, so nothing reflows as the pill grows; it fades in, at
            // once from the Full bar's search bar (already about this size), else once it's wide.
            val width = with(LocalDensity.current) { ((me?.width ?: 0f).toDp() - 16.dp).coerceAtLeast(0.dp) }
            val fadeFrom = if (full) 0.1f else 0.4f
            Row(
                Modifier
                    .fillMaxHeight()
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .width(width)
                    .graphicsLayer { alpha = ((p - fadeFrom) / 0.4f).coerceIn(0f, 1f) }
                    .padding(start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { search.close() }, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Close search")
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (search.query.isEmpty()) Text(search.placeholder, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    androidx.compose.foundation.text.BasicTextField(
                        value = search.query,
                        onValueChange = { search.query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(cs.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { search.onSearch?.invoke() }),
                        modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    )
                }
                val trailing = search.trailing
                if (search.query.isNotEmpty()) {
                    IconButton(onClick = { search.query = "" }) { Icon(androidx.compose.material.icons.Icons.Rounded.Close, "Clear") }
                } else if (trailing == null) {
                    Spacer(Modifier.width(12.dp))
                }
                if (trailing != null) trailing()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BloomTopBarRow(
    title: String,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
    titleContent: (@Composable () -> Unit)?,
    showBack: Boolean,
    navigation: (@Composable () -> Unit)?,
    collapsing: CollapsingTitle?,
) {
    val nav = LocalNavigator.current
    if (collapsing != null && titleContent == null) {
        val sideBar = LocalSideBar.current != null
        val icon: (@Composable () -> Unit)? = when {
            navigation != null -> navigation
            showBack && sideBar -> { { SideBarButton() } }
            showBack -> { { IconButton(onClick = { nav.pop() }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } } }
            else -> null
        }
        CollapsingTitleBar(collapsing, title, hasNavigation = icon != null, navigation = icon ?: {}, actions = actions)
        return
    }
    TopAppBar(
        title = {
            if (titleContent != null) titleContent()
            else Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            // A page the side bar opened (#111): ☰ instead of ←.
            if (navigation != null) navigation()
            else if (showBack && LocalSideBar.current != null) SideBarButton()
            else if (showBack) IconButton(onClick = { nav.pop() }, shapes = IconButtonDefaults.shapes()) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
        },
        actions = actions,
        // 2dp lower than Material's, so its buttons line up with the tabs' own bars
        // (34dp under the status bar, like the header's row), page to page (#263).
        windowInsets = TopAppBarDefaults.windowInsets.add(WindowInsets(top = 2.dp)),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surface,
        ),
    )
}

/** Filled pill text field (fully rounded, no outline) used for search / filter boxes. */
@Composable
fun PillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leading: ImageVector = SearchIcon,
    trailing: (@Composable () -> Unit)? = null,
    onSearch: ((String) -> Unit)? = null,
    singleLine: Boolean = true,
    // In place of the icon: the search page's ← (#285) and a tag on the search (#271).
    leadingContent: (@Composable () -> Unit)? = null,
    placeholderModifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = { Text(placeholder, placeholderModifier, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = leadingContent ?: { Icon(leading, null) },
        trailingIcon = trailing,
        singleLine = singleLine,
        // A capsule at any height: a 28dp radius on the search screen's taller
        // field (its top bar's bigger text) left a squircle (#85).
        shape = CircleShape,
        keyboardOptions = KeyboardOptions(imeAction = if (onSearch != null) ImeAction.Search else ImeAction.Done),
        keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke(value) }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = cs.surfaceContainerHigh,
            unfocusedContainerColor = cs.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
    )
}

/**
 * A tappable pill that looks like a search box ("Search Reddit"): the search screen's
 * field, 60dp tall with its icon and text where the field has them (#115).
 */
@Composable
fun SearchPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector = SearchIcon, labelModifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    GlassSurface(modifier) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = cs.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Text(label, labelModifier, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Centred muted message (empty states). */
@Composable
fun CenterMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Spacing helper for vertical lists of cards. */
val CardSpacing = Arrangement.spacedBy(10.dp)

/**
 * Flutter's ListTile: optional leading / trailing, a title and an optional
 * subtitle, 16dp side padding, 56/72dp min height, full-width ink.
 */
@Composable
fun Tile(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .then(
                if (onLongClick != null) Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                else if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .heightIn(min = if (subtitle != null) 72.dp else 56.dp)
            .padding(start = 16.dp, end = if (trailing != null) 8.dp else 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            CompositionLocalProvider(LocalContentColor provides cs.onSurfaceVariant) {
                Box(Modifier.widthIn(min = 24.dp), contentAlignment = Alignment.CenterStart) { leading() }
            }
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            ProvideTextStyle(MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface)) { title() }
            if (subtitle != null) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium.copy(color = cs.onSurfaceVariant)) { subtitle() }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            CompositionLocalProvider(LocalContentColor provides cs.onSurfaceVariant) { trailing() }
        }
    }
}
