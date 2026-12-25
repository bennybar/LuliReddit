package com.bennybar.luli_for_reddit.core

import android.content.SharedPreferences
import com.bennybar.luli_for_reddit.auth.SessionManager
import com.bennybar.luli_for_reddit.core.storage.Prefs
import kotlinx.coroutines.flow.MutableSharedFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import sun.misc.Unsafe
import java.lang.reflect.Proxy

class BackupTest {
    // In-memory Android interface double; the production Prefs and Backup execute unchanged.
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

    @Test
    fun `the signed-in flag stays on its device`() {
        val from = prefs()
        from.setBool(SessionManager.HAS_ACCOUNT, true)
        from.setBool("hideRead", true)
        assertFalse(SessionManager.HAS_ACCOUNT in Backup.export(from))
        // A backup made before, with the flag in it.
        val to = prefs()
        assertEquals(1, Backup.import(to, """{"data":{"has_account":{"t":"b","v":true},"hideRead":{"t":"b","v":true}}}"""))
        assertNull(to.getBool(SessionManager.HAS_ACCOUNT))
        assertEquals(true, to.getBool("hideRead"))
    }

    @Test
    fun `a malformed entry is skipped and the rest restored`() {
        val to = prefs()
        val n = Backup.import(to, """{"data":{"a":{"t":"l","v":"not a list"},"b":{"t":{},"v":1},"c":{"t":"l","v":[["x"]]},"d":{"t":"s","v":"kept"}}}""")
        assertEquals(1, n)
        assertEquals("kept", to.getString("d"))
    }
}
