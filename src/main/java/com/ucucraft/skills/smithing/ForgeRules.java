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
