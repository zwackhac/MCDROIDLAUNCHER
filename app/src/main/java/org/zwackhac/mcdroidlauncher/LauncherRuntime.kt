package org.zwackhac.mcdroidlauncher

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * Kotlin-side runtime helpers shared by the launcher UI.
 * This only detects and launches an installed Minecraft app; it does not
 * download, patch, or bypass app ownership checks.
 */
object LauncherRuntime {
    private const val MINECRAFT_PACKAGE = "com.mojang.minecraftpe"

    fun supportedAbis(): List<String> = Build.SUPPORTED_ABIS.toList()

    fun isMinecraftInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(MINECRAFT_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun nativeRuntimeLabel(): String = try {
        NativeBridge.runtimeAbi()
    } catch (_: UnsatisfiedLinkError) {
        "Native library unavailable"
    }
}
