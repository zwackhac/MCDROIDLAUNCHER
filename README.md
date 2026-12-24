# MCDROIDLAUNCHER

An independent Android companion launcher for Minecraft: Bedrock Edition.

## Current status

**v0.2.0 — basic launch integration added.** The app checks whether the official Minecraft Bedrock Android package (`com.mojang.minecraftpe`) is installed and opens it through Android's normal app-launch intent. It also provides an official Google Play listing shortcut, device diagnostics, and a basic crash-log scanner.

This is a launcher companion, not yet a full replacement for LeviLaunchroid. It does not download game files, manage game versions, load native patches, or bypass Minecraft ownership/licensing. A successful APK build and on-device test are still required before calling this release ready.

## Upstream attribution

- Original project: https://github.com/LiteLDev/LeviLaunchroid
- Reference fork: https://github.com/0Sombra666/LeviLaunchroidUnlocked

The upstream project is licensed under Apache License 2.0. Imported upstream source must retain its original copyright notices and applicable third-party license/NOTICE files. MCDROIDLAUNCHER is not affiliated with Mojang, Microsoft, LiteLDev, or LeviMC.

## Build

- Android Gradle Plugin: 8.9.1
- Gradle: 8.11.1
- JDK: 17
- Compile SDK: 36
- Minimum Android: 9 (API 28)

Open this repository in a compatible Android Studio installation and sync Gradle. Build the app debug variant.

## Planned work

- Port compatible upstream launcher architecture with license notices intact.
- Add lawful installation/profile support without bypassing ownership or license checks.
- Improve crash-log analysis and device compatibility checks.
- Add resource-pack and world organization tools.

Minecraft game files are not distributed by this project.
