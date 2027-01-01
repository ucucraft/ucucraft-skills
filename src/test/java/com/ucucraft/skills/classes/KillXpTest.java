package com.ucucraft.skills.classes;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.junit.jupiter.api.Test;

class KillXpTest {
    @Test void customMobsCountAndFarmsDoNot() {
        for (String origin : List.of("NATURAL", "VARIANT", "EXTRA", "SWARM")) assertFalse(KillXp.farmed(SpawnReason.CUSTOM, origin), origin);
        assertFalse(KillXp.farmed(SpawnReason.NATURAL, null));
        assertTrue(KillXp.farmed(SpawnReason.CUSTOM, null));
        assertTrue(KillXp.farmed(SpawnReason.CUSTOM, "TEST"));
        for (var reason : List.of(SpawnReason.SPAWNER, SpawnReason.TRIAL_SPAWNER, SpawnReason.SPAWNER_EGG, SpawnReason.COMMAND, SpawnReason.BREEDING)) {
            assertTrue(KillXp.farmed(reason, null), reason.name());
            assertTrue(KillXp.farmed(reason, "VARIANT"), reason.name());
        }
    }
}
