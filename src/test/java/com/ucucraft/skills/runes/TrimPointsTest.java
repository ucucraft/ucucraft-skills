package com.ucucraft.skills.runes;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TrimPointsTest {
    private static final Map<Integer, Double> TABLE = Map.of(1, 1.0, 2, 1.25, 3, 1.5, 4, 2.0, 5, 3.0);

    /** Templates one Runesmith needs to take a fresh item to the level. */
    private static int templates(int classLevel, int target, int cap) {
        double points = 0;
        int used = 0;
        while (TrimPoints.level(points, cap) < target) {
            points += TrimPoints.perTemplate(TABLE, classLevel);
            used++;
        }
        return used;
    }

    @Test
    void sharpnessThreeTakesThreeTwoOneTemplates() {
        assertEquals(3, templates(1, 3, 3));
        assertEquals(3, templates(2, 3, 3));
        assertEquals(2, templates(3, 3, 3));
        assertEquals(2, templates(4, 3, 3));
        assertEquals(1, templates(5, 3, 3));
    }

    @Test
    void levelNeverPassesTheCap() {
        assertEquals(3, TrimPoints.level(6.0, 3));
        assertEquals(2, TrimPoints.level(2.99, 4));
        assertEquals(3, TrimPoints.level(3.0, 4));
        assertEquals(0, TrimPoints.level(0.5, 4));
    }

    @Test
    void unlistedLevelsUseTheNearestLowerEntry() {
        assertEquals(3.0, TrimPoints.perTemplate(TABLE, 7));
        assertEquals(1.0, TrimPoints.perTemplate(TABLE, 0));
        assertEquals(1.0, TrimPoints.perTemplate(Map.of(), 4));
    }

    @Test
    void costIsPerLevelGainedAfterTheDiscount() {
        assertEquals(6, TrimPoints.cost(2, 3, 0));
        assertEquals(3, TrimPoints.cost(2, 3, 0.5));
        assertEquals(1, TrimPoints.cost(2, 1, 0.9));
        assertEquals(0, TrimPoints.cost(2, 0, 0));
    }
}
