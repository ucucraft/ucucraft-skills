package com.ucucraft.skills.smithing;

import org.bukkit.attribute.Attribute;

import java.util.Map;

/**
 * One "legendary level" of a modifier: its proxy name (MiniMessage prefix shown on the item), the
 * attribute deltas it applies and, for spears, what it changes about the spear itself.
 */
public record ModifierTier(int tier, String name, Map<Attribute, Double> attributes, SpearWork spear) {
}
