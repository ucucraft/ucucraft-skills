package com.ucucraft.skills.config;

import com.ucucraft.skills.SkillsPlugin;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

/** Typed access to config.yml. */
public final class ConfigManager {

    private final SkillsPlugin plugin;

    public ConfigManager(SkillsPlugin plugin) {
        this.plugin = plugin;
        addNewClasses(plugin.getConfig(), plugin.getConfig().getDefaults());
    }

    public FileConfiguration raw() {
        return plugin.getConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        addNewClasses(plugin.getConfig(), plugin.getConfig().getDefaults());
    }

    /**
     * A config.yml written before a class existed has no tree for it. Its tree, XP, numbers and place in the
     * menu then come from the shipped file, in memory only. A class whose tree is in the file is left as it is.
     */
    static void addNewClasses(ConfigurationSection config, ConfigurationSection shipped) {
        ConfigurationSection trees = shipped == null ? null : shipped.getConfigurationSection("trees");
        if (trees == null || !config.contains("trees", true)) {
            return;
        }
        List<String> order = new ArrayList<>(config.getStringList("menu.order"));
        for (String id : trees.getKeys(false)) {
            if (!trees.isConfigurationSection(id) || config.contains("trees." + id, true)) {
                continue;
            }
            for (String path : List.of("trees." + id, "xp." + id, "classes." + id, "menu.colours." + id, id)) {
                copy(config, shipped, path);
            }
            if (!order.contains(id)) {
                order.add(id);
            }
        }
        config.set("menu.order", order);
    }

    private static void copy(ConfigurationSection to, ConfigurationSection from, String path) {
        ConfigurationSection section = from.getConfigurationSection(path);
        if (section == null) {
            if (from.contains(path) && !to.contains(path, true)) {
                to.set(path, from.get(path));
            }
            return;
        }
        for (String key : section.getKeys(false)) {
            copy(to, from, path + "." + key);
        }
    }

    public String locale() {
        return raw().getString("language", raw().getString("locale", "en"));
    }

    public String storageType() {
        return raw().getString("storage.type", "yaml");
    }

    public double baseXp() {
        return raw().getDouble("progression.base-xp", 100);
    }

    public double multiplier() {
        return raw().getDouble("progression.multiplier", 1.35);
    }

    public int maxLevel() {
        return raw().getInt("progression.max-level", 50);
    }
}
