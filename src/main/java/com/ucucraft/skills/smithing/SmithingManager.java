package com.ucucraft.skills.smithing;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.BlacksmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.minigame.MinigameManager;
import net.kyori.adventure.title.Title;
import net.ucucraft.items.api.BlacksmithAccess;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.inventory.PrepareSmithingEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.ServicePriority;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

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
    private SkillsPlugin plugin;
    private Chooser chooser;

    /** The forge window. choose gets a modifier's id, or null for luck. */
    public interface Chooser {
        void open(Player player, ItemStack gear, int used, int max, Consumer<String> choose);
    }

    /** Without one, every forge is luck. */
    public void chooser(Chooser chooser) {
        this.chooser = chooser;
    }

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
        this.plugin = plugin;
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
        int max = maxForges(player);
        if (modifiers.rerollCount(gear) >= max) {
            lang.send(player, "smithing.reroll-limit", Map.of("max", String.valueOf(max)));
            return;
        }
        var pool = registry.forgeable(type, modifiers.modifierId(gear));
        if (pool.isEmpty()) {
            lang.send(player, "smithing.no-modifier");
            return;
        }
        if (games.playing(player)) return;
        if (chooser == null || !config.raw().getBoolean("smithing.choice.enabled", true)) {
            forge(player, gear, type, null);
            return;
        }
        ItemStack shown = unworn(gear);
        Location anvil = event.getClickedBlock().getLocation();
        chooser.open(player, gear.clone(), modifiers.rerollCount(gear), max, id ->
                // The window gives the player's hands and place back first.
                plugin.getServer().getScheduler().runTaskLater(plugin, () -> chosen(player, anvil, shown, id), 5));
    }

    /** The forge picked in the window, if everything is still as it was when the window opened. */
    private void chosen(Player player, Location anvil, ItemStack shown, String id) {
        if (!player.isOnline() || player.isDead()) return;
        ItemStack gear = player.getInventory().getItemInMainHand();
        Modifier modifier = id == null ? null : registry.get(id);
        GearType type = GearType.of(gear.getType());
        boolean same = unworn(gear).equals(shown) && player.getWorld().equals(anvil.getWorld())
                && player.getLocation().distanceSquared(anvil.toCenterLocation()) < 49 && Tag.ANVIL.isTagged(anvil.getBlock().getType());
        if (!same || !canForge(player) || games.playing(player) || modifiers.rerollCount(gear) >= maxForges(player)
                || id != null && (modifier == null || !modifier.positive() || !modifier.appliesTo(type)
                || classes.profile(player).level() < levelFor(modifier.rarity()))) {
            lang.send(player, "smithing.game-dropped");
            return;
        }
        forge(player, gear, type, modifier);
    }

    private int maxForges(Player player) {
        return config.raw().getInt("smithing.reroll.max-rerolls", 5) + (int) classes.bonus(player, "rerolls");
    }

    /** The smith level from which modifiers of this rarity can be picked. */
    public int levelFor(Rarity rarity) {
        return config.raw().getInt("smithing.choice.levels." + rarity.id(), rarity.ordinal() + 1);
    }

    /** Hammers at the picked modifier, or at whatever comes up when none is. */
    private void forge(Player player, ItemStack gear, GearType type, Modifier picked) {
        var inv = player.getInventory();
        var pool = registry.forgeable(type, modifiers.modifierId(gear));
        if (!config.raw().getBoolean("smithing.game.enabled", true)) {
            var roll = roller.rollPositive("smithing", classes.profile(player).level(), type, classes.bonus(player, "forge-chance"))
                    .orElseGet(() -> new ModifierRoller.Roll(roller.pick(pool), 1));
            finish(player, gear, picked != null ? picked : roll.modifier(), roll.tier(), null);
            modifiers.incrementReroll(gear);
            inv.setItemInMainHand(gear);
            return;
        }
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
            finish(player, now, picked != null ? picked : roller.pick(pool), stars(player, result.score()), result.score());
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

    private void finish(Player player, ItemStack gear, Modifier modifier, int stars, Integer score) {
        // Going for more stars of what the item has never costs it the ones it got.
        int had = modifier.id().equals(modifiers.modifierId(gear)) ? modifiers.modifierTier(gear) : 0;
        int tier = Math.min(Math.max(stars, had), modifier.maxTier());
        modifiers.apply(gear, modifier, tier, player);
        String name = modifier.tier(tier).name() + " <gold>" + "★".repeat(tier) + "</gold>";
        if (score != null) {
            player.showTitle(Title.title(lang.parse(name, Map.of()),
                    lang.component(had > stars ? "smithing.game-kept" : "smithing.game-score", Map.of("score", String.valueOf(score))),
                    Title.Times.times(Duration.ZERO, Duration.ofSeconds(3), Duration.ofMillis(500))));
        }
        lang.send(player, "smithing.reroll-done", Map.of("name", name));
        classes.award(player, "forge");
    }

    /** Gear from a blacksmith's own hands is better than anyone else's, more so with each level. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCraft(PrepareItemCraftEvent event) {
        ItemStack result = event.getInventory().getResult();
        if (result == null || event.isRepair() || !(event.getView().getPlayer() instanceof Player player)) return;
        GearType type = GearType.of(result.getType());
        if (type == null || type == GearType.BOW || result.getAmount() != 1 || !canForge(player)
                || modifiers.hasModifier(result) || modifiers.isSmithMade(result)) {
            return;
        }
        List<Double> percent = config.raw().getDoubleList("smithing.craft-bonus");
        double bonus = percent.isEmpty() ? 0 : percent.get(Math.clamp(classes.profile(player).level(), 1, percent.size()) - 1) / 100;
        if (bonus <= 0) return;
        result = result.clone();
        modifiers.craft(result, bonus, player);
        event.getInventory().setResult(result);
    }

    /** Diamond to netherite: the tool takes netherite's numbers, with the smith's work on top. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onUpgrade(PrepareSmithingEvent event) {
        ItemStack result = event.getResult();
        ItemStack base = event.getInventory().getInputEquipment();
        if (result == null || base == null || result.getType() == base.getType()
                || result.getPersistentDataContainer().has(ITEM_ID)) {
            return;
        }
        result = result.clone();
        if (!modifiers.remake(result)) return;
        modifiers.refresh(result, registry);
        event.setResult(result);
    }

    /** The item as good as new: a hit taken while hammering doesn't make it another item. */
    private static ItemStack unworn(ItemStack item) {
        ItemStack copy = item.clone();
        copy.editMeta(Damageable.class, meta -> meta.setDamage(0));
        return copy;
    }
}
