package com.ucucraft.skills.smithing;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Every shipped modifier is seeded, has four named stars and no gear type is left with only a couple. */
class ModifierFilesTest {

    @Test void everyFileIsSeededAndComplete() {
        Set<String> seeded = new HashSet<>(Arrays.asList(ModifierRegistry.DEFAULTS));
        Map<GearType, Integer> choices = new EnumMap<>(GearType.class);
        for (File file : new File("src/main/resources/modifiers/positive").listFiles()) {
            assertTrue(seeded.contains("modifiers/positive/" + file.getName()), file.getName());
            var yaml = YamlConfiguration.loadConfiguration(file);
            assertTrue(yaml.isString("rarity"), file.getName());
            assertEquals(yaml.getString("rarity"), Rarity.fromId(yaml.getString("rarity")).id());
            for (int star = 1; star <= 4; star++) {
                assertTrue(yaml.isString("tiers." + star + ".name"), file + " " + star);
                var tier = yaml.getConfigurationSection("tiers." + star);
                assertTrue(tier.isConfigurationSection("attributes") || tier.isConfigurationSection("spear") || tier.isConfigurationSection("work"), file + " " + star);
                if (tier.isConfigurationSection("spear")) assertEquals(List.of("spear"), yaml.getStringList("categories"), file.getName());
            }
            for (String type : yaml.getStringList("categories")) choices.merge(GearType.fromId(type), 1, Integer::sum);
        }
        assertEquals(Map.of(GearType.WEAPON, 7, GearType.SPEAR, 8, GearType.TOOL, 7, GearType.ARMOR, 11, GearType.BOW, 4), choices);
    }

    /** The window names what each modifier is for and every number it gives, in both languages. */
    @Test void theWindowHasWordsForEveryModifier() {
        for (String code : List.of("en", "uk")) {
            var lang = YamlConfiguration.loadConfiguration(new File("src/main/resources/lang/" + code + ".yml"));
            for (File file : new File("src/main/resources/modifiers/positive").listFiles()) {
                var yaml = YamlConfiguration.loadConfiguration(file);
                if (yaml.getStringList("categories").equals(List.of("bow"))) continue;
                assertTrue(lang.isString("forge.for." + file.getName().replace(".yml", "")), code + " " + file.getName());
                for (int star = 1; star <= 4; star++) {
                    var attributes = yaml.getConfigurationSection("tiers." + star + ".attributes");
                    if (attributes != null) for (String id : attributes.getKeys(false)) assertTrue(lang.isString("forge.stat." + id), code + " " + id);
                }
            }
        }
    }
}
