package org.zwackhac.mcdroidlauncher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Add-on/world import hub. Uses Android's document picker and hands selected
 * Bedrock packages to the official Minecraft app through its import intent.
 */
class FeatureHubActivity : Activity() {
    private lateinit var status: TextView
    private val pickAddon = 501
    private val pickWorld = 502
    private val mcPackage = "com.mojang.minecraftpe"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(8, 13, 24)
        window.navigationBarColor = Color.rgb(8, 13, 24)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            setBackgroundColor(Color.rgb(8, 13, 24))
        }
        root.addView(label("MCDROID  /  CONTENT HUB", 23, Color.WHITE, true))
        root.addView(label("IMPORT ADD-ONS & WORLDS", 11, Color.rgb(93, 190, 255), true))
        root.addView(button("IMPORT ADD-ON  (.mcpack / .mcaddon)") { choose(pickAddon) })
        root.addView(button("IMPORT WORLD  (.mcworld)") { choose(pickWorld) })
        root.addView(button("ACCOUNT MANAGER") { showAccountInfo() })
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
        val name = displayName(uri)
        val lower = name.lowercase()
        val expected = when (requestCode) {
            pickAddon -> lower.endsWith(".mcpack") || lower.endsWith(".mcaddon")
            pickWorld -> lower.endsWith(".mcworld")
            else -> false
        }
        if (!expected) {
            status.text = "Unsupported file: $name\nChoose the correct Bedrock file extension."
            return
        }
        if (!isMinecraftInstalled()) {
            status.text = "Minecraft Bedrock is not installed. The selected file was not sent."
            return
        }
        try {
            val view = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/octet-stream")
                setPackage(mcPackage)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(view)
            status.text = "Import handoff sent: $name\nFinish the import in Minecraft."
        } catch (_: ActivityNotFoundException) {
            status.text = "Minecraft did not expose an import handler for this file on this device."
        } catch (e: Exception) {
            status.text = "Import handoff failed: ${e.message}"
        }
    }

    private fun displayName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: "selected file"
        }
        return uri.lastPathSegment ?: "selected file"
    }

    private fun isMinecraftInstalled(): Boolean = try {
        packageManager.getPackageInfo(mcPackage, 0)
        true
    } catch (_: Exception) { false }

    private fun showAccountInfo() {
        status.text = "ACCOUNT MANAGER\n\nMicrosoft/Xbox sign-in is not enabled yet. It requires a registered Microsoft identity application, approved redirect URI, and secure token storage. No password or token is collected by this screen."
    }

    private fun button(value: String, action: () -> Unit) = label(value, 12, Color.rgb(190, 220, 247), true).apply {
        gravity = Gravity.CENTER
        background = panel(Color.rgb(25, 45, 70))
        setPadding(dp(12), dp(14), dp(12), dp(14))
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
