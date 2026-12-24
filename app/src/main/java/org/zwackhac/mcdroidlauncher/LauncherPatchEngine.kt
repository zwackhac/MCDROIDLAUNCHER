package org.zwackhac.mcdroidlauncher

import android.content.Context
import org.json.JSONObject
import java.util.UUID

/**
 * Applies reversible settings patches to MCDROID-owned preferences only.
 * It never opens or modifies Minecraft APKs, native libraries, or game memory.
 */
object LauncherPatchEngine {
    private const val PREFS = "mcdroid_patch_engine"
    private const val ACTIVE = "active_patch"
    private const val BACKUP = "backup_values"

    data class PatchResult(val id: String, val changedKeys: List<String>)

    fun apply(context: Context, patch: JSONObject): PatchResult {
        val name = patch.optString("name", "Unnamed launcher patch")
        val values = patch.optJSONObject("settings")
            ?: throw IllegalArgumentException("Patch must contain a settings object.")
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val target = context.getSharedPreferences("mcdroid_launcher_settings", Context.MODE_PRIVATE)
        val backup = JSONObject()
        val editor = target.edit()
        val changed = mutableListOf<String>()

        val keys = values.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            require(key.matches(Regex("[a-zA-Z0-9_.-]{1,64}"))) { "Invalid setting key: $key" }
            if (target.contains(key)) {
                backup.put(key, target.all[key])
            } else {
                backup.put(key, JSONObject.NULL)
            }
            when (val value = values.get(key)) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Number -> editor.putFloat(key, value.toFloat())
                is String -> editor.putString(key, value)
                else -> throw IllegalArgumentException("Unsupported value for $key")
            }
            changed.add(key)
        }
        require(changed.isNotEmpty()) { "Patch has no settings." }

        val id = UUID.randomUUID().toString()
        prefs.edit()
            .putString(BACKUP, backup.toString())
            .putString(ACTIVE, id)
            .putString("active_name", name)
            .apply()
        editor.apply()
        return PatchResult(id, changed)
    }

    fun rollback(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(BACKUP, null) ?: return false
        val backup = JSONObject(raw)
        val target = context.getSharedPreferences("mcdroid_launcher_settings", Context.MODE_PRIVATE)
        val editor = target.edit()
        val keys = backup.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = backup.get(key)
            if (value == JSONObject.NULL) editor.remove(key) else when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Number -> editor.putFloat(key, value.toFloat())
                is String -> editor.putString(key, value)
                else -> editor.remove(key)
            }
        }
        editor.apply()
        prefs.edit().remove(BACKUP).remove(ACTIVE).remove("active_name").apply()
        return true
    }

    fun activePatchName(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("active_name", null)
}
