package com.bennybar.luli_for_reddit.core

import com.bennybar.luli_for_reddit.auth.SessionManager
import com.bennybar.luli_for_reddit.core.storage.Prefs
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Exports / imports all local prefs — settings, the on-device For You model,
 * history, mutes, content filters, etc. Same file format as the Flutter
 * build, so backups move between them. API credentials and tokens live in
 * secure storage and are intentionally NOT included.
 */
object Backup {
    // The backup folder (#116) is a permission on this device only, and has_account
    // says an account is signed in on it.
    private fun skip(key: String) =
        key.startsWith("draft_") || key.startsWith("__") || key == "backupFolderUri" || key == SessionManager.HAS_ACCOUNT

    fun export(p: Prefs): String {
        val data = buildJsonObject {
            for ((k, v) in p.all()) {
                if (skip(k)) continue
                when (v) {
                    is Boolean -> put(k, buildJsonObject { put("t", "b"); put("v", v) })
                    is Long -> put(k, buildJsonObject { put("t", "i"); put("v", v) })
                    is Double -> put(k, buildJsonObject { put("t", "d"); put("v", v) })
                    is String -> put(k, buildJsonObject { put("t", "s"); put("v", v) })
                    is List<*> -> put(k, buildJsonObject {
                        put("t", "l"); put("v", JsonArray(v.map { JsonPrimitive(it.toString()) }))
                    })
                }
            }
        }
        val root = buildJsonObject {
            put("app", "ilay_for_reddit")
            put("version", 1)
            put("data", data)
        }
        return PrettyJson.encodeToString(JsonElement.serializer(), root)
    }

    /** Restores from a backup [json] string. Returns the number of keys written. */
    fun import(p: Prefs, json: String): Int {
        val decoded = runCatching { AppJson.parseToJsonElement(json).jsonObject }.getOrNull()
        val data = decoded?.get("data") as? kotlinx.serialization.json.JsonObject
            ?: throw IllegalArgumentException("Not a valid Ilay backup file.")
        var n = 0
        for ((key, m) in data) {
            if (key == SessionManager.HAS_ACCOUNT) continue // older backups have it
            val o = m as? kotlinx.serialization.json.JsonObject ?: continue
            val v = o["v"] ?: continue
            // A malformed entry is skipped, never thrown on: that left the restore half-written.
            when ((o["t"] as? JsonPrimitive)?.content) {
                "b" -> v.bool()?.let { p.setBool(key, it); n++ }
                "i" -> v.long()?.let { p.setLong(key, it); n++ }
                "d" -> v.double()?.let { p.setDouble(key, it); n++ }
                "s" -> v.str()?.let { p.setString(key, it); n++ }
                "l" -> (v as? JsonArray)?.takeIf { list -> list.all { it is JsonPrimitive } }
                    ?.let { list -> p.setStringList(key, list.map { it.jsonPrimitive.content }); n++ }
            }
        }
        return n
    }

    private val PrettyJson = kotlinx.serialization.json.Json { prettyPrint = true; prettyPrintIndent = "  " }
}
