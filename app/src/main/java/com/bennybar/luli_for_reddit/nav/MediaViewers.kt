package com.bennybar.luli_for_reddit.nav

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * A full-screen media viewer. Not a NavHost destination: viewers are drawn
 * as a transparent overlay above the current screen (the Flutter build's
 * non-opaque fade route), so swipe-to-dismiss reveals the feed underneath.
 */
@Serializable
sealed interface MediaViewer {
    /**
     * [thumb] and [from] for a community's or user's picture (#287): it grows out of its
     * circle at [from] (left, top, width, height in root pixels), showing the [thumb] the
     * circle already has until the full picture is in, and shrinks back into it on close.
     * A post's or comment's picture grows out of its spot the same way (#319): [source] is
     * its key in MediaSources (a comment's image is found by its address), [aspect] the
     * picture's width / height when known.
     */
    @Serializable data class Image(
        val url: String,
        val title: String? = null,
        val thumb: String? = null,
        val from: List<Float> = emptyList(),
        val source: String? = null,
        val aspect: Float = 0f,
    ) : MediaViewer

    @Serializable data class Gallery(
        val urls: List<String>,
        val widths: List<Int> = emptyList(),
        val heights: List<Int> = emptyList(),
        val title: String? = null,
        val initialIndex: Int = 0,
        // The gallery's key in MediaSources: it grows out of the tapped image (#319).
        val source: String? = null,
    ) : MediaViewer

    /**
     * [source], [aspect] and [thumb] as for [Image] (#326): it grows out of the card's or the
     * post's video or GIF, showing [thumb] (the still the spot has) until the clip plays.
     */
    @Serializable data class Video(
        val url: String,
        val title: String? = null,
        val downloadUrl: String? = null,
        val externalUrl: String? = null,
        val gif: Boolean = false, // a GIF's mp4: it always loops (#156)
        val source: String? = null,
        val aspect: Float = 0f,
        val thumb: String? = null,
    ) : MediaViewer

    /**
     * Browse media (#103): every media post of the feed [feedKey], paged
     * vertically, from the first one at or below the post [startId].
     */
    @Serializable data class Feed(val feedKey: String, val startId: String? = null) : MediaViewer
}

/** The open viewers, bottom to top. Each fades in (220ms) and out (180ms) before it leaves. */
class ViewerStack(restored: List<MediaViewer> = emptyList()) {
    class Entry(val viewer: MediaViewer, val id: Long, visible: Boolean) {
        val visibility = MutableTransitionState(visible).apply { targetState = true }
        val closing get() = !visibility.targetState

        /** How far a back swipe has gone, 0 → 1 (#332); kept as it was when the swipe closes it. */
        var back by mutableFloatStateOf(0f)
    }

    private var nextId = 0L
    val entries = mutableStateListOf<Entry>().apply { restored.forEach { add(Entry(it, nextId++, visible = true)) } }

    val isOpen get() = entries.any { !it.closing }

    /** The post Browse media is on, set as its page settles: Back to it reopens there (r/IlayFR). */
    var browsingPostId: String? = null

    /** Fades in, or with [visible] is there at once. */
    fun open(viewer: MediaViewer, visible: Boolean = false) {
        entries += Entry(viewer, nextId++, visible)
    }

    /** Fades out the top viewer; false when none is open. */
    fun closeTop(): Boolean {
        val top = entries.lastOrNull { !it.closing } ?: return false
        top.visibility.targetState = false
        return true
    }

    fun clear() = entries.clear()

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** Survives activity recreation, like the NavHost back stack. */
        val Saver: Saver<ViewerStack, Any> = listSaver(
            save = { s -> s.entries.filter { !it.closing }.map { json.encodeToString(MediaViewer.serializer(), it.viewer) } },
            restore = { list -> ViewerStack(list.mapNotNull { runCatching { json.decodeFromString(MediaViewer.serializer(), it) }.getOrNull() }) },
        )
    }
}
