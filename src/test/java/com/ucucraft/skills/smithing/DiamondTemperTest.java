package com.ucucraft.skills.smithing;

import static org.junit.jupiter.api.Assertions.*;

import com.ucucraft.skills.classes.SkillTree;
import java.io.File;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Netherite Temper turns diamond's numbers into netherite's. */
class DiamondTemperTest {

    private static SkillTree blacksmith() {
        var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        return SkillTree.load(config.getConfigurationSection("trees")).get("blacksmith");
    }

    /** Vanilla per piece: toughness 2 and 3, knockback resistance 0 and 0.1, durability factor 33 and 37. */
    @Test void bonusesAreTheDifferenceToNetherite() {
        var bonus = blacksmith().node("netherite-temper").bonus();
        assertEquals(3 - 2, bonus.get("diamond-toughness"));
        assertEquals(0.1, bonus.get("diamond-knockback-resistance"));
        assertEquals(1 - 33 / 37.0, bonus.get("diamond-wear"), 0.001);
    }

    @Test void onlyDiamondArmourCounts() {
        assertTrue(DiamondTemper.isDiamondArmour(Material.DIAMOND_BOOTS));
        for (Material other : new Material[] {Material.IRON_HELMET, Material.NETHERITE_CHESTPLATE, Material.DIAMOND_SWORD, Material.ELYTRA}) {
            assertFalse(DiamondTemper.isDiamondArmour(other), other.name());
        }
    }

    @Test void wearIsSkippedByChance() {
        assertEquals(1, DiamondTemper.reduced(1, 0.108, 0.5));
        assertEquals(0, DiamondTemper.reduced(1, 0.108, 0.95));
        assertEquals(8, DiamondTemper.reduced(10, 0.108, 0.95));
        assertEquals(9, DiamondTemper.reduced(10, 0.108, 0.5));
        assertEquals(0, DiamondTemper.reduced(4, 1, 0));
    }

    @Test void needsTemperedSkinAndLevelFive() {
        SkillTree tree = blacksmith();
        assertEquals(SkillTree.Refusal.PATH, tree.refusal("netherite-temper", 5, Set.of("steady-hand")));
        assertEquals(SkillTree.Refusal.LEVEL, tree.refusal("netherite-temper", 4, Set.of("tempered-skin")));
        assertNull(tree.refusal("netherite-temper", 5, Set.of("tempered-skin")));
    }
}
