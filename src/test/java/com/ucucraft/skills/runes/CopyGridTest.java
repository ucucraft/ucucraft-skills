package com.ucucraft.skills.runes;

import static org.bukkit.Material.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class CopyGridTest {
    private static final Map<Material, Integer> COST = Map.of(EMERALD, 3, DIAMOND, 1);

    @Test
    void theItemBeyondTheCostIsTheTrimMaterial() {
        assertEquals(COPPER_INGOT, CopyGrid.extra(List.of(EMERALD, COPPER_INGOT, EMERALD, DIAMOND, EMERALD), COST));
        assertEquals(DIAMOND, CopyGrid.extra(List.of(EMERALD, EMERALD, DIAMOND, EMERALD, DIAMOND), COST));
        assertEquals(EMERALD, CopyGrid.extra(List.of(EMERALD, EMERALD, DIAMOND, EMERALD, EMERALD), COST));
    }

    @Test
    void aGridThatDoesNotAddUpHasNone() {
        assertNull(CopyGrid.extra(List.of(EMERALD, EMERALD, DIAMOND, EMERALD), COST));
        assertNull(CopyGrid.extra(List.of(EMERALD, EMERALD, COPPER_INGOT, EMERALD, IRON_INGOT), COST));
    }
}
