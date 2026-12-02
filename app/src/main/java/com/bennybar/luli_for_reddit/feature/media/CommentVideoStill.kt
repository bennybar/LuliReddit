package com.bennybar.luli_for_reddit.feature.media

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.core.net.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/** A comment video's shape (width / height) and first frame, when it could be read. */
class VideoStill(val aspect: Float, val frame: Bitmap?)

/**
 * A still for a video uploaded into a comment (#385). Reddit sends nothing about these but the
 * `reddit.com/link/…/video/<id>/player` link in the text: no size, no thumbnail. The video's
 * DASH manifest has its size and its mp4s; the first frame is read from the smallest of them
 * (only its start is downloaded). Kept for the session, the last few dozen.
 */
object CommentVideoStills {
    private const val MAX = 40
    private val cache = object : LinkedHashMap<String, VideoStill>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, VideoStill>) = size > MAX
    }

    fun cached(id: String): VideoStill? = synchronized(cache) { cache[id] }

    /** The still for v.redd.it video [id], or null when its manifest can't be read. */
    suspend fun load(id: String): VideoStill? {
        cached(id)?.let { return it }
        val base = "https://v.redd.it/$id"
        val manifest = runCatching {
            Http.client.await(Request.Builder().url("$base/DASHPlaylist.mpd").build()).use { r ->
                if (r.isSuccessful) withContext(Dispatchers.IO) { r.body.string() } else null
            }
        }.getOrNull() ?: return null
        val reps = dashVideoRepresentations(manifest)
        val largest = reps.maxByOrNull { it.width * it.height } ?: return null
        val frame = withContext(Dispatchers.IO) {
            // The smallest file that still makes a sharp enough card.
            val source = reps.sortedBy { it.height }.firstOrNull { minOf(it.width, it.height) >= 270 } ?: largest
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource("$base/${source.file}", emptyMap())
                r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            } finally {
                runCatching { r.release() }
            }
        }
        return VideoStill(largest.width.toFloat() / largest.height, frame).also { synchronized(cache) { cache[id] = it } }
    }
}

internal data class DashRepresentation(val width: Int, val height: Int, val file: String)

private val representationRe = Regex("""<Representation\b([^>]*)>\s*<BaseURL>([^<]+)</BaseURL>""")
private fun attr(attrs: String, name: String) = Regex("""\b$name="(\d+)"""").find(attrs)?.groupValues?.get(1)?.toIntOrNull()

/** A DASH manifest's video representations (those with a size), in file order. */
internal fun dashVideoRepresentations(manifest: String): List<DashRepresentation> =
    representationRe.findAll(manifest).mapNotNull { m ->
        val attrs = m.groupValues[1]
        val w = attr(attrs, "width") ?: return@mapNotNull null
        val h = attr(attrs, "height") ?: return@mapNotNull null
        if (w <= 0 || h <= 0) null else DashRepresentation(w, h, m.groupValues[2].trim())
    }.toList()
