package com.ucucraft.skills.smithing;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

/** Bonuses worn together never share a key, and rare modifiers come up less often. */
class ModifierStackingTest {

    @Test void everyPieceHasItsOwnKey() {
        Set<String> keys = new HashSet<>();
        for (Material gear : List.of(Material.IRON_HELMET, Material.IRON_CHESTPLATE, Material.IRON_LEGGINGS,
                Material.IRON_BOOTS, Material.IRON_SWORD)) {
            assertTrue(keys.add(ModifierService.modifierKey("armor", GearType.slotOf(gear))), gear.name());
        }
        assertTrue(keys.contains("mod_armor_head"), keys.toString());
        assertTrue(keys.contains("mod_armor_mainhand"), keys.toString());
    }

    @Test void rarityDecidesHowOftenAModifierComesUp() {
        Modifier common = modifier("a", Rarity.COMMON), rare = modifier("b", Rarity.RARE);
        int rares = 0;
        for (int i = 0; i < 1300; i++) {
            if (ModifierRoller.pick(List.of(common, rare), r -> r.weight, i / 1300.0) == rare) rares++;
        }
        assertEquals(300, rares, 1);
        assertSame(rare, ModifierRoller.pick(List.of(common, rare), r -> 0, 0.99));
    }

    private static Modifier modifier(String id, Rarity rarity) {
        return new Modifier(id, true, Set.of(GearType.WEAPON), rarity, Map.of());
    }
}
