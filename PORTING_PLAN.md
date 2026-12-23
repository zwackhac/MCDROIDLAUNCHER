# MCDROIDLAUNCHER — Porting Plan

MCDROIDLAUNCHER is an independent Android launcher project based on the publicly available LeviLaunchroid codebase.

## Upstream and attribution

- Upstream project: https://github.com/LiteLDev/LeviLaunchroid
- Reference fork: https://github.com/0Sombra666/LeviLaunchroidUnlocked
- Upstream license: Apache License 2.0. Retain upstream LICENSE and NOTICE files and preserve required copyright/attribution notices when porting code.
- MCDROIDLAUNCHER is an independent community project and is not affiliated with Mojang, Microsoft, LiteLDev, or LeviMC.

## Porting goals

1. Import and build the Android project while preserving upstream license notices.
2. Rename application branding and Android package identifiers without breaking internal references.
3. Review Gradle modules, Git submodules, Android manifest, and native CMake/NDK setup.
4. Keep Minecraft installation and launch flows compatible with supported, legitimately licensed installations. Do not remove or bypass ownership or license checks.
5. Add device diagnostics, crash-log collection, version-profile organization, and resource/world management improvements.
6. Validate the build and runtime on supported Android devices before publishing releases.

## Current repository state

The destination repository initially contained only a README. This document records the porting plan; it does not claim that the Android source has already been imported or that an APK has been built.

## Build baseline observed upstream

The reference repository documents Android 9 / API 28 minimum and ARM64 (arm64-v8a). Its Gradle configuration uses JDK 21, compile SDK 36, and Android NDK 28.2. Exact requirements must be rechecked against the imported source and dependency versions before building.

## Porting checklist

- [ ] Import upstream source and submodules with their original history/notices where practical.
- [ ] Preserve Apache-2.0 license and third-party notices.
- [ ] Rename app label, launcher icon, namespace, and application ID.
- [ ] Audit package references, deep links, authorities, and native library names.
- [ ] Review permissions and Android storage behavior.
- [ ] Configure CI build and run static checks.
- [ ] Build debug APK and test on ARM64 Android device.
- [ ] Document known limitations and release provenance.