package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.CubicBezierEasing
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.animation.Crossfade
import com.bennybar.luli_for_reddit.settings.topBarMenu
import com.bennybar.luli_for_reddit.ui.pressMorphCorner
import com.bennybar.luli_for_reddit.ui.watchPress
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.Icons
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.TransformOrigin
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.ui.Overlays
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.settings.ThemeMode
import com.bennybar.luli_for_reddit.settings.TopBarMenuItem
import com.bennybar.luli_for_reddit.ui.switchThumb
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * A top bar that floats over a feed and follows the finger, in and out (#55):
 * it slides away as you scroll down and back as you scroll up, and the feed
 * stays put under it instead of being pushed around. Home's, and a
 * subreddit's and a custom feed's (#112). Put `nestedScroll(bar)` on the box
 * holding the feed and [HidingTopBar], and give the feed the bar's [height] as
 * its top padding.
 */
@Stable
class HidingBar(private val listState: LazyListState, private val scope: CoroutineScope) : NestedScrollConnection {
    var height by mutableIntStateOf(0)
    var shift by mutableFloatStateOf(0f) // 0 = shown, -height = hidden
    /**
     * The floating chips' height while the screen has them, else 0 (#320): the bar is
     * drawn moving as fast as the chips under it, so the two come and go as one piece
     * instead of the chips sliding up behind the bar.
     */
    var chipsHeight by mutableIntStateOf(0)
    private var settling: Job? = null
    private var scrollingUp = false

    fun slide(to: Float) {
        settling?.cancel()
        settling = scope.launch { animate(shift, to, animationSpec = tween(200)) { v, _ -> shift = v } }
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput) settling?.cancel()
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        shift = (shift + consumed.y).coerceIn(-height.toFloat(), 0f)
        if (consumed.y != 0f) scrollingUp = consumed.y > 0f
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        // Don't rest half way; hide only with the feed scrolled far
        // enough to fill the space the bar leaves.
        val past = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset >= height
        if (shift != 0f && shift != -height.toFloat()) {
            // It finishes the way you were going: a little scroll up brings it out.
            slide(if (past && !scrollingUp) -height.toFloat() else 0f)
        }
        return Velocity.Zero
    }

    /** Where the bar is drawn: [shift], stretched to cover the chips' way out too (#320). */
    val drawnShift: Float
        get() = if (height == 0) shift else shift / height * (height + chipsHeight)

    /** The floating chips' place (#73): right under the bar when it's fully out, off the top when it's gone. */
    fun chipsY(chipsHeight: Int): Int =
        if (height == 0) -chipsHeight else (height + shift / height * (height + chipsHeight)).roundToInt()
}

@Composable
fun rememberHidingBar(listState: LazyListState): HidingBar {
    val scope = rememberCoroutineScope()
    val bar = remember(listState) { HidingBar(listState, scope) }
    // Hidden or not is saved with the screen: Back from a post rebuilds it, and the bar
    // came back out over a feed still scrolled down (#238). Applied once its height is known.
    var hidden by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(bar) {
        if (hidden) {
            val h = snapshotFlow { bar.height }.first { it > 0 }
            bar.shift = -h.toFloat()
        }
        snapshotFlow { bar.height > 0 && bar.shift <= -bar.height }.collect { hidden = it }
    }
    // Never hidden past the feed's top, however it got there (a re-tap on the
    // tab, Back, new posts): there'd be a blank gap above the first card.
    LaunchedEffect(bar) {
        snapshotFlow { if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset else null }
            .collect { top -> if (top != null) bar.shift = maxOf(bar.shift, -top.toFloat()) }
    }
    return bar
}

/**
 * [bar]'s top bar, drawn over the feed (call it after the feed in their box).
 * With the bar away the feed runs under the status bar, softly faded so its
 * icons stay readable (#74, #80). The bar covers it when it's out.
 */
@Composable
fun HidingTopBar(
    bar: HidingBar,
    modifier: Modifier = Modifier,
    /** px at its foot left without the bar's background: a row of chips there that follows
     *  Settings' transparent chips background (Inbox's, #360). */
    clearBelow: Int = 0,
    /** false: the feed draws [StatusBarFade] itself, under its floating chips (#396). */
    fade: Boolean = true,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    if (fade) StatusBarFade()
    Box(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { bar.height = it.height }
            .offset { IntOffset(0, bar.drawnShift.roundToInt()) }
            .then(
                if (clearBelow <= 0) Modifier.background(cs.surface)
                else Modifier.drawBehind { drawRect(cs.surface, size = Size(size.width, (size.height - clearBelow).coerceAtLeast(0f))) }
            )
            // Its empty space takes the tap: it floats over the list, and a tap there
            // opened whatever post was under it (#196).
            .pointerInput(Unit) { detectTapGestures { } }
            .then(modifier),
    ) { content() }
}

/**
 * The soft fade under the status bar, over a feed running under it. Long and gradual, as
 * Google Discover's (#226): the status bar's icons stay readable and the fade has no
 * visible edge.
 */
@Composable
fun StatusBarFade() {
    val fade = MaterialTheme.colorScheme.surface
    Box(
        Modifier
            .fillMaxWidth()
            .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 40.dp)
            .background(
                Brush.verticalGradient(
                    0f to fade.copy(alpha = 0.85f),
                    0.35f to fade.copy(alpha = 0.6f),
                    0.7f to fade.copy(alpha = 0.2f),
                    1f to fade.copy(alpha = 0f),
                ),
            ),
    )
}

/**
 * Floats a panel in from the top as a dismissible overlay over the dimmed
 * screen, like the Expandable top bar's menu: it never displaces the feed.
 * [panel] gets `close`, which slides it away and then runs what it's given.
 */
fun showTopPanel(panel: @Composable (close: (then: () -> Unit) -> Unit) -> Unit) {
    Overlays.launch { done ->
        val visible = remember { MutableTransitionState(false).apply { targetState = true } }
        var after by remember { mutableStateOf<(() -> Unit)?>(null) }
        fun close(then: (() -> Unit)? = null) {
            after = then
            visible.targetState = false
        }
        // Finish closing once the exit animation has run.
        LaunchedEffect(visible.currentState, visible.targetState) {
            if (!visible.targetState && !visible.currentState && visible.isIdle) {
                done()
                after?.invoke()
            }
        }
        // Predictive back (#461): the swipe shrinks it toward its button; let go and it closes,
        // pull back and it opens out again.
        var back by remember { mutableFloatStateOf(0f) }
        PredictiveBackHandler { events ->
            try {
                events.collect { back = it.progress }
                close()
            } catch (e: CancellationException) {
                back = 0f
                throw e
            }
        }
        // Leaving the app with it open: gone at once, not still open on coming back (#455).
        LifecycleEventEffect(Lifecycle.Event.ON_STOP) { done() }
        val transition = rememberTransition(visible, label = "topPanel")
        // 0 → 1: the panel grows out of the ⋯ button, top-end, into its full size (#454),
        // the way search's bar grows out of its button; closing, it shrinks back into it.
        val grow by transition.animateFloat(
            // Opening springs a little past full size and settles (#461); closing doesn't bounce.
            { if (targetState) spring(dampingRatio = 0.62f, stiffness = 420f) else tween(220, easing = PanelEasing) },
            label = "grow",
        ) { if (it) 1f else 0f }
        // Once it has grown to full size it stays unclipped while the spring settles: clipping
        // each time the bounce dipped under full size made its shadow blink (#461).
        var grown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { snapshotFlow { grow >= 1f }.first { it }; grown = true }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val density = LocalDensity.current
        val buttonPx = with(density) { 40.dp.toPx() }
        val startRadius = with(density) { 20.dp.toPx() }
        val endRadius = with(density) { 32.dp.toPx() }
        Box(Modifier.fillMaxSize()) {
            transition.AnimatedVisibility({ it }, enter = fadeIn(tween(200)), exit = fadeOut(tween(200))) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.30f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { close() },
                )
            }
            Box(
                Modifier
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 8.dp, end = 12.dp)
                    .graphicsLayer {
                        val p = (grow - back * 0.35f).coerceAtLeast(0f)
                        // Past full size (the spring's overshoot): a touch bigger, from the button's corner.
                        val over = (p - 1f).coerceAtLeast(0f)
                        scaleX = 1f + over * 0.35f
                        scaleY = 1f + over * 0.35f
                        transformOrigin = TransformOrigin(if (rtl) 0f else 1f, 0f)
                        // Fully shown a quarter of the way in, so it reads as the button growing.
                        alpha = (p * 4f).coerceIn(0f, 1f)
                        // At rest, unclipped: the panel's shadow sits outside it.
                        val shrinking = !grown || !visible.targetState || back > 0f
                        clip = p < 1f && shrinking
                        if (clip) {
                            shape = object : Shape {
                                override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
                                    val w = buttonPx + (size.width - buttonPx) * p
                                    val h = buttonPx + (size.height - buttonPx) * p
                                    val left = if (rtl) 0f else size.width - w
                                    val r = startRadius + (endRadius - startRadius) * p
                                    return Outline.Rounded(RoundRect(left, 0f, left + w, h, CornerRadius(r)))
                                }
                            }
                        }
                    },
            ) { panel { then -> close(then) } }
        }
    }
}

/** Material 3's emphasized decelerate: the panel opens quickly and settles. */
private val PanelEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** A button in a [showTopPanel] menu; [half]: a short one, which shares its row with the next short one (#152). */
class MenuAction(val icon: ImageVector, val label: String, val half: Boolean = false, val onClick: () -> Unit)

/**
 * A top bar's ⋯ menu (#112): its [actions] in the Expandable top bar's panel,
 * one a row (two short ones side by side), connected segments 3dp apart.
 * [quickSwitches]: Home's Dark mode and Hide read posts after them (#370, #380), which
 * change the setting without closing the menu; only those shown in Settings → Top bar
 * menu, in its order, as Home's panel has them (#398).
 */
fun showBarMenu(actions: List<MenuAction>, quickSwitches: Boolean = false) = showTopPanel { close ->
    val rows = mutableListOf<MutableList<MenuAction>>()
    for (a in actions) {
        val last = rows.lastOrNull()
        if (a.half && last != null && last.size == 1 && last[0].half) last += a else rows += mutableListOf(a)
    }
    val settings by app.settings.state.collectAsStateWithLifecycle()
    val switches = if (!quickSwitches) emptyList() else settings.topBarMenu(settings.topBarMode)
        .filter { it.shown && (it.item == TopBarMenuItem.DARK_MODE || it.item == TopBarMenuItem.HIDE_READ) }
        .map { it.item }
    val count = rows.size + switches.size
    Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 8.dp) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEachIndexed { r, row ->
                // The first and last rows round off the panel's outer corners.
                val top = if (r == 0) PanelOuter else PanelInner
                val bottom = if (r == count - 1) PanelOuter else PanelInner
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEachIndexed { j, a ->
                        val corners = PanelCorners(
                            topStart = if (j == 0) top else PanelInner,
                            topEnd = if (j == row.lastIndex) top else PanelInner,
                            bottomStart = if (j == 0) bottom else PanelInner,
                            bottomEnd = if (j == row.lastIndex) bottom else PanelInner,
                        )
                        PanelButton(a.icon, a.label, Modifier.weight(1f), { close(a.onClick) }, corners)
                    }
                }
            }
            switches.forEachIndexed { k, item ->
                val r = rows.size + k
                val corners = PanelCorners.row(top = if (r == 0) PanelOuter else PanelInner, bottom = if (r == count - 1) PanelOuter else PanelInner)
                when (item) {
                    TopBarMenuItem.DARK_MODE -> PanelThemeChoice(settings.themeMode, corners)
                    else ->
                        PanelSwitch(item.icon, item.label, settings.hideReadPosts, corners) { app.settings.setHideReadPosts(it) }
                }
            }
        }
    }
}

/** A menu panel segment's corners: round where it meets the panel's edge, small inside. */
@Immutable
data class PanelCorners(
    val topStart: Dp = PanelInner,
    val topEnd: Dp = PanelInner,
    val bottomStart: Dp = PanelInner,
    val bottomEnd: Dp = PanelInner,
) {
    fun shape(inner: Dp = PanelInner): Shape {
        fun c(d: Dp) = if (d == PanelInner) inner else d
        return RoundedCornerShape(topStart = c(topStart), topEnd = c(topEnd), bottomEnd = c(bottomEnd), bottomStart = c(bottomStart))
    }

    companion object {
        /** A full-width row: [top] and [bottom] corners on both sides. */
        fun row(top: Dp, bottom: Dp) = PanelCorners(top, top, bottom, bottom)
    }
}

/**
 * [corners] as a shape whose small inner corners round out while [press] is pressed
 * (M3 Expressive, #399), as Settings' rows do (#392).
 */
@Composable
fun pressedPanelShape(press: InteractionSource, corners: PanelCorners): Shape =
    corners.shape(pressMorphCorner(press, rest = PanelInner, pressed = 20.dp))

/** One of a menu panel's on/off rows: its icon, label and a switch; the whole row toggles. */
@Composable
fun PanelSwitch(icon: ImageVector, label: String, on: Boolean, corners: PanelCorners, onChange: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .watchPress(press)
            .clip(pressedPanelShape(press, corners))
            .background(cs.surfaceContainerHigh)
            .toggleable(value = on, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp)
            .height(60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = cs.onSurfaceVariant)
        Spacer(Modifier.width(14.dp))
        Text(label, Modifier.weight(1f), fontSize = 16.sp)
        Switch(thumbContent = switchThumb(on), checked = on, onCheckedChange = null)
    }
}

/**
 * The menu panel's theme: System, Light or Dark, as Settings' Mode (#399). It was a Dark
 * mode switch, and turning it off left Light picked instead of following the phone again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PanelThemeChoice(mode: ThemeMode, corners: PanelCorners) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .background(cs.surfaceContainerHigh, corners.shape())
            .padding(start = 16.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The picked mode's icon (#445), outlined as menus' are (#420): A for System, a sun, a moon.
            Crossfade(mode, label = "themeIcon") { m ->
                Icon(
                    when (m) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    },
                    null,
                    tint = cs.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(14.dp))
            Text("Theme", fontSize = 16.sp)
        }
        Spacer(Modifier.height(10.dp))
        val choices = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            choices.forEachIndexed { i, (m, label) ->
                SegmentedButton(
                    selected = m == mode,
                    onClick = { app.settings.setThemeMode(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, choices.size),
                    modifier = Modifier.semantics { contentDescription = "Theme: $label" },
                ) { Text(label, maxLines = 1) }
            }
        }
    }
}

val PanelOuter = 26.dp
val PanelInner = 6.dp

@Composable
fun PanelButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    corners: PanelCorners = PanelCorners(),
) {
    val cs = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(56.dp)
            .watchPress(press)
            .clip(pressedPanelShape(press, corners))
            .background(cs.surfaceContainerHigh)
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = cs.onSurface)
        Spacer(Modifier.width(10.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
