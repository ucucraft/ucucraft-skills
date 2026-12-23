package com.ucucraft.skills.classes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The era cap from the shipped config, against Countries' era order. */
class LevelCapTest {

    private static final List<String> ERAS = List.of("stone-age", "settlement", "copper-age", "foundry-age", "iron-age",
            "mechanism-age", "gold-age", "letters-age", "gunpowder-age", "diamond-age", "relic-age", "netherite-age");

    private static Map<String, Integer> shipped() {
        var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        var section = config.getConfigurationSection("progression.era-caps");
        Map<String, Integer> caps = new LinkedHashMap<>();
        for (String era : section.getKeys(false)) {
            caps.put(era, section.getInt(era));
        }
        return caps;
    }

    private static int cap(String era) {
        return LevelCap.capAt(ERAS.indexOf(era), shipped(), ERAS::indexOf);
    }

    @Test void everyShippedEraIsACountriesEra() {
        shipped().keySet().forEach(era -> assertEquals(true, ERAS.contains(era), era));
    }

    @Test void eraBetweenListedOnesKeepsTheEarlierCap() {
        assertEquals(1, cap("stone-age"));
        assertEquals(1, cap("settlement"));
        assertEquals(2, cap("copper-age"));
        assertEquals(2, cap("foundry-age"));
        assertEquals(3, cap("iron-age"));
        assertEquals(3, cap("letters-age"));
        assertEquals(4, cap("gunpowder-age"));
        assertEquals(5, cap("diamond-age"));
        assertEquals(5, cap("netherite-age"));
    }

    @Test void unknownErasAndEmptyListGiveLevelOne() {
        assertEquals(1, LevelCap.capAt(-1, shipped(), ERAS::indexOf));
        assertEquals(1, LevelCap.capAt(5, Map.of(), ERAS::indexOf));
        assertEquals(1, LevelCap.capAt(11, Map.of("no-such-era", 5), ERAS::indexOf));
    }
}
