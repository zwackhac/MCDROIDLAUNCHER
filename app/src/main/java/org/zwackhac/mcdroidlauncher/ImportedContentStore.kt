package org.zwackhac.mcdroidlauncher

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Keeps private, app-owned copies of imported Bedrock packages and a small index.
 * It does not edit Minecraft data or install content silently.
 */
object ImportedContentStore {
    private const val PREFS = "mcdroid_content_library"
    private const val INDEX = "items"
    private const val MAX_BYTES = 268435456L

    data class Item(
        val id: String,
        val name: String,
        val kind: String,
        val bytes: Long,
        val file: File
    )

    @Synchronized
    fun add(context: Context, uri: Uri, displayName: String, kind: String): Item {
        require(kind == "ADD-ON" || kind == "WORLD") { "Unsupported content type." }
        val directory = File(context.filesDir, "content-library").apply { mkdirs() }
        val id = UUID.randomUUID().toString()
        val safeName = displayName.substringAfterLast('/').take(120).ifBlank { "content.package" }
        val destination = File(directory, "$id.pkg")
        var total = 0L
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Cannot read selected file.")
            input.use { source ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_BYTES) { "Package is larger than 256 MB." }
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
            require(total > 0) { "Selected package is empty." }
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
            index.put(JSONObject().apply {
                put("id", id)
                put("name", safeName)
                put("kind", kind)
                put("bytes", total)
                put("addedAt", System.currentTimeMillis())
            })
            check(prefs.edit().putString(INDEX, index.toString()).commit()) {
                "Could not save library index."
            }
            return Item(id, safeName, kind, total, destination)
        } catch (e: Exception) {
            destination.delete()
            throw e
        }
    }

    @Synchronized
    fun list(context: Context): List<Item> {
        val directory = File(context.filesDir, "content-library")
        val index = JSONArray(
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(INDEX, "[]") ?: "[]"
        )
        val result = mutableListOf<Item>()
        for (i in 0 until index.length()) {
            val row = index.optJSONObject(i) ?: continue
            val id = row.optString("id")
            val file = File(directory, "$id.pkg")
            if (id.isNotBlank() && file.isFile) {
                result.add(Item(
                    id,
                    row.optString("name", "Package"),
                    row.optString("kind", "CONTENT"),
                    row.optLong("bytes", file.length()),
                    file
                ))
            }
        }
        return result
    }

    @Synchronized
    fun remove(context: Context, id: String): Boolean {
        require(id.matches(Regex("[a-f0-9-]{36}"))) { "Invalid library item." }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val index = JSONArray(prefs.getString(INDEX, "[]") ?: "[]")
        val next = JSONArray()
        var found = false
        for (i in 0 until index.length()) {
            val row = index.optJSONObject(i) ?: continue
            if (row.optString("id") == id) found = true else next.put(row)
        }
        if (!found) return false
        File(File(context.filesDir, "content-library"), "$id.pkg").delete()
        return prefs.edit().putString(INDEX, next.toString()).commit()
    }
}
