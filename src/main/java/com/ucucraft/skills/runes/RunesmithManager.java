package com.ucucraft.skills.runes;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.PlayerProfile;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.smithing.ModifierService;
import com.ucucraft.skills.util.ActionBars;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;
import java.util.Map;

/**
 * The Runesmith's sneak-click away from the trim table: strip a curse, plus the plain right-click that reads a rune carved before 0.11. See docs/runesmith.md.
 */
public final class RunesmithManager implements Listener {

    private final LangManager lang;
    private final ConfigManager config;
    private final ClassManager classManager;
    private final RuneRegistry registry;
    private final RuneService runes;
    private final ModifierService modifiers;

    public RunesmithManager(LangManager lang, ConfigManager config,
                            ClassManager classManager, RuneRegistry registry,
                            RuneService runes, ModifierService modifiers) {
        this.lang = lang;
        this.config = config;
        this.classManager = classManager;
        this.registry = registry;
        this.runes = runes;
        this.modifiers = modifiers;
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
            ActionBars.send(player, lang.component("template-copy.how"));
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

    private String patternName(Rune rune) {
        return patternName(rune.id());
    }

    private String patternName(String id) {
        return lang.plain("runes.pattern-names." + (id == null ? "" : id.toLowerCase(Locale.ROOT)));
    }
}
