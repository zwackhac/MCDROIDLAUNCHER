# MCDROIDLAUNCHER — Porting Plan

## Current milestone: v0.1.0

- [x] Create Android application scaffold.
- [x] Add branded dashboard.
- [x] Add Android device diagnostics.
- [x] Add basic crash-log keyword scanner.
- [ ] Import upstream Android source and submodules.
- [ ] Preserve all upstream and third-party license notices.
- [ ] Rename upstream app identifiers and branding.
- [ ] Audit Gradle dependencies, native CMake/NDK setup, permissions, and package references.
- [ ] Build and test on an ARM64 Android device.
- [ ] Add supported-installation profiles without bypassing ownership or license checks.

## Upstream and attribution

- Original project: https://github.com/LiteLDev/LeviLaunchroid
- Reference fork: https://github.com/0Sombra666/LeviLaunchroidUnlocked
- Upstream license: Apache License 2.0. Retain upstream LICENSE and NOTICE files and preserve required copyright/attribution notices when porting code.

MCDROIDLAUNCHER is an independent community project and is not affiliated with Mojang, Microsoft, LiteLDev, or LeviMC.

## Build baseline

This starter app uses Android Gradle Plugin 8.9.1, Gradle 8.11.1, JDK 17, compile SDK 36, and minimum API 28. Confirm the installed Android Studio and SDK versions before building.

## Scope

The project can organize and diagnose supported, legitimately licensed installations. It will not remove or bypass Minecraft ownership or license checks.
