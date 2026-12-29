package com.bennybar.luli_for_reddit.feature.post

import androidx.compose.material.icons.outlined.NotificationAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import com.bennybar.luli_for_reddit.feature.web.rememberWebSignIn
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import com.bennybar.luli_for_reddit.model.PostType
import androidx.compose.material.icons.outlined.Download
import androidx.compose.ui.text.style.TextOverflow
import com.bennybar.luli_for_reddit.ui.rememberPressShape
import com.bennybar.luli_for_reddit.ui.sendingButtonColors
import androidx.compose.material.icons.automirrored.rounded.Sort
import com.bennybar.luli_for_reddit.feature.feed.MenuGroup
import com.bennybar.luli_for_reddit.feature.feed.MenuGroupScope
import com.bennybar.luli_for_reddit.feature.feed.MenuLabel
import androidx.compose.material3.LocalContentColor
import com.bennybar.luli_for_reddit.ui.Loading
import com.bennybar.luli_for_reddit.feature.feed.showAddToCustomFeed
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.withFrameNanos
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TextSnippet
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.ReportGmailerrorred
import androidx.compose.material.icons.outlined.Schedule
import com.bennybar.luli_for_reddit.feature.reminders.PostReminders
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import com.bennybar.luli_for_reddit.feature.media.shareAsMedia
import com.bennybar.luli_for_reddit.feature.media.canShareAsMedia
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Translate
import com.bennybar.luli_for_reddit.feature.feed.PostTranslations
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.feed.filterOutSub
import com.bennybar.luli_for_reddit.feature.feed.hideSubFromHome
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import com.bennybar.luli_for_reddit.core.externalViewIntent
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import com.bennybar.luli_for_reddit.core.net.uploadToCatbox
import com.bennybar.luli_for_reddit.data.RedditRepository
import androidx.activity.compose.BackHandler
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.rememberUpdatedState
import com.bennybar.luli_for_reddit.feature.compose.AttachmentControls
import com.bennybar.luli_for_reddit.feature.compose.COMMENT_LIMIT
import com.bennybar.luli_for_reddit.feature.compose.LengthCounter
import com.bennybar.luli_for_reddit.feature.compose.POST_BODY_LIMIT
import com.bennybar.luli_for_reddit.feature.compose.redditLength
import com.bennybar.luli_for_reddit.feature.compose.MediaAttachment
import com.bennybar.luli_for_reddit.feature.compose.keyboardMediaReceiver
import com.bennybar.luli_for_reddit.feature.compose.rememberMirroredState
import com.bennybar.luli_for_reddit.feature.compose.errorText
import com.bennybar.luli_for_reddit.feature.compose.showGiphyPicker
import com.bennybar.luli_for_reddit.feature.foryou.showTuneSheet
import com.bennybar.luli_for_reddit.feature.markdown.MarkdownToolbar
import com.bennybar.luli_for_reddit.feature.markdown.RedditMarkdown
import com.bennybar.luli_for_reddit.model.Comment
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.SubredditRule
import androidx.compose.runtime.produceState
import androidx.compose.material3.CircularProgressIndicator
import com.bennybar.luli_for_reddit.settings.PostDisplay
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.ui.userName
import com.bennybar.luli_for_reddit.ui.friendlyError
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------
// Shared sheet helpers
// ---------------------------------------------------------------------------

/** Animates [sheet] closed, then runs [block] (e.g. completing an Overlays result). */
@OptIn(ExperimentalMaterial3Api::class)
fun CoroutineScope.hideThen(sheet: SheetState, block: () -> Unit) {
    launch { sheet.hide() }.invokeOnCompletion { block() }
}

internal fun snack(msg: String) = app.navigator.showSnackbar(msg.removePrefix("Exception: "))

/** Copies [text] to the clipboard and confirms. */
fun copyToClipboard(text: String) {
    val cm = app.context.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText("text", text))
    // No snackbar host over another app (the shared summary); Android shows
    // its own clipboard confirmation there.
    app.navigatorOrNull?.showSnackbar("Copied")
}

/** A link's long press in a post or comment (#451): its address, and Copy / Share / Open in browser. */
fun showLinkActionsSheet(href: String) {
    // Reddit's own relative links (/r/…, /u/…) as the full address.
    val url = if (href.startsWith("/")) "https://www.reddit.com$href" else href
    Overlays.launch { done -> LinkActionsSheet(url, done) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkActionsSheet(url: String, done: () -> Unit) {
    val sheet = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    // Ignore taps briefly so the press that opened the sheet can't fall through onto an item.
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(300); armed = true }
    fun pick(action: () -> Unit) {
        if (!armed) return
        scope.hideThen(sheet) {
            done()
            action()
        }
    }
    ModalBottomSheet(onDismissRequest = done, sheetState = sheet) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Text(
                url,
                Modifier.padding(start = 22.dp, end = 22.dp, bottom = 12.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            MenuGroup {
                item("Copy link", Icons.Outlined.ContentCopy) { pick { copyToClipboard(url) } }
                item("Share link", Icons.Outlined.Share) { pick { app.navigatorOrNull?.share(url) } }
                item("Open in browser", Icons.AutoMirrored.Rounded.OpenInNew) { pick { app.navigatorOrNull?.openInBrowser(url) } }
            }
        }
    }
}

/** The Bloom filled input: radius 18, no underline. */
@Composable
internal fun bloomFieldColors() = TextFieldDefaults.colors(
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent,
    errorIndicatorColor = Color.Transparent,
)

internal val BloomFieldShape = RoundedCornerShape(18.dp)

// ---------------------------------------------------------------------------
// Reply / edit composer
// ---------------------------------------------------------------------------

/**
 * Reply composer (bottom sheet) for a post (t3_) or comment (t1_).
 * Supports image (inline via Reddit richtext) / video (Catbox) attachments,
 * GIFs, drafts. Returns the created comment (at depth parentDepth + 1), or
 * null if dismissed.
 */
suspend fun showReplySheet(
    parentFullname: String,
    parentDepth: Int,
    replyingTo: String? = null,
    post: Post? = null,
    /** Selected text, already a Markdown quote, put under the draft (#337). */
    quote: String? = null,
): Comment? =
    Overlays.show<Comment> { done ->
        ComposeSheet(
            title = if (replyingTo == null) "Reply" else "Reply to u/$replyingTo",
            submitLabel = "Reply",
            allowAttachments = true,
            limit = COMMENT_LIMIT,
            draftKey = "reply_$parentFullname",
            // For You → Drafts: the thread it belongs to.
            draftInfo = post?.let { p ->
                buildJsonObject {
                    put("kind", "reply"); put("sub", p.subreddit); put("post", p.id); put("title", p.title)
                    if (parentFullname.startsWith("t1_")) put("comment", parentFullname.removePrefix("t1_"))
                    replyingTo?.let { put("to", it) }
                }
            },
            initialText = null,
            quote = quote,
            onSubmit = { text, media ->
                val repo = app.repository
                when {
                    media == null -> repo.reply(parentFullname, text, depth = parentDepth + 1)
                    media.isVideo -> {
                        val url = uploadToCatbox(media.bytes, media.filename)
                        repo.reply(parentFullname, if (text.isEmpty()) url else "$text\n\n$url", depth = parentDepth + 1)
                    }
                    else -> repo.replyWithImage(parentFullname, text, media.bytes, media.filename, media.mimeType, depth = parentDepth + 1)
                }
            },
            done = done,
        )
    }

/** Editor for your own post/comment body. Returns the new text, or null. */
suspend fun showEditSheet(thingFullname: String, initialText: String): String? =
    Overlays.show<String> { done ->
        ComposeSheet(
            title = "Edit",
            submitLabel = "Save",
            allowAttachments = false,
            limit = if (thingFullname.startsWith("t3_")) POST_BODY_LIMIT else COMMENT_LIMIT,
            draftKey = null,
            initialText = initialText,
            onSubmit = { text, _ -> app.repository.editText(thingFullname, text); text },
            done = done,
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ComposeSheet(
    title: String,
    submitLabel: String,
    allowAttachments: Boolean,
    /** Reddit's length limit for this text. */
    limit: Int,
    /** When set, the in-progress text is autosaved/restored under this key. */
    draftKey: String?,
    draftInfo: JsonObject? = null,
    initialText: String?,
    /** Added under the text (a reply's draft), and kept as the draft at once. */
    quote: String? = null,
    onSubmit: suspend (String, MediaAttachment?) -> T,
    done: (T?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    // Opened by Quote with no draft before it: the quote as it was put in. Left as it is,
    // closing asks nothing and keeps no draft (#363).
    var quoteOnly by remember { mutableStateOf<String?>(null) }
    var value by remember {
        val saved = initialText ?: draftKey?.let { app.drafts.get(it) } ?: ""
        val t = if (quote.isNullOrEmpty()) saved else withQuote(saved, quote).also { q -> draftKey?.let { app.drafts.save(it, q, draftInfo) } }
        if (!quote.isNullOrEmpty() && saved.isBlank()) quoteOnly = t
        mutableStateOf(TextFieldValue(t, TextRange(t.length)))
    }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var media by remember { mutableStateOf<MediaAttachment?>(null) }
    // A picked file still being read: sending now would go without it.
    var attaching by remember { mutableStateOf(false) }
    // Something would be lost by closing: an edit's changes, or a reply's text or
    // attachment (the text is kept as a draft, but closing asks what to do with it).
    // While sending, closing only hides the sheet: the send still completes.
    val untouchedQuote = quoteOnly != null && value.text == quoteOnly && media == null
    val guarded by rememberUpdatedState(
        !busy && !untouchedQuote && if (draftKey == null) value.text != (initialText ?: "") else value.text.isNotBlank() || media != null,
    )
    var confirming by remember { mutableStateOf(false) }
    // Set once the user chose to close: the sheet may then hide.
    var leaving by remember { mutableStateOf(false) }
    // A swipe down or a tap outside, with something to lose, folds the sheet into a small
    // bar instead of asking (#481): the thread can be read and scrolled, the text stays,
    // and a tap on the bar brings it back. Back asks what to do with it.
    var minimized by remember { mutableStateOf(false) }
    // Going down to the bar: the bar takes its place once the sheet is down.
    var folding by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { v ->
        when {
            v != SheetValue.Hidden || !guarded || leaving -> true
            // The question is up: a tap outside doesn't close everything.
            confirming -> false
            else -> {
                folding = true
                true
            }
        }
    })
    // Preview: the text rendered as the comment will show.
    var previewing by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val cs = MaterialTheme.colorScheme

    fun setText(v: TextFieldValue) {
        if (v.text != value.text) draftKey?.let { app.drafts.save(it, v.text, draftInfo) }
        value = v
    }

    fun insertGif() = scope.launch {
        val url = showGiphyPicker() ?: return@launch
        val sep = if (value.text.isEmpty()) "" else "\n"
        val t = "${value.text}$sep$url"
        setText(TextFieldValue(t, TextRange(t.length)))
    }

    // Dismissed while sending: the send still completes (as in Flutter) and
    // its result is still delivered; only the sheet goes away.
    var dismissed by remember { mutableStateOf(false) }

    fun submit() {
        val text = value.text.trim()
        if (text.isEmpty() && media == null) return
        busy = true
        error = null
        // On the app scope: closing the sheet mustn't cancel the request.
        app.scope.launch {
            try {
                val result = onSubmit(text, media)
                draftKey?.let { app.drafts.clear(it) }
                if (dismissed) done(result) else scope.hideThen(sheet) { done(result) }
            } catch (e: Exception) {
                if (dismissed) {
                    snack(errorText(e))
                    done(null)
                } else {
                    busy = false
                    error = errorText(e)
                }
            }
        }
    }

    // Opened, or back from the bar: the keyboard comes up with it.
    LaunchedEffect(minimized) {
        if (minimized) return@LaunchedEffect
        withFrameNanos { }
        runCatching { focus.requestFocus() }
    }

    fun leave(discard: Boolean) {
        confirming = false
        leaving = true
        if (discard) draftKey?.let { app.drafts.clear(it) }
        scope.hideThen(sheet) { done(null) }
    }

    if (dismissed) return
    if (minimized) {
        BackHandler { minimized = false; confirming = true }
        // Bottom left, level with the thread's New comment button and clear of its jump buttons.
        Box(Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, bottom = 20.dp), contentAlignment = Alignment.BottomStart) {
            Surface(
                onClick = { minimized = false },
                modifier = Modifier.widthIn(max = 210.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shadowElevation = 6.dp,
            ) {
                Row(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.EditNote, null, Modifier.size(20.dp))
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "$title · ${value.text.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
        return
    }
    ModalBottomSheet(
        onDismissRequest = {
            if (busy) {
                dismissed = true
            } else if (folding) {
                folding = false
                minimized = true
            } else {
                // Closed with only the untouched quote: no draft left behind (#363).
                if (untouchedQuote) draftKey?.let { app.drafts.clear(it) }
                done(null)
            }
        },
        sheetState = sheet,
        // Back asks first too (the handler below).
        properties = ModalBottomSheetProperties(shouldDismissOnBackPress = !guarded),
    ) {
        BackHandler(enabled = guarded) { confirming = true }
        if (confirming) {
            AlertDialog(
                onDismissRequest = { confirming = false },
                title = { Text(if (draftKey == null) "Discard your changes?" else "Keep this reply as a draft?") },
                confirmButton = { TextButton(onClick = { confirming = false }) { Text("Keep editing") } },
                dismissButton = {
                    Row {
                        TextButton(onClick = { leave(discard = true) }) { Text("Discard", color = cs.error) }
                        // The text is already saved as you type; an attachment isn't kept.
                        if (draftKey != null) TextButton(onClick = { leave(discard = false) }) { Text("Save draft") }
                    }
                },
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                TextButton(onClick = { previewing = !previewing }, enabled = value.text.isNotBlank() || previewing) {
                    Text(if (previewing) "Edit" else "Preview")
                }
            }
            Spacer(Modifier.height(12.dp))
            if (previewing) {
                Surface(color = cs.surfaceContainerLow, shape = BloomFieldShape, modifier = Modifier.fillMaxWidth()) {
                    RedditMarkdown(value.text, Modifier.padding(16.dp))
                }
            } else {
                // The state-based field: it also takes GIFs / stickers from the
                // keyboard (as the attachment, where attachments are allowed).
                TextField(
                    state = rememberMirroredState(value, ::setText),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).then(
                        if (allowAttachments) {
                            Modifier.keyboardMediaReceiver(onMedia = { media = it; error = null }, onError = { error = it }, onLoading = { attaching = it })
                        } else {
                            Modifier
                        },
                    ),
                    lineLimits = TextFieldLineLimits.MultiLine(3, 8),
                    placeholder = { Text("Markdown supported") },
                    shape = BloomFieldShape,
                    colors = bloomFieldColors(),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                )
                MarkdownToolbar(value, ::setText)
            }
            LengthCounter(value.text, limit)
            Spacer(Modifier.height(6.dp))
            if (allowAttachments) {
                AttachmentControls(
                    media = media,
                    loading = attaching,
                    onChanged = { media = it; error = null },
                    onLoading = { attaching = it },
                    onError = { error = it },
                    leading = {
                        val press = rememberPressShape(20.dp)
                        TextButton(onClick = { insertGif() }, interactionSource = press.source, shape = press.shape) {
                            Icon(Icons.Outlined.GifBox, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("GIF")
                        }
                    },
                )
            } else {
                val press = rememberPressShape(20.dp)
                TextButton(onClick = { insertGif() }, interactionSource = press.source, shape = press.shape) {
                    Icon(Icons.Outlined.GifBox, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("GIF")
                }
            }
            error?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, color = cs.error)
            }
            Spacer(Modifier.height(12.dp))
            val sendPress = rememberPressShape(20.dp)
            Button(
                onClick = ::submit,
                // Nothing to send yet: off, as submit would only return.
                enabled = !busy && !attaching && (value.text.isNotBlank() || media != null) && redditLength(value.text.trim()) <= limit,
                modifier = Modifier.fillMaxWidth(),
                colors = sendingButtonColors(busy),
                interactionSource = sendPress.source,
                shape = sendPress.shape,
            ) {
                if (busy) {
                    Loading(Modifier.size(24.dp), color = LocalContentColor.current)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, null, Modifier.size(18.dp))
                }
                Spacer(Modifier.size(8.dp))
                Text(if (busy) "Sending…" else submitLabel)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Post overflow sheet
// ---------------------------------------------------------------------------

/**
 * The post overflow sheet: share, save offline, hide, copy, report,
 * block, crosspost, open in browser, mod actions, Tune For You.
 */
/** [onComment]: the thread's, which puts "New comment" first (#225). */
fun showPostActionsSheet(post: Post, onComment: (() -> Unit)? = null, onSort: (suspend () -> Unit)? = null) {
    Overlays.launch { done -> PostActionsSheet(post, onComment, onSort, done) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostActionsSheet(post: Post, onComment: (() -> Unit)?, onSort: (suspend () -> Unit)?, done: () -> Unit) {
    // Subscribed: Reddit's list can arrive while the sheet is open.
    val showFewerIds by app.forYou.redditHome.showFewerIds.collectAsStateWithLifecycle()
    val sheet = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    // Ignore taps briefly so the gesture that opened the sheet can't fall
    // through onto an item.
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(300); armed = true }
    val offline by app.offline.state.collectAsState()
    val savedOffline = offline.any { it.id == post.id }
    val webSignIn = rememberWebSignIn()
    val followed by app.followedPosts.ids.collectAsStateWithLifecycle()
    val link = "https://reddit.com${post.permalink}"

    /** Closes the sheet, then runs [action] on the app scope (outlives the sheet). */
    fun pick(action: suspend () -> Unit) {
        if (!armed) return
        scope.hideThen(sheet) {
            done()
            app.scope.launch { action() }
        }
    }

    /** A row that closes the sheet, then runs [action]. */
    fun MenuGroupScope.act(icon: ImageVector, title: String, subtitle: String? = null, action: suspend () -> Unit) =
        item(title, icon, subtitle) { pick(action) }

    // As every menu (#181): the options in groups by what they do.
    val seen = app.history.contains(post.id)
    ModalBottomSheet(onDismissRequest = done, sheetState = sheet) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            // In a thread: with the floating button off (Settings › Thread buttons), here.
            // In a thread: New comment (with the floating button off, Settings › Thread buttons),
            // and Sort comments, also by the comment count (#402), for when that's scrolled away.
            if (onComment != null || onSort != null) MenuGroup {
                if (onComment != null) act(NewCommentIconOutlined, "New comment") { onComment() }
                if (onSort != null) act(Icons.AutoMirrored.Rounded.Sort, "Sort comments") { onSort() }
            }
            MenuGroup {
                act(Icons.Outlined.Share, "Share link") {
                    // Sharing is a strong interest signal.
                    app.forYou.learner.share(post)
                    app.navigator.share(link, subject = post.title)
                }
                act(Icons.AutoMirrored.Outlined.TextSnippet, "Share with title", "Includes the post title above the link") {
                    app.forYou.learner.share(post)
                    app.navigator.shareWithTitle(link, post.title)
                }
                if (canShareAsMedia(post)) {
                    act(Icons.Outlined.PermMedia, "Share as media", "The image or video itself, not a link") {
                        app.forYou.learner.share(post)
                        shareAsMedia(post)
                    }
                }
            }
            MenuGroup {
                act(Icons.Outlined.VisibilityOff, "Hide") { hidePost(post) }
                act(Icons.Rounded.DoneAll, "Already seen elsewhere", "Mark as read and drop it from your feeds (e.g. read in the Reddit app)") {
                    alreadySeen(post)
                }
                if (post.subreddit.isNotEmpty()) {
                    act(Icons.Rounded.DoNotDisturbOn, "Hide r/${post.subreddit} for 7 days", "From your front page: Home, For You, Best / Hot / New") {
                        hideSubFromHome(post)
                    }
                    act(Icons.Outlined.FilterAlt, "Filter out r/${post.subreddit}", "From every feed, for good (Settings → Read & hidden → Content filters)") {
                        filterOutSub(post)
                    }
                }
                // Reddit Home's own "Show fewer posts like this" (recommended posts only).
                if (post.id in showFewerIds) {
                    act(Icons.Outlined.ThumbDown, "Show fewer posts like this", "Tells Reddit, like on reddit.com") {
                        if (app.forYou.redditHome.showFewer(post)) {
                            app.dismissedPosts.add(post.id)
                            app.navigator.showSnackbar("Reddit will show fewer posts like this")
                        } else {
                            app.navigator.showSnackbar("Couldn't reach Reddit Home, try again after a refresh")
                        }
                    }
                }
            }
            MenuGroup {
                // Calm and Compact cards have no read toggle of their own: it lives here.
                if (!app.settings.value.postDisplay.readToggleOnCard) {
                    act(
                        if (seen) Icons.Rounded.CheckCircle else Icons.Outlined.CheckCircleOutline,
                        if (seen) "Mark as unread" else "Mark as read",
                    ) {
                        if (seen) app.history.removeViewed(post.id) else app.history.markViewed(post)
                    }
                }
                // The post's image, gallery or video, without opening it (r/IlayFR).
                if (com.bennybar.luli_for_reddit.feature.feed.isBrowsableMedia(post)) {
                    val what = when (post.type) {
                        PostType.VIDEO -> "video"
                        PostType.GIF -> "GIF"
                        PostType.GALLERY -> if (post.gallery.size > 1) "all ${post.gallery.size} images" else "image"
                        else -> "image"
                    }
                    act(Icons.Outlined.Download, "Download $what") { com.bennybar.luli_for_reddit.feature.media.downloadPostMedia(post) }
                }
                // Reddit's Save here too (#467): on a post's page the row's bookmark could be pushed
                // off the edge, and Reddit's own menu has it.
                if (!anonymousSession()) {
                    val saved = app.postOverrides.effective(post).saved
                    act(if (saved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder, if (saved) "Unsave" else "Save") {
                        com.bennybar.luli_for_reddit.feature.feed.PostActions(post, app.navigator).toggleSave()
                    }
                    // Reddit's own Follow (#554): its notifications, in the Inbox's Reddit tab and on the phone.
                    if (webSignIn) {
                        val on = post.id in followed
                        act(
                            if (on) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationAdd,
                            if (on) "Unfollow post" else "Follow post",
                            if (on) null else "Reddit notifies you about new comments",
                        ) {
                            try {
                                app.repository.setPostFollowed(post.fullname, !on)
                                if (on) app.followedPosts.remove(post.id) else app.followedPosts.add(post.id)
                                app.navigator.showSnackbar(if (on) "Unfollowed" else "Following. New comments show in Inbox › Reddit")
                            } catch (e: Exception) {
                                app.navigator.showActionError(if (on) "unfollow the post" else "follow the post", e)
                            }
                        }
                    }
                    // A saved post's reminder, also after the "Saved · Remind me" snackbar has gone.
                    if (saved) {
                        val due = PostReminders.pending.value[post.id]
                        act(Icons.Outlined.Schedule, if (due == null) "Remind me" else "Reminder", due?.let { PostReminders.whenLabel(app.context, it) }) {
                            PostReminders.manage(post)
                        }
                    }
                }
                act(
                    if (savedOffline) Icons.Rounded.OfflinePin else Icons.Outlined.DownloadForOffline,
                    if (savedOffline) "Remove offline copy" else "Save for offline",
                    if (savedOffline) null else "Keep it with its comments in Read later",
                ) {
                    if (savedOffline) {
                        app.offline.remove(post.id)
                        snack("Removed from Read later")
                    } else {
                        snack("Saving for offline…")
                        try {
                            app.offline.save(post)
                            snack("Saved to Read later")
                        } catch (e: Exception) {
                            snack("Couldn't save: ${friendlyError(e)}")
                        }
                    }
                }
                // On its card in the feed; the post's page has its own button.
                if (onComment == null) {
                    val translated = post.id in PostTranslations.state.value
                    act(Icons.Outlined.Translate, if (translated) "Show original" else "Translate") { PostTranslations.toggle(post) }
                }
                act(Icons.Outlined.ContentCopy, "Copy text") {
                    copyToClipboard(if (post.isSelf && post.selftext.isNotEmpty()) post.selftext else post.title)
                }
                act(Icons.Rounded.Repeat, "Crosspost") { showCrosspostDialog(post) }
                if (!anonymousSession()) {
                    act(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add r/${post.subreddit} to a custom feed") { showAddToCustomFeed(post.subreddit) }
                }
                act(Icons.AutoMirrored.Rounded.OpenInNew, "Open in browser") {
                    runCatching {
                        app.context.startActivity(externalViewIntent(app.context, Uri.parse(link)))
                    }.onFailure { snack("No app can open this link.") }
                }
            }
            MenuGroup {
                act(Icons.Outlined.Flag, "Report") { showReportDialog(post.fullname, post.subreddit) }
                if (post.author != "[deleted]") act(Icons.Outlined.Palette, "Colour ${userName(post.author)}") { com.bennybar.luli_for_reddit.ui.pickUserColor(post.author) } // #407
                // Not yourself, and not nobody.
                if (post.author != "[deleted]" && !post.author.equals(app.session.username, ignoreCase = true)) {
                    act(Icons.Rounded.Block, "Block ${userName(post.author)}") { confirmBlockUser(post.author) }
                }
            }
            if (post.canModPost) {
                MenuLabel("Moderate")
                MenuGroup {
                    act(Icons.Outlined.CheckCircleOutline, "Approve") { modAction("Approved") { it.modApprove(post.fullname) } }
                    act(Icons.Rounded.Block, "Remove") { modAction("Removed") { it.modRemove(post.fullname) } }
                    act(Icons.Outlined.ReportGmailerrorred, "Remove as spam") {
                        modAction("Removed as spam") { it.modRemove(post.fullname, spam = true) }
                    }
                    act(
                        if (post.locked) Icons.Rounded.LockOpen else Icons.Outlined.Lock,
                        if (post.locked) "Unlock" else "Lock",
                    ) { modAction(if (post.locked) "Unlocked" else "Locked") { it.modLock(post.fullname, !post.locked) } }
                }
            }
            MenuGroup {
                act(Icons.Rounded.AutoAwesome, "Tune For You", "Why it's here · more or less like it · mute r/${post.subreddit}") {
                    showTuneSheet(post)
                }
            }
        }
    }
}

/** Runs a moderator action and reports the outcome. True when it went through. */
suspend fun modAction(doneMsg: String, action: suspend (RedditRepository) -> Unit): Boolean {
    try {
        action(app.repository)
        snack(doneMsg)
        return true
    } catch (e: RedditApiException) {
        snack(
            if (e.statusCode == 403) "Reddit refused that. If you moderate this community, " +
                "sign out and back in so Ilay can request moderator permission."
            else friendlyError(e),
        )
    } catch (e: Exception) {
        snack(friendlyError(e))
    }
    return false
}

/** Hides [post] on Reddit and in open feeds (app.hiddenPosts), with Undo. */
/**
 * "Already seen elsewhere" (read in the official app, on the web…): marks it
 * read, so For You / Blend treat it as opened and won't bring it back, and
 * drops it from the feeds on screen. Local only — Reddit isn't told.
 */
fun alreadySeen(post: Post) {
    val wasRead = post.id in app.history.ids.value
    app.history.markViewed(post)
    app.hiddenPosts.add(post.id)
    app.navigator.showSnackbar("Marked as seen", actionLabel = "Undo") {
        app.hiddenPosts.remove(post.id)
        if (!wasRead) app.history.removeViewed(post.id)
    }
}

suspend fun hidePost(post: Post) {
    val repo = app.repository
    app.hiddenPosts.add(post.id)
    try {
        repo.setHidden(post.fullname, true)
        app.forYou.learner.hidePost(post) // a clear "not for me"
        app.navigator.showSnackbar("Post hidden", actionLabel = "Undo") {
            app.hiddenPosts.remove(post.id)
            app.forYou.learner.hidePost(post, undo = true)
            app.scope.launch { runCatching { repo.setHidden(post.fullname, false) } } // best effort
        }
    } catch (e: Exception) {
        app.hiddenPosts.remove(post.id)
        snack("Couldn't hide: ${friendlyError(e)}")
    }
}

private val reportReasons = listOf(
    "Spam",
    "Harassment or bullying",
    "Hate speech",
    "Violence or threats",
    "Misinformation",
    "Breaks subreddit rules",
)

/** Report dialog: preset reasons or a custom one. Works for posts and comments. */
/**
 * Reports [fullname] (a post or comment), or what [send] reports (a user, #221).
 * With [subreddit], the sub's own rules are listed first (#325): picking one
 * reports to that sub's mods. They load in the background; Reddit's reasons
 * are usable right away, and a failed fetch just leaves the section out.
 */
suspend fun showReportDialog(fullname: String, subreddit: String? = null, send: (suspend (String) -> Unit)? = null) {
    val sub = subreddit?.takeIf { it.isNotEmpty() && send == null && !it.startsWith("u_") }
    // (reason, is a sub rule)
    val picked = Overlays.show<Pair<String, Boolean>> { done ->
        var selected by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
        var custom by remember { mutableStateOf("") }
        val subRules by produceState<List<SubredditRule>?>(if (sub == null) emptyList() else null) {
            if (sub != null) {
                value = runCatching { SubredditRule.forThing(app.repository.getReportRules(sub), fullname) }.getOrDefault(emptyList())
            }
        }
        @Composable
        fun reasonRow(r: String, rule: Boolean) {
            val choice = r to rule
            Row(
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = selected == choice, role = Role.RadioButton) { selected = choice; custom = "" }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = selected == choice, onClick = null)
                Spacer(Modifier.size(12.dp))
                Text(r, style = MaterialTheme.typography.bodyMedium)
            }
        }
        AlertDialog(
            onDismissRequest = { done(null) },
            title = { Text("Report") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (sub != null) {
                        val rules = subRules
                        if (rules == null) {
                            Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.size(12.dp))
                                Text("Loading r/$sub rules…", style = MaterialTheme.typography.bodySmall)
                            }
                        } else if (rules.isNotEmpty()) {
                            Text("r/$sub rules", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 4.dp))
                            for (r in rules) reasonRow(r.shortName, rule = true)
                            Spacer(Modifier.height(8.dp))
                            Text("Reddit rules", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                    for (r in reportReasons) reasonRow(r, rule = false)
                    Spacer(Modifier.height(8.dp))
                    TextField(
                        value = custom,
                        onValueChange = { custom = it; selected = null },
                        placeholder = { Text("Other reason (optional)") },
                        shape = BloomFieldShape,
                        colors = bloomFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = { (custom.trim().ifEmpty { null }?.let { it to false } ?: selected)?.let(done) }) { Text("Report") }
            },
            dismissButton = { TextButton(onClick = { done(null) }) { Text("Cancel") } },
        )
    } ?: return
    val (reason, subRule) = picked
    try {
        if (send != null) send(reason) else app.repository.report(fullname, reason, sub, subRule)
        if (send == null && fullname.startsWith("t3_")) {
            // A reported post leaves the feeds right away, as in the official app (#325);
            // mods may remove it anyway. Local only: Reddit's hide isn't called.
            val id = fullname.removePrefix("t3_")
            app.hiddenPosts.add(id)
            app.navigator.showSnackbar("Reported, and hidden from your feeds", actionLabel = "Undo") { app.hiddenPosts.remove(id) }
        } else {
            snack("Reported. Thanks.")
        }
    } catch (e: Exception) {
        snack("Could not report: ${errorText(e)}")
    }
}

private suspend fun showCrosspostDialog(post: Post) {
    // What was typed: the dialog comes back with it when the crosspost fails.
    var typed = "" to post.title
    // Why the last try failed, in the dialog: a snackbar sits behind its scrim.
    var failed: String? = null
    while (true) {
        val result = Overlays.show<Pair<String, String>> { done ->
            var sr by remember { mutableStateOf(typed.first) }
            var title by remember { mutableStateOf(typed.second) }
            AlertDialog(
                onDismissRequest = { done(null) },
                title = { Text("Crosspost") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextField(
                            value = sr,
                            onValueChange = { sr = it },
                            label = { Text("Subreddit") },
                            prefix = { Text("r/") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
                            shape = BloomFieldShape,
                            colors = bloomFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Title") },
                            minLines = 1,
                            maxLines = 2,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = BloomFieldShape,
                            colors = bloomFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        failed?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
                    }
                },
                confirmButton = {
                    val s = sr.trim().removePrefix("r/")
                    Button(onClick = { done(s to title.trim()) }, enabled = s.isNotEmpty() && title.isNotBlank()) { Text("Post") }
                },
                dismissButton = { TextButton(onClick = { done(null) }) { Text("Cancel") } },
            )
        } ?: return
        typed = result
        val (srName, title) = result
        try {
            val id = app.repository.submitCrosspost(srName, title, post.fullname)
            app.navigator.push(Route.Post(srName, id))
            return
        } catch (e: Exception) {
            failed = "Crosspost failed: ${errorText(e)}"
        }
    }
}

/** Confirms and blocks a user. Reusable from posts, comments and profiles. */
suspend fun confirmBlockUser(username: String) {
    if (username.isEmpty() || username == "[deleted]") return
    val ok = Overlays.show<Boolean> { done ->
        AlertDialog(
            onDismissRequest = { done(false) },
            title = { Text("Block u/$username?") },
            text = {
                Text(
                    "You won't see their posts, comments, or messages anymore. You can " +
                        "unblock them later on their profile.",
                )
            },
            confirmButton = { Button(onClick = { done(true) }) { Text("Block") } },
            dismissButton = { TextButton(onClick = { done(false) }) { Text("Cancel") } },
        )
    }
    if (ok != true) return
    try {
        app.repository.blockUser(username)
        // Their comments and posts go at once (#453), not at the next sync.
        app.contentFilters.add("blocked", username)
        snack("Blocked u/$username")
    } catch (e: Exception) {
        snack("Could not block: ${errorText(e)}")
    }
}

/** Unblocks a user from their profile (#472); their posts and comments show again at once. */
suspend fun unblockUser(username: String) {
    try {
        app.repository.unblockUser(username)
        app.contentFilters.remove("blocked", username.lowercase())
        snack("Unblocked ${userName(username)}")
    } catch (e: Exception) {
        snack("Could not unblock: ${errorText(e)}")
    }
}

/** "Delete [what]? This cannot be undone." */
suspend fun confirmDelete(what: String): Boolean =
    Overlays.show<Boolean> { done ->
        AlertDialog(
            onDismissRequest = { done(false) },
            title = { Text("Delete $what?") },
            text = { Text("This cannot be undone.") },
            confirmButton = { Button(onClick = { done(true) }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { done(false) }) { Text("Cancel") } },
        )
    } == true

/** Browsing without an account: account-only actions are left out. */
private fun anonymousSession(): Boolean =
    (app.session.state.value as? com.bennybar.luli_for_reddit.auth.SessionState.LoggedIn)?.session?.anonymous != false

/**
 * New comment, mirrored so its tail is on the left like the app's other bubbles (#426); the
 * plus is symmetric, so only the tail moves. Filled on the floating button, like New post's;
 * outlined in menus, like their other entries (#420).
 */
internal val NewCommentIcon: ImageVector by lazy { tailLeft(androidx.compose.material.icons.Icons.Rounded.AddComment, "NewComment") }
internal val NewCommentIconOutlined: ImageVector by lazy { tailLeft(androidx.compose.material.icons.Icons.Outlined.AddComment, "NewCommentOutlined") }

private fun tailLeft(src: ImageVector, name: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = src.defaultWidth,
        defaultHeight = src.defaultHeight,
        viewportWidth = src.viewportWidth,
        viewportHeight = src.viewportHeight,
    ).apply {
        addGroup(scaleX = -1f, pivotX = src.viewportWidth / 2)
        for (n in src.root) if (n is androidx.compose.ui.graphics.vector.VectorPath) {
            addPath(n.pathData, n.pathFillType, n.name, n.fill, n.fillAlpha, n.stroke, n.strokeAlpha, n.strokeLineWidth, n.strokeLineCap, n.strokeLineJoin, n.strokeLineMiter)
        }
        clearGroup()
    }.build()
