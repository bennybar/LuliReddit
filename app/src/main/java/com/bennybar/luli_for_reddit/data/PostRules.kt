package com.bennybar.luli_for_reddit.data

import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.int
import com.bennybar.luli_for_reddit.core.isTrue
import com.bennybar.luli_for_reddit.core.str
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * One of Reddit's form errors (`json.errors`: code, message, field), e.g.
 * `SUBMIT_VALIDATION_FLAIR_REQUIRED` or `RATELIMIT`. The message is Reddit's own,
 * as the plain exceptions before it showed.
 */
class RedditFormException(val code: String, message: String, val field: String? = null) : Exception(message)

/**
 * Photos, GIFs and videos inside a text post's body, as the official app has them.
 * Each is uploaded first and stands in the body as `![img](assetId "caption")`; a body
 * with any goes to Reddit as `richtext_json`, converted from Markdown by Reddit itself
 * (`/api/convert_rte_body_format`), as PRAW does (`InlineMedia`,
 * `Subreddit._convert_to_fancypants`). The same as the iPhone app's.
 */
object InlineMedia {
    /** Reddit's element for the file: "gif", "video" or "img". */
    fun kind(mimeType: String): String = when {
        mimeType == "image/gif" -> "gif"
        mimeType.startsWith("video/") -> "video"
        else -> "img"
    }

    /** The file's line in the body (a block of its own). */
    fun markdown(kind: String, assetId: String, caption: String = ""): String =
        "![$kind]($assetId \"${caption.replace('"', '\'')}\")"

    private val pattern = Regex("""!\[(img|gif|video)]\(([A-Za-z0-9_/-]+)(?:\s+"[^"]*")?\)""")

    /** Whether the body has an uploaded file in it (and so must go as richtext). */
    fun contains(body: String): Boolean = pattern.containsMatchIn(body)

    /** Each uploaded file in [body]: its kind and asset id, in order. */
    fun find(body: String): List<Pair<String, String>> = pattern.findAll(body).map { it.groupValues[1] to it.groupValues[2] }.toList()

    /**
     * [body] in order as text runs (`file` null) and uploaded files (`text` empty,
     * `file` = kind to asset id), for a preview that draws the files itself.
     */
    fun split(body: String): List<Pair<String, Pair<String, String>?>> {
        val out = mutableListOf<Pair<String, Pair<String, String>?>>()
        var at = 0
        for (m in pattern.findAll(body)) {
            if (m.range.first > at) out += body.substring(at, m.range.first) to null
            out += "" to (m.groupValues[1] to m.groupValues[2])
            at = m.range.last + 1
        }
        if (at < body.length) out += body.substring(at) to null
        return out
    }

    /** [body] with each file's line replaced by [label] (a preview can't load Reddit's assets yet). */
    fun replace(body: String, label: (kind: String) -> String): String = pattern.replace(body) { label(it.groupValues[1]) }

    fun convertParams(markdown: String): Map<String, String> = linkedMapOf("output_mode" to "rtjson", "markdown_text" to markdown)
}

/** What a community lets you post. Missing data reads as "allowed" / "no rule". */
data class PostRules(
    val text: Boolean = true,
    val link: Boolean = true,
    val images: Boolean = true,
    val galleries: Boolean = true,
    val videos: Boolean = true,
    /** The community's own words for posters (`submit_text`, plus `guidelines_text`), Markdown. */
    val submitText: String = "",
    /** The community has the OC ("original content") tag. */
    val ocTag: Boolean = false,
    val flairRequired: Boolean = false,
    val titleMin: Int? = null,
    val titleMax: Int? = null,
    val titleRequired: List<String> = emptyList(),
    val titleBanned: List<String> = emptyList(),
    /** "required", "notAllowed" or "none" (`body_restriction_policy`). */
    val bodyPolicy: String = "none",
    val bodyMin: Int? = null,
    val bodyMax: Int? = null,
    val bodyRequired: List<String> = emptyList(),
    val bodyBanned: List<String> = emptyList(),
    val domainsAllowed: List<String> = emptyList(),
    val domainsBanned: List<String> = emptyList(),
    val galleryMin: Int? = null,
    val galleryMax: Int? = null,
) {
    companion object {
        /** From `/r/{sr}/about`'s data and `/api/v1/{sr}/post_requirements`. */
        fun parse(about: JsonElement?, req: JsonElement?): PostRules {
            val type = about["submission_type"].str() ?: "any"
            fun flag(name: String) = about[name].let { it !is JsonPrimitive || it.content != "false" }
            fun strings(name: String) = req[name].arr().orEmpty().mapNotNull { it.str()?.trim()?.takeIf(String::isNotEmpty) }
            fun positive(name: String) = req[name].int()?.takeIf { it > 0 }
            val links = type != "self"
            return PostRules(
                text = type != "link",
                link = links,
                images = links && flag("allow_images"),
                galleries = links && flag("allow_galleries"),
                videos = links && flag("allow_videos"),
                submitText = listOfNotNull(
                    about["submit_text"].str()?.trim()?.takeIf(String::isNotEmpty),
                    req["guidelines_text"].str()?.trim()?.takeIf(String::isNotEmpty),
                ).distinct().joinToString("\n\n"),
                ocTag = about["original_content_tag_enabled"].isTrue(),
                flairRequired = req["is_flair_required"].isTrue(),
                titleMin = positive("title_text_min_length"),
                titleMax = positive("title_text_max_length"),
                titleRequired = strings("title_required_strings"),
                titleBanned = strings("title_blacklisted_strings"),
                bodyPolicy = req["body_restriction_policy"].str() ?: "none",
                bodyMin = positive("body_text_min_length"),
                bodyMax = positive("body_text_max_length"),
                bodyRequired = strings("body_required_strings"),
                bodyBanned = strings("body_blacklisted_strings"),
                domainsAllowed = strings("domain_whitelist").map(String::lowercase),
                domainsBanned = strings("domain_blacklist").map(String::lowercase),
                galleryMin = positive("gallery_min_items"),
                galleryMax = positive("gallery_max_items"),
            )
        }
    }
}
