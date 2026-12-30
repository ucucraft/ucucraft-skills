package com.ucucraft.skills.item;

import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.runes.RuneRegistry;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Class scrolls and paper templates come from mobs, war bands, pirate chests, fishing and loot chests, each making its
 * own tagged paper. This gives every one of them its sprite, also those made before the sprite existed.
 */
public final class ItemLooks implements Listener {

    private final ScrollItem scroll;
    private final SkillClassRegistry classes;
    private final RuneRegistry runes;

    public ItemLooks(ScrollItem scroll, SkillClassRegistry classes, RuneRegistry runes) {
        this.scroll = scroll;
        this.classes = classes;
        this.runes = runes;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSpawn(ItemSpawnEvent event) {
        ItemStack item = event.getEntity().getItemStack();
        if (dress(item)) event.getEntity().setItemStack(item);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack item = event.getItem().getItemStack();
        if (dress(item)) event.getItem().setItemStack(item);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        dress(event.getPlayer().getInventory());
        dress(event.getPlayer().getEnderChest());
    }

    /** MONITOR: loot is in the chest by now. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent event) {
        dress(event.getInventory());
        dress(event.getPlayer().getInventory());
    }

    private void dress(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (dress(item)) inventory.setItem(slot, item);
        }
    }

    /** Sets the sprite of a scroll or paper template that has none. True if the item changed. */
    private boolean dress(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta() || item.getItemMeta().hasItemModel()) return false;
        String classId = scroll.classOf(item);
        NamespacedKey model = classId == null ? runes.templateModel(item)
                : classes.get(classId) == null ? null : scroll.modelOf(classId);
        if (model == null) return false;
        item.editMeta(meta -> meta.setItemModel(model));
        return true;
    }
}
