package com.bennybar.luli_for_reddit.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TranslateTest {
    @Test
    fun `batches keep order and respect both limits`() {
        val texts = listOf("aaaa", "bb", "cccccc", "d", "ee")
        assertEquals(listOf(listOf("aaaa", "bb"), listOf("cccccc"), listOf("d", "ee")), Translate.batches(texts, 6, 10))
        assertEquals(listOf(listOf("aaaa", "bb"), listOf("cccccc", "d"), listOf("ee")), Translate.batches(texts, 100, 2))
        // A text longer than the limit goes alone.
        assertEquals(listOf(listOf("aaaa"), listOf("bb")), Translate.batches(listOf("aaaa", "bb"), 3, 10))
    }

    @Test
    fun `old Java language codes become the usual ones`() {
        assertEquals("he", Translate.norm("iw"))
        assertEquals("id", Translate.norm("in"))
        assertEquals("de", Translate.norm("de"))
    }

    @Test
    fun `typed language codes come out in their usual form, or are refused`() {
        assertEquals("pt-BR", Translate.normalizeLanguageCode(" pt_br "))
        assertEquals("yue", Translate.normalizeLanguageCode("YUE"))
        assertEquals("zh-Hant", Translate.normalizeLanguageCode("zh-hant"))
        assertEquals("zh-Hant-TW", Translate.normalizeLanguageCode("zh-HANT-tw"))
        assertEquals("es-419", Translate.normalizeLanguageCode("es-419"))
        assertEquals("he", Translate.normalizeLanguageCode("iw"))
        for (bad in listOf("", "p", "port", "pt-", "pt-B", "pt-BR-x", "pt-BR-Latn", "1a", "en US", "en-Latn-Latn", "פו")) {
            assertEquals(bad, null, Translate.normalizeLanguageCode(bad))
        }
    }

    @Test
    fun `language names keep a region, and an unknown code shows as itself`() {
        assertEquals("Portuguese (Brazil)", Translate.englishName("pt-BR"))
        assertEquals("German", Translate.englishName("de"))
        assertEquals("qq", Translate.englishName("qq"))
    }
}
