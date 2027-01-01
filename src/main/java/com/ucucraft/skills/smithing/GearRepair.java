package com.ucucraft.skills.smithing;

import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;

/** Mends worn gear with the material an anvil would take for it. */
public final class GearRepair {

    private static final NamespacedKey ITEM_ID = new NamespacedKey("ucucraftitems", "item_id");

    /**
     * What mending an item takes.
     *
     * @param worn  percent of its durability that is gone
     * @param needs how much of the material it takes
     * @param has   how much of it the player carries
     * @param least percent of the wear that even the worst hammering mends
     */
    public record Offer(Component material, int worn, int needs, int has, int least) {
        public boolean open() { return worn > 0 && has >= needs; }
    }

    private GearRepair() {
    }

    static int wear(ItemStack gear) {
        return gear.getItemMeta() instanceof Damageable meta && !meta.isUnbreakable() ? meta.getDamage() : 0;
    }

    static int durability(ItemStack gear) {
        return gear.getItemMeta() instanceof Damageable meta && meta.hasMaxDamage() ? meta.getMaxDamage() : gear.getType().getMaxDurability();
    }

    /** Null for gear no material mends. */
    static Offer offer(Player player, ItemStack gear, int full, double least) {
        var repairable = gear.getData(DataComponentTypes.REPAIRABLE);
        int most = durability(gear);
        if (repairable == null || repairable.types().isEmpty() || most <= 0) return null;
        int wear = wear(gear), has = 0;
        ItemStack sample = null;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (!mends(gear, stack)) continue;
            has += stack.getAmount();
            if (sample == null) sample = stack;
        }
        if (sample == null) sample = Registry.ITEM.getOrThrow(repairable.types().iterator().next()).createItemStack();
        return new Offer(sample.effectiveName(), wear == 0 ? 0 : Math.clamp(Math.round(wear * 100f / most), 1, 100),
                ForgeRules.repairCost(wear, most, full), has, (int) Math.round(least * 100));
    }

    /** A custom item made from an ingot is not that ingot. */
    private static boolean mends(ItemStack gear, ItemStack stack) {
        return stack != null && !stack.isEmpty() && gear.isRepairableBy(stack)
                && !stack.getPersistentDataContainer().has(ITEM_ID, PersistentDataType.STRING);
    }

    /** Takes the material. The caller has checked that there is enough. */
    static void pay(Player player, ItemStack gear, int amount) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int i = 0; i < contents.length && amount > 0; i++) {
            if (!mends(gear, contents[i])) continue;
            int taken = Math.min(amount, contents[i].getAmount());
            contents[i].subtract(taken);
            amount -= taken;
        }
        player.getInventory().setStorageContents(contents);
    }

    /** Mends the gear for this hammering and returns the percent of its wear that went. */
    static int mend(ItemStack gear, int score, double least) {
        int wear = wear(gear), gone = ForgeRules.mended(wear, score, least);
        gear.editMeta(Damageable.class, meta -> meta.setDamage(wear - gone));
        return wear == 0 ? 100 : Math.round(gone * 100f / wear);
    }
}
