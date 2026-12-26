package com.ucucraft.skills.runes;

import java.util.Map;

/**
 * Trim-table arithmetic. Each template adds trim points to one enchantment on an item; how many
 * comes from the applying Runesmith's class level ({@code enchanting.trim-points}). Every whole
 * point is one level, up to the enchantment's cap.
 */
public final class TrimPoints {

    private TrimPoints() {
    }

    /** Points one template gives at this class level: the entry for the highest level at or below it. */
    public static double perTemplate(Map<Integer, Double> table, int classLevel) {
        double points = 1.0;
        int best = Integer.MIN_VALUE;
        for (Map.Entry<Integer, Double> e : table.entrySet()) {
            if (e.getKey() <= classLevel && e.getKey() > best) {
                best = e.getKey();
                points = e.getValue();
            }
        }
        return Math.max(0.0, points);
    }

    /** The level these points reach, never above the cap. */
    public static int level(double points, int cap) {
        return Math.max(0, Math.min(cap, (int) Math.floor(points + 1e-6)));
    }

    /** XP levels for one application: the cost per level times the levels it adds, after the discount. */
    public static int cost(int perLevel, int levelsGained, double discount) {
        double cost = Math.max(1, perLevel) * levelsGained * (1 - Math.clamp(discount, 0.0, 1.0));
        return Math.max(levelsGained > 0 ? 1 : 0, (int) Math.ceil(cost - 1e-6));
    }
}
