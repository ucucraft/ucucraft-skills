package com.ucucraft.skills.smithing;

import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;

/** Modifiers that act by themselves: slower wear and richer ores. They work for whoever uses the item. */
public final class GearEffects implements Listener {

    private final ModifierService modifiers;
    private final ModifierRegistry registry;

    public GearEffects(ModifierService modifiers, ModifierRegistry registry) {
        this.modifiers = modifiers;
        this.registry = registry;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onWear(PlayerItemDamageEvent event) {
        GearWork work = work(event.getItem());
        if (work == null || work.wear() <= 0) return;
        int damage = DiamondTemper.reduced(event.getDamage(), work.wear(), ThreadLocalRandom.current().nextDouble());
        if (damage <= 0) event.setCancelled(true);
        else event.setDamage(damage);
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onOre(BlockDropItemEvent event) {
        var ore = event.getBlockState().getType();
        if (!ore.name().endsWith("_ORE") || event.getItems().isEmpty()) return;
        GearWork work = work(event.getPlayer().getInventory().getItemInMainHand());
        if (work == null || ThreadLocalRandom.current().nextDouble() >= work.bounty()) return;
        Item first = event.getItems().getFirst();
        ItemStack drop = first.getItemStack();
        // Silk Touch leaves the ore itself, which could be placed and broken again.
        if (drop.getType() == ore || drop.getAmount() >= drop.getMaxStackSize()) return;
        first.setItemStack(drop.asQuantity(drop.getAmount() + 1));
    }

    private GearWork work(ItemStack item) {
        Modifier modifier = registry.get(modifiers.modifierId(item));
        ModifierTier tier = modifier == null ? null : modifier.tier(modifiers.modifierTier(item));
        return tier == null ? null : tier.work();
    }
}
