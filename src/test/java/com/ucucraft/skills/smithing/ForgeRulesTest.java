package com.ucucraft.skills.smithing;

import static org.junit.jupiter.api.Assertions.*;

import com.ucucraft.skills.smithing.ForgeRules.Strike;
import java.io.File;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ForgeRulesTest {

    private final YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));

    @Test void theMarkerGoesThereAndBack() {
        assertEquals(0, ForgeRules.cell(0, 1, 9));
        assertEquals(8, ForgeRules.cell(8, 1, 9));
        assertEquals(7, ForgeRules.cell(9, 1, 9));
        assertEquals(0, ForgeRules.cell(-3, 1, 9));
        assertFalse(ForgeRules.over(15, 1, 9));
        assertTrue(ForgeRules.over(16, 1, 9));
    }

    @Test void theMiddleIsPerfect() {
        assertEquals(Strike.PERFECT, ForgeRules.judge(12, 10, 5));
        assertEquals(Strike.GOOD, ForgeRules.judge(10, 10, 5));
        assertEquals(Strike.GOOD, ForgeRules.judge(14, 10, 5));
        assertEquals(Strike.MISS, ForgeRules.judge(9, 10, 5));
        assertEquals(Strike.MISS, ForgeRules.judge(15, 10, 5));
    }

    /** What the window promises for a score is what the hammering gives. */
    @Test void theWindowAndTheHammerAgree() {
        List<Integer> needed = shipped.getIntegerList("smithing.game.stars");
        for (int cap = 1; cap <= 4; cap++) {
            for (int stars = 1; stars <= 5; stars++) {
                int score = ForgeRules.scoreFor(stars, needed, cap, 90);
                if (score < 0) assertTrue(ForgeRules.stars(100, needed, cap, 90) < stars, cap + " " + stars);
                else {
                    assertTrue(ForgeRules.stars(score, needed, cap, 90) >= stars, cap + " " + stars);
                    if (score > 0) assertTrue(ForgeRules.stars(score - 1, needed, cap, 90) < stars, cap + " " + stars);
                }
            }
        }
    }

    @Test void betterPlayGivesMoreStars() {
        List<Integer> needed = shipped.getIntegerList("smithing.game.stars");
        int masterpiece = shipped.getInt("smithing.game.masterpiece");
        int[] scores = {0, 45, 75, 90}, first = {1, 2, 2, 3}, third = {1, 2, 3, 4};
        for (int i = 0; i < scores.length; i++) {
            assertEquals(first[i], ForgeRules.stars(scores[i], needed, shipped.getInt("smithing.levels.1.max-tier"), masterpiece));
            assertEquals(third[i], ForgeRules.stars(scores[i], needed, shipped.getInt("smithing.levels.3.max-tier"), masterpiece));
        }
        assertEquals(shipped.getIntegerList("minigames.forge.zones").size(), shipped.getDoubleList("minigames.forge.speeds").size());
    }

    @Test void mendingCostsByWearAndPaysByScore() {
        assertEquals(0, ForgeRules.repairCost(0, 1561, 2));
        assertEquals(1, ForgeRules.repairCost(1, 1561, 2));
        assertEquals(1, ForgeRules.repairCost(780, 1561, 2));
        assertEquals(2, ForgeRules.repairCost(781, 1561, 2));
        assertEquals(2, ForgeRules.repairCost(1560, 1561, 2));
        assertEquals(400, ForgeRules.mended(1000, 0, .4));
        assertEquals(700, ForgeRules.mended(1000, 50, .4));
        assertEquals(1000, ForgeRules.mended(1000, 100, .4));
        assertEquals(1, ForgeRules.mended(1, 0, .4));
    }
}
