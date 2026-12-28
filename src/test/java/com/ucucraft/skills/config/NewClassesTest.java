package com.ucucraft.skills.config;

import static org.junit.jupiter.api.Assertions.*;

import com.ucucraft.skills.classes.SkillTree;
import java.io.File;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** A config.yml from before the four newest classes still gets them, and keeps what its owner changed. */
class NewClassesTest {
    private final YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));

    private static final List<String> NEW = List.of("fisher", "traveller", "cook", "harpooner");

    private YamlConfiguration old() {
        var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        for (String id : NEW) {
            for (String path : List.of("trees." + id, "xp." + id, "classes." + id, "menu.colours." + id, id)) config.set(path, null);
        }
        config.set("menu.order", List.of("warrior", "hunter", "thief", "blacksmith", "runesmith"));
        config.set("trees.warrior.strike.icon", "minecraft:stick");
        config.setDefaults(shipped);
        return config;
    }

    @Test void theyArriveWhole() {
        var config = old();
        ConfigManager.addNewClasses(config, shipped);
        var trees = SkillTree.load(config.getConfigurationSection("trees"));
        var expected = SkillTree.load(shipped.getConfigurationSection("trees"));
        for (String id : NEW) {
            assertEquals(expected.get(id), trees.get(id));
            assertTrue(config.getStringList("menu.order").contains(id));
            assertEquals(shipped.getString("menu.colours." + id), config.getString("menu.colours." + id, "none"));
        }
        assertEquals(3, config.getDouble("xp.fisher.common", 0));
        assertEquals(0.5, config.getDouble("harpooner.attack-speed", 0));
        assertEquals("minecraft:stick", trees.get("warrior").node("strike").icon());
    }

    @Test void aClassTheOwnerHidStaysHidden() {
        var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        config.set("menu.order", List.of("warrior"));
        ConfigManager.addNewClasses(config, shipped);
        assertEquals(List.of("warrior"), config.getStringList("menu.order"));
    }
}
