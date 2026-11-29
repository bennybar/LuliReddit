package com.bennybar.luli_for_reddit.model

import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.obj
import com.bennybar.luli_for_reddit.core.str
import kotlinx.serialization.json.JsonElement

/**
 * One of a subreddit's own rules (`/r/{sub}/about/rules`), offered as a report
 * reason (#325). A report under a sub rule goes to that sub's mods, the way the
 * official app does it; Reddit's site-wide reasons go to Reddit.
 * [kind] is "link" (posts), "comment" or "all".
 */
data class SubredditRule(val shortName: String, val kind: String) {
    fun appliesTo(isComment: Boolean): Boolean =
        kind == "all" || kind.isEmpty() || kind == (if (isComment) "comment" else "link")

    companion object {
        fun listFrom(json: JsonElement?): List<SubredditRule> =
            (json["rules"].arr() ?: emptyList()).mapNotNull { r ->
                r.obj() ?: return@mapNotNull null
                val name = r["short_name"].str()?.trim().orEmpty()
                if (name.isEmpty()) null else SubredditRule(name, r["kind"].str() ?: "all")
            }

        /** The rules that fit [fullname]: comments are `t1_`, everything else counts as a post. */
        fun forThing(rules: List<SubredditRule>, fullname: String): List<SubredditRule> =
            rules.filter { it.appliesTo(fullname.startsWith("t1_")) }
    }
}

/**
 * The form for `POST /api/report`. A sub rule is sent as `rule_reason` (plus
 * `reason`, and the sub as `sr_name`), so it lands in that sub's mod queue
 * under the rule; site reasons and free text keep sending `reason` alone.
 */
fun reportParams(fullname: String, reason: String, subreddit: String? = null, subRule: Boolean = false): Map<String, String> =
    if (subRule && !subreddit.isNullOrEmpty()) {
        mapOf(
            "thing_id" to fullname,
            "reason" to reason,
            "rule_reason" to reason,
            "sr_name" to subreddit,
            "api_type" to "json",
        )
    } else {
        mapOf("thing_id" to fullname, "reason" to reason)
    }
