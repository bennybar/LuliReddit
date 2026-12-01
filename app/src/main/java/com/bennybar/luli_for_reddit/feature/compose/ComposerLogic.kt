package com.bennybar.luli_for_reddit.feature.compose

import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.int
import com.bennybar.luli_for_reddit.core.net.RedditApiException
import com.bennybar.luli_for_reddit.core.str
import com.bennybar.luli_for_reddit.data.PostRules
import com.bennybar.luli_for_reddit.data.RedditFormException
import kotlinx.serialization.json.JsonElement

/**
 * The New post screen's post types. Images is one type, as in the official app: one
 * picture goes up as an image post, two or more as a gallery.
 */
enum class PostType(val label: String) { TEXT("Text"), LINK("Link"), IMAGES("Images"), VIDEO("Video") }

/**
 * A saved post draft's type: "type" since Image and Gallery became one; older drafts
 * kept the five tabs' position in "kind" (Text, Link, Image, Gallery, Video).
 */
fun draftPostType(json: JsonElement?): PostType {
    json["type"].str()?.let { t -> PostType.entries.firstOrNull { it.name.equals(t, ignoreCase = true) }?.let { return it } }
    return when (json["kind"].int()) {
        1 -> PostType.LINK
        2, 3 -> PostType.IMAGES
        4 -> PostType.VIDEO
        else -> PostType.TEXT
    }
}

/** A community name as typed: without "r/" and spaces. */
fun bareSubreddit(name: String): String = name.trim().removePrefix("/").removePrefix("r/").removePrefix("R/").trim()

/** The drafts key before drafts were per community, and still the one for a post with no community yet. */
const val POST_DRAFT_KEY = "compose_post"

/**
 * Each community has its own post draft, so a half-written post never moves to another
 * community: a post with no community yet is kept under [POST_DRAFT_KEY].
 */
fun postDraftKey(subreddit: String): String =
    bareSubreddit(subreddit).lowercase().let { if (it.isEmpty()) POST_DRAFT_KEY else "${POST_DRAFT_KEY}_$it" }

/**
 * The draft New post opens with, as its key and saved JSON: [opened]'s own draft. A
 * draft saved before drafts were per community comes along only when it's for the same
 * community (or when no community was given). Null: start empty.
 */
fun draftToRestore(opened: String?, read: (String) -> String?): Pair<String, String>? {
    val name = bareSubreddit(opened.orEmpty())
    if (name.isNotEmpty()) read(postDraftKey(name))?.let { return postDraftKey(name) to it }
    val legacy = read(POST_DRAFT_KEY) ?: return null
    if (name.isEmpty()) return POST_DRAFT_KEY to legacy
    val legacySub = runCatching { AppJson.parseToJsonElement(legacy)["sr"].str() }.getOrNull()
    return if (bareSubreddit(legacySub.orEmpty()).equals(name, ignoreCase = true)) POST_DRAFT_KEY to legacy else null
}

/** Where a problem is, so the screen can point at it. */
enum class PostField { SUBREDDIT, TITLE, BODY, URL, MEDIA, FLAIR, TYPE }

data class PostProblem(val field: PostField, val message: String)

/** What's being posted, for checking against a community's rules. */
data class PostDraftCheck(
    val type: PostType,
    val title: String,
    val body: String,
    val url: String,
    val images: Int,
    val hasVideo: Boolean,
    val hasFlair: Boolean,
)

private fun quoted(list: List<String>) = list.joinToString(", ") { "\"$it\"" }

/** The text a rule applies to holds one of [words] (case aside). */
private fun containsAny(text: String, words: List<String>) = words.any { text.contains(it, ignoreCase = true) }

/**
 * What stands between this post and [rules] (null: rules not known), as you'd fix it,
 * first things first. Reddit's own limits (title and body length) are checked here too.
 * Empty: nothing found (Reddit may still refuse it; its answer shows then).
 */
fun postProblems(p: PostDraftCheck, rules: PostRules?): List<PostProblem> {
    val out = mutableListOf<PostProblem>()
    val r = rules ?: PostRules()
    val title = p.title.trim()
    val body = p.body.trim()
    val allowed = when (p.type) {
        PostType.TEXT -> r.text
        PostType.LINK -> r.link
        PostType.IMAGES -> r.images || r.galleries
        PostType.VIDEO -> r.videos
    }
    if (!allowed) out += PostProblem(PostField.TYPE, "This community doesn't take ${p.type.label.lowercase()} posts.")
    val titleLength = redditLength(title)
    when {
        title.isEmpty() -> out += PostProblem(PostField.TITLE, "Add a title.")
        titleLength > minOf(TITLE_LIMIT, r.titleMax ?: TITLE_LIMIT) ->
            out += PostProblem(PostField.TITLE, "The title is too long: the most it can be here is ${minOf(TITLE_LIMIT, r.titleMax ?: TITLE_LIMIT)} characters.")
        r.titleMin != null && titleLength < r.titleMin ->
            out += PostProblem(PostField.TITLE, "The title is too short: this community wants at least ${r.titleMin} characters.")
    }
    if (title.isNotEmpty()) {
        r.titleBanned.firstOrNull { title.contains(it, ignoreCase = true) }?.let {
            out += PostProblem(PostField.TITLE, "This community doesn't allow \"$it\" in titles.")
        }
        if (r.titleRequired.isNotEmpty() && !containsAny(title, r.titleRequired)) {
            out += PostProblem(PostField.TITLE, "The title needs one of: ${quoted(r.titleRequired)}.")
        }
    }
    val bodyLength = redditLength(body)
    if (bodyLength > POST_BODY_LIMIT) out += PostProblem(PostField.BODY, "The text is too long: the most Reddit takes is $POST_BODY_LIMIT characters.")
    when {
        r.bodyPolicy == "required" && body.isEmpty() -> out += PostProblem(PostField.BODY, "This community needs text in the post.")
        r.bodyPolicy == "notAllowed" && body.isNotEmpty() -> out += PostProblem(PostField.BODY, "This community doesn't allow text with this post. Remove it.")
        body.isNotEmpty() && r.bodyMin != null && bodyLength < r.bodyMin ->
            out += PostProblem(PostField.BODY, "The text is too short: this community wants at least ${r.bodyMin} characters.")
        r.bodyMax != null && bodyLength > r.bodyMax ->
            out += PostProblem(PostField.BODY, "The text is too long: the most this community takes is ${r.bodyMax} characters.")
    }
    if (body.isNotEmpty()) {
        r.bodyBanned.firstOrNull { body.contains(it, ignoreCase = true) }?.let {
            out += PostProblem(PostField.BODY, "This community doesn't allow \"$it\" in posts.")
        }
        if (r.bodyRequired.isNotEmpty() && !containsAny(body, r.bodyRequired)) {
            out += PostProblem(PostField.BODY, "The text needs one of: ${quoted(r.bodyRequired)}.")
        }
    }
    when (p.type) {
        PostType.LINK -> {
            val url = p.url.trim()
            if (url.isEmpty()) {
                out += PostProblem(PostField.URL, "Add the link.")
            } else {
                val host = linkHost(url)
                if (host == null) {
                    out += PostProblem(PostField.URL, "That link doesn't look right: it should start with https://")
                } else {
                    if (r.domainsAllowed.isNotEmpty() && r.domainsAllowed.none { onDomain(host, it) }) {
                        out += PostProblem(PostField.URL, "This community only takes links to ${r.domainsAllowed.joinToString(", ")}.")
                    }
                    r.domainsBanned.firstOrNull { onDomain(host, it) }?.let {
                        out += PostProblem(PostField.URL, "This community doesn't take links to $it.")
                    }
                }
            }
        }
        PostType.IMAGES -> when {
            p.images == 0 -> out += PostProblem(PostField.MEDIA, "Add a picture.")
            p.images == 1 && !r.images && r.galleries -> out += PostProblem(PostField.MEDIA, "This community takes pictures as galleries only: add another one.")
            p.images > 1 && !r.galleries && r.images -> out += PostProblem(PostField.MEDIA, "This community takes one picture per post, not galleries.")
            p.images > 1 && r.galleryMin != null && p.images < r.galleryMin -> out += PostProblem(PostField.MEDIA, "Galleries here need at least ${r.galleryMin} pictures.")
            p.images > minOf(20, r.galleryMax ?: 20) -> out += PostProblem(PostField.MEDIA, "A gallery can have at most ${minOf(20, r.galleryMax ?: 20)} pictures.")
        }
        PostType.VIDEO -> if (!p.hasVideo) out += PostProblem(PostField.MEDIA, "Add a video.")
        PostType.TEXT -> {}
    }
    if (r.flairRequired && !p.hasFlair) out += PostProblem(PostField.FLAIR, "This community needs a flair on posts: pick one.")
    return out
}

/** A link's host (lowercase, without "www."), or null when it isn't an http(s) link. */
internal fun linkHost(url: String): String? {
    val m = Regex("""^https?://([^/?#:\s]+)""", RegexOption.IGNORE_CASE).find(url.trim()) ?: return null
    return m.groupValues[1].lowercase().removePrefix("www.").takeIf { it.contains('.') }
}

private fun onDomain(host: String, domain: String): Boolean {
    val d = domain.removePrefix("www.")
    return host == d || host.endsWith(".$d")
}

/**
 * Reddit's answer to a post as something to do about it: a plain sentence, and the
 * field it's about when there is one. Unknown codes keep Reddit's own message.
 */
fun submitErrorText(e: Throwable): PostProblem? {
    if (e !is RedditFormException) return null
    val code = e.code.uppercase()
    val field = e.field?.lowercase()
    val msg = e.message.orEmpty()
    return when {
        code == "SUBMIT_VALIDATION_FLAIR_REQUIRED" || (code.contains("FLAIR") && code.contains("REQUIRED")) ->
            PostProblem(PostField.FLAIR, "This community needs a flair on posts: pick one.")
        code == "RATELIMIT" -> PostProblem(PostField.SUBREDDIT, rateLimitText(msg))
        // "That was a tricky one. Why don't you try that again.": Reddit asks a new or
        // low-karma account for a captcha, which only its own site and app can show.
        code == "BAD_CAPTCHA" -> PostProblem(
            PostField.TYPE,
            "Reddit wants a captcha before this account can post, and only its own site and app can show one. It asks new and low-karma accounts: post from reddit.com or the Reddit app for now.",
        )
        code == "SUBREDDIT_NOEXIST" -> PostProblem(PostField.SUBREDDIT, "There's no community by that name.")
        code.startsWith("SUBREDDIT_NOTALLOWED") ->
            PostProblem(PostField.SUBREDDIT, "You can't post in this community (it's restricted, or you're banned there).")
        code == "SUBREDDIT_REQUIRED" -> PostProblem(PostField.SUBREDDIT, "Choose a community.")
        code == "NO_SELFS" -> PostProblem(PostField.TYPE, "This community doesn't take text posts.")
        code == "NO_LINKS" -> PostProblem(PostField.TYPE, "This community doesn't take link posts.")
        code.contains("NO_IMAGES") || code == "IMAGES_NOT_ALLOWED" -> PostProblem(PostField.TYPE, "This community doesn't take pictures.")
        code.contains("NO_VIDEOS") || code == "VIDEOS_NOT_ALLOWED" -> PostProblem(PostField.TYPE, "This community doesn't take videos.")
        code.contains("GALLER") -> PostProblem(PostField.MEDIA, msg.ifBlank { "This community doesn't take galleries." })
        code == "ALREADY_SUB" -> PostProblem(PostField.URL, "That link was already posted in this community.")
        code == "BAD_URL" -> PostProblem(PostField.URL, "That link doesn't look right.")
        code == "DOMAIN_BANNED" -> PostProblem(PostField.URL, "This community doesn't take links to that site.")
        code == "NO_TEXT" && field == "title" -> PostProblem(PostField.TITLE, "Add a title.")
        code == "TOO_LONG" && field == "title" -> PostProblem(PostField.TITLE, "The title is too long.")
        code == "TOO_LONG" && field == "text" -> PostProblem(PostField.BODY, "The text is too long.")
        code.startsWith("SUBMIT_VALIDATION_TITLE") || field == "title" -> PostProblem(PostField.TITLE, "This community doesn't accept this title: $msg")
        code.startsWith("SUBMIT_VALIDATION_BODY") || field == "text" -> PostProblem(PostField.BODY, "This community doesn't accept this text: $msg")
        code.startsWith("SUBMIT_VALIDATION") -> PostProblem(PostField.TYPE, msg)
        else -> null
    }
}

/** Reddit's "take a break for 5 minutes" as how long to wait. */
internal fun rateLimitText(message: String): String {
    val m = Regex("""(\d+)\s+(minute|second|hour)s?""", RegexOption.IGNORE_CASE).find(message)
        ?: return "Reddit wants you to wait a little before posting again."
    val n = m.groupValues[1].toInt()
    val unit = m.groupValues[2].lowercase()
    return "Reddit wants you to wait $n $unit${if (n == 1) "" else "s"} before posting again."
}

/** Any error for display: Reddit's form errors in plain words, others as before ([errorText]). */
fun postErrorText(e: Throwable): String =
    submitErrorText(e)?.message ?: if (e is RedditApiException) errorText(e) else (e.message ?: e.toString()).removePrefix("Exception: ")

/** [list] with the item at [from] moved to [to] (both clamped). */
fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from !in indices) return this
    val m = toMutableList()
    val item = m.removeAt(from)
    m.add(to.coerceIn(0, m.size), item)
    return m
}
