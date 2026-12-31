package com.bennybar.luli_for_reddit.core

import android.content.Context
import android.text.format.DateUtils
import java.util.Locale

/** Compact formatting helpers for scores, counts and relative time. */
fun compactNumber(n: Int): String = when {
    n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
    n >= 1_000 -> String.format(Locale.US, "%.1fk", n / 1_000.0)
    else -> n.toString()
}

/** "5m ago", "3h ago"… or "just now", for running text. */
fun timeAgoPhrase(epochMillis: Long): String = timeAgo(epochMillis).let { if (it == "now") "just now" else "$it ago" }

/** "5m", "3h", "2d", "4mo", "1y" or "now" since [epochMillis] (UTC). */
fun timeAgo(epochMillis: Long): String {
    val diff = System.currentTimeMillis() - epochMillis
    val minutes = diff / 60_000
    val hours = minutes / 60
    val days = hours / 24
    return when {
        days >= 365 -> "${days / 365}y"
        days >= 30 -> "${days / 30}mo"
        days >= 1 -> "${days}d"
        hours >= 1 -> "${hours}h"
        minutes >= 1 -> "${minutes}m"
        else -> "now"
    }
}

/** "Dec 31, 2026, 2:05 PM", as the phone writes dates and times (#557). */
fun fullDate(context: Context, epochMillis: Long): String = DateUtils.formatDateTime(
    context, epochMillis,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH,
)
