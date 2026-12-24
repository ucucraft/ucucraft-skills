package com.ucucraft.skills.smithing;

import com.ucucraft.skills.classes.ClassManager;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.ItemStack;

import io.papermc.paper.event.entity.EntityEquipmentChangedEvent;

/**
 * The blacksmith's Netherite Temper: every piece of diamond armour they wear gets what netherite
 * has over diamond (toughness, knockback resistance, durability). The bonus belongs to the wearer,
 * so the armour is plain diamond on anyone else. Numbers per piece are the node's bonuses in
 * config.yml: {@code diamond-toughness}, {@code diamond-knockback-resistance}, {@code diamond-wear}.
 */
public final class DiamondTemper implements Listener {

    private static final NamespacedKey TOUGHNESS = new NamespacedKey("skills", "temper_toughness");
    private static final NamespacedKey KNOCKBACK = new NamespacedKey("skills", "temper_knockback");

    private final ClassManager classes;

    public DiamondTemper(ClassManager classes) {
        this.classes = classes;
        classes.onTreeChange(this::apply);
    }

    @EventHandler
    public void onEquip(EntityEquipmentChangedEvent event) {
        if (event.getEntity() instanceof Player player
                && event.getEquipmentChanges().keySet().stream().anyMatch(slot -> slot.isArmor())) {
            apply(player);
        }
    }

    /** Sets the bonus for the armour worn right now; takes it off without the node or the armour. */
    public void apply(Player player) {
        int pieces = 0;
        for (ItemStack worn : player.getInventory().getArmorContents()) {
            if (worn != null && isDiamondArmour(worn.getType())) {
                pieces++;
            }
        }
        set(player.getAttribute(Attribute.ARMOR_TOUGHNESS), TOUGHNESS, pieces * classes.bonus(player, "diamond-toughness"));
        set(player.getAttribute(Attribute.KNOCKBACK_RESISTANCE), KNOCKBACK,
                pieces * classes.bonus(player, "diamond-knockback-resistance"));
    }

    private static void set(AttributeInstance attribute, NamespacedKey key, double amount) {
        if (attribute == null) {
            return;
        }
        AttributeModifier old = attribute.getModifier(key);
        if (old != null) {
            if (old.getAmount() == amount) {
                return;
            }
            attribute.removeModifier(key);
        }
        if (amount > 0) {
            attribute.addTransientModifier(new AttributeModifier(key, amount, AttributeModifier.Operation.ADD_NUMBER));
        }
    }

    /** Netherite armour takes 37 points of wear where diamond takes 33, so some of the wear is skipped. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWear(PlayerItemDamageEvent event) {
        if (!isDiamondArmour(event.getItem().getType())) {
            return;
        }
        double share = classes.bonus(event.getPlayer(), "diamond-wear");
        if (share <= 0) {
            return;
        }
        int damage = reduced(event.getDamage(), share, ThreadLocalRandom.current().nextDouble());
        if (damage <= 0) {
            event.setCancelled(true);
        } else {
            event.setDamage(damage);
        }
    }

    /** The wear left after skipping that share of it; the fraction becomes a chance, decided by roll in [0, 1). */
    static int reduced(int damage, double share, double roll) {
        double left = damage * (1 - Math.min(1, share));
        int whole = (int) left;
        return whole + (roll < left - whole ? 1 : 0);
    }

    static boolean isDiamondArmour(Material type) {
        return switch (type) {
            case DIAMOND_HELMET, DIAMOND_CHESTPLATE, DIAMOND_LEGGINGS, DIAMOND_BOOTS -> true;
            default -> false;
        };
    }
}
