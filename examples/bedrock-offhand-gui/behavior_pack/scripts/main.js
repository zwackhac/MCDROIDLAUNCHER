import { world, system, ItemStack, EquipmentSlot, EntityComponentTypes } from "@minecraft/server";
import { ActionFormData } from "@minecraft/server-ui";

const CONTROLLER_ID = "mcdroid:offhand_controller";

function openOffhandMenu(player) {
  const form = new ActionFormData()
    .title("MCDROID • OFFHAND")
    .body("Move the item in your selected hotbar slot into your offhand. If the offhand is occupied, the two stacks will swap.")
    .button("MOVE / SWAP SELECTED ITEM")
    .button("CLOSE");

  form.show(player).then((response) => {
    if (response.canceled || response.selection !== 0) return;

    const inventory = player.getComponent(EntityComponentTypes.Inventory)?.container;
    const equipment = player.getComponent(EntityComponentTypes.Equippable);
    if (!inventory || !equipment) {
      player.sendMessage("§cMCDROID: Inventory or equipment component unavailable.");
      return;
    }

    const slot = player.selectedSlotIndex;
    const selected = inventory.getItem(slot);
    if (!selected) {
      player.sendMessage("§eMCDROID: Your selected hotbar slot is empty.");
      return;
    }

    try {
      const previousOffhand = equipment.getEquipment(EquipmentSlot.Offhand);
      const success = equipment.setEquipment(EquipmentSlot.Offhand, selected);
      if (!success) {
        player.sendMessage("§cMCDROID: The offhand slot rejected that item.");
        return;
      }

      inventory.setItem(slot, previousOffhand);
      player.sendMessage("§aMCDROID: Offhand updated.");
    } catch (error) {
      player.sendMessage("§cMCDROID: Could not update offhand: " + error);
    }
  }).catch((error) => {
    console.warn("MCDROID offhand form error: " + error);
  });
}

world.afterEvents.itemUse.subscribe((event) => {
  if (event.itemStack.typeId !== CONTROLLER_ID) return;
  const player = event.source;
  openOffhandMenu(player);

  // The controller uses the food-use interaction to open reliably on touch.
  // Restore one only if Bedrock consumed it; do not create duplicates.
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
