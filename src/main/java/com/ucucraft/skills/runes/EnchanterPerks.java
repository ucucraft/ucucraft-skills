package com.ucucraft.skills.runes;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.util.ActionBars;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.view.AnvilView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * What an Enchanter does at the table and the anvil beyond vanilla: new offers for a level and a
 * lapis (Second Look), an enchantment moved from gear to a book (Unbind), a spare enchantment on
 * top (Overflow) and an anvil that never refuses (Patient Anvil).
 */
public final class EnchanterPerks implements Listener {

    /** The client writes "Too Expensive!" from 40 levels on. */
    private static final int MOST = 39;

    private final ConfigManager config;
    private final ClassManager classes;
    private final LangManager lang;
    private final EnchantmentGate gate;

    public EnchanterPerks(ConfigManager config, ClassManager classes, LangManager lang, EnchantmentGate gate) {
        this.config = config;
        this.classes = classes;
        this.lang = lang;
        this.gate = gate;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onTable(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK || !player.isSneaking()
                || block == null || block.getType() != Material.ENCHANTING_TABLE
                || event.useInteractedBlock() == Event.Result.DENY || !gate.enchanter(player)) return;
        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItemInMainHand();
        if (held.isEmpty()) {
            event.setCancelled(true);
            if (allowed(player, "gear-runes")) secondLook(player, block);
        } else if (!held.getEnchantments().isEmpty() && inventory.getItemInOffHand().getType() == Material.BOOK) {
            event.setCancelled(true);
            if (allowed(player, "move-runes")) unbind(player, held, block);
        }
    }

    private boolean allowed(Player player, String node) {
        if (classes.has(player, RunesmithClass.ID, node)) return true;
        classes.sendLocked(player, RunesmithClass.ID, node);
        return false;
    }

    private void secondLook(Player player, Block table) {
        int levels = Math.max(0, config.raw().getInt("enchanting.second-look.levels", 1));
        int lapis = Math.max(0, config.raw().getInt("enchanting.second-look.lapis", 1));
        ItemStack price = new ItemStack(Material.LAPIS_LAZULI, Math.max(1, lapis));
        if (player.getLevel() < levels || lapis > 0 && !player.getInventory().containsAtLeast(price, lapis)) {
            say(player, "enchanter.second-look-cost", Map.of("levels", String.valueOf(levels), "lapis", String.valueOf(lapis)));
            return;
        }
        player.giveExpLevels(-levels);
        if (lapis > 0) player.getInventory().removeItem(price);
        player.setEnchantmentSeed(ThreadLocalRandom.current().nextInt());
        show(player, table);
        say(player, "enchanter.second-look", Map.of());
    }

    /** Moves the item's first enchantment that isn't a curse onto one book from the other hand. */
    private void unbind(Player player, ItemStack item, Block table) {
        var moved = item.getEnchantments().entrySet().stream().filter(e -> !e.getKey().isCursed()).findFirst().orElse(null);
        if (moved == null) return;
        int cost = moved.getValue() * Math.max(0, config.raw().getInt("enchanting.unbind-levels", 2));
        if (player.getLevel() < cost) {
            say(player, "enchanter.unbind-cost", Map.of("levels", String.valueOf(cost)));
            return;
        }
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        book.editMeta(EnchantmentStorageMeta.class, meta -> meta.addStoredEnchant(moved.getKey(), moved.getValue(), true));
        item.removeEnchantment(moved.getKey());
        PlayerInventory inventory = player.getInventory();
        inventory.setItemInMainHand(item);
        inventory.setItemInOffHand(inventory.getItemInOffHand().subtract());
        player.giveExpLevels(-cost);
        inventory.addItem(book).values().forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        show(player, table);
        ActionBars.send(player, lang.component("enchanter.unbound"));
        classes.award(player, "unbind");
    }

    private static void show(Player player, Block table) {
        player.getWorld().playSound(table.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1, 1.3f);
        player.getWorld().spawnParticle(Particle.ENCHANT, table.getLocation().add(.5, 1.4, .5), 40, .4, .4, .4, .6);
    }

    private void say(Player player, String key, Map<String, String> values) {
        ActionBars.send(player, lang.component(key, values));
    }

    /** Before the gate at HIGHEST, which still caps what is added here. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        if (!gate.enchanter(player)) return;
        classes.award(player, "enchant", event.whichButton() + 1);
        if (ThreadLocalRandom.current().nextDouble() >= classes.bonus(player, "extra-enchant")) return;
        Map<Enchantment, Integer> adding = event.getEnchantsToAdd();
        boolean book = event.getItem().getType() == Material.BOOK;
        List<Enchantment> fitting = new ArrayList<>();
        for (Enchantment e : Registry.ENCHANTMENT) {
            if (e.isTreasure() || e.isCursed() || gate.isBanned(e) || adding.containsKey(e)) continue;
            if ((book || e.canEnchantItem(event.getItem())) && adding.keySet().stream().noneMatch(e::conflictsWith)) fitting.add(e);
        }
        if (fitting.isEmpty()) return;
        Enchantment extra = fitting.get(ThreadLocalRandom.current().nextInt(fitting.size()));
        adding.put(extra, ThreadLocalRandom.current().nextInt(extra.getMaxLevel()) + 1);
        say(player, "enchanter.overflow", Map.of());
    }

    private boolean patient(org.bukkit.entity.HumanEntity who) {
        return who instanceof Player player && classes.has(player, RunesmithClass.ID, "upgrade-runes");
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (event.getView() instanceof AnvilView view && patient(event.getPlayer())) view.setMaximumRepairCost(Integer.MAX_VALUE);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent event) {
        AnvilView view = event.getView();
        if (event.getResult() == null || !patient(view.getPlayer())) return;
        double share = 1 - Math.clamp(classes.bonus((Player) view.getPlayer(), "anvil-discount"), 0, 1);
        view.setRepairCost(Math.clamp(Math.round(view.getRepairCost() * share), 1, MOST));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTake(InventoryClickEvent event) {
        if (event.getRawSlot() != 2 || !(event.getInventory() instanceof AnvilInventory anvil)
                || !(event.getWhoClicked() instanceof Player player) || !gate.enchanter(player)
                || event.getCurrentItem() == null || event.getCurrentItem().isEmpty()) return;
        ItemStack right = anvil.getItem(1);
        if (right != null && right.getType() == Material.ENCHANTED_BOOK
                && event.getView() instanceof AnvilView view && player.getLevel() >= view.getRepairCost()) classes.award(player, "bind");
    }
}
