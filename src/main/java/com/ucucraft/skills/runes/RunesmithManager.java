package com.ucucraft.skills.runes;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.PlayerProfile;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.smithing.ModifierService;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.persistence.PersistentDataType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Runesmith's sneak-click abilities away from the trim table: duplicate a template and strip a
 * curse, plus the plain right-click that reads a rune carved before 0.11. See docs/runesmith.md.
 */
public final class RunesmithManager implements Listener {

    private static final Map<Material, TrimMaterial> TRIM_INGREDIENTS = Map.ofEntries(
            Map.entry(Material.COPPER_INGOT, TrimMaterial.COPPER),
            Map.entry(Material.IRON_INGOT, TrimMaterial.IRON),
            Map.entry(Material.GOLD_INGOT, TrimMaterial.GOLD),
            Map.entry(Material.LAPIS_LAZULI, TrimMaterial.LAPIS),
            Map.entry(Material.REDSTONE, TrimMaterial.REDSTONE),
            Map.entry(Material.AMETHYST_SHARD, TrimMaterial.AMETHYST),
            Map.entry(Material.EMERALD, TrimMaterial.EMERALD),
            Map.entry(Material.QUARTZ, TrimMaterial.QUARTZ),
            Map.entry(Material.DIAMOND, TrimMaterial.DIAMOND),
            Map.entry(Material.NETHERITE_INGOT, TrimMaterial.NETHERITE));

    private final SkillsPlugin plugin;
    private final LangManager lang;
    private final ConfigManager config;
    private final ClassManager classManager;
    private final RuneRegistry registry;
    private final RuneRoller roller;
    private final RuneService runes;
    private final ModifierService modifiers;
    private final NamespacedKey copiesRemainingKey;
    private final NamespacedKey copyFlagKey;

    public RunesmithManager(SkillsPlugin plugin, LangManager lang, ConfigManager config,
                            ClassManager classManager, RuneRegistry registry,
                            RuneRoller roller, RuneService runes, ModifierService modifiers) {
        this.plugin = plugin;
        this.lang = lang;
        this.config = config;
        this.classManager = classManager;
        this.registry = registry;
        this.roller = roller;
        this.runes = runes;
        this.modifiers = modifiers;
        this.copiesRemainingKey = new NamespacedKey(plugin, "rune_template_copies_remaining");
        this.copyFlagKey = new NamespacedKey(plugin, "rune_template_is_copy");
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (!enabled() || event.getHand() != EquipmentSlot.HAND
                || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack main = player.getInventory().getItemInMainHand();
        int level = runesmithLevel(player);
        if (level == 0) {
            return;
        }
        if (!player.isSneaking()) {
            if (runes.hasRune(main)) {
                readRune(player, main);
            }
            return; // never intercepts a plain right-click
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && event.getClickedBlock() != null
                && event.getClickedBlock().getType() == Material.ENCHANTING_TABLE) {
            return; // the trim table
        }
        if (registry.tableEnchantment(main) != null) {
            event.setCancelled(true);
            duplicate(player, main);
            return;
        }
        if (cursed(main)) {
            event.setCancelled(true);
            stripCurse(player, main);
        }
    }

    private void readRune(Player player, ItemStack item) {
        Rune rune = registry.get(runes.patternId(item));
        String modifier = modifiers.hasModifier(item)
                ? modifiers.modifierId(item) + " " + RuneService.roman(modifiers.modifierTier(item))
                : "-";
        lang.send(player, "runes.read-header");
        lang.send(player, "runes.read-line", Map.of(
                "rune", rune == null ? runes.patternId(item) : patternName(rune),
                "roman", RuneService.roman(runes.level(item)),
                "modifier", modifier,
                "rerolls", String.valueOf(modifiers.rerollCount(item))));
        if (runes.isCursed(item)) {
            lang.send(player, "runes.read-cursed");
        }
    }

    /**
     * Duplicating a template spends its budget, not just a flat cost: the first duplication of a
     * given template stamps it with a copy budget picked from the trim material's tier
     * ({@code runes.duplication.max-copies}), every duplication after that spends the same budget
     * down by one, and the resulting copy is flagged so it can never be duplicated itself — no
     * duplication chains, and a template is refused outright once its own budget hits 0.
     */
    private void duplicate(Player player, ItemStack template) {
        if (!classManager.has(player, "runesmith", "copy-templates")) {
            classManager.sendLocked(player, "runesmith", "copy-templates");
            return;
        }
        if (isCopy(template)) {
            lang.send(player, "runes.duplicate-is-copy");
            return;
        }
        if (template.getAmount() != 1) {
            lang.send(player, "runes.duplicate-need-single");
            return;
        }
        Integer remaining = copiesRemaining(template);
        if (remaining != null && remaining <= 0) {
            lang.send(player, "runes.duplicate-exhausted");
            return;
        }
        TrimMaterial material = bestOwnedMaterial(player);
        if (material == null) {
            lang.send(player, "runes.duplicate-need-material");
            return;
        }
        List<String> cost = config.raw().getStringList("runes.duplication.cost");
        if (!hasCost(player, cost)) {
            lang.send(player, "runes.duplicate-need-materials", Map.of("cost", String.join(", ", cost)));
            return;
        }
        if (remaining == null) {
            remaining = roller.maxCopies(roller.materialTier(material)) + (int) classManager.bonus(player, "extra-copies");
        }
        payCost(player, cost);
        removeOneMaterial(player, material);
        remaining -= 1;

        ItemMeta meta = template.getItemMeta();
        meta.getPersistentDataContainer().set(copiesRemainingKey, PersistentDataType.INTEGER, remaining);
        template.setItemMeta(meta);
        player.getInventory().setItemInMainHand(template);

        ItemStack extra = template.clone();
        extra.setAmount(1);
        ItemMeta extraMeta = extra.getItemMeta();
        extraMeta.getPersistentDataContainer().remove(copiesRemainingKey);
        extraMeta.getPersistentDataContainer().set(copyFlagKey, PersistentDataType.BYTE, (byte) 1);
        extra.setItemMeta(extraMeta);
        giveBack(player, extra);

        lang.send(player, "runes.duplicate-done", Map.of("remaining", String.valueOf(remaining)));
        classManager.award(player, "duplicate");
    }

    private Integer copiesRemaining(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        var pdc = item.getItemMeta().getPersistentDataContainer();
        return pdc.has(copiesRemainingKey, PersistentDataType.INTEGER)
                ? pdc.get(copiesRemainingKey, PersistentDataType.INTEGER) : null;
    }

    /** Flags a template as a copy so it can never be duplicated. */
    void markCopy(ItemStack template) {
        template.editMeta(meta -> {
            meta.getPersistentDataContainer().remove(copiesRemainingKey);
            meta.getPersistentDataContainer().set(copyFlagKey, PersistentDataType.BYTE, (byte) 1);
        });
    }

    private boolean isCopy(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(copyFlagKey, PersistentDataType.BYTE);
    }

    private void stripCurse(Player player, ItemStack item) {
        if (!classManager.has(player, "runesmith", "strip-curses")) {
            classManager.sendLocked(player, "runesmith", "strip-curses");
            return;
        }
        runes.stripCurse(item);
        player.getInventory().setItemInMainHand(item);
        lang.send(player, "runes.strip-done");
        classManager.award(player, "strip");
    }

    /** A rune-curse from an old carve, or a vanilla curse from loot. */
    private static boolean cursed(ItemStack item) {
        return item != null && (item.containsEnchantment(Enchantment.BINDING_CURSE)
                || item.containsEnchantment(Enchantment.VANISHING_CURSE));
    }

    // --- Helpers --------------------------------------------------------------------------------

    private boolean enabled() {
        return config.raw().getBoolean("runes.enabled", true);
    }

    private int runesmithLevel(Player player) {
        PlayerProfile profile = classManager.profile(player);
        return profile.hasClass() && RunesmithClass.ID.equalsIgnoreCase(profile.classId())
                ? profile.level() : 0;
    }

    /** The highest-tier trim material the player is carrying anywhere in their inventory, if any. */
    private TrimMaterial bestOwnedMaterial(Player player) {
        TrimMaterial best = null;
        int bestTier = 0;
        for (Map.Entry<Material, TrimMaterial> e : TRIM_INGREDIENTS.entrySet()) {
            if (!player.getInventory().containsAtLeast(new ItemStack(e.getKey()), 1)) {
                continue;
            }
            int tier = roller.materialTier(e.getValue());
            if (tier > bestTier) {
                bestTier = tier;
                best = e.getValue();
            }
        }
        return best;
    }

    private void removeOneMaterial(Player player, TrimMaterial material) {
        for (Map.Entry<Material, TrimMaterial> e : TRIM_INGREDIENTS.entrySet()) {
            if (e.getValue() == material) {
                player.getInventory().removeItem(new ItemStack(e.getKey(), 1));
                return;
            }
        }
    }

    private String patternName(Rune rune) {
        return patternName(rune.id());
    }

    private String patternName(String id) {
        return lang.plain("runes.pattern-names." + (id == null ? "" : id.toLowerCase(Locale.ROOT)));
    }

    /** Cost list parsing shared with the hunter's reroll cost, "MATERIAL:amount" per entry. */
    private boolean hasCost(Player player, List<String> cost) {
        for (Map.Entry<Material, Integer> e : parseCost(cost).entrySet()) {
            if (!player.getInventory().containsAtLeast(new ItemStack(e.getKey()), e.getValue())) {
                return false;
            }
        }
        return true;
    }

    private void payCost(Player player, List<String> cost) {
        for (Map.Entry<Material, Integer> e : parseCost(cost).entrySet()) {
            player.getInventory().removeItem(new ItemStack(e.getKey(), e.getValue()));
        }
    }

    private Map<Material, Integer> parseCost(List<String> cost) {
        Map<Material, Integer> parsed = new LinkedHashMap<>();
        for (String entry : cost) {
            String[] parts = entry.split(":", 2);
            Material material = Material.matchMaterial(parts[0]);
            if (material == null) {
                continue;
            }
            int amount = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 1;
            parsed.merge(material, amount, Integer::sum);
        }
        return parsed;
    }

    /** To the cursor while a table or chest is open, where it shows; otherwise to the hand it came from. */
    private void giveBack(Player player, ItemStack item) {
        ItemStack cursor = player.getItemOnCursor();
        InventoryType open = player.getOpenInventory().getType();
        if (open == InventoryType.CRAFTING || open == InventoryType.CREATIVE) {
            if (player.getInventory().getItemInMainHand().isEmpty()) {
                player.getInventory().setItemInMainHand(item);
                return;
            }
        } else if (cursor.isEmpty()) {
            player.setItemOnCursor(item);
            return;
        }
        Map<Integer, ItemStack> overflow = player.getInventory().addItem(item);
        for (ItemStack leftover : overflow.values()) {
            player.getWorld().dropItem(player.getLocation(), leftover);
        }
    }

}
