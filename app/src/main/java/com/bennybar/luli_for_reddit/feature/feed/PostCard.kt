package com.bennybar.luli_for_reddit.feature.feed

import kotlinx.coroutines.delay
import com.bennybar.luli_for_reddit.ui.appendName
import com.bennybar.luli_for_reddit.ui.namePillContent
import com.bennybar.luli_for_reddit.ui.userPillText
import com.bennybar.luli_for_reddit.ui.nameThen
import com.bennybar.luli_for_reddit.ui.userColor
import com.bennybar.luli_for_reddit.ui.userPill
import com.bennybar.luli_for_reddit.ui.pressShown
import com.bennybar.luli_for_reddit.ui.theme.corner
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.LaunchedEffect
import com.bennybar.luli_for_reddit.ui.theme.ScaledText
import com.bennybar.luli_for_reddit.ui.theme.TextKind
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.RectangleShape
import com.bennybar.luli_for_reddit.ui.subredditName
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import com.bennybar.luli_for_reddit.model.UserFlair
import com.bennybar.luli_for_reddit.feature.media.GalleryM3Carousel
import com.bennybar.luli_for_reddit.feature.media.RevealedMedia
import com.bennybar.luli_for_reddit.feature.media.blursNsfw
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.rounded.Schedule
import com.bennybar.luli_for_reddit.feature.reminders.PostReminders
import com.bennybar.luli_for_reddit.feature.web.rememberWebSignIn
import com.bennybar.luli_for_reddit.nav.Route
import com.bennybar.luli_for_reddit.ui.rememberPressShape
import androidx.compose.material3.TextButton
import kotlin.math.roundToInt
import android.annotation.SuppressLint
import com.bennybar.luli_for_reddit.feature.media.externalVideoSource
import com.bennybar.luli_for_reddit.feature.media.isExternalVideo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Gif
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import com.bennybar.luli_for_reddit.feature.media.shareAsMedia
import com.bennybar.luli_for_reddit.feature.media.canShareAsMedia
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import com.bennybar.luli_for_reddit.ui.PRESSED_CORNER
import com.bennybar.luli_for_reddit.ui.pressMorphShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.AsyncImage
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.compactNumber
import com.bennybar.luli_for_reddit.core.redditPostRoute
import com.bennybar.luli_for_reddit.core.timeAgo
import com.bennybar.luli_for_reddit.feature.foryou.showTuneSheet
import com.bennybar.luli_for_reddit.feature.media.GalleryCarousel
import com.bennybar.luli_for_reddit.feature.media.mediaSource
import com.bennybar.luli_for_reddit.feature.media.previewAspect
import com.bennybar.luli_for_reddit.feature.media.InlineVideo
import com.bennybar.luli_for_reddit.feature.media.playsInline
import com.bennybar.luli_for_reddit.feature.media.NsfwBlur
import com.bennybar.luli_for_reddit.feature.media.postVideoUrl
import com.bennybar.luli_for_reddit.feature.media.autoplayNow
import com.bennybar.luli_for_reddit.feature.post.hidePost
import com.bennybar.luli_for_reddit.feature.post.showPostActionsSheet
import com.bennybar.luli_for_reddit.feature.post.showReplySheet
import com.bennybar.luli_for_reddit.model.GalleryImage
import com.bennybar.luli_for_reddit.model.Post
import com.bennybar.luli_for_reddit.model.PostType
import com.bennybar.luli_for_reddit.nav.AppNavigator
import com.bennybar.luli_for_reddit.nav.LocalNavigator
import com.bennybar.luli_for_reddit.settings.PostDisplay
import com.bennybar.luli_for_reddit.settings.Settings
import com.bennybar.luli_for_reddit.ui.theme.postTitleWeight
import com.bennybar.luli_for_reddit.settings.SwipeAction
import com.bennybar.luli_for_reddit.state.PostOverride
import com.bennybar.luli_for_reddit.state.PostOverrides
import com.bennybar.luli_for_reddit.ui.theme.LocalVoteColors
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.bennybar.luli_for_reddit.ui.userName

/** The vote each post is waiting to send to Reddit, by post id (main thread only; see [PostActions.vote]). */
private val votesToSend = HashMap<String, Int>()

/**
 * The actions behind a card. Network calls run on the app scope, so a vote
 * still completes (or rolls back) if the card scrolls away mid-request.
 */
@Immutable
internal class PostActions(val post: Post, val nav: AppNavigator) {
    // Vote / score / saved / comment-count live in the shared post-overrides
    // store (keyed by post id) so the card stays in sync with the post-detail
    // screen and survives scrolling.
    private val ov: PostOverride get() = app.postOverrides.effective(post)

    fun vote(dir: Int) {
        val overrides = app.postOverrides
        val current = PostOverrides.dirOf(ov.likes)
        val target = if (current == dir) 0 else dir
        overrides.setVote(post, target)
        val learner = app.forYou.learner
        learner.vote(post, current, target)
        // One request per post at a time, the latest vote last: two quick votes were two
        // requests with no order between them, and the first one failing undid the second.
        if (votesToSend.put(post.id, target) != null) return // the one in flight sends it after
        app.scope.launch {
            var sent = current // what Reddit has
            var unsure = false // a request failed here: Reddit may have applied it all the same
            while (true) {
                val want = votesToSend[post.id] ?: break
                if (want == sent && !unsure) {
                    votesToSend.remove(post.id)
                    break
                }
                try {
                    app.repository.vote(post.fullname, want)
                    sent = want
                    unsure = false
                } catch (e: Exception) {
                    // A newer vote was made meanwhile: that one is sent, nothing to undo. Always:
                    // a request that timed out may have reached Reddit, so `sent` can't be trusted.
                    if (votesToSend[post.id] != want) {
                        unsure = true
                        continue
                    }
                    votesToSend.remove(post.id)
                    overrides.setVote(post, sent) // revert
                    learner.vote(post, want, sent)
                    nav.showActionError("vote", e)
                    break
                }
            }
        }
    }

    fun toggleSave() {
        val overrides = app.postOverrides
        val next = !ov.saved
        overrides.setSaved(post, next)
        val learner = app.forYou.learner
        learner.save(post, next)
        if (next) PostReminders.offer(post) else PostReminders.cancel(post.id)
        app.scope.launch {
            try {
                app.repository.setSaved(post.fullname, next)
            } catch (e: Exception) {
                overrides.setSaved(post, !next)
                learner.save(post, !next)
                nav.showActionError(if (next) "save" else "unsave", e)
            }
        }
    }

    fun openDetail() {
        Analytics.postOpened()
        if (app.settings.value.trackHistory) app.history.markViewed(post)
        app.forYou.learner.open(post)
        nav.openPost(post)
    }

    fun openMedia() {
        val p = post
        // Viewing media is engagement too (slightly stronger than a plain open).
        if (p.type != PostType.SELF) app.forYou.learner.viewMedia(p)
        when (p.type) {
            // It grows out of the card's picture (#319), showing the card's copy until it's in.
            PostType.IMAGE -> nav.openImage(
                p.previewUrl ?: p.url, title = p.title,
                thumb = cardImg(p, app.settings.value) ?: p.thumbnailUrl, source = p.id, aspect = previewAspect(p),
            )
            // Play reddit's mp4 variant (small, loops); else the animated .gif. Either grows
            // out of the card's clip or still too (#326).
            PostType.GIF -> if (p.gifMp4Url != null) {
                nav.openVideo(
                    p.gifMp4Url, title = p.title, downloadUrl = p.gifMp4Url, externalUrl = p.url, gif = true,
                    source = p.id, aspect = previewAspect(p), thumb = cardImg(p, app.settings.value),
                )
            } else {
                nav.openImage(p.url, title = p.title, source = p.id, aspect = previewAspect(p))
            }
            PostType.GALLERY -> nav.openGallery(p.gallery, title = p.title, source = p.id)
            PostType.VIDEO -> nav.openPostVideo(p, thumb = cardImg(p, app.settings.value))
            // A link to a Reddit post (e.g. a crosspost whose original didn't load) opens in Ilay.
            // A share link (Post.shareLink) whose original didn't load is resolved on tap.
            PostType.LINK -> if (p.shareLink) nav.openLink(p.url) else redditPostRoute(p.url)?.let(nav::push) ?: nav.openInBrowser(p.url)
            PostType.SELF -> openDetail()
        }
    }

    fun openSubreddit() = nav.openSubreddit(post.subreddit)

    fun openAuthor() {
        val a = post.author
        if (a.isNotEmpty() && a != "[deleted]") nav.openUser(a)
    }

    /** Long-press → "Tune For You": why it's here, and explicit More/Less. */
    fun tune() = showTuneSheet(post)

    fun more() = showPostActionsSheet(post)

    fun toggleRead(seen: Boolean) {
        if (seen) app.history.removeViewed(post.id) else app.history.markViewed(post)
    }

    fun reply() {
        app.scope.launch {
            val reply = showReplySheet(post.fullname, parentDepth = -1, post = post)
            if (reply != null) app.postOverrides.bumpComments(post, 1)
        }
    }

    fun hide() {
        app.scope.launch { hidePost(post) }
    }

    fun share() {
        // Sharing is a strong interest signal (as in the ⋮ sheet).
        app.forYou.learner.share(post)
        nav.share("https://reddit.com${post.permalink}", subject = post.title)
    }

    /** The image(s) / video themselves, downloaded, rather than a link. */
    fun shareMedia() {
        app.forYou.learner.share(post)
        shareAsMedia(post)
    }
}

/** A read post with Settings → Dim read posts → Text only: its title and text fade (set by PostCard). */
private val LocalReadTextDim = staticCompositionLocalOf { false }

/** Fades a read post's title / text when only text is dimmed (images stay bright). */
@Composable
private fun Modifier.readDim(): Modifier = if (LocalReadTextDim.current) this.alpha(0.5f) else this

/** True in Home / For You, where the "Dismiss" swipe action applies (set by PostListView). */
val LocalDismissible = staticCompositionLocalOf { false }

/** True on the front page (Home, For You, Best / Hot / New), where "Hide subreddit for 7 days" applies (set by PostListView). */
val LocalFrontpage = staticCompositionLocalOf { false }

/** Removes [post] from Home / For You for a day (local only), with Undo. */
private fun dismissPost(post: Post) {
    app.dismissedPosts.add(post.id)
    app.forYou.learner.dismiss(post)
    app.navigator.showSnackbar("Dismissed for today", actionLabel = "Undo") {
        app.dismissedPosts.remove(post.id)
        app.forYou.learner.dismiss(post, undo = true)
    }
}

/** Hides [post]'s subreddit from the front page for 7 days (local only), with Undo. */
fun hideSubFromHome(post: Post) {
    val sub = post.subreddit.lowercase()
    if (sub.isEmpty()) return
    app.hiddenHomeSubs.add(sub)
    app.forYou.learner.hideSubreddit(post)
    app.navigator.showSnackbar("r/${post.subreddit} hidden from your front page for 7 days", actionLabel = "Undo") {
        app.hiddenHomeSubs.remove(sub)
        app.forYou.learner.hideSubreddit(post, undo = true)
    }
}

/** Adds [post]'s subreddit to the content filters: hidden from every feed but its own, for good, with Undo. */
fun filterOutSub(post: Post) {
    val sub = post.subreddit.lowercase()
    if (sub.isEmpty()) return
    app.contentFilters.add("subreddit", sub)
    app.forYou.learner.filterOutSubreddit(post)
    app.navigator.showSnackbar("r/${post.subreddit} filtered out of your feeds", actionLabel = "Undo") {
        app.contentFilters.remove("subreddit", sub)
        app.forYou.learner.filterOutSubreddit(post, undo = true)
    }
}

/** The live override for one post: only this card recomposes when it changes. */
@Composable
internal fun rememberOverride(post: Post): State<PostOverride?> {
    val flow = remember(post.id) { app.postOverrides.state.map { it[post.id] }.distinctUntilChanged() }
    // Seeds the first frame with the current value; the collected flow then
    // keeps it up to date (so this .value read can't go stale).
    @SuppressLint("StateFlowValueCalledInComposition")
    val initial = app.postOverrides.state.value[post.id]
    return flow.collectAsState(initial = initial)
}

/**
 * [post], or once its original has loaded, the crosspost rebuilt around it
 * (Post.missingCrosspostParent): only this card recomposes when it arrives.
 */
@Composable
internal fun rememberCrosspost(post: Post): Post {
    if (!post.missingCrosspostParent) return post
    val flow = remember(post.id) { app.repository.crossposts.map { it[post.id] }.distinctUntilChanged() }
    @SuppressLint("StateFlowValueCalledInComposition")
    val merged by flow.collectAsState(initial = app.repository.crossposts.value[post.id])
    // For You's "why you're seeing this" is set on the listed post, not the fetched one.
    return remember(post, merged) { merged?.copy(feedReason = post.feedReason) ?: post }
}

/**
 * What a link card says for a link to a Reddit post (opened in Ilay, not the
 * browser): where it was crossposted from, when the link says. Null for any
 * other link, which shows its site.
 */
internal fun redditLinkLabel(p: Post): String? {
    // Not resolved yet (or it couldn't be): still a Reddit post, not an external link.
    if (p.shareLink) return "Reddit post"
    val route = redditPostRoute(p.url) ?: return null
    return if (p.crosspostParent != null && route.subreddit != "_") "Crossposted from ${subredditName(route.subreddit)}" else "Reddit post"
}

/** [post] as its card shows it: translated once its ⋯ → Translate, or Auto-translate titles, is done. */
@Composable
private fun rememberTranslated(post: Post): Post {
    val flow = remember(post.id) { PostTranslations.state.map { it[post.id] }.distinctUntilChanged() }
    @SuppressLint("StateFlowValueCalledInComposition")
    val translation by flow.collectAsState(initial = PostTranslations.state.value[post.id])
    val auto = app.settings.state.collectAsState().value.autoTranslateTitles
    // Not the cards a fling goes past.
    if (auto) LaunchedEffect(post.id) {
        delay(400)
        PostTranslations.autoTitle(post)
    }
    return remember(post, translation) { translation?.applyTo(post) ?: post }
}

/** Whether [post] is in the local history (read). */
@Composable
fun rememberSeen(postId: String): State<Boolean> {
    val flow = remember(postId) { app.history.ids.map { postId in it }.distinctUntilChanged() }
    return flow.collectAsState(initial = app.history.contains(postId))
}

/** A post in a feed, in the layout chosen in Settings (Default / Cards / Mini cards / Calm / Calm cards). */
@Composable
fun PostCard(listed: Post, modifier: Modifier = Modifier, swipeOverride: Pair<SwipeSpec?, SwipeSpec?>? = null) {
    val post = rememberCrosspost(listed)
    val settings by app.settings.state.collectAsState()
    val nav = LocalNavigator.current
    val actions = remember(post, nav) { PostActions(post, nav) }
    val seen by rememberSeen(post.id)
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val reason = post.feedReason

    var outer: Modifier = modifier
    // For You impressions (shown-but-never-opened posts get demoted on the
    // next build) need to know what was seen. A card flung past mid-scroll
    // wasn't really seen; counting it would bury posts the user never had a
    // chance to read. Only a card that sits ≥60% visible for a second counts
    // as shown. ("Mark read on scroll" is the list's: once scrolled past, #201.)
    if (reason != null) {
        outer = outer.onVisibilityChanged(minDurationMs = 1000, minFractionVisible = 0.6f) { visible ->
            if (visible) app.forYou.learner.impression(post)
        }
    }

    val dismissible = LocalDismissible.current
    val frontpage = LocalFrontpage.current
    // What a swipe on this card does, per Settings → Swipe actions.
    fun swipe(action: SwipeAction): SwipeSpec? = when (action) {
        SwipeAction.UPVOTE -> SwipeSpec(action.icon, votes.up) { actions.vote(1) }
        SwipeAction.DOWNVOTE -> SwipeSpec(action.icon, votes.down) { actions.vote(-1) }
        SwipeAction.SAVE -> SwipeSpec(action.icon, cs.primary) { actions.toggleSave() }
        SwipeAction.REPLY -> SwipeSpec(action.icon, cs.tertiary) { actions.reply() }
        SwipeAction.HIDE -> SwipeSpec(action.icon, cs.error) { actions.hide() }
        // Only Home / For You can dismiss; elsewhere this side does nothing.
        SwipeAction.DISMISS -> if (dismissible) SwipeSpec(action.icon, cs.secondary) { dismissPost(post) } else null
        SwipeAction.HIDE_SUB -> if (frontpage) SwipeSpec(action.icon, cs.tertiary) { hideSubFromHome(post) } else null
        SwipeAction.TRANSLATE -> SwipeSpec(action.icon, cs.secondary) { app.scope.launch { PostTranslations.toggle(post) } }
        SwipeAction.COLLAPSE, SwipeAction.NONE -> null
    }
    // A screen can replace the swipe actions (Saved: both sides unsave).
    val startSpec = swipeOverride?.first ?: remember(settings.swipePostStart, actions, votes, cs, dismissible, frontpage) { swipe(settings.swipePostStart) }
    val endSpec = swipeOverride?.second ?: remember(settings.swipePostEnd, actions, votes, cs, dismissible, frontpage) { swipe(settings.swipePostEnd) }

    // The whole card, "why" banner included, is the swipe target (as Flutter).
    SwipeActions(start = startSpec, end = endSpec, modifier = outer, enabled = settings.swipeActions) {
        Column {
            // "Why you're seeing this" banner (For You feed only). Calm shows
            // the reason in the card header instead.
            if (reason != null && !settings.postDisplay.isCalm) ReasonRow(reason, onTune = actions::tune)
            // Dim already-viewed posts when history tracking is on. A
            // page-colour veil looks the same as 55% opacity — the card sits on
            // the page surface — without re-rendering the whole card, images
            // and all, into an offscreen layer every frame it scrolls.
            // Settings → Dim read posts: the whole card (veil), or only its
            // title and text so images and videos stay bright, or Off (#106).
            val dimRead = seen && settings.trackHistory && settings.dimRead
            val veil = if (dimRead && !settings.dimReadTextOnly) cs.surface.copy(alpha = 0.45f) else Color.Transparent
            val dim = Modifier.drawWithContent {
                drawContent()
                if (veil.alpha > 0f) drawRect(veil)
            }
            // Settings › Mark what you voted on: Glow marks the card too, as a comment (#173).
            val ov by rememberOverride(post)
            val likes = ov.let { if (it != null) it.likes else post.likes }
            val glow = if (!settings.voteEdge || !settings.voteGlow) null else when (likes) {
                true -> votes.up
                false -> votes.down
                null -> null
            }
            CompositionLocalProvider(LocalReadTextDim provides (dimRead && settings.dimReadTextOnly)) {
                // The actions keep the post itself: sharing or replying isn't about its translation.
                val shown = rememberTranslated(post)
                when (settings.postDisplay) {
                    PostDisplay.LARGE -> LargeCard(shown, actions, settings, dim, glow)
                    PostDisplay.CARD -> CardsCard(shown, actions, settings, dim, glow)
                    PostDisplay.MINI -> MiniCard(shown, actions, settings, dim, glow)
                    PostDisplay.CALM -> CalmCard(shown, actions, settings, dim, glow)
                    PostDisplay.CALM_CARDS -> CalmCardsCard(shown, actions, settings, dim, glow)
                    PostDisplay.COMPACT -> CompactCard(shown, actions, settings, dim, glow)
                    PostDisplay.COMPACT_CARDS -> CompactCardsCard(shown, actions, settings, dim, glow)
                }
            }
        }
    }
}

// Trending gets a fire icon instead of an emoji in the text (#208). Posts cached
// before 2.0.91 still carry "🔥 Trending on Reddit", so the callers drop it.
private fun reasonIcon(reason: String) =
    if (reason.endsWith("Trending on Reddit")) Icons.Rounded.LocalFireDepartment else Icons.Outlined.Info

@Composable
private fun ReasonRow(reason: String, onTune: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            // Long-press anywhere on the card tunes For You, banner included.
            .pointerInput(onTune) { detectTapGestures(onLongPress = { onTune() }) }
            .padding(start = 18.dp, top = 2.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(reasonIcon(reason), null, Modifier.size(13.dp), tint = cs.primary)
        Spacer(Modifier.width(6.dp))
        Text(
            reason.removePrefix("🔥 "),
            Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.primary,
        )
        // Discoverable entry to the feed-tuning sheet (also on long-press)
        // so "show less from this subreddit" isn't hidden.
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).clickable(onClick = onTune).padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Tune, null, Modifier.size(13.dp), tint = cs.primary)
            Spacer(Modifier.width(4.dp))
            Text("Tune", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = cs.primary)
        }
    }
}

private val TitleLineHeight = 1.25.em

@Composable
private fun LargeCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    val cs = MaterialTheme.colorScheme
    BloomCard(dim, onClick = a::openDetail, onLongClick = a::tune, shape = RoundedCornerShape(corner(28.dp)), glow = glow) {
        Column(Modifier.padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 6.dp)) {
            Header(p, a, s)
            Spacer(Modifier.height(10.dp))
            ScaledText(TextKind.TITLE) { Text(
                p.title,
                Modifier.readDim(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = postTitleWeight(s.postTitleWeight, FontWeight.Bold), lineHeight = TitleLineHeight),
            ) }
            ArrivingFlair(p, s) {
                Spacer(Modifier.height(8.dp))
                Flair(it, from = p)
            }
            CrosspostLine(p)
            ReminderLine(p)
            Spacer(Modifier.height(12.dp))
            Media(p, a, s)
            PollOptions(p)
            if (p.snippet.isNotEmpty()) SpoilerOr(p) {
                Spacer(Modifier.height(4.dp))
                ScaledText(TextKind.POST_TEXT) { Text(
                    rememberSnippet(p),
                    Modifier.readDim(),
                        maxLines = s.textLines(3),
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                ) }
            }
            ActionsRow(p, a)
        }
    }
}

/**
 * "Cards" — a full-width card like the default, but with media capped to a
 * shorter banner height so cards stay compact and scannable.
 */
@Composable
private fun CardsCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    val cs = MaterialTheme.colorScheme
    BloomCard(dim, onClick = a::openDetail, onLongClick = a::tune, shape = RoundedCornerShape(corner(28.dp)), glow = glow) {
        Column(Modifier.padding(start = 16.dp, top = 14.dp, end = 8.dp, bottom = 6.dp)) {
            Header(p, a, s)
            Spacer(Modifier.height(10.dp))
            ScaledText(TextKind.TITLE) { Text(
                p.title,
                Modifier.readDim(),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = postTitleWeight(s.postTitleWeight, FontWeight.Bold), lineHeight = TitleLineHeight),
            ) }
            ArrivingFlair(p, s) {
                Spacer(Modifier.height(8.dp))
                Flair(it, from = p)
            }
            CrosspostLine(p)
            ReminderLine(p)
            Spacer(Modifier.height(12.dp))
            BannerMedia(p, a, s, 180.dp)
            PollOptions(p)
            if (p.snippet.isNotEmpty()) SpoilerOr(p) {
                Spacer(Modifier.height(4.dp))
                ScaledText(TextKind.POST_TEXT) { Text(
                    rememberSnippet(p),
                    Modifier.readDim(),
                        maxLines = s.textLines(2),
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                ) }
            }
            ActionsRow(p, a)
        }
    }
}

/** "Mini cards" — compact: header + title with a small side thumbnail, full action row below. */
@Composable
private fun MiniCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    BloomCard(dim, onClick = a::openDetail, onLongClick = a::tune, shape = RoundedCornerShape(corner(28.dp)), glow = glow) {
        Column(Modifier.padding(start = 14.dp, top = 12.dp, end = 6.dp, bottom = 4.dp)) {
            Header(p, a, s)
            Spacer(Modifier.height(8.dp))
            // Settings › Thumbnail on the left (#389): the picture leads, the buttons slim down.
            val left = s.miniThumbLeft && p.type != PostType.SELF
            Row {
                if (left) {
                    Thumb(p, a, s, 72.dp)
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    ScaledText(TextKind.TITLE) { Text(
                        p.title,
                        Modifier.readDim(),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = postTitleWeight(s.postTitleWeight, FontWeight.Bold), lineHeight = TitleLineHeight),
                    ) }
                    ArrivingFlair(p, s) {
                        Spacer(Modifier.height(6.dp))
                        Flair(it, from = p)
                    }
                    CrosspostLine(p)
                    ReminderLine(p)
                }
                if (p.type != PostType.SELF && !s.miniThumbLeft) {
                    Spacer(Modifier.width(12.dp))
                    Thumb(p, a, s, 88.dp)
                }
            }
            if (s.miniThumbLeft) SlimActionsRow(p, a) else ActionsRow(p, a)
        }
    }
}

/** Feed preview URL, mid-resolution when the data-saver setting is on. */
private fun cardImg(p: Post, s: Settings): String? {
    val preview = if (s.midResThumbnails) p.previewMedUrl ?: p.previewUrl else p.previewUrl
    if (preview != null) return preview
    // Direct image links (preview.redd.it / i.redd.it / i.imgur.com) carry no
    // preview block — use the URL itself.
    if (p.type == PostType.IMAGE || p.type == PostType.GIF) return p.url
    return null
}

/** The image URL a full-width card shows (shared with the list's prefetcher). */
fun feedImageUrl(p: Post, s: Settings): String? = cardImg(p, s) ?: p.gallery.firstOrNull()?.url

internal fun blurOf(p: Post, s: Settings) = blursNsfw(p, s) || p.spoiler
internal fun blurLabel(p: Post, s: Settings) = if (blursNsfw(p, s)) "NSFW" else "Spoiler"

/** Full-width media for the "Cards" layout, cover-cropped to [height]. */
@Composable
private fun BannerMedia(p: Post, a: PostActions, s: Settings, height: Dp) {
    val cs = MaterialTheme.colorScheme
    if (p.type == PostType.SELF) return
    if (p.type == PostType.LINK) {
        LinkPreview(p, a)
        return
    }
    val blur = blurOf(p, s)
    if (isFeedGallery(p)) {
        FeedGallery(p, s, Modifier.padding(bottom = 4.dp), height = height)
        return
    }
    val url = feedImageUrl(p, s)
    // Inline autoplay for videos (when enabled and not NSFW-blurred, or once revealed, #418).
    if (playsInline(p) && (!blur || p.id in RevealedMedia.ids) && autoplayNow(s)) {
        val vurl = postVideoUrl(p)
        if (vurl.isNotEmpty() && !vurl.lowercase().endsWith(".gif")) {
            // The full-screen player grows out of the clip and back (#326).
            Box(Modifier.padding(bottom = 4.dp).mediaSource(p.id, RoundedCornerShape(corner(16.dp))).clip(RoundedCornerShape(corner(16.dp)))) {
                androidx.compose.runtime.key(p.id) {
                    InlineVideo(vurl, height = height, onTap = a::openMedia, poster = url, page = p.url, silent = p.type == PostType.GIF)
                }
            }
            return
        }
    }
    NsfwBlur(blur, Modifier.padding(bottom = 4.dp), blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = blurLabel(p, s), shape = RoundedCornerShape(corner(16.dp))) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .mediaSource(p.id, RoundedCornerShape(corner(16.dp)))
                .clip(RoundedCornerShape(corner(16.dp)))
                .background(cs.surfaceContainerHighest)
                .clickable(onClickLabel = "Open media", onClick = a::openMedia),
        ) {
            if (url != null) FeedImage(url, Modifier.fillMaxSize(), standIn = p.previewMedUrl)
            if (p.type == PostType.VIDEO || p.type == PostType.GIF) PlayBadge(Modifier.align(Alignment.Center))
            ExternalVideoPill(p, Modifier.align(Alignment.TopEnd).padding(8.dp))
            if (p.type == PostType.GIF) MediaPill("GIF", Icons.Rounded.Gif, Modifier.align(Alignment.TopEnd).padding(8.dp))
            if (p.type == PostType.GALLERY) {
                MediaPill("${p.gallery.size}", Icons.Rounded.Collections, Modifier.align(Alignment.TopEnd).padding(8.dp))
            }
        }
    }
}

/** Small square thumbnail for the mini layout. */
@Composable
private fun Thumb(p: Post, a: PostActions, s: Settings, size: Dp) {
    val cs = MaterialTheme.colorScheme
    val url = cardImg(p, s) ?: p.gallery.firstOrNull()?.url ?: p.thumbnailUrl
    val blur = blurOf(p, s)
    val px = with(LocalDensity.current) { size.roundToPx() }
    Box(
        Modifier
            .size(size)
            .mediaSource(p.id.takeIf { !blur }, RoundedCornerShape(corner(14.dp)))
            .clip(RoundedCornerShape(corner(14.dp)))
            .background(cs.surfaceContainerHighest)
            // The thumbnail opens the media full screen, as tapping media does on the
            // other layouts (a link opens the link); the rest of the card opens the
            // post (#104). Blurred (NSFW/spoiler) ones keep opening the post, so a
            // tap never shows them uncovered.
            .then(if (blur) Modifier else Modifier.clickable(onClickLabel = "Open media", onClick = a::openMedia)),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null && !blur) {
            // Cover-cropped into a square: 2× leaves room for a 2:1 image.
            SubcomposeAsyncImage(
                model = rememberSizedRequest(url, px * 2),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Link, null, tint = cs.onSurfaceVariant) } },
            )
        } else {
            Icon(
                when {
                    blur -> Icons.Rounded.VisibilityOff
                    p.type == PostType.LINK -> Icons.Rounded.Link
                    else -> Icons.Rounded.Image
                },
                null,
                tint = cs.onSurfaceVariant,
            )
        }
        if (p.type == PostType.VIDEO) Icon(Icons.Rounded.PlayCircleFilled, null, Modifier.size(26.dp), tint = Color.White)
    }
}

@Composable
private fun Header(p: Post, a: PostActions, s: Settings) = ExactTaps {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Settings › Subreddit icons › Hidden (#343): no circle, the name starts the line.
        if (!s.subredditIconsHidden) {
            Box {
                LetterAvatar(
                    p.subreddit,
                    imageUrl = p.subredditIcon.takeIf { s.subredditIcons },
                    size = 28.dp,
                    container = cs.secondaryContainer,
                    content = cs.onSecondaryContainer,
                    fontSize = 13.sp,
                    // Pressed as the circle it is, not a square (#463).
                    modifier = Modifier.clip(CircleShape).clickable(onClickLabel = "open r/${p.subreddit}", onClick = a::openSubreddit),
                )
                if (s.postAvatars) PosterBadge(p, 13.dp, cs.surfaceContainerLow, Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        // Tapping the "u/author" part of the header opens their profile; the
        // rest opens the subreddit.
        val tint = userColor(p.author)
        val text = remember(p.id, cs, s.subredditPrefix, tint) {
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = cs.onSurface)) {
                    append(subredditName(p.subredditPrefixed.ifEmpty { p.subreddit }, s.subredditPrefix))
                }
                append("  ·  ")
                withLink(LinkAnnotation.Clickable("author") { a.openAuthor() }) { appendName(userName(p.author, s.subredditPrefix), tint) }
                append("  ·  ${timeAgo(p.createdUtc)}")
            }
        }
        Text(
            text,
            Modifier.weight(1f).clickable(onClick = a::openSubreddit),
            inlineContent = namePillContent(userName(p.author, s.subredditPrefix), tint, 13.sp, onClick = a::openAuthor),
            fontSize = 13.sp,
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (p.stickied) Icon(Icons.Rounded.PushPin, null, Modifier.size(16.dp), tint = cs.primary)
        if (p.over18) {
            Text(
                "NSFW",
                Modifier
                    .padding(start = 6.dp)
                    .background(cs.errorContainer, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onErrorContainer,
            )
        }
    }
}

/**
 * [from]'s flair opens its community's posts with that flair (#437): the community's search,
 * the flair as a tag in its field, newest first. Pressed, the pill squares like other buttons.
 */
@Composable
private fun Modifier.flairSearch(from: Post?, rest: Dp): Modifier {
    val text = from?.linkFlairText?.takeIf { '"' !in it } ?: return background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(rest))
    val nav = LocalNavigator.current
    val press = rememberPressShape(rest)
    return background(MaterialTheme.colorScheme.secondaryContainer, press.shape)
        .clip(press.shape)
        .clickable(press.source, ripple(), onClickLabel = "Posts with this flair") {
            from.linkFlair?.let { FlairLooks.byText[text] = it }
            nav.push(Route.Search(from.subreddit, "flair_name:\"$text\"", sort = "new"))
        }
}

@Composable
internal fun Flair(flair: UserFlair, from: Post? = null) {
    val cs = MaterialTheme.colorScheme
    val (text, emoji) = rememberFlairText(flair)
    Text(
        text,
        // A light tint, as on the selected filter chips: white flair emoji and text stay readable (#131).
        Modifier.flairSearch(from, 8.dp).padding(horizontal = 10.dp, vertical = 4.dp),
        fontSize = 12.sp,
        color = cs.onSecondaryContainer,
        inlineContent = emoji,
    )
}

/** A flair as text for a [Text], its emoji images drawn inline. */
@Composable
internal fun rememberFlairText(flair: UserFlair): Pair<AnnotatedString, Map<String, InlineTextContent>> = remember(flair) {
    val emoji = LinkedHashMap<String, InlineTextContent>()
    val text = buildAnnotatedString {
        flair.parts.forEachIndexed { i, p ->
            if (p.emojiUrl != null) {
                val id = "e$i"
                appendInlineContent(id, "□")
                // Big enough to make out (#193): Reddit's flair images are small.
                emoji[id] = InlineTextContent(Placeholder(16.sp, 16.sp, PlaceholderVerticalAlign.TextCenter)) {
                    AsyncImage(p.emojiUrl, null, Modifier.fillMaxSize())
                }
                // Some flairs have no space of their own after the image.
                if (flair.parts.getOrNull(i + 1)?.text?.startsWith(" ") == false) append(" ")
            } else {
                append(p.text.orEmpty())
            }
        }
    }
    text to emoji
}

/**
 * A gallery in a feed card: the Material 3 carousel (2+ images, Settings ›
 * Gallery carousel in feeds), else one image at a time. [height]: the card's
 * media height; the carousel keeps it between 220 and 340dp.
 */
@Composable
private fun FeedGallery(p: Post, s: Settings, modifier: Modifier = Modifier, height: Dp? = null, shape: Shape = RoundedCornerShape(corner(16.dp))) {
    // A spoiler / NSFW gallery covers each image, not the whole carousel, so it still swipes (#165).
    val cover = if (blurOf(p, s)) blurLabel(p, s) else null
    // A Reddit Home card has only the first picture so far; an unknown count takes the
    // carousel, as the full post most likely will.
    val images = p.gallery.ifEmpty { p.previewMedUrl?.let { listOf(GalleryImage(it, p.previewWidth, p.previewHeight)) }.orEmpty() }
    if (s.feedGalleryCarousel && (p.gallery.size > 1 || p.gallery.isEmpty())) {
        GalleryM3Carousel(images, modifier, title = p.title, height = (height ?: 300.dp).coerceIn(220.dp, 340.dp), cover = cover, standIn = p.previewMedUrl, revealKey = p.id)
    } else {
        GalleryCarousel(images, modifier, title = p.title, height = height, shape = shape, cover = cover, standIn = p.previewMedUrl, revealKey = p.id)
    }
}

/**
 * Shown as a gallery: one with images, or a Reddit Home card that knows only its first
 * picture so far. That one takes the gallery's layout at once, so the full post just
 * fills in the rest (it was a photo, then resized to the carousel).
 */
private fun isFeedGallery(p: Post) = p.type == PostType.GALLERY && (p.gallery.isNotEmpty() || p.previewMedUrl != null)

/** "Reminder tomorrow at 09:00" on a post you asked to be reminded about (cards and the post screen); tap to change or cancel. */
@Composable
fun ReminderLine(p: Post) {
    val pending by PostReminders.pending.collectAsStateWithLifecycle()
    val due = pending[p.id] ?: return
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.clip(CircleShape).clickable { PostReminders.manage(p) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Schedule, null, Modifier.size(14.dp), tint = cs.primary)
        Spacer(Modifier.width(6.dp))
        Text("Reminder ${PostReminders.whenLabel(context, due)}", fontSize = 12.sp, color = cs.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "Crossposted from r/x" (the media comes from the original post); a tap opens the original and its comments (#100). */
@Composable
private fun CrosspostLine(p: Post) {
    val from = p.crosspostFrom ?: return
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier
            .clip(CircleShape)
            .clickable(enabled = p.crosspostId != null, onClickLabel = "Open the original post") {
                nav.push(Route.Post(from, p.crosspostId!!))
            }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Repeat, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
        Spacer(Modifier.width(6.dp))
        Text("Crossposted from ${subredditName(from)}", fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * A poll's options, with results once Reddit shows them. Reddit's API can't
 * vote in polls: with the website sign-in, "Vote on Reddit" opens the post
 * signed in (the thread refreshes its results when you come back).
 */
@Composable
fun PollOptions(p: Post) {
    if (p.pollOptions.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val nav = LocalNavigator.current
    val total = p.pollVotes.sum()
    Column(Modifier.padding(top = 4.dp, bottom = 4.dp)) {
        p.pollOptions.forEachIndexed { i, opt ->
            val votes = p.pollVotes.getOrNull(i)
            val chosen = p.pollChoice == i
            val share = if (votes != null && total > 0) votes.toFloat() / total else 0f
            // A segmented list (#35): one block, round outside, tight between options.
            val n = p.pollOptions.size
            val big = 20.dp
            val small = 4.dp
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (i == n - 1) 8.dp else 2.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small,
                            bottomStart = if (i == n - 1) big else small, bottomEnd = if (i == n - 1) big else small,
                        ),
                    )
                    // On a light Calm card (itself surfaceContainerHigh) the lighter control tint,
                    // or the options vanish into the card (#502).
                    .background(calmControlColor()),
            ) {
                if (votes != null) {
                    Box(Modifier.matchParentSize().fillMaxWidth(share).background(if (chosen) cs.primaryContainer else cs.surfaceContainerHighest))
                }
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(opt, Modifier.weight(1f), fontWeight = if (chosen) FontWeight.Bold else null)
                    if (votes != null) Text("${(share * 100).roundToInt()}%", fontSize = 13.sp, color = cs.onSurfaceVariant)
                }
            }
        }
        val webSignIn = rememberWebSignIn()
        when {
            p.pollChoice != null -> Text("You voted · ${compactNumber(total)} votes", fontSize = 12.sp, color = cs.onSurfaceVariant)
            p.pollVotes.isNotEmpty() -> Text("${compactNumber(total)} votes", fontSize = 12.sp, color = cs.onSurfaceVariant)
            webSignIn -> TextButton(onClick = {
                app.post.pollVoteOpened = p.id
                nav.push(Route.RedditWeb("https://www.reddit.com${p.permalink}", "Vote in poll"))
            }) { Text("Vote on Reddit") }
            // Reddit's API can't vote in polls: its site can (#222).
            else -> TextButton(onClick = { nav.openInBrowser("https://www.reddit.com${p.permalink}") }) { Text("Vote on reddit.com") }
        }
    }
}

/** Default layout media: gallery carousel, aspect-correct preview, or link card. */
@Composable
private fun Media(p: Post, a: PostActions, s: Settings, radius: Dp = 16.dp) {
    val blur = blurOf(p, s)
    val shape = RoundedCornerShape(corner(radius))
    when (p.type) {
        PostType.GALLERY -> if (isFeedGallery(p)) {
            FeedGallery(p, s, Modifier.padding(bottom = 4.dp), shape = shape)
        } else {
            NsfwBlur(blur, blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = blurLabel(p, s), shape = shape) { MediaPreview(p, a, s, radius) }
        }
        PostType.IMAGE, PostType.GIF, PostType.VIDEO ->
            NsfwBlur(blur, blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = blurLabel(p, s), shape = shape) { MediaPreview(p, a, s, radius) }
        PostType.LINK -> LinkPreview(p, a)
        PostType.SELF -> {}
    }
}

@Composable
private fun MediaPreview(p: Post, a: PostActions, s: Settings, radius: Dp = 16.dp) {
    val cs = MaterialTheme.colorScheme
    // Mid-res when the data-saver setting is on, like the other layouts.
    val preview = if (s.midResThumbnails) p.previewMedUrl ?: p.previewUrl else p.previewUrl
    val url = preview ?: p.gallery.firstOrNull()?.url
    val w = p.previewWidth
    val h = p.previewHeight
    val aspect = if (w != null && h != null && h > 0) w.toFloat() / h else 16f / 9f
    // Inline autoplay for videos (when enabled and not NSFW-blurred), as in
    // the Cards and Calm layouts — Default only ever showed the poster.
    if (playsInline(p) && (!blurOf(p, s) || p.id in RevealedMedia.ids) && autoplayNow(s)) {
        val vurl = postVideoUrl(p)
        if (vurl.isNotEmpty() && !vurl.lowercase().endsWith(".gif")) {
            // The full-screen player grows out of the clip and back (#326).
            BoxWithConstraints(Modifier.padding(bottom = 4.dp).fillMaxWidth().mediaSource(p.id, RoundedCornerShape(corner(radius))).clip(RoundedCornerShape(corner(radius)))) {
                androidx.compose.runtime.key(p.id) {
                    InlineVideo(vurl, height = maxWidth / aspect.coerceIn(0.5f, 2.0f), onTap = a::openMedia, poster = url, page = p.url, silent = p.type == PostType.GIF)
                }
            }
            return
        }
    }
    Box(
        Modifier
            .padding(bottom = 4.dp)
            .fillMaxWidth()
            .aspectRatio(aspect.coerceIn(0.5f, 2.0f))
            .mediaSource(p.id, RoundedCornerShape(corner(radius)))
            .clip(RoundedCornerShape(corner(radius)))
            .background(cs.surfaceContainerHighest)
            .clickable(onClickLabel = "Open media", onClick = a::openMedia),
    ) {
        if (url != null) FeedImage(url, Modifier.fillMaxSize(), brokenIcon = true, standIn = p.previewMedUrl)
        if (p.type == PostType.VIDEO) PlayBadge(Modifier.align(Alignment.Center))
        ExternalVideoPill(p, Modifier.align(Alignment.TopEnd).padding(8.dp))
        if (p.type == PostType.GALLERY) {
            MediaPill("${p.gallery.size}", Icons.Rounded.Collections, Modifier.align(Alignment.TopEnd).padding(8.dp))
        }
        if (p.type == PostType.GIF) MediaPill("GIF", null, Modifier.align(Alignment.TopStart).padding(8.dp))
    }
}

/**
 * The post's flair. A Reddit Home card gets it with the full post a moment later: it fades
 * in then. One there from the start just shows (no animation, no effect per card).
 */
@Composable
private fun ArrivingFlair(p: Post, s: Settings, content: @Composable (UserFlair) -> Unit) {
    // Settings › Post flair off (#359): none on the cards.
    if (!s.postFlairs) return
    val flair = p.linkFlair
    val startedWithout = remember { flair == null }
    val alpha = remember { Animatable(if (startedWithout) 0f else 1f) }
    if (startedWithout) LaunchedEffect(flair != null) { if (flair != null) alpha.animateTo(1f, tween(250)) }
    if (flair != null) Column(Modifier.graphicsLayer { this.alpha = alpha.value }) { content(flair) }
}

/** A cover-cropped feed image decoded at screen width (the prefetcher uses the same request). */
@Composable
private fun FeedImage(url: String, modifier: Modifier, brokenIcon: Boolean = false, standIn: String? = null) {
    val cs = MaterialTheme.colorScheme
    val request = rememberSizedRequest(url, feedDecodeWidth(), standIn)
    if (brokenIcon) {
        // AsyncImage, not SubcomposeAsyncImage: subcomposition is slow in a scrolling list.
        var failed by remember(url) { mutableStateOf(false) }
        Box(modifier, contentAlignment = Alignment.Center) {
            AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(), onError = { failed = true })
            if (failed) Icon(Icons.Outlined.BrokenImage, null, tint = cs.onSurfaceVariant)
        }
    } else {
        AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
    }
}

@Composable
private fun LinkPreview(p: Post, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    val inApp = remember(p.url) { redditLinkLabel(p) }
    Row(
        Modifier
            .padding(bottom = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner(16.dp)))
            .background(cs.surfaceContainerHighest)
            .clickable(onClickLabel = "Open media", onClick = a::openMedia),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (p.thumbnailUrl != null) {
            val px = with(LocalDensity.current) { 72.dp.roundToPx() }
            AsyncImage(
                model = rememberSizedRequest(p.thumbnailUrl, px * 2),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(topStart = corner(16.dp), bottomStart = corner(16.dp))),
            )
        } else {
            Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Link, null, tint = cs.onSurfaceVariant)
            }
        }
        Text(
            inApp ?: p.domain,
            Modifier.weight(1f).padding(horizontal = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            color = cs.onSurfaceVariant,
        )
        if (inApp == null) Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.padding(end = 12.dp).size(18.dp), tint = cs.onSurfaceVariant)
    }
}

@Composable
private fun ActionsRow(p: Post, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    // Live values from the shared overrides store (kept in sync with the detail).
    val ov by rememberOverride(p)
    val likes = if (ov != null) ov!!.likes else p.likes
    val score = ov?.score ?: p.score
    val saved = ov?.saved ?: p.saved
    val numComments = ov?.numComments ?: p.numComments
    Row(verticalAlignment = Alignment.CenterVertically) {
        VotePill(score, likes, onUp = { a.vote(1) }, onDown = { a.vote(-1) })
        Spacer(Modifier.width(8.dp))
        CountChip(Icons.Outlined.Chat, compactNumber(numComments), onClick = a::openDetail, description = "Comments")
        Spacer(Modifier.weight(1f))
        ReadToggle(p, a)
        IconButton(onClick = a::toggleSave) {
            Icon(
                if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                if (saved) "Unsave" else "Save",
                tint = if (saved) cs.primary else cs.onSurfaceVariant,
            )
        }
        IconButton(onClick = a::more) { Icon(Icons.Rounded.MoreVert, "More", tint = cs.onSurfaceVariant) }
    }
}

/** Mini cards with the thumbnail on the left (#389): [ActionsRow] in smaller buttons. */
@Composable
private fun SlimActionsRow(p: Post, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    val live = rememberCalmLive(p)
    val seen by rememberSeen(p.id)
    Row(Modifier.padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        VotePill(live.score, live.likes, onUp = { a.vote(1) }, onDown = { a.vote(-1) }, slim = true)
        Spacer(Modifier.width(6.dp))
        CountChip(Icons.Outlined.Chat, compactNumber(live.numComments), onClick = a::openDetail, slim = true, description = "Comments")
        Spacer(Modifier.weight(1f))
        CalmGhost(
            if (seen) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
            if (seen) "Mark as unread" else "Mark as read",
            if (seen) cs.primary else cs.onSurfaceVariant,
            { a.toggleRead(seen) },
            size = 34.dp, iconSize = 18.dp,
        )
        CalmGhost(
            if (live.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            if (live.saved) "Unsave" else "Save",
            if (live.saved) cs.primary else cs.onSurfaceVariant,
            a::toggleSave,
            size = 34.dp, iconSize = 18.dp,
        )
        CalmGhost(Icons.Rounded.MoreVert, "More", cs.onSurfaceVariant, a::more, size = 34.dp, iconSize = 18.dp)
    }
}

/**
 * "Read" toggle shown on every post card (left of Save). Marks the post as
 * read/unread in local history; read posts get a filled, accent check.
 */
@Composable
private fun ReadToggle(p: Post, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    val seen by rememberSeen(p.id)
    IconButton(onClick = { a.toggleRead(seen) }) {
        Icon(
            if (seen) Icons.Rounded.CheckCircle else Icons.Rounded.CheckCircleOutline,
            if (seen) "Mark as unread" else "Mark as read",
            tint = if (seen) cs.primary else cs.onSurfaceVariant,
        )
    }
}

/** Bloom "split" votes: a soft pill holding up / count / down. */
@Composable
fun VotePill(score: Int, likes: Boolean?, onUp: () -> Unit, onDown: () -> Unit, modifier: Modifier = Modifier, slim: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val up = likes == true
    val down = likes == false
    val countColor = if (up) votes.up else if (down) votes.down else cs.onSurfaceVariant
    // Either arrow pressed squares the pill off a little (M3 Expressive's press morph, #361).
    // Each arrow has its own press, though: a shared one rippled both (#443).
    val upPress = remember { MutableInteractionSource() }
    val downPress = remember { MutableInteractionSource() }
    val pressed = pressShown(upPress) || pressShown(downPress)
    val corner by animateDpAsState(if (pressed) 20.dp * PRESSED_CORNER else 20.dp, MaterialTheme.motionScheme.fastSpatialSpec())
    Row(
        modifier.background(cs.surfaceContainerHigh, RoundedCornerShape(corner)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniButton(Icons.Rounded.ArrowUpward, if (up) votes.up else cs.onSurfaceVariant, "Upvote", onUp, on = up, interaction = upPress, slim = slim)
        Text(compactNumber(score), fontWeight = FontWeight.Bold, color = countColor, fontSize = if (slim) 13.sp else TextUnit.Unspecified)
        MiniButton(Icons.Rounded.ArrowDownward, if (down) votes.down else cs.onSurfaceVariant, "Downvote", onDown, on = down, interaction = downPress, slim = slim, up = false)
    }
}

/**
 * A vote arrow stretches toward its direction when the vote is cast, as if pushed, then
 * springs back (#515): the answer to your tap, not decoration. Drawn only (graphicsLayer):
 * nothing is measured or recomposed while it plays. Not on first show or when undone.
 */
@Composable
internal fun Modifier.voteStretch(on: Boolean, up: Boolean): Modifier {
    val stretch = remember { Animatable(0f) }
    val was = remember { booleanArrayOf(on) }
    LaunchedEffect(on) {
        val cast = on && !was[0]
        was[0] = on
        if (!cast) return@LaunchedEffect
        stretch.animateTo(1f, tween(70))
        stretch.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 600f))
    }
    return graphicsLayer {
        val k = stretch.value
        scaleY = 1f + 0.3f * k
        scaleX = 1f - 0.1f * k
        // The arrow's tail stays put; its point goes up (or down).
        transformOrigin = TransformOrigin(0.5f, if (up) 1f else 0f)
    }
}

@Composable
private fun MiniButton(icon: ImageVector, tint: Color, label: String, onClick: () -> Unit, on: Boolean = false, interaction: MutableInteractionSource, slim: Boolean = false, up: Boolean = true) {
    // Flutter's VisualDensity.compact IconButton: a 40dp target, 20dp icon.
    // A toggle for screen readers ("Upvote, on").
    Box(
        Modifier
            .size(if (slim) 32.dp else 40.dp)
            .clip(CircleShape)
            .toggleable(value = on, interactionSource = interaction, indication = ripple(), role = Role.Switch) { onClick() },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, Modifier.size(if (slim) 17.dp else 20.dp).voteStretch(on, up), tint = tint) }
}

@Composable
private fun CountChip(icon: ImageVector, label: String, onClick: () -> Unit, slim: Boolean = false, description: String? = null) {
    val cs = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    Row(
        Modifier
            .clip(pressMorphShape(press, 20.dp))
            .background(cs.surfaceContainerHighest)
            .clickable(interactionSource = press, indication = ripple(), onClick = onClick)
            .padding(horizontal = if (slim) 10.dp else 12.dp, vertical = if (slim) 7.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (slim) 5.dp else 6.dp),
    ) {
        // (TalkBack read the number alone.)
        Icon(icon, description, Modifier.size(if (slim) 16.dp else 18.dp), tint = cs.onSurfaceVariant)
        Text(label, color = cs.onSurfaceVariant, fontSize = if (slim) 13.sp else TextUnit.Unspecified)
    }
}

@Composable
private fun PlayBadge(modifier: Modifier = Modifier) {
    Box(
        modifier.background(Color.Black.copy(alpha = 0.54f), CircleShape).padding(14.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.PlayArrow, "Play", Modifier.size(36.dp), tint = Color.White) }
}

/** "YouTube ↗" on a video that opens outside Ilay, so the tap's result isn't a surprise. */
@Composable
private fun ExternalVideoPill(p: Post, modifier: Modifier) {
    if (p.type != PostType.VIDEO || !isExternalVideo(p)) return
    MediaPill(externalVideoSource(p), Icons.AutoMirrored.Rounded.OpenInNew, modifier)
}

@Composable
private fun MediaPill(label: String, icon: ImageVector?, modifier: Modifier = Modifier) {
    Row(
        modifier
            .background(Color.Black.copy(alpha = 0.54f), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, Modifier.size(14.dp), tint = Color.White)
            Spacer(Modifier.width(4.dp))
        }
        Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------------------
// Calm layout
// ---------------------------------------------------------------------------

/** Outer corner of a Calm card; a Calm cards post's segments meet at [CalmInner]. */
private val CalmOuter = 28.dp
private val CalmInner = 6.dp
/** Gap between a Calm cards post's connected segments. */
private val CalmGap = 3.dp
/** Calm media and link cards: evenly rounded (the one tighter corner read as a mistake, #33). */
private val CalmMediaRadius = 24.dp

/**
 * Calm's surfaces. In light mode surfaceContainerLow is almost the page colour,
 * so cards were lost in one off-white sheet: cards use a clearly tinted
 * container. Dark mode already contrasts.
 */
@Composable
internal fun calmCardColor(): Color {
    val cs = MaterialTheme.colorScheme
    return if (cs.surface.luminance() > 0.5f) cs.surfaceContainerHigh else cs.surfaceContainerLow
}

/** True inside a Calm card: its controls go a lighter tint (light mode) to stand out from the card. */
internal val LocalCalmOnCard = staticCompositionLocalOf { false }

@Composable
internal fun calmControlColor(): Color {
    val cs = MaterialTheme.colorScheme
    val light = cs.surface.luminance() > 0.5f
    return if (light && LocalCalmOnCard.current) cs.surfaceContainerLow else cs.surfaceContainerHigh
}

/**
 * The feed's Calm button groups: a solid secondary tone (deepened a touch in
 * light mode, where secondaryContainer is close to the card).
 */
@Composable
private fun calmButtonColor(): Color {
    val cs = MaterialTheme.colorScheme
    return if (cs.surface.luminance() > 0.5f) cs.primary.copy(alpha = 0.10f).compositeOver(cs.secondaryContainer) else cs.secondaryContainer
}

/** Live vote / save / comment state of a post (optimistic overrides first). */
private class CalmLive(val likes: Boolean?, val score: Int, val saved: Boolean, val numComments: Int)

@Composable
private fun rememberCalmLive(p: Post): CalmLive {
    val ov by rememberOverride(p)
    val o = ov
    return CalmLive(
        likes = if (o != null) o.likes else p.likes,
        score = o?.score ?: p.score,
        saved = o?.saved ?: p.saved,
        numComments = o?.numComments ?: p.numComments,
    )
}

/**
 * "Calm" — one card per post (Calm cards' corners and padding): a
 * rounded-square avatar header, a bold title, a flair pill, media at its full
 * aspect ratio (not cropped) and a connected [↑ score][↓][comments] group.
 * Mark-read lives in the ⋮ sheet.
 */
@Composable
private fun CalmCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    val live = rememberCalmLive(p)
    CompositionLocalProvider(LocalCalmOnCard provides true) {
        BloomCard(dim, onClick = a::openDetail, onLongClick = a::tune, shape = RoundedCornerShape(corner(CalmOuter)), color = calmCardColor(), glow = glow) {
            Column(Modifier.padding(start = 16.dp, top = 14.dp, end = 10.dp, bottom = 10.dp)) {
                Column(Modifier.padding(end = 6.dp)) { CalmBody(p, a, s, RoundedCornerShape(corner(CalmMediaRadius))) }
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    CalmActionGroup(live, a, withComments = true)
                    Spacer(Modifier.weight(1f))
                    CalmShareSave(live, a)
                }
            }
        }
    }
}

/**
 * "Calm cards" — each post its own connected group: the content, the media
 * (edge to edge) and the actions as separate segments, 3dp apart.
 */
@Composable
private fun CalmCardsCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    val live = rememberCalmLive(p)
    val color = calmCardColor()
    val hasMedia = p.type != PostType.SELF
    CompositionLocalProvider(LocalCalmOnCard provides true) {
        Column(Modifier.padding(horizontal = 2.dp).then(dim), verticalArrangement = Arrangement.spacedBy(CalmGap)) {
            BloomCard(
                onClick = a::openDetail,
                onLongClick = a::tune,
                shape = RoundedCornerShape(topStart = corner(CalmOuter), topEnd = corner(CalmOuter), bottomStart = corner(CalmInner), bottomEnd = corner(CalmInner)),
                color = color,
                glow = glow, // the top segment's: the corner it glows from
            ) {
                Column(Modifier.padding(start = 16.dp, top = 14.dp, end = 10.dp, bottom = 14.dp)) {
                    Column(Modifier.padding(end = 6.dp)) { CalmBody(p, a, s, mediaShape = null) }
                }
            }
            if (hasMedia) CalmMedia(p, a, s, RoundedCornerShape(corner(CalmInner)), topPad = 0.dp)
            BloomCard(
                onClick = a::openDetail,
                onLongClick = a::tune,
                shape = RoundedCornerShape(topStart = corner(CalmInner), topEnd = corner(CalmInner), bottomStart = corner(CalmOuter), bottomEnd = corner(CalmOuter)),
                color = color,
            ) {
                Row(Modifier.padding(start = 10.dp, top = 8.dp, end = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CalmActionGroup(live, a, withComments = false)
                    Spacer(Modifier.width(8.dp))
                    CalmButtonGroup(listOf(CalmButton(Icons.Outlined.Chat, compactNumber(live.numComments), null, null, a::openDetail)))
                    Spacer(Modifier.weight(1f))
                    CalmShareSave(live, a)
                }
            }
        }
    }
}

/** A spoiler post's text in a feed (#204): covered, as reddit.com's; a tap shows it. */
@Composable
private fun SpoilerOr(p: Post, content: @Composable () -> Unit) {
    if (!p.spoiler) return content()
    var shown by rememberSaveable(p.id) { mutableStateOf(false) }
    if (shown) content() else SpoilerTextCover(Modifier.padding(top = 6.dp, end = 6.dp)) { shown = true }
}

/** Where a spoiler's text would be (#204): "Spoiler · tap to view", in its own rounded box. */
@Composable
internal fun SpoilerTextCover(modifier: Modifier = Modifier, onReveal: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(corner(16.dp)))
            .background(cs.surfaceContainerHighest)
            .clickable(onClickLabel = "Show spoiler", onClick = onReveal)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.VisibilityOff, null, Modifier.size(18.dp), tint = cs.onSurfaceVariant)
        Spacer(Modifier.width(8.dp))
        Text("Spoiler · tap to view", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
    }
}

/** How many lines of a post's text a card shows: Settings' choice (#186), else the layout's [own]. */
private fun Settings.textLines(own: Int) = if (postTextLines > 0) postTextLines else own

/** Header, title, flair, crosspost, media (when [mediaShape] is set), poll and selftext. */
@Composable
private fun CalmBody(p: Post, a: PostActions, s: Settings, mediaShape: androidx.compose.ui.graphics.Shape?) {
    val cs = MaterialTheme.colorScheme
    CalmHeader(p, a, s)
    ScaledText(TextKind.TITLE) { Text(
        p.title,
        Modifier.padding(top = 10.dp).readDim(),
        fontSize = 18.sp,
        fontWeight = postTitleWeight(s.postTitleWeight, FontWeight.SemiBold),
        lineHeight = 1.3.em,
        letterSpacing = (-0.1).sp,
        color = cs.onSurface,
    ) }
    ArrivingFlair(p, s) { CalmFlair(it, Modifier.padding(top = 8.dp), from = p) }
    CrosspostLine(p)
    ReminderLine(p)
    if (mediaShape != null) CalmMedia(p, a, s, mediaShape)
    if (p.pollOptions.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        PollOptions(p)
    }
    if (p.snippet.isNotEmpty()) SpoilerOr(p) {
        ScaledText(TextKind.POST_TEXT) { Text(
            rememberSnippet(p),
            Modifier.padding(top = 6.dp).readDim(),
            maxLines = s.textLines(2),
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp,
            color = cs.onSurfaceVariant,
        ) }
    }
}

/** [↑ score][↓] (+ [comments] when [withComments]) as one connected button group. */
@Composable
private fun CalmActionGroup(live: CalmLive, a: PostActions, withComments: Boolean) {
    val votes = LocalVoteColors.current
    val up = live.likes == true
    val down = live.likes == false
    val buttons = buildList {
        add(CalmButton(Icons.Rounded.ArrowUpward, compactNumber(live.score), "Upvote", if (up) votes.up else null, { a.vote(1) }, labelTint = if (down) votes.down else null, vote = 1))
        add(CalmButton(Icons.Rounded.ArrowDownward, null, "Downvote", if (down) votes.down else null, { a.vote(-1) }, vote = -1))
        if (withComments) add(CalmButton(Icons.Outlined.Chat, compactNumber(live.numComments), null, null, a::openDetail))
    }
    CalmButtonGroup(buttons)
}

@Composable
private fun CalmShareSave(live: CalmLive, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    if (canShareAsMedia(a.post)) {
        CalmGhost(
            if (a.post.type == PostType.VIDEO || a.post.type == PostType.GIF) Icons.Outlined.Movie else Icons.Outlined.Image,
            "Share as media",
            cs.onSurfaceVariant,
            a::shareMedia,
            size = 40.dp,
        )
    }
    CalmGhost(Icons.Rounded.Share, "Share", cs.onSurfaceVariant, a::share, size = 40.dp)
    CalmGhost(
        if (live.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        if (live.saved) "Unsave" else "Save",
        if (live.saved) cs.primary else cs.onSurfaceVariant,
        a::toggleSave,
        size = 40.dp,
    )
}

private class CalmButton(
    val icon: ImageVector,
    val label: String?,
    val clickLabel: String?,
    /** A vote colour: fills the button, as the vote swipe does (#93). */
    val tint: Color?,
    val onClick: () -> Unit,
    val labelTint: Color? = null,
    /** 1 / -1: a vote arrow, which stretches when cast (#515). */
    val vote: Int = 0,
)

/** M3 Expressive connected button group: 40dp, outer corners round, inner 6dp, 3dp apart. */
@Composable
private fun CalmButtonGroup(buttons: List<CalmButton>) {
    val cs = MaterialTheme.colorScheme
    val base = calmButtonColor()
    val height = 40.dp
    val r = height / 2
    Row(horizontalArrangement = Arrangement.spacedBy(CalmGap)) {
        buttons.forEachIndexed { i, b ->
            val interaction = remember { MutableInteractionSource() }
            val shape = calmSegmentShape(if (i == 0) r else CalmInner, if (i == buttons.lastIndex) r else CalmInner, r, b.tint != null, interaction)
            val bg by animateColorAsState(b.tint ?: base, MaterialTheme.motionScheme.fastEffectsSpec())
            val fg by animateColorAsState(b.tint?.let(::onVoteColor) ?: cs.onSecondaryContainer, MaterialTheme.motionScheme.fastEffectsSpec())
            Row(
                Modifier
                    .height(height)
                    .clip(shape)
                    .background(bg)
                    .clickable(interactionSource = interaction, indication = ripple(), onClickLabel = b.clickLabel, onClick = b.onClick)
                    .padding(start = if (i == 0) 14.dp else 12.dp, end = if (i == buttons.lastIndex) 14.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(b.icon, null, Modifier.size(19.dp).then(if (b.vote != 0) Modifier.voteStretch(b.tint != null, b.vote > 0) else Modifier), tint = fg)
                if (b.label != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(b.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = b.labelTint ?: fg)
                }
            }
        }
    }
}

/**
 * The poster's profile picture on the community's icon, by the username line (#270).
 * Asked for in one request with the other cards on screen; nothing until it's in, or
 * when they have none. A ring in the card's colour sets it off the icon, and fills it: a
 * custom avatar's transparent background let the community's icon show through (#316).
 */
@Composable
internal fun PosterBadge(p: Post, size: androidx.compose.ui.unit.Dp, ring: Color, modifier: Modifier) {
    LaunchedEffect(p.authorFullname, p.authorIcon) { app.authorAvatars.wantPoster(p) }
    val icons by app.authorAvatars.icons.collectAsState()
    val url = icons[p.author.lowercase()] ?: return
    AsyncImage(
        url,
        null,
        modifier
            .size(size)
            .background(ring, CircleShape)
            .border(1.5.dp, ring, CircleShape)
            .padding(1.5.dp)
            .clip(CircleShape),
        contentScale = ContentScale.Crop,
    )
}

@Composable
private fun CalmHeader(p: Post, a: PostActions, s: Settings) {
    val cs = MaterialTheme.colorScheme
    // The subreddit is already the line above: drop a trailing " · r/sub" from the reason.
    val reason = p.feedReason?.removeSuffix(" · r/${p.subreddit}")?.removeSuffix(" · ${p.subredditPrefixed}")
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Expressive: a circle avatar (#169) in one of three tonal pairs while its
        // picture loads, picked per subreddit so a sub keeps its colour.
        val (bg, fg) = when (Math.floorMod(p.subreddit.lowercase().hashCode(), 3)) {
            0 -> cs.primaryContainer to cs.onPrimaryContainer
            1 -> cs.secondaryContainer to cs.onSecondaryContainer
            else -> cs.tertiaryContainer to cs.onTertiaryContainer
        }
        // Settings › Subreddit icons › Hidden (#343): no circle, the name starts the line.
        if (!s.subredditIconsHidden) {
            Box {
                LetterAvatar(
                    p.subreddit,
                    imageUrl = p.subredditIcon.takeIf { s.subredditIcons },
                    size = 36.dp,
                    container = bg,
                    content = fg,
                    // Pressed as the circle it is, not a square (#463).
                    modifier = Modifier.clip(CircleShape).clickable(onClickLabel = "open r/${p.subreddit}", onClick = a::openSubreddit),
                )
                if (s.postAvatars) {
                    val ring = if (LocalCalmOnCard.current) calmCardColor() else cs.surface
                    PosterBadge(p, 16.dp, ring, Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp))
                }
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                subredditName(p.subredditPrefixed.ifEmpty { p.subreddit }, s.subredditPrefix),
                // A pill around the name while pressed, not a rectangle (#463).
                Modifier.offset(x = (-4).dp).clip(CircleShape).clickable(onClick = a::openSubreddit).padding(horizontal = 4.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (reason != null) {
                // For You: why it's here, in place of the author, then the
                // post's age (kept visible when the reason is long). Tap → the
                // "why you're seeing this" / tune sheet.
                Row(Modifier.clickable(onClick = a::tune), verticalAlignment = Alignment.CenterVertically) {
                    Icon(reasonIcon(reason), null, Modifier.size(13.dp), tint = cs.primary)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        reason.removePrefix("🔥 "),
                        Modifier.weight(1f, fill = false),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        " · ${timeAgo(p.createdUtc)}",
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        nameThen(userName(p.author), " · ${timeAgo(p.createdUtc)}", userColor(p.author)),
                        // A pill too, with the press drawn (#463): it showed none.
                        Modifier.offset(x = (-4).dp).clip(CircleShape)
                            .clickable(remember { MutableInteractionSource() }, ripple(), onClick = a::openAuthor)
                            .padding(horizontal = 4.dp),
                        inlineContent = namePillContent(userName(p.author), userColor(p.author), 12.sp),
                        fontSize = 12.sp,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // The poster's flair in this community (#415); it gives way to the name.
                    // 6dp from the time: the pill's 4dp padding, drawn 4dp left, already leaves 8 (#475).
                    p.authorFlair?.takeIf { s.userFlairsPosts }?.let {
                        com.bennybar.luli_for_reddit.feature.post.FlairChip(it, Modifier.weight(1f, fill = false).offset(x = (-2).dp))
                    }
                }
            }
        }
        if (p.stickied) Icon(Icons.Rounded.PushPin, null, Modifier.size(16.dp), tint = cs.primary)
        if (p.over18) {
            Text(
                "NSFW",
                Modifier
                    .padding(start = 6.dp)
                    .background(cs.errorContainer, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onErrorContainer,
            )
        }
        Box(
            Modifier.size(36.dp).clip(CircleShape).clickable(onClick = a::more),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.MoreVert, "More", Modifier.size(20.dp), tint = cs.onSurfaceVariant) }
    }
}

/**
 * Calm media in [shape]: a 16:10 cover crop — or, when [full], the preview's
 * own aspect ratio (as Default; clamped 1:2 … 2:1) — galleries, inline video,
 * or a link block.
 */
@Composable
private fun CalmMedia(p: Post, a: PostActions, s: Settings, shape: androidx.compose.ui.graphics.Shape, topPad: Dp = 10.dp) {
    val cs = MaterialTheme.colorScheme
    if (p.type == PostType.SELF) return
    val blur = blurOf(p, s)
    val top = Modifier.padding(top = topPad)
    if (p.type == PostType.LINK) {
        val img = cardImg(p, s) ?: p.thumbnailUrl
        val inApp = remember(p.url) { redditLinkLabel(p) }
        Column(top.fillMaxWidth().clip(shape).background(calmControlColor()).clickable(onClickLabel = "Open media", onClick = a::openMedia)) {
            if (img != null) {
                NsfwBlur(blur, blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = blurLabel(p, s), shape = RectangleShape) {
                    Box(Modifier.fillMaxWidth().aspectRatio(2f).background(cs.surfaceContainerHighest)) {
                        FeedImage(img, Modifier.fillMaxSize(), standIn = p.previewMedUrl)
                    }
                }
            }
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Link, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(inApp ?: p.domain, Modifier.weight(1f), fontSize = 12.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (inApp == null) Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(14.dp), tint = cs.onSurfaceVariant)
            }
        }
        return
    }
    BoxWithConstraints(top.fillMaxWidth()) {
        // The media's own shape, like the Default layout (galleries often have
        // no preview size: use the first image's).
        val first = p.gallery.firstOrNull()
        val w = p.previewWidth ?: first?.width
        val h = p.previewHeight ?: first?.height
        val aspect = if (w != null && h != null && h > 0) (w.toFloat() / h).coerceIn(0.5f, 2f) else 16f / 10f
        val height = maxWidth / aspect
        if (isFeedGallery(p)) {
            FeedGallery(p, s, height = height, shape = shape)
            return@BoxWithConstraints
        }
        val url = feedImageUrl(p, s)
        // Inline autoplay for videos (when enabled and not NSFW-blurred, or once revealed, #418).
        if (playsInline(p) && (!blur || p.id in RevealedMedia.ids) && autoplayNow(s)) {
            val vurl = postVideoUrl(p)
            if (vurl.isNotEmpty() && !vurl.lowercase().endsWith(".gif")) {
                // The full-screen player grows out of the clip and back (#326).
                Box(Modifier.mediaSource(p.id, shape).clip(shape)) {
                    androidx.compose.runtime.key(p.id) {
                        InlineVideo(vurl, height = height, onTap = a::openMedia, poster = url, page = p.url, silent = p.type == PostType.GIF)
                    }
                }
                return@BoxWithConstraints
            }
        }
        NsfwBlur(blur, blurredImageUrl = p.blurredPreviewUrl, revealKey = p.id, label = blurLabel(p, s), shape = shape) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(height)
                    .mediaSource(p.id, shape)
                    .clip(shape)
                    .background(cs.surfaceContainerHighest)
                    .clickable(onClickLabel = "Open media", onClick = a::openMedia),
            ) {
                if (url != null) FeedImage(url, Modifier.fillMaxSize(), brokenIcon = true, standIn = p.previewMedUrl)
                if (p.type == PostType.VIDEO || p.type == PostType.GIF) PlayBadge(Modifier.align(Alignment.Center))
                ExternalVideoPill(p, Modifier.align(Alignment.TopEnd).padding(8.dp))
                if (p.type == PostType.GIF) MediaPill("GIF", Icons.Rounded.Gif, Modifier.align(Alignment.TopEnd).padding(8.dp))
                if (p.type == PostType.GALLERY) {
                    MediaPill("${p.gallery.size}", Icons.Rounded.Collections, Modifier.align(Alignment.TopEnd).padding(8.dp))
                }
            }
        }
    }
}

/** A small icon matching common flair words, for a flair with no images. */
internal fun flairIcon(text: String): ImageVector {
    val t = text.lowercase()
    return when {
        "discuss" in t -> Icons.Outlined.Forum
        "question" in t || "help" in t -> Icons.AutoMirrored.Rounded.HelpOutline
        "news" in t -> Icons.Outlined.Newspaper
        "meme" in t || "humor" in t || "funny" in t -> Icons.Outlined.SentimentVerySatisfied // one smiling face (#426)
        t == "oc" || "image" in t || "photo" in t || "art" in t -> Icons.Outlined.Image
        "video" in t -> Icons.Outlined.PlayCircle
        else -> Icons.Outlined.Sell
    }
}

/** Calm flair pill: 26dp, lightly tinted (#131), the flair's own images, or a matching icon when it has none. */
@Composable
fun CalmFlair(flair: UserFlair, modifier: Modifier = Modifier, from: Post? = null) {
    val cs = MaterialTheme.colorScheme
    val (text, emoji) = rememberFlairText(flair)
    Row(
        modifier
            .height(26.dp)
            .flairSearch(from, 13.dp)
            .padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emoji.isEmpty()) {
            Icon(flairIcon(flair.text), null, Modifier.size(14.dp), tint = cs.primary)
            Spacer(Modifier.width(5.dp))
        }
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = cs.onSecondaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis, inlineContent = emoji)
    }
}

/**
 * Calm's connected vote group: [↑ score][↓] segments (outer corners
 * [height]/2, inner 6, 2dp gap); the active segment takes the vote colour.
 * No pop on the arrow: the segment's fill is the feedback (#117).
 */
@Composable
fun CalmVoteGroup(
    score: Int,
    likes: Boolean?,
    onUp: () -> Unit,
    onDown: () -> Unit,
    height: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    hPad: Dp = 11.dp,
) {
    val votes = LocalVoteColors.current
    val up = likes == true
    val down = likes == false
    val r = height / 2
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        CalmSegment(
            r,
            6.dp,
            if (up) votes.up else null,
            height,
            hPad,
            "Upvote",
            onUp,
        ) { fg ->
            Icon(Icons.Rounded.ArrowUpward, null, Modifier.size(iconSize).voteStretch(up, true), tint = fg)
            Spacer(Modifier.width(4.dp))
            Text(compactNumber(score), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (down) votes.down else fg)
        }
        CalmSegment(
            6.dp,
            r,
            if (down) votes.down else null,
            height,
            hPad,
            "Downvote",
            onDown,
        ) { fg -> Icon(Icons.Rounded.ArrowDownward, null, Modifier.size(iconSize).voteStretch(down, false), tint = fg) }
    }
}

/** A solo Calm pill (icon + label), e.g. the comment count. */
@Composable
fun CalmPill(icon: ImageVector, label: String, onClick: (() -> Unit)?, height: Dp = 36.dp, iconSize: Dp = 17.dp, hPad: Dp = 11.dp) {
    CalmSegment(height / 2, height / 2, null, height, hPad, null, onClick) { fg ->
        Icon(icon, null, Modifier.size(iconSize), tint = fg)
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = fg)
    }
}

/**
 * A count joined to a button after it, as the vote group (#402): the post page's comment
 * count and the comments' sort. Only the button takes taps.
 */
@Composable
fun CalmCountGroup(
    icon: ImageVector,
    label: String,
    buttonIcon: ImageVector,
    buttonLabel: String,
    onButton: () -> Unit,
    height: Dp = 36.dp,
    iconSize: Dp = 17.dp,
    hPad: Dp = 11.dp,
) {
    val r = height / 2
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        CalmSegment(r, 6.dp, null, height, hPad, null, null) { fg ->
            Icon(icon, null, Modifier.size(iconSize), tint = fg)
            Spacer(Modifier.width(4.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = fg)
        }
        CalmSegment(6.dp, r, null, height, hPad, null, onButton) { fg -> Icon(buttonIcon, buttonLabel, Modifier.size(iconSize), tint = fg) }
    }
}

/** One tonal segment, [start] / [end] its corners; [tint] (a vote colour) fills it, as the vote swipe does (#93). */
@Composable
private fun CalmSegment(
    start: Dp,
    end: Dp,
    tint: Color?,
    height: Dp,
    hPad: Dp,
    label: String?,
    onClick: (() -> Unit)?,
    content: @Composable (Color) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val base = calmControlColor()
    val interaction = remember { MutableInteractionSource() }
    val shape = calmSegmentShape(start, end, height / 2, tint != null, interaction)
    val bg by animateColorAsState(tint ?: base, MaterialTheme.motionScheme.fastEffectsSpec())
    val fg by animateColorAsState(tint?.let(::onVoteColor) ?: cs.onSurface, MaterialTheme.motionScheme.fastEffectsSpec())
    Row(
        Modifier
            .height(height)
            .clip(shape)
            .background(bg)
            // The vote segments (they have a [label]) are toggles for screen
            // readers, tinted = on; other segments (comments) are plain buttons.
            .then(
                when {
                    onClick == null -> Modifier
                    label != null -> Modifier
                        .toggleable(value = tint != null, interactionSource = interaction, indication = ripple(), role = Role.Switch) { onClick() }
                        .semantics { contentDescription = label }
                    else -> Modifier.clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
                },
            )
            .padding(horizontal = hPad),
        verticalAlignment = Alignment.CenterVertically,
    ) { content(fg) }
}

/**
 * A Calm segment's corners, moving like the inbox's connected buttons (#93):
 * pressed, its inner corners tighten; voted, it rounds fully. [full] (half
 * its height) marks an outer corner, which stays round.
 */
@Composable
internal fun calmSegmentShape(start: Dp, end: Dp, full: Dp, on: Boolean, interaction: InteractionSource): Shape {
    // At least a moment, so a quick tap shows too (#392).
    val pressed = pressShown(interaction)
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    fun corner(c: Dp) = when {
        // A round outer end squares off part way too while pressed (#361), as M3 Expressive's buttons.
        c == full -> if (pressed) full * PRESSED_CORNER else full
        pressed -> 4.dp
        on -> full
        else -> c
    }
    val s by animateDpAsState(corner(start), spec)
    val e by animateDpAsState(corner(end), spec)
    return RoundedCornerShape(topStart = s, bottomStart = s, topEnd = e, bottomEnd = e)
}

/** Content on a vote colour, as on the vote swipe's background. */
internal fun onVoteColor(vote: Color): Color = if (vote.luminance() > 0.5f) Color.Black else Color.White

/** A borderless icon button (Calm's share / save). No pop when it turns on: it looked out of place (#244). */
@Composable
fun CalmGhost(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit, size: Dp = 36.dp, iconSize: Dp = 19.dp) {
    // Its press highlight squares off a little while held (#361).
    val press = remember { MutableInteractionSource() }
    Box(
        Modifier.size(size).clip(pressMorphShape(press, size / 2)).clickable(interactionSource = press, indication = ripple(), onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(iconSize), tint = tint)
    }
}

// ------------------------------------------------------------ Compact (#284)

/** The feed list's side inset, which Compact's flat rows reach past to the screen's edges (#284). */
internal val LocalFeedSideInset = staticCompositionLocalOf { 0.dp }

/** [bleed] wider on each side than its parent allows: a flat row edge to edge in an inset list. */
private fun Modifier.bleedX(bleed: Dp): Modifier = if (bleed == 0.dp) this else layout { m, c ->
    if (!c.hasBoundedWidth) return@layout m.measure(c).let { p -> layout(p.width, p.height) { p.place(0, 0) } }
    val extra = bleed.roundToPx() * 2
    val p = m.measure(c.copy(minWidth = c.minWidth + extra, maxWidth = c.maxWidth + extra))
    layout(p.width - extra, p.height) { p.place(-extra / 2, 0) }
}

/**
 * "Compact" (#284, after Sync for Reddit): flat full-width rows with a small meta line,
 * a medium title, media with small corners (a link's thumbnail on the right) and a slim
 * row of [▲ score ▼][comments] … save, share, ⋯. Mark-read lives in the ⋮ sheet.
 */
@Composable
private fun CompactCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    val cs = MaterialTheme.colorScheme
    val link = p.type == PostType.LINK
    BloomCard(
        Modifier.bleedX(LocalFeedSideInset.current).then(dim),
        onClick = a::openDetail,
        onLongClick = a::tune,
        shape = RoundedCornerShape(0.dp),
        color = cs.surfaceContainerLow,
        glow = glow,
    ) {
        Column(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 2.dp)) {
            CompactMeta(p, a, s)
            Spacer(Modifier.height(6.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    CompactTitle(p, FontWeight.Medium)
                    ArrivingFlair(p, s) {
                        Spacer(Modifier.height(6.dp))
                        Flair(it, from = p)
                    }
                    CrosspostLine(p)
                    ReminderLine(p)
                }
                if (link) {
                    Spacer(Modifier.width(12.dp))
                    Thumb(p, a, s, 64.dp)
                }
            }
            if (p.type != PostType.SELF && !link) {
                Spacer(Modifier.height(8.dp))
                Media(p, a, s, radius = 8.dp)
            }
            PollOptions(p)
            CompactSnippet(p, s)
            CompactActions(p, a)
        }
    }
}

/**
 * "Compact cards" (#284): lightly rounded cards led by the poster (their picture,
 * u/name over r/sub, the time on the right), a plain-weight title, and ⋯ / share / save
 * on the left with ▼ score ▲ on the right. Mark-read lives in the ⋮ sheet.
 */
@Composable
private fun CompactCardsCard(p: Post, a: PostActions, s: Settings, dim: Modifier, glow: Color?) {
    val cs = MaterialTheme.colorScheme
    BloomCard(
        Modifier.padding(horizontal = 3.dp).then(dim),
        onClick = a::openDetail,
        onLongClick = a::tune,
        shape = RoundedCornerShape(corner(14.dp)),
        color = cs.surfaceContainerLow,
        glow = glow,
    ) {
        Column(Modifier.padding(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 10.dp)) {
            PosterHeader(p, a, s)
            Spacer(Modifier.height(10.dp))
            CompactTitle(p, FontWeight.Normal)
            ArrivingFlair(p, s) {
                Spacer(Modifier.height(6.dp))
                Flair(it, from = p)
            }
            CrosspostLine(p)
            ReminderLine(p)
            if (p.type != PostType.SELF) {
                Spacer(Modifier.height(10.dp))
                Media(p, a, s, radius = 10.dp)
            }
            PollOptions(p)
            CompactSnippet(p, s)
            Spacer(Modifier.height(8.dp))
            CompactCardsActions(p, a)
        }
    }
}

@Composable
private fun CompactTitle(p: Post, weight: FontWeight) {
    ScaledText(TextKind.TITLE) { Text(
        p.title,
        Modifier.readDim(),
        fontSize = 15.5.sp,
        fontWeight = postTitleWeight(app.settings.value.postTitleWeight, weight),
        lineHeight = 1.35.em,
        color = MaterialTheme.colorScheme.onSurface,
    ) }
}

/** A text post's first lines, under the title. */
@Composable
private fun CompactSnippet(p: Post, s: Settings) {
    if (p.snippet.isEmpty()) return
    SpoilerOr(p) {
        ScaledText(TextKind.POST_TEXT) { Text(
            rememberSnippet(p),
            Modifier.padding(top = 4.dp).readDim(),
            maxLines = s.textLines(2),
            overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp,
            lineHeight = 1.45.em,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        ) }
    }
}

/** "r/sub · u/author · 2h · domain": r/sub opens the community, u/author the profile. */
@Composable
private fun CompactMeta(p: Post, a: PostActions, s: Settings) = ExactTaps {
    val cs = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        val tint = userColor(p.author)
        val text = remember(p.id, s.subredditPrefix, tint) {
            // Plain secondary text, still tappable: links are underlined by default.
            val plain = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.None))
            buildAnnotatedString {
                withLink(LinkAnnotation.Clickable("sub", plain) { a.openSubreddit() }) {
                    append(subredditName(p.subredditPrefixed.ifEmpty { p.subreddit }, s.subredditPrefix))
                }
                append(" · ")
                withLink(LinkAnnotation.Clickable("author", plain) { a.openAuthor() }) { appendName(userName(p.author, s.subredditPrefix), tint) }
                append(" · ${timeAgo(p.createdUtc)}")
                if (p.type != PostType.SELF && p.domain.isNotEmpty() && !p.domain.startsWith("self.")) append(" · ${p.domain}")
            }
        }
        Text(
            text, Modifier.weight(1f),
            inlineContent = namePillContent(userName(p.author, s.subredditPrefix), tint, 12.5.sp, onClick = a::openAuthor),
            fontSize = 12.5.sp, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        CompactTags(p)
    }
}

/** The poster's picture, u/name over r/sub, and the time; the picture comes with the page's others (#270). */
@Composable
private fun PosterHeader(p: Post, a: PostActions, s: Settings) = ExactTaps {
    val cs = MaterialTheme.colorScheme
    LaunchedEffect(p.authorFullname, p.authorIcon) { app.authorAvatars.wantPoster(p) }
    val icons by app.authorAvatars.icons.collectAsState()
    Row(verticalAlignment = Alignment.CenterVertically) {
        LetterAvatar(
            p.author,
            imageUrl = icons[p.author.lowercase()],
            size = 36.dp,
            container = cs.secondaryContainer,
            content = cs.onSecondaryContainer,
            modifier = Modifier.clickable(onClickLabel = "Open profile", onClick = a::openAuthor),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    userName(p.author),
                    Modifier.clickable(onClick = a::openAuthor).userPill(userColor(p.author)),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = userColor(p.author)?.let(::userPillText) ?: cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                // The poster's flair in this community (#415); it gives way to the name.
                p.authorFlair?.takeIf { s.userFlairsPosts }?.let {
                    Spacer(Modifier.width(6.dp))
                    com.bennybar.luli_for_reddit.feature.post.FlairChip(it, Modifier.weight(1f, fill = false))
                }
            }
            Text(
                subredditName(p.subredditPrefixed.ifEmpty { p.subreddit }, s.subredditPrefix),
                Modifier.clickable(onClick = a::openSubreddit),
                fontSize = 12.5.sp,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CompactTags(p)
        Text(timeAgo(p.createdUtc), Modifier.padding(start = 8.dp), fontSize = 12.5.sp, color = cs.onSurfaceVariant)
    }
}

/** Pinned and NSFW, as the other layouts' headers show them. */
@Composable
private fun CompactTags(p: Post) {
    val cs = MaterialTheme.colorScheme
    if (p.stickied) Icon(Icons.Rounded.PushPin, "Pinned", Modifier.padding(start = 6.dp).size(15.dp), tint = cs.primary)
    if (p.over18) {
        Text(
            "NSFW",
            Modifier
                .padding(start = 6.dp)
                .background(cs.errorContainer, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = cs.onErrorContainer,
        )
    }
}

/** Compact's row: [▲ score ▼] [comments] … save, share, ⋯. */
@Composable
private fun CompactActions(p: Post, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    val live = rememberCalmLive(p)
    Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        VotePill(live.score, live.likes, onUp = { a.vote(1) }, onDown = { a.vote(-1) })
        Spacer(Modifier.width(8.dp))
        CountChip(Icons.Outlined.Chat, compactNumber(live.numComments), onClick = a::openDetail, description = "Comments")
        Spacer(Modifier.weight(1f))
        CalmGhost(
            if (live.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            if (live.saved) "Unsave" else "Save",
            if (live.saved) cs.primary else cs.onSurfaceVariant,
            a::toggleSave,
            size = 40.dp,
        )
        CalmGhost(Icons.Rounded.Share, "Share", cs.onSurfaceVariant, a::share, size = 40.dp)
        CalmGhost(Icons.Rounded.MoreVert, "More", cs.onSurfaceVariant, a::more, size = 40.dp)
    }
}

/** Compact cards' row: ⋯, share, save in rounded squares … ▼ score ▲ in circles. */
@Composable
private fun CompactCardsActions(p: Post, a: PostActions) {
    val cs = MaterialTheme.colorScheme
    val votes = LocalVoteColors.current
    val live = rememberCalmLive(p)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SquareAction(Icons.Rounded.MoreVert, "More", cs.onSurfaceVariant, a::more)
        SquareAction(Icons.Rounded.Share, "Share", cs.onSurfaceVariant, a::share)
        SquareAction(
            if (live.saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            if (live.saved) "Unsave" else "Save",
            if (live.saved) cs.primary else cs.onSurfaceVariant,
            a::toggleSave,
        )
        Spacer(Modifier.weight(1f))
        RoundVote(Icons.Rounded.ArrowDownward, "Downvote", live.likes == false, votes.down) { a.vote(-1) }
        Text(
            compactNumber(live.score),
            Modifier.padding(horizontal = 4.dp),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = when (live.likes) {
                true -> votes.up
                false -> votes.down
                null -> cs.onSurface
            },
        )
        RoundVote(Icons.Rounded.ArrowUpward, "Upvote", live.likes == true, votes.up) { a.vote(1) }
    }
}

@Composable
private fun SquareAction(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(18.dp), tint = tint) }
}

/** A round vote button: filled with the vote colour when it's yours, as the vote swipe does (#93). */
@Composable
private fun RoundVote(icon: ImageVector, label: String, on: Boolean, color: Color, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(if (on) color else cs.surfaceContainerHigh, MaterialTheme.motionScheme.fastEffectsSpec())
    Box(
        Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(bg)
            .toggleable(value = on, role = Role.Switch) { onClick() }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, Modifier.size(18.dp).voteStretch(on, icon == Icons.Rounded.ArrowUpward), tint = if (on) onVoteColor(color) else cs.onSurfaceVariant) }
}

/**
 * A card's header links (community, poster) take taps on themselves only (#440): Android
 * stretches small tap targets to 48dp, so the community's reached down over the title and
 * a tap meant for the post opened the community. Everything else on the card opens the post.
 */
@Composable
private fun ExactTaps(content: @Composable () -> Unit) {
    val base = androidx.compose.ui.platform.LocalViewConfiguration.current
    val exact = remember(base) {
        object : androidx.compose.ui.platform.ViewConfiguration by base {
            override val minimumTouchTargetSize: androidx.compose.ui.unit.DpSize = androidx.compose.ui.unit.DpSize.Zero
        }
    }
    CompositionLocalProvider(androidx.compose.ui.platform.LocalViewConfiguration provides exact, content = content)
}
