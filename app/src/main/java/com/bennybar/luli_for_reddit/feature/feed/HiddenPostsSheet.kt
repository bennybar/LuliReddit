package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwipeLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.ui.Overlays
import kotlinx.coroutines.launch

/** One reason a feed leaves posts out, with how many, and its undo. */
private class HiddenGroup(
    val title: String,
    val where: String,
    val icon: ImageVector,
    val action: String,
    val count: Int,
    val undo: () -> Unit,
)

/**
 * "941 posts hidden · Why?" (#419): which rule left out how many of [posts] (the feed as
 * loaded), most first, each with a button that shows them again: unhide, show the
 * community, remove the filter, or turn Hide NSFW off. The feed updates as you tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
suspend fun showHiddenPosts(feedKey: String, posts: List<Post>) {
    val rules = HideRules.now(feedKey)
    val byWhy = LinkedHashMap<HiddenWhy, MutableList<Post>>()
    for (p in posts.distinctBy { it.id }) rules.why(p)?.let { byWhy.getOrPut(it) { mutableListOf() }.add(p) }
    if (byWhy.isEmpty()) return
    val groups = byWhy.entries.sortedByDescending { it.value.size }.map { (why, list) ->
        val ids = list.map { it.id }
        when (why) {
            HiddenWhy.Read -> HiddenGroup(
                "Posts you've read", "Settings › Hide opened posts in For You", Icons.Outlined.TaskAlt, "Turn off", list.size,
            ) { app.settings.setAutoHideReadForYou(false) }
            HiddenWhy.HiddenByYou -> HiddenGroup(
                "Posts you hid", "Hidden here and on Reddit, for ${app.settings.value.hiddenPostDays} days", Icons.Outlined.VisibilityOff, "Unhide", list.size,
            ) {
                ids.forEach(app.hiddenPosts::remove)
                app.scope.launch { for (id in ids) runCatching { app.repository.setHidden("t3_$id", false) } }
            }
            HiddenWhy.Dismissed -> HiddenGroup(
                "Posts you dismissed", "With a swipe, for a day", Icons.Rounded.SwipeLeft, "Show", list.size,
            ) { ids.forEach(app.dismissedPosts::remove) }
            is HiddenWhy.HiddenSub -> HiddenGroup(
                "r/${why.sub}", "Hidden from your front page for 7 days", Icons.Rounded.DoNotDisturbOn, "Show", list.size,
            ) { app.hiddenHomeSubs.remove(why.sub) }
            is HiddenWhy.Filter -> when (why.type) {
                "nsfw" -> HiddenGroup(
                    "NSFW posts", "Settings › Hide NSFW posts", Icons.Outlined.FilterAlt, "Turn off", list.size,
                ) { app.contentFilters.setHideNsfw(false) }
                else -> HiddenGroup(
                    when (why.type) {
                        "subreddit" -> "r/${why.value}"
                        "keyword" -> "The word “${why.value}”"
                        "domain" -> "Links to ${why.value}"
                        else -> "Flair “${why.value}”"
                    },
                    "A content filter (Settings › Content filters)", Icons.Outlined.FilterAlt, "Remove filter", list.size,
                ) { app.contentFilters.remove(why.type, why.value) }
            }
        }
    }
    Overlays.show<Unit> { done ->
        val cs = MaterialTheme.colorScheme
        val undone = remember { mutableStateListOf<Int>() }
        ModalBottomSheet(onDismissRequest = { done(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                Text(
                    "Why posts are hidden",
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Of the posts loaded in this feed. Tap a button to show those posts again.",
                    Modifier.padding(start = 20.dp, top = 6.dp, end = 20.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                MenuGroup {
                    groups.forEachIndexed { i, g ->
                        item(
                            g.title,
                            g.icon,
                            "${g.count} ${if (g.count == 1) "post" else "posts"} · ${g.where}",
                            trailing = {
                                if (i in undone) Icon(Icons.Rounded.Check, "Done", tint = cs.primary)
                                else TextButton(onClick = { g.undo(); undone.add(i) }) { Text(g.action) }
                            },
                        ) { if (i !in undone) { g.undo(); undone.add(i) } }
                    }
                }
                Button(onClick = { done(null) }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) { Text("Done") }
            }
        }
    }
}
