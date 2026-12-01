package com.bennybar.luli_for_reddit.feature.post

import android.content.SharedPreferences
import com.bennybar.luli_for_reddit.core.Backup
import com.bennybar.luli_for_reddit.core.storage.Prefs
import com.bennybar.luli_for_reddit.settings.SettingsStore
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import sun.misc.Unsafe
import java.lang.reflect.Proxy

class SummaryPromptsTest {
    // In-memory Android interface double; the production Prefs, store and Backup execute unchanged.
    private fun prefs(): Prefs {
        val data = mutableMapOf<String, Any?>()
        val editor = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences.Editor::class.java)) { proxy, method, args ->
            when {
                method.name.startsWith("put") -> { data[args!![0] as String] = args[1]; proxy }
                method.name == "remove" -> { data.remove(args!![0]); proxy }
                method.name == "clear" -> { data.clear(); proxy }
                method.name == "commit" -> true
                else -> null
            }
        }
        val sp = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
            when (method.name) {
                "contains" -> data.containsKey(args!![0])
                "getAll" -> data.toMap()
                "edit" -> editor
                else -> if (method.name.startsWith("get")) data[args!![0]] ?: args[1] else null
            }
        }
        val field = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }
        val p = (field.get(null) as Unsafe).allocateInstance(Prefs::class.java) as Prefs
        Prefs::class.java.getDeclaredField("sp").apply { isAccessible = true }.set(p, sp)
        Prefs::class.java.getDeclaredField("_changes").apply { isAccessible = true }.set(p, MutableSharedFlow<String>(extraBufferCapacity = 64))
        return p
    }

    private val pros = SummaryPrompt("a1", "Pros and cons", "List the arguments for and against.")

    @Test
    fun `prompts survive encode and parse, and bad entries are dropped`() {
        val list = listOf(pros, SummaryPrompt("b2", "Haiku", "Sum it up as a haiku."))
        assertEquals(list, SummaryPrompts.parse(SummaryPrompts.encode(list)))
        val messy = """[{"id":"a1","name":"Pros","instruction":"x"},{"id":"a1","name":"Dup","instruction":"y"},
            {"id":"","name":"No id","instruction":"z"},{"id":"c","name":"  ","instruction":"z"},{"id":"d","name":"No text"},
            {"id":"builtin:0","name":"Fake","instruction":"z"},"junk"]"""
        assertEquals(listOf(SummaryPrompt("a1", "Pros", "x")), SummaryPrompts.parse(messy))
        assertEquals(emptyList<SummaryPrompt>(), SummaryPrompts.parse(null))
        assertEquals(emptyList<SummaryPrompt>(), SummaryPrompts.parse("not json"))
    }

    @Test
    fun `the selected own prompt wins, else the built-in style`() {
        assertEquals(pros, SummaryPrompts.resolve(1, "a1", listOf(pros)))
        assertEquals("Key points", SummaryPrompts.resolve(1, "", listOf(pros)).name)
        assertEquals("a deleted prompt falls back", "TL;DR", SummaryPrompts.resolve(0, "gone", listOf(pros)).name)
        assertEquals("Explain like I'm 5", SummaryPrompts.resolve(99, "", emptyList()).name)
        assertTrue(SummaryPrompts.builtIns.all { it.builtIn })
    }

    @Test
    fun `upsert replaces by id or adds`() {
        val edited = pros.copy(name = "Pros & cons")
        assertEquals(listOf(edited), SummaryPrompts.upsert(listOf(pros), edited))
        assertEquals(listOf(pros, edited.copy(id = "z")), SummaryPrompts.upsert(listOf(pros), edited.copy(id = "z")))
    }

    @Test
    fun `settings keep prompts and selection, and deleting the one in use hands back to the built-in`() {
        val p = prefs()
        val store = SettingsStore(p)
        store.setAiPrompts(listOf(pros))
        store.setAiSummaryPrompt("a1")
        assertEquals("Pros and cons", SummaryPrompts.resolve(store.value.aiSummaryStyle, store.value.aiSummaryPrompt, store.value.aiPrompts).name)
        assertEquals(listOf(pros), SettingsStore(p).value.aiPrompts)
        store.setAiPrompts(emptyList())
        assertEquals("", store.value.aiSummaryPrompt)
        assertEquals("", SettingsStore(p).value.aiSummaryPrompt)
        store.setAiPrompts(listOf(pros))
        store.setAiSummaryPrompt("a1")
        store.setAiSummaryStyle(0)
        assertEquals("TL;DR", SummaryPrompts.resolve(store.value.aiSummaryStyle, store.value.aiSummaryPrompt, store.value.aiPrompts).name)
    }

    @Test
    fun `backups carry the prompts and the selection`() {
        val from = prefs()
        SettingsStore(from).apply {
            setAiPrompts(listOf(pros))
            setAiSummaryPrompt("a1")
        }
        val to = prefs()
        Backup.import(to, Backup.export(from))
        val restored = SettingsStore(to).value
        assertEquals(listOf(pros), restored.aiPrompts)
        assertEquals("a1", restored.aiSummaryPrompt)
    }
}
