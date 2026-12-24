package org.zwackhac.mcdroidlauncher

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/** Creates a temporary, correctly named package copy for Android's compatible-app chooser. */
object MinecraftImportHandoff {
    private const val AUTHORITY_SUFFIX = ".minecraftimport.provider"
    private val allowedExtensions = setOf("mcpack", "mcaddon", "mcworld")

    fun createChooser(context: Context, source: File, displayName: String): Intent {
        require(source.isFile && source.length() > 0L) { "Saved package is missing or empty." }
        val extension = displayName.substringAfterLast('.', "").lowercase()
        require(extension in allowedExtensions) { "Unsupported Minecraft package extension." }

        val directory = File(context.cacheDir, "minecraft-import").apply { mkdirs() }
        val safeBase = displayName.substringBeforeLast('.', "content")
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(72)
            .ifBlank { "content" }
        val handoffFile = File(directory, "${safeBase}_${UUID.randomUUID()}.$extension")
        source.inputStream().use { input ->
            handoffFile.outputStream().use { output -> input.copyTo(output) }
        }
        check(handoffFile.length() == source.length()) { "Could not prepare complete package copy." }

        val uri: Uri = FileProvider.getUriForFile(
            context,
            context.packageName + AUTHORITY_SUFFIX,
            handoffFile
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/octet-stream")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // Prefer Minecraft directly when Android exposes its package import handler.
        // Keep a chooser fallback for installations that register only a generic viewer.
        val minecraftIntent = Intent(viewIntent).setPackage("com.mojang.minecraftpe")
        return if (minecraftIntent.resolveActivity(context.packageManager) != null) {
            minecraftIntent
        } else {
            Intent.createChooser(viewIntent, "Open package with Minecraft or a compatible app")
        }
    }
}
