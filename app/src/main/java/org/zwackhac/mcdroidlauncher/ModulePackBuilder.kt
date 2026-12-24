package org.zwackhac.mcdroidlauncher

import android.content.Context
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Creates a .mcaddon using fixed, allow-listed Script API actions. */
object ModulePackBuilder {
    enum class Action { OFFHAND_SWAP, SEND_MESSAGE, ZOOM_MENU }

    fun build(
        context: Context,
        moduleName: String,
        menuTitle: String,
        menuBody: String,
        buttonLabel: String,
        action: Action,
        message: String = ""
    ): File {
        val safeName = moduleName.trim().take(48).ifBlank { "MCDROID Module" }
        val title = menuTitle.trim().take(40).ifBlank { safeName }
        val body = menuBody.trim().take(180).ifBlank { "Choose an action." }
        val label = buttonLabel.trim().take(40).ifBlank {
            when (action) { Action.OFFHAND_SWAP -> "MOVE / SWAP TO OFFHAND"; Action.SEND_MESSAGE -> "SEND MESSAGE"; Action.ZOOM_MENU -> "OPEN ZOOM CONTROLS" }
        }
        val chatMessage = message.trim().take(180)

        val bpHeader = UUID.randomUUID().toString()
        val rpHeader = UUID.randomUUID().toString()
        val bpManifest = JSONObject().apply {
            put("format_version", 2)
            put("header", JSONObject().apply {
                put("name", safeName)
                put("description", "Generated with MCDROID In-Game Module Builder.")
                put("uuid", bpHeader)
                put("version", org.json.JSONArray(listOf(1, 0, 0)))
                put("min_engine_version", org.json.JSONArray(listOf(1, 21, 80)))
            })
            put("modules", org.json.JSONArray()
                .put(JSONObject().put("type", "data").put("uuid", UUID.randomUUID().toString()).put("version", org.json.JSONArray(listOf(1, 0, 0))))
                .put(JSONObject().put("type", "script").put("language", "javascript").put("uuid", UUID.randomUUID().toString()).put("version", org.json.JSONArray(listOf(1, 0, 0))).put("entry", "scripts/main.js")))
            put("dependencies", org.json.JSONArray()
                .put(JSONObject().put("module_name", "@minecraft/server").put("version", "2.12.0"))
                .put(JSONObject().put("module_name", "@minecraft/server-ui").put("version", "2.4.0")))
        }.toString(2)

        val rpDependency = JSONObject().apply {
            put("uuid", bpHeader)
            put("version", org.json.JSONArray().put(1).put(0).put(0))
        }
        val rpModule = JSONObject().apply {
            put("type", "resources")
            put("uuid", UUID.randomUUID().toString())
            put("version", org.json.JSONArray().put(1).put(0).put(0))
        }
        val rpManifest = JSONObject().apply {
            put("format_version", 2)
            put("header", JSONObject().apply {
                put("name", "$safeName Resources")
                put("description", "Resource pack for $safeName.")
                put("uuid", rpHeader)
                put("version", org.json.JSONArray().put(1).put(0).put(0))
                put("min_engine_version", org.json.JSONArray().put(1).put(21).put(80))
            })
            put("modules", org.json.JSONArray().put(rpModule))
            put("dependencies", org.json.JSONArray().put(rpDependency))
        }.toString(2)

        val item = JSONObject().apply {
            put("format_version", "1.21.80")
            put("minecraft:item", JSONObject().apply {
                put("description", JSONObject().put("identifier", "mcdroid:module_controller")
                    .put("menu_category", JSONObject().put("category", "items")))
                put("components", JSONObject()
                    .put("minecraft:display_name", JSONObject().put("value", "$safeName Menu"))
                    .put("minecraft:icon", "stick")
                    .put("minecraft:max_stack_size", 1)
                    .put("minecraft:use_modifiers", JSONObject().put("use_duration", 0.1).put("movement_modifier", 1.0))
                    .put("minecraft:food", JSONObject().put("nutrition", 0).put("saturation_modifier", 0).put("can_always_eat", true)))
            })
        }.toString(2)

        val script = """
            import { world, system, ItemStack, EquipmentSlot, EntityComponentTypes } from "@minecraft/server";
            import { ActionFormData } from "@minecraft/server-ui";
            const CONTROLLER_ID = "mcdroid:module_controller";
            const MENU_TITLE = ${JSONObject.quote(title)};
            const MENU_BODY = ${JSONObject.quote(body)};
            const BUTTON_LABEL = ${JSONObject.quote(label)};
            const ACTION = ${JSONObject.quote(action.name)};
            const CHAT_MESSAGE = ${JSONObject.quote(chatMessage)};

            function runConfiguredAction(player) {
              if (ACTION === "ZOOM_MENU") {
                new ActionFormData().title(MENU_TITLE).body("Choose your camera zoom level.")
                  .button("ZOOM 1.5x")
                  .button("ZOOM 2x")
                  .button("ZOOM 3x")
                  .button("RESET ZOOM")
                  .button("CLOSE")
                  .show(player)
                  .then((response) => {
                    if (response.canceled) return;
                    try {
                      if (response.selection === 0) player.runCommand("camera @s fov_set 50 0.25 in_out_quad");
                      else if (response.selection === 1) player.runCommand("camera @s fov_set 35 0.25 in_out_quad");
                      else if (response.selection === 2) player.runCommand("camera @s fov_set 25 0.25 in_out_quad");
                      else if (response.selection === 3) player.runCommand("camera @s fov_clear 0.25 in_out_quad");
                    } catch (error) {
                      player.sendMessage("§cMCDROID Zoom: Camera command failed. Check that cheats are enabled and your game version supports custom FOV.");
                      console.warn("MCDROID Zoom command failed: " + error);
                    }
                  })
                  .catch((error) => console.warn("MCDROID Zoom menu error: " + error));
                return;
              }
              if (ACTION === "SEND_MESSAGE") {
                player.sendMessage("§a" + CHAT_MESSAGE);
                return;
              }
              const inventory = player.getComponent(EntityComponentTypes.Inventory)?.container;
              const equipment = player.getComponent(EntityComponentTypes.Equippable);
              if (!inventory || !equipment) {
                player.sendMessage("§cMCDROID: Inventory/equipment unavailable.");
                return;
              }
              const selectedSlot = player.selectedSlotIndex;
              const selected = inventory.getItem(selectedSlot);
              if (!selected) {
                player.sendMessage("§eMCDROID: Selected hotbar slot is empty.");
                return;
              }
              try {
                const previousOffhand = equipment.getEquipment(EquipmentSlot.Offhand);
                if (!equipment.setEquipment(EquipmentSlot.Offhand, selected)) {
                  player.sendMessage("§cMCDROID: Offhand rejected this item.");
                  return;
                }
                inventory.setItem(selectedSlot, previousOffhand);
                player.sendMessage("§aMCDROID: Offhand updated.");
              } catch (error) {
                player.sendMessage("§cMCDROID: Action failed: " + error);
              }
            }

            function openMenu(player) {
              new ActionFormData().title(MENU_TITLE).body(MENU_BODY)
                .button(BUTTON_LABEL).button("CLOSE").show(player)
                .then((response) => {
                  if (!response.canceled && response.selection === 0) runConfiguredAction(player);
                })
                .catch((error) => console.warn("MCDROID menu error: " + error));
            }

            world.afterEvents.itemUse.subscribe((event) => {
              if (event.itemStack.typeId !== CONTROLLER_ID) return;
              const player = event.source;
              openMenu(player);
              system.run(() => {
                try {
                  const inventory = player.getComponent(EntityComponentTypes.Inventory)?.container;
                  if (!inventory) return;
                  for (let slot = 0; slot < inventory.size; slot++) {
                    if (inventory.getItem(slot)?.typeId === CONTROLLER_ID) return;
                  }
                  inventory.addItem(new ItemStack(CONTROLLER_ID, 1));
                } catch (error) {
                  console.warn("MCDROID controller restore failed: " + error);
                }
              });
            });
        """.trimIndent()

        val outputDir = File(context.cacheDir, "module-builder").apply { mkdirs() }
        val output = File(outputDir, "mcdroid-${System.currentTimeMillis()}.mcaddon")
        FileOutputStream(output).use { stream ->
            ZipOutputStream(stream).use { addon ->
                addon.putNextEntry(ZipEntry("MCDROID_Behavior.mcpack"))
                addon.write(packZip(mapOf(
                    "manifest.json" to bpManifest,
                    "items/module_controller.json" to item,
                    "scripts/main.js" to script
                )))
                addon.closeEntry()
                addon.putNextEntry(ZipEntry("MCDROID_Resources.mcpack"))
                addon.write(packZip(mapOf("manifest.json" to rpManifest)))
                addon.closeEntry()
            }
        }
        return output
    }

    private fun packZip(files: Map<String, String>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            files.forEach { (path, value) ->
                zip.putNextEntry(ZipEntry(path))
                zip.write(value.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}
