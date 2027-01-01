package com.ucucraft.skills.menu;

import com.ucucraft.skills.smithing.ForgeRules;
import com.ucucraft.skills.smithing.Modifier;
import com.ucucraft.skills.smithing.ModifierTier;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.IntUnaryOperator;

/** Puts modifiers into words for the forge window. */
final class ForgeText {

    /** Attributes shown as a share, with the value a player starts from. The rest are shown as they are. */
    private static final Map<String, Double> SHARES = Map.ofEntries(Map.entry("movement_speed", 0.1), Map.entry("sneaking_speed", 0.3),
            Map.entry("submerged_mining_speed", 0.2), Map.entry("block_break_speed", 1.0), Map.entry("knockback_resistance", 1.0),
            Map.entry("explosion_knockback_resistance", 1.0), Map.entry("sweeping_damage_ratio", 1.0), Map.entry("burning_time", 1.0),
            Map.entry("fall_damage_multiplier", 1.0), Map.entry("water_movement_efficiency", 1.0));

    private ForgeText() {
    }

    /** What a modifier is for: its text in the language file, or its best star's name for one a server added. */
    static ForgeScreen.Option option(Modifier modifier, int pickLevel, int smithLevel, List<Integer> thresholds, int masterpiece,
                                     IntUnaryOperator cap, BiFunction<String, Map<String, String>, String> text) {
        List<ForgeScreen.Star> stars = new ArrayList<>();
        for (int n = 1; n <= modifier.maxTier(); n++) {
            ModifierTier tier = modifier.tier(n);
            if (tier == null) continue;
            int level = 1;
            while (level < 4 && ForgeRules.scoreFor(n, thresholds, cap.applyAsInt(level), masterpiece) < 0) level++;
            stars.add(new ForgeScreen.Star(strip(tier.name()), effects(tier, text),
                    ForgeRules.scoreFor(n, thresholds, cap.applyAsInt(smithLevel), masterpiece), level));
        }
        String key = "forge.for." + modifier.id(), name = text.apply(key, Map.of());
        return new ForgeScreen.Option(modifier.id(), name.equals(key) ? strip(modifier.tier(modifier.maxTier()).name()) : name, pickLevel, stars);
    }

    static String effects(ModifierTier tier, BiFunction<String, Map<String, String>, String> text) {
        List<String> parts = new ArrayList<>();
        tier.attributes().forEach((attribute, amount) -> {
            String id = attribute.getKey().getKey(), key = "forge.stat." + id;
            Double whole = SHARES.get(id);
            String value = whole == null ? signed(amount) : signed(amount / whole * 100) + "%";
            String line = text.apply(key, Map.of("value", value));
            parts.add(line.equals(key) ? value + " " + id.replace('_', ' ') : line);
        });
        if (tier.spear().reach() != 0) parts.add(text.apply("forge.stat.spear-reach", Map.of("value", signed(tier.spear().reach()))));
        if (tier.spear().charge() != 0) parts.add(text.apply("forge.stat.spear-charge", Map.of("value", signed(tier.spear().charge() * 100) + "%")));
        if (tier.spear().ready() != 0) parts.add(text.apply("forge.stat.spear-ready", Map.of("value", signed(-tier.spear().ready() / 20.0))));
        if (tier.work().wear() != 0) parts.add(text.apply("forge.stat.wear", Map.of("value", signed(-tier.work().wear() * 100) + "%")));
        if (tier.work().bounty() != 0) parts.add(text.apply("forge.stat.bounty", Map.of("value", signed(tier.work().bounty() * 100).substring(1) + "%")));
        return String.join(" · ", parts);
    }

    private static String signed(double value) {
        String number = new BigDecimal(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        return value > 0 ? "+" + number : number.replace('-', '−');
    }

    private static String strip(String mini) {
        return mini.replaceAll("<[^>]+>", "");
    }
}
