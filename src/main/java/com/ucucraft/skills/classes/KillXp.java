package com.ucucraft.skills.classes;

import java.util.Set;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;

/**
 * Class XP for kills: {@code melee-kill} and {@code sneak-kill} for hostile mobs killed by hand,
 * {@code ranged-kill} for hostile mobs and wild animals killed by the player's own arrow. Mobs
 * from spawners and eggs give nothing, so a mob farm doesn't level a class. Players give nothing.
 */
public final class KillXp implements Listener {

    private static final Set<SpawnReason> FARMED = Set.of(SpawnReason.SPAWNER, SpawnReason.SPAWNER_EGG,
            SpawnReason.TRIAL_SPAWNER, SpawnReason.CUSTOM, SpawnReason.COMMAND, SpawnReason.BREEDING);

    private final ClassManager classes;

    public KillXp(ClassManager classes) {
        this.classes = classes;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer == null || dead instanceof Player || FARMED.contains(dead.getEntitySpawnReason())
                || !(dead.getLastDamageCause() instanceof EntityDamageByEntityEvent hit)) {
            return;
        }
        Entity damager = hit.getDamager();
        boolean hostile = dead instanceof Enemy;
        if (damager instanceof Projectile arrow && killer.equals(arrow.getShooter())) {
            boolean wild = dead instanceof Animals && !(dead instanceof Tameable pet && pet.isTamed());
            if (hostile || wild) {
                classes.award(killer, "ranged-kill");
            }
        } else if (killer.equals(damager) && hostile) {
            classes.award(killer, "melee-kill");
            if (killer.isSneaking()) {
                classes.award(killer, "sneak-kill");
            }
        }
    }
}
