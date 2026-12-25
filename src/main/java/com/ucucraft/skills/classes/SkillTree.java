package com.ucucraft.skills.classes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * One class's skill tree from {@code trees.<class>} in config.yml. The root node comes with the
 * class. Every class level after the first gives one point. A node needs its class level (so the
 * country's era), one of the nodes it {@code requires}, and none of the nodes it {@code excludes}.
 */
public record SkillTree(String classId, List<Node> nodes) {

    /**
     * A node. column is its class level, row its line in the drawing. attributes are
     * "attribute amount" pairs ("max_health 4", "movement_speed *0.1" for a multiplier); bonus
     * adds to numbers the class's code reads through {@link ClassManager#bonus}.
     */
    public record Node(String id, int level, int row, String icon, List<String> requires, List<String> excludes,
                       List<String> attributes, Map<String, Double> bonus) {
        public boolean root() {
            return requires.isEmpty();
        }
    }

    /** Why a node can't be learned, or null when it can. */
    public enum Refusal { TAKEN, NO_POINTS, LEVEL, PATH, EXCLUDED, UNKNOWN }

    public Node node(String id) {
        for (Node node : nodes) {
            if (node.id().equals(id)) {
                return node;
            }
        }
        return null;
    }

    public Node root() {
        for (Node node : nodes) {
            if (node.root()) {
                return node;
            }
        }
        return null;
    }

    /** Points a player at this level has left: one per level after the first, less the nodes learned. */
    public int points(int level, Set<String> learned) {
        int spent = 0;
        for (Node node : nodes) {
            if (!node.root() && learned.contains(node.id())) {
                spent++;
            }
        }
        return Math.max(0, level - 1 - spent);
    }

    public boolean learned(Node node, Set<String> learned) {
        return node.root() || learned.contains(node.id());
    }

    /** The node a learned node or a choice of it rules out, if any. */
    public Node blocker(Node node, Set<String> learned) {
        for (String other : node.excludes()) {
            if (learned.contains(other)) {
                return node(other);
            }
        }
        for (Node other : nodes) {
            if (learned.contains(other.id()) && other.excludes().contains(node.id())) {
                return other;
            }
        }
        return null;
    }

    public Refusal refusal(String id, int level, Set<String> learned) {
        Node node = node(id);
        if (node == null) {
            return Refusal.UNKNOWN;
        }
        if (learned(node, learned)) {
            return Refusal.TAKEN;
        }
        if (blocker(node, learned) != null) {
            return Refusal.EXCLUDED;
        }
        boolean path = false;
        for (String parent : node.requires()) {
            Node p = node(parent);
            path |= p != null && learned(p, learned);
        }
        if (!path) {
            return Refusal.PATH;
        }
        if (level < node.level()) {
            return Refusal.LEVEL;
        }
        if (points(level, learned) <= 0) {
            return Refusal.NO_POINTS;
        }
        return null;
    }

    /** The node with its lines past the skills that are switched off drawn to what those needed. */
    private static Node without(Node node, Map<String, List<String>> off) {
        List<String> requires = new ArrayList<>(node.requires());
        for (int i = 0; i < requires.size(); i++) {
            List<String> behind = off.get(requires.get(i));
            if (behind != null) {
                requires.remove(i--);
                behind.stream().filter(id -> !requires.contains(id)).forEach(requires::add);
            }
        }
        List<String> excludes = node.excludes().stream().filter(id -> !off.containsKey(id)).toList();
        return new Node(node.id(), node.level(), node.row(), node.icon(), List.copyOf(requires), excludes,
                node.attributes(), node.bonus());
    }

    /**
     * Every tree under the section, keyed by class id. A class without one gets none. A skill whose
     * {@code needs} names a setting that is off is left out, and points spent on it are free again.
     */
    public static Map<String, SkillTree> load(ConfigurationSection trees) {
        Map<String, SkillTree> out = new LinkedHashMap<>();
        if (trees == null) {
            return out;
        }
        for (String classId : trees.getKeys(false)) {
            ConfigurationSection section = trees.getConfigurationSection(classId);
            if (section == null) {
                continue;
            }
            List<Node> nodes = new ArrayList<>();
            Map<String, List<String>> off = new LinkedHashMap<>();
            for (String id : section.getKeys(false)) {
                ConfigurationSection n = section.getConfigurationSection(id);
                if (n == null) {
                    continue;
                }
                String needs = n.getString("needs", "");
                if (!needs.isBlank() && !trees.getRoot().getBoolean(needs, true)) {
                    off.put(id, n.getStringList("requires"));
                    continue;
                }
                Map<String, Double> bonus = new LinkedHashMap<>();
                ConfigurationSection b = n.getConfigurationSection("bonus");
                if (b != null) {
                    for (String key : b.getKeys(false)) {
                        bonus.put(key, b.getDouble(key));
                    }
                }
                nodes.add(new Node(id, Math.max(1, n.getInt("level", 1)), n.getInt("row", 0),
                        n.getString("icon", "minecraft:paper"), List.copyOf(n.getStringList("requires")),
                        List.copyOf(n.getStringList("excludes")), List.copyOf(n.getStringList("attributes")), Map.copyOf(bonus)));
            }
            if (!off.isEmpty()) {
                nodes.replaceAll(node -> without(node, off));
            }
            out.put(classId, new SkillTree(classId, List.copyOf(nodes)));
        }
        return out;
    }
}
