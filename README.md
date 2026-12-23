# MCDROIDLAUNCHER

An independent Android launcher project for Minecraft: Bedrock Edition, developed from the open-source LeviLaunchroid codebase.

## Project status

**Porting in progress — no working APK is claimed yet.**

The current repository is being prepared for an attributed source port and Android compatibility work. See [PORTING_PLAN.md](PORTING_PLAN.md) for the staged plan and current checklist.

## Upstream attribution

This project uses LeviLaunchroid as its upstream reference:

- Original project: https://github.com/LiteLDev/LeviLaunchroid
- Reference fork: https://github.com/0Sombra666/LeviLaunchroidUnlocked

The upstream project is licensed under Apache License 2.0. When source files are imported, their original copyright notices and applicable third-party license/NOTICE files must be retained. MCDROIDLAUNCHER is not affiliated with Mojang, Microsoft, LiteLDev, or LeviMC.

## Development direction

- Android launcher branding and interface
- Supported APK/install detection and version profiles
- Device compatibility diagnostics
- Crash-log viewer and export
- Resource-pack and world organization
- Native module management for supported, authorized installations

Minecraft game files are not distributed by this project. The launcher will not remove or bypass Minecraft ownership or license checks.

## Contributions

Keep changes small, document the source of imported code, preserve applicable licenses, and test on supported Android devices.