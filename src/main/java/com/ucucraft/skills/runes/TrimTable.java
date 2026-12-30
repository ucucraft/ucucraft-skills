package com.ucucraft.skills.runes;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.util.ActionBars;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The trim table: the only way to put Runesmith templates on gear. Each template adds trim points
 * to its enchantment ({@link TrimPoints}); every whole point is one level, up to the trim cap.
 * Templates stack, and vanilla's item and conflict rules apply. The menu is the smithing table's
 * screen, but not a smithing table: no smithing recipe works in it. It previews two player inventory slots, so the originals stay in the player's inventory through disconnects and reloads.
 */
public final class TrimTable implements Listener {
    // The smithing screen's slots.
    private static final int TEMPLATE = 0;
    private static final int GEAR = 1;
    private static final int COST = 2;
    private static final int RESULT = 3;
    private final RuneRegistry registry;
    private final EnchantmentGate gate;
    private final LangManager lang;
    private final ConfigManager config;
    private final ClassManager classes;

    public TrimTable(RuneRegistry registry, EnchantmentGate gate, LangManager lang, ConfigManager config,
                     ClassManager classes) {
        this.registry = registry;
        this.gate = gate;
        this.lang = lang;
        this.config = config;
        this.classes = classes;
    }

    /** What one more template would do, or why it can't. */
    private record Quote(Enchantment enchant, int from, int to, double points, int cost, Component refusal) {
        boolean ok() {
            return refusal == null;
        }
    }

    private final class Session implements InventoryHolder {
        final Location table;
        final Inventory view;
        int gearSlot = -1;
        int trimSlot = -1;
        ItemStack quotedGear;
        ItemStack quotedTrim;
        Quote quote;

        Session(Location table) {
            this.table = table;
            view = Bukkit.createInventory(this, InventoryType.SMITHING, lang.component("trim-table.window"));
        }

        @Override
        public Inventory getInventory() { return view; }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void open(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND
                || event.useInteractedBlock() == Event.Result.DENY || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.ENCHANTING_TABLE
                || !gate.enchanter(event.getPlayer()) || !event.getPlayer().isSneaking()
                || !event.getPlayer().getInventory().getItemInMainHand().getType().isAir()) return;
        event.setCancelled(true);
        Session session = new Session(event.getClickedBlock().getLocation());
        render(session, event.getPlayer());
        event.getPlayer().openInventory(session.view);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void hint(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        InventoryType type = event.getInventory().getType();
        if (type == InventoryType.ENCHANTING && gate.enchanter(player)) {
            ActionBars.send(player, lang.component("trim-table.hint"));
        } else if (type == InventoryType.ANVIL && !gate.enchanter(player)) {
            ActionBars.send(player, lang.component("trim-table.anvil-hint"));
        }
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Session) event.setCancelled(true);
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Session s)) return;
        boolean denied = event.isCancelled();
        event.setCancelled(true);
        if (denied || !(event.getWhoClicked() instanceof Player player)
                || (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT && !event.getClick().isShiftClick())) return;
        if (!gate.enchanter(player) || !player.getWorld().equals(s.table.getWorld()) || player.getLocation().distanceSquared(s.table) > 64
                || s.table.getBlock().getType() != Material.ENCHANTING_TABLE) {
            player.closeInventory();
            return;
        }
        if (event.getRawSlot() >= s.view.getSize() && event.getClickedInventory() != null) {
            ItemStack selected = event.getCurrentItem();
            if (selected == null || selected.getType().isAir()) return;
            if (registry.tableEnchantment(selected) != null) s.trimSlot = event.getSlot();
            else s.gearSlot = event.getSlot();
        } else if (event.getRawSlot() == GEAR) s.gearSlot = -1;
        else if (event.getRawSlot() == TEMPLATE) s.trimSlot = -1;
        else if (event.getRawSlot() == RESULT) apply(s, player);
        render(s, player);
    }

    private ItemStack selected(Player player, int slot) {
        return slot < 0 ? null : player.getInventory().getItem(slot);
    }

    private void render(Session s, Player player) {
        ItemStack gear = selected(player, s.gearSlot);
        ItemStack trim = selected(player, s.trimSlot);
        s.view.setItem(GEAR, gear == null ? null : gear.clone());
        s.view.setItem(TEMPLATE, trim == null ? null : trim.clone());
        s.quotedGear = null;
        s.quote = null;
        ItemStack preview = null;
        ItemStack cost = null;
        if (gear != null && trim != null) {
            Quote quote = quote(player, gear, registry.tableEnchantment(trim));
            if (quote.ok()) {
                s.quote = quote;
                s.quotedGear = gear.clone();
                s.quotedTrim = trim.clone();
                preview = gear.clone();
                cost = button(Material.EXPERIENCE_BOTTLE, lang.component("trim-table.cost", Map.of("cost", Integer.toString(quote.cost()))));
                preview.addUnsafeEnchantment(quote.enchant(), quote.to());
                List<Component> lore = List.of(
                        lang.component("trim-table.confirm", Map.of("cost", Integer.toString(quote.cost()))),
                        lang.component("trim-table.points", Map.of(
                                "before", points(gate.trimPoints(gear, quote.enchant())),
                                "after", points(quote.points()),
                                "per", points(perTemplate(player)))));
                preview.editMeta(meta -> meta.lore(lore));
            } else preview = button(Material.BARRIER, quote.refusal());
        }
        s.view.setItem(COST, cost);
        s.view.setItem(RESULT, preview);
    }

    private static ItemStack button(Material material, Component name) {
        ItemStack icon = new ItemStack(material);
        icon.editMeta(meta -> meta.displayName(name));
        return icon;
    }

    private Quote refuse(String key, Map<String, String> args) {
        return new Quote(null, 0, 0, 0, 0, lang.component(key, args));
    }

    private Quote quote(Player player, ItemStack gear, Enchantment enchant) {
        if (enchant == null || gear.getAmount() != 1 || gear.getMaxStackSize() != 1
                || !enchant.canEnchantItem(gear) || gate.isBanned(enchant)) {
            return refuse("trim-table.unavailable", Map.of());
        }
        for (var existing : gear.getEnchantments().keySet()) {
            if (!existing.equals(enchant) && enchant.conflictsWith(existing)) {
                return refuse("trim-table.conflict", Map.of("existing", enchantName(existing)));
            }
        }
        Rune rune = registry.byEnchantment(enchant);
        int minLevel = rune == null ? 1 : rune.minClassLevel();
        if (classLevel(player) < minLevel) {
            return refuse("trim-table.needs-level", Map.of("level", Integer.toString(minLevel)));
        }
        if (!gear.getType().getEquipmentSlot().isArmor() && !classes.has(player, RunesmithClass.ID, "gear-runes")) {
            return refuse("trim-table.needs-gear-runes", Map.of(
                    "node", lang.plain("tree." + RunesmithClass.ID + ".gear-runes.name")));
        }
        int cap = gate.trimCap(enchant);
        int from = gear.getEnchantmentLevel(enchant);
        double points = gate.trimPoints(gear, enchant) + perTemplate(player);
        int to = TrimPoints.level(points, cap);
        if (from >= cap || to <= from) {
            return refuse("trim-table.at-max", Map.of("max", RuneService.roman(cap)));
        }
        int cost = TrimPoints.cost(config.raw().getInt("enchanting.trim-level-cost", 2), to - from,
                classes.bonus(player, "trim-xp-discount"));
        return new Quote(enchant, from, to, points, cost, null);
    }

    private void apply(Session s, Player player) {
        if (!gate.enchanter(player) || s.quote == null) return;
        ItemStack gear = selected(player, s.gearSlot);
        ItemStack trim = selected(player, s.trimSlot);
        if (gear == null || trim == null || !s.quotedGear.equals(gear) || !s.quotedTrim.equals(trim)) return;
        Quote quote = quote(player, gear, registry.tableEnchantment(trim));
        if (!quote.ok() || !quote.enchant().equals(s.quote.enchant()) || quote.to() != s.quote.to()
                || quote.cost() != s.quote.cost()) return;
        if (player.getLevel() < quote.cost()) {
            lang.send(player, "trim-table.low-xp");
            return;
        }
        var result = gear.clone();
        result.addUnsafeEnchantment(quote.enchant(), quote.to());
        boolean spared = ThreadLocalRandom.current().nextDouble() < classes.bonus(player, "spare-template");
        gate.recordTrim(result, quote.enchant(), quote.to(), quote.points(), !spared);
        var bag = player.getInventory();
        bag.setItem(s.gearSlot, result);
        if (!spared) bag.setItem(s.trimSlot, trim.getAmount() == 1 ? null : trim.asQuantity(trim.getAmount() - 1));
        player.giveExpLevels(-quote.cost());
        lang.send(player, spared ? "trim-table.spared" : "trim-table.applied", Map.of(
                "enchantment", enchantName(quote.enchant()), "roman", RuneService.roman(quote.to())));
        for (int i = quote.from(); i < quote.to(); i++) classes.award(player, "trim");
    }

    private int classLevel(Player player) {
        var profile = classes.profile(player);
        return RunesmithClass.ID.equalsIgnoreCase(profile.classId()) ? profile.level() : 0;
    }

    private double perTemplate(Player player) {
        Map<Integer, Double> table = new LinkedHashMap<>();
        var section = config.raw().getConfigurationSection("enchanting.trim-points");
        if (section != null) {
            for (String key : section.getKeys(false)) {
                try {
                    table.put(Integer.parseInt(key), section.getDouble(key));
                } catch (NumberFormatException ignored) {
                    // not a level
                }
            }
        }
        return TrimPoints.perTemplate(table, classLevel(player));
    }

    private static String points(double value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.contains(".") ? text.replaceAll("0+$", "").replaceAll("\\.$", "") : text;
    }

    static String enchantName(Enchantment enchantment) {
        String id = enchantment.getKey().getKey().replace('_', ' ');
        return Character.toUpperCase(id.charAt(0)) + id.substring(1);
    }

    public void closeViews() {
        for (var player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Session) player.closeInventory();
        }
    }
}
