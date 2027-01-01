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
            "modifiers/positive/pointed.yml",
            "modifiers/positive/darting.yml",
            "modifiers/positive/poised.yml",
            "modifiers/positive/long-shaft.yml",
            "modifiers/positive/jousting.yml",
            "modifiers/positive/phalanx.yml",
            "modifiers/positive/vanguard.yml",
            "modifiers/positive/enduring.yml",
            "modifiers/positive/bountiful.yml",
            "modifiers/positive/warlike.yml",
            "modifiers/positive/toiling.yml",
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
            "d497dd8d30ebc85765d14326403f8ace8ae771ddcc31721d0520aa545d7b5cd9" /* rapid */,
            // 0.12.0, before rarities
            "7f6365b7bb4f17a34163e635f00a01685e5c35a29027c0a550188737471ce65c" /* cleaving */,
            "9433c10001b24674554f7568f9add5db883e01f5335d0cb5fe17e9990a37a32b" /* crushing */,
            "08741c4a0ebbce6a8ac7722de87555b012c45bd549ca4aa59693b02c56a30e37" /* keen */,
            "ab3b7d59a0b807de3442677e94cc15dff0a27ef0cf5dfd8bc3158c289418edcb" /* frenzied */,
            "d7d1f3ea6cb1685356090a3eefe18d535cf1d0c02883b48abe62007a3f756cbb" /* lunging */,
            "dc7f1377fee702b576b4c536fa9afa2d33147613f1fcd8bb9db8ca19d33231d8" /* brutal */,
            "64791c10fa7a156b86bf528c21ee63e8d48d0f5d2fd72928f58ca9b005e40d8e" /* swift-digging */,
            "1f3aa9eab254d5ff62eb3e0d4b1d2739ccbf5546a009f609b4a52faf530ad0ee" /* tidal */,
            "89cf350f2ade27eaf24151cacb15581fbea99fffeb2f91d39c3c472a6d67437b" /* precise */,
            "7d244814c60af4547b1368be79f7e123d04c6dc535e59e560d03e1a95bc412a0" /* light-haft */,
            "b7dcb9ffec007803b8b390a8df4f0ddb9a6fdacc67835e82f9d1100b326f11a4" /* far-reach */,
            "6b20882f1e9b03b6a5510bcad7d887f0fa4dc033ad5254f41f3badf467991175" /* feathered */,
            "13bbe7507c57fd9753909e067ced5e68b7f7a4f07e9728a96c5ed775d4c488aa" /* heatproof */,
            "7fd3a5696d621c8e058827a2e87e92690d068342e4fa0861ab2f30e99935af69" /* seaworthy */,
            "7bfa1e01bfc9fda1aa91a8f427e3e684ca1567c36c8c36b71e48e76f799845af" /* silent */,
            "010b1767c2d3aa66de024856ca6db1d6715ec70227941850eb409974bd85da6c" /* steadfast */,
            "f14e7de21721dd3b57fc322afa677323268f4a8c2f684b0cbf041bbccba29418" /* reinforced */,
            "9395d9a23014adad09327e1fa59d0aff7fa1009b4d47ec55b2f49c0d07567426" /* swift-stride */,
            "ae9ef9e052ddf540af7525c7c784bd89fca5d132ae547a87ef129b38a4c8164e" /* warding */,
            "1dfe30a24b9d06fd1a20a87f06921d00543fc88f10b675b824e68f7ff584ecd3" /* braced */,
            "5cb61740c569753ffadc0a3352b7d69573331698034ff35c98df318fa4defe4b" /* stalking */,
            "2d51349d9a0f3e43fdb54995150bb276d4bf2d6e2a42b45c0476685b94645b23" /* hawkeye */,
            "a8b45d0a57af172d5d9e8bca265583b9b3c9f7219739f7d4d8681ed9d959bd12" /* rapid */,
            // before the forge window (2027-01-01)
            "812aa6010a5457202e86d1a80fa3551f9114fba33ecfdb5785e01d10cbe261e9" /* tidal */,
            "cf5c9f5704da3ddca22ff7b25856b513ec60cbda84b6e11681c8d5b55517791e" /* feathered */,
            "11a3f2324f67383b3082d1b79534b486aead63023a737ea61f44a76df2cee72c" /* seaworthy */,
            "dca5b2275073dae5da3eabaa41ff6cf70fe8198b1251b0bbd0dd7b9cdc03ebbd" /* steadfast */,
            "5044dcc41b6ab791f138677ab3e7c856b9985efc7bb72bc655e0a5544ed7364a" /* heatproof */,
            "8b19b7a64c06ca41b9ceba193957043905863682744b358d3770eb4e09b5080c" /* silent */,
            "38a61bbb7070461b4c9c9c5e3b301fbefa2fa0cefbb3510c0a247e6ff44c4173" /* precise */);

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
                    parseAttributes(id, s.getConfigurationSection("attributes")),
                    new SpearWork(s.getDouble("spear.reach"), s.getDouble("spear.charge"), s.getInt("spear.ready")),
                    new GearWork(s.getDouble("work.wear"), s.getDouble("work.bounty"))));
        }
        if (tiers.isEmpty()) {
            plugin.getLogger().warning("Modifier '" + id + "' defines no valid tiers, skipping.");
            return null;
        }
        return new Modifier(id, positive, categories, Rarity.fromId(yaml.getString("rarity")), tiers);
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
