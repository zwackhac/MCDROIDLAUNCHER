package org.zwackhac.mcdroidlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import java.util.zip.ZipInputStream

/** Independent feature pages for Mods, Worlds, Accounts, Modules and Patch tools. */
class FeatureSectionActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private val pickPackage = 710
    private val exportPackage = 711
    private var pendingExport: ImportedContentStore.Item? = null
    private var section = "mods"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        section = intent.getStringExtra("section") ?: "mods"
        window.statusBarColor = Color.rgb(7, 13, 25)
        window.navigationBarColor = Color.rgb(7, 13, 25)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            setBackgroundColor(Color.rgb(7, 13, 25))
        }
        setContentView(root)
        render()
    }

    private fun render() {
        root.removeAllViews()
        val title = when (section) {
            "mods" -> "MOD MANAGER"
            "worlds" -> "WORLD IMPORT"
            "account" -> "ACCOUNT MANAGER"
            "modules" -> "MODULE CENTER"
            "patches" -> "PATCH ENGINE"
            "settings" -> "SETTINGS"
            else -> "MCDROID"
        }
        root.addView(text("MCDROID  /  $title", 22, Color.WHITE, true))
        root.addView(text("SEPARATE FEATURE WORKSPACE", 10, Color.CYAN, true))
        when (section) {
            "mods" -> {
                addButton("IMPORT .MCPACK / .MCADDON") { pick("ADD-ON") }
                addButton("MOD LIBRARY") { showLibrary("ADD-ON") }
                addButton("VALIDATE ADD-ON ARCHIVE") { pick("ADD-ON") }
                addButton("OPEN MODULE BUILDER") { openLegacyTools() }
            }
            "worlds" -> {
                addButton("IMPORT .MCWORLD") { pick("WORLD") }
                addButton("WORLD LIBRARY") { showLibrary("WORLD") }
            }
            "account" -> {
                root.addView(text(
                    "Microsoft / Xbox sign-in is not connected yet. This page does not collect passwords. " +
                    "A real sign-in flow needs a registered Microsoft identity app and secure token storage.",
                    14, Color.LTGRAY, false
                ))
                addButton("ACCOUNT SETUP INFO") {
                    status.text = "Account connection is not implemented. No credentials were collected."
                }
            }
            "modules" -> {
                root.addView(text(
                    "Launcher modules and in-game add-on modules are different systems. " +
                    "This workspace opens the existing module tools; it does not silently activate packs in Minecraft.",
                    14, Color.LTGRAY, false
                ))
                addButton("OPEN MODULE BUILDER / MANAGER") { openLegacyTools() }
            }
            "patches" -> {
                root.addView(text(
                    "Patch tools in this build modify MCDROID-owned settings only. " +
                    "They do not patch Minecraft APK files or bypass app integrity checks.",
                    14, Color.LTGRAY, false
                ))
                addButton("OPEN PATCH TOOLS") { openLegacyTools() }
            }
            "settings" -> {
                root.addView(text("Launcher display and app preferences.", 14, Color.LTGRAY, false))
                addButton("COMPACT MODE") {
                    val prefs = getSharedPreferences("mcdroid_launcher_settings", MODE_PRIVATE)
                    val next = !prefs.getBoolean("ui.compact_mode", false)
                    prefs.edit().putBoolean("ui.compact_mode", next).apply()
                    status.text = if (next) "Compact mode enabled." else "Compact mode disabled."
                }
            }
        }
        status = text("Ready.", 12, Color.LTGRAY, false)
        status.setPadding(0, dp(14), 0, dp(8))
        root.addView(status)
        addButton("BACK TO HOME") { finish() }
    }

    private fun pick(kind: String) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/octet-stream", "application/zip"))
        }
        intent.putExtra("mcdroid_content_kind", kind)
        startActivityForResult(intent, pickPackage)
    }

    @Deprecated("Legacy activity result for current launcher compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        if (requestCode == exportPackage) {
            exportPending(uri)
            return
        }
        if (requestCode != pickPackage) return
        val kind = if (section == "worlds") "WORLD" else "ADD-ON"
        val name = displayName(uri)
        val ext = name.substringAfterLast('.', "").lowercase()
        val validExtension = if (kind == "WORLD") ext == "mcworld" else ext == "mcpack" || ext == "mcaddon"
        if (!validExtension) {
            status.text = "Wrong file type: $name"
            return
        }
        val problem = validate(uri, kind, ext)
        if (problem != null) {
            status.text = problem
            return
        }
        val item = try {
            ImportedContentStore.add(this, uri, name, kind)
        } catch (e: Exception) {
            status.text = "Could not save import copy: ${e.message ?: "storage error"}"
            return
        }
        try {
            startActivity(MinecraftImportHandoff.createChooser(this, item.file, item.name))
            status.text = "Sent to Minecraft. Wait for Minecraft's own import confirmation before treating it as installed."
        } catch (_: ActivityNotFoundException) {
            status.text = "Minecraft import handler was not found. Saved copy remains in this app's library."
        } catch (e: Exception) {
            status.text = "Could not open Minecraft: ${e.message ?: "import handoff failed"}"
        }
    }

    private fun validate(uri: Uri, kind: String, ext: String): String? {
        return try {
            var manifest = false
            var level = false
            var entries = 0
            ZipInputStream(contentResolver.openInputStream(uri) ?: return "Cannot read selected file.").use { zip ->
                val buffer = ByteArray(8192)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries++
                    if (entries > 5000) return "Archive contains too many entries."
                    val path = entry.name.replace(92.toChar(), '/')
                    if (path.startsWith("/") || path.split("/").any { it == ".." }) return "Unsafe archive path."
                    if (path.equals("manifest.json", true) || (ext == "mcaddon" && path.endsWith("/manifest.json", true))) manifest = true
                    if (path.equals("level.dat", true)) level = true
                    while (zip.read(buffer) >= 0) { /* consume entry for ZIP validation */ }
                    zip.closeEntry()
                }
            }
            if (entries == 0) return "The selected file is not a readable ZIP-based Bedrock package."
            if (kind == "WORLD" && !level) return "Invalid .mcworld: level.dat was not found at the archive root."
            if (kind == "ADD-ON" && !manifest) return "Invalid add-on: manifest.json was not found in the expected location."
            null
        } catch (e: Exception) {
            "Package validation failed: ${e.message ?: "invalid archive"}"
        }
    }

    private fun showLibrary(kind: String) {
        val items = ImportedContentStore.list(this).filter { it.kind == kind }
        if (items.isEmpty()) {
            status.text = "No saved ${kind.lowercase()} packages yet."
            return
        }
        AlertDialog.Builder(this)
            .setTitle(if (kind == "WORLD") "WORLD LIBRARY" else "MOD LIBRARY")
            .setItems(items.map { "${it.name} • ${it.bytes / 1024} KB" }.toTypedArray()) { _, index ->
                val item = items[index]
                AlertDialog.Builder(this)
                    .setTitle(item.name)
                    .setMessage("Saved copy • ${item.bytes / 1024} KB")
                    .setNegativeButton("CLOSE", null)
                    .setNeutralButton("DELETE") { _, _ ->
                        status.text = if (ImportedContentStore.remove(this, item.id)) "Deleted saved copy." else "Delete failed."
                    }
                    .setPositiveButton("OPEN IN MINECRAFT") { _, _ ->
                        try {
                            startActivity(MinecraftImportHandoff.createChooser(this, item.file, item.name))
                            status.text = "Sent to Minecraft. Confirm the import in-game."
                        } catch (e: Exception) {
                            status.text = "Could not hand off package: ${e.message}"
                        }
                    }.show()
            }.setNegativeButton("CLOSE", null).show()
    }

    private fun exportPending(uri: Uri) {
        val item = pendingExport ?: return
        try {
            val out = contentResolver.openOutputStream(uri) ?: throw IllegalStateException("Cannot open destination.")
            item.file.inputStream().use { input -> out.use { output -> input.copyTo(output) } }
            status.text = "Exported ${item.name}"
        } catch (e: Exception) {
            status.text = "Export failed: ${e.message}"
        } finally {
            pendingExport = null
        }
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) return it.getString(0) ?: "selected.package"
        }
        return uri.lastPathSegment ?: "selected.package"
    }

    private fun openLegacyTools() {
        val target = if (section == "patches") "patches" else "modules"
        startActivity(Intent(this, FeatureHubActivity::class.java).putExtra("section", target))
    }

    private fun addButton(label: String, action: () -> Unit) {
        val view = TextView(this).apply {
            text = label
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(13), dp(12), dp(13))
            setBackgroundColor(Color.rgb(20, 48, 78))
            setOnClickListener { action() }
        }
        val params = LinearLayout.LayoutParams(-1, -2)
        params.topMargin = dp(9)
        root.addView(view, params)
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
}
