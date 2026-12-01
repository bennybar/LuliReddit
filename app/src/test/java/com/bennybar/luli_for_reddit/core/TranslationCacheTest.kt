package com.bennybar.luli_for_reddit.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class TranslationCacheTest {
    private fun dir(): File = Files.createTempDirectory("tc").toFile()

    @Test
    fun `a translation comes back by service, language and text, from memory or disk`() {
        val d = dir()
        val cache = TranslationCache(d)
        assertNull(cache.get("deepl", "de", "Hello"))
        cache.put("deepl", "de", "Hello", "Hallo")
        assertEquals("Hallo", cache.get("deepl", "de", "Hello"))
        assertNull("another service", cache.get("azure", "de", "Hello"))
        assertNull("another language", cache.get("deepl", "fr", "Hello"))
        assertNull("another text", cache.get("deepl", "de", "Hello!"))
        // A new cache (the app restarted) reads it from disk.
        assertEquals("Hallo", TranslationCache(d).get("deepl", "de", "Hello"))
    }

    @Test
    fun `keys don't run into each other`() {
        assertNotEquals(TranslationCache.key("a", "bc", "d"), TranslationCache.key("ab", "c", "d"))
        assertEquals(64, TranslationCache.key("deepl", "de", "x").length)
    }

    @Test
    fun `over the cap, the least recently used go first`() {
        val d = dir()
        val cache = TranslationCache(d, maxBytes = 30)
        cache.put("s", "de", "one", "1111111111") // 10 bytes
        Thread.sleep(20)
        cache.put("s", "de", "two", "2222222222")
        Thread.sleep(20)
        assertEquals("1111111111", TranslationCache(d).get("s", "de", "one")) // used again: now the newest
        Thread.sleep(20)
        cache.put("s", "de", "three", "3333333333")
        Thread.sleep(20)
        cache.put("s", "de", "four", "4444444444") // 40 > 30: down to 80% (24)
        val fresh = TranslationCache(d)
        assertNull("the least recently used", fresh.get("s", "de", "two"))
        assertNull(fresh.get("s", "de", "one"))
        assertEquals("4444444444", fresh.get("s", "de", "four"))
        assertTrue(cache.bytes() <= 30)
    }

    @Test
    fun `clear empties memory and disk`() {
        val d = dir()
        val cache = TranslationCache(d)
        cache.put("s", "de", "a", "b")
        assertTrue(cache.bytes() > 0)
        cache.clear()
        assertNull(cache.get("s", "de", "a"))
        assertEquals(0L, cache.bytes())
        assertNull(TranslationCache(d).get("s", "de", "a"))
    }
}
