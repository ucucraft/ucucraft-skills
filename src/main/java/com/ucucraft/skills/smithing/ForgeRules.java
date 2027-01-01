package com.ucucraft.skills.smithing;

import java.util.List;

/** The arithmetic of the forging game: where the marker is, how good a strike was, how many stars that makes. */
public final class ForgeRules {

    public enum Strike {
        MISS(0), GOOD(60), PERFECT(100);

        public final int points;

        Strike(int points) {
            this.points = points;
        }
    }

    private ForgeRules() {
    }

    /** The marker runs to the end of the bar and back; after one round trip the strike is missed. */
    public static int cell(int tick, double cellsPerTick, int width) {
        int way = (int) Math.floor(Math.max(0, tick) * cellsPerTick), last = width - 1;
        int turn = way % (2 * last);
        return turn <= last ? turn : 2 * last - turn;
    }

    public static boolean over(int tick, double cellsPerTick, int width) {
        return Math.floor(tick * cellsPerTick) >= 2 * (width - 1);
    }

    /** The middle cell of the hot zone is perfect, the rest of it good. Zones are an odd number of cells wide. */
    public static Strike judge(int cell, int zoneStart, int zoneWidth) {
        if (cell == zoneStart + zoneWidth / 2) return Strike.PERFECT;
        return cell >= zoneStart && cell < zoneStart + zoneWidth ? Strike.GOOD : Strike.MISS;
    }

    /** How much material mending takes: full for gear about to break, less for less wear, never nothing. */
    public static int repairCost(int wear, int durability, int full) {
        return wear <= 0 ? 0 : Math.max(1, Math.ceilDiv(wear * Math.max(1, full), Math.max(1, durability)));
    }

    /** How much of the wear this score mends: least of it for 0, all of it for 100. */
    public static int mended(int wear, int score, double least) {
        double share = Math.clamp(least, 0, 1) + (1 - Math.clamp(least, 0, 1)) * Math.clamp(score, 0, 100) / 100;
        return wear <= 0 ? 0 : Math.clamp(Math.round(wear * share), 1, wear);
    }

    /**
     * The least score that gives this many stars at a level's limit: 0 for the first star, -1 when
     * even a masterpiece falls short.
     */
    public static int scoreFor(int stars, List<Integer> thresholds, int levelCap, int masterpiece) {
        if (stars <= 1) return 0;
        if (stars == levelCap + 1) return masterpiece;
        if (stars > levelCap || stars - 2 >= thresholds.size()) return -1;
        return Math.min(thresholds.get(stars - 2), masterpiece);
    }

    /**
     * Stars for a score of 0 to 100: one, plus one for each threshold reached, up to what the
     * smith's level allows. A masterpiece goes one star beyond the level.
     */
    public static int stars(int score, List<Integer> thresholds, int levelCap, int masterpiece) {
        int stars = 1;
        for (int threshold : thresholds) if (score >= threshold) stars++;
        stars = Math.min(stars, levelCap);
        return score >= masterpiece ? Math.max(stars, levelCap) + 1 : stars;
    }
}
