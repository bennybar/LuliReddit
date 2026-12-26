package com.bennybar.luli_for_reddit.feature.feed

import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.ripple
import com.bennybar.luli_for_reddit.ui.rememberPressShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import kotlinx.coroutines.flow.filterNotNull
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material.icons.rounded.VideoLibrary
import com.bennybar.luli_for_reddit.ui.groupRowClip
import kotlinx.coroutines.delay
import androidx.compose.runtime.produceState
import com.bennybar.luli_for_reddit.ui.SearchIcon
import com.bennybar.luli_for_reddit.ui.subredditName
import com.bennybar.luli_for_reddit.ui.RefreshBox
import com.bennybar.luli_for_reddit.ui.Loading
import androidx.compose.material3.LocalContentColor
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.text.InlineTextContent
import com.bennybar.luli_for_reddit.model.UserFlair
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.state.SavedSearch
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.RedditUser
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.searchMorphField
import com.bennybar.luli_for_reddit.nav.searchMorphFieldText
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import com.bennybar.luli_for_reddit.ui.ErrorView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.Color
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.str
import com.bennybar.luli_for_reddit.feature.settings.confirmDialog
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import com.bennybar.luli_for_reddit.ui.userName

private val SEARCH_SORTS = linkedMapOf(
    "relevance" to "Relevance",
    "hot" to "Hot",
    "top" to "Top",
    "new" to "New",
    "comments" to "Comments",
)
private val SEARCH_TIMES = linkedMapOf(
    "hour" to "Hour",
    "day" to "Day",
    "week" to "Week",
    "month" to "Month",
    "year" to "Year",
    "all" to "All time",
)

data class SearchState(
    val loading: Boolean = false,
    val query: String = "",
    val sort: String = "relevance",
    val time: String = "all",
    val posts: List<Post> = emptyList(),
    val subs: List<Subreddit> = emptyList(),
    val users: List<RedditUser> = emptyList(),
    val recent: List<String> = emptyList(),
    val error: Throwable? = null,
    // The Subreddits / Users tabs fail on their own (Reddit refuses some of
    // these searches with a 403); the other tabs keep their results.
    val subsError: Throwable? = null,
    val usersError: Throwable? = null,
    val postsAfter: String? = null, // next page of post results
    val loadingMore: Boolean = false,
    val moreFailed: Boolean = false, // the last "more results" request failed: the footer offers Retry
)

class SearchViewModel(private val subreddit: String?) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state: StateFlow<SearchState> = _state

    /** Set by Browse media on close (the post it ended on): the results scroll to it. */
    val browsedTo = MutableStateFlow<String?>(null)

    // Bumped per search: a slow earlier search (e.g. before a sort change) must
    // not overwrite the results of a newer one.
    private var request = 0
    private var job: Job? = null
    private var moreJob: Job? = null

    /** The search the page was opened with has run: back here after clearing it, it doesn't run again. */
    var started = false

    // Per account, like the rest of the on-device history.
    private val recentKey: String = run {
        val prefs = app.prefs
        val user = app.session.username.lowercase()
        val key = if (user.isEmpty()) LEGACY_RECENT_KEY else "${LEGACY_RECENT_KEY}_$user"
        if (key != LEGACY_RECENT_KEY && !prefs.contains(key) && prefs.contains(LEGACY_RECENT_KEY)) {
            prefs.setStringList(key, prefs.getStringList(LEGACY_RECENT_KEY) ?: emptyList())
            prefs.remove(LEGACY_RECENT_KEY)
        }
        key
    }

    private val keepsHistory get() = app.settings.value.let { it.trackHistory && it.saveSearchHistory }

    init {
        // A bare "author:name" (opening search from a profile) was saved before #281: not a search.
        if (keepsHistory) _state.update { it.copy(recent = (app.prefs.getStringList(recentKey) ?: emptyList()).filter { e -> splitAuthorQuery(e).second.isNotBlank() || !e.trim().startsWith("author:") }) }
    }

    private fun saveRecent(q: String) {
        // Recent searches are history: none kept while tracking or search history is off (#302).
        if (!keepsHistory) return
        // Only "From u/name" with no words of your own isn't a search to keep (#281).
        if (splitAuthorQuery(q).first != null && splitAuthorQuery(q).second.isBlank()) return
        // A flair's posts open from a post's flair (#437): not a search you typed.
        if (splitFlairQuery(q).first != null) return
        val list = (listOf(q) + _state.value.recent.filter { it != q }).take(12)
        app.prefs.setStringList(recentKey, list)
        _state.update { it.copy(recent = list) }
    }

    fun removeRecent(entry: String) {
        val list = _state.value.recent - entry
        app.prefs.setStringList(recentKey, list)
        _state.update { it.copy(recent = list) }
    }

    /**
     * A community or user opened from the results (#149): it takes the place of
     * the search that found it in Recent, with its picture.
     */
    fun rememberOpened(kind: String, name: String, icon: String?) {
        if (!keepsHistory) return
        val q = _state.value.query
        val rest = _state.value.recent.filter { e ->
            e != q && parseRecent(e).let { it.kind != kind || !it.name.equals(name, ignoreCase = true) }
        }
        val list = (listOf(recentResult(kind, name, icon)) + rest).take(12)
        app.prefs.setStringList(recentKey, list)
        _state.update { it.copy(recent = list) }
    }

    fun clearRecent() {
        app.prefs.remove(recentKey)
        _state.update { it.copy(recent = emptyList()) }
    }

    fun clear() {
        request++
        job?.cancel()
        _state.update { it.copy(query = "", error = null, subsError = null, usersError = null, posts = emptyList(), subs = emptyList(), users = emptyList(), loading = false) }
    }

    /** Sort and time for the next search, without running one (a saved search sets both). */
    fun setFilters(sort: String, time: String) = _state.update { it.copy(sort = sort, time = time) }

    fun setSort(sort: String) {
        _state.update { it.copy(sort = sort) }
        search(_state.value.query, saveRecent = false)
    }

    fun setTime(time: String) {
        _state.update { it.copy(time = time) }
        search(_state.value.query, saveRecent = false)
    }

    /** [refresh]: a pull to refresh, which keeps the results on screen under its indicator (#487). */
    fun search(raw: String, saveRecent: Boolean = true, refresh: Boolean = false): Job? {
        val q = raw.trim()
        if (q.isEmpty()) return null
        if (saveRecent) saveRecent(q)
        val req = ++request
        // A new search: the old one's requests (first page or "more") are
        // dropped, and its paging state with them — a leftover loadingMore
        // otherwise blocked paging for good.
        job?.cancel()
        moreJob?.cancel()
        _state.update { it.copy(loading = !refresh, loadingMore = false, moreFailed = false, postsAfter = null, error = null, subsError = null, usersError = null, query = q) }
        val s = _state.value
        val repo = app.repository
        job = viewModelScope.launch {
            try {
                // In their own scope: a failed request (e.g. a 403) is thrown
                // here and caught below, instead of failing the launch and
                // crashing the app.
                suspend fun <T> attempt(f: suspend () -> List<T>): Result<List<T>> = try {
                    Result.success(if (subreddit == null) f() else emptyList())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
                val (p, sr, us) = coroutineScope {
                    val posts = async { repo.searchPosts(q, subreddit = subreddit, sort = s.sort, time = s.time) }
                    val subs = async { attempt { repo.searchSubreddits(q) } }
                    val users = async { attempt { repo.searchUsers(q) } }
                    Triple(posts.await(), subs.await(), users.await())
                }
                if (req != request) return@launch
                _state.update {
                    it.copy(
                        posts = p.items, postsAfter = p.after, loading = false,
                        subs = sr.getOrDefault(emptyList()), subsError = sr.exceptionOrNull(),
                        users = us.getOrDefault(emptyList()), usersError = us.exceptionOrNull(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (req != request) return@launch
                _state.update { it.copy(loading = false, error = e) } // shown instead of a misleading "No results"
            }
        }
        return job
    }

    fun loadMorePosts() {
        val s = _state.value
        val after = s.postsAfter
        if (after.isNullOrEmpty() || s.loadingMore || s.loading) return
        val req = request
        _state.update { it.copy(loadingMore = true, moreFailed = false) }
        moreJob = viewModelScope.launch {
            try {
                val page = app.repository.searchPosts(s.query, subreddit = subreddit, sort = s.sort, time = s.time, after = after)
                if (req != request) return@launch
                _state.update { cur ->
                    val seen = cur.posts.mapTo(HashSet()) { it.id }
                    cur.copy(posts = cur.posts + page.items.filter { it.id !in seen }, postsAfter = page.after)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep the cursor: the footer's Retry, or scrolling to the end again, retries.
                if (req == request) _state.update { it.copy(moreFailed = true) }
            } finally {
                if (req == request) _state.update { it.copy(loadingMore = false) }
            }
        }
    }

    companion object {
        private const val LEGACY_RECENT_KEY = "recent_searches"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(subreddit: String?, query: String?, sort: String? = null, time: String? = null) {
    val cs = MaterialTheme.colorScheme
    val vm = viewModel(key = "search_${subreddit ?: ""}") { SearchViewModel(subreddit) }
    val state by vm.state.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val nav = LocalNavigator.current
    val restricted = subreddit != null
    val initial = query?.trim().orEmpty()
    // A search in someone's posts ("author:name", from Profile) shows as a "From u/name"
    // chip in the field, which holds only your own words (#271).
    // A flair's posts ("flair_name:\"…\"", from a post's flair, #437) show as its tag the same way.
    val start = remember { splitAuthorQuery(state.query.ifEmpty { initial }).let { (a, rest) -> splitFlairQuery(rest).let { (f, words) -> Triple(a, f, words) } } }
    var author by rememberSaveable { mutableStateOf(start.first) }
    var flair by rememberSaveable { mutableStateOf(start.second) }
    var text by rememberSaveable { mutableStateOf(start.third) }
    fun withAuthor(words: String) = listOfNotNull(
        author?.let { "author:$it" }, flair?.let { "flair_name:\"$it\"" }, words.trim().ifEmpty { null },
    ).joinToString(" ")
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    /** Runs [q], the whole query (a recent or saved one may carry "author:"). */
    fun doSearch(q: String, save: Boolean = true) {
        val t = q.trim()
        if (t.isEmpty()) return
        val (a, rest) = splitAuthorQuery(t)
        val (f, words) = splitFlairQuery(rest)
        author = a
        flair = f
        if (text != words) text = words
        focusManager.clearFocus()
        vm.search(t, saveRecent = save)
    }

    LaunchedEffect(Unit) {
        app.savedSearches.refresh()
        if (state.query.isEmpty()) {
            // The opening query runs once: back here after clearing it, the field stays empty.
            if (!vm.started) {
                vm.started = true
                if (sort != null || time != null) vm.setFilters(sort ?: state.sort, time ?: state.time)
                if (initial.isNotEmpty()) {
                    doSearch(initial)
                    return@LaunchedEffect
                }
            }
            focus.requestFocus()
        }
    }
    val saved by app.savedSearches.items.collectAsStateWithLifecycle()
    val current = SavedSearch(state.query, subreddit, state.sort, state.time)
    val isSaved = state.query.isNotEmpty() && saved.any { it.key == current.key }

    /** A saved search here (same scope) runs in place; another subreddit's opens its own search. */
    fun runSaved(s: SavedSearch) {
        if (s.subreddit.equals(subreddit, ignoreCase = true)) {
            vm.setFilters(s.sort, s.time)
            doSearch(s.query, save = false)
        } else {
            nav.push(Route.Search(s.subreddit, s.query, s.sort, s.time))
        }
    }

    val tabs = if (restricted) listOf("Posts") else listOf("Posts", "Subreddits", "Users")
    val pager = rememberPagerState { tabs.size }
    // The tab picked before searching (#149): the pager isn't on screen until
    // there are results, so it can't scroll yet; the results open on this tab.
    var picked by rememberSaveable { mutableIntStateOf(pager.currentPage) }
    val results = state.query.isNotEmpty() && state.error == null
    LaunchedEffect(results) { if (results && pager.currentPage != picked) pager.scrollToPage(picked) }
    LaunchedEffect(pager.settledPage) { if (results) picked = pager.settledPage }

    // While typing (#190): communities named like it, asked once typing pauses. One small
    // request a pause; none inside a subreddit's search.
    val typing = !restricted && author == null && flair == null && text.trim().length >= 2 && text.trim() != state.query
    val hideNsfw = app.contentFilters.state.collectAsStateWithLifecycle().value.hidesNsfwInSearch
    val suggestions by produceState(emptyList<Subreddit>(), text, typing) {
        if (!typing) {
            value = emptyList()
            return@produceState
        }
        delay(350)
        value = runCatching { app.repository.subredditSuggestions(text) }.getOrDefault(value)
            .filter { !(hideNsfw && it.over18) }
    }

    Scaffold(
        topBar = {
            Column {
                // The field across the whole bar, its ← inside at the start (#285), as Gmail's.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(TopAppBarDefaults.windowInsets.add(WindowInsets(top = 2.dp)))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                        PillTextField(
                            value = text,
                            onValueChange = { text = it },
                            // As the "r/ and u/" setting shows names (#437).
                            placeholder = if (restricted) "Search in ${subredditName("r/$subreddit")}" else "Search Reddit",
                            // Grows out of the search box it was opened from (#271), its words with it (#285).
                            modifier = Modifier.fillMaxWidth().searchMorphField().focusRequester(focus),
                            placeholderModifier = Modifier.searchMorphFieldText(),
                            onSearch = { doSearch(withAuthor(it)) },
                            leadingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { nav.pop() }, Modifier.padding(start = 4.dp)) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                                    }
                                    author?.let { a ->
                                        TagChip(subredditName("u/$a"), "Search everyone's posts") {
                                            author = null
                                            if (text.isNotBlank() || flair != null) doSearch(withAuthor(text)) else vm.clear()
                                        }
                                    }
                                    flair?.let { f ->
                                        TagChip(f, "Search all posts", icon = flairIcon(f), look = FlairLooks.byText[f]) {
                                            flair = null
                                            if (text.isNotBlank() || author != null) doSearch(withAuthor(text)) else vm.clear()
                                        }
                                    }
                                }
                            },
                            trailing = if (text.isEmpty()) null else ({
                                Row {
                                    // Save this search (with its sort and time) to run again from here.
                                    if (state.query.isNotEmpty() && state.query == withAuthor(text)) {
                                        IconButton(onClick = {
                                            if (isSaved) {
                                                app.savedSearches.remove(current)
                                            } else {
                                                app.savedSearches.add(current)
                                                nav.showSnackbar("Search saved: it's listed here before you type")
                                            }
                                        }) {
                                            Icon(
                                                if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                if (isSaved) "Remove saved search" else "Save search",
                                                tint = if (isSaved) cs.primary else LocalContentColor.current,
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        text = ""
                                        vm.clear()
                                    }) { Icon(Icons.Rounded.Clear, "Clear") }
                                }
                            }),
                        )
                }
                if (!restricted) {
                    val selected = if (results) pager.currentPage else picked
                    // Looks like the profile's tabs (#335): its light divider, the picked tab in
                    // the accent colour and the others in the normal text colour.
                    PrimaryTabRow(
                        selectedTabIndex = selected,
                        containerColor = cs.surface,
                        divider = { HorizontalDivider(color = cs.surfaceVariant) },
                    ) {
                        tabs.forEachIndexed { i, t ->
                            Tab(
                                selected = selected == i,
                                onClick = {
                                    picked = i
                                    if (results) scope.launch { pager.animateScrollToPage(i) }
                                },
                                selectedContentColor = cs.primary,
                                unselectedContentColor = cs.onSurfaceVariant,
                                text = { Text(t) },
                            )
                        }
                    }
                }
            }
        },
        containerColor = cs.surface,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            when {
                state.error != null -> ErrorView(state.error, onRetry = { vm.search(state.query, saveRecent = false) })
                // One grouped container, as Recent and Saved (#290).
                typing -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 130.dp)) {
                    val rows = 1 + suggestions.size
                    item(key = "searchFor") {
                        Tile(
                            title = { Text("Search for “${text.trim()}”") },
                            modifier = Modifier.inGroup(0, rows, cs.surfaceContainerLow),
                            leading = { Icon(SearchIcon, null, Modifier.padding(horizontal = 8.dp)) },
                            onClick = { doSearch(withAuthor(text)) },
                        )
                    }
                    itemsIndexed(suggestions, key = { _, it -> it.name }) { i, s ->
                        ResultTile(
                            s.name, s.iconUrl, subredditName(s.namePrefixed), "${compactNumber(s.subscribers)} members",
                            Modifier.inGroup(i + 1, rows, cs.surfaceContainerLow),
                        ) {
                            vm.rememberOpened("r", s.name, s.iconUrl)
                            nav.openSubreddit(s.name)
                        }
                    }
                }
                state.query.isEmpty() -> EmptySearch(
                    saved = saved,
                    recent = state.recent,
                    onClear = vm::clearRecent,
                    onRemove = { e ->
                        scope.launch {
                            val r = parseRecent(e)
                            val label = if (r.kind == null) "“${r.name}”" else recentLabel(r)
                            if (confirmDialog("Remove $label?", "It leaves Recent.", "Remove")) vm.removeRecent(e)
                        }
                    },
                    onOpen = { r ->
                        vm.rememberOpened(r.kind!!, r.name, r.icon)
                        if (r.kind == "u") nav.openUser(r.name) else nav.openSubreddit(r.name)
                    },
                    onPick = { doSearch(it) },
                    onRerun = { doSearch(it, save = false) },
                    onSaved = ::runSaved,
                    onRemoveSaved = app.savedSearches::remove,
                )
                else -> HorizontalPager(pager, Modifier.fillMaxSize(), key = { tabs[it] }) { page ->
                    when {
                        tabs[page] == "Posts" -> PostsTab(state, vm)
                        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Loading() }
                        tabs[page] == "Subreddits" -> if (state.subsError != null) {
                            ErrorView(state.subsError, onRetry = { vm.search(state.query, saveRecent = false) })
                        } else {
                            // "Hide NSFW posts" (Content filters) keeps NSFW communities out too (#94).
                            val hideNsfw = app.contentFilters.state.collectAsStateWithLifecycle().value.hidesNsfwInSearch
                            val subs = if (hideNsfw) state.subs.filter { !it.over18 } else state.subs
                            RefreshableResults(subs.isEmpty(), "No subreddits found", vm, state.query) {
                                // One grouped container, its rows pressing as the app's others (#452).
                                itemsIndexed(subs, key = { _, it -> it.name }) { i, s ->
                                    ResultTile(
                                        s.name,
                                        s.iconUrl,
                                        subredditName(s.namePrefixed),
                                        "${compactNumber(s.subscribers)} members",
                                        Modifier.inGroup(i, subs.size, cs.surfaceContainerLow),
                                    ) {
                                        vm.rememberOpened("r", s.name, s.iconUrl)
                                        nav.openSubreddit(s.name)
                                    }
                                }
                            }
                        }
                        else -> if (state.usersError != null) {
                            ErrorView(state.usersError, onRetry = { vm.search(state.query, saveRecent = false) })
                        } else RefreshableResults(state.users.isEmpty(), "No users found", vm, state.query) {
                            itemsIndexed(state.users, key = { _, it -> it.name }) { i, u ->
                                ResultTile(
                                    u.name,
                                    u.iconUrl,
                                    userName(u.name),
                                    "${compactNumber(u.linkKarma + u.commentKarma)} karma",
                                    Modifier.inGroup(i, state.users.size, cs.surfaceContainerLow),
                                ) {
                                    vm.rememberOpened("u", u.name, u.iconUrl)
                                    nav.openUser(u.name)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A Recent entry: what you searched for ([kind] null), or a community ("r") or
 * user ("u") you opened from the results (#149), stored as a little JSON object
 * in the same list.
 */
private data class RecentSearch(val kind: String?, val name: String, val icon: String?)

private fun parseRecent(raw: String): RecentSearch {
    if (raw.startsWith("{")) {
        runCatching {
            val j = AppJson.parseToJsonElement(raw)
            val kind = j["t"].str()
            val name = j["n"].str()
            if (kind != null && name != null) return RecentSearch(kind, name, j["i"].str())
        }
    }
    return RecentSearch(null, raw, null)
}

private fun recentResult(kind: String, name: String, icon: String?): String = buildJsonObject {
    put("t", kind)
    put("n", name)
    if (icon != null) put("i", icon)
}.toString()

private fun recentLabel(r: RecentSearch): String = if (r.kind == "u") userName(r.name) else subredditName("r/${r.name}")

/** A row's place in a connected container, as in Settings: round only where the container starts or ends. */
@Composable
private fun Modifier.inGroup(i: Int, count: Int, color: Color): Modifier =
    padding(start = 16.dp, end = 16.dp, bottom = 2.dp).groupRowClip(i == 0, i == count - 1).background(color)

@Composable
private fun EmptySearch(
    saved: List<SavedSearch>,
    recent: List<String>,
    onClear: () -> Unit,
    onRemove: (String) -> Unit,
    onOpen: (RecentSearch) -> Unit,
    onPick: (String) -> Unit,
    onRerun: (String) -> Unit,
    onSaved: (SavedSearch) -> Unit,
    onRemoveSaved: (SavedSearch) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    if (recent.isEmpty() && saved.isEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(SearchIcon, null, Modifier.size(56.dp), tint = cs.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text("Search posts, subreddits and users", color = cs.onSurfaceVariant)
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 130.dp)) {
        if (saved.isNotEmpty()) {
            item(key = "h_saved") {
                Text(
                    "Saved",
                    Modifier.padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 8.dp),
                    color = cs.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            itemsIndexed(saved, key = { _, it -> "s_" + it.key }) { i, s ->
                Tile(
                    title = { Text(s.query) },
                    modifier = Modifier.inGroup(i, saved.size, cs.surfaceContainerLow),
                    subtitle = {
                        Text(
                            listOfNotNull(
                                s.subreddit?.let { "in r/$it" } ?: "all of Reddit",
                                SEARCH_SORTS[s.sort] ?: s.sort,
                                s.time.takeIf { it != "all" }?.let { SEARCH_TIMES[it] ?: it },
                            ).joinToString(" · "),
                        )
                    },
                    leading = { Icon(Icons.Rounded.Bookmark, null, tint = cs.primary) },
                    trailing = {
                        IconButton(onClick = { onRemoveSaved(s) }) { Icon(Icons.Rounded.Close, "Remove saved search", Modifier.size(18.dp)) }
                    },
                    onClick = { onSaved(s) },
                )
            }
        }
        if (recent.isNotEmpty()) item(key = "h_recent") {
            Row(Modifier.padding(start = 20.dp, top = 8.dp, end = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Recent", Modifier.weight(1f), color = cs.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onClear) { Text("Clear") }
            }
        }
        // Long-press one to remove it (#149), as in Explore's Recently visited.
        itemsIndexed(recent, key = { _, it -> it }) { i, e ->
            val r = remember(e) { parseRecent(e) }
            if (r.kind == null) {
                // A search in someone's posts: your words, and their "u/name" tag at the end (#281).
                val (author, words) = remember(r.name) { splitAuthorQuery(r.name) }
                Tile(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(words, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (author != null) {
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = CircleShape, color = cs.secondaryContainer, contentColor = cs.onSecondaryContainer) {
                                    Text("u/$author", Modifier.padding(horizontal = 10.dp, vertical = 3.dp), fontSize = 12.sp, maxLines = 1)
                                }
                            }
                        }
                    },
                    modifier = Modifier.inGroup(i, recent.size, cs.surfaceContainerLow),
                    leading = { Icon(Icons.Rounded.History, null) },
                    trailing = {
                        IconButton(onClick = { onRerun(r.name) }) { Icon(Icons.Rounded.NorthWest, "Search again", Modifier.size(18.dp)) }
                    },
                    onClick = { onPick(r.name) },
                    onLongClick = { onRemove(e) },
                )
            } else {
                Tile(
                    title = { Text(recentLabel(r)) },
                    // As tall as a search's row, which has its ↖ button.
                    modifier = Modifier.inGroup(i, recent.size, cs.surfaceContainerLow).heightIn(min = 64.dp),
                    leading = { LetterAvatar(r.name, 28.dp, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = r.icon) },
                    onClick = { onOpen(r) },
                    onLongClick = { onRemove(e) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefreshableResults(
    empty: Boolean,
    emptyLabel: String,
    vm: SearchViewModel,
    query: String,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    var refreshing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    RefreshBox(
        refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                try {
                    vm.search(query, saveRecent = false, refresh = true)?.join()
                } finally {
                    refreshing = false
                }
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 8.dp, bottom = 130.dp)) {
            if (empty) {
                item {
                    Spacer(Modifier.height(120.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(emptyLabel) }
                }
            } else {
                content()
            }
        }
    }
}

@Composable
private fun ResultTile(name: String, iconUrl: String?, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Tile(
        title = { Text(title) },
        modifier = modifier,
        subtitle = { Text(subtitle) },
        leading = { LetterAvatar(name, 40.dp, cs.secondaryContainer, cs.onSecondaryContainer, imageUrl = iconUrl) },
        onClick = onClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostsTab(state: SearchState, vm: SearchViewModel) {
    var refreshing by remember { mutableStateOf(false) }
    // "Hide NSFW posts" (Content filters) applies to results too (#94).
    val hideNsfw = app.contentFilters.state.collectAsStateWithLifecycle().value.hidesNsfwInSearch
    val posts = remember(state.posts, hideNsfw) { if (hideNsfw) state.posts.filter { !it.over18 } else state.posts }
    val scope = rememberCoroutineScope()
    val nav = LocalNavigator.current
    val listState = rememberLazyListState()
    // Back from Browse media: the post it ended on comes to the top.
    val latestPosts by rememberUpdatedState(posts)
    LaunchedEffect(vm) {
        vm.browsedTo.filterNotNull().collect { id ->
            vm.browsedTo.value = null
            val i = latestPosts.indexOfFirst { it.id == id }
            if (i >= 0) listState.scrollToItem(i)
        }
    }
    val fab = rememberFabScroll()
    Box(Modifier.fillMaxSize().nestedScroll(fab)) {
    Column(Modifier.fillMaxSize()) {
        // The chips stay through a search (#58), so the new pick can be seen landing.
        FilterBar(state, vm)
        if (state.loading) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { Loading() }
        } else RefreshBox(
            refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    try {
                        vm.search(state.query, saveRecent = false, refresh = true)?.join()
                    } finally {
                        refreshing = false
                    }
                }
            },
            modifier = Modifier.weight(1f),
        ) {
            // Page in more results 5 cards from the end.
            LoadMoreNearEnd(listState, fromEnd = 5, page = state.posts.size to state.postsAfter, onLoadMore = vm::loadMorePosts)
            LazyColumn(
                Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(start = 10.dp, top = 6.dp, end = 10.dp, bottom = 130.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (posts.isEmpty()) {
                    item {
                        Spacer(Modifier.height(120.dp))
                        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text("No posts found") }
                    }
                } else {
                    items(posts, key = { it.id }, contentType = { "post_${it.type}" }) { PostCard(it) }
                    if (state.loadingMore || state.moreFailed) {
                        item(key = "__more") {
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                if (state.loadingMore) Loading() else LoadMoreFailed(vm::loadMorePosts)
                            }
                        }
                    }
                }
            }
        }
    }
        // The results' images and videos full screen, one per page, as a feed's (r/IlayFR): a
        // floating button, as Home's, folding to its icon on the way down (#457).
        if (!state.loading && posts.any(::isBrowsableMedia)) {
            CollapsingFab(
                // Filled, as the app's other floating buttons; the ⋯ panel's stays outlined (#459).
                Icons.Rounded.VideoLibrary,
                "Browse media",
                fab.expanded,
                { openSearchMediaBrowser(nav, vm, listState) },
                Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(16.dp),
            )
        }
    }
}

@Composable
private fun FilterBar(state: SearchState, vm: SearchViewModel) {
    val cs = MaterialTheme.colorScheme
    var timeOpen by remember { mutableStateOf(false) }
    // The sorts as filter chips, as a feed's; the time range a label-less clock button cutting
    // the row off at the end, as the Profile tab's sort (#457), so it's never scrolled away.
    // No divider under it: the tabs' is just above (#457).
    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { // even, above and below (#506)
        LazyRow(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 10.dp, end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for ((k, label) in SEARCH_SORTS) item(key = k) {
                FeedChip(label, selected = k == state.sort) { vm.setSort(k) }
            }
        }
        // Reddit's search filters any sort by time (#255).
        val label = "Time: " + (SEARCH_TIMES[state.time] ?: "All time")
        val press = rememberPressShape(20.dp)
        // The same room either side of it as the Profile tab's sort button (#462).
        Box(Modifier.padding(horizontal = 6.dp)) {
            Box(
                Modifier.size(40.dp).clip(press.shape)
                    .background(cs.surfaceContainerHigh)
                    .clickable(press.source, ripple(), onClickLabel = label) { timeOpen = true }
                    .semantics { contentDescription = label; role = Role.Button },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Schedule, null, Modifier.size(20.dp), tint = if (state.time == "all") cs.onSurface else cs.primary)
            }
            DropdownMenu(timeOpen, onDismissRequest = { timeOpen = false }) {
                for ((k, label) in SEARCH_TIMES) {
                    DropdownMenuItem(
                        text = { Text(label) },
                        trailingIcon = if (k == state.time) ({ Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)) }) else null,
                        onClick = {
                            timeOpen = false
                            vm.setTime(k)
                        },
                    )
                }
            }
        }
    }
}

/** How the flairs tapped this run look (#437), by their text: the search tag draws them so. */
internal object FlairLooks {
    val byText = HashMap<String, UserFlair>()
}

/** "flair_name:\"Flair\" rest" → ("Flair", "rest"): a community's posts with a flair (#437). */
fun splitFlairQuery(q: String): Pair<String?, String> {
    val m = Regex("""(?i)(?:^|\s)flair_name:"([^"]+)"""").find(q) ?: return null to q.trim()
    val rest = (q.substring(0, m.range.first) + " " + q.substring(m.range.last + 1)).trim().replace(Regex("""\s+"""), " ")
    return m.groupValues[1] to rest
}

/** "author:name rest" → ("name", "rest"): a search in someone's posts, and your own words (#271). */
fun splitAuthorQuery(q: String): Pair<String?, String> {
    val m = Regex("""(?i)(?:^|\s)author:(\S+)""").find(q) ?: return null to q.trim()
    val rest = (q.substring(0, m.range.first) + " " + q.substring(m.range.last + 1)).trim().replace(Regex("""\s+"""), " ")
    return m.groupValues[1] to rest
}

/**
 * The "u/name" tag at the start of the search field, × to search everyone again (#271):
 * right after ←, its name as the "r/ and u/" setting shows names (#314). A flair's tag
 * (#437) has the flair's icon, as Calm's flair pill.
 */
@Composable
private fun TagChip(label: String, removeLabel: String, icon: ImageVector? = null, look: UserFlair? = null, onRemove: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    // A flair as the post showed it (#437): its images drawn, not their ":name:" codes. One not
    // seen this run (a saved search) shows its words alone.
    val (text, emoji) = if (look != null) {
        rememberFlairText(look)
    } else {
        remember(label) { AnnotatedString(label.replace(Regex(":[\\w-]+:"), "").trim().ifEmpty { label }) } to emptyMap<String, InlineTextContent>()
    }
    val shownIcon = icon.takeIf { emoji.isEmpty() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = cs.primaryContainer) {
            Row(Modifier.padding(start = if (shownIcon != null) 10.dp else 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (shownIcon != null) {
                    Icon(shownIcon, null, Modifier.size(16.dp), tint = cs.onPrimaryContainer)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text, Modifier.widthIn(max = 160.dp), style = MaterialTheme.typography.labelLarge,
                    color = cs.onPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis, inlineContent = emoji,
                )
                IconButton(onClick = onRemove, Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, removeLabel, Modifier.size(16.dp), tint = cs.onPrimaryContainer)
                }
            }
        }
        Spacer(Modifier.width(4.dp))
    }
}
