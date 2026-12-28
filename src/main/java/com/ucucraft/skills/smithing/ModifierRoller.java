package com.ucucraft.skills.smithing;

import com.ucucraft.skills.config.ConfigManager;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToIntFunction;

/**
 * Decides which modifier (if any) a craft/reroll produces. Positive rolls use the configured
 * level table for the crafter.
 */
public final class ModifierRoller {

    /** A rolled modifier at a specific tier. */
    public record Roll(Modifier modifier, int tier) {
    }

    private final ConfigManager config;
    private final ModifierRegistry registry;

    public ModifierRoller(ConfigManager config, ModifierRegistry registry) {
        this.config = config;
        this.registry = registry;
    }

    /** Roll using the class's level table. Empty results can fall back to tier one at a forge. */
    public Optional<Roll> rollPositive(String base, int level, GearType type) {
        return rollPositive(base, level, type, 0);
    }

    /** As above, with extraChance added to the level's base chance (Steady Hand, Grandmaster). */
    public Optional<Roll> rollPositive(String base, int level, GearType type, double extraChance) {
        List<Modifier> pool = registry.positivesFor(type);
        if (pool.isEmpty()) {
            return Optional.empty();
        }
        ConfigurationSection cfg = config.raw().getConfigurationSection(
                base + ".levels." + Math.max(1, Math.min(4, level)));
        if (cfg == null) {
            return Optional.empty();
        }
        double chance = Math.clamp(cfg.getDouble("base-chance", 0.2) + extraChance, 0, 1);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        if (rnd.nextDouble() > chance) {
            return Optional.empty();
        }

        int maxTier = cfg.getInt("max-tier", 2);
        int tier = weightedTier(cfg.getIntegerList("tier-weights"), maxTier);
        Modifier modifier = pick(pool);
        tier = Math.min(tier, modifier.maxTier());
        return tier < 1 ? Optional.empty() : Optional.of(new Roll(modifier, tier));
    }

    /** One modifier of a non-empty pool, the rarer ones less often ({@code smithing.rarity-weights}). */
    public Modifier pick(List<Modifier> pool) {
        return pick(pool, rarity -> config.raw().getInt("smithing.rarity-weights." + rarity.id(), rarity.weight),
                ThreadLocalRandom.current().nextDouble());
    }

    /** The modifier at roll, in [0, 1), of the pool laid out by weight. */
    static Modifier pick(List<Modifier> pool, ToIntFunction<Rarity> weights, double roll) {
        int total = 0;
        for (Modifier modifier : pool) {
            total += Math.max(0, weights.applyAsInt(modifier.rarity()));
        }
        if (total <= 0) {
            return pool.get((int) (roll * pool.size()));
        }
        double left = roll * total;
        for (Modifier modifier : pool) {
            left -= Math.max(0, weights.applyAsInt(modifier.rarity()));
            if (left < 0) {
                return modifier;
            }
        }
        return pool.getLast();
    }

    private static int weightedTier(List<Integer> weights, int maxTier) {
        int total = 0;
        for (int i = 0; i < maxTier && i < weights.size(); i++) {
            total += Math.max(0, weights.get(i));
        }
        if (total <= 0) {
            return 1;
        }
        int pick = ThreadLocalRandom.current().nextInt(total);
        for (int i = 0; i < maxTier && i < weights.size(); i++) {
            pick -= Math.max(0, weights.get(i));
            if (pick < 0) {
                return i + 1;
            }
        }
        return 1;
    }
}
