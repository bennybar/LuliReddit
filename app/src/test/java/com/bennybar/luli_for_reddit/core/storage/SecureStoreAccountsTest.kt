package com.bennybar.luli_for_reddit.core.storage

import android.content.SharedPreferences
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.lang.reflect.Proxy
import sun.misc.Unsafe

/**
 * Moving an account from its API key to the website sign-in: the same username's
 * entry is replaced (its place in the list kept), so everything kept under the
 * username stays; another username is added beside it.
 */
class SecureStoreAccountsTest {
    // In-memory SharedPreferences in place of the encrypted file; SecureStore runs unchanged.
    private fun store(): SecureStore {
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
        val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
        val s = unsafe.allocateInstance(SecureStore::class.java) as SecureStore
        SecureStore::class.java.getDeclaredField("mutex").apply { isAccessible = true }.set(s, Mutex())
        SecureStore::class.java.getDeclaredField("prefs").apply { isAccessible = true }.set(s, sp)
        return s
    }

    // What SessionManager.loginWithWebSession does once Reddit confirms the cookies.
    private suspend fun SecureStore.webLogin(username: String) {
        saveWebSession(username, "reddit_session=x", "mh")
        upsertWebAccount(username, "reddit_session=x", "mh")
    }

    @Test fun theSameUsernameReplacesItsApiKeyLogin() = runBlocking {
        val s = store()
        s.saveCredentials("cid", "luli://oauth")
        s.upsertAccount("Alice", "rt-a")
        s.upsertAccount("Bob", "rt-b")
        s.saveTokens("at", "rt-a", 0)
        s.saveUsername("Alice")

        s.webLogin("Alice")

        assertEquals(listOf("Alice", "Bob"), s.accounts())
        assertEquals("web", s.accountMode("Alice"))
        assertEquals("web", s.authMode())
        assertEquals("Alice", s.username())
        assertNull(s.refreshToken())
        assertNull(s.accessToken())
        // Bob still signs in with the key: the Client ID stays for his token refreshes.
        assertEquals("oauth", s.accountMode("Bob"))
        assertEquals("cid", s.clientId())
        s.activateAccount("Bob")
        assertEquals("oauth", s.authMode())
        assertEquals("rt-b", s.refreshToken())
    }

    @Test fun anotherUsernameIsAddedAsANewAccount() = runBlocking {
        val s = store()
        s.upsertAccount("Alice", "rt-a")
        s.saveUsername("Alice")

        s.webLogin("Carol")

        assertEquals(listOf("Alice", "Carol"), s.accounts())
        assertEquals("oauth", s.accountMode("Alice"))
        assertEquals("web", s.accountMode("Carol"))
        assertEquals("Carol", s.username())
    }
}
