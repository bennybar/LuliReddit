package com.bennybar.luli_for_reddit.feature.inbox

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * A GIF, picture or video someone replied with, as the inbox (#313) and a
 * collapsed comment (#377) show it instead of its link.
 */
enum class InboxMedia(val label: String) { GIF("GIF"), IMAGE("Image"), VIDEO("Video") }

/** The small icon shown with [InboxMedia.label]. */
val InboxMedia.icon: ImageVector
    get() = when (this) {
        InboxMedia.GIF -> Icons.Outlined.GifBox
        InboxMedia.IMAGE -> Icons.Outlined.Image
        InboxMedia.VIDEO -> Icons.Outlined.Videocam
    }

/**
 * An inbox item's or a collapsed comment's one-line preview: Reddit's media
 * markdown (`![gif](giphy|…)`, `![img](…)`, `![video](…)`, with or without a
 * caption) and bare GIF, picture or video links read "GIF" / "Image" / "Video"
 * instead of the raw link (#313, #377). [media] is set when that's all the
 * text is, so the row shows the icon with the word.
 */
data class InboxSnippet(val text: String, val media: InboxMedia?) {
    companion object {
        private val markdownMedia = Regex("""!\[(gif|img|video)]\(([^)\s]*)(?:\s+"[^"]*")?\)""", RegexOption.IGNORE_CASE)
        private val gifLink = Regex(
            """https?://(?:[a-z0-9]+\.)?giphy\.com/\S+|https?://(?:i|preview)\.redd\.it/\S+\.gif\S*|https?://i\.imgur\.com/\S+\.gifv?\b\S*""",
            RegexOption.IGNORE_CASE,
        )
        private val videoLink = Regex("""https?://v\.redd\.it/\S+""", RegexOption.IGNORE_CASE)
        private val imageLink = Regex(
            """https?://(?:i|preview)\.redd\.it/\S+|https?://i\.imgur\.com/\S+\.(?:png|jpe?g|webp)\b\S*""",
            RegexOption.IGNORE_CASE,
        )

        fun of(body: String): InboxSnippet {
            val found = mutableListOf<InboxMedia>()
            var text = markdownMedia.replace(body) { m ->
                val kind = when (m.groupValues[1].lowercase()) {
                    "gif" -> InboxMedia.GIF
                    "video" -> InboxMedia.VIDEO
                    else -> InboxMedia.IMAGE
                }
                // `![img](emote|…)` is a community emoji inside text, not a picture.
                if (kind == InboxMedia.IMAGE && m.groupValues[2].startsWith("emote|")) return@replace ""
                kind.also { found += it }.label
            }
            text = gifLink.replace(text) { found += InboxMedia.GIF; InboxMedia.GIF.label }
            text = videoLink.replace(text) { found += InboxMedia.VIDEO; InboxMedia.VIDEO.label }
            text = imageLink.replace(text) { found += InboxMedia.IMAGE; InboxMedia.IMAGE.label }
            text = text.replace('\n', ' ').replace(Regex(" {2,}"), " ").trim()
            val only = found.singleOrNull()?.takeIf { text == it.label }
            return InboxSnippet(text, only)
        }
    }
}
