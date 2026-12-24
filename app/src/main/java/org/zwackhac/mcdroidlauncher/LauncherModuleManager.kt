package org.zwackhac.mcdroidlauncher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Declarative modules for MCDROID-owned settings only.
 * Module files are JSON manifests; no executable code, native libraries,
 * Minecraft files, or process memory are loaded or modified.
 */
object LauncherModuleManager {
    private const val PREFS = "mcdroid_module_manager"
    private const val INDEX = "module_index"
    private const val TARGET = "mcdroid_launcher_settings"
    private const val BASELINE = "module_baseline"

    data class Module(
        val id: String,
        val name: String,
        val version: String,
        val description: String,
        val enabled: Boolean,
        val file: File
    )

    @Synchronized
    fun install(context: Context, raw: String): Module {
        require(raw.length <= 65536) { "Module JSON exceeds 64 KB." }
        val json = JSONObject(raw)
        val manifest = json.optJSONObject("manifest")
            ?: throw IllegalArgumentException("Missing manifest object.")
        val name = manifest.optString("name").trim()
        val version = manifest.optString("version", "1.0.0").trim()
        val description = manifest.optString("description", "").take(240)
        require(name.isNotBlank() && name.length <= 80) { "Module name must be 1–80 characters." }
        require(version.matches(Regex("[0-9A-Za-z.+_-]{1,32}"))) { "Invalid module version." }
        val settings = json.optJSONObject("settings")
            ?: throw IllegalArgumentException("Missing settings object.")
        validateSettings(settings)
        val id = UUID.randomUUID().toString()
        val dir = File(context.filesDir, "modules").apply { mkdirs() }
        val file = File(dir, "$id.json")
        file.writeText(json.toString(2), Charsets.UTF_8)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        index.put(JSONObject().apply {
            put("id", id); put("name", name); put("version", version)
            put("description", description); put("enabled", false)
        })
        if (!prefs.edit().putString(INDEX, index.toString()).commit()) {
            file.delete()
            throw IllegalStateException("Could not save module index.")
        }
        return Module(id, name, version, description, false, file)
    }

    @Synchronized
    fun list(context: Context): List<Module> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        val result = mutableListOf<Module>()
        for (i in 0 until index.length()) {
            val item = index.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val file = File(File(context.filesDir, "modules"), "$id.json")
            if (id.isBlank() || !file.isFile) continue
            result.add(Module(
                id, item.optString("name", "Unnamed module"),
                item.optString("version", "1.0.0"),
                item.optString("description", ""),
                item.optBoolean("enabled", false), file
            ))
        }
        return result
    }

    @Synchronized
    fun setEnabled(context: Context, id: String, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        var found = false
        for (i in 0 until index.length()) {
            val item = index.optJSONObject(i) ?: continue
            if (item.optString("id") == id) {
                item.put("enabled", enabled)
                found = true
                break
            }
        }
        require(found) { "Module not found." }
        check(prefs.edit().putString(INDEX, index.toString()).commit()) {
            "Could not update module state."
        }
        recompute(context)
    }

    @Synchronized
    fun remove(context: Context, id: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        val kept = JSONArray()
        var removed = false
        for (i in 0 until index.length()) {
            val item = index.optJSONObject(i) ?: continue
            if (item.optString("id") == id) removed = true else kept.put(item)
        }
        if (!removed) return false
        check(prefs.edit().putString(INDEX, kept.toString()).commit()) {
            "Could not update module index."
        }
        File(File(context.filesDir, "modules"), "$id.json").delete()
        recompute(context)
        return true
    }

    @Synchronized
    private fun recompute(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val target = context.getSharedPreferences(TARGET, Context.MODE_PRIVATE)
        val modules = list(context)
        val baselineRaw = prefs.getString(BASELINE, null)
        val baseline = if (baselineRaw == null) JSONObject() else JSONObject(baselineRaw)
        // Capture original values for newly encountered keys before overlays are applied.
        val currentValues = target.all
        for (module in modules) {
            val settings = JSONObject(module.file.readText()).getJSONObject("settings")
            val keys = settings.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (!baseline.has(key)) {
                    baseline.put(key, encodeValue(currentValues[key], currentValues.containsKey(key)))
                }
            }
        }
        check(prefs.edit().putString(BASELINE, baseline.toString()).commit()) {
            "Could not save module baseline."
        }

        val editor = target.edit()
        val baselineKeys = baseline.keys()
        while (baselineKeys.hasNext()) {
            val key = baselineKeys.next()
            restoreValue(editor, key, baseline.getJSONObject(key))
        }
        for (module in modules.filter { it.enabled }) {
            val settings = JSONObject(module.file.readText()).getJSONObject("settings")
            val keys = settings.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                putValue(editor, key, settings.get(key))
            }
        }
        check(editor.commit()) { "Could not apply module settings." }

        if (modules.none { it.enabled }) {
            prefs.edit().remove(BASELINE).commit()
        }
    }

    private fun validateSettings(settings: JSONObject) {
        require(settings.length() in 1..64) { "A module must define 1–64 settings." }
        val keys = settings.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            require(key == "ui.compact_mode" || key == "ui.accent_color") {
                "Unsupported module setting: $key. Supported: ui.compact_mode, ui.accent_color."
            }
            val value = settings.get(key)
            when (key) {
                "ui.compact_mode" -> require(value is Boolean) {
                    "ui.compact_mode must be true or false."
                }
                "ui.accent_color" -> require(value is String && value.matches(Regex("#[0-9A-Fa-f]{6}"))) {
                    "ui.accent_color must be a hex color such as #33AAFF."
                }
            }
        }
    }

    private fun encodeValue(value: Any?, exists: Boolean): JSONObject =
        JSONObject().put("exists", exists).apply {
            if (exists) {
                when (value) {
                    is Boolean -> put("type", "boolean").put("value", value)
                    is Int -> put("type", "int").put("value", value)
                    is Long -> put("type", "long").put("value", value)
                    is Float -> put("type", "float").put("value", value.toDouble())
                    is String -> put("type", "string").put("value", value)
                    else -> put("type", "remove")
                }
            }
        }

    private fun restoreValue(editor: android.content.SharedPreferences.Editor, key: String, saved: JSONObject) {
        if (!saved.optBoolean("exists", false)) { editor.remove(key); return }
        when (saved.optString("type")) {
            "boolean" -> editor.putBoolean(key, saved.getBoolean("value"))
            "int" -> editor.putInt(key, saved.getInt("value"))
            "long" -> editor.putLong(key, saved.getLong("value"))
            "float" -> editor.putFloat(key, saved.getDouble("value").toFloat())
            "string" -> editor.putString(key, saved.getString("value"))
            else -> editor.remove(key)
        }
    }

    private fun putValue(editor: android.content.SharedPreferences.Editor, key: String, value: Any) {
        when (value) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Number -> editor.putFloat(key, value.toFloat())
            is String -> editor.putString(key, value)
        }
    }
}
