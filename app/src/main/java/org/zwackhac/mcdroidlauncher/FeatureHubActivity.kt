package org.zwackhac.mcdroidlauncher

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import android.widget.Toast

/**
 * Add-on/world import hub. Uses Android's document picker and hands selected
 * Bedrock packages to Android's compatible-app chooser.
 */
class FeatureHubActivity : Activity() {
    private lateinit var status: TextView
    private val pickAddon = 501
    private val pickWorld = 502
    private val pickPatch = 503
    private val pickLauncherPatch = 504
    private val exportLibraryItem = 505
    private val pickModule = 506
    private val exportModulePack = 507
    private val exportStoredModule = 508
    private var pendingExport: ImportedContentStore.Item? = null
    private var pendingModulePack: java.io.File? = null
    private var pendingStoredModule: ModulePackStore.Item? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 13, 24)
        window.navigationBarColor = Color.rgb(8, 13, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            setBackgroundColor(Color.rgb(8, 13, 24))
        }
        val feature = intent.getStringExtra("section") ?: "all"
        val heading = when (feature) {
            "modules" -> "MODULE CENTER"
            "patches" -> "PATCH ENGINE"
            else -> "CONTENT TOOLS"
        }
        root.addView(label("MCDROID  /  $heading", 23, Color.WHITE, true))
        when (feature) {
            "modules" -> {
                root.addView(label("LAUNCHER & IN-GAME MODULES", 11, Color.rgb(93, 190, 255), true))
                root.addView(button("MODULE MANAGER") { showModuleManager() })
                root.addView(button("CREATE LAUNCHER MODULE") { createModuleDialog() })
                root.addView(button("IN-GAME MODULE BUILDER  (.mcaddon)") { createInGameModuleDialog() })
                root.addView(button("IN-GAME MODULE LIBRARY") { showInGameModuleLibrary() })
            }
            "patches" -> {
                root.addView(label("MCDROID SETTINGS PATCHES", 11, Color.rgb(93, 190, 255), true))
                root.addView(button("APPLY LAUNCHER PATCH  (.json)") { choose(pickLauncherPatch) })
                root.addView(button("ROLL BACK LAST PATCH") { rollbackLauncherPatch() })
                root.addView(button("VALIDATE ADD-ON ARCHIVE") { choose(pickPatch) })
            }
            else -> {
                root.addView(label("CONTENT TOOLS", 11, Color.rgb(93, 190, 255), true))
                root.addView(button("IMPORT ADD-ON / IN-GAME MODULE") { choose(pickAddon) })
                root.addView(button("IMPORT WORLD  (.mcworld)") { choose(pickWorld) })
                root.addView(button("CONTENT LIBRARY") { showContentLibrary() })
                root.addView(button("PATCH ENGINE") { startActivity(Intent(this, FeatureSectionActivity::class.java).putExtra("section", "patches")) })
                root.addView(button("MODULE CENTER") { startActivity(Intent(this, FeatureSectionActivity::class.java).putExtra("section", "modules")) })
            }
        }
        status = label("Ready. Choose a Bedrock package to import.", 12, Color.LTGRAY, false)
        status.setPadding(0, dp(16), 0, 0)
        root.addView(status)
        root.addView(button("BACK") { finish() })
        setContentView(root)
    }

    private fun choose(request: Int) {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/zip", "application/octet-stream", "application/x-mcworld",
                "application/x-mcpack", "application/x-mcaddon"
            ))
        }
        startActivityForResult(intent, request)
    }

    @Deprecated("Legacy activity result used for compatibility with the current Java launcher")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data?.data == null) return
        val uri = data.data!!
        if (requestCode == exportLibraryItem) {
            exportLibraryItem(uri)
            return
        }
        if (requestCode == exportModulePack) {
            exportBuiltModule(uri)
            return
        }
        if (requestCode == exportStoredModule) {
            exportStoredModule(uri)
            return
        }
        val name = displayName(uri)
        val lower = name.lowercase()
        if (requestCode == pickLauncherPatch) {
            applyLauncherPatch(uri)
            return
        }
        if (requestCode == pickModule) {
            installModule(uri)
            return
        }
        val expected = when (requestCode) {
            pickAddon, pickPatch -> lower.endsWith(".mcpack") || lower.endsWith(".mcaddon")
            pickWorld -> lower.endsWith(".mcworld")
            else -> false
        }
        if (!expected) {
            status.text = "Unsupported file: $name\nChoose the correct Bedrock file extension."
            return
        }
        val validation = validatePackage(uri, requestCode == pickWorld)
        if (validation != null && !validation.startsWith("Validated:")) {
            status.text = validation
            return
        }
        val savedCopy = try {
            ImportedContentStore.add(this, uri, name, if (requestCode == pickWorld) "WORLD" else "ADD-ON")
        } catch (e: Exception) {
            status.text = "Could not prepare import copy: ${e.message ?: "storage error"}"
            return
        }
        try {
            val chooser = MinecraftImportHandoff.createChooser(this, savedCopy.file, name)
            startActivity(chooser)
            status.text = "Package ready: $name\nChoose Minecraft or another compatible app. Import is complete only after the game confirms it."
        } catch (_: ActivityNotFoundException) {
            status.text = "Minecraft has no import handler for this package on this installation. The copy remains in Content Library."
        } catch (e: Exception) {
            status.text = "Import handoff failed: ${e.message ?: "could not open Minecraft"}\\nSaved copy: ${savedCopy.name}"
        }
    }

    private fun showContentLibrary() {
        val items = ImportedContentStore.list(this)
        if (items.isEmpty()) {
            status.text = "CONTENT LIBRARY\\n\\nNo saved packages yet. Import an add-on or world first."
            return
        }
        val labels = items.map {
            "${it.kind}  •  ${it.name}  •  ${it.bytes / 1024} KB"
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("CONTENT LIBRARY")
            .setItems(labels) { _, which ->
                val item = items[which]
                AlertDialog.Builder(this)
                    .setTitle(item.name)
                    .setMessage("${item.kind}\\n${item.bytes / 1024} KB\\n\\nSaved inside MCDROID app storage. Removing it only deletes this saved copy.")
                    .setNegativeButton("CLOSE", null)
                    .setNeutralButton("DELETE COPY") { _, _ ->
                        val removed = ImportedContentStore.remove(this, item.id)
                        status.text = if (removed) "Removed saved copy: ${item.name}" else "Could not remove saved copy."
                    }
                    .setPositiveButton("EXPORT") { _, _ -> exportItem(item) }
                    .show()
            }
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun exportItem(item: ImportedContentStore.Item) {
        pendingExport = item
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/octet-stream"
            putExtra(Intent.EXTRA_TITLE, item.name)
        }
        startActivityForResult(intent, exportLibraryItem)
    }

    private fun exportLibraryItem(destination: Uri) {
        val item = pendingExport ?: run {
            status.text = "No library item selected for export."
            return
        }
        try {
            val output = contentResolver.openOutputStream(destination)
                ?: throw IllegalArgumentException("Cannot create destination file.")
            item.file.inputStream().use { source -> output.use { target -> source.copyTo(target) } }
            status.text = "Exported: ${item.name}"
        } catch (e: Exception) {
            status.text = "Export failed: ${e.message ?: "storage error"}"
        } finally {
            pendingExport = null
        }
    }
    private fun installModule(uri: Uri) {
        try {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalArgumentException("Cannot read module file.")
            val module = LauncherModuleManager.install(this, raw)
            status.text = "MODULE INSTALLED: ${module.name} v${module.version}\nOpen MODULE MANAGER to enable it."
        } catch (e: Exception) {
            status.text = "Module rejected: ${e.message ?: "invalid module"}"
        }
    }

    private fun chooseModuleFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
        }
        startActivityForResult(intent, pickModule)
    }

    private fun createModuleDialog() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val name = EditText(this).apply { hint = "Module name" }
        val version = EditText(this).apply { hint = "Version (e.g. 1.0.0)"; setText("1.0.0") }
        val description = EditText(this).apply { hint = "Description" }
        val settings = EditText(this).apply {
            hint = "Launcher settings JSON (ui.compact_mode: true)"
            minLines = 3
            setText("{\\\"ui.compact_mode\\\":true}")
        }
        panel.addView(name)
        panel.addView(version)
        panel.addView(description)
        panel.addView(settings)
        AlertDialog.Builder(this)
            .setTitle("CREATE LAUNCHER MODULE")
            .setMessage("Modules can change MCDROID-owned settings only.")
            .setView(panel)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("CREATE") { _, _ ->
                try {
                    val settingsObject = org.json.JSONObject(settings.text.toString())
                    val moduleJson = org.json.JSONObject().apply {
                        put("manifest", org.json.JSONObject().apply {
                            put("name", name.text.toString())
                            put("version", version.text.toString())
                            put("description", description.text.toString())
                        })
                        put("settings", settingsObject)
                    }
                    val module = LauncherModuleManager.install(this, moduleJson.toString())
                    status.text = "CREATED MODULE: ${module.name}\nOpen MODULE MANAGER to enable it."
                } catch (e: Exception) {
                    status.text = "Module creation failed: ${e.message ?: "invalid settings"}"
                }
            }
            .show()
    }

    private fun showModuleManager() {
        val modules = LauncherModuleManager.list(this)
        val labels = modules.map {
            (if (it.enabled) "[ON] " else "[OFF] ") + it.name + "  •  v" + it.version
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("MODULE MANAGER  •  ${modules.size} MODULE(S)")
            .setItems(labels) { _, which ->
                val module = modules[which]
                AlertDialog.Builder(this)
                    .setTitle(module.name)
                    .setMessage("Version: ${module.version}\n${module.description}\n\nApplies launcher-owned settings only.")
                    .setNegativeButton("CLOSE", null)
                    .setNeutralButton(if (module.enabled) "DISABLE" else "ENABLE") { _, _ ->
                        try {
                            LauncherModuleManager.setEnabled(this, module.id, !module.enabled)
                            status.text = if (module.enabled) "Module disabled: ${module.name}" else "Module enabled: ${module.name}"
                        } catch (e: Exception) {
                            status.text = "Module state change failed: ${e.message}"
                        }
                    }
                    .setPositiveButton("REMOVE") { _, _ ->
                        val removed = LauncherModuleManager.remove(this, module.id)
                        status.text = if (removed) "Removed module: ${module.name}" else "Module not found."
                    }
                    .show()
            }
            .setPositiveButton("IMPORT JSON") { _, _ -> chooseModuleFile() }
            .setNegativeButton("CLOSE", null)
            .show()
    }


    private fun createInGameModuleDialog() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val moduleName = EditText(this).apply { hint = "Module name"; setText("My Offhand Module") }
        val menuTitle = EditText(this).apply { hint = "In-game menu title"; setText("MCDROID MENU") }
        val menuBody = EditText(this).apply { hint = "Menu description"; setText("Choose what this button should do.") }
        val buttonLabel = EditText(this).apply { hint = "In-game button label"; setText("MOVE / SWAP TO OFFHAND") }
        val action = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@FeatureHubActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("Move / swap selected item to offhand", "Send a chat message")
            )
        }
        val message = EditText(this).apply { hint = "Chat message (used by Send a chat message)" }
        panel.addView(moduleName)
        panel.addView(menuTitle)
        panel.addView(menuBody)
        panel.addView(buttonLabel)
        panel.addView(label("BUTTON ACTION", 11, Color.rgb(93, 190, 255), true))
        panel.addView(action)
        panel.addView(message)
        AlertDialog.Builder(this)
            .setTitle("IN-GAME MODULE BUILDER")
            .setMessage("Builds a real .mcaddon containing a Behavior Pack and Resource Pack. The in-game menu opens when you use its controller item.")
            .setView(panel)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("BUILD .MCADDON") { _, _ ->
                try {
                    val selectedAction = if (action.selectedItemPosition == 1) {
                        ModulePackBuilder.Action.SEND_MESSAGE
                    } else {
                        ModulePackBuilder.Action.OFFHAND_SWAP
                    }
                    if (selectedAction == ModulePackBuilder.Action.SEND_MESSAGE) {
                        require(message.text.toString().isNotBlank()) { "Enter the chat message for this action." }
                    }
                    val file = ModulePackBuilder.build(
                        this,
                        moduleName.text.toString(),
                        menuTitle.text.toString(),
                        menuBody.text.toString(),
                        buttonLabel.text.toString(),
                        selectedAction,
                        message.text.toString()
                    )
                    val stored = ModulePackStore.add(this, file, moduleName.text.toString().trim().ifBlank { file.name } + ".mcaddon")
                    pendingModulePack = file
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/octet-stream"
                        putExtra(Intent.EXTRA_TITLE, file.name)
                    }
                    startActivityForResult(intent, exportModulePack)
                    status.text = "Module built and saved in MCDROID's In-Game Module Library. Choose where to export the .mcaddon file."
                } catch (e: Exception) {
                    status.text = "Module build failed: ${e.message ?: "builder error"}"
                }
            }
            .show()
    }


    private fun showInGameModuleLibrary() {
        val modules = ModulePackStore.list(this)
        if (modules.isEmpty()) {
            status.text = "IN-GAME MODULE LIBRARY\\n\\nNo generated modules yet. Use IN-GAME MODULE BUILDER first."
            return
        }
        val labels = modules.map { "${it.name}  •  ${it.bytes / 1024} KB" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("IN-GAME MODULE LIBRARY  •  ${modules.size}")
            .setItems(labels) { _, which ->
                val module = modules[which]
                AlertDialog.Builder(this)
                    .setTitle(module.name)
                    .setMessage("Stored in MCDROID\\n${module.bytes / 1024} KB\\n\\nThis is a saved .mcaddon copy. Minecraft import and activation must be confirmed inside Minecraft.")
                    .setNegativeButton("CLOSE", null)
                    .setNeutralButton("DELETE COPY") { _, _ ->
                        status.text = if (ModulePackStore.remove(this, module.id)) {
                            "Removed stored module: ${module.name}"
                        } else {
                            "Could not remove stored module."
                        }
                    }
                    .setPositiveButton("EXPORT") { _, _ ->
                        pendingStoredModule = module
                        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/octet-stream"
                            putExtra(Intent.EXTRA_TITLE, module.name)
                        }
                        startActivityForResult(intent, exportStoredModule)
                    }
                    .show()
            }
            .setNegativeButton("CLOSE", null)
            .show()
    }

    private fun exportStoredModule(destination: Uri) {
        val module = pendingStoredModule ?: run {
            status.text = "No stored module selected."
            return
        }
        try {
            val output = contentResolver.openOutputStream(destination)
                ?: throw IllegalArgumentException("Cannot create destination file.")
            module.file.inputStream().use { source -> output.use { target -> source.copyTo(target) } }
            status.text = "EXPORTED: ${module.name}\\nOpen the .mcaddon with a compatible Minecraft installation to import it."
        } catch (e: Exception) {
            status.text = "Module export failed: ${e.message ?: "storage error"}"
        } finally {
            pendingStoredModule = null
        }
    }

    private fun exportBuiltModule(destination: Uri) {
        val file = pendingModulePack ?: run {
            status.text = "No generated module is waiting for export."
            return
        }
        try {
            val output = contentResolver.openOutputStream(destination)
                ?: throw IllegalArgumentException("Cannot create destination file.")
            file.inputStream().use { source -> output.use { target -> source.copyTo(target) } }
            status.text = "EXPORTED: ${file.name}\nOpen the .mcaddon with Minecraft to import it."
        } catch (e: Exception) {
            status.text = "Module export failed: ${e.message ?: "storage error"}"
        } finally {
            pendingModulePack = null
        }
    }

    private fun applyLauncherPatch(uri: Uri) {
        try {
            val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalArgumentException("Cannot read patch file.")
            require(raw.length <= 65536) { "Patch JSON is larger than 64 KB." }
            val patch = org.json.JSONObject(raw)
            val result = LauncherPatchEngine.apply(this, patch)
            status.text = "PATCH APPLIED: " + patch.optString("name", "Launcher patch") +
                "\\nChanged settings: " + result.changedKeys.joinToString(", ") +
                "\\nPatch ID: " + result.id
        } catch (e: Exception) {
            status.text = "Patch rejected: " + (e.message ?: "invalid patch")
        }
    }

    private fun rollbackLauncherPatch() {
        status.text = if (LauncherPatchEngine.rollback(this)) {
            "Last launcher-settings patch rolled back successfully."
        } else {
            "No reversible launcher patch is currently active."
        }
    }

    private fun validatePackage(uri: Uri, world: Boolean): String? {
        return try {
            var entries = 0
            var expanded = 0L
            var manifest = false
            var level = false
            val input = contentResolver.openInputStream(uri) ?: return "Cannot open file."
            java.util.zip.ZipInputStream(input).use { zip ->
                val buffer = ByteArray(8192)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entries++
                    if (entries > 4000) return "Too many archive entries."
                    val path = entry.name.replace(92.toChar(), '/')
                    if (path.startsWith("/") || path.split("/").any { it == ".." }) return "Unsafe archive path."
                    if (!entry.isDirectory) {
                        while (true) {
                            val n = zip.read(buffer)
                            if (n <= 0) break
                            expanded += n
                            if (expanded > 268435456L) return "Archive exceeds 256 MB expanded size."
                        }
                    }
                    if (path.equals("manifest.json", true) || path.endsWith("/manifest.json", true)) manifest = true
                    if (path.equals("level.dat", true)) level = true
                    zip.closeEntry()
                }
            }
            if (entries == 0) return "Not a readable ZIP archive."
            if (world && !level) return "World is missing level.dat."
            if (!world && !manifest) return "Add-on is missing manifest.json."
            "Validated: " + entries + " entries, " + (expanded / 1024) + " KB expanded."
        } catch (e: Exception) {
            "Validation failed: " + (e.message ?: "invalid archive")
        }
    }
    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: "selected file"
        }
        return uri.lastPathSegment ?: "selected file"
    }

    private fun showAccountInfo() {
        status.text = "ACCOUNT MANAGER\n\nMicrosoft/Xbox sign-in is not enabled yet. It requires a registered Microsoft identity application, approved redirect URI, and secure token storage. No password or token is collected by this screen."
    }

    private fun button(value: String, action: () -> Unit) = label(value, 12, Color.rgb(190, 220, 247), true).apply {
        gravity = Gravity.CENTER
        background = panel(Color.rgb(25, 45, 70))
        val modulePrefs = getSharedPreferences("mcdroid_launcher_settings", MODE_PRIVATE)
        val compact = modulePrefs.getBoolean("ui.compact_mode", false)
        val accent = try { Color.parseColor(modulePrefs.getString("ui.accent_color", "#192D46") ?: "#192D46") }
            catch (_: Exception) { Color.rgb(25, 45, 70) }
        background = panel(accent)
        setPadding(dp(12), dp(if (compact) 8 else 14), dp(12), dp(if (compact) 8 else 14))
        setOnClickListener { action() }
        val p = LinearLayout.LayoutParams(-1, -2)
        p.topMargin = dp(12)
        layoutParams = p
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size.toFloat()
            setTextColor(color)
            typeface = Typeface.DEFAULT.let { if (bold) Typeface.create(it, Typeface.BOLD) else it }
        }

    private fun panel(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(13).toFloat()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density + 0.5f).toInt()
}
