package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Settings › Feed › Feed activity (#470): when the frontpage loaded, what started it and what
 * came back (counts only, no post titles), so a "the feed didn't refresh" report shows which
 * step didn't happen. The last [MAX] lines, newest first, kept in a file across restarts.
 */
object FeedLog {
    private const val MAX = 300
    private val file get() = File(app.context.filesDir, "feed_log.txt")
    private val time = DateTimeFormatter.ofPattern("MMM d HH:mm:ss")
    private val _lines = MutableStateFlow<List<String>>(emptyList())
    val lines: StateFlow<List<String>> = _lines
    private var loaded = false
    // One at a time, in order: the saved lines are read before the first write replaces the file.
    private val io = Dispatchers.IO.limitedParallelism(1)

    private fun load() {
        if (loaded) return
        loaded = true
        app.scope.launch(io) {
            val saved = runCatching { file.readLines() }.getOrDefault(emptyList())
            _lines.update { (it + saved).take(MAX) }
        }
    }

    fun add(text: String) {
        load()
        _lines.update { (listOf("${LocalDateTime.now().format(time)}  $text") + it).take(MAX) }
        save()
    }

    fun clear() {
        load()
        // After the saved lines are in, or they'd come back.
        app.scope.launch(io) {
            _lines.value = emptyList()
            runCatching { file.writeText("") }
        }
    }

    /** Opening the screen shows what's saved even before the feed logged anything this run. */
    fun open() = load()

    private fun save() {
        app.scope.launch(io) { runCatching { file.writeText(_lines.value.joinToString("\n")) } }
    }
}
