package com.bennybar.luli_for_reddit.feature.settings

import com.bennybar.luli_for_reddit.state.filterCommunity
import com.bennybar.luli_for_reddit.state.filterText
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NoAdultContent
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.nav.LocalNavigator

/**
 * Manage content filters: keywords (title), domains, subreddits and flairs
 * that hide matching posts across all feeds.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentFiltersScreen() {
    val nav = LocalNavigator.current
    val store = app.contentFilters
    val filters by store.state.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Content filters") },
                navigationIcon = {
                    IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 24.dp),
        ) {
            item("intro") {
                Text(
                    "Hide posts that match these. Filters are stored only on this device and apply to every feed, or to one community if you choose it.",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp),
                )
            }
            item("keyword") { FilterSection("Title keywords", "e.g. spoiler", "keyword", filters.keywords) }
            item("domain") { FilterSection("Domains", "e.g. twitter.com", "domain", filters.domains) }
            item("subreddit") { FilterSection("Subreddits", "e.g. politics", "subreddit", filters.subreddits) }
            item("subNote") {
                Text(
                    "Hidden from the frontpage, For You, Popular and custom feeds. Its own page still shows it.",
                    fontSize = 12.sp,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 2.dp, end = 16.dp),
                )
            }
            item("flair") { FilterSection("Flairs", "e.g. Politics", "flair", filters.flairs) }
            // A comment's ⋯ › Hide comments from… (#453): listed here to have them back.
            item("user") { FilterSection("Users whose comments are hidden", "e.g. spez", "user", filters.users) }
            item("gap") { Spacer(Modifier.height(12.dp)) }
            item("nsfw") {
                SwitchTile(
                    "Hide NSFW posts", "Remove them from feeds instead of blurring", Icons.Rounded.NoAdultContent,
                    filters.hideNsfw, onChange = store::setHideNsfw,
                )
            }
            if (filters.hideNsfw) item("nsfwSearch") {
                SwitchTile(
                    "Also in search", "Hide NSFW posts and communities from search results too", Icons.Rounded.NoAdultContent,
                    filters.hideNsfwInSearch, onChange = store::setHideNsfwInSearch,
                )
            }
            if (filters.hideNsfw) item("nsfwCommunities") {
                SwitchTile(
                    "Also in communities and custom feeds",
                    "Hide NSFW posts on a community's or custom feed's own page too. Off: only in Home's feeds",
                    Icons.Rounded.NoAdultContent, filters.hideNsfwInCommunities, onChange = store::setHideNsfwInCommunities,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(title: String, hint: String, type: String, values: List<String>) {
    val cs = MaterialTheme.colorScheme
    var text by rememberSaveable(type) { mutableStateOf("") }
    // For one community only (#552): its name, kept for the next word added.
    val scopable = type == "keyword" || type == "domain" || type == "flair"
    var oneOnly by rememberSaveable(type) { mutableStateOf(false) }
    var community by rememberSaveable(type) { mutableStateOf("") }
    val ready = text.isNotBlank() && (!oneOnly || community.isNotBlank())
    fun add() {
        if (!ready) return
        app.contentFilters.add(type, text, if (oneOnly) community else "")
        text = ""
    }
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = cs.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 16.dp, top = 18.dp, end = 16.dp, bottom = 4.dp),
        )
        Row(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterField(text, { text = it }, hint, ::add, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Button(onClick = ::add, enabled = ready) { Text("Add") }
        }
        if (scopable) {
            FilterChip(
                selected = oneOnly,
                onClick = { oneOnly = !oneOnly },
                label = { Text("Only in one community") },
                leadingIcon = if (oneOnly) { { Icon(Icons.Rounded.Check, null, Modifier.size(FilterChipDefaults.IconSize)) } } else null,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            AnimatedVisibility(oneOnly) {
                FilterField(community, { community = it }, "Community, e.g. pics", ::add, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp))
            }
        }
        if (values.isNotEmpty()) {
            FlowRow(
                Modifier.padding(start = 16.dp, top = 4.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (v in values) {
                    InputChip(
                        selected = false,
                        onClick = {}, // only the X removes (as Flutter's deletable chip)
                        label = { Text(filterText(v) + (filterCommunity(v)?.let { " · r/$it" } ?: "")) },
                        trailingIcon = {
                            Icon(
                                Icons.Rounded.Close, "Remove",
                                Modifier.size(InputChipDefaults.IconSize).clickable { app.contentFilters.remove(type, v) },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterField(value: String, onChange: (String) -> Unit, hint: String, onDone: () -> Unit, modifier: Modifier) {
    TextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        placeholder = { Text(hint) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        shape = RoundedCornerShape(18.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier,
    )
}
