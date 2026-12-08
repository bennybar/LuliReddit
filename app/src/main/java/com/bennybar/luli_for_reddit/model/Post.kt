package com.bennybar.luli_for_reddit.model

import android.net.Uri
import com.bennybar.luli_for_reddit.core.textWithoutMedia
import androidx.compose.runtime.Immutable
import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.bool
import com.bennybar.luli_for_reddit.core.double
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.int
import com.bennybar.luli_for_reddit.core.isShareLink
import com.bennybar.luli_for_reddit.core.isTrue
import com.bennybar.luli_for_reddit.core.long
import com.bennybar.luli_for_reddit.core.obj
import com.bennybar.luli_for_reddit.core.str
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

enum class PostType { SELF, IMAGE, VIDEO, GIF, GALLERY, LINK }

/** A gallery item (resolved image url + dimensions). */
@Immutable
data class GalleryImage(val url: String, val width: Int? = null, val height: Int? = null)

@Immutable
data class Post(
    val id: String,
    val fullname: String, // t3_xxx
    val title: String,
    val subreddit: String,
    val subredditPrefixed: String,
    /** The subreddit's icon (from `sr_detail`), or null: the card shows its first letter. */
    val subredditIcon: String? = null,
    val author: String,
    /** The author's account id (t2_…), for their picture on cards (#270); empty when unknown. */
    val authorFullname: String = "",
    /**
     * The author's picture when the post's own data has it (GraphQL's authorInfo, with the
     * website sign-in): shown on cards without a lookup (#284). Null from the REST API.
     */
    val authorIcon: String? = null,
    val score: Int,
    val numComments: Int,
    /** Null when the source doesn't say (a card read from the Home page; GraphQL without the field). */
    val upvoteRatio: Double?,
    val createdUtc: Long, // millis since epoch
    val permalink: String,
    val url: String,
    val domain: String,
    val type: PostType,
    val isSelf: Boolean = false,
    val selftext: String = "",
    val over18: Boolean = false,
    val spoiler: Boolean = false,
    /** Contest mode (#204): comments come in random order, scores hidden. */
    val contestMode: Boolean = false,
    val stickied: Boolean = false,
    val locked: Boolean = false,
    val saved: Boolean = false,
    val canModPost: Boolean = false,
    val linkFlairText: String? = null,
    /** The post's flair to show: its words and images (#56). */
    val linkFlair: UserFlair? = null,
    val distinguished: String? = null,
    /** The mods' suggested comment sort (e.g. "qa" on AMAs), when set. */
    val suggestedSort: String? = null,
    val feedReason: String? = null, // "why you're seeing this" in For You (transient)
    val crosspostFrom: String? = null, // subreddit a crosspost originates from
    /** The original post's id, for opening it from "Crossposted from" (#100). */
    val crosspostId: String? = null,
    /** The original's fullname (`crosspost_parent`), also when the listing left out its data. */
    val crosspostParent: String? = null,
    /** Images / GIFs referenced inside the body (`media_metadata`), by id — shown inline, not as links. */
    val bodyMedia: Map<String, String> = emptyMap(),
    val pollOptions: List<String> = emptyList(),
    /** The author's user flair in this community, as text (null: none). */
    val authorFlair: UserFlair? = null,
    /** Votes per option, same order; empty while Reddit hides them (before you vote or it ends). */
    val pollVotes: List<Int> = emptyList(),
    /** Which option you voted for, if you did. */
    val pollChoice: Int? = null,
    // media
    val thumbnailUrl: String? = null,
    val previewUrl: String? = null,
    val previewMedUrl: String? = null, // smaller resolution for feed cards
    val blurredPreviewUrl: String? = null, // reddit's pre-blurred NSFW/spoiler variant
    val previewWidth: Int? = null,
    val previewHeight: Int? = null,
    val hlsUrl: String? = null,
    val fallbackVideoUrl: String? = null,
    /** Reddit's DASH manifest for the same video: tried when [hlsUrl] can't be played (#371). */
    val dashUrl: String? = null,
    val gifMp4Url: String? = null, // reddit's mp4 variant for GIF posts (much smaller)
    val gallery: List<GalleryImage> = emptyList(),
    /** Vote state: true = up, false = down, null = none. */
    val likes: Boolean? = null,
) {
    val hasMedia: Boolean get() = previewUrl != null || gallery.isNotEmpty() || type == PostType.VIDEO

    /**
     * A crosspost whose listing left out the original (`crosspost_parent_list`;
     * Reddit omits it at times, e.g. for posts on a user's profile): its media
     * and text are on the original, fetched afterwards (see RedditRepository).
     * A [shareLink] post is one too, once its link is resolved to the original.
     */
    val missingCrosspostParent: Boolean get() = (crosspostParent != null && crosspostId == null) || shareLink

    /**
     * A link post to a Reddit share link (`/r/<sub>/s/<code>`, `/u/<name>/s/<code>`),
     * Reddit's "repost": a post that only redirects to another one.
     */
    val shareLink: Boolean by lazy { type == PostType.LINK && crosspostParent == null && isShareLink(Uri.parse(url)) }

    /** The body as a feed card previews it: without image / video links that the post view shows as media. */
    val snippet: String by lazy { if (bodyMedia.isEmpty() && "http" !in selftext) selftext else textWithoutMedia(selftext) }

    companion object {
        /**
         * A crosspost's [d] with its original's [parent] `data` (fetched
         * separately, as the listing left it out) put back where Reddit
         * normally sends it, `crosspost_parent_list`. [fullname] names the
         * original (`crosspost_parent`) for a [shareLink] post, which doesn't.
         */
        fun withCrosspostParent(d: JsonElement, parent: JsonElement, fullname: String? = null): JsonElement =
            JsonObject(
                d.obj().orEmpty() + ("crosspost_parent_list" to JsonArray(listOf(parent))) +
                    listOfNotNull(fullname?.let { "crosspost_parent" to JsonPrimitive(it) }),
            )

        /** Parses a single listing child's `data` object. */
        fun fromData(d: JsonElement): Post {
            // A crosspost carries no content of its own: its text, media and
            // link live on the original post (its own url just points there).
            val parent = d["crosspost_parent_list"].arr()?.firstOrNull()?.obj()
            val content: JsonElement = parent ?: d
            val preview = firstPreviewImage(d) ?: firstPreviewImage(content)
            fun videoOf(x: JsonElement?): JsonObject? =
                x["media"]["reddit_video"].obj() ?: x["secure_media"]["reddit_video"].obj()
            val redditVideo = videoOf(d) ?: videoOf(parent)
            val ownGallery = parseGallery(d)
            val gallery = if (ownGallery.isNotEmpty() || parent == null) ownGallery else parseGallery(parent)
            // A bare v.redd.it link with no video metadata: its HLS stream sits
            // at a fixed address under the video's id.
            val url = content["url"].str() ?: d["url"].str() ?: ""
            val vreddit = runCatching { Uri.parse(url) }.getOrNull()
            val bareVreddit = redditVideo == null && vreddit?.host == "v.redd.it" &&
                vreddit.pathSegments.isNotEmpty()
            val isVideo = d["is_video"].isTrue() || parent["is_video"].isTrue() || redditVideo != null || bareVreddit
            val flair = d["link_flair_text"].str()
            val poll = content["poll_data"]
            val pollRaw = poll["options"].arr().orEmpty().filter { !it["text"].str().isNullOrEmpty() }
            val subredditIcon = (d["sr_detail"]["community_icon"].str()?.ifEmpty { null } ?: d["sr_detail"]["icon_img"].str()?.ifEmpty { null })
                ?.replace("&amp;", "&")
            // For a Reddit Home card's icon before its full post comes.
            SubredditIcons.remember(d["subreddit"].str() ?: "", subredditIcon)

            return Post(
                id = d["id"].str() ?: "",
                fullname = d["name"].str() ?: "t3_${d["id"].str()}",
                title = (d["title"].str() ?: "").trim(),
                subreddit = d["subreddit"].str() ?: "",
                subredditPrefixed = d["subreddit_name_prefixed"].str() ?: "",
                // Without sr_detail (one community's own listing): the icon it had before.
                subredditIcon = subredditIcon ?: SubredditIcons.icon(d["subreddit"].str() ?: ""),
                author = d["author"].str() ?: "[deleted]",
                authorFullname = d["author_fullname"].str() ?: "",
                authorIcon = d["author_icon"].str()?.takeIf { it.startsWith("http") },
                authorFlair = flairOf(d, "author"),
                score = d["score"].int() ?: 0,
                numComments = d["num_comments"].int() ?: 0,
                upvoteRatio = d["upvote_ratio"].double(),
                createdUtc = (d["created_utc"].long() ?: 0L) * 1000,
                permalink = d["permalink"].str() ?: "",
                url = url,
                domain = content["domain"].str() ?: d["domain"].str() ?: "",
                type = detectType(content, isVideo, gallery.isNotEmpty()),
                // The crosspost itself is a link post (it can't be edited as text),
                // even when it shows the original's text.
                isSelf = d["is_self"].isTrue(),
                selftext = d["selftext"].str()?.ifEmpty { null } ?: content["selftext"].str() ?: "",
                over18 = d["over_18"].isTrue(),
                spoiler = d["spoiler"].isTrue(),
                contestMode = d["contest_mode"].isTrue(),
                stickied = d["stickied"].isTrue(),
                suggestedSort = d["suggested_sort"].str()?.ifEmpty { null },
                locked = d["locked"].isTrue(),
                saved = d["saved"].isTrue(),
                canModPost = d["can_mod_post"].isTrue(),
                linkFlairText = if (flair.isNullOrBlank()) null else flair,
                linkFlair = flairOf(d, "link"),
                distinguished = d["distinguished"].str(),
                crosspostFrom = parent?.get("subreddit").str(),
                crosspostId = parent?.get("id").str(),
                crosspostParent = d["crosspost_parent"].str()?.ifEmpty { null },
                bodyMedia = Comment.mediaUrls(content["media_metadata"]),
                pollOptions = pollRaw.map { it["text"].str()!! },
                pollVotes = pollRaw.map { it["vote_count"].int() ?: -1 }.takeIf { v -> v.isNotEmpty() && v.none { it < 0 } } ?: emptyList(),
                pollChoice = poll["user_selection"].str()?.let { sel -> pollRaw.indexOfFirst { it["id"].str() == sel }.takeIf { it >= 0 } },
                thumbnailUrl = validThumb(d["thumbnail"].str()) ?: validThumb(content["thumbnail"].str()),
                previewUrl = preview?.url,
                previewMedUrl = medPreviewUrl(d) ?: medPreviewUrl(content) ?: preview?.url,
                blurredPreviewUrl = blurredPreviewUrl(d) ?: blurredPreviewUrl(content),
                previewWidth = preview?.width,
                previewHeight = preview?.height,
                hlsUrl = redditVideo?.get("hls_url").str()
                    ?: if (bareVreddit) "https://v.redd.it/${vreddit!!.pathSegments.first()}/HLSPlaylist.m3u8" else null,
                fallbackVideoUrl = redditVideo?.get("fallback_url").str(),
                dashUrl = redditVideo?.get("dash_url").str(),
                gifMp4Url = content["preview"]["reddit_video_preview"]["fallback_url"].str()
                    ?: content["preview"]["images"][0]["variants"]["mp4"]["source"]["url"].str(),
                gallery = gallery,
                likes = d["likes"].bool(),
            )
        }

        private fun detectType(d: JsonElement, isVideo: Boolean, hasGallery: Boolean): PostType {
            if (d["is_self"].isTrue()) return PostType.SELF
            if (hasGallery) return PostType.GALLERY
            if (isVideo) return PostType.VIDEO
            val rawUrl = d["url"].str() ?: ""
            val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull()
            // Check the path without query params — preview.redd.it links end
            // with `.png?width=…&s=…`.
            val path = (parsed?.path ?: rawUrl).lowercase()
            // Before post_hint: Reddit hints an i.redd.it GIF as "image" (#265).
            if (path.endsWith(".gif")) return PostType.GIF
            when (d["post_hint"].str()) {
                "image" -> return PostType.IMAGE
                "rich:video", "hosted:video" -> return PostType.VIDEO
            }
            if (path.endsWith(".jpg") || path.endsWith(".jpeg") || path.endsWith(".png") || path.endsWith(".webp")) {
                return PostType.IMAGE
            }
            if (path.endsWith(".gifv") || path.endsWith(".mp4")) return PostType.VIDEO
            val host = parsed?.host?.lowercase() ?: ""
            if (host == "i.redd.it" || host == "preview.redd.it" || host == "i.imgur.com") return PostType.IMAGE
            return PostType.LINK
        }

        private fun validThumb(thumb: String?): String? =
            if (thumb == null || thumb.isEmpty() || thumb in setOf("self", "default", "nsfw", "spoiler", "image")) null
            else thumb

        private data class Img(val url: String, val width: Int?, val height: Int?)

        private fun firstPreviewImage(d: JsonElement): Img? {
            val source = d["preview"]["images"][0]["source"]
            val src = source["url"].str() ?: return null
            return Img(src, source["width"].int(), source["height"].int())
        }

        /**
         * Reddit's own pre-blurred copy of an NSFW (`nsfw`) or spoiler
         * (`obfuscated`) preview — the smallest >= 320px wide.
         */
        private fun blurredPreviewUrl(d: JsonElement): String? {
            val variants = d["preview"]["images"][0]["variants"]
            val v = variants["nsfw"].obj() ?: variants["obfuscated"].obj() ?: return null
            for (r in v["resolutions"].arr() ?: emptyList()) {
                if ((r["width"].int() ?: 0) >= 320) return r["url"].str()
            }
            return v["source"]["url"].str()
        }

        /** ~The smallest preview >= 640px wide, else the largest. Resolutions are ascending. */
        private fun medPreviewUrl(d: JsonElement): String? {
            val res = d["preview"]["images"][0]["resolutions"].arr()
            if (res.isNullOrEmpty()) return null
            for (r in res) {
                val u = r["url"].str()
                if (u != null && (r["width"].int() ?: 0) >= 640) return u
            }
            return res.last()["url"].str()
        }

        private fun parseGallery(d: JsonElement): List<GalleryImage> {
            val galleryData = d["gallery_data"].obj() ?: return emptyList()
            val metadata = d["media_metadata"].obj() ?: return emptyList()
            return (galleryData["items"].arr() ?: emptyList()).mapNotNull { item ->
                val mediaId = item["media_id"].str() ?: return@mapNotNull null
                val s = metadata[mediaId]["s"]
                val url = s["u"].str() ?: s["gif"].str() ?: return@mapNotNull null
                GalleryImage(url, s["x"].int(), s["y"].int())
            }
        }
    }
}
