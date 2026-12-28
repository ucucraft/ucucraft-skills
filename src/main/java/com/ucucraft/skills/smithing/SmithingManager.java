package com.ucucraft.skills.smithing;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.BlacksmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.minigame.MinigameManager;
import net.ucucraft.items.api.BlacksmithAccess;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.ServicePriority;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Craft permission and anvil reforging share the same live class check. */
public final class SmithingManager implements Listener, BlacksmithAccess {
    private static final NamespacedKey ITEM_ID = new NamespacedKey("ucucraftitems", "item_id");
    private final ClassManager classes;
    private final ConfigManager config;
    private final LangManager lang;
    private final ModifierService modifiers;
    private final ModifierRegistry registry;
    private final ModifierRoller roller;
    private final MinigameManager games;

    public SmithingManager(ClassManager classes, ConfigManager config, LangManager lang,
                           ModifierService modifiers, ModifierRegistry registry, ModifierRoller roller,
                           MinigameManager games) {
        this.classes = classes;
        this.config = config;
        this.lang = lang;
        this.modifiers = modifiers;
        this.registry = registry;
        this.roller = roller;
        this.games = games;
    }

    public void register(SkillsPlugin plugin) {
        plugin.getServer().getServicesManager().register(BlacksmithAccess.class, this, plugin, ServicePriority.Normal);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean canForge(Player player) {
        return config.raw().getBoolean("smithing.enabled", true)
                && BlacksmithClass.ID.equals(classes.profile(player).classId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHammer(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getClickedBlock() == null || !Tag.ANVIL.isTagged(event.getClickedBlock().getType())
                || !player.isSneaking()) {
            return;
        }
        var inv = player.getInventory();
        var hammerId = inv.getItemInOffHand().getPersistentDataContainer().get(ITEM_ID, PersistentDataType.STRING);
        if (!"blacksmith_hammer".equals(hammerId)) {
            return;
        }
        event.setCancelled(true);
        if (!canForge(player)) {
            lang.send(player, "smithing.hammer-class");
            return;
        }
        var gear = inv.getItemInMainHand();
        GearType type = GearType.of(gear.getType());
        if (gear.getAmount() != 1 || type == null || type == GearType.BOW) {
            lang.send(player, "smithing.hammer-gear");
            return;
        }
        if (modifiers.isDebuff(gear)) {
            modifiers.clearModifier(gear);
            inv.setItemInMainHand(gear);
            lang.send(player, "smithing.fix-done");
            classes.award(player, "fix");
            return;
        }
        // Masterwork and Grandmaster allow more forges on one item.
        int max = config.raw().getInt("smithing.reroll.max-rerolls", 5) + (int) classes.bonus(player, "rerolls");
        if (modifiers.rerollCount(gear) >= max) {
            lang.send(player, "smithing.reroll-limit", Map.of("max", String.valueOf(max)));
            return;
        }
        var pool = registry.forgeable(type, modifiers.modifierId(gear));
        if (pool.isEmpty()) {
            lang.send(player, "smithing.no-modifier");
            return;
        }
        if (!config.raw().getBoolean("smithing.game.enabled", true)) {
            var roll = roller.rollPositive("smithing", classes.profile(player).level(), type, classes.bonus(player, "forge-chance"))
                    .orElseGet(() -> new ModifierRoller.Roll(pool.get(ThreadLocalRandom.current().nextInt(pool.size())), 1));
            forge(player, gear, roll.modifier(), roll.tier());
            modifiers.incrementReroll(gear);
            inv.setItemInMainHand(gear);
            return;
        }
        if (games.playing(player)) return;
        // The forge is spent when the hammering starts, so walking off from a bad start saves nothing.
        modifiers.incrementReroll(gear);
        inv.setItemInMainHand(gear);
        ItemStack started = unworn(gear);
        games.start(player, "forge", result -> {
            ItemStack now = player.getInventory().getItemInMainHand();
            if (!player.isOnline() || !unworn(now).equals(started)) {
                lang.send(player, "smithing.game-dropped");
                return;
            }
            int stars = stars(player, result.score());
            Modifier modifier = pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
            lang.send(player, "smithing.game-score", Map.of("score", String.valueOf(result.score())));
            forge(player, now, modifier, Math.min(stars, modifier.maxTier()));
            player.getInventory().setItemInMainHand(now);
        });
    }

    /** What the score is worth: more stars for better strikes, one beyond the smith's level for a masterpiece. */
    private int stars(Player player, int score) {
        int level = Math.clamp(classes.profile(player).level(), 1, 4);
        int cap = config.raw().getInt("smithing.levels." + level + ".max-tier", 2);
        int stars = ForgeRules.stars(score, config.raw().getIntegerList("smithing.game.stars"), cap,
                config.raw().getInt("smithing.game.masterpiece", 90));
        // Steady Hand and Grandmaster: a chance of one more star, within the level.
        boolean lucky = stars < cap && ThreadLocalRandom.current().nextDouble() < classes.bonus(player, "forge-chance");
        return lucky ? stars + 1 : stars;
    }

    private void forge(Player player, ItemStack gear, Modifier modifier, int tier) {
        modifiers.apply(gear, modifier, tier, player);
        lang.send(player, "smithing.reroll-done", Map.of("name", modifier.tier(tier).name() + " <gold>" + "★".repeat(tier) + "</gold>"));
        classes.award(player, "forge");
    }

    /** The item as good as new: a hit taken while hammering doesn't make it another item. */
    private static ItemStack unworn(ItemStack item) {
        ItemStack copy = item.clone();
        copy.editMeta(Damageable.class, meta -> meta.setDamage(0));
        return copy;
    }
}
