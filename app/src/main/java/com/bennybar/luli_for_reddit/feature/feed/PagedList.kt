package com.bennybar.luli_for_reddit.feature.feed

import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.Flow
import com.bennybar.luli_for_reddit.ui.RefreshBox
import com.bennybar.luli_for_reddit.ui.Loading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bennybar.luli_for_reddit.model.Listing
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.ui.friendlyError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State of a [PagedSource]. */
data class PagedState<T>(
    val items: List<T> = emptyList(),
    val after: String? = null,
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val moreFailed: Boolean = false, // the last next-page request failed: the footer offers Retry
    val error: Throwable? = null,
) {
    val hasMore: Boolean get() = !after.isNullOrEmpty()
}

/**
 * An infinite list backed by a `fetch(after)` callback. A ViewModel, so it
 * survives navigating to a post and back (and rotation).
 */
class PagedSource<T>(private val fetch: suspend (String?) -> Listing<T>) : ViewModel() {
    private val _state = MutableStateFlow(PagedState<T>())
    val state: StateFlow<PagedState<T>> = _state

    /** Set by Browse media on close (the post it ended on, #465): the list scrolls to it. */
    val browsedTo = MutableStateFlow<String?>(null)
    /** A refresh that failed with rows on screen: they stay, and the list says why, once (a snackbar). */
    var refreshError: Throwable? = null
    private var lastLoaded = 0L
    private var loadJob: Job? = null
    private var moreJob: Job? = null
    private var started = false

    fun start() {
        if (started) return
        started = true
        load()
    }

    /** (Re)loads the first page. [silent] keeps the list (and position) on screen. */
    fun load(silent: Boolean = false): Job {
        loadJob?.cancel()
        // A page being fetched belongs to the old list: its rows and cursor
        // mustn't land on the new first page.
        moreJob?.cancel()
        moreJob = null
        _state.update { it.copy(loadingMore = false) }
        if (!silent) _state.update { it.copy(loading = true, error = null) }
        refreshError = null
        return viewModelScope.launch {
            try {
                val listing = fetch(null)
                _state.value = PagedState(listing.items, listing.after, loading = false)
                lastLoaded = System.currentTimeMillis()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A silent (stale) refresh failing shouldn't blow away the list. Neither should a
                // pull to refresh: the error view is for a list with nothing to show.
                if (!silent) {
                    if (_state.value.items.isNotEmpty()) refreshError = e
                    _state.update { if (it.items.isEmpty()) it.copy(error = e, loading = false) else it.copy(loading = false) }
                }
            }
        }.also { loadJob = it }
    }

    /**
     * Returning to this list after a pushed route is popped: silently refresh
     * if the data has gone stale (no full-screen spinner, keeps the place).
     */
    fun refreshIfStale(maxAgeMillis: Long = 5 * 60_000L) {
        if (!_state.value.loading && System.currentTimeMillis() - lastLoaded > maxAgeMillis) load(silent = true)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore) return
        _state.update { it.copy(loadingMore = true, moreFailed = false) }
        moreJob = viewModelScope.launch {
            try {
                val listing = fetch(s.after)
                // Only onto the list this page continues (not one refreshed meanwhile).
                _state.update { if (it.after != s.after) it else it.copy(items = it.items + listing.items, after = listing.after, loadingMore = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { if (it.after != s.after) it else it.copy(loadingMore = false, moreFailed = true) }
            }
        }
    }
}

/** A [PagedSource] for [key], scoped to the current screen. */
@Composable
fun <T> rememberPagedSource(key: String, fetch: suspend (String?) -> Listing<T>): PagedSource<T> {
    val source = viewModel(key = key) { PagedSource(fetch) }
    LaunchedEffect(source) { source.start() }
    return source
}

/** Generic infinite-scroll list with pull-to-refresh. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> PagedList(
    source: PagedSource<T>,
    itemKey: (T) -> Any,
    modifier: Modifier = Modifier,
    /** On the list itself (inside its pull-to-refresh), e.g. a nestedScroll. */
    listModifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 10.dp, top = 8.dp, end = 10.dp, bottom = 130.dp),
    emptyLabel: String = "Nothing here",
    contentType: (T) -> Any? = { null },
    /** How old the list may be before a return from a pushed route reloads it. */
    staleAfterMillis: Long = 5 * 60_000L,
    /** Each new value scrolls the list to its top. */
    scrollTop: Flow<Int>? = null,
    /** The gap between rows; 0 for a connected group of rows (#321). */
    itemSpacing: Dp = 8.dp,
    /** A row that needs its place in the list (a connected group's first and last round off). */
    rowContent: (@Composable (item: T, index: Int, count: Int) -> Unit)? = null,
    /** The list's scroll state, for a caller that needs to know what's showing (Browse media, #465). */
    listState: LazyListState? = null,
    itemContent: @Composable (T) -> Unit = {},
) {
    val state by source.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    // Only a return from a pushed route (as Flutter's didPopNext) — not the
    // app coming back to the foreground, which would replace the list under
    // the user and lose their place.
    val nav = LocalNavigator.current
    val owner = LocalLifecycleOwner.current
    var coveredByRoute by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        coveredByRoute = nav.controller.currentBackStackEntry !== owner
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (coveredByRoute) source.refreshIfStale(staleAfterMillis)
        coveredByRoute = false
    }
    fun refresh() {
        scope.launch {
            refreshing = true
            com.bennybar.luli_for_reddit.feature.media.RevealedMedia.ids.clear() // blurred again (#535)
            try {
                source.load().join()
                source.refreshError?.let {
                    source.refreshError = null
                    nav.showSnackbar(friendlyError(it))
                }
            } finally {
                refreshing = false
            }
        }
    }

    when {
        state.loading && state.items.isEmpty() -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Loading()
        }
        state.error != null -> LazyColumn(modifier.fillMaxSize()) {
            item {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Could not load.\n${friendlyError(state.error)}", textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { source.load() }) { Text("Retry") }
                }
            }
        }
        state.items.isEmpty() -> RefreshBox(refreshing, onRefresh = ::refresh, modifier = modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize().then(listModifier)) {
                item {
                    Spacer(Modifier.height(120.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(emptyLabel) }
                }
            }
        }
        else -> RefreshBox(refreshing, onRefresh = ::refresh, modifier = modifier.fillMaxSize()) {
            val listState = listState ?: rememberLazyListState()
            LaunchedEffect(listState, scrollTop) { scrollTop?.drop(1)?.collect { listState.animateScrollToItem(0) } }
            LoadMoreNearEnd(listState, fromEnd = 4, page = state.items.size to state.after, onLoadMore = source::loadMore)
            val items = remember(state.items) { state.items.distinctBy(itemKey) }
            val latestItems by androidx.compose.runtime.rememberUpdatedState(items)
            LaunchedEffect(source, listState) {
                source.browsedTo.collect { key ->
                    if (key == null) return@collect
                    source.browsedTo.value = null
                    val i = latestItems.indexOfFirst { itemKey(it) == key }
                    if (i >= 0) listState.scrollToItem(i)
                }
            }
            LazyColumn(
                Modifier.fillMaxSize().then(listModifier),
                state = listState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(itemSpacing),
            ) {
                if (rowContent != null) {
                    itemsIndexed(items, key = { _, it -> itemKey(it) }, contentType = { _, it -> contentType(it) }) { i, it -> rowContent(it, i, items.size) }
                } else {
                    items(items, key = itemKey, contentType = contentType) { itemContent(it) }
                }
                item(key = "__footer") {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        when {
                            state.loadingMore -> Loading()
                            state.moreFailed -> LoadMoreFailed(source::loadMore)
                            !state.hasMore && items.isNotEmpty() -> Text("— end —", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Infinite-scroll trigger: calls [onLoadMore] while the last visible row is
 * within [fromEnd] rows of the end. Like Flutter (which asks on every
 * scroll/build near the end), it asks again whenever the loaded [page]
 * changes (new rows, or a new cursor after an empty page) and whenever a new
 * scroll starts there (retrying a failed page) — not only when the end first
 * comes into view, which stalled short lists. [onLoadMore] must ignore calls
 * while a page is in flight or there is no more.
 */
@Composable
fun LoadMoreNearEnd(listState: LazyListState, fromEnd: Int, page: Any?, onLoadMore: () -> Unit) {
    val currentPage by rememberUpdatedState(page)
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: return@snapshotFlow null
            if (last < info.totalItemsCount - fromEnd) null else currentPage to listState.isScrollInProgress
        }.distinctUntilChanged().collect { if (it != null) loadMore() }
    }
}

/**
 * A list's footer after its next page failed. Paging otherwise only retries
 * when a new scroll starts near the end, which nobody guesses.
 */
@Composable
internal fun LoadMoreFailed(onRetry: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Couldn't load more", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = onRetry) { Text("Retry") }
    }
}
