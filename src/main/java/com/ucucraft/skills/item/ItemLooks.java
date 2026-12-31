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
 * Class scrolls and enchanting papers come from mobs, war bands, pirate chests, fishing and loot chests, each making its
 * own tagged paper. This gives every scroll its sprite and turns every enchanting paper into its enchanted book.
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
        ItemStack done = dressed(item);
        if (done != null) event.getEntity().setItemStack(done);
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        ItemStack done = dressed(event.getItem().getItemStack());
        if (done != null) event.getItem().setItemStack(done);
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
        if (dressed(event.getNewItemStack()) == null && runes.bookOf(event.getNewItemStack()) == null) return;
        var player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> dress(player.getInventory()));
    }

    /** Item frames, and items that lay on the ground before the sprite existed. */
    @EventHandler
    public void onEntities(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity instanceof ItemFrame frame) {
                ItemStack done = dressed(frame.getItem());
                if (done != null) frame.setItem(done, false);
            } else if (entity instanceof Item dropped) {
                ItemStack done = dressed(dropped.getItemStack());
                if (done != null) dropped.setItemStack(done);
            }
        }
    }

    private void dress(Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            // Books don't stack, so a stack of papers opens into the free slots, as far as they go.
            while (item != null && item.getAmount() > 1 && runes.bookOf(item) != null) {
                int free = inventory instanceof org.bukkit.inventory.PlayerInventory own ? own.firstEmpty() : inventory.firstEmpty();
                if (free < 0) break;
                inventory.setItem(free, runes.bookOf(item));
                item.setAmount(item.getAmount() - 1);
                inventory.setItem(slot, item);
            }
            ItemStack done = dressed(item);
            if (done != null) inventory.setItem(slot, done);
        }
    }

    /** The item as it should look: a scroll with its sprite, a paper as its book, a bundle with both inside. Null to leave it. */
    private ItemStack dressed(ItemStack item) {
        if (item == null || item.isEmpty() || !item.hasItemMeta()) return null;
        if (Tag.ITEMS_BUNDLES.isTagged(item.getType())) return dressedBundle(item);
        if (item.getType() != Material.PAPER) return null;
        if (item.getAmount() == 1) {
            ItemStack book = runes.bookOf(item);
            if (book != null) return book;
        }
        String classId = scroll.classOf(item);
        if (classId == null || item.getItemMeta().hasItemModel() || classes.get(classId) == null) return null;
        NamespacedKey model = scroll.modelOf(classId);
        if (model == null) return null;
        ItemStack done = item.clone();
        done.editMeta(meta -> meta.setItemModel(model));
        return done;
    }

    /** Papers stay papers inside a bundle, where a book would take the whole room, until they are taken out. */
    private ItemStack dressedBundle(ItemStack bundle) {
        if (!(bundle.getItemMeta() instanceof BundleMeta meta) || !meta.hasItems()) return null;
        List<ItemStack> inside = new ArrayList<>();
        boolean changed = false;
        for (ItemStack item : meta.getItems()) {
            ItemStack done = runes.bookOf(item) != null ? null : dressed(item);
            changed |= done != null;
            inside.add(done != null ? done : item);
        }
        if (!changed) return null;
        meta.setItems(inside);
        ItemStack result = bundle.clone();
        result.setItemMeta(meta);
        return result;
    }
}
