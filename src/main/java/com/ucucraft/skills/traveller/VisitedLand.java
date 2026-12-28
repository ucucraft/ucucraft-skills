package com.ucucraft.skills.traveller;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** The squares of land one Traveller has been to, and the last few, so walking in circles pays nothing. */
final class VisitedLand {

    enum Step { SAME, NEW, AGAIN, RECENT }

    static final int RECENT = 16;

    private final Set<Long> seen = new HashSet<>();
    private final Deque<Long> recent = new ArrayDeque<>();
    private Long at;

    VisitedLand(long[] saved) {
        Arrays.stream(saved).forEach(seen::add);
    }

    /** One number for a square of the given size: 24 bits for each axis, 16 for the world. */
    static long cell(int world, int x, int z, int size) {
        long cx = Math.floorDiv(x, size) & 0xFFFFFFL;
        long cz = Math.floorDiv(z, size) & 0xFFFFFFL;
        return cx << 40 | cz << 16 | world & 0xFFFFL;
    }

    /** Moves into a square and says what it is worth. */
    Step enter(long cell) {
        if (at != null && at == cell) {
            return Step.SAME;
        }
        at = cell;
        boolean lately = recent.remove(cell);
        recent.addLast(cell);
        if (recent.size() > RECENT) {
            recent.removeFirst();
        }
        if (seen.add(cell)) {
            return Step.NEW;
        }
        return lately ? Step.RECENT : Step.AGAIN;
    }

    long[] save() {
        return seen.stream().mapToLong(Long::longValue).toArray();
    }
}
