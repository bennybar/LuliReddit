package com.bennybar.luli_for_reddit.state

import com.bennybar.luli_for_reddit.app
import androidx.compose.runtime.Immutable
import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.bool
import com.bennybar.luli_for_reddit.core.get
import com.bennybar.luli_for_reddit.core.isTrue
import com.bennybar.luli_for_reddit.core.storage.Prefs
import com.bennybar.luli_for_reddit.model.Post
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonPrimitive

/**
 * User content filters: hide posts whose title contains a keyword, whose
 * domain or flair matches, or from a filtered subreddit; optionally hide all
 * NSFW posts and collapse AutoModerator comments. Local, per-account,
 * applied across every feed.
 */
@Immutable
data class ContentFilters(
    val keywords: List<String> = emptyList(),
    val domains: List<String> = emptyList(),
    val flairs: List<String> = emptyList(),
    val subreddits: List<String> = emptyList(), // lowercase names, without "r/"
    val hideNsfw: Boolean = false,
    val collapseAutoMod: Boolean = false,
    /** Users whose comments are hidden (a comment's ⋯ › Hide comments from…, #453): lowercase, without "u/". */
    val users: List<String> = emptyList(),
    /** Users you've blocked, as Reddit last listed them plus any blocked here since (#453): lowercase. */
    val blocked: List<String> = emptyList(),
    /** [hideNsfw] in search too (#471); off: only in feeds. */
    val hideNsfwInSearch: Boolean = true,
    /** [hideNsfw] on a community's or custom feed's own page too (#535); off: only in Home's feeds. */
    val hideNsfwInCommunities: Boolean = true,
) {
    val hidesNsfwInSearch: Boolean get() = hideNsfw && hideNsfwInSearch
    val hidesNsfwInCommunities: Boolean get() = hideNsfw && hideNsfwInCommunities

    val isEmpty: Boolean
        get() = keywords.isEmpty() && domains.isEmpty() && flairs.isEmpty() && subreddits.isEmpty() && blocked.isEmpty() && !hideNsfw

    /** Why a comment by [author] is hidden (#453): "blocked", "user" (its comments hidden), or null. */
    fun commentRule(author: String): String? {
        if (users.isEmpty() && blocked.isEmpty()) return null
        val a = author.lowercase()
        return when (a) {
            in blocked -> "blocked"
            in users -> "user"
            else -> null
        }
    }

    /**
     * Whether [p] is hidden. A filtered subreddit still shows on its own page
     * ([viewingSubreddit]) — the filter keeps it out of everything else.
     */
    fun hides(p: Post, viewingSubreddit: String? = null): Boolean = rule(p, viewingSubreddit) != null

    /**
     * The filter that hides [p], as (type, value): ("nsfw", ""), ("subreddit", name),
     * ("keyword", word), ("domain", d) or ("flair", f); null if none does. Named for
     * "N posts hidden" (#419), which says which filter hid what. [page]: on a community's or
     * custom feed's own page.
     */
    fun rule(p: Post, viewingSubreddit: String? = null, page: Boolean = false): Pair<String, String>? {
        if (p.over18 && (if (page) hidesNsfwInCommunities else hideNsfw)) return "nsfw" to ""
        // A blocked user's posts, as Reddit leaves them out (#453).
        if (blocked.isNotEmpty() && p.author.lowercase() in blocked) return "blocked" to p.author.lowercase()
        val sub = p.subreddit.lowercase()
        if (sub in subreddits && viewingSubreddit?.lowercase() != sub) return "subreddit" to sub
        for (scope in listOf(null, sub)) {
            val m = keywordRegexes[scope]?.find(p.title) ?: continue
            return "keyword" to (keywords.firstOrNull { it.equals(scopedFilter(m.value, scope), ignoreCase = true) } ?: m.value.lowercase())
        }
        val domain = p.domain.lowercase()
        domains.firstOrNull { it.appliesTo(sub) { w -> domain.contains(w) } }?.let { return "domain" to it }
        val flair = (p.linkFlairText ?: "").lowercase()
        if (flair.isNotEmpty()) flairs.firstOrNull { it.appliesTo(sub) { w -> flair.contains(w) } }?.let { return "flair" to it }
        return null
    }

    /**
     * All keywords as one whole-word, any-script pattern ("cat" doesn't hide
     * "vacation"), compiled once per filter set — it used to be compiled per
     * keyword per post, each time a feed list was recomputed.
     */
    private val keywordRegexes: Map<String?, Regex> by lazy {
        // One for every community (null), and one for each that has its own words (#552).
        keywords.filter { it.isNotEmpty() }.groupBy(::filterCommunity).mapValues { (_, words) ->
            Regex(
                "(?<![\\p{L}\\p{N}])(?:${words.joinToString("|") { Regex.escape(filterText(it)) }})(?![\\p{L}\\p{N}])",
                RegexOption.IGNORE_CASE, // Kotlin adds UNICODE_CASE itself
            )
        }
    }

    private inline fun String.appliesTo(sub: String, matches: (String) -> Boolean): Boolean {
        val only = filterCommunity(this)
        val word = filterText(this)
        return word.isNotEmpty() && (only == null || only == sub) && matches(word)
    }
}

// A keyword, domain or flair for one community only (#552) is kept as "text<tab>community":
// a tab can't be typed into the field, and the saved lists keep their shape.

internal fun scopedFilter(text: String, community: String?) = if (community == null) text else "$text\t$community"

/** What a filter looks for. */
internal fun filterText(filter: String) = filter.substringBefore('\t')

/** The one community (lowercase) a filter is for, or null: every one. */
internal fun filterCommunity(filter: String): String? = filter.substringAfter('\t', "").ifEmpty { null }

class ContentFiltersStore(private val prefs: Prefs) : UserScoped {
    private var key = BASE
    private val _state = MutableStateFlow(ContentFilters())
    val state: StateFlow<ContentFilters> = _state
    val value: ContentFilters get() = _state.value

    override fun onUserChanged(username: String) {
        key = userScopedKey(prefs, username, BASE)
        val raw = prefs.getString(key)
        _state.value = if (raw == null) ContentFilters() else runCatching {
            val m = AppJson.parseToJsonElement(raw)
            fun g(k: String) = m[k].arr()?.map { it.jsonPrimitive.content } ?: emptyList()
            ContentFilters(
                g("keywords"), g("domains"), g("flairs"), g("subreddits"), m["hideNsfw"].isTrue(), m["collapseAutoMod"].isTrue(),
                g("users"), g("blocked"), m["hideNsfwInSearch"].bool() ?: true, m["hideNsfwInCommunities"].bool() ?: true,
            )
        }.getOrDefault(ContentFilters())
    }

    private fun set(next: ContentFilters) {
        _state.value = next
        fun arr(l: List<String>) = JsonArray(l.map { JsonPrimitive(it) })
        prefs.setString(
            key,
            buildJsonObject {
                put("keywords", arr(next.keywords)); put("domains", arr(next.domains))
                put("flairs", arr(next.flairs)); put("subreddits", arr(next.subreddits))
                put("hideNsfw", next.hideNsfw); put("hideNsfwInSearch", next.hideNsfwInSearch); put("hideNsfwInCommunities", next.hideNsfwInCommunities); put("collapseAutoMod", next.collapseAutoMod)
                put("users", arr(next.users)); put("blocked", arr(next.blocked))
            }.toString(),
        )
    }

    /** [type] ∈ keyword | domain | subreddit | flair | user | blocked. */
    private fun list(type: String) = when (type) {
        "keyword" -> value.keywords
        "domain" -> value.domains
        "subreddit" -> value.subreddits
        "user" -> value.users
        "blocked" -> value.blocked
        else -> value.flairs
    }

    private fun withList(type: String, v: List<String>) = when (type) {
        "keyword" -> value.copy(keywords = v)
        "domain" -> value.copy(domains = v)
        "subreddit" -> value.copy(subreddits = v)
        "user" -> value.copy(users = v)
        "blocked" -> value.copy(blocked = v)
        else -> value.copy(flairs = v)
    }

    /** [community]: only there (#552), for a keyword, domain or flair. */
    fun add(type: String, raw: String, community: String = "") {
        var v = raw.trim().lowercase()
        if (type == "subreddit") v = v.replaceFirst(Regex("^/?r/"), "")
        if (type == "user" || type == "blocked") v = v.replaceFirst(Regex("^/?u/"), "")
        if (v.isEmpty()) return
        v = scopedFilter(v, community.trim().lowercase().replaceFirst(Regex("^/?r/"), "").ifEmpty { null })
        if (v in list(type)) return
        set(withList(type, list(type) + v))
    }

    fun remove(type: String, v: String) = set(withList(type, list(type) - v))
    fun setHideNsfw(v: Boolean) = set(value.copy(hideNsfw = v))
    fun setHideNsfwInSearch(v: Boolean) = set(value.copy(hideNsfwInSearch = v))
    fun setHideNsfwInCommunities(v: Boolean) = set(value.copy(hideNsfwInCommunities = v))
    fun setCollapseAutoMod(v: Boolean) = set(value.copy(collapseAutoMod = v))

    /** The account [syncBlocked] last ran for: once per account a run, so threads don't each ask. */
    private var blockedSyncedFor: String? = null

    /**
     * Reddit's list of the users you've blocked (#453), so their comments and posts are left
     * out here too, blocked on the website or in another app included. Kept on the device.
     */
    suspend fun syncBlocked() {
        val session = app.session.session ?: return
        if (session.anonymous || blockedSyncedFor == key) return
        blockedSyncedFor = key
        runCatching { app.repository.getBlockedUsers() }
            .onSuccess { names -> set(value.copy(blocked = names.map { it.lowercase() }.distinct())) }
            .onFailure { blockedSyncedFor = null }
    }

    companion object {
        private const val BASE = "content_filters"
    }
}
