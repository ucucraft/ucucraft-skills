package com.ucucraft.skills.thief;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

/**
 * How hard a lock is for someone and what they get out of it: {@code thief.lockpick.untrained}, or
 * the {@code thief.lockpick.levels} entry of a Thief's level. Levels past the last entry use the last.
 *
 * @param offered     stacks shown from inside the container
 * @param taken       how many of them may be taken
 * @param maxItems    most items out of one stack, 0 for all of it
 * @param breakChance chance from 0 to 1 that a failed try breaks the lockpick
 */
record LockpickRules(int startLength, int maxLength, long showMs, int offered, int taken, int maxItems,
                     double breakChance, int cooldownSeconds) {

    private static final String ROOT = "thief.lockpick.";

    static LockpickRules of(ConfigurationSection config, int thiefLevel) {
        String path = ROOT + "untrained";
        for (int level = thiefLevel; level >= 1; level--) {
            if (config.get(ROOT + "levels." + level) != null) {
                path = ROOT + "levels." + level;
                break;
            }
        }
        // Single-argument getters, so that an older config.yml falls back to the shipped values.
        int start = Math.max(1, config.getInt(path + ".start-length"));
        return new LockpickRules(start, Math.max(start, config.getInt(path + ".max-length")),
                Math.max(100, config.getLong(path + ".show-ms")),
                Math.clamp(config.getInt(path + ".offered"), 1, 9), Math.max(1, config.getInt(path + ".taken")),
                Math.max(0, config.getInt(path + ".max-items")), Math.clamp(config.getDouble(path + ".break-chance"), 0, 1),
                Math.max(0, config.getInt(path + ".cooldown-seconds")));
    }

    /** The settings of the sequence game for this lock. */
    ConfigurationSection game(int answerSeconds) {
        var settings = new MemoryConfiguration();
        settings.set("start-length", startLength);
        settings.set("max-length", maxLength);
        settings.set("show-ms", showMs);
        settings.set("answer-seconds", answerSeconds);
        return settings;
    }
}
