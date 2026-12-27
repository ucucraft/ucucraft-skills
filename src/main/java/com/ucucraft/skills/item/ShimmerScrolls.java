package com.ucucraft.skills.item;

import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.config.ConfigManager;
import java.util.List;
import net.ucucraft.items.api.ShimmerDissolveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Shimmer turns a class scroll into the scroll of the next class in menu.order, the last into the first. */
public final class ShimmerScrolls implements Listener {

    private final ConfigManager config;
    private final SkillClassRegistry registry;
    private final ScrollItem scrolls;

    public ShimmerScrolls(ConfigManager config, SkillClassRegistry registry, ScrollItem scrolls) {
        this.config = config;
        this.registry = registry;
        this.scrolls = scrolls;
    }

    @EventHandler
    public void onDissolve(ShimmerDissolveEvent event) {
        String from = scrolls.classOf(event.getOriginal());
        if (from == null || !config.raw().getBoolean("scroll.shimmer-cycle", true)) return;
        String to = next(config.raw().getStringList("menu.order").stream().filter(registry::exists).toList(), from);
        if (to == null) return;
        event.getDrops().clear();
        event.setRemainder(scrolls.create(to).asQuantity(event.getOriginal().getAmount()));
    }

    /** The class after this one, or null when there is no other to turn into. A class not listed becomes the first. */
    static String next(List<String> order, String from) {
        if (order.isEmpty()) return null;
        String to = order.get((order.indexOf(from) + 1) % order.size());
        return to.equals(from) ? null : to;
    }
}
