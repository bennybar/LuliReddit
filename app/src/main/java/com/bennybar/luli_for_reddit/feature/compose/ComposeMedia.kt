package com.bennybar.luli_for_reddit.feature.compose

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File
import java.util.UUID

/** A picture or video picked for a post, with a gallery picture's caption and link. */
data class Picked(val uri: Uri, val name: String, val mime: String?, val caption: String = "", val link: String = "") {
    fun toJson(): JsonObject = buildJsonObject {
        put("uri", uri.toString()); put("name", name); mime?.let { put("mime", it) }
        if (caption.isNotEmpty()) put("caption", caption)
        if (link.isNotEmpty()) put("link", link)
    }

    companion object {
        fun fromJson(j: JsonElement?): Picked? {
            val uri = j["uri"].str()?.let(Uri::parse) ?: return null
            // A kept copy that's gone (cleared storage): nothing to restore.
            if (uri.scheme == "file" && uri.path?.let { File(it).exists() } != true) return null
            return Picked(uri, j["name"].str() ?: "file", j["mime"].str(), j["caption"].str().orEmpty(), j["link"].str().orEmpty())
        }
    }
}

/**
 * Picked files are copied into the app (files/compose_media), so a post's draft keeps
 * them: the picker's own links stop working once the screen is gone. Copies are deleted
 * with the draft, and ones no draft names any more on the next New post.
 */
object ComposeMedia {
    private const val DIR = "compose_media"

    private fun dir(context: Context) = File(context.filesDir, DIR).apply { mkdirs() }

    /** A copy of [uri] in the app; the picker's own link when copying fails (kept this session only). */
    suspend fun keep(context: Context, uri: Uri, fallbackName: String): Picked = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val name = displayName(context, uri)?.ifEmpty { null } ?: fallbackName
        val mime = cr.getType(uri)
        val ext = name.substringAfterLast('.', "").takeIf { it.length in 1..5 && it.all(Char::isLetterOrDigit) }
            ?: mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) } ?: "bin"
        val file = File(dir(context), "${UUID.randomUUID()}.$ext")
        val copied = runCatching {
            cr.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } } != null
        }.getOrDefault(false)
        if (copied) Picked(Uri.fromFile(file), name, mime) else Picked(uri, name, mime).also { file.delete() }
    }

    /** Deletes [p]'s copy (nothing for a picker link). */
    fun delete(context: Context, p: Picked) {
        val path = p.uri.path ?: return
        if (p.uri.scheme == "file") File(path).takeIf { it.parentFile == dir(context) }?.delete()
    }

    /** Deletes the copies none of [drafts] (saved draft JSON) names. */
    suspend fun purge(context: Context, drafts: List<String>) = withContext(Dispatchers.IO) {
        val named = drafts.joinToString("\n")
        dir(context).listFiles()?.forEach { if (!named.contains(it.name)) it.delete() }
    }
}
