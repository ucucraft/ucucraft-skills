package com.ucucraft.skills.smithing;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Loads modifier definitions from {@code modifiers/positive/} and {@code modifiers/negative/}.
 * Each {@code .yml} file is one modifier; the file name (minus extension) is its id.
 */
public final class ModifierRegistry {

    /** Bundled seed files, copied to the data folder on first run. */
    static final String[] DEFAULTS = {
            "modifiers/positive/keen.yml",
            "modifiers/positive/brutal.yml",
            "modifiers/positive/reinforced.yml",
            "modifiers/positive/warding.yml",
            "modifiers/positive/precise.yml",
            "modifiers/positive/rapid.yml",
            "modifiers/positive/hawkeye.yml",
            "modifiers/positive/swift-digging.yml",
            "modifiers/positive/far-reach.yml",
            "modifiers/positive/tidal.yml",
            "modifiers/positive/light-haft.yml",
            "modifiers/positive/frenzied.yml",
            "modifiers/positive/lunging.yml",
            "modifiers/positive/cleaving.yml",
            "modifiers/positive/crushing.yml",
            "modifiers/positive/swift-stride.yml",
            "modifiers/positive/feathered.yml",
            "modifiers/positive/steadfast.yml",
            "modifiers/positive/seaworthy.yml",
            "modifiers/positive/heatproof.yml",
            "modifiers/positive/silent.yml",
            "modifiers/positive/stalking.yml",
            "modifiers/positive/braced.yml",
            "modifiers/negative/dull.yml",
            "modifiers/negative/brittle.yml",
            "modifiers/negative/heavy.yml",
            "modifiers/negative/frayed.yml",
    };

    /** SHA-256 of files as earlier versions shipped them: an untouched copy is replaced by the current one. */
    private static final Set<String> OUTDATED = Set.of(
            "dbe65a52fb13b4c4b5a625eca43e9df808b21b458d2d3fcdf48aea3b5d1c6c44" /* keen */,
            "a0af369576a06afa02c6de67a4c1d84f9d6f388819981a9e77ea941b9a0a4fdf" /* brutal */,
            "e42693c8b330c1dbdfece973543484779d6540d1fe52a97ee6a0c97f48f0df81" /* precise */,
            "88d3a06e08cd4603f87c2bea4f5fdfc8e9dae8d3703a492d324dcbac99b91746" /* reinforced */,
            "4a70d025f731f8784215d06737b00c94baece3b2afdc188ee2e1d560e3704bc6" /* warding */,
            "bdb41e211d4b93bb297d33e1e4a915616366b5e3d898144c52fb345c74798808" /* hawkeye */,
            "d497dd8d30ebc85765d14326403f8ace8ae771ddcc31721d0520aa545d7b5cd9" /* rapid */);

    private final Plugin plugin;
    private final Map<String, Modifier> byId = new LinkedHashMap<>();
    private final List<Modifier> positives = new ArrayList<>();
    private final List<Modifier> negatives = new ArrayList<>();

    public ModifierRegistry(Plugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        byId.clear();
        positives.clear();
        negatives.clear();
        seedDefaults();
        loadDir(new File(plugin.getDataFolder(), "modifiers/positive"), true);
        loadDir(new File(plugin.getDataFolder(), "modifiers/negative"), false);
        plugin.getLogger().info("Loaded " + positives.size() + " positive and "
                + negatives.size() + " negative modifiers.");
    }

    private void seedDefaults() {
        for (String path : DEFAULTS) {
            if (plugin.getResource(path) == null) continue;
            File file = new File(plugin.getDataFolder(), path);
            if (!file.exists()) {
                plugin.saveResource(path, false);
            } else if (OUTDATED.contains(sha256(file))) {
                plugin.saveResource(path, true);
                plugin.getLogger().info("Updated " + path + " to this version's numbers.");
            }
        }
    }

    private static String sha256(File file) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(java.nio.file.Files.readAllBytes(file.toPath()));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (java.io.IOException | java.security.NoSuchAlgorithmException e) {
            return "";
        }
    }

    private void loadDir(File dir, boolean positiveDir) {
        File[] files = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null) {
            return;
        }
        for (File file : files) {
            String id = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
            Modifier modifier = parse(id, YamlConfiguration.loadConfiguration(file), positiveDir);
            if (modifier != null) {
                register(modifier);
            }
        }
    }

    private Modifier parse(String id, YamlConfiguration yaml, boolean positiveDir) {
        boolean positive = yaml.getBoolean("positive", positiveDir);
        Set<GearType> categories = EnumSet.noneOf(GearType.class);
        for (String cat : yaml.getStringList("categories")) {
            GearType type = GearType.fromId(cat);
            if (type != null) {
                categories.add(type);
            }
        }
        if (categories.isEmpty()) {
            plugin.getLogger().warning("Modifier '" + id + "' has no valid categories, skipping.");
            return null;
        }
        ConfigurationSection tiersSection = yaml.getConfigurationSection("tiers");
        if (tiersSection == null) {
            plugin.getLogger().warning("Modifier '" + id + "' has no tiers, skipping.");
            return null;
        }
        Map<Integer, ModifierTier> tiers = new LinkedHashMap<>();
        for (String key : tiersSection.getKeys(false)) {
            int tier;
            try {
                tier = Integer.parseInt(key);
            } catch (NumberFormatException e) {
                continue;
            }
            ConfigurationSection s = tiersSection.getConfigurationSection(key);
            if (s == null) {
                continue;
            }
            tiers.put(tier, new ModifierTier(tier,
                    s.getString("name", id),
                    parseAttributes(id, s.getConfigurationSection("attributes"))));
        }
        if (tiers.isEmpty()) {
            plugin.getLogger().warning("Modifier '" + id + "' defines no valid tiers, skipping.");
            return null;
        }
        return new Modifier(id, positive, categories, tiers);
    }

    private Map<Attribute, Double> parseAttributes(String id, ConfigurationSection section) {
        Map<Attribute, Double> attributes = new LinkedHashMap<>();
        if (section == null) {
            return attributes;
        }
        for (String key : section.getKeys(false)) {
            Attribute attribute = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key.toLowerCase(Locale.ROOT)));
            if (attribute == null) {
                plugin.getLogger().warning("Modifier '" + id + "' references unknown attribute '" + key + "'.");
                continue;
            }
            attributes.put(attribute, section.getDouble(key));
        }
        return attributes;
    }

    private void register(Modifier modifier) {
        byId.put(modifier.id(), modifier);
        (modifier.positive() ? positives : negatives).add(modifier);
    }

    public Modifier get(String id) {
        return id == null ? null : byId.get(id.toLowerCase(Locale.ROOT));
    }

    public List<Modifier> positivesFor(GearType type) {
        return positives.stream().filter(m -> m.appliesTo(type)).toList();
    }

    /** What a forge can turn this item into: anything for its type but the modifier it has now. */
    public List<Modifier> forgeable(GearType type, String current) {
        List<Modifier> all = positivesFor(type);
        List<Modifier> others = all.stream().filter(m -> !m.id().equals(current)).toList();
        return others.isEmpty() ? all : others;
    }

    public List<Modifier> negativesFor(GearType type) {
        return negatives.stream().filter(m -> m.appliesTo(type)).toList();
    }
}
