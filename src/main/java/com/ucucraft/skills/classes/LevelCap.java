package com.ucucraft.skills.classes;

import com.ucucraft.countries.api.CountriesAPI;
import com.ucucraft.countries.api.CountriesProvider;
import com.ucucraft.countries.api.CountryView;
import com.ucucraft.skills.config.ConfigManager;
import java.util.LinkedHashMap;
import java.util.Map;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * The highest class level a player can reach now: set by the era their country has reached
 * ({@code progression.era-caps}), or {@code progression.countryless-cap} without a country.
 * Without the Countries plugin there is no cap below {@code progression.max-level}.
 */
public final class LevelCap {

    private final ConfigManager config;

    public LevelCap(ConfigManager config) {
        this.config = config;
    }

    /** Era id to the highest level it allows, in config order. */
    Map<String, Integer> caps() {
        Map<String, Integer> out = new LinkedHashMap<>();
        ConfigurationSection section = config.raw().getConfigurationSection("progression.era-caps");
        if (section != null) {
            for (String era : section.getKeys(false)) {
                out.put(era, section.getInt(era));
            }
        }
        return out;
    }

    public int cap(Player player) {
        int max = config.maxLevel();
        Map<String, Integer> caps = caps();
        CountriesAPI api = api();
        if (api == null || caps.isEmpty()) {
            return max;
        }
        try {
            CountryView country = api.getCountryOf(player.getUniqueId()).orElse(null);
            if (country == null) {
                return Math.min(max, Math.max(1, config.raw().getInt("progression.countryless-cap", 1)));
            }
            return Math.min(max, capAt(country.eraIndex(), caps, api::eraIndexOf));
        } catch (Throwable t) {
            return max;
        }
    }

    /** The highest level any era up to {@code eraIndex} allows; at least 1. */
    static int capAt(int eraIndex, Map<String, Integer> caps, java.util.function.ToIntFunction<String> indexOf) {
        int cap = 1;
        for (Map.Entry<String, Integer> e : caps.entrySet()) {
            int index = indexOf.applyAsInt(e.getKey());
            if (index >= 0 && index <= eraIndex) {
                cap = Math.max(cap, e.getValue());
            }
        }
        return cap;
    }

    /** The era a country must reach for this level, as plain text; null when no listed era gives it. */
    public String eraFor(int level) {
        CountriesAPI api = api();
        if (api == null) {
            return null;
        }
        try {
            String best = null;
            int bestIndex = Integer.MAX_VALUE;
            for (Map.Entry<String, Integer> e : caps().entrySet()) {
                int index = api.eraIndexOf(e.getKey());
                if (e.getValue() >= level && index >= 0 && index < bestIndex) {
                    best = e.getKey();
                    bestIndex = index;
                }
            }
            if (best == null) {
                return null;
            }
            String display = api.eraDisplayOf(best);
            return display == null ? best : MiniMessage.miniMessage().stripTags(display);
        } catch (Throwable t) {
            return null;
        }
    }

    private static CountriesAPI api() {
        try {
            return Bukkit.getPluginManager().getPlugin("Countries") != null ? CountriesProvider.get() : null;
        } catch (Throwable t) {
            return null;
        }
    }
}
