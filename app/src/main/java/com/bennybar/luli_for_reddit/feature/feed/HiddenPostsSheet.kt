package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.state.filterCommunity
import com.bennybar.luli_for_reddit.state.filterText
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
import androidx.compose.material.icons.outlined.Block
import com.bennybar.luli_for_reddit.ui.userName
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
    /** Null: nothing to undo here (a blocked user: unblocked on Reddit). */
    val action: String?,
    val count: Int,
    val undo: () -> Unit,
)

/**
 * "941 posts hidden · Why?" (#419): which rule left out how many of [posts] (the feed as
 * loaded), most first, each with a button that shows them again: unhide, show the
 * community, remove the filter, or turn Hide NSFW off. The feed updates as you tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
suspend fun showHiddenPosts(feedKey: String, posts: List<Post>, readAtLoad: Set<String>) {
    val rules = HideRules.now(feedKey, readAtLoad)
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
                // Unblocked on their profile (#472): only here, a sync would block them again (#453).
                "blocked" -> HiddenGroup(
                    userName(why.value), "You blocked them. Unblock them on their profile", Icons.Outlined.Block, null, list.size,
                ) {}
                else -> HiddenGroup(
                    when (why.type) {
                        "subreddit" -> "r/${why.value}"
                        "keyword" -> "The word “${filterText(why.value)}”"
                        "domain" -> "Links to ${filterText(why.value)}"
                        else -> "Flair “${filterText(why.value)}”"
                    },
                    filterCommunity(why.value)?.let { "A content filter for r/$it only" } ?: "A content filter (Settings › Content filters)", Icons.Outlined.FilterAlt, "Remove filter", list.size,
                ) { app.contentFilters.remove(why.type, why.value) }
            }
        }
    }
    showHiddenSheet("Why posts are hidden", "Of the posts loaded in this feed. Tap a button to show those posts again.", "post", groups)
}

/**
 * "3 comments hidden · Why?" under a thread (#453): whose comments it left out, blocked or
 * hidden from their ⋯, each hidden one with Show to have them back.
 */
suspend fun showHiddenComments(authors: List<com.bennybar.luli_for_reddit.feature.post.HiddenAuthor>) {
    if (authors.isEmpty()) return
    val groups = authors.sortedByDescending { it.count }.map { a ->
        if (a.reason == "blocked") HiddenGroup(
            userName(a.name), "You blocked them. Unblock them on their profile", Icons.Outlined.Block, null, a.count,
        ) {}
        else HiddenGroup(
            userName(a.name), "You hid their comments, in every thread", Icons.Outlined.VisibilityOff, "Show", a.count,
        ) { app.contentFilters.remove("user", a.name.lowercase()) }
    }
    showHiddenSheet("Why comments are hidden", "With the replies under them. Tap Show to see someone's comments again.", "comment", groups)
}

@OptIn(ExperimentalMaterial3Api::class)
private suspend fun showHiddenSheet(title: String, intro: String, noun: String, groups: List<HiddenGroup>) {
    Overlays.show<Unit> { done ->
        val cs = MaterialTheme.colorScheme
        val undone = remember { mutableStateListOf<Int>() }
        ModalBottomSheet(onDismissRequest = { done(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
                Text(
                    title,
                    Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    intro,
                    Modifier.padding(start = 20.dp, top = 6.dp, end = 20.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                MenuGroup {
                    groups.forEachIndexed { i, g ->
                        item(
                            g.title,
                            g.icon,
                            "${g.count} ${if (g.count == 1) noun else noun + "s"} · ${g.where}",
                            trailing = when {
                                g.action == null -> null
                                i in undone -> ({ Icon(Icons.Rounded.Check, "Done", tint = cs.primary) })
                                else -> ({ TextButton(onClick = { g.undo(); undone.add(i) }) { Text(g.action) } })
                            },
                        ) { if (g.action != null && i !in undone) { g.undo(); undone.add(i) } }
                    }
                }
                Button(onClick = { done(null) }, Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) { Text("Done") }
            }
        }
    }
}
