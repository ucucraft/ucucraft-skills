package com.ucucraft.skills.harpooner;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.HarpoonerClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * The trident as a sword: it swings at a sword's speed, sweeps, breaks shields and, for a few
 * seconds, calls lightning. Thrown, it comes back and drags what it hits. Works for every item
 * built on a trident, harpoons included.
 */
public final class HarpoonerCombat implements Listener, Runnable {

    private record Swing(UUID target, int tick, boolean sweeps) {}

    private static final NamespacedKey SPEED = new NamespacedKey("skills", "trident_speed");

    private final Plugin plugin;
    private final ConfigManager config;
    private final ClassManager classes;
    private final LangManager lang;
    private final Map<UUID, Swing> swings = new HashMap<>();
    private final Map<UUID, Long> stormUntil = new HashMap<>();
    private final Map<UUID, Long> stormReady = new HashMap<>();
    private boolean sweeping;

    public HarpoonerCombat(Plugin plugin, ConfigManager config, ClassManager classes, LangManager lang) {
        this.plugin = plugin;
        this.config = config;
        this.classes = classes;
        this.lang = lang;
    }

    // --- Speed ------------------------------------------------------------------------------

    /** Every other tick, for tridents that reach the hand without a slot change. */
    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            speed(player, player.getInventory().getItemInMainHand());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeld(PlayerItemHeldEvent event) {
        speed(event.getPlayer(), event.getPlayer().getInventory().getItem(event.getNewSlot()));
    }

    private void speed(Player player, ItemStack held) {
        AttributeInstance speed = player.getAttribute(Attribute.ATTACK_SPEED);
        if (speed == null) {
            return;
        }
        boolean on = trident(held) && classes.is(player, HarpoonerClass.ID);
        boolean has = speed.getModifier(SPEED) != null;
        if (on && !has) {
            speed.addTransientModifier(new AttributeModifier(SPEED, config.raw().getDouble("harpooner.attack-speed", 0.5),
                    AttributeModifier.Operation.ADD_NUMBER));
        } else if (!on && has) {
            speed.removeModifier(SPEED);
        }
    }

    private static boolean trident(ItemStack item) {
        return item != null && item.getType() == Material.TRIDENT;
    }

    // --- In the hand ------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void beforeSwing(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        swings.remove(player.getUniqueId());
        if (event.willAttack() && player.getAttackCooldown() > 0.9f && trident(player.getInventory().getItemInMainHand())
                && classes.is(player, HarpoonerClass.ID)) {
            // As with a sword, a sprinting or falling hit does not sweep.
            boolean sweeps = !player.isSprinting() && player.isOnGround();
            swings.put(player.getUniqueId(), new Swing(event.getAttacked().getUniqueId(), Bukkit.getCurrentTick(), sweeps));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        boolean thrown = event.getDamager() instanceof Trident;
        Player player = attacker(event);
        if (player == null || sweeping || !classes.is(player, HarpoonerClass.ID)) {
            return;
        }
        Swing swing = thrown ? null : swings.get(player.getUniqueId());
        if (!thrown && !lands(swing, event)) {
            return;
        }
        double share = thrown ? classes.bonus(player, "throw-damage") : 0;
        if (player.isInWaterOrRain()) {
            share += classes.bonus(player, "wet-damage");
        }
        double damage = event.getDamage() * (1 + share);
        if (storming(player)) {
            damage += config.raw().getDouble("harpooner.storm.damage", 3);
        }
        event.setDamage(damage);
    }

    /** What a hit does besides its damage, once nothing has cancelled it. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterDamage(EntityDamageByEntityEvent event) {
        Player player = attacker(event);
        if (player == null || sweeping || !(event.getEntity() instanceof LivingEntity target) || !classes.is(player, HarpoonerClass.ID)) {
            return;
        }
        if (event.getDamager() instanceof Trident) {
            if (classes.has(player, HarpoonerClass.ID, "drag")) {
                plugin.getServer().getScheduler().runTask(plugin, () -> drag(player, target));
            }
        } else {
            Swing swing = swings.remove(player.getUniqueId());
            if (!lands(swing, event)) {
                return;
            }
            if (target instanceof Player defender && defender.isBlocking() && classes.has(player, HarpoonerClass.ID, "shield-breaker")) {
                breakShield(defender);
            }
            if (swing.sweeps() && classes.has(player, HarpoonerClass.ID, "wide-swing")) {
                sweep(player, target, event.getDamage());
            }
        }
        if (storming(player)) {
            target.getWorld().strikeLightningEffect(target.getLocation());
        }
    }

    private static Player attacker(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Trident trident) {
            return trident.getShooter() instanceof Player player ? player : null;
        }
        return event.getCause() == DamageCause.ENTITY_ATTACK && event.getDamager() instanceof Player player ? player : null;
    }

    private static boolean lands(Swing swing, EntityDamageByEntityEvent event) {
        return swing != null && swing.tick() == Bukkit.getCurrentTick() && swing.target().equals(event.getEntity().getUniqueId());
    }

    private void sweep(Player player, LivingEntity target, double damage) {
        double hit = 1 + damage * classes.bonus(player, "sweep");
        sweeping = true;
        try {
            for (Entity near : target.getNearbyEntities(1, 0.25, 1)) {
                if (near instanceof LivingEntity other && !other.equals(player) && !(other instanceof ArmorStand)
                        && !(other instanceof Tameable pet && player.getUniqueId().equals(pet.getOwnerUniqueId()))
                        && !other.equals(player.getVehicle()) && other.getLocation().distanceSquared(player.getLocation()) < 9) {
                    // Claims, allies and battles judge it as this player's hit.
                    other.damage(hit, player);
                }
            }
        } finally {
            sweeping = false;
        }
        Vector ahead = player.getLocation().getDirection().setY(0);
        if (ahead.lengthSquared() > 0) {
            ahead.normalize();
        }
        player.getWorld().spawnParticle(Particle.SWEEP_ATTACK, player.getLocation().add(ahead).add(0, player.getHeight() * 0.5, 0), 1, 0, 0, 0, 0);
        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1f, 1f);
    }

    private void breakShield(Player defender) {
        int ticks = config.raw().getInt("harpooner.shield-seconds", 5) * 20;
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            defender.setCooldown(Material.SHIELD, ticks);
            defender.clearActiveItem();
            defender.getWorld().playSound(defender.getLocation(), Sound.ITEM_SHIELD_BREAK, 0.8f, 0.9f);
        });
    }

    // --- Thrown -----------------------------------------------------------------------------

    @EventHandler(ignoreCancelled = true)
    public void onThrow(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof Trident trident && trident.getShooter() instanceof Player player) {
            int back = (int) classes.bonus(player, "return");
            if (back > trident.getLoyaltyLevel()) {
                trident.setLoyaltyLevel(back);
            }
        }
    }

    private void drag(Player player, LivingEntity target) {
        if (!player.isOnline() || !target.isValid() || !player.getWorld().equals(target.getWorld())) {
            return;
        }
        Vector to = player.getLocation().toVector().subtract(target.getLocation().toVector());
        double distance = to.length();
        AttributeInstance firm = target.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
        double give = 1 - Math.clamp(firm == null ? 0 : firm.getValue(), 0, 1);
        if (distance < 2 || give <= 0) {
            return;
        }
        double pull = Math.min(config.raw().getDouble("harpooner.drag.max-speed", 1.3), distance * 0.12) * give;
        target.setVelocity(to.normalize().multiply(pull).setY(Math.min(0.45, 0.2 + distance * 0.01) * give));
        target.getWorld().playSound(target.getLocation(), Sound.ENTITY_FISHING_BOBBER_RETRIEVE, 1f, 0.7f);
    }

    // --- Storm Call -------------------------------------------------------------------------

    /** Sneak and swap hands with a trident: for a few seconds its hits bring lightning. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCall(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking() || !trident(player.getInventory().getItemInMainHand())
                || !classes.has(player, HarpoonerClass.ID, "storm-call")) {
            return;
        }
        event.setCancelled(true);
        long now = System.currentTimeMillis();
        long ready = stormReady.getOrDefault(player.getUniqueId(), 0L);
        if (now < ready) {
            lang.send(player, "harpooner.storm-wait", Map.of("seconds", String.valueOf(Math.ceilDiv(ready - now, 1000))));
            return;
        }
        long seconds = config.raw().getLong("harpooner.storm.seconds", 10);
        stormUntil.put(player.getUniqueId(), now + seconds * 1000);
        stormReady.put(player.getUniqueId(), now + config.raw().getLong("harpooner.storm.cooldown-seconds", 90) * 1000);
        player.getWorld().playSound(player.getLocation(), Sound.ITEM_TRIDENT_THUNDER, 0.7f, 1.2f);
        player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, player.getLocation().add(0, 1, 0), 40, 0.5, 0.8, 0.5, 0.1);
        lang.send(player, "harpooner.storm", Map.of("seconds", String.valueOf(seconds)));
    }

    private boolean storming(Player player) {
        return System.currentTimeMillis() < stormUntil.getOrDefault(player.getUniqueId(), 0L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        swings.remove(id);
        stormUntil.remove(id);
        // stormReady stays, so rejoining does not refill it.
    }
}
