package com.ucucraft.skills.classes;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** The shipped trees load, have one root each and follow the learning rules. */
class SkillTreeTest {

    /** The trees with stealing on, which shows every skill. */
    private static Map<String, SkillTree> shipped() {
        return shipped(true);
    }

    private static Map<String, SkillTree> shipped(boolean stealing) {
        var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        config.set("thief.lockpick.enabled", stealing);
        config.set("thief.pickpocket.enabled", stealing);
        return SkillTree.load(config.getConfigurationSection("trees"));
    }

    @Test void everyClassHasOneRootAndSoundLinks() {
        var trees = shipped();
        assertEquals(Set.of("warrior", "hunter", "thief", "blacksmith", "runesmith",
                "fisher", "traveller", "cook", "harpooner"), trees.keySet());
        for (SkillTree tree : trees.values()) {
            assertEquals(1, tree.nodes().stream().filter(SkillTree.Node::root).count(), tree.classId());
            assertTrue(tree.nodes().size() - 1 > 4, tree.classId() + " must offer more nodes than points");
            Set<String> cells = new HashSet<>();
            for (SkillTree.Node node : tree.nodes()) {
                assertTrue(cells.add(node.level() + ":" + node.row()), tree.classId() + " overlaps at " + node.id());
                for (String parent : node.requires()) {
                    SkillTree.Node p = tree.node(parent);
                    assertNotNull(p, node.id() + " requires " + parent);
                    assertTrue(p.level() < node.level(), node.id() + " must sit right of " + parent);
                }
                for (String other : node.excludes()) {
                    assertTrue(tree.node(other).excludes().contains(node.id()), node.id() + " and " + other + " exclude both ways");
                }
            }
        }
    }

    @Test void skillsOfSwitchedOffFeaturesLeaveTheTree() {
        SkillTree thief = shipped(false).get("thief");
        assertEquals(List.of("shadow", "backstab", "light-feet", "smoke-screen", "ghost"),
                thief.nodes().stream().map(SkillTree.Node::id).toList());
        Set<String> learned = Set.of("quiet-picks", "pickpocket", "deep-pockets");
        assertEquals(4, thief.points(5, learned), "points spent on them are free again");
        assertNull(thief.blocker(thief.node("ghost"), learned));

        var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
        config.set("thief.lockpick.enabled", false);
        config.set("thief.pickpocket.enabled", true);
        SkillTree half = SkillTree.load(config.getConfigurationSection("trees")).get("thief");
        assertEquals(List.of("shadow"), half.node("pickpocket").requires(), "the line passes over the skill in between");
    }

    @Test void pointsPathLevelAndExclusion() {
        SkillTree warrior = shipped().get("warrior");
        Set<String> learned = new HashSet<>();
        assertEquals(SkillTree.Refusal.LEVEL, warrior.refusal("battle-stance", 1, learned));
        assertEquals(SkillTree.Refusal.NO_POINTS, warrior.refusal("thick-skin", 2, Set.of("battle-stance")));
        assertEquals(SkillTree.Refusal.PATH, warrior.refusal("bulwark", 3, learned));
        assertNull(warrior.refusal("battle-stance", 2, learned));
        learned.add("battle-stance");
        assertEquals(0, warrior.points(2, learned));
        assertEquals(SkillTree.Refusal.LEVEL, warrior.refusal("bulwark", 2, learned));
        assertNull(warrior.refusal("bulwark", 3, learned));
        learned.add("bulwark");
        assertEquals(SkillTree.Refusal.EXCLUDED, warrior.refusal("warlord", 5, learned));
        assertEquals(SkillTree.Refusal.TAKEN, warrior.refusal("strike", 5, learned));
        assertEquals(SkillTree.Refusal.UNKNOWN, warrior.refusal("nope", 5, learned));
        assertEquals(1, warrior.points(4, learned));
    }

    @Test void hunterCapstoneTakesEveryPoint() {
        SkillTree hunter = shipped().get("hunter");
        Set<String> learned = new HashSet<>(List.of("mark-prey", "fleet-foot", "predators-rush"));
        assertNull(hunter.refusal("hawk-eye", 5, learned));
        learned.add("hawk-eye");
        assertEquals(0, hunter.points(5, learned));
    }
}
