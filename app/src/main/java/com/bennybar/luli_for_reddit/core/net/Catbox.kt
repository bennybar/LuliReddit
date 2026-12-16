package com.bennybar.luli_for_reddit.core.net

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit

/**
 * Uploads bytes to catbox.moe — a free, anonymous file host (no account / API
 * key) that accepts images and video. Returns the public direct URL.
 *
 * Used for media Reddit can't host natively: videos in comment replies and
 * any attachment in a private message. Anyone with the (unguessable) URL can
 * reach the file — surface that before uploading.
 */
suspend fun uploadToCatbox(bytes: ByteArray, filename: String): String {
    val body = MultipartBody.Builder().setType(MultipartBody.FORM)
        .addFormDataPart("reqtype", "fileupload")
        .addFormDataPart("fileToUpload", filename, bytes.toRequestBody())
        .build()
    val req = Request.Builder().url("https://catbox.moe/user/api.php").post(body).build()
    // An upload that never finishes (a network that blocks or crawls to Catbox) ends with an
    // error instead of spinning on (#488): a minute and a half, plus a second per 50 KB.
    val client = Http.client.newBuilder().callTimeout(90L + bytes.size / 50_000L, TimeUnit.SECONDS).build()
    val text = try {
        client.await(req).use { withContext(Dispatchers.IO) { it.body.string() } }.trim()
    } catch (_: InterruptedIOException) {
        throw Exception("Catbox didn't finish the upload in time. Try again, or a smaller file.")
    }
    // A web page instead of a link: something on the way (a network block page) answered.
    if (text.startsWith("<")) throw Exception("Upload failed: Catbox couldn't be reached from this network")
    if (!text.startsWith("http")) throw Exception("Upload failed: ${text.ifEmpty { "empty response" }}")
    return text
}
