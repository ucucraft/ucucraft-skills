package com.ucucraft.skills.classes.impl;

import com.ucucraft.skills.classes.SkillClass;
import com.ucucraft.skills.config.ConfigManager;
import org.bukkit.entity.Player;

/** Faster bites, bigger and rarer fish. Fishing asks it through events: see the fisher package. */
public final class FisherClass implements SkillClass {

    public static final String ID = "fisher";

    private final ConfigManager config;

    public FisherClass(ConfigManager config) {
        this.config = config;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayNameKey() {
        return "class-names." + ID;
    }

    @Override
    public int xpForLevel(int level) {
        return (int) Math.round(config.baseXp() * Math.pow(config.multiplier(), level - 1));
    }

    @Override
    public void applyBonuses(Player player, int level) {
        // Every perk reads the current profile when it acts.
    }

    @Override
    public void clearBonuses(Player player) {
        // Nothing to revert.
    }
}
