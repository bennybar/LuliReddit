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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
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
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    // Out (being pulled): the Expandable header leaves the scroll to it (#235).
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction > 0f }.distinctUntilChanged().collect { PullToRefreshActivity.pulling = it }
    }
    // The content comes down with the pull, right under the indicator (#484): it follows the
    // finger exactly, and only once a refresh is done does it spring back up with a bounce.
    // (Easing after the finger had it lag the indicator, which then sat on the chips.)
    val drop = remember { Animatable(0f) }
    var settling by remember { mutableStateOf(false) }
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction }.collect { if (!settling) drop.snapTo(it) }
    }
    var wasRefreshing by remember { mutableStateOf(isRefreshing) }
    LaunchedEffect(isRefreshing) {
        if (wasRefreshing && !isRefreshing && drop.value > 0f) {
            settling = true
            try {
                drop.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
            } finally {
                settling = false
            }
        }
        wasRefreshing = isRefreshing
    }
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            PullToRefreshDefaults.LoadingIndicator(state = state, isRefreshing = isRefreshing, modifier = Modifier.align(Alignment.TopCenter).offset { IntOffset(0, indicatorShift()) }.padding(top = indicatorPadding))
        },
    ) {
        // The content comes down with the pull and, once refreshed, springs back with a
        // little bounce (M3 Expressive, #484). Drawn moved only: nothing recomposes.
        Box(Modifier.graphicsLayer { translationY = drop.value * REFRESH_DROP.toPx() }, content = content)
    }
}

/**
 * How far the content comes down with a full pull to refresh: the indicator's travel
 * (its bottom edge ends at [PullToRefreshDefaults.PositionalThreshold]) and a small gap.
 */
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
