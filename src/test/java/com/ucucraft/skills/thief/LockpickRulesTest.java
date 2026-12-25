package com.ucucraft.skills.thief;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The shipped lockpick table: hard for everyone, easier and richer for a Thief level by level. */
class LockpickRulesTest {

    private final YamlConfiguration shipped = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));

    @Test void nobodyStartsWithTheHardestLock() {
        assertEquals(new LockpickRules(6, 7, 600, 3, 1, 4, 1.0, 60), LockpickRules.of(shipped, 0));
        assertEquals(new LockpickRules(4, 4, 1200, 3, 1, 0, 1.0, 0), LockpickRules.of(shipped, 1));
    }

    @Test void everyLevelIsAtLeastAsGoodAsTheOneBefore() {
        for (int level = 1; level <= 5; level++) {
            LockpickRules before = LockpickRules.of(shipped, level - 1);
            LockpickRules now = LockpickRules.of(shipped, level);
            assertTrue(now.maxLength() <= before.maxLength() && now.showMs() >= before.showMs(), "lock at " + level);
            assertTrue(now.offered() >= before.offered() && now.taken() >= before.taken(), "loot at " + level);
            assertTrue(now.breakChance() <= before.breakChance(), "pick at " + level);
            assertNotEquals(before, now);
        }
        assertEquals(LockpickRules.of(shipped, 5), LockpickRules.of(shipped, 50), "past the table");
    }

    @Test void anOldConfigFallsBackToTheShippedTable() {
        var old = new YamlConfiguration();
        old.set("thief.lockpick.enabled", true);
        old.set("thief.lockpick.levels.2.taken", 3);
        old.setDefaults(shipped);
        assertEquals(LockpickRules.of(shipped, 0), LockpickRules.of(old, 0));
        assertEquals(LockpickRules.of(shipped, 4), LockpickRules.of(old, 4));
        assertEquals(3, LockpickRules.of(old, 2).taken());
        assertEquals(4, LockpickRules.of(old, 2).offered());
    }

    @Test void containersInsideContainersStayBehind() {
        List<String> never = shipped.getStringList("thief.lockpick.never");
        assertTrue(LockpickLoot.listed(Material.SHULKER_BOX, never));
        assertTrue(LockpickLoot.listed(Material.RED_SHULKER_BOX, never));
        assertTrue(LockpickLoot.listed(Material.BUNDLE, never));
        assertFalse(LockpickLoot.listed(Material.DIAMOND, never));
    }
}
