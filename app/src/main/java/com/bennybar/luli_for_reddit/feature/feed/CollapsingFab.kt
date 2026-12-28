package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.bennybar.luli_for_reddit.ui.pressMorphCorner
import com.bennybar.luli_for_reddit.ui.SearchIcon
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.roundToInt
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerticalAlignTop
import com.bennybar.luli_for_reddit.settings.HomeFab
import androidx.compose.material.icons.outlined.VisibilityOff

/**
 * Whether a [CollapsingFab] shows its label: it folds as the finger scrolls down and opens on
 * the way up (#62), once the finger has gone [threshold] px that way, not on the first nudge
 * (#177), as Gmail's.
 */
class FabScroll(private val threshold: Float) : NestedScrollConnection {
    var expanded by mutableStateOf(true)
        private set

    /** How far the finger has scrolled since it last turned around (negative: down). */
    private var travel = 0f

    // What the list did scroll, not what the finger asked for: on a page too short to
    // scroll, the button stays as it is (#539).
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // Pulling a pull to refresh's indicator out or back isn't scrolling the list (#346):
        // pushing it back up used to fold the button, and pulling it down open it again.
        if (com.bennybar.luli_for_reddit.ui.PullToRefreshActivity.pulling) {
            travel = 0f
            return Offset.Zero
        }
        if (source == NestedScrollSource.UserInput && consumed.y != 0f) {
            if ((consumed.y < 0f) != (travel < 0f)) travel = 0f
            travel += consumed.y
            if (travel < -threshold) expanded = false else if (travel > threshold) expanded = true
        }
        return Offset.Zero
    }
}

@Composable
fun rememberFabScroll(): FabScroll {
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    return remember(threshold) { FabScroll(threshold) }
}

/**
 * A floating button with a label, or just its icon once scrolled, like Gmail's
 * Compose. Its own animation, not ExtendedFloatingActionButton's, which looked odd
 * beside Gmail's: it clipped the label (#65). The button's width springs, quickly and with a
 * bounce both ways, as Material 3 Expressive's motion (#528): the label keeps its own width
 * under it and only fades, so it never squeezes (#177), and it isn't drawn while there's
 * little room, or its first letter showed at the folded button's edge (#533). Corners as Material 3 Expressive's
 * FAB, 16dp (#177); pressed, they round out (#392), as the app's other buttons' press shapes.
 */
@Composable
fun CollapsingFab(icon: ImageVector, label: String, expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    // 0: just the icon, 1: with the label; the spring goes a little past both.
    val open = animateFloatAsState(if (expanded) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 800f), label = "fab")
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.layout { measurable, constraints ->
            val folded = 56.dp.roundToPx()
            val whole = measurable.maxIntrinsicWidth(constraints.maxHeight)
            val width = (folded + (whole - folded) * open.value).roundToInt().coerceIn(0, constraints.maxWidth)
            val p = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
            layout(p.width, p.height) { p.place(0, 0) }
        },
        shape = RoundedCornerShape(pressMorphCorner(press, rest = 16.dp, pressed = 28.dp)),
        interactionSource = press,
        containerColor = cs.primaryContainer,
        contentColor = cs.onPrimaryContainer,
    ) {
        Row(
            Modifier.wrapContentWidth(Alignment.Start, unbounded = true).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, if (expanded) null else label)
            Spacer(Modifier.width(12.dp))
            Text(
                label,
                Modifier.drawWithContent { if (open.value > LABEL_FROM) drawContent() }
                    .graphicsLayer { alpha = ((open.value - LABEL_FROM) / (1f - LABEL_FROM)).coerceIn(0f, 1f) }
                    .then(if (expanded) Modifier else Modifier.clearAndSetSemantics {}),
                maxLines = 1, softWrap = false,
            )
        }
    }
}

/** How far open the button is when its label starts to show. */
private const val LABEL_FROM = 0.4f

/**
 * A feed's floating button, as Settings has it for Home and subreddits (#90, #300); nothing
 * when it's Off. [hideOnScroll]: it hides while scrolling down instead of folding (#301).
 */
@Composable
fun FeedFab(
    kind: HomeFab,
    expanded: Boolean,
    hideOnScroll: Boolean,
    onNewPost: () -> Unit,
    onSearch: () -> Unit,
    onTop: () -> Unit,
    onRefresh: () -> Unit,
    onHideRead: () -> Unit,
    onBrowseMedia: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (icon, onClick) = when (kind) {
        HomeFab.OFF -> return
        HomeFab.NEW_POST -> Icons.Rounded.Edit to onNewPost
        HomeFab.SEARCH -> SearchIcon to onSearch
        HomeFab.SCROLL_TOP -> Icons.Rounded.VerticalAlignTop to onTop
        HomeFab.REFRESH -> Icons.Rounded.Refresh to onRefresh
        HomeFab.HIDE_READ -> Icons.Outlined.VisibilityOff to onHideRead
        HomeFab.BROWSE_MEDIA -> Icons.Rounded.VideoLibrary to onBrowseMedia
    }
    if (hideOnScroll) {
        // Gone while scrolling down, back whole on the way up (#301), as Material's FABs hide.
        AnimatedVisibility(expanded, modifier, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            CollapsingFab(icon, kind.label, true, onClick)
        }
    } else {
        CollapsingFab(icon, kind.label, expanded, onClick, modifier)
    }
}
