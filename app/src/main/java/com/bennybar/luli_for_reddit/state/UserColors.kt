package com.bennybar.luli_for_reddit.state

import com.bennybar.luli_for_reddit.core.storage.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Users you've given a colour (#406, as Sync did): their name shows on a pill of it in
 * comments and on posts. Only on this device (in Backup, as every pref); not per account.
 * Stored as "name=RRGGBB" entries, names in lowercase.
 */
class UserColors(private val prefs: Prefs) {
    private val _colors = MutableStateFlow(load())

    /** Lowercase username to 0xRRGGBB. */
    val colors: StateFlow<Map<String, Int>> = _colors

    private fun load(): Map<String, Int> =
        prefs.getStringList(KEY).orEmpty().mapNotNull { e ->
            val name = e.substringBefore('=', "").ifEmpty { return@mapNotNull null }
            val rgb = e.substringAfter('=').toIntOrNull(16) ?: return@mapNotNull null
            name to rgb
        }.toMap()

    /** Gives [username] the colour [rgb] (0xRRGGBB), or takes it away (null). */
    fun set(username: String, rgb: Int?) {
        val next = _colors.value.toMutableMap()
        if (rgb == null) next.remove(username.lowercase()) else next[username.lowercase()] = rgb and 0xFFFFFF
        _colors.value = next
        if (next.isEmpty()) prefs.remove(KEY)
        else prefs.setStringList(KEY, next.map { (k, v) -> "$k=%06X".format(v) })
    }

    private companion object {
        const val KEY = "userColors"
    }
}
