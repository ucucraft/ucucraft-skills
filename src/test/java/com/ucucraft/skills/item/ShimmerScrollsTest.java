package com.ucucraft.skills.item;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ShimmerScrollsTest {

    @Test void aScrollGoesThroughEveryClassAndComesBack() {
        List<String> order = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml")).getStringList("menu.order");
        var seen = new HashSet<String>();
        String id = "warrior";
        for (int i = 0; i < order.size(); i++) {
            seen.add(id);
            id = ShimmerScrolls.next(order, id);
        }
        assertEquals("warrior", id);
        assertEquals(new HashSet<>(order), seen);
        assertEquals(6, seen.size());
    }

    @Test void unlistedClassesAndShortLists() {
        assertEquals("a", ShimmerScrolls.next(List.of("a", "b"), "example"));
        assertNull(ShimmerScrolls.next(List.of("a"), "a"));
        assertNull(ShimmerScrolls.next(List.of(), "a"));
    }
}
