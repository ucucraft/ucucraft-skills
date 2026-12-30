package com.ucucraft.skills.runes;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Tells the trim material of a template copy from its cost, which may hold the same item (diamonds, emeralds). */
final class CopyGrid {
    private CopyGrid() {}

    /** The one item in the grid beyond the cost. Null when the grid doesn't add up. */
    static <T> T extra(List<T> grid, Map<T, Integer> cost) {
        List<T> rest = new ArrayList<>(grid);
        for (var entry : cost.entrySet()) {
            for (int i = 0; i < entry.getValue(); i++) if (!rest.remove(entry.getKey())) return null;
        }
        return rest.size() == 1 ? rest.getFirst() : null;
    }
}
