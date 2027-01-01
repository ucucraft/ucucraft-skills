package com.ucucraft.skills.smithing;

/**
 * What a modifier does that no attribute covers; {@link GearEffects} applies it.
 *
 * @param wear   share of the item's durability loss that is skipped
 * @param bounty chance that an ore broken with the tool drops one more
 */
public record GearWork(double wear, double bounty) {
}
