package com.bennybar.luli_for_reddit.state

import com.bennybar.luli_for_reddit.settings.showsCommentPictures
import androidx.compose.runtime.staticCompositionLocalOf
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.post.CommentTree
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.Post
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * Commenters' profile pictures (#133), by lowercased name. Reddit's comments .json has
 * none. They come by account id, 100 a request, for every new commenter (#519: at most
 * 200 at a time, the rest marked asked anyway, left a long thread's later commenters
 * without one): the first page, the full page and loaded "more replies" (#217). With the
 * website sign-in too, on the API host as the session (#501): it used to read pictures
 * from extra GraphQL comment pages, a few at most, so later replies went without.
 * Kept here for this thread and the next ones. In memory only.
 */
class AuthorAvatars {
    private val _icons = MutableStateFlow<Map<String, String>>(emptyMap())
    val icons: StateFlow<Map<String, String>> = _icons
    /** Account ids already asked for (found or not). */
    private val askedIds = HashSet<String>()

    /**
     * [comments]' authors not known yet, by account id (each asked for once): a thread's first
     * page, a long one's full page, loaded replies. Nothing with the setting off. A thread isn't
     * itself marked as asked for: left early, or its request failed, it never got its pictures (#544).
     */
    suspend fun loadAuthors(comments: List<Comment>) {
        if (!app.settings.value.showsCommentPictures) return
        val known = _icons.value
        val ids = CommentTree.flatten(comments, emptySet())
            .filter { it.authorFullname.startsWith("t2_") && it.author.lowercase() !in known }
            .map { it.authorFullname }.distinct().filter { askedIds.add(it) }
        // Each batch shows as it comes; one that fails twice, and those after it, are asked again next time.
        ids.chunked(100).forEachIndexed { i, batch ->
            val found = try {
                try {
                    app.repository.getUserIcons(batch)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    delay(RETRY_WAIT_MS)
                    app.repository.getUserIcons(batch)
                }
            } catch (e: CancellationException) {
                askedIds.removeAll(ids.drop(i * 100).toSet())
                throw e
            } catch (_: Exception) {
                askedIds.removeAll(ids.drop(i * 100).toSet())
                return
            }
            add(found)
        }
    }

    /** Posters waiting to be asked for, by account id. Main thread only. */
    private val pending = LinkedHashSet<String>()
    private var flush: Job? = null

    /**
     * A card shows [post] (#270): its poster's picture is asked for together with the
     * other cards shown about now, so a page of posts costs one request (100 a request).
     * Nothing with the setting off.
     */
    fun wantPoster(post: Post) {
        // Settings › Poster's picture, or a layout that always shows it (Compact cards, #284).
        val s = app.settings.value
        if (!s.postAvatars && !s.postDisplay.showsPosters) return
        // The post brought its poster's picture (GraphQL, the website sign-in): no request.
        post.authorIcon?.let { icon ->
            if (_icons.value[post.author.lowercase()] != icon) add(mapOf(post.author.lowercase() to icon))
            return
        }
        want(post.author, post.authorFullname)
    }

    /**
     * [author]'s picture (account id [id]), asked for with the others wanted about now: a
     * post card's poster, an Inbox row's sender (#315).
     */
    fun want(author: String, id: String?) {
        if (id == null || !id.startsWith("t2_") || author.lowercase() in _icons.value || !askedIds.add(id)) return
        pending += id
        if (flush?.isActive == true) return
        flush = app.scope.launch {
            delay(POSTER_BATCH_WAIT_MS)
            while (pending.isNotEmpty()) {
                val batch = pending.take(100)
                pending.removeAll(batch.toSet())
                val found = try {
                    app.repository.getUserIcons(batch)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    askedIds.removeAll(batch.toSet())
                    return@launch
                }
                add(found)
            }
        }
    }

    private fun add(found: Map<String, String>) {
        if (found.isEmpty()) return
        _icons.update { old ->
            // Bounded: the oldest go first.
            val all = LinkedHashMap(old).apply { putAll(found) }
            if (all.size <= MAX) all else all.entries.drop(all.size - MAX).associate { it.key to it.value }
        }
    }

    private companion object {
        const val MAX = 3000
        const val POSTER_BATCH_WAIT_MS = 300L
        const val RETRY_WAIT_MS = 3_000L
    }
}

/** [AuthorAvatars.icons] for a thread's rows, read once at its top. */
val LocalAuthorIcons = staticCompositionLocalOf<Map<String, String>> { emptyMap() }

/** Settings › Profile pictures in comments › None (#369): no picture or initial beside the name. */
val LocalHideAuthorDots = staticCompositionLocalOf { false }
