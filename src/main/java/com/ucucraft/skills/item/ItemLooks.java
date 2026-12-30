package com.ucucraft.skills.item;

import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.runes.RuneRegistry;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemFrame;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Class scrolls and paper templates come from mobs, war bands, pirate chests, fishing and loot chests, each making its
 * own tagged paper. This gives every one of them its sprite, also those made before the sprite existed.
 */
public final class ItemLooks implements Listener {

    private final Plugin plugin;
    private final ScrollItem scroll;
    private final SkillClassRegistry classes;
    private final RuneRegistry runes;

    public ItemLooks(Plugin plugin, ScrollItem scroll, SkillClassRegistry classes, RuneRegistry runes) {
        this.plugin = plugin;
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

    /** Whatever else puts one in a player's inventory: commands, fishing, other plugins. */
    @EventHandler
    public void onSlot(PlayerInventorySlotChangeEvent event) {
        if (!dress(event.getNewItemStack().clone())) return;
        var player = event.getPlayer();
        int slot = event.getSlot();
        Bukkit.getScheduler().runTask(plugin, () -> {
            ItemStack item = player.getInventory().getItem(slot);
            if (dress(item)) player.getInventory().setItem(slot, item);
        });
    }

    /** Item frames, and items that lay on the ground before the sprite existed. */
    @EventHandler
    public void onEntities(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity instanceof ItemFrame frame) {
                ItemStack item = frame.getItem();
                if (dress(item)) frame.setItem(item, false);
            } else if (entity instanceof Item dropped) {
                ItemStack item = dropped.getItemStack();
                if (dress(item)) dropped.setItemStack(item);
            }
        }
    }

    private void dress(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            if (dress(item)) inventory.setItem(slot, item);
        }
    }

    /** Sets the sprite of a scroll or paper template that has none, also inside a bundle. True if the item changed. */
    private boolean dress(ItemStack item) {
        if (item != null && item.hasItemMeta() && Tag.ITEMS_BUNDLES.isTagged(item.getType())) return dressBundle(item);
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta() || item.getItemMeta().hasItemModel()) return false;
        String classId = scroll.classOf(item);
        NamespacedKey model = classId == null ? runes.templateModel(item)
                : classes.get(classId) == null ? null : scroll.modelOf(classId);
        if (model == null) return false;
        item.editMeta(meta -> meta.setItemModel(model));
        return true;
    }

    private boolean dressBundle(ItemStack bundle) {
        if (!(bundle.getItemMeta() instanceof BundleMeta meta) || !meta.hasItems()) return false;
        List<ItemStack> inside = new ArrayList<>();
        boolean changed = false;
        for (ItemStack item : meta.getItems()) {
            ItemStack copy = item.clone();
            changed |= dress(copy);
            inside.add(copy);
        }
        if (!changed) return false;
        meta.setItems(inside);
        bundle.setItemMeta(meta);
        return true;
    }
}
