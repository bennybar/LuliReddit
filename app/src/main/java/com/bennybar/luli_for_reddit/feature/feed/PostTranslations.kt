package com.bennybar.luli_for_reddit.feature.feed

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

/** Posts translated in the feeds, one by one (their ⋯ menu or a swipe, r/IlayFR), until the app closes. */
object PostTranslations {
    private val _state = MutableStateFlow<Map<String, PostTranslation>>(emptyMap())
    val state: StateFlow<Map<String, PostTranslation>> = _state

    /** Translates [post], or shows its original again. */
    suspend fun toggle(post: Post) = if (post.id in state.value) _state.update { it - post.id } else translate(post)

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
