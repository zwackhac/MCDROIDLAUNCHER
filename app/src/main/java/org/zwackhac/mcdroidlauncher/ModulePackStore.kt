package org.zwackhac.mcdroidlauncher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Private catalog for generated in-game .mcaddon files.
 *
 * "Stored" means the pack is kept by MCDROID and can be exported again.
 * It does not claim that Minecraft has imported or activated the pack.
 */
object ModulePackStore {
    private const val PREFS = "mcdroid_ingame_module_store"
    private const val INDEX = "items"
    private const val MAX_BYTES = 64L * 1024L * 1024L

    data class Item(
        val id: String,
        val name: String,
        val file: File,
        val bytes: Long
    )

    @Synchronized
    fun add(context: Context, source: File, displayName: String = source.name): Item {
        require(source.isFile) { "Generated module file is missing." }
        require(source.length() in 1..MAX_BYTES) { "Module pack must be between 1 byte and 64 MB." }
        val id = UUID.randomUUID().toString()
        val directory = File(context.filesDir, "ingame-modules").apply { mkdirs() }
        val destination = File(directory, "$id.mcaddon")
        source.inputStream().use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
        val safeName = displayName.trim().take(100).ifBlank { "MCDROID module.mcaddon" }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        index.put(JSONObject().put("id", id).put("name", safeName).put("bytes", destination.length()))
        if (!prefs.edit().putString(INDEX, index.toString()).commit()) {
            destination.delete()
            throw IllegalStateException("Could not save module catalog.")
        }
        return Item(id, safeName, destination, destination.length())
    }

    @Synchronized
    fun list(context: Context): List<Item> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        val directory = File(context.filesDir, "ingame-modules")
        return buildList {
            for (i in 0 until index.length()) {
                val entry = index.optJSONObject(i) ?: continue
                val id = entry.optString("id")
                if (!id.matches(Regex("[0-9a-fA-F-]{36}"))) continue
                val file = File(directory, "$id.mcaddon")
                if (!file.isFile) continue
                add(Item(id, entry.optString("name", "MCDROID module.mcaddon"), file, file.length()))
            }
        }
    }

    @Synchronized
    fun remove(context: Context, id: String): Boolean {
        if (!id.matches(Regex("[0-9a-fA-F-]{36}"))) return false
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        val kept = JSONArray()
        var found = false
        for (i in 0 until index.length()) {
            val entry = index.optJSONObject(i) ?: continue
            if (entry.optString("id") == id) found = true else kept.put(entry)
        }
        if (!found) return false
        check(prefs.edit().putString(INDEX, kept.toString()).commit()) {
            "Could not update module catalog."
        }
        File(File(context.filesDir, "ingame-modules"), "$id.mcaddon").delete()
        return true
    }
}
