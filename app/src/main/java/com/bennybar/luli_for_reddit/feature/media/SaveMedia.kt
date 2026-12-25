package com.bennybar.luli_for_reddit.feature.media

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.net.Http
import com.bennybar.luli_for_reddit.ui.Overlays
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

// Reddit's CDN (v.redd.it) closes the connection mid-stream for requests
// without a real User-Agent, so set one and allow a generous timeout.
private const val DOWNLOAD_UA =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36"

private val downloadClient by lazy { Http.client.newBuilder().readTimeout(90, TimeUnit.SECONDS).build() }

internal fun mimeFor(ext: String, isVideo: Boolean): String = when (ext) {
    "png" -> "image/png"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "jpg", "jpeg" -> "image/jpeg"
    "mp4" -> "video/mp4"
    else -> if (isVideo) "video/mp4" else "image/jpeg"
}

/**
 * Downloads [url] into [dest], reporting (received, total) every 128 KB.
 * Cancelling the caller aborts a blocked connect or read at once, not at the
 * next chunk or the read timeout.
 */
internal suspend fun downloadTo(url: String, dest: File, onProgress: (Long, Long) -> Unit) = withContext(Dispatchers.IO) {
    val req = Request.Builder().url(url).header("User-Agent", DOWNLOAD_UA).build()
    val call = downloadClient.newCall(req)
    // Closes the connection as soon as cancellation starts: the blocked
    // execute()/read() below then throws. (A completion handler would only run
    // after that blocked call returned.)
    val closer = launch(start = CoroutineStart.UNDISPATCHED) {
        try {
            awaitCancellation()
        } finally {
            call.cancel()
        }
    }
    try {
        call.execute().use { res ->
            if (!res.isSuccessful) throw IOException("HTTP ${res.code}")
            val body = res.body
            val total = body.contentLength().coerceAtLeast(0)
            dest.outputStream().use { out ->
                body.byteStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    var got = 0L
                    var lastEmit = 0L
                    while (true) {
                        ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        out.write(buf, 0, n)
                        got += n
                        if (got - lastEmit > 128 * 1024 || got == total) {
                            lastEmit = got
                            onProgress(got, total)
                        }
                    }
                }
            }
        }
    } catch (e: IOException) {
        ensureActive() // cancelled: the closed connection's error is a cancellation
        throw e
    } finally {
        closer.cancel()
    }
}

/**
 * A saved file's name (without extension): the post's [title] (#212), without
 * the characters file systems refuse and cut to 80, else `ilay_<ts>`.
 */
internal fun savedFileName(title: String?, ts: Long): String {
    val clean = title.orEmpty()
        .replace(Regex("""[\\/:*?"<>|\p{Cntrl}]"""), " ")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .take(80)
        .trimEnd(' ', '.')
        .trimStart('.')
    return clean.ifEmpty { "ilay_$ts" }
}

/**
 * Fetches [url] to a temp file and copies it into [folder], else the gallery's "Ilay"
 * album. True if it went into [folder]. [suffix] follows the name (a gallery image's
 * number); [onSoundLost] is told when a Reddit video's sound couldn't be added.
 */
private suspend fun fetchAndStore(
    url: String,
    isVideo: Boolean,
    title: String?,
    folder: MediaFolder?,
    suffix: String = "",
    onSoundLost: () -> Unit = {},
    onProgress: (Long, Long) -> Unit,
): Boolean {
    val clean = url.substringBefore('?')
    var ext = if ('.' in clean.substringAfterLast('/')) clean.substringAfterLast('.').lowercase() else ""
    // An HLS playlist is saved as its mp4 (#261).
    if (ext.isEmpty() || ext.length > 4 || ext == "m3u8") ext = if (isVideo) "mp4" else "jpg"
    val ts = System.currentTimeMillis()
    val tmp = File(app.context.cacheDir, "luli_$ts.$ext")
    try {
        // Reddit's own videos: with their sound (stored as a separate file).
        if (isVideo && android.net.Uri.parse(url).host == "v.redd.it") {
            if (!downloadRedditVideo(url, tmp, onProgress)) onSoundLost()
        } else {
            downloadTo(url, tmp, onProgress)
        }
        val mime = mimeFor(ext, isVideo)
        // Named after the post (#212); the folder / gallery adds " (1)" to a repeat.
        val name = "${savedFileName(title, ts)}$suffix.$ext"
        if (folder != null && app.media.saveToFolder(folder, tmp, name, mime)) return true
        insertIntoGallery(tmp, name, mime, isVideo)
        return false
    } finally {
        tmp.delete()
    }
}

/**
 * Download all (#416): a gallery's images, one after another, in its order, under one
 * dialog counting them, and one message at the end rather than one per image.
 */
internal suspend fun saveAllMedia(urls: List<String>, title: String? = null) {
    val nav = app.navigatorOrNull ?: return
    val folder = app.media.folder.value
    val progress = MutableStateFlow(0L to 0L)
    val index = MutableStateFlow(0)
    val finished = MutableStateFlow(false)
    val job = app.scope.launch(Dispatchers.IO) {
        var inFolder = 0
        var failed = 0
        try {
            urls.forEachIndexed { i, url ->
                index.value = i
                progress.value = 0L to 0L
                try {
                    // Numbered: the gallery refuses more than a few dozen files of one name, and
                    // every image of a post would be saved under its title.
                    if (fetchAndStore(url, false, title, folder, suffix = " ${i + 1}") { got, total -> progress.value = got to total }) inFolder++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Not only a failed download: the gallery or the folder can refuse the file
                    // too, and nothing on the app scope would catch that.
                    if (!isActive) throw CancellationException()
                    failed++
                }
            }
            finished.value = true
            val saved = urls.size - failed
            val where = if (inFolder == saved && folder != null) folder.name else "your gallery"
            nav.showSnackbar(
                if (failed == 0) "Saved $saved images to $where"
                else "Saved $saved of ${urls.size} images to $where; $failed couldn't be saved",
            )
        } catch (e: CancellationException) {
            finished.value = true
            nav.showSnackbar("Download cancelled after ${index.value} of ${urls.size}")
            throw e
        }
    }
    job.invokeOnCompletion { finished.value = true }
    app.scope.launch {
        Overlays.show<Unit> { done ->
            LaunchedEffect(Unit) {
                finished.first { it }
                done(null)
            }
            val i by index.collectAsStateWithLifecycle()
            SavingDialog(progress, onCancel = { job.cancel() }, verb = "Saving ${i + 1} of ${urls.size}")
        }
    }
    job.join()
}

/**
 * The download behind [saveMediaToGallery]: fetches [url] to a temp file,
 * then copies it into the picked folder, else the gallery's "Ilay" album:
 * Pictures/Ilay for images *and* videos, as the Flutter build's gal plugin
 * saved them, so existing users keep one album. Named by [savedFileName].
 * Runs on the app scope, so leaving the
 * screen doesn't abort a save; the dialog's Cancel does.
 */
internal suspend fun saveMedia(url: String, isVideo: Boolean, title: String? = null) {
    val nav = app.navigatorOrNull ?: return
    val folder = app.media.folder.value
    val progress = MutableStateFlow(0L to 0L) // (received, total)
    val finished = MutableStateFlow(false)

    val job = app.scope.launch(Dispatchers.IO) {
        try {
            var soundLost = false
            val inFolder = fetchAndStore(url, isVideo, title, folder, onSoundLost = { soundLost = true }) { got, total -> progress.value = got to total }
            finished.value = true
            // A Reddit video's sound is a separate file: say so when it couldn't be added.
            val saved = if (soundLost) "Saved without sound" else "Saved"
            nav.showSnackbar(
                if (inFolder) "$saved to ${folder!!.name}"
                else if (folder == null) "$saved to your gallery"
                else "Couldn't open ${folder.name}, so ${saved.lowercase()} to your gallery. Pick the folder again in Settings.",
            )
        } catch (e: CancellationException) {
            finished.value = true
            nav.showSnackbar("Download cancelled")
            throw e
        } catch (e: IOException) {
            finished.value = true
            nav.showSnackbar(if (isActive) "Could not save" else "Download cancelled")
        } catch (e: Exception) {
            finished.value = true
            nav.showSnackbar("Could not save: ${e.message ?: e}")
        }
    }

    // Cancelled before the download even started: the body never ran, so
    // close the dialog (and report) from here.
    job.invokeOnCompletion { cause ->
        if (!finished.value && cause is CancellationException) nav.showSnackbar("Download cancelled")
        finished.value = true
    }
    app.scope.launch {
        Overlays.show<Unit> { done ->
            LaunchedEffect(Unit) {
                finished.first { it }
                done(null)
            }
            SavingDialog(progress, onCancel = { job.cancel() })
        }
    }
    job.join()
}

/** MediaStore insert into Pictures/Ilay — videos too, like gal did (no storage permission needed). */
private fun insertIntoGallery(file: File, name: String, mime: String, isVideo: Boolean) {
    val resolver = app.context.contentResolver
    val collection = if (isVideo) {
        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    } else {
        MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
    }
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Ilay")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val uri = resolver.insert(collection, values) ?: throw IOException("The gallery refused the file")
    try {
        resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        throw e
    }
}

private fun mb(bytes: Long) = String.format(Locale.US, "%.1f", bytes / 1048576.0)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SavingDialog(progress: StateFlow<Pair<Long, Long>>, onCancel: () -> Unit, verb: String = "Saving") {
    val p by progress.collectAsStateWithLifecycle()
    val (received, total) = p
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        text = {
            // Material 3 Expressive's wavy bar: filling up when the size is known, travelling otherwise.
            Column {
                Text(if (total > 0) "$verb… ${mb(received)} / ${mb(total)} MB" else "$verb…")
                Spacer(Modifier.height(16.dp))
                if (total > 0) {
                    LinearWavyProgressIndicator(
                        progress = { (received.toFloat() / total).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}
