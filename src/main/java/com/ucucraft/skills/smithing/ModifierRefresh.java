package com.ucucraft.skills.smithing;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Brings gear forged with older numbers up to the current modifier files: what a player carries
 * when they join, what a container holds when it is opened, and what is picked up.
 */
public final class ModifierRefresh implements Listener {

    private final ModifierService modifiers;
    private final ModifierRegistry registry;

    public ModifierRefresh(ModifierService modifiers, ModifierRegistry registry) {
        this.modifiers = modifiers;
        this.registry = registry;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        refresh(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        refresh(event.getInventory());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        ItemStack stack = event.getItem().getItemStack();
        if (modifiers.refresh(stack, registry)) event.getItem().setItemStack(stack);
    }

    public void refresh(Player player) {
        refresh(player.getInventory());
        refresh(player.getEnderChest());
    }

    private void refresh(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (contents[slot] != null && modifiers.refresh(contents[slot], registry)) inventory.setItem(slot, contents[slot]);
        }
    }
}
