package com.bennybar.luli_for_reddit.feature.post

import com.bennybar.luli_for_reddit.core.arr
import com.bennybar.luli_for_reddit.core.parseJsonOrNull
import com.bennybar.luli_for_reddit.core.str
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.util.UUID

/**
 * One way to summarize a thread: a built-in [SummaryStyle] or one of the
 * user's own (Settings › AI › My prompts). [instruction] goes into the
 * summary's system prompt.
 */
data class SummaryPrompt(val id: String, val name: String, val instruction: String) {
    val builtIn: Boolean get() = id.startsWith(BUILT_IN)

    companion object {
        const val BUILT_IN = "builtin:"
    }
}

/**
 * The user's own summary prompts, kept in prefs as one JSON string
 * ([PREFS_KEY]) so backups carry them; [SELECTED_KEY] names the one in use
 * ("" = the built-in style at `aiSummaryStyle`).
 */
object SummaryPrompts {
    const val PREFS_KEY = "aiPrompts"
    const val SELECTED_KEY = "aiSummaryPrompt"

    val builtIns: List<SummaryPrompt> =
        SummaryStyle.entries.mapIndexed { i, s -> SummaryPrompt("${SummaryPrompt.BUILT_IN}$i", s.label, s.instruction) }

    /** The saved prompts; entries without a name or instruction, and repeats, are dropped. */
    fun parse(raw: String?): List<SummaryPrompt> {
        val seen = HashSet<String>()
        return (parseJsonOrNull(raw ?: return emptyList()).arr() ?: return emptyList()).mapNotNull { e ->
            val o = runCatching { e.jsonObject }.getOrNull() ?: return@mapNotNull null
            val id = o["id"].str()?.takeIf { it.isNotBlank() && !it.startsWith(SummaryPrompt.BUILT_IN) } ?: return@mapNotNull null
            val name = o["name"].str()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val instruction = o["instruction"].str()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            if (seen.add(id)) SummaryPrompt(id, name, instruction) else null
        }
    }

    fun encode(prompts: List<SummaryPrompt>): String = JsonArray(
        prompts.map { buildJsonObject { put("id", it.id); put("name", it.name); put("instruction", it.instruction) } },
    ).toString()

    /** The prompt summaries use: the selected own prompt, else the built-in style at [styleIndex]. */
    fun resolve(styleIndex: Int, selectedId: String, prompts: List<SummaryPrompt>): SummaryPrompt =
        prompts.firstOrNull { it.id == selectedId } ?: builtIns[styleIndex.coerceIn(0, builtIns.size - 1)]

    fun newId(): String = UUID.randomUUID().toString()

    /** [prompts] with [prompt] added, or replacing the one with its id. */
    fun upsert(prompts: List<SummaryPrompt>, prompt: SummaryPrompt): List<SummaryPrompt> =
        if (prompts.any { it.id == prompt.id }) prompts.map { if (it.id == prompt.id) prompt else it } else prompts + prompt
}
