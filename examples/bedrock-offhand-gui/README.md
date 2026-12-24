# MCDROID Offhand GUI sample module

This is a Bedrock add-on sample, separate from MCDROID's Android launcher modules.

## What it does
- Adds a custom item: `mcdroid:offhand_controller`.
- Using that item opens an in-game ActionForm GUI.
- Pressing **MOVE / SWAP SELECTED ITEM** moves the currently selected hotbar stack into the offhand slot.
- If the offhand already contains an item, the two stacks are swapped.

The implementation uses the documented Bedrock Script API inventory/equipment components and `EquipmentSlot.Offhand`. It does not modify Minecraft APK files, game memory, or native libraries.

## Files
- `behavior_pack/manifest.json`
- `behavior_pack/items/offhand_controller.json`
- `behavior_pack/scripts/main.js`
- `resource_pack/manifest.json`

## Import and use
1. Package the behavior and resource pack folders as a combined `.mcaddon` (or import the two packs separately).
2. Open the package with the official Minecraft app.
3. Enable both packs for a test world and enable the Script/Beta APIs only if your installed Bedrock version requests them.
4. Obtain the controller item with the world-owner command:
   `/give @s mcdroid:offhand_controller`
5. Hold the controller and use it to open the GUI.
6. Select a hotbar item first, then choose **MOVE / SWAP SELECTED ITEM**.

## Compatibility notes
- The manifest currently targets stable Script API module versions `2.0.0` and a minimum engine version of `1.21.80`. If the installed Minecraft version rejects a dependency, update the manifest dependency versions to the stable versions supported by that installation.
- This repository stores the source files; it does not yet produce a signed/importable `.mcaddon` artifact.
- This sample needs an actual Bedrock world test before it can be described as working on a particular device/version.

## Generate a custom module from MCDROID

The Android launcher now includes **CONTENT HUB → IN-GAME MODULE BUILDER (.mcaddon)**. The builder creates a combined `.mcaddon` with a Behavior Pack and Resource Pack, then asks Android where to save it.

The first builder version supports:
- A custom module name, in-game form title, description, and action-button label.
- **Move / swap selected hotbar item to offhand**.
- **Send a chat message** as a second sample action.

After importing the generated file in Minecraft:
1. Activate the generated Behavior Pack and Resource Pack in a test world.
2. Use the world-owner command: `/give @s mcdroid:module_controller`.
3. Hold and use the controller item to open the in-game form.
4. Press the configured action button.

The form is a modal `ActionFormData` menu opened by using the controller item. It is **not** a permanently visible HUD overlay button. The builder emits fixed, allow-listed script templates; it does not run user-supplied JavaScript or patch Minecraft binaries.

The generated package and its Script API compatibility still need to be tested in an actual Minecraft world. The Android Gradle build verifies the launcher APK only; it does not execute Bedrock Script API code.
