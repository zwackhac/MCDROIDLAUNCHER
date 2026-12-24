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
