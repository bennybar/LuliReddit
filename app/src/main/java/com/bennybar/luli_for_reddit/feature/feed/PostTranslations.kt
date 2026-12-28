package com.bennybar.luli_for_reddit.feature.feed

import kotlinx.coroutines.Job
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.Translate
import com.bennybar.luli_for_reddit.feature.post.snack
import com.bennybar.luli_for_reddit.feature.settings.PickOption
import com.bennybar.luli_for_reddit.feature.settings.pickOption
import com.bennybar.luli_for_reddit.model.Post
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A post's texts and their translation. */
class PostTranslation(private val from: Post, private val title: String, private val body: String) {
    /** [p] translated; as it is once its own text is another (edited since, or a card that got its full post). */
    fun applyTo(p: Post): Post = if (p.title == from.title && p.selftext == from.selftext) p.copy(title = title, selftext = body) else p
}

/** Posts translated in the feeds, until the app closes: one by one (their ⋯ menu or a swipe, r/IlayFR), or their titles by themselves (#547). */
object PostTranslations {
    private val _state = MutableStateFlow<Map<String, PostTranslation>>(emptyMap())
    val state: StateFlow<Map<String, PostTranslation>> = _state

    /** Translates [post], or shows its original again. */
    suspend fun toggle(post: Post) {
        settled += post.id
        if (post.id in state.value) _state.update { it - post.id } else translate(post)
    }

    /** Posts [autoTitle] is done with: looked at, or shown in the original by hand. */
    private val settled = HashSet<String>()
    private val waiting = LinkedHashMap<String, Post>()
    private var batch: Job? = null
    private var pausedUntil = 0L
    private var told = false

    /**
     * A card shows [post], with Settings › Auto-translate titles in feeds (#547): its title is
     * translated with those of the other cards shown about now, one request for the lot. Main thread only.
     */
    fun autoTitle(post: Post) {
        if (post.id in settled || post.id in state.value || System.currentTimeMillis() < pausedUntil) return
        waiting[post.id] = post
        if (batch?.isActive == true) return
        batch = app.scope.launch {
            while (waiting.isNotEmpty()) {
                delay(300)
                val posts = waiting.values.toList()
                waiting.clear()
                try {
                    translateTitles(posts)
                    settled += posts.map { it.id }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Out of quota, offline: not again for every card scrolled past, and said once.
                    pausedUntil = System.currentTimeMillis() + 60_000
                    waiting.clear()
                    if (!told) snack("Couldn't translate titles: ${e.message}")
                    told = true
                }
            }
        }
    }

    private suspend fun translateTitles(posts: List<Post>) {
        val ctx = app.context
        // With its text, a title's language is surer.
        val byLanguage = posts.groupBy { Translate.detect(ctx, "${it.title}\n${it.selftext}") }
        for ((from, group) in byLanguage) {
            val to = Translate.autoTarget(from ?: continue, Translate.targets(ctx, from)) ?: continue
            val titles = Translate.translate(ctx, group.map { it.title }, from, to) ?: continue
            _state.update { old -> old + group.zip(titles).filter { (p, _) -> p.id !in old && p.id !in settled }.associate { (p, title) -> p.id to PostTranslation(p, title, p.selftext) } }
        }
    }

    private suspend fun translate(post: Post) {
        val ctx = app.context
        val from = Translate.detect(ctx, "${post.title}\n${post.selftext}") ?: return snack("Couldn't tell which language this post is in")
        val targets = Translate.targets(ctx, from)
        val to = when (targets.size) {
            0 -> return snack(Translate.noTargets(from))
            1 -> targets.single()
            else -> pickOption(targets.map { PickOption(it, "Translate to ${Translate.languageName(it)}") }, null) ?: return
        }
        // Only when it takes a moment: the phone's own is done at once.
        val slow = app.scope.launch { delay(700); snack("Translating…") }
        val out = try {
            // The whole text, as the post's page translates it: opened later, it's already there.
            Translate.translate(ctx, listOf(post.title, post.selftext).filter { it.isNotEmpty() }, from, to)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return snack("Couldn't translate: ${e.message}")
        } finally {
            slow.cancel()
        }
        if (out == null) return Translate.explainFailure(ctx, from, to)
        _state.update { it + (post.id to PostTranslation(post, out.first(), out.drop(1).firstOrNull().orEmpty())) }
    }
}
