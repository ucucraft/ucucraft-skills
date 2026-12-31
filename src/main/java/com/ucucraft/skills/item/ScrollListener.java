package com.ucucraft.skills.item;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.SkillClass;
import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.lang.LangManager;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/** Right-clicking a scroll grants its class and consumes one item. Clicks on beds, chests, doors and the like leave it alone. */
public final class ScrollListener implements Listener {

    private final ScrollItem scroll;
    private final ClassManager classManager;
    private final SkillClassRegistry registry;
    private final LangManager lang;

    public ScrollListener(ScrollItem scroll, ClassManager classManager, SkillClassRegistry registry, LangManager lang) {
        this.scroll = scroll;
        this.classManager = classManager;
        this.registry = registry;
        this.lang = lang;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        ItemStack item = event.getItem();
        String classId = scroll.classOf(item);
        if (classId == null) {
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && opens(event.getClickedBlock())) {
            // The player means the block, sneaking or not: the scroll stays, so nobody loses a class by accident.
            event.setUseItemInHand(Event.Result.DENY);
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();

        if (classManager.retired(classId)) {
            // The scroll of a class that is gone becomes the scroll of one that isn't.
            java.util.List<String> choices = classManager.choices();
            if (choices.isEmpty()) return;
            String other = choices.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(choices.size()));
            item.setAmount(item.getAmount() - 1);
            player.getInventory().addItem(scroll.create(other)).values()
                    .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
            lang.send(player, "scroll.retired", Map.of("class", lang.plain(registry.get(other).displayNameKey())));
            return;
        }
        SkillClass skillClass = registry.get(classId);
        if (skillClass == null) {
            lang.send(player, "class.unknown", Map.of("id", classId));
            return;
        }

        String name = lang.plain(skillClass.displayNameKey());
        classManager.assign(player, classId);
        lang.send(player, "scroll.used", Map.of("class", name));
        lang.send(player, "class.assigned", Map.of("class", name));
        item.setAmount(item.getAmount() - 1);
    }

    /** Blocks that do something when right-clicked. */
    @SuppressWarnings("deprecation")
    private static boolean opens(Block block) {
        return block != null && block.getType().isInteractable();
    }
}
