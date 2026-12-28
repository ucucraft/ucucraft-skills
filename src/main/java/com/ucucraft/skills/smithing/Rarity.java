package com.ucucraft.skills.smithing;

import java.util.Locale;

/** How often a modifier comes up at a forge, next to the others its gear type can get. */
public enum Rarity {
    COMMON(10), UNCOMMON(6), RARE(3);

    /** The weight used when config.yml has none under {@code smithing.rarity-weights}. */
    public final int weight;

    Rarity(int weight) {
        this.weight = weight;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Common for a missing or unknown id. */
    public static Rarity fromId(String id) {
        for (Rarity rarity : values()) {
            if (rarity.id().equalsIgnoreCase(id)) {
                return rarity;
            }
        }
        return COMMON;
    }
}
