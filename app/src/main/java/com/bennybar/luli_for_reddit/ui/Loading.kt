package com.bennybar.luli_for_reddit.ui

import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonColors
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.LoadingIndicator
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * Material 3 Expressive's loading indicator (morphing shapes), in place of
 * the plain spinner. Inside a button, pass `LocalContentColor.current`: the
 * default primary colour vanishes on a filled or disabled button.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Loading(modifier: Modifier = Modifier, color: Color = LoadingIndicatorDefaults.indicatorColor) {
    LoadingIndicator(modifier, color = color)
}

/** [Loading] once it has taken a moment: over what's there in an instant, it only flashed (#545). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LateLoading(modifier: Modifier = Modifier, color: Color = LoadingIndicatorDefaults.indicatorColor) {
    var late by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(400)
        late = true
    }
    if (late) Loading(modifier, color)
}

/**
 * A pull to refresh's indicator is out under the finger: pushing back up should put it
 * away before the header above it folds and the list scrolls (#235).
 */
object PullToRefreshActivity {
    var pulling by mutableStateOf(false)
        internal set
}

/** Pull to refresh with the Expressive loading indicator (on its tonal container). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RefreshBox(
    isRefreshing: Boolean, onRefresh: () -> Unit, modifier: Modifier = Modifier, indicatorPadding: Dp = 0.dp,
    /** How far up (px, ≤ 0) the bar over the list has slid away: the spinner goes up with it (#473). */
    indicatorShift: () -> Int = { 0 },
    /** False: the content makes the room itself, under its [dropBelow] row, and what's above that stays (#532). */
    contentDrops: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val refreshingNow by rememberUpdatedState(isRefreshing)
    // Out (being pulled): the Expandable header leaves the scroll to it (#235). Not while it
    // refreshes: pushing up can't put it away then, so the header folds as usual.
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction > 0f && !refreshingNow }.distinctUntilChanged().collect { PullToRefreshActivity.pulling = it }
    }
    // The content comes down with the pull, right under the indicator (#484): it follows the
    // finger exactly, and springs (with a bounce) only when let go: past the indicator, back
    // to it as the refresh starts, and back up once it's done.
    // (Easing after the finger had it lag the indicator, which then sat on the chips.)
    val drop = remember { Animatable(0f) }
    var settling by remember { mutableStateOf(false) }
    // Pushed back up while it refreshes (#485): it stays up, under the indicator, until the
    // indicator is gone, instead of leaving a gap above a list scrolled away from its top.
    var tucked by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction }.collect {
            if (it == 0f) tucked = false
            if (!settling && !tucked) drop.snapTo(it)
        }
    }
    var wasRefreshing by remember { mutableStateOf(isRefreshing) }
    LaunchedEffect(isRefreshing) {
        val target = when {
            !wasRefreshing && isRefreshing && drop.value > 1f -> 1f
            wasRefreshing && !isRefreshing && drop.value > 0f -> 0f
            else -> null
        }
        wasRefreshing = isRefreshing
        if (target != null) {
            settling = true
            try {
                drop.animateTo(target, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            } finally {
                settling = false
            }
        }
    }
    val dropPx = with(LocalDensity.current) { REFRESH_DROP.toPx() }
    val dropNow = remember(dropPx) { { drop.value * dropPx } }
    val scope = rememberCoroutineScope()
    val tuck = remember(dropPx) {
        object : NestedScrollConnection {
            // Also while it springs to the indicator as the refresh starts (#503): the push
            // stops the spring, or the list scrolled away under a blank band.
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f || !refreshingNow || drop.value <= 0f) return Offset.Zero
                val take = minOf(-available.y, drop.value * dropPx)
                tucked = true
                scope.launch(start = CoroutineStart.UNDISPATCHED) { drop.snapTo((drop.value - take / dropPx).coerceAtLeast(0f)) }
                return Offset(0f, -take)
            }

            // Back at the top while it still refreshes (#503): the list comes down under the
            // indicator again, to its place, rather than the indicator sitting on the content.
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || !refreshingNow || !tucked || drop.value >= 1f) return Offset.Zero
                val take = minOf(available.y, (1f - drop.value) * dropPx)
                scope.launch(start = CoroutineStart.UNDISPATCHED) { drop.snapTo((drop.value + take / dropPx).coerceAtMost(1f)) }
                return Offset(0f, take)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.y > 0f && refreshingNow && tucked && drop.value < 1f) {
                    drop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                }
                return Velocity.Zero
            }
        }
    }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            // A little above where Material puts it, so it sits halfway between what's above
            // it and the content dropped under it (#484). Material cuts it off at its own top,
            // which goes up with it, over a divider there (#537): so it's cut here, where it stays.
            Box(
                Modifier.align(Alignment.TopCenter).offset { IntOffset(0, indicatorShift()) }.padding(top = indicatorPadding).drawWithContent {
                    clipRect(left = -Float.MAX_VALUE, top = 0f, right = Float.MAX_VALUE, bottom = Float.MAX_VALUE) { this@drawWithContent.drawContent() }
                },
            ) {
                PullToRefreshDefaults.LoadingIndicator(
                    state = state,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.offset { IntOffset(0, -(INDICATOR_LIFT.toPx() * state.distanceFraction.coerceAtMost(1f)).roundToInt()) },
                )
            }
        },
    ) {
        // Drawn moved only: nothing recomposes.
        CompositionLocalProvider(LocalRefreshDrop provides dropNow) {
            Box(Modifier.nestedScroll(tuck).then(if (contentDrops) Modifier.graphicsLayer { translationY = dropNow() } else Modifier), content = content)
        }
    }
}

/** How far down (px) a [RefreshBox] has its content now, for [dropBelow]. */
private val LocalRefreshDrop = staticCompositionLocalOf<() -> Float> { { 0f } }

/**
 * The pull's room opens under this list row, a feed's chips (#485): it and what's above stay
 * put, only what's under it comes down. In a [RefreshBox] with contentDrops off. Moving the
 * whole list down and these back up cut a community's banner off at the list's top (#532).
 */
@Composable
fun Modifier.dropBelow(): Modifier {
    val drop = LocalRefreshDrop.current
    return layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        layout(p.width, (p.height + drop().roundToInt()).coerceAtLeast(0)) { p.place(0, 0) }
    }
}

private val INDICATOR_LIFT = 8.dp
private val REFRESH_DROP = PullToRefreshDefaults.PositionalThreshold + 8.dp

/**
 * A send button's colours: while [sending] it keeps its accent, the loading shape in the
 * accent's content colour (#403). Disabled, it was a grey shape on grey, which looked dark.
 * It stays disabled, so a second tap can't send twice.
 */
@Composable
fun sendingButtonColors(sending: Boolean): ButtonColors {
    val c = ButtonDefaults.buttonColors()
    return if (sending) c.copy(disabledContainerColor = c.containerColor, disabledContentColor = c.contentColor) else c
}

/** [sendingButtonColors] for a filled icon button (a chat's send arrow). */
@Composable
fun sendingIconButtonColors(sending: Boolean): IconButtonColors {
    val c = IconButtonDefaults.filledIconButtonColors()
    return if (sending) c.copy(disabledContainerColor = c.containerColor, disabledContentColor = c.contentColor) else c
}
