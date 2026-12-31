package com.ucucraft.skills.classes;

import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.DataStore;
import com.ucucraft.skills.data.PlayerProfile;
import com.ucucraft.skills.lang.LangManager;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Owns assignment, XP, level-ups and bonus application. */
public final class ClassManager implements Listener {

    private final DataStore store;
    private final SkillClassRegistry registry;
    private final LangManager lang;
    private final ConfigManager config;
    private final Map<UUID, PlayerProfile> cache = new HashMap<>();
    private final LevelCap levelCap;
    private Map<String, SkillTree> trees = Map.of();
    private final java.util.List<java.util.function.Consumer<Player>> treeListeners = new java.util.ArrayList<>();

    public ClassManager(DataStore store, SkillClassRegistry registry, LangManager lang, ConfigManager config) {
        this.store = store;
        this.registry = registry;
        this.lang = lang;
        this.config = config;
        this.levelCap = new LevelCap(config);
        reloadTrees();
    }

    // --- Skill trees ------------------------------------------------------------------------

    /** Reads trees.* again; call after a config reload. */
    public void reloadTrees() {
        trees = SkillTree.load(config.raw().getConfigurationSection("trees"));
    }

    /** The class's tree, or null when config.yml has none for it. */
    public SkillTree tree(String classId) {
        return classId == null ? null : trees.get(classId);
    }

    /**
     * Whether the player is of this class and has this node: the root always, others once learned.
     * A class without a tree in config counts every node as learned, so nothing locks by mistake.
     */
    public boolean has(Player player, String classId, String node) {
        PlayerProfile profile = profile(player);
        if (!classId.equals(profile.classId())) {
            return false;
        }
        SkillTree tree = tree(classId);
        if (tree == null) {
            return true;
        }
        SkillTree.Node n = tree.node(node);
        return n != null && tree.learned(n, profile.learned());
    }

    public boolean is(Player player, String classId) {
        return classId.equals(profile(player).classId());
    }

    /** The sum of a bonus over the nodes the player has learned, 0 without any. */
    public double bonus(Player player, String key) {
        PlayerProfile profile = profile(player);
        SkillTree tree = tree(profile.classId());
        if (tree == null) {
            return 0;
        }
        double sum = 0;
        for (SkillTree.Node node : tree.nodes()) {
            if (tree.learned(node, profile.learned())) {
                sum += node.bonus().getOrDefault(key, 0.0);
            }
        }
        return sum;
    }

    /** Tells the player a node they lack is learned in the skill tree. */
    public void sendLocked(Player player, String classId, String node) {
        lang.send(player, "tree.locked", Map.of("node", lang.plain("tree." + classId + "." + node + ".name")));
    }

    /** Points left to spend; 0 without a class or a tree. */
    public int points(Player player) {
        PlayerProfile profile = profile(player);
        SkillTree tree = tree(profile.classId());
        return tree == null ? 0 : tree.points(profile.level(), profile.learned());
    }

    /** Learns a node. Returns why not, or null when it was learned. */
    public SkillTree.Refusal learn(Player player, String node) {
        PlayerProfile profile = profile(player);
        SkillTree tree = tree(profile.classId());
        if (tree == null) {
            return SkillTree.Refusal.UNKNOWN;
        }
        SkillTree.Refusal refusal = tree.refusal(node, profile.level(), profile.learned());
        if (refusal == null) {
            profile.learned().add(node);
            applyTree(player);
            store.save(profile);
        }
        return refusal;
    }

    /** Milliseconds until the tree can be reset again; 0 when it can be now. */
    public long resetWait(Player player) {
        return Math.max(0, profile(player).nextTreeReset() - System.currentTimeMillis());
    }

    /** Gives back every point; false while the cooldown runs or with nothing to give back. */
    public boolean resetTree(Player player) {
        PlayerProfile profile = profile(player);
        if (profile.learned().isEmpty() || resetWait(player) > 0) {
            return false;
        }
        profile.learned().clear();
        profile.setGuardStance(false, 0);
        long hours = Math.max(0, config.raw().getLong("trees.reset-cooldown-hours", 24));
        profile.nextTreeReset(System.currentTimeMillis() + hours * 3_600_000L);
        applyTree(player);
        store.save(profile);
        return true;
    }

    private static final String TREE_KEY = "tree_";

    /** Runs the action whenever a player's learned nodes change or are put back on joining. */
    public void onTreeChange(java.util.function.Consumer<Player> action) {
        treeListeners.add(action);
    }

    /** Puts the learned nodes' attribute modifiers on the player, and takes off any others. */
    public void applyTree(Player player) {
        applyAttributes(player);
        treeListeners.forEach(action -> action.accept(player));
    }

    private void applyAttributes(Player player) {
        for (Attribute attribute : Registry.ATTRIBUTE) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            for (AttributeModifier modifier : java.util.List.copyOf(instance.getModifiers())) {
                if (modifier.getKey().getNamespace().equals("skills") && modifier.getKey().getKey().startsWith(TREE_KEY)) {
                    instance.removeModifier(modifier);
                }
            }
        }
        PlayerProfile profile = profile(player);
        SkillTree tree = tree(profile.classId());
        if (tree == null) {
            return;
        }
        for (SkillTree.Node node : tree.nodes()) {
            if (!tree.learned(node, profile.learned())) {
                continue;
            }
            int i = 0;
            for (String spec : node.attributes()) {
                String[] parts = spec.trim().split("\\s+");
                Attribute attribute = parts.length == 2 ? Registry.ATTRIBUTE.get(NamespacedKey.minecraft(parts[0])) : null;
                AttributeInstance instance = attribute == null ? null : player.getAttribute(attribute);
                if (instance == null) {
                    continue;
                }
                boolean multiply = parts[1].startsWith("*");
                double amount;
                try {
                    amount = Double.parseDouble(multiply ? parts[1].substring(1) : parts[1]);
                } catch (NumberFormatException e) {
                    continue;
                }
                instance.addTransientModifier(new AttributeModifier(
                        new NamespacedKey("skills", TREE_KEY + tree.classId() + "_" + node.id() + "_" + i++), amount,
                        multiply ? AttributeModifier.Operation.MULTIPLY_SCALAR_1 : AttributeModifier.Operation.ADD_NUMBER));
            }
        }
    }

    /** The highest level the player can reach while their country is in its current era. */
    public int levelCap(Player player) {
        return levelCap.cap(player);
    }

    /** The era a country needs for this level, as plain text; null when none is listed. */
    public String eraFor(int level) {
        return levelCap.eraFor(level);
    }

    public PlayerProfile profile(Player player) {
        return cache.computeIfAbsent(player.getUniqueId(), store::load);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerProfile profile = profile(player);
        SkillClass skillClass = registry.get(profile.classId());
        if (retired(profile.classId())) {
            offerChoice(player);
        }
        if (skillClass != null) {
            skillClass.applyBonuses(player, profile.level());
            // The country may have reached a new era while they were away.
            gain(player, profile, skillClass, 0);
            applyTree(player);
            int points = points(player);
            if (points > 0) {
                lang.send(player, "tree.points-waiting", Map.of("points", String.valueOf(points)));
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        PlayerProfile profile = cache.remove(uuid);
        if (profile != null) {
            store.save(profile);
        }
    }

    /** A class taken out of the game ({@code retired-classes}). Its players pick another and keep their level. */
    public boolean retired(String classId) {
        return classId != null && registry.get(classId) == null
                && config.raw().getStringList("retired-classes").contains(classId);
    }

    /** The classes a player may still take, in menu order. */
    public java.util.List<String> choices() {
        return config.raw().getStringList("menu.order").stream().filter(registry::exists).toList();
    }

    public void offerChoice(Player player) {
        PlayerProfile profile = profile(player);
        lang.send(player, "class.retired", Map.of("class", lang.plain("class-names." + profile.classId()),
                "level", String.valueOf(profile.level())));
        for (String id : choices()) {
            lang.send(player, "class.retired-choice", Map.of("id", id, "class", lang.plain(registry.get(id).displayNameKey())));
        }
    }

    /** Swaps a retired class for another at the same level and XP. False when the player's class isn't retired. */
    public boolean choose(Player player, String classId) {
        PlayerProfile profile = profile(player);
        if (!retired(profile.classId()) || !choices().contains(classId)) {
            return false;
        }
        int level = profile.level();
        double xp = profile.xp();
        assign(player, classId);
        profile.level(level);
        profile.xp(xp);
        registry.get(classId).applyBonuses(player, level);
        applyTree(player);
        store.save(profile);
        return true;
    }

    public boolean assign(Player player, String classId) {
        SkillClass skillClass = registry.get(classId);
        if (skillClass == null) {
            return false;
        }
        PlayerProfile profile = profile(player);
        SkillClass previous = registry.get(profile.classId());
        if (previous != null) {
            previous.clearBonuses(player);
        }
        profile.classId(skillClass.id());
        profile.level(1);
        profile.xp(0);
        profile.learned().clear();
        skillClass.applyBonuses(player, 1);
        applyTree(player);
        store.save(profile);
        return true;
    }

    public void unassign(Player player) {
        PlayerProfile profile = profile(player);
        SkillClass skillClass = registry.get(profile.classId());
        if (skillClass != null) {
            skillClass.clearBonuses(player);
        }
        profile.classId(null);
        profile.level(1);
        profile.xp(0);
        profile.learned().clear();
        applyTree(player);
        store.save(profile);
    }

    public void warriorStance(Player player, String choice) {
        PlayerProfile profile = profile(player);
        if (!config.raw().getBoolean("warrior.enabled", true)
                || !profile.hasWarriorStances()) {
            lang.send(player, "stance.locked");
            return;
        }
        boolean guard = profile.inGuardStance();
        if (choice == null || (guard ? "guard" : "assault").equalsIgnoreCase(choice)) {
            lang.send(player, guard ? "stance.guard" : "stance.assault");
            return;
        }
        if (!"assault".equalsIgnoreCase(choice) && !"guard".equalsIgnoreCase(choice)) {
            lang.send(player, "stance.usage");
            return;
        }
        long now = System.currentTimeMillis();
        long remaining = profile.nextStanceSwitch() - now;
        if (remaining > 0) {
            lang.send(player, "stance.cooldown", Map.of("seconds", String.valueOf(Math.ceilDiv(remaining, 1000))));
            return;
        }
        long cooldown = Math.max(0, config.raw().getInt("warrior.switch-cooldown-seconds", 10));
        profile.setGuardStance("guard".equalsIgnoreCase(choice), now + cooldown * 1000);
        store.save(profile);
        lang.send(player, profile.inGuardStance() ? "stance.guard" : "stance.assault");
    }

    /** Admin XP: announced in chat, under the same era cap as earned XP. */
    public void addXp(Player player, double amount) {
        PlayerProfile profile = profile(player);
        SkillClass skillClass = registry.get(profile.classId());
        if (skillClass == null) {
            lang.send(player, "class.none");
            return;
        }
        lang.send(player, "class.xp-added", Map.of("amount", format(amount)));
        gain(player, profile, skillClass, amount);
    }

    /**
     * XP for class work: {@code xp.<class>.<source>} in config.yml, shown on the action bar. Does
     * nothing when the player has no class or the source gives their class nothing.
     */
    public void award(Player player, String source) {
        award(player, source, 1);
    }

    /** The same for work done several times at once, such as a furnace emptied of eight steaks. */
    public void award(Player player, String source, int times) {
        PlayerProfile profile = profile(player);
        SkillClass skillClass = registry.get(profile.classId());
        double amount = skillClass == null ? 0 : config.raw().getDouble("xp." + skillClass.id() + "." + source, 0) * times;
        if (amount <= 0) {
            return;
        }
        com.ucucraft.skills.util.ActionBars.send(player, lang.component("class.xp-gain", Map.of(
                "amount", format(amount), "class", lang.plain(skillClass.displayNameKey()))));
        gain(player, profile, skillClass, amount);
    }

    /** Levels up for XP the country's era already allows, for example after it advanced. */
    public void catchUp(Player player) {
        PlayerProfile profile = profile(player);
        SkillClass skillClass = registry.get(profile.classId());
        if (skillClass != null) {
            gain(player, profile, skillClass, 0);
        }
    }

    /**
     * Adds XP and levels up as far as the era cap allows. At the cap the bar fills and waits: XP
     * past a full bar is lost, so a capped player is told once what era the next level needs.
     */
    private void gain(Player player, PlayerProfile profile, SkillClass skillClass, double amount) {
        int maxLevel = config.maxLevel();
        int cap = Math.min(maxLevel, levelCap.cap(player));
        int previousLevel = profile.level();
        double need = skillClass.xpForLevel(profile.level());
        boolean wasFull = profile.level() < maxLevel && profile.xp() >= need;
        profile.xp(profile.xp() + amount);
        while (profile.level() < cap && profile.xp() >= skillClass.xpForLevel(profile.level())) {
            profile.xp(profile.xp() - skillClass.xpForLevel(profile.level()));
            profile.level(profile.level() + 1);
        }
        if (profile.level() >= cap && profile.level() < maxLevel) {
            double full = skillClass.xpForLevel(profile.level());
            profile.xp(Math.min(profile.xp(), full));
            if (!wasFull && profile.xp() >= full && profile.level() == previousLevel) {
                String era = levelCap.eraFor(profile.level() + 1);
                lang.send(player, era != null ? "class.era-capped" : "class.capped", Map.of(
                        "class", lang.plain(skillClass.displayNameKey()),
                        "level", String.valueOf(profile.level() + 1), "era", era != null ? era : ""));
            }
        }

        if (profile.level() > previousLevel) {
            skillClass.applyBonuses(player, profile.level());
            lang.send(player, "class.level-up", Map.of(
                    "class", lang.plain(skillClass.displayNameKey()),
                    "level", String.valueOf(profile.level())));
            if (tree(skillClass.id()) != null) {
                lang.send(player, "tree.points-waiting", Map.of("points", String.valueOf(points(player))));
            }
            if (profile.level() >= maxLevel) {
                lang.send(player, "class.max-level");
            }
        }
        if (amount != 0 || profile.level() != previousLevel) {
            store.save(profile);
        }
    }

    /** Strength of the class's accessibility (visual cue) bonus, 0 if none. */
    public int accessibilityCueLevel(Player player) {
        PlayerProfile profile = profile(player);
        if (!profile.hasClass()) {
            return 0;
        }
        return config.raw().getInt("classes." + profile.classId() + ".visual-cue-level", 0);
    }

    public void saveAll() {
        for (PlayerProfile profile : cache.values()) {
            store.save(profile);
        }
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }
}
