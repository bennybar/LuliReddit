package com.bennybar.luli_for_reddit.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.post.SummaryPrompt
import com.bennybar.luli_for_reddit.feature.post.SummaryPrompts
import com.bennybar.luli_for_reddit.ui.Overlays

private const val NEW_PROMPT = "\u0000new"
private const val COPY_BUILT_IN = "\u0000copy"

/** What the prompt editor returned. */
private sealed interface PromptResult {
    data class Save(val name: String, val instruction: String) : PromptResult
    data object Delete : PromptResult
}

/**
 * Settings › AI › Summary style: the built-in styles, the user's own prompts
 * and "New prompt…" (a custom style written there and then).
 */
internal suspend fun pickSummaryStyle() {
    val s = app.settings.value
    val current = SummaryPrompts.resolve(s.aiSummaryStyle, s.aiSummaryPrompt, s.aiPrompts).id
    val options = SummaryPrompts.builtIns.map { PickOption(it.id, it.name) } +
        s.aiPrompts.map { PickOption(it.id, it.name, "Your prompt") } +
        PickOption(NEW_PROMPT, "New prompt…", "Write your own instructions", Icons.Rounded.Add)
    when (val picked = pickOption(options, current) ?: return) {
        NEW_PROMPT -> newPrompt(select = true)
        else -> if (picked.startsWith(SummaryPrompt.BUILT_IN)) {
            app.settings.setAiSummaryStyle(picked.removePrefix(SummaryPrompt.BUILT_IN).toInt())
        } else {
            app.settings.setAiSummaryPrompt(picked)
        }
    }
}

/** Settings › AI › My prompts: add, edit, delete, or start from a copy of a built-in style. */
internal suspend fun manageMyPrompts() {
    while (true) {
        val prompts = app.settings.value.aiPrompts
        val options = prompts.map { PickOption(it.id, it.name, it.instruction.take(80), Icons.Rounded.Edit) } +
            PickOption(NEW_PROMPT, "New prompt…", null, Icons.Rounded.Add) +
            PickOption(COPY_BUILT_IN, "Copy a built-in style…", "Start from TL;DR, Key points…", Icons.Rounded.ContentCopy)
        when (val picked = pickOption(options, null) ?: return) {
            NEW_PROMPT -> newPrompt(select = false)
            COPY_BUILT_IN -> {
                val id = pickOption(SummaryPrompts.builtIns.map { PickOption(it.id, it.name, it.instruction.take(80)) }, null) ?: continue
                val base = SummaryPrompts.builtIns.first { it.id == id }
                newPrompt(select = false, name = "${base.name} (mine)", instruction = base.instruction)
            }
            else -> {
                val prompt = prompts.firstOrNull { it.id == picked } ?: continue
                when (val r = promptDialog("Edit prompt", prompt.name, prompt.instruction, deletable = true)) {
                    is PromptResult.Save -> app.settings.setAiPrompts(
                        SummaryPrompts.upsert(prompts, prompt.copy(name = r.name, instruction = r.instruction)),
                    )
                    PromptResult.Delete -> app.settings.setAiPrompts(prompts.filter { it.id != prompt.id })
                    null -> {}
                }
            }
        }
    }
}

private suspend fun newPrompt(select: Boolean, name: String = "", instruction: String = "") {
    val r = promptDialog("New prompt", name, instruction, deletable = false) as? PromptResult.Save ?: return
    val prompt = SummaryPrompt(SummaryPrompts.newId(), r.name, r.instruction)
    app.settings.setAiPrompts(app.settings.value.aiPrompts + prompt)
    if (select) app.settings.setAiSummaryPrompt(prompt.id)
}

/** A prompt's name and instructions. Save needs both. */
private suspend fun promptDialog(title: String, name: String, instruction: String, deletable: Boolean): PromptResult? =
    Overlays.show<PromptResult> { done ->
        var n by remember { mutableStateOf(name) }
        var i by remember { mutableStateOf(instruction) }
        val colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)
        AlertDialog(
            onDismissRequest = { done(null) },
            icon = { androidx.compose.material3.Icon(Icons.Rounded.AutoAwesome, null) },
            title = { Text(title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextField(
                        value = n, onValueChange = { n = it }, singleLine = true,
                        label = { Text("Name") }, placeholder = { Text("e.g. Pros and cons") },
                        shape = RoundedCornerShape(18.dp), colors = colors, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    TextField(
                        value = i, onValueChange = { i = it }, minLines = 4, maxLines = 10,
                        label = { Text("Instructions") },
                        placeholder = { Text("e.g. List the main arguments for and against, then a one-line verdict.") },
                        shape = RoundedCornerShape(18.dp), colors = colors,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Told to the AI with each summary, after \"You summarize Reddit threads accurately and neutrally\". " +
                            "The summary language setting still applies.",
                        fontSize = 12.sp,
                    )
                }
            },
            dismissButton = {
                Row {
                    if (deletable) TextButton(onClick = { done(PromptResult.Delete) }, shapes = ButtonDefaults.shapes()) { Text("Delete") }
                    TextButton(onClick = { done(null) }, shapes = ButtonDefaults.shapes()) { Text("Cancel") }
                }
            },
            confirmButton = {
                Button(
                    onClick = { done(PromptResult.Save(n.trim(), i.trim())) },
                    enabled = n.isNotBlank() && i.isNotBlank(),
                    shapes = ButtonDefaults.shapes(),
                ) { Text("Save") }
            },
        )
    }
