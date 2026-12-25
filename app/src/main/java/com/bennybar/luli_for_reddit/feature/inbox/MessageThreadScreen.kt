package com.bennybar.luli_for_reddit.feature.inbox

import com.bennybar.luli_for_reddit.ui.sendingIconButtonColors
import androidx.compose.material3.LocalContentColor
import com.bennybar.luli_for_reddit.ui.Loading
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.net.uploadToCatbox
import com.bennybar.luli_for_reddit.core.timeAgo
import com.bennybar.luli_for_reddit.feature.auth.BloomTextField
import com.bennybar.luli_for_reddit.feature.compose.AttachmentPreview
import com.bennybar.luli_for_reddit.feature.compose.MediaAttachment
import com.bennybar.luli_for_reddit.feature.compose.AttachmentLoading
import com.bennybar.luli_for_reddit.feature.compose.COMMENT_LIMIT
import com.bennybar.luli_for_reddit.feature.compose.LengthCounter
import com.bennybar.luli_for_reddit.feature.compose.keyboardMediaReceiver
import com.bennybar.luli_for_reddit.feature.compose.redditLength
import com.bennybar.luli_for_reddit.feature.compose.pasteImageAttachment
import com.bennybar.luli_for_reddit.feature.compose.readAttachment
import com.bennybar.luli_for_reddit.feature.media.launchForResult
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.feature.markdown.RedditMarkdown
import com.bennybar.luli_for_reddit.model.InboxItem
import com.bennybar.luli_for_reddit.model.InboxKind
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.nav.NavCache
import com.bennybar.luli_for_reddit.ui.ErrorView
import kotlinx.serialization.json.put
import kotlinx.serialization.json.buildJsonObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.ui.userName
import com.bennybar.luli_for_reddit.ui.subredditName
import com.bennybar.luli_for_reddit.feature.feed.LetterAvatar
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** A private-message conversation. The root InboxItem is in NavCache under [fullname] (else fetched). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageThreadScreen(fullname: String) {
    val nav = LocalNavigator.current
    var root by remember { mutableStateOf(NavCache.get<InboxItem>(fullname)) }
    var loadError by remember { mutableStateOf<Throwable?>(null) }
    var attempt by remember { mutableStateOf(0) }

    // The item in memory paints at once, and the thread is always fetched: opened from a
    // notification there's nothing in memory, and from All or Unread only that one message.
    LaunchedEffect(attempt) {
        loadError = null
        try {
            root = app.repository.getMessageThread(fullname) ?: throw Exception("This message is no longer available.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (root == null) loadError = e
        }
    }

    val r = root
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        r?.subject?.ifEmpty { null } ?: "Message",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            when {
                // The draft stays under the message that was opened, whichever the thread's first is.
                r != null -> Thread(listOf(r), conversation = false, draftKey = "msgreply_$fullname")
                loadError != null -> ErrorView(loadError, onRetry = { attempt++ })
                else -> Loading(Modifier.align(Alignment.Center))
            }
        }
    }
}

/**
 * Every loaded message with one person (#315), [key] as [Correspondent.key]: the Messages
 * list's threads with them, oldest first, as one chat. Their new ones are read on opening.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(key: String) {
    val nav = LocalNavigator.current
    val state by app.inbox.tab("messages").collectAsStateWithLifecycle()
    val me = app.session.username
    LaunchedEffect(Unit) { app.inbox.ensureLoaded("messages") }
    // Taken once, as it opens: new mail or marking read doesn't rebuild the chat under the
    // reply being typed. The "N new" line keeps showing where the new ones began.
    var conv by remember { mutableStateOf<Conversation?>(null) }
    LaunchedEffect(state.items, state.loading) {
        if (conv != null || state.loading) return@LaunchedEffect
        val found = conversations(state.items, me).firstOrNull { it.with.key == key }
        conv = found
        if (found != null) app.inbox.markReadMany(unreadIn(found.threads, me))
    }
    val c = conv
    val cs = MaterialTheme.colorScheme
    val icons by app.authorAvatars.icons.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (c != null) {
                            if (c.with.isSubreddit) {
                                Box(Modifier.size(36.dp).background(cs.tertiaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Shield, null, Modifier.size(20.dp), tint = cs.onTertiaryContainer)
                                }
                            } else {
                                LetterAvatar(c.with.name, 36.dp, cs.surfaceContainerHighest, cs.onSurfaceVariant, imageUrl = icons[c.with.name.lowercase()])
                            }
                            Spacer(Modifier.size(10.dp))
                        }
                        Text(
                            c?.let { if (it.with.isSubreddit) subredditName(it.with.name) else userName(it.with.name) } ?: "Messages",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { nav.pop() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
            when {
                c != null -> Thread(c.threads, conversation = true)
                state.loading -> Loading(Modifier.align(Alignment.Center))
                state.error != null -> ErrorView(state.error, onRetry = { app.inbox.refresh("messages") })
                else -> Text("These messages aren't loaded any more.", Modifier.align(Alignment.Center).padding(32.dp))
            }
        }
    }
}

/**
 * [threads] as one chat, oldest first. As a [conversation] (#315) each thread starts under
 * its date and subject, and a line marks where the new ones begin; a reply goes to the
 * newest thread.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Thread(threads: List<InboxItem>, conversation: Boolean, draftKey: String = "msgreply_${threads.last().fullname}") {
    val root = threads.last()
    val nav = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val me = app.session.username
    // Sent from here. The fetched thread landing just after a quick send builds the chat
    // again (the reply and an attached photo stay), with what it doesn't have yet, as iOS.
    val sent = remember { mutableStateListOf<ChatEntry.Message>() }
    val entries = remember(threads, sent.size) {
        val fresh = chatEntries(threads, me, dividers = conversation)
        val bodies = fresh.mapNotNull { (it as? ChatEntry.Message)?.message?.body }.toSet()
        fresh + sent.filter { it.message.body !in bodies }
    }
    val messages = entries.filterIsInstance<ChatEntry.Message>().map { it.message }
    var reply by remember { mutableStateOf(TextFieldValue(app.drafts.get(draftKey) ?: "")) }
    var media by remember { mutableStateOf<MediaAttachment?>(null) }
    var sending by remember { mutableStateOf(false) }
    // A picked file still being read: sending now would go without it.
    var attaching by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val cs = MaterialTheme.colorScheme

    // Chat-style: start at (and follow) the newest message.
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) listState.animateScrollToItem(entries.size - 1)
    }

    fun setReply(v: TextFieldValue) {
        reply = v
        app.drafts.save(
            draftKey, v.text,
            buildJsonObject {
                put("kind", "msgreply"); put("subject", root.subject)
                (messages.firstOrNull { !it.author.equals(me, ignoreCase = true) }?.author ?: root.author).let { put("to", it) }
            },
        )
    }

    fun send() {
        var text = reply.text.trim()
        val m = media
        if (text.isEmpty() && m == null) return
        sending = true
        // Reply to the most recent real message in the thread for correct threading.
        val target = messages.last { !it.fullname.startsWith("local_") }.fullname
        val user = app.session.username
        // On the app scope: leaving the conversation mustn't cancel a message on its way.
        app.scope.launch {
            try {
                if (m != null) {
                    // Reddit messages are markdown-text only, so host on Catbox + link.
                    val url = uploadToCatbox(m.bytes, m.filename)
                    text = if (text.isEmpty()) url else "$text\n\n$url"
                }
                // The repository follows the session: after an account switch it would go out as the other account.
                if (app.session.username != user) throw Exception("You switched accounts, so this wasn't sent")
                app.repository.sendReply(target, text)
                // The sender's draft, whoever is signed in by now.
                app.drafts.clear(draftKey, user)
                // The Messages list has it too from now: it was only on this screen, and gone on reopening.
                if (app.inbox.tab("messages").value.items.isNotEmpty()) app.inbox.refresh("messages")
                sent.add(
                    ChatEntry.Message(InboxItem(
                        fullname = "local_${sent.size}",
                        kind = InboxKind.MESSAGE,
                        author = me.ifEmpty { "you" },
                        subject = root.subject,
                        body = text,
                        createdUtc = System.currentTimeMillis(),
                    )),
                )
                reply = TextFieldValue("")
                media = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                nav.showSnackbar((e.message ?: e.toString()).removePrefix("Exception: "))
            } finally {
                sending = false
            }
        }
    }

    fun setMedia(emptyMsg: String? = null, pick: suspend () -> MediaAttachment?) {
        scope.launch {
            try {
                val m = pick()
                if (m == null) {
                    if (emptyMsg != null) nav.showSnackbar(emptyMsg)
                    return@launch
                }
                media = m
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                nav.showSnackbar((e.message ?: e.toString()).removePrefix("Exception: "))
            }
        }
    }

    suspend fun pick(isVideo: Boolean): MediaAttachment? {
        val type = if (isVideo) ActivityResultContracts.PickVisualMedia.VideoOnly else ActivityResultContracts.PickVisualMedia.ImageOnly
        val uri = launchForResult(ActivityResultContracts.PickVisualMedia(), PickVisualMediaRequest(type)) ?: return null
        attaching = true
        try {
            return readAttachment(context, uri, isVideo)
        } finally {
            attaching = false
        }
    }

    // The attach menu, as a bottom sheet (image / video / paste).
    fun showAttachMenu() {
        scope.launch {
            val choice = Overlays.show<Int> { done ->
                ModalBottomSheet(onDismissRequest = { done(null) }) {
                    Column(Modifier.navigationBarsPadding()) {
                        AttachOption(Icons.Outlined.Image, "Attach image") { done(0) }
                        AttachOption(Icons.Outlined.Videocam, "Attach video") { done(1) }
                        AttachOption(Icons.Rounded.ContentPaste, "Paste image") { done(2) }
                    }
                }
            } ?: return@launch
            when (choice) {
                0 -> setMedia { pick(isVideo = false) }
                1 -> setMedia { pick(isVideo = true) }
                else -> setMedia(emptyMsg = "No image on the clipboard.") { pasteImageAttachment(context) }
            }
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val maxBubble = maxWidth * 0.78f
            val maxPill = maxWidth * 0.85f
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                itemsIndexed(entries, key = { _, e -> e.key }, contentType = { _, e -> e::class.simpleName }) { i, e ->
                    when (e) {
                        // The date and subject as a small pill (#358).
                        is ChatEntry.ThreadStart -> Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "${dayLabel(e.root.createdUtc)} · ${e.root.subject.ifEmpty { "(no subject)" }}",
                                Modifier
                                    .widthIn(max = maxPill)
                                    .background(cs.surfaceContainerHigh, CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                textAlign = TextAlign.Center,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        is ChatEntry.NewFrom -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            HorizontalDivider(Modifier.weight(1f), color = cs.outlineVariant)
                            Text("${e.count} new", Modifier.padding(horizontal = 10.dp), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
                            HorizontalDivider(Modifier.weight(1f), color = cs.outlineVariant)
                        }
                        is ChatEntry.Message -> MessageBubble(e.message, me, maxBubble, bubbleRun(entries, i))
                    }
                }
            }
        }
        Column(Modifier.navigationBarsPadding().padding(start = 8.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)) {
            if (attaching) {
                AttachmentLoading()
                Spacer(Modifier.height(6.dp))
            } else {
                media?.let { m ->
                    AttachmentPreview(m, onRemove = { media = null })
                    Spacer(Modifier.height(6.dp))
                }
            }
            LengthCounter(reply.text, COMMENT_LIMIT)
            // One pill with Attach inside it and a round Send beside it, like WhatsApp (#358).
            // The field grows to five lines; Send stays with its last line.
            Row(verticalAlignment = Alignment.Bottom) {
                BloomTextField(
                    value = reply,
                    onValueChange = ::setReply,
                    modifier = Modifier.weight(1f),
                    placeholder = "Message",
                    shape = RoundedCornerShape(28.dp),
                    trailingIcon = {
                        IconButton(onClick = ::showAttachMenu, enabled = !sending && !attaching) {
                            Icon(Icons.Rounded.AttachFile, "Attach")
                        }
                    },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 5,
                    mediaReceiver = Modifier.keyboardMediaReceiver(onMedia = { media = it }, onError = nav::showSnackbar, onLoading = { attaching = it }),
                )
                Spacer(Modifier.size(8.dp))
                // Send only once there's something to send (#358).
                val hasContent = reply.text.isNotBlank() || media != null
                FilledIconButton(
                    onClick = ::send,
                    enabled = hasContent && !sending && !attaching && redditLength(reply.text.trim()) <= COMMENT_LIMIT,
                    modifier = Modifier.padding(bottom = 4.dp).size(48.dp),
                    colors = sendingIconButtonColors(sending),
                ) {
                    if (sending) Loading(Modifier.size(24.dp), color = LocalContentColor.current)
                    else Icon(Icons.AutoMirrored.Rounded.Send, "Send")
                }
            }
        }
    }
}

@Composable
private fun AttachOption(icon: ImageVector, label: String, onClick: () -> Unit) {
    ListItem(
        content = { Text(label) },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/** A short date for a thread's start in a conversation: "Today", else "Nov 12" (with the year when not this one). */
private fun dayLabel(at: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val d = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
    val today = java.time.LocalDate.now(zone)
    val pattern = if (d.year == today.year) "MMM d" else "MMM d, yyyy"
    return if (d == today) "Today" else d.format(java.time.format.DateTimeFormatter.ofPattern(pattern))
}

/**
 * A chat bubble (#358). A run of messages from one person reads as a group: close together,
 * the corners on their side tightened between bubbles, and a small tail on the run's first.
 * Their name shows once, at the top of a run (never on your own); the time sits inside, bottom-end.
 */
@Composable
private fun MessageBubble(m: InboxItem, me: String, maxBubble: androidx.compose.ui.unit.Dp, run: BubbleRun) {
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    val mine = isMine(m, me)
    val big = 18.dp
    // The tail is on the run's first bubble, at the top, like WhatsApp (#358).
    val sideTop = if (run.first) 4.dp else 6.dp
    val sideBottom = if (run.last) big else 6.dp
    // Start/end follow the layout direction, so the tail stays on the sender's side in RTL too.
    val shape = if (mine) {
        RoundedCornerShape(topStart = big, topEnd = sideTop, bottomEnd = sideBottom, bottomStart = big)
    } else {
        RoundedCornerShape(topStart = sideTop, topEnd = big, bottomEnd = big, bottomStart = sideBottom)
    }
    Box(
        Modifier.fillMaxWidth().padding(bottom = if (run.last) 10.dp else 2.dp),
        contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Column(
            Modifier
                .widthIn(max = maxBubble)
                .background(if (mine) cs.primaryContainer else cs.surfaceContainerHighest, shape)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
        ) {
            if (run.first && !mine) {
                Text(userName(m.author), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = cs.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
            }
            RedditMarkdown(m.body, fontSize = 14.sp, selectable = true, onLinkClick = nav::openLink)
            Text(
                timeAgo(m.createdUtc),
                Modifier.align(Alignment.End).padding(top = 2.dp),
                fontSize = 11.sp,
                color = if (mine) cs.onPrimaryContainer.copy(alpha = 0.7f) else cs.onSurfaceVariant,
            )
        }
    }
}
