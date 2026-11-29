package com.bennybar.luli_for_reddit.feature.post

/**
 * Selected text as a Markdown quote to reply under (#337): every line behind
 * "> " (an empty one as a bare ">", so it stays one quote), then a blank line
 * to type on. Blank lines around the selection are dropped.
 */
fun quoteForReply(selection: String): String {
    val lines = selection.replace("\r\n", "\n").lines().map { it.trimEnd() }
        .dropWhile { it.isEmpty() }.dropLastWhile { it.isEmpty() }
    if (lines.isEmpty()) return ""
    return lines.joinToString("\n") { if (it.isEmpty()) ">" else "> $it" } + "\n\n"
}

/** [quote] added under a reply's draft, or on its own when there's none. */
fun withQuote(draft: String?, quote: String): String =
    if (draft.isNullOrBlank()) quote else draft.trimEnd() + "\n\n" + quote
