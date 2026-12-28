package com.ucucraft.skills.smithing;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.AttackRange;
import io.papermc.paper.datacomponent.item.KineticWeapon;
import java.util.Locale;
import org.bukkit.inventory.ItemStack;

/**
 * What a modifier changes about a spear beyond attributes. The game takes a spear's reach and its charge
 * from the item alone: attack damage and entity range count for neither a charge nor the reach.
 *
 * @param reach  blocks added to the reach of jabs and charges
 * @param charge added to the damage a charge deals per block a second of speed, as a share of the spear's own
 * @param ready  ticks sooner that a lowered spear can hit
 */
@SuppressWarnings("UnstableApiUsage")
public record SpearWork(double reach, double charge, int ready) {

    public static final SpearWork NONE = new SpearWork(0, 0, 0);

    /** A lowered spear always takes at least this long. */
    private static final int SOONEST = 4;

    /** A spear's own numbers, kept on the item so that another forge starts from them again. */
    public record Base(float reach, float creativeReach, float charge, int delay) {

        /** The numbers the spear has now, or null for an item that is no spear. */
        public static Base of(ItemStack item) {
            AttackRange range = item.getData(DataComponentTypes.ATTACK_RANGE);
            KineticWeapon kinetic = item.getData(DataComponentTypes.KINETIC_WEAPON);
            return range == null || kinetic == null ? null
                    : new Base(range.maxReach(), range.maxCreativeReach(), kinetic.damageMultiplier(), kinetic.delayTicks());
        }

        public static Base parse(String text) {
            String[] parts = text.split(";");
            return new Base(Float.parseFloat(parts[0]), Float.parseFloat(parts[1]), Float.parseFloat(parts[2]), Integer.parseInt(parts[3]));
        }

        public String text() {
            return String.format(Locale.ROOT, "%s;%s;%s;%d", reach, creativeReach, charge, delay);
        }

        public Base with(SpearWork work) {
            return new Base(reach + (float) work.reach, creativeReach + (float) work.reach, charge * (1 + (float) work.charge),
                    work.ready == 0 ? delay : Math.min(delay, Math.max(SOONEST, delay - work.ready)));
        }

        public void write(ItemStack item) {
            AttackRange range = item.getData(DataComponentTypes.ATTACK_RANGE);
            KineticWeapon k = item.getData(DataComponentTypes.KINETIC_WEAPON);
            if (range == null || k == null) return;
            item.setData(DataComponentTypes.ATTACK_RANGE, AttackRange.attackRange().minReach(range.minReach()).maxReach(reach)
                    .minCreativeReach(range.minCreativeReach()).maxCreativeReach(creativeReach)
                    .hitboxMargin(range.hitboxMargin()).mobFactor(range.mobFactor()).build());
            item.setData(DataComponentTypes.KINETIC_WEAPON, KineticWeapon.kineticWeapon().contactCooldownTicks(k.contactCooldownTicks())
                    .delayTicks(delay).dismountConditions(k.dismountConditions()).knockbackConditions(k.knockbackConditions())
                    .damageConditions(k.damageConditions()).forwardMovement(k.forwardMovement()).damageMultiplier(charge)
                    .sound(k.sound()).hitSound(k.hitSound()).build());
        }
    }
}
