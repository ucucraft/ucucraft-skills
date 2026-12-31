package com.ucucraft.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Every enchantment is either on the table for an Enchanter or found as a book somewhere. */
class EnchantmentCoverageTest {
    private static final Set<String> ALL = Set.of("protection", "fire_protection", "blast_protection",
        "projectile_protection", "feather_falling", "thorns", "unbreaking", "respiration", "aqua_affinity",
        "depth_strider", "frost_walker", "soul_speed", "swift_sneak", "mending", "sharpness", "smite",
        "bane_of_arthropods", "knockback", "fire_aspect", "looting", "sweeping_edge", "lunge", "density", "breach",
        "wind_burst", "efficiency", "fortune", "silk_touch", "power", "punch", "flame", "infinity", "multishot",
        "piercing", "quick_charge", "impaling", "riptide", "loyalty", "channeling", "lure", "luck_of_the_sea");
    private static YamlConfiguration load(String path) throws IOException {
        var in = EnchantmentCoverageTest.class.getResourceAsStream("/" + path);
        assertTrue(in != null, "missing " + path);
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    @Test
    void whatNoTableOffersIsFound() throws IOException {
        var config = load("config.yml");
        assertEquals(Set.of("mending", "frost_walker", "soul_speed", "swift_sneak", "wind_burst"),
                Set.copyOf(config.getStringList("enchanting.found-only")));
        Set<String> papers = new TreeSet<>();
        var patterns = config.getConfigurationSection("enchanting.table-patterns");
        for (String id : patterns.getKeys(false)) papers.add(patterns.getString(id).replace("minecraft:", ""));
        assertTrue(papers.containsAll(config.getStringList("enchanting.found-only")), "each has a paper that turns into its book");
        assertTrue(ALL.containsAll(papers), papers.toString());
        assertTrue(config.getStringList("enchanting.banned").isEmpty());
    }
}
