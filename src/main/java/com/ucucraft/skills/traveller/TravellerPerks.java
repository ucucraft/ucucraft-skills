package com.ucucraft.skills.traveller;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.TravellerClass;
import com.ucucraft.skills.config.ConfigManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityMountEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Easier roads, faster mounts, rest on the way, and XP for land the Traveller has not seen. */
public final class TravellerPerks implements Listener, Runnable {

    /** Further than this in a second is a teleport, not a journey. */
    private static final double TELEPORT = 80;
    private static final NamespacedKey RIDER = new NamespacedKey("skills", "rider");
    private static final NamespacedKey RUN = new NamespacedKey("skills", "trailblazer");

    private static final class Trip {
        VisitedLand land;
        Location last;
        long still;
        long hurt;
        int sprint;
    }

    private final Plugin plugin;
    private final ConfigManager config;
    private final ClassManager classes;
    private final NamespacedKey cellsKey;
    private final Map<UUID, Trip> trips = new HashMap<>();

    public TravellerPerks(Plugin plugin, ConfigManager config, ClassManager classes) {
        this.plugin = plugin;
        this.config = config;
        this.classes = classes;
        this.cellsKey = new NamespacedKey(plugin, "travelled");
    }

    /** Once a second. */
    @Override
    public void run() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (classes.is(player, TravellerClass.ID)) {
                second(player, trips.computeIfAbsent(player.getUniqueId(), id -> new Trip()));
            } else if (trips.remove(player.getUniqueId()) != null) {
                modifier(player, RUN, 0);
            }
        }
    }

    private void second(Player player, Trip trip) {
        Location now = player.getLocation();
        long time = System.currentTimeMillis();
        boolean near = trip.last != null && trip.last.getWorld().equals(now.getWorld());
        double moved = near ? trip.last.distance(now) : Double.MAX_VALUE;
        trip.last = now;
        if (moved > 0.1) {
            trip.still = time;
        }

        trip.sprint = player.isSprinting() && !player.isInsideVehicle() ? trip.sprint + 1 : 0;
        double run = trip.sprint >= config.raw().getInt("traveller.run-after-seconds", 10) ? classes.bonus(player, "run-speed") : 0;
        modifier(player, RUN, run);

        if (player.isDead() || player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        double heal = classes.bonus(player, "rest-heal");
        AttributeInstance max = player.getAttribute(Attribute.MAX_HEALTH);
        if (heal > 0 && max != null && player.getHealth() < max.getValue()
                && time - trip.still >= config.raw().getLong("traveller.rest.still-seconds", 4) * 1000
                && time - trip.hurt >= config.raw().getLong("traveller.rest.unhurt-seconds", 10) * 1000) {
            player.heal(heal);
        }
        if (moved <= TELEPORT) {
            explore(player, trip, now);
        }
    }

    private void explore(Player player, Trip trip, Location now) {
        var data = player.getPersistentDataContainer();
        if (trip.land == null) {
            trip.land = new VisitedLand(data.getOrDefault(cellsKey, PersistentDataType.LONG_ARRAY, new long[0]));
        }
        int size = Math.max(16, config.raw().getInt("traveller.land-size", 256));
        long cell = VisitedLand.cell(now.getWorld().getName().hashCode(), now.getBlockX(), now.getBlockZ(), size);
        switch (trip.land.enter(cell)) {
            case NEW -> {
                data.set(cellsKey, PersistentDataType.LONG_ARRAY, trip.land.save());
                classes.award(player, "new-land");
            }
            case AGAIN -> classes.award(player, "known-land");
            default -> { }
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onTire(EntityExhaustionEvent event) {
        if (!(event.getEntity() instanceof Player player) || !classes.is(player, TravellerClass.ID)) {
            return;
        }
        switch (event.getExhaustionReason()) {
            case WALK, SPRINT, SWIM, WALK_UNDERWATER, WALK_ON_WATER, CROUCH, JUMP, JUMP_SPRINT -> {
                double less = config.raw().getDouble("traveller.less-hunger-per-level", 0.10) * classes.profile(player).level();
                event.setExhaustion((float) (event.getExhaustion() * (1 - Math.clamp(less, 0, 0.9))));
            }
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHurt(EntityDamageEvent event) {
        Trip trip = trips.get(event.getEntity().getUniqueId());
        if (trip != null) {
            trip.hurt = System.currentTimeMillis();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMount(EntityMountEvent event) {
        if (event.getEntity() instanceof Player player && event.getMount() instanceof LivingEntity mount) {
            // The rider in front steers, so a passenger adds nothing.
            boolean steers = mount.getPassengers().isEmpty() || mount.getPassengers().getFirst().equals(player);
            if (steers) {
                modifier(mount, RIDER, classes.bonus(player, "mount-speed"));
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDismount(EntityDismountEvent event) {
        if (event.getEntity() instanceof Player && event.getDismounted() instanceof LivingEntity mount) {
            modifier(mount, RIDER, 0);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        trips.remove(event.getPlayer().getUniqueId());
    }

    /** Sets a share of movement speed on top, or takes it off with 0. */
    private static void modifier(LivingEntity entity, NamespacedKey key, double share) {
        AttributeInstance speed = entity.getAttribute(Attribute.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        AttributeModifier old = speed.getModifier(key);
        if (old != null && old.getAmount() == share || old == null && share == 0) {
            return;
        }
        speed.removeModifier(key);
        if (share != 0) {
            speed.addTransientModifier(new AttributeModifier(key, share, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }
}
