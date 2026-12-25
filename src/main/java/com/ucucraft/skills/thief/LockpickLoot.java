package com.ucucraft.skills.thief;

import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** The menu behind a picked lock: a few random stacks from inside, some of which may be taken. */
final class LockpickLoot implements Listener {

    private static final int SIZE = 9;

    /** Marks the menu and ties its slots to the container's. */
    private static final class Menu implements InventoryHolder {
        private final Block block;
        private final int maxItems;
        private final Map<Integer, Integer> slots = new HashMap<>();
        private int left;
        private Inventory inventory;

        private Menu(Block block, int maxItems, int left) {
            this.block = block;
            this.maxItems = maxItems;
            this.left = left;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final ConfigManager config;
    private final LangManager lang;

    LockpickLoot(ConfigManager config, LangManager lang) {
        this.config = config;
        this.lang = lang;
    }

    /** The container's slots that hold something a lockpick can get out. */
    List<Integer> stealable(Block block) {
        List<Integer> slots = new ArrayList<>();
        Inventory inside = inside(block);
        if (inside == null) {
            return slots;
        }
        List<String> never = config.raw().getStringList("thief.lockpick.never");
        for (int i = 0; i < inside.getSize(); i++) {
            ItemStack item = inside.getItem(i);
            if (item != null && !item.isEmpty() && !listed(item.getType(), never)) {
                slots.add(i);
            }
        }
        return slots;
    }

    /** Material names; {@code *_SHULKER_BOX} covers every name that ends so. */
    static boolean listed(Material type, List<String> names) {
        for (String name : names) {
            String upper = name.toUpperCase(Locale.ROOT);
            if (upper.startsWith("*") ? type.name().endsWith(upper.substring(1)) : type.name().equals(upper)) {
                return true;
            }
        }
        return false;
    }

    private static Inventory inside(Block block) {
        return block.getState(false) instanceof Container container ? container.getInventory() : null;
    }

    static boolean near(Player player, Block block) {
        Location at = block.getLocation().add(0.5, 0.5, 0.5);
        return player.getWorld() == at.getWorld() && player.getEyeLocation().distanceSquared(at) <= 49;
    }

    void open(Player player, Block block, List<Integer> stealable, LockpickRules rules) {
        Collections.shuffle(stealable);
        int offered = Math.min(rules.offered(), stealable.size());
        int taken = Math.min(rules.taken(), offered);
        Menu menu = new Menu(block, rules.maxItems(), taken);
        menu.inventory = Bukkit.createInventory(menu, SIZE,
                lang.component("thief.lockpick-menu-title", Map.of("count", String.valueOf(taken))));
        Inventory inside = inside(block);
        for (int i = 0; i < offered; i++) {
            int slot = (SIZE - offered) / 2 + i;
            menu.slots.put(slot, stealable.get(i));
            menu.inventory.setItem(slot, share(inside.getItem(stealable.get(i)), rules.maxItems()));
        }
        player.openInventory(menu.inventory);
    }

    private static ItemStack share(ItemStack item, int maxItems) {
        ItemStack share = item.clone();
        if (maxItems > 0) {
            share.setAmount(Math.min(maxItems, item.getAmount()));
        }
        return share;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof Menu menu)) {
            return;
        }
        event.setCancelled(true); // the stacks shown are copies; the real ones move below
        Integer slot = menu.slots.remove(event.getRawSlot());
        if (slot == null || menu.left <= 0 || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack shown = menu.inventory.getItem(event.getRawSlot());
        menu.inventory.setItem(event.getRawSlot(), null);
        Inventory inside = inside(menu.block);
        if (inside == null || !near(player, menu.block)) {
            lang.send(player, "thief.lockpick-too-far");
            player.closeInventory();
            return;
        }
        ItemStack now = inside.getItem(slot);
        if (now == null || shown == null || !now.isSimilar(shown)) {
            lang.send(player, "thief.lockpick-gone");
        } else {
            ItemStack loot = share(now, menu.maxItems);
            now.setAmount(now.getAmount() - loot.getAmount());
            inside.setItem(slot, now.isEmpty() ? null : now);
            int amount = loot.getAmount();
            String name = MiniMessage.miniMessage().serialize(loot.effectiveName());
            player.getInventory().addItem(loot).values()
                    .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
            lang.send(player, "thief.lockpick-took", Map.of("amount", String.valueOf(amount), "item", name));
            menu.left--;
        }
        if (menu.left <= 0 || menu.slots.isEmpty()) {
            player.closeInventory();
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof Menu) {
            event.setCancelled(true);
        }
    }
}
