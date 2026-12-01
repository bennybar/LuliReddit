package com.bennybar.luli_for_reddit.core

import java.io.File
import java.security.MessageDigest

/**
 * Translations already made, so reopening a thread shows them at once and
 * DeepL, Azure or the AI key aren't asked (and paid) again. Keyed by the
 * service that made it, the target language and the source text (hashed).
 * A small in-memory LRU over a disk LRU of one file per text, capped at
 * [maxBytes] (the least recently used go first). Settings › Translation ›
 * Clear translation cache empties it.
 */
class TranslationCache(
    private val dir: File,
    private val maxBytes: Long = 10L shl 20,
    private val memoryEntries: Int = 500,
) {
    private val memory = object : LinkedHashMap<String, String>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > memoryEntries
    }
    private var diskBytes = -1L // read from disk on first use

    @Synchronized
    fun get(service: String, to: String, text: String): String? {
        val k = key(service, to, text)
        memory[k]?.let { return it }
        val file = File(dir, k)
        if (!file.isFile) return null
        val value = runCatching { file.readText() }.getOrNull() ?: return null
        // The modification date is the last use: what the size cap evicts by.
        file.setLastModified(System.currentTimeMillis())
        memory[k] = value
        return value
    }

    @Synchronized
    fun put(service: String, to: String, text: String, translation: String) {
        val k = key(service, to, text)
        memory[k] = translation
        if (!dir.isDirectory && !dir.mkdirs()) return
        val file = File(dir, k)
        val current = bytes() // counted before this write, so it isn't counted twice
        val before = if (file.isFile) file.length() else 0L
        if (runCatching { file.writeText(translation) }.isFailure) return
        diskBytes = current - before + file.length()
        if (diskBytes > maxBytes) trim()
    }

    /** The disk cache's size in bytes. */
    @Synchronized
    fun bytes(): Long {
        if (diskBytes < 0) diskBytes = dir.listFiles()?.sumOf { it.length() } ?: 0L
        return diskBytes
    }

    @Synchronized
    fun clear() {
        memory.clear()
        dir.listFiles()?.forEach { it.delete() }
        diskBytes = 0
    }

    // Down to 80% of the cap, least recently used first, so it isn't redone on every put.
    private fun trim() {
        val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        for (f in files) {
            if (total <= maxBytes * 8 / 10) break
            total -= f.length()
            memory.remove(f.name)
            f.delete()
        }
        diskBytes = total
    }

    companion object {
        fun key(service: String, to: String, text: String): String =
            MessageDigest.getInstance("SHA-256").digest("$service\u0000$to\u0000$text".toByteArray())
                .joinToString("") { "%02x".format(it) }
    }
}
