package com.ucucraft.skills.smithing;

import org.bukkit.Material;
import org.bukkit.inventory.EquipmentSlotGroup;

import java.util.Locale;

/** What a piece of gear is, and which equipment slots its modifiers apply in. */
public enum GearType {
    WEAPON(EquipmentSlotGroup.MAINHAND),
    SPEAR(EquipmentSlotGroup.MAINHAND),
    TOOL(EquipmentSlotGroup.MAINHAND),
    ARMOR(EquipmentSlotGroup.ARMOR),
    BOW(EquipmentSlotGroup.MAINHAND);

    private final EquipmentSlotGroup slotGroup;

    GearType(EquipmentSlotGroup slotGroup) {
        this.slotGroup = slotGroup;
    }

    public EquipmentSlotGroup slotGroup() {
        return slotGroup;
    }

    /** Classifies a material by name suffix, or null if it is not modifiable gear. */
    public static GearType of(Material material) {
        if (material == null) {
            return null;
        }
        String name = material.name().toUpperCase(Locale.ROOT);
        if (name.equals("BOW") || name.equals("CROSSBOW")) {
            return BOW;
        }
        if (name.endsWith("_SWORD") || name.equals("TRIDENT") || name.endsWith("_AXE")) {
            // Axes double as weapons; treated as weapons so damage modifiers make sense.
            return name.endsWith("_AXE") ? TOOL : WEAPON;
        }
        if (name.endsWith("_SPEAR")) {
            return SPEAR;
        }
        if (name.endsWith("_PICKAXE") || name.endsWith("_SHOVEL") || name.endsWith("_HOE")) {
            return TOOL;
        }
        if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE")
                || name.endsWith("_LEGGINGS") || name.endsWith("_BOOTS")) {
            return ARMOR;
        }
        return null;
    }

    /** The one slot this item's modifiers count in: its own armor slot, or the main hand. */
    public static EquipmentSlotGroup slotOf(Material material) {
        String name = material.name();
        if (name.endsWith("_HELMET")) return EquipmentSlotGroup.HEAD;
        if (name.endsWith("_CHESTPLATE")) return EquipmentSlotGroup.CHEST;
        if (name.endsWith("_LEGGINGS")) return EquipmentSlotGroup.LEGS;
        if (name.endsWith("_BOOTS")) return EquipmentSlotGroup.FEET;
        GearType type = of(material);
        return type == null ? EquipmentSlotGroup.ANY : type.slotGroup();
    }

    public static GearType fromId(String id) {
        try {
            return valueOf(id.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
