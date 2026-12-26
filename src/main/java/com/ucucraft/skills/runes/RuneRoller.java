package com.ucucraft.skills.runes;

import com.ucucraft.skills.config.ConfigManager;
import org.bukkit.inventory.meta.trim.TrimMaterial;

/** Trim material tiers, which set a template's duplication budget ({@code runes.duplication.max-copies}). */
public final class RuneRoller {

    private final ConfigManager config;

    public RuneRoller(ConfigManager config) {
        this.config = config;
    }

    /** The trim material's tier (1-5), or 0 if it is not a mapped trim material. */
    public int materialTier(TrimMaterial material) {
        if (material == null) {
            return 0;
        }
        return config.raw().getInt("runes.materials." + material.key().value(), 0);
    }

    /** The most times a template duplicated with this material tier may itself be duplicated. */
    public int maxCopies(int tier) {
        return config.raw().getInt("runes.duplication.max-copies." + tier, 1);
    }
}
