package com.ucucraft.skills.thief;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.ThiefClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.PlayerProfile;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.minigame.MinigameManager;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Picking locks: right-click a container on another country's land with a lockpick. Anyone can try
 * while the land is open to them; a Thief gets an easier lock and more loot by level
 * ({@link LockpickRules}). Winning the sequence game opens {@link LockpickLoot}. The owners are warned
 * and everyone nearby hears it, so the theft is risky.
 */
public final class ThiefManager implements Listener {

    private final LangManager lang;
    private final ConfigManager config;
    private final ClassManager classManager;
    private final MinigameManager minigames;
    private final Lockpick lockpick;
    private final CountriesHook countries;
    private final LockpickLoot loot;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public ThiefManager(LangManager lang, ConfigManager config, ClassManager classManager,
                        MinigameManager minigames, Lockpick lockpick, CountriesHook countries) {
        this.lang = lang;
        this.config = config;
        this.classManager = classManager;
        this.minigames = minigames;
        this.lockpick = lockpick;
        this.countries = countries;
        this.loot = new LockpickLoot(config, lang);
    }

    public void register(Plugin plugin) {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        plugin.getServer().getPluginManager().registerEvents(loot, plugin);
    }

    /** Before Countries answers the click, so the player doesn't also hear that containers stay shut. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (!config.raw().getBoolean("thief.enabled", true) || !config.raw().getBoolean("thief.lockpick.enabled", true)
                || event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || block == null || !(block.getState(false) instanceof Container)) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack pick = player.getInventory().getItemInMainHand();
        if (!lockpick.isLockpick(pick) || !countries.locked(player, block)) {
            return; // nothing keeps this player out: the container simply opens
        }
        event.setCancelled(true);
        if (minigames.playing(player)) {
            return;
        }
        Component refusal = countries.refusal(player, block);
        if (refusal != null) {
            lang.send(player, refusal);
            return;
        }
        long now = System.currentTimeMillis();
        long until = cooldowns.getOrDefault(player.getUniqueId(), 0L);
        if (now < until) {
            lang.send(player, "thief.lockpick-cooldown",
                    Map.of("seconds", String.valueOf((until - now) / 1000 + 1)));
            return;
        }
        LockpickRules rules = LockpickRules.of(config.raw(), thiefLevel(player));
        if (rules.cooldownSeconds() > 0) {
            cooldowns.put(player.getUniqueId(), now + rules.cooldownSeconds() * 1000L);
        }
        // The pick sits in the lock during the try, so leaving or hiding it doesn't save it.
        ItemStack inLock = pick.asOne();
        pick.subtract();
        playLoud(player, block.getLocation());
        countries.tried(player, block, classManager.has(player, ThiefClass.ID, "ghost"));
        minigames.start(player, "sequence", result -> finish(player, block, rules, inLock, result.won()),
                rules.game(Math.max(0, config.raw().getInt("thief.lockpick.answer-seconds"))));
    }

    private void finish(Player player, Block block, LockpickRules rules, ItemStack pick, boolean won) {
        playLoud(player, block.getLocation()); // the tell-tale click at the end
        boolean broke = !won && ThreadLocalRandom.current().nextDouble() < rules.breakChance();
        if (!broke) {
            player.getInventory().addItem(pick).values()
                    .forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
        if (!won) {
            lang.send(player, broke ? "thief.lockpick-broke" : "thief.lockpick-failed");
            return;
        }
        if (player.isDead() || !LockpickLoot.near(player, block)) {
            lang.send(player, "thief.lockpick-too-far");
            return;
        }
        Component refusal = countries.refusal(player, block); // the land may have closed meanwhile
        if (refusal != null) {
            lang.send(player, refusal);
            return;
        }
        List<Integer> inside = loot.stealable(block);
        if (inside.isEmpty()) {
            lang.send(player, "thief.lockpick-empty");
            return;
        }
        if (countries.picked(player, block)) {
            lang.send(player, "thief.lockpick-success");
            classManager.award(player, "lockpick");
            loot.open(player, block, inside, rules);
        }
    }

    private void playLoud(Player player, Location loc) {
        String key = config.raw().getString("thief.lockpick.sound", "minecraft:block.chain.break");
        if (key == null || key.isBlank() || loc.getWorld() == null
                || classManager.bonus(player, "quiet-lockpick") > 0) { // Quiet Picks makes no sound
            return;
        }
        float volume = (float) config.raw().getDouble("thief.lockpick.sound-volume", 4.0);
        loc.getWorld().playSound(Sound.sound(Key.key(key), Sound.Source.BLOCK, volume, 1f), loc.getX(), loc.getY(), loc.getZ());
    }

    private int thiefLevel(Player player) {
        PlayerProfile profile = classManager.profile(player);
        return profile.hasClass() && ThiefClass.ID.equalsIgnoreCase(profile.classId())
                ? profile.level() : 0;
    }
}
