# MCDROIDLAUNCHER

An independent Android launcher project for Minecraft: Bedrock Edition, developed with the open-source LeviLaunchroid project as an architectural reference.

## Current status

**v0.1.0 — Android starter app committed.** This first build contains a dashboard, device diagnostics, and a basic text crash-log scanner. It does not yet import or launch Minecraft, and no APK build has been verified.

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

- Port and adapt the upstream launcher architecture with license notices intact.
- Add supported-installation profiles without bypassing ownership or license checks.
- Improve crash-log analysis and device compatibility checks.
- Add resource-pack and world organization tools.

Minecraft game files are not distributed by this project.
