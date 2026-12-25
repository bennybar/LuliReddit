package com.bennybar.luli_for_reddit.feature.compose

import com.bennybar.luli_for_reddit.ui.rememberPressShape
import com.bennybar.luli_for_reddit.ui.sendingButtonColors
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.isTrue
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import com.bennybar.luli_for_reddit.core.str
import com.bennybar.luli_for_reddit.data.InlineMedia
import com.bennybar.luli_for_reddit.data.PostRules
import com.bennybar.luli_for_reddit.feature.markdown.MarkdownToolbar
import com.bennybar.luli_for_reddit.feature.markdown.RedditMarkdown
import com.bennybar.luli_for_reddit.feature.markdown.mdInsertBlock
import com.bennybar.luli_for_reddit.model.Flair
import com.bennybar.luli_for_reddit.model.Subreddit
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.ui.ConnectedChoice
import com.bennybar.luli_for_reddit.ui.Loading
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.ui.subredditName
import com.bennybar.luli_for_reddit.ui.switchThumb
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.File

private val PostType.icon: ImageVector
    get() = when (this) {
        PostType.TEXT -> Icons.AutoMirrored.Rounded.Notes
        PostType.LINK -> Icons.Rounded.Link
        PostType.IMAGES -> Icons.Rounded.Collections
        PostType.VIDEO -> Icons.Rounded.Videocam
    }

/** Communities you posted in lately, newest first: the picker shows them first. */
private const val RECENT_SUBS_KEY = "composeRecentSubs"

private suspend fun readBytes(context: Context, uri: Uri): ByteArray = readUriBytes(context, uri)

/**
 * A JPEG poster frame for a video (Reddit needs one for video posts). A video
 * the frame can't be read from gets a black one: never the video itself as
 * "poster.jpg".
 */
private suspend fun posterFrame(context: Context, uri: Uri): ByteArray = withContext(Dispatchers.IO) {
    val frame = runCatching {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(context, uri)
            r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } finally {
            r.release()
        }
    }.getOrNull() ?: Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.BLACK) }
    ByteArrayOutputStream().use { out ->
        frame.compress(Bitmap.CompressFormat.JPEG, 75, out)
        out.toByteArray()
    }
}

/** A picked file's size in bytes, when known. */
private suspend fun sizeOf(context: Context, uri: Uri): Long? = withContext(Dispatchers.IO) {
    if (uri.scheme == "file") return@withContext uri.path?.let { File(it).length() }
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        }
    }.getOrNull()
}

/** "1:23" for a video's length, when it can be read. */
private suspend fun videoLength(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(context, uri)
            r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } finally {
            r.release()
        }
    }.getOrNull()?.let { ms -> "%d:%02d".format(ms / 60_000, ms / 1000 % 60) }
}

/**
 * An error for display, as the Flutter build showed it: a Reddit API error
 * reads "HTTP 403 (reason)", followed by Reddit's own message when it sent one.
 */
internal fun errorText(e: Throwable): String {
    if (e is RedditApiException) {
        val head = e.toString()
        val msg = e.message
        return when {
            msg.isNullOrBlank() -> head
            msg.contains("HTTP ${e.statusCode}") -> msg // already says it
            else -> "$head: $msg"
        }
    }
    return (e.message ?: e.toString()).removePrefix("Exception: ")
}

/** A post draft as saved: everything on the screen, picked files as their kept copies. */
private class PostDraft(
    val sr: String = "",
    val title: String = "",
    val body: String = "",
    val url: String = "",
    val type: PostType = PostType.TEXT,
    val flair: Flair? = null,
    val nsfw: Boolean = false,
    val spoiler: Boolean = false,
    val oc: Boolean = false,
    val sendReplies: Boolean = true,
    val images: List<Picked> = emptyList(),
    val video: Picked? = null,
) {
    /** Something worth keeping (the community alone isn't). */
    val hasContent get() = title.isNotBlank() || body.isNotBlank() || url.isNotBlank() || images.isNotEmpty() || video != null
}

private fun parseDraft(raw: String?, opened: String?): PostDraft {
    val fallback = PostDraft(sr = bareSubreddit(opened.orEmpty()))
    if (raw == null) return fallback
    return runCatching {
        val m = AppJson.parseToJsonElement(raw)
        PostDraft(
            sr = m["sr"].str()?.takeIf { it.isNotBlank() } ?: fallback.sr,
            title = m["title"].str() ?: "",
            body = m["body"].str() ?: "",
            url = m["url"].str() ?: "",
            type = draftPostType(m),
            flair = m["flairId"].str()?.takeIf { it.isNotEmpty() }?.let { Flair(it, m["flairText"].str() ?: "") },
            nsfw = m["nsfw"].isTrue(),
            spoiler = m["spoiler"].isTrue(),
            oc = m["oc"].isTrue(),
            sendReplies = !m["noReplies"].isTrue(),
            images = m["images"].arr().orEmpty().mapNotNull(Picked::fromJson),
            video = Picked.fromJson(m["video"]),
        )
    }.getOrDefault(fallback) // ignore a malformed draft
}

/** New post: text / link / images / video, community rules, flair, tags, preview, drafts per community. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitScreen(subreddit: String?) {
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme

    // The draft for this community (a draft for another one stays with it).
    // Not one that's being sent right now (New post opened again meanwhile): Post would send it twice.
    val restored = remember { draftToRestore(subreddit) { if (app.drafts.isSending(it)) null else app.drafts.get(it) } }
    val draft = remember { parseDraft(restored?.second, subreddit) }
    var draftKey by remember { mutableStateOf(restored?.first ?: postDraftKey(draft.sr)) }
    // The community the draft is kept under: the field once it's left or one is picked, so
    // a name still being typed never saves over (or clears) the drafts its letters spell.
    var committed by remember { mutableStateOf(if (draftKey == POST_DRAFT_KEY) "" else bareSubreddit(draft.sr)) }
    // The key whose kept draft is another New post screen's (it was being sent as this one
    // opened, or moved there): this post is never saved over it, nor clears it.
    var heldKey by remember { mutableStateOf(draftKey.takeIf { restored == null && app.drafts.isSending(it) }) }
    // "You have a draft for r/x" is up: leaving the field again doesn't ask twice.
    var askingDraft by remember { mutableStateOf(false) }
    var sr by remember { mutableStateOf(draft.sr) }
    var title by remember { mutableStateOf(draft.title) }
    var body by remember { mutableStateOf(TextFieldValue(draft.body, TextRange(draft.body.length))) }
    var url by remember { mutableStateOf(draft.url) }
    var type by remember { mutableStateOf(draft.type) }
    var images by remember { mutableStateOf(draft.images) }
    var video by remember { mutableStateOf(draft.video) }
    var videoInfo by remember { mutableStateOf<String?>(null) }
    // The picked video is more than Ilay can upload: Post says so instead of trying.
    var videoProblem by remember { mutableStateOf<PostProblem?>(null) }
    var nsfw by remember { mutableStateOf(draft.nsfw) }
    var spoiler by remember { mutableStateOf(draft.spoiler) }
    var oc by remember { mutableStateOf(draft.oc) }
    var sendReplies by remember { mutableStateOf(draft.sendReplies) }
    var busy by remember { mutableStateOf(false) }
    var busyLabel by remember { mutableStateOf<String?>(null) }
    var uploadingInline by remember { mutableStateOf(false) }
    // The photos and videos added to the text this time, by asset id: the preview
    // shows them from the phone (Reddit serves an upload only once the post exists).
    var inlineLocal by remember { mutableStateOf(mapOf<String, Uri>()) }
    var error by remember { mutableStateOf<String?>(null) }
    var errorField by remember { mutableStateOf<PostField?>(null) }
    var attempted by remember { mutableStateOf(false) }
    var flairs by remember { mutableStateOf<List<Flair>>(emptyList()) }
    var flair by remember { mutableStateOf(draft.flair) }
    var flairsFor by remember { mutableStateOf("") }
    var flairsFailed by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf<PostRules?>(null) }
    var rulesFor by remember { mutableStateOf("") }
    var rulesOpen by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }
    var hasDraft by remember { mutableStateOf(restored != null) }
    // The screen is gone (Back while it was sending): the send still finishes, without navigating.
    var left by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { left = true } }

    val scroll = rememberScrollState()
    // The error shows at the top of the form, scrolled to: at the end it was often under the keyboard.
    LaunchedEffect(error) { if (error != null) scroll.animateScrollTo(0) }

    val name = bareSubreddit(sr)
    val check = PostDraftCheck(type, title, body.text, url, images.size, video != null, flair != null)
    // Problems show as you type where there's something to judge; all of them once Post was tapped.
    val problems = postProblems(check, rules.takeIf { rulesFor.equals(name, true) }).filter { p ->
        attempted || when (p.field) {
            PostField.TITLE -> title.isNotBlank()
            PostField.BODY -> body.text.isNotBlank()
            PostField.URL -> url.isNotBlank()
            PostField.TYPE -> true
            else -> false
        }
    }
    fun problemFor(field: PostField) = problems.firstOrNull { it.field == field }?.message
        ?: error.takeIf { errorField == field }

    /** The community's flairs and rules, once per name; a failed load is tried again on the next look. */
    /**
     * Another community typed or picked: its flair goes at once, with the old list, so a
     * post sent before the new list arrives never carries the old community's flair.
     * (A restored draft's flair is kept: it's for this community.)
     */
    fun communityChanged(value: String) {
        val n = bareSubreddit(value)
        if (!n.equals(bareSubreddit(sr), true)) {
            flair = null
            flairs = emptyList()
            flairsFor = ""
            flairsFailed = false
        }
        sr = value
    }

    fun loadCommunity() {
        val n = bareSubreddit(sr)
        if (n.isEmpty()) return
        if (!n.equals(flairsFor, true)) {
            flairsFor = n
            flairsFailed = false
            flairs = emptyList()
            scope.launch {
                try {
                    val f = app.repository.loadLinkFlairs(n)
                    if (!bareSubreddit(sr).equals(n, true)) return@launch // a later community's answer wins
                    flairs = f
                    // A draft's flair takes its template's colours (and keeps its own words).
                    flair = flair?.let { mine -> f.firstOrNull { it.id == mine.id }?.let { t -> if (t.editable) t.copy(text = mine.text) else t } ?: mine.takeIf { f.isEmpty() } }
                } catch (_: Exception) {
                    if (bareSubreddit(sr).equals(n, true)) {
                        flairsFor = ""
                        flairsFailed = true
                    }
                }
            }
        }
        if (!n.equals(rulesFor, true)) {
            rulesFor = n
            rules = null
            scope.launch {
                val r = runCatching { app.repository.getPostRules(n) }.getOrNull()
                if (!bareSubreddit(sr).equals(n, true)) return@launch
                if (r == null) rulesFor = "" else rules = r
            }
        }
    }

    fun draftJson(): String = buildJsonObject {
        put("sr", committed); put("title", title); put("body", body.text); put("url", url); put("type", type.name)
        flair?.let { put("flairId", it.id); put("flairText", it.text) }
        if (nsfw) put("nsfw", true)
        if (spoiler) put("spoiler", true)
        if (oc) put("oc", true)
        if (!sendReplies) put("noReplies", true)
        if (images.isNotEmpty()) put("images", buildJsonArray { images.forEach { add(it.toJson()) } })
        video?.let { put("video", it.toJson()) }
    }.toString()

    fun saveDraft() {
        // A community alone isn't a draft (opening New post from a community page).
        val content = title.isNotBlank() || body.text.isNotBlank() || url.isNotBlank() || images.isNotEmpty() || video != null
        // Under the community it was last placed in, not the name being typed.
        val key = postDraftKey(committed)
        // Another screen's post is going out under this key: this one stays in memory, and
        // is kept once that draft is gone (sent; one that failed stays, as it's the one kept).
        if (!busy && app.drafts.isSending(key)) heldKey = key
        if (heldKey == key) {
            if (app.drafts.isSending(key) || app.drafts.get(key) != null) {
                hasDraft = false
                return
            }
            heldKey = null
        }
        if (key != draftKey) {
            if (draftKey != heldKey) app.drafts.clear(draftKey)
            draftKey = key
        }
        if (content) {
            app.drafts.save(key, draftJson(), buildJsonObject { put("kind", "post"); put("title", title); put("sub", committed) })
        } else {
            app.drafts.clear(key)
        }
        hasDraft = content
    }

    fun clearDraftAndFiles(user: String = app.session.username) {
        if (draftKey != heldKey) app.drafts.clear(draftKey, user)
        images.forEach { ComposeMedia.delete(context, it) }
        video?.let { ComposeMedia.delete(context, it) }
    }

    /** Another community's draft [d], kept under [key], into the form. */
    fun openDraft(key: String, d: PostDraft) {
        draftKey = key
        heldKey = null
        title = d.title
        body = TextFieldValue(d.body, TextRange(d.body.length))
        url = d.url
        type = d.type
        images = d.images
        video = d.video
        nsfw = d.nsfw
        spoiler = d.spoiler
        oc = d.oc
        sendReplies = d.sendReplies
        // Its flair, as when a draft opens with the screen (the list may have arrived already).
        flair = d.flair?.let { mine -> flairs.firstOrNull { it.id == mine.id }?.let { t -> if (t.editable) t.copy(text = mine.text) else t } ?: mine.takeIf { flairs.isEmpty() } }
        hasDraft = true
    }

    /**
     * The community field was left, or one was picked: its flairs and rules, and the draft
     * moves to it. A community with a draft of its own: that one opens when nothing is
     * written yet, else it's asked which to keep (Cancel puts the old community back).
     */
    fun commitCommunity() {
        loadCommunity()
        val n = bareSubreddit(sr)
        // Sending or sent: the post isn't kept again as the screen goes.
        if (busy || askingDraft || n.equals(committed, true)) return
        val key = postDraftKey(n)
        val other = app.drafts.get(key)?.takeIf { key != draftKey && !app.drafts.isSending(key) }?.let { parseDraft(it, n) }?.takeIf { it.hasContent }
        val content = title.isNotBlank() || body.text.isNotBlank() || url.isNotBlank() || images.isNotEmpty() || video != null
        if (other == null) {
            committed = n
            saveDraft()
            return
        }
        if (!content) {
            if (draftKey != heldKey) app.drafts.clear(draftKey)
            committed = n
            openDraft(key, other)
            return
        }
        askingDraft = true
        scope.launch {
            // true: open that draft; false: replace it; null: neither.
            val open = Overlays.show<Boolean> { done ->
                AlertDialog(
                    onDismissRequest = { done(null) },
                    title = { Text(if (n.isEmpty()) "You have a draft with no community" else "You have a draft for r/$n") },
                    text = { Text("Open that draft and drop this post, or replace it with this post?") },
                    confirmButton = { TextButton(onClick = { done(true) }) { Text("Open that draft") } },
                    dismissButton = {
                        Row {
                            TextButton(onClick = { done(null) }) { Text("Cancel") }
                            TextButton(onClick = { done(false) }) { Text("Replace it", color = cs.error) }
                        }
                    },
                )
            }
            askingDraft = false
            when (open) {
                true -> {
                    clearDraftAndFiles()
                    committed = n
                    openDraft(key, other)
                }
                false -> {
                    other.images.forEach { ComposeMedia.delete(context, it) }
                    other.video?.let { ComposeMedia.delete(context, it) }
                    committed = n
                    heldKey = null
                    saveDraft()
                }
                // Both drafts stay: the post goes back to the community it was in.
                null -> {
                    communityChanged(committed)
                    loadCommunity()
                    saveDraft()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        commitCommunity()
        // Kept copies no post draft names any more (posted, deleted, another device's backup).
        val drafts = app.prefs.keys().filter { it.startsWith("draft_$POST_DRAFT_KEY") }.mapNotNull { app.prefs.getString(it) }
        ComposeMedia.purge(context, drafts + listOfNotNull(restored?.second))
    }
    LaunchedEffect(video) {
        videoProblem = null
        val v = video ?: return@LaunchedEffect run { videoInfo = null }
        val size = sizeOf(context, v.uri)
        videoInfo = listOfNotNull(videoLength(context, v.uri), size?.let { "${it / (1024 * 1024)} MB" }).joinToString(" · ").ifEmpty { null }
        val limit = minOf(150L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 3)
        if (size != null && size > limit) {
            val tooBig = PostProblem(PostField.MEDIA, "This video is ${size / (1024 * 1024)} MB; the most Ilay can upload is ${limit / (1024 * 1024)} MB. Pick a shorter one.")
            error = tooBig.message
            errorField = tooBig.field
            videoProblem = tooBig
        }
    }

    fun keepPicked(uris: List<Uri>, fallback: String, then: (List<Picked>) -> Unit) {
        if (uris.isEmpty()) return
        scope.launch {
            busyLabel = "Adding…"
            val kept = uris.mapIndexed { i, u -> ComposeMedia.keep(context, u, if (uris.size > 1) "${fallback.substringBefore('.')}$i.${fallback.substringAfter('.')}" else fallback) }
            busyLabel = null
            then(kept)
            saveDraft()
        }
    }
    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { list ->
        keepPicked(list, "image.jpg") { added -> images = (images + added).take(20) }
    }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        keepPicked(listOfNotNull(u), "video.mp4") { added ->
            video?.let { ComposeMedia.delete(context, it) }
            video = added.firstOrNull()
        }
    }
    // Photos and videos inside a text post: uploaded at once, then a line in the body at the caret.
    val pickInline = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
        if (u == null) return@rememberLauncherForActivityResult
        uploadingInline = true
        scope.launch {
            try {
                val mime = context.contentResolver.getType(u) ?: mimeForImage(displayName(context, u) ?: "")
                val fileName = displayName(context, u) ?: if (mime.startsWith("video/")) "video.mp4" else "image.jpg"
                val line = app.repository.uploadInlineMedia(readBytes(context, u), fileName, mime)
                InlineMedia.find(line).firstOrNull()?.let { (_, id) -> inlineLocal = inlineLocal + (id to u) }
                val e = mdInsertBlock(body.text, body.selection.start, body.selection.end, line)
                body = TextFieldValue(e.text, TextRange(e.selStart, e.selEnd))
                saveDraft()
            } catch (e: Exception) {
                error = "Couldn't add the file: ${postErrorText(e)}"
                errorField = PostField.BODY
            } finally {
                uploadingInline = false
            }
        }
    }

    fun rememberCommunity(n: String) {
        val recent = (listOf(n) + (app.prefs.getStringList(RECENT_SUBS_KEY) ?: emptyList()).filterNot { it.equals(n, true) }).take(8)
        app.prefs.setStringList(RECENT_SUBS_KEY, recent)
    }

    fun posted(n: String, id: String, user: String, note: String? = null) {
        // The draft of the account that posted, whoever is signed in by now.
        clearDraftAndFiles(user)
        rememberCommunity(n)
        // Left while it was sending: only the word that it went up.
        if (!left) {
            nav.pop()
            if (id.isNotEmpty()) nav.push(Route.Post(n, id))
        }
        nav.showSnackbar(note ?: if (id.isEmpty()) "Posted" else "Posted in r/$n")
    }

    fun submit() {
        attempted = true
        error = null
        errorField = null
        if (name.isEmpty()) {
            error = "Choose a community."
            errorField = PostField.SUBREDDIT
            return
        }
        val all = postProblems(check, rules.takeIf { rulesFor.equals(name, true) }) + listOfNotNull(videoProblem.takeIf { type == PostType.VIDEO })
        if (all.isNotEmpty()) {
            error = if (all.size == 1) all[0].message else "Fix these first:\n" + all.joinToString("\n") { "• ${it.message}" }
            errorField = all[0].field
            return
        }
        busy = true
        val t = title.trim()
        val text = body.text.trim()
        val repo = app.repository
        val started = System.currentTimeMillis()
        val user = app.session.username
        // (Not a key another screen's send holds: that mark is its own.)
        val sendingKey = draftKey.takeIf { it != heldKey }
        sendingKey?.let { app.drafts.setSending(it, user, true) }
        // Before every request: [repo] follows the session, so after an account switch
        // the rest of the post would go out as the other account.
        fun sameAccount() {
            if (app.session.username != user) throw Exception("You switched accounts, so this wasn't sent")
        }
        // On the app scope: leaving the screen mustn't cancel a post Reddit may already have.
        app.scope.launch {
            try {
                var id: String
                when (type) {
                    PostType.TEXT -> {
                        sameAccount()
                        val rich = if (InlineMedia.contains(text)) repo.richtextJson(text) else null
                        sameAccount()
                        id = repo.submitPost(name, t, "self", text = text, nsfw = nsfw, spoiler = spoiler, sendReplies = sendReplies, flair = flair, richtextJson = rich)
                    }
                    PostType.LINK -> {
                        sameAccount()
                        id = repo.submitPost(name, t, "link", text = text, url = url.trim(), nsfw = nsfw, spoiler = spoiler, sendReplies = sendReplies, flair = flair)
                    }
                    PostType.IMAGES -> if (images.size == 1) {
                        val img = images[0]
                        busyLabel = "Uploading…"
                        sameAccount()
                        val uploaded = repo.uploadImage(readBytes(context, img.uri), img.name, img.mime ?: mimeForImage(img.name))
                        sameAccount()
                        id = repo.submitPost(name, t, "image", text = text, url = uploaded, nsfw = nsfw, spoiler = spoiler, sendReplies = sendReplies, flair = flair)
                    } else {
                        val ids = images.mapIndexed { i, g ->
                            busyLabel = "Uploading ${i + 1} of ${images.size}…"
                            sameAccount()
                            repo.uploadMediaAsset(readBytes(context, g.uri), g.name, g.mime ?: mimeForImage(g.name)).assetId
                        }
                        busyLabel = null
                        sameAccount()
                        id = repo.submitGalleryPost(
                            name, t, ids, text = text, nsfw = nsfw, spoiler = spoiler, sendReplies = sendReplies, flair = flair,
                            captions = images.map { it.caption.trim() }, links = images.map { it.link.trim() }, originalContent = oc && rules?.ocTag == true,
                        )
                    }
                    PostType.VIDEO -> {
                        val v = video!!
                        busyLabel = "Uploading video…"
                        val videoBytes = readBytes(context, v.uri)
                        val posterBytes = posterFrame(context, v.uri)
                        sameAccount()
                        val uploaded = repo.uploadMediaAsset(videoBytes, v.name, "video/mp4")
                        sameAccount()
                        val poster = repo.uploadMediaAsset(posterBytes, "poster.jpg", "image/jpeg")
                        sameAccount()
                        id = repo.submitVideoPost(
                            name, t, uploaded.url, poster.url, text = text,
                            nsfw = nsfw, spoiler = spoiler, sendReplies = sendReplies, flair = flair,
                        )
                    }
                }
                busyLabel = null
                // Reddit answers some posts (images, galleries, videos) before they exist: find it among yours.
                if (id.isEmpty()) {
                    busyLabel = "Opening your post…"
                    id = repo.findMyNewPost(name, t, started)?.id.orEmpty()
                }
                var note: String? = null
                if (oc && rules?.ocTag == true && id.isNotEmpty() && !(type == PostType.IMAGES && images.size > 1)) {
                    if (runCatching { repo.setOriginalContent(name, id) }.isFailure) note = "Posted, but Reddit didn't take the OC tag"
                }
                posted(name, id, user, note)
            } catch (e: Exception) {
                busy = false
                busyLabel = null
                // Ended before the draft is saved again below: it's this screen's own.
                sendingKey?.let { app.drafts.setSending(it, user, false) }
                val p = submitErrorText(e)
                error = p?.message ?: errorText(e)
                errorField = p?.field
                if (left) {
                    nav.showSnackbar("Your post wasn't sent, and is kept as a draft: ${error.orEmpty()}")
                } else if (p?.field == PostField.FLAIR && flairs.isNotEmpty()) {
                    pickLinkFlair(name, flairs, flair)?.let { flair = it.flair; saveDraft() }
                }
            } finally {
                sendingKey?.let { app.drafts.setSending(it, user, false) }
            }
        }
    }

    fun leave() {
        if (!uploadingInline && !busy) {
            nav.pop()
            return
        }
        // Read now: the post may finish while the question is up.
        val sending = busy
        scope.launch {
            val ok = Overlays.show<Boolean> { done ->
                AlertDialog(
                    onDismissRequest = { done(false) },
                    title = { Text(if (sending) "Still posting" else "Still uploading") },
                    text = { Text(if (sending) "Your post is still being sent, and will go up if Reddit takes it. Leave anyway?" else "A photo or video is still uploading into the post. Leave anyway?") },
                    confirmButton = { Button(onClick = { done(true) }) { Text("Leave") } },
                    dismissButton = { TextButton(onClick = { done(false) }) { Text("Stay") } },
                )
            }
            if (ok == true) nav.pop()
        }
    }
    BackHandler(enabled = uploadingInline || busy || preview) { if (preview) preview = false else leave() }

    val fieldColors = TextFieldDefaults.colors(
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
    )
    val fieldShape = RoundedCornerShape(18.dp)
    val r = rules.takeIf { rulesFor.equals(name, true) }
    // Post types the community takes (the current one stays, so it can be changed away from).
    val types = PostType.entries.filter { t ->
        t == type || r == null || when (t) {
            PostType.TEXT -> r.text
            PostType.LINK -> r.link
            PostType.IMAGES -> r.images || r.galleries
            PostType.VIDEO -> r.videos
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(if (preview) "Preview" else "New post")
                        if (hasDraft && !busy && !preview) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CloudDone, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                                Spacer(Modifier.width(4.dp))
                                Text("Draft saved", fontSize = 12.sp, color = cs.onSurfaceVariant)
                            }
                        }
                    }
                },
                navigationIcon = { IconButton(onClick = { if (preview) preview = false else leave() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = { preview = !preview }) {
                        Icon(if (preview) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (preview) "Edit" else "Preview")
                    }
                    val press = rememberPressShape(20.dp)
                    Button(onClick = ::submit, enabled = !busy && !uploadingInline && busyLabel == null, modifier = Modifier.padding(end = 8.dp), colors = sendingButtonColors(busy), interactionSource = press.source, shape = press.shape) {
                        if (busy) Loading(Modifier.size(24.dp), color = LocalContentColor.current) else Text("Post")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(scroll)
                .padding(16.dp),
        ) {
            busyLabel?.let {
                Text(it, Modifier.fillMaxWidth().padding(bottom = 8.dp), color = cs.onSurfaceVariant, fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            error?.let {
                Surface(color = cs.errorContainer, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(it, Modifier.padding(16.dp), color = cs.onErrorContainer)
                }
                Spacer(Modifier.height(12.dp))
            }
            if (preview) {
                PostPreview(name, title, flair, nsfw, spoiler, oc && r?.ocTag == true, type, body.text, url, images, video, inlineLocal)
                return@Column
            }
            // The community: a picker with search; the field still takes a typed name.
            TextField(
                value = sr,
                onValueChange = { communityChanged(it); saveDraft() },
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) commitCommunity() },
                label = { Text("Community") },
                prefix = { Text("r/") },
                leadingIcon = { Icon(Icons.Rounded.Forum, null) },
                trailingIcon = {
                    IconButton(onClick = {
                        scope.launch {
                            pickSubreddit()?.let {
                                communityChanged(it)
                                commitCommunity()
                            }
                        }
                    }) { Icon(Icons.Rounded.Search, "Find a community") }
                },
                isError = problemFor(PostField.SUBREDDIT) != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { loadCommunity(); defaultKeyboardAction(ImeAction.Next) }),
                shape = fieldShape,
                colors = fieldColors,
            )
            r?.submitText?.takeIf { it.isNotBlank() }?.let { rulesText ->
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = { rulesOpen = !rulesOpen },
                    shape = fieldShape,
                    color = cs.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth().animateContentSize(),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Rule, null, Modifier.size(18.dp), tint = cs.onSecondaryContainer)
                            Spacer(Modifier.width(8.dp))
                            Text("Posting rules of r/$name", Modifier.weight(1f), fontWeight = FontWeight.Medium, color = cs.onSecondaryContainer)
                            Icon(if (rulesOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = cs.onSecondaryContainer)
                        }
                        if (rulesOpen) {
                            Spacer(Modifier.height(6.dp))
                            RedditMarkdown(rulesText, fontSize = 14.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            TextField(
                value = title,
                onValueChange = { title = it; saveDraft() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title") },
                leadingIcon = { Icon(Icons.Rounded.Title, null) },
                minLines = 1,
                maxLines = 4,
                isError = problemFor(PostField.TITLE) != null,
                supportingText = problemFor(PostField.TITLE)?.let { { Text(it) } },
                // Capital letters to start sentences, like the reply box (a Reddit user's report).
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = fieldShape,
                colors = fieldColors,
            )
            LengthCounter(title, minOf(TITLE_LIMIT, r?.titleMax ?: TITLE_LIMIT))
            if (flairs.isNotEmpty() || flairsFailed || r?.flairRequired == true) {
                Spacer(Modifier.height(12.dp))
                // One row that opens a searchable picker (#87): a wall of chips was too crowded in big subs.
                val flairProblem = problemFor(PostField.FLAIR)
                Surface(
                    onClick = {
                        if (flairsFailed) {
                            loadCommunity()
                        } else if (flairs.isNotEmpty()) {
                            scope.launch { pickLinkFlair(name, flairs, flair)?.let { flair = it.flair; saveDraft() } }
                        }
                    },
                    shape = fieldShape,
                    color = if (flairProblem != null) cs.errorContainer else cs.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalOffer, null, tint = cs.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.weight(1f)) {
                            val f = flair
                            when {
                                f != null -> FlairTemplateChip(f)
                                flairsFailed -> Text("Couldn't load the flairs · Tap to try again", color = cs.onSurfaceVariant)
                                flairs.isEmpty() -> Text("Loading flairs…", color = cs.onSurfaceVariant)
                                r?.flairRequired == true -> Text("Add flair (required)", color = if (flairProblem != null) cs.onErrorContainer else cs.onSurfaceVariant)
                                else -> Text("Add flair (${flairs.size})", color = cs.onSurfaceVariant)
                            }
                        }
                        Icon(Icons.Rounded.ArrowDropDown, null, tint = cs.onSurfaceVariant)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            ConnectedChoice(types.map { it to it.label }, type, { type = it; saveDraft() }, icon = { it.icon }, iconOnly = types.size > 3)
            problemFor(PostField.TYPE)?.let {
                Text(it, Modifier.padding(top = 6.dp, start = 4.dp), color = cs.error, fontSize = 13.sp)
            }
            Spacer(Modifier.height(16.dp))
            when (type) {
                PostType.TEXT -> {}
                PostType.LINK -> {
                    TextField(
                        value = url,
                        onValueChange = { url = it; saveDraft() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Link") },
                        leadingIcon = { Icon(Icons.Rounded.Link, null) },
                        singleLine = true,
                        isError = problemFor(PostField.URL) != null,
                        supportingText = problemFor(PostField.URL)?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                        shape = fieldShape,
                        colors = fieldColors,
                    )
                    Spacer(Modifier.height(12.dp))
                }
                PostType.IMAGES -> {
                    ImageStrip(
                        images,
                        onAdd = { pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        onEdit = { i ->
                            scope.launch {
                                when (val a = editPicked(images, i)) {
                                    null -> {}
                                    is PickedEdit.Remove -> {
                                        ComposeMedia.delete(context, images[i])
                                        images = images.filterIndexed { j, _ -> j != i }
                                    }
                                    is PickedEdit.Move -> images = images.moved(i, a.to)
                                    is PickedEdit.Update -> images = images.mapIndexed { j, p -> if (j == i) a.picked else p }
                                }
                                saveDraft()
                            }
                        },
                    )
                    problemFor(PostField.MEDIA)?.let { Text(it, Modifier.padding(top = 6.dp, start = 4.dp), color = cs.error, fontSize = 13.sp) }
                    Spacer(Modifier.height(12.dp))
                }
                PostType.VIDEO -> {
                    PickerBox(
                        label = video?.let { v -> listOfNotNull(v.name, videoInfo).joinToString(" · ") } ?: "Tap to choose a video",
                        icon = if (video == null) Icons.Rounded.VideoCall else Icons.Rounded.PlayCircle,
                        preview = video?.uri,
                    ) { pickVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }
                    problemFor(PostField.MEDIA)?.let { Text(it, Modifier.padding(top = 6.dp, start = 4.dp), color = cs.error, fontSize = 13.sp) }
                    Spacer(Modifier.height(12.dp))
                }
            }
            // A body on every kind of post, as the official app has it.
            TextField(
                value = body,
                onValueChange = {
                    // An earlier problem with the text (a failed upload) is old once it's edited.
                    if (it.text != body.text && errorField == PostField.BODY) { error = null; errorField = null }
                    body = it
                    saveDraft()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (type == PostType.TEXT) "Body (Markdown, optional)" else "Text (optional)") },
                minLines = if (type == PostType.TEXT) 6 else 3,
                isError = problemFor(PostField.BODY) != null,
                supportingText = problemFor(PostField.BODY)?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = fieldShape,
                colors = fieldColors,
            )
            LengthCounter(body.text, minOf(POST_BODY_LIMIT, r?.bodyMax ?: POST_BODY_LIMIT))
            MarkdownToolbar(body, { body = it; saveDraft() })
            if (type == PostType.TEXT) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        onClick = { pickInline.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                        enabled = !uploadingInline,
                    ) {
                        if (uploadingInline) Loading(Modifier.size(18.dp)) else Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (uploadingInline) "Uploading…" else "Photo or video")
                    }
                    TextButton(onClick = {
                        scope.launch {
                            val gif = showGiphyPicker() ?: return@launch
                            val e = mdInsertBlock(body.text, body.selection.start, body.selection.end, gif)
                            body = TextFieldValue(e.text, TextRange(e.selStart, e.selEnd))
                            saveDraft()
                        }
                    }) {
                        Icon(Icons.Outlined.GifBox, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("GIF")
                    }
                }
                if (InlineMedia.contains(body.text)) {
                    Text(
                        "Each ![img](…) or ![video](…) line is a photo or video you added: it shows in the post. Delete the line to remove it.",
                        Modifier.padding(horizontal = 4.dp),
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            SwitchRow("NSFW", nsfw) { nsfw = it; saveDraft() }
            SwitchRow("Spoiler", spoiler) { spoiler = it; saveDraft() }
            if (r?.ocTag == true) SwitchRow("OC (original content)", oc) { oc = it; saveDraft() }
            SwitchRow("Send me reply notifications", sendReplies) { sendReplies = it; saveDraft() }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(thumbContent = switchThumb(checked), checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PickerBox(label: String, icon: ImageVector, preview: Uri?, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHighest)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (preview != null) {
            AsyncImage(
                model = preview,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.35f,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(40.dp), tint = cs.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(label, Modifier.padding(horizontal = 16.dp), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The pictures of an Images post: thumbnails in order (tap one to caption, move or remove it) and an Add tile. */
@Composable
private fun ImageStrip(images: List<Picked>, onAdd: () -> Unit, onEdit: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    if (images.isEmpty()) {
        PickerBox("Tap to choose pictures: one is an image post, more make a gallery", Icons.Rounded.PhotoLibrary, null, onAdd)
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(images, key = { _, p -> p.uri.toString() }) { i, p ->
            Box(
                Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cs.surfaceContainerHighest)
                    .clickable { onEdit(i) },
            ) {
                AsyncImage(p.uri, p.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Text(
                    "${i + 1}",
                    Modifier.align(Alignment.TopStart).padding(6.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(horizontal = 7.dp, vertical = 1.dp),
                    color = Color.White,
                    fontSize = 12.sp,
                )
                if (p.caption.isNotBlank() || p.link.isNotBlank()) {
                    Icon(
                        Icons.Rounded.Edit, "Has a caption",
                        Modifier.align(Alignment.BottomEnd).padding(6.dp).size(20.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(3.dp),
                        tint = Color.White,
                    )
                }
            }
        }
        if (images.size < 20) {
            item(key = "add") {
                Box(
                    Modifier.size(112.dp).clip(RoundedCornerShape(16.dp)).background(cs.surfaceContainerHighest).clickable(onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Add, null, tint = cs.onSurfaceVariant)
                        Text("Add", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                }
            }
        }
    }
    Text(
        if (images.size == 1) "One picture: an image post. Add more for a gallery." else "A gallery of ${images.size} pictures · Tap one to caption, move or remove it",
        Modifier.padding(top = 6.dp, start = 4.dp),
        fontSize = 12.sp,
        color = cs.onSurfaceVariant,
    )
}

private sealed interface PickedEdit {
    data object Remove : PickedEdit
    data class Move(val to: Int) : PickedEdit
    data class Update(val picked: Picked) : PickedEdit
}

/** One picture's sheet: caption and link (galleries), move earlier / later, remove. */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun editPicked(images: List<Picked>, index: Int): PickedEdit? = Overlays.show { done ->
    val p = images[index]
    var caption by remember { mutableStateOf(p.caption) }
    var link by remember { mutableStateOf(p.link) }
    val gallery = images.size > 1
    fun close() = done(if (caption != p.caption || link != p.link) PickedEdit.Update(p.copy(caption = caption.take(180), link = link)) else null)
    ModalBottomSheet(onDismissRequest = ::close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(p.uri, p.name, Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
            if (gallery) {
                val shape = RoundedCornerShape(18.dp)
                val colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)
                TextField(caption, { caption = it }, Modifier.fillMaxWidth(), label = { Text("Caption (optional)") }, singleLine = true, shape = shape, colors = colors)
                TextField(
                    link, { link = it }, Modifier.fillMaxWidth(), label = { Text("Link (optional)") }, singleLine = true, shape = shape, colors = colors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (index > 0) OutlinedButton(onClick = { done(PickedEdit.Move(index - 1)) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Earlier")
                }
                if (index < images.lastIndex) OutlinedButton(onClick = { done(PickedEdit.Move(index + 1)) }) {
                    Text("Later"); Spacer(Modifier.width(6.dp)); Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
                }
                OutlinedButton(onClick = { done(PickedEdit.Remove) }) {
                    Icon(Icons.Rounded.Close, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Remove")
                }
            }
            if (gallery) Button(onClick = ::close, Modifier.align(Alignment.End)) { Text("Done") }
        }
    }
}

/** How the post will look: community, title, flair and tags, its media, then the text as Reddit shows Markdown. */
@Composable
private fun PostPreview(
    name: String,
    title: String,
    flair: Flair?,
    nsfw: Boolean,
    spoiler: Boolean,
    oc: Boolean,
    type: PostType,
    body: String,
    url: String,
    images: List<Picked>,
    video: Picked?,
    inlineLocal: Map<String, Uri> = emptyMap(),
) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(28.dp), color = cs.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (name.isEmpty()) "No community yet" else subredditName("r/$name"), fontSize = 13.sp, color = cs.onSurfaceVariant)
            Text(title.trim().ifEmpty { "(No title)" }, style = MaterialTheme.typography.titleLarge)
            val tags = listOfNotNull("NSFW".takeIf { nsfw }, "Spoiler".takeIf { spoiler }, "OC".takeIf { oc })
            if (flair != null || tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    flair?.let { FlairTemplateChip(it) }
                    tags.forEach { t ->
                        Text(
                            t,
                            Modifier.background(if (t == "NSFW") cs.errorContainer else cs.secondaryContainer, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (t == "NSFW") cs.onErrorContainer else cs.onSecondaryContainer,
                        )
                    }
                }
            }
            when (type) {
                PostType.LINK -> if (url.isNotBlank()) Text(linkHost(url) ?: url.trim(), color = cs.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                PostType.IMAGES -> if (images.isNotEmpty()) {
                    Box {
                        AsyncImage(images[0].uri, null, Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                        if (images.size > 1) {
                            Text(
                                "1/${images.size}",
                                Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
                                color = Color.White,
                                fontSize = 12.sp,
                            )
                        }
                    }
                    images[0].caption.takeIf { it.isNotBlank() && images.size > 1 }?.let { Text(it, fontSize = 13.sp, color = cs.onSurfaceVariant) }
                }
                PostType.VIDEO -> if (video != null) {
                    Box(contentAlignment = Alignment.Center) {
                        AsyncImage(video.uri, null, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
                        Icon(Icons.Rounded.PlayCircle, null, Modifier.size(48.dp), tint = Color.White)
                    }
                }
                PostType.TEXT -> {}
            }
            if (body.isNotBlank()) {
                // Added photos and videos: from the phone when added this time (Reddit serves
                // them only once the post exists), else as a label (a draft from before).
                for ((text, file) in InlineMedia.split(body.trim())) {
                    val local = file?.let { inlineLocal[it.second] }
                    when {
                        file == null -> if (text.isNotBlank()) RedditMarkdown(text.trim())
                        local != null -> Box(contentAlignment = Alignment.Center) {
                            AsyncImage(local, null, Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.FillWidth)
                            if (file.first == "video") Icon(Icons.Rounded.PlayCircle, null, Modifier.size(48.dp), tint = Color.White)
                        }
                        else -> RedditMarkdown(if (file.first == "video") "▶ *(video)*" else "🖼 *(${if (file.first == "gif") "GIF" else "photo"})*")
                    }
                }
            }
        }
    }
}

/** The community picker: search all of Reddit, or pick from recent ones and your subscriptions. Returns the name. */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun pickSubreddit(): String? = Overlays.show<String> { done ->
    var subs by remember { mutableStateOf<List<Subreddit>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Subreddit>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    val recent = remember { app.prefs.getStringList(RECENT_SUBS_KEY) ?: emptyList() }
    LaunchedEffect(Unit) {
        try {
            subs = app.repository.getSubscribedSubreddits()
        } catch (_: Exception) {
            failed = true
            subs = emptyList()
        }
    }
    LaunchedEffect(query) {
        val q = bareSubreddit(query)
        if (q.length < 2) {
            found = emptyList()
            return@LaunchedEffect
        }
        delay(350) // typing: one search when it pauses
        searching = true
        found = runCatching { app.repository.subredditSuggestions(q) }.getOrDefault(emptyList())
        searching = false
    }
    ModalBottomSheet(onDismissRequest = { done(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        val cs = MaterialTheme.colorScheme
        TextField(
            query,
            { query = it },
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Search communities") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = { if (searching) Loading(Modifier.size(20.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { bareSubreddit(query).takeIf { it.isNotEmpty() }?.let { done(it) } }),
        )
        Spacer(Modifier.height(8.dp))
        val q = bareSubreddit(query)
        val list = subs
        val mine = list.orEmpty().filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
        val known = (mine.map { it.name.lowercase() }).toSet()
        LazyColumn(Modifier.navigationBarsPadding().heightIn(max = 560.dp)) {
            if (q.isEmpty() && recent.isNotEmpty()) {
                item(key = "h_recent") { SheetHeader("Recent") }
                items(recent, key = { "r_$it" }) { r ->
                    val s = list.orEmpty().firstOrNull { it.name.equals(r, true) }
                    CommunityRow(s, r) { done(s?.name ?: r) }
                }
            }
            if (found.isNotEmpty()) {
                item(key = "h_found") { SheetHeader("Communities") }
                items(found.filterNot { it.name.lowercase() in known }, key = { "f_${it.name}" }) { s -> CommunityRow(s, s.name) { done(s.name) } }
            }
            when {
                list == null -> item(key = "loading") { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { Loading() } }
                failed && q.isEmpty() -> item(key = "failed") { Text("Couldn't load your communities. Search for one above.", Modifier.padding(24.dp), color = cs.onSurfaceVariant) }
                mine.isNotEmpty() -> {
                    item(key = "h_mine") { SheetHeader("Your communities") }
                    items(mine, key = { "m_${it.name}" }) { s -> CommunityRow(s, s.name) { done(s.name) } }
                }
                q.isEmpty() -> item(key = "none") { Text("You haven't joined any communities. Search for one above.", Modifier.padding(24.dp), color = cs.onSurfaceVariant) }
            }
            if (q.isNotEmpty() && found.none { it.name.equals(q, true) } && mine.none { it.name.equals(q, true) }) {
                item(key = "typed") {
                    ListItem(
                        content = { Text("Use r/$q") },
                        leadingContent = { Icon(Icons.Rounded.Forum, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { done(q) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetHeader(text: String) {
    Text(
        text,
        Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun CommunityRow(s: Subreddit?, name: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    ListItem(
        content = { Text(subredditName("r/${s?.name ?: name}")) },
        supportingContent = s?.subscribers?.takeIf { it > 0 }?.let { n -> { Text("${compactNumber(n)} members", fontSize = 12.sp) } },
        leadingContent = {
            if (s?.iconUrl != null) {
                AsyncImage(s.iconUrl, null, Modifier.size(32.dp).clip(CircleShape), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.size(32.dp).clip(CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
                    Text((s?.name ?: name).take(1).uppercase(), color = cs.onPrimaryContainer)
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}
