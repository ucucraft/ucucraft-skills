package com.ucucraft.skills.fisher;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.FisherClass;
import com.ucucraft.skills.config.ConfigManager;
import java.util.concurrent.ThreadLocalRandom;
import net.ucucraft.items.api.FishLandedEvent;
import net.ucucraft.items.api.RodTuneEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

/** What a Fisher's rod does better, and XP for what it brings up. Needs the Items API. */
public final class FisherPerks implements Listener {

    /** Ticks before the XP line, so the action bar first shows the fish. */
    private static final long XP_DELAY = 40;

    private final Plugin plugin;
    private final ConfigManager config;
    private final ClassManager classes;

    public FisherPerks(Plugin plugin, ConfigManager config, ClassManager classes) {
        this.plugin = plugin;
        this.config = config;
        this.classes = classes;
    }

    @EventHandler
    public void onRod(RodTuneEvent event) {
        Player player = event.getPlayer();
        if (!classes.is(player, FisherClass.ID)) {
            return;
        }
        double faster = config.raw().getDouble("fisher.faster-bites-per-level", 0.04) * classes.profile(player).level();
        event.setLure(event.getLure() * (1 - Math.clamp(faster, 0, 0.6)));
        event.setLine(event.getLine() + (int) classes.bonus(player, "fish-line"));
        event.setZone(event.getZone() * (1 + classes.bonus(player, "fish-zone")));
        event.setLuck(event.getLuck() + classes.bonus(player, "fish-luck"));
        event.setSizeBonus(event.getSizeBonus() + classes.bonus(player, "fish-size"));
    }

    @EventHandler
    public void onLanded(FishLandedEvent event) {
        Player player = event.getPlayer();
        if (!classes.is(player, FisherClass.ID)) {
            return;
        }
        var random = ThreadLocalRandom.current();
        if (!event.isTreasure()) {
            event.setDoubled(event.isDoubled() || random.nextDouble() < classes.bonus(player, "double-catch"));
            event.setBaitKept(event.isBaitKept() || random.nextDouble() < classes.bonus(player, "keep-bait"));
        }
        String source = event.isTreasure() ? "treasure" : event.getRarity();
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                classes.award(player, source);
            }
        }, XP_DELAY);
    }
}
