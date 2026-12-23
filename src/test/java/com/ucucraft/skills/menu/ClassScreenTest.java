package com.ucucraft.skills.menu;

import static org.junit.jupiter.api.Assertions.*;

import com.ucucraft.ui.core.DrawOp;
import com.ucucraft.ui.core.FontMetrics;
import com.ucucraft.ui.core.Node;
import com.ucucraft.ui.core.Patch;
import com.ucucraft.ui.lint.VisualLint;
import com.ucucraft.ui.preview.Rasterizer;
import com.ucucraft.ui.session.Host;
import com.ucucraft.ui.session.Interrupt;
import com.ucucraft.ui.session.UiConfig;
import com.ucucraft.ui.session.UiSession;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Draws the class menu from the shipped language files, clicks through it and checks nothing overflows. */
class ClassScreenTest {
    private static final UiConfig CONFIG = UiConfig.defaults();

    private static ClassScreen.Me warrior(int level, int cap, Set<String> learned, int points, Boolean guard, long cooldown) {
        return new ClassScreen.Me("warrior", level, 40, 246, level >= 5, guard, cooldown, 5, cap, learned, points, 0);
    }

    @Test void overviewTreeLearnStanceAndForget() throws IOException {
        for (String locale : List.of("en", "uk")) {
            var model = new FakeModel(locale, warrior(3, 3, Set.of("battle-stance"), 1, false, 0));
            var ui = open(model);
            preview(ui, locale + "-warrior");
            assertTrue(shows(ui, "Age of Gunpowder"), "the era the next level waits for");
            click(ui, "stance-guard");
            assertEquals(List.of("guard"), model.stances);
            model.me = warrior(3, 3, Set.of("battle-stance"), 1, true, 8);
            settle(ui);
            preview(ui, locale + "-warrior-guard");

            click(ui, "open-tree");
            assertEquals(2, ui.depth());
            preview(ui, locale + "-warrior-tree");
            click(ui, "skill-bulwark");
            preview(ui, locale + "-warrior-tree-bulwark");
            click(ui, "learn");
            assertEquals(List.of("bulwark"), model.learned);
            settle(ui);
            preview(ui, locale + "-warrior-tree-learned");
            // Warlord is ruled out now, and its level is past the era cap anyway.
            click(ui, "skill-warlord");
            preview(ui, locale + "-warrior-tree-warlord");
            click(ui, "forget");
            assertTrue(ui.hasModal());
            preview(ui, locale + "-forget");
        }
    }

    @Test void noClassAndEveryTreeFit() throws IOException {
        for (String locale : List.of("en", "uk")) {
            var model = new FakeModel(locale, new ClassScreen.Me(null, 1, 0, 0, false, null, 0, 5, 5, Set.of(), 0, 0));
            var ui = open(model);
            preview(ui, locale + "-none");
            for (var info : model.classes()) {
                click(ui, "class-" + info.id());
                assertNotNull(ui.frame().hitById("skill-" + info.skills().getFirst().id()), info.id());
                preview(ui, locale + "-tree-" + info.id());
                click(ui, "skill-" + info.skills().getLast().id());
                preview(ui, locale + "-tree-" + info.id() + "-picked");
                ui.back();
                settle(ui);
            }
            // A Hunter four levels in, all points spent down the long tracker line.
            model.me = new ClassScreen.Me("hunter", 5, 0, 0, true, null, 0, 5, 5,
                Set.of("mark-prey", "fleet-foot", "predators-rush", "hawk-eye"), 0, 600);
            settle(ui);
            preview(ui, locale + "-hunter-max");
            click(ui, "open-tree");
            preview(ui, locale + "-hunter-tree");
            ui.back();
            settle(ui);
            // Without a country: the next level asks them to join one.
            model.eras = false;
            model.me = new ClassScreen.Me("thief", 1, 200, 200, false, null, 0, 5, 1, Set.of(), 0, 0);
            settle(ui);
            assertTrue(shows(ui, model.text("menu.cap-country", Map.of("level", "2"))));
            preview(ui, locale + "-thief-countryless");
        }
    }

    private static void click(UiSession ui, String id) {
        var hit = ui.frame().hitById(id);
        assertNotNull(hit, id);
        ui.pointer(hit.bounds().cx(), hit.bounds().cy());
        settle(ui);
        ui.click(Node.Click.PRIMARY);
        settle(ui);
    }

    private static UiSession open(FakeModel model) {
        var ui = new UiSession(CONFIG, new TestHost(), UiSession.Texts.english());
        assertTrue(ui.open(new ClassScreen(model)));
        ui.anchored();
        return ui;
    }

    private static boolean shows(UiSession ui, String label) {
        return ui.frame().ops().stream().anyMatch(op -> op instanceof DrawOp.TextOp line
            && FontMetrics.plain(line.text()).contains(label));
    }

    private static void settle(UiSession ui) {
        for (int i = 0; i <= CONFIG.clickCooldown(); i++) ui.tick();
        ui.render();
    }

    private static void preview(UiSession ui, String name) throws IOException {
        Path dir = Files.createDirectories(Path.of(System.getProperty("ui.previewDir", "build/ui-previews")));
        ImageIO.write(Rasterizer.panel(ui.frame(), 3, Rasterizer.Mode.TEXT, false), "png", dir.resolve(name + ".png").toFile());
        var errors = VisualLint.errors(VisualLint.check(ui.frame(), VisualLint.Rules.defaults(CONFIG.entityBudget())));
        assertTrue(errors.isEmpty(), name + ": " + errors);
        assertFalse(ui.frame().ops().stream().anyMatch(op -> op instanceof DrawOp.TextOp line
            && FontMetrics.plain(line.text()).endsWith("…")), name + ": cut text");
    }

    /** The shipped language file and config, without a server. */
    private static final class FakeModel implements ClassScreen.Model {
        final YamlConfiguration lang;
        final List<String> stances = new ArrayList<>();
        final List<String> learned = new ArrayList<>();
        ClassScreen.Me me;
        boolean eras = true;

        FakeModel(String locale, ClassScreen.Me me) {
            this.lang = YamlConfiguration.loadConfiguration(new File("src/main/resources/lang/" + locale + ".yml"));
            this.me = me;
        }

        @Override public ClassScreen.Me me() { return me; }

        @Override public List<ClassScreen.Info> classes() {
            var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
            var out = new ArrayList<ClassScreen.Info>();
            for (String id : config.getStringList("menu.order")) {
                ConfigurationSection tree = config.getConfigurationSection("trees." + id);
                assertNotNull(tree, id);
                var skills = new ArrayList<ClassScreen.Skill>();
                for (String node : tree.getKeys(false)) {
                    var n = tree.getConfigurationSection(node);
                    String base = "tree." + id + "." + node;
                    assertNotNull(lang.getString(base + ".name"), base);
                    assertNotNull(lang.getString(base + ".desc"), base);
                    skills.add(new ClassScreen.Skill(node, strip(lang.getString(base + ".name")), strip(lang.getString(base + ".desc")),
                        n.getInt("level"), n.getInt("row"), n.getString("icon"), n.getStringList("requires"), n.getStringList("excludes")));
                }
                int colour = 0xFF000000 | Integer.parseInt(config.getString("menu.colours." + id).substring(1), 16);
                out.add(new ClassScreen.Info(id, strip(lang.getString("class-names." + id)), colour,
                    lang.getString("menu.classes." + id + ".summary"), lang.getString("menu.classes." + id + ".find"),
                    lang.getString("menu.classes." + id + ".earn"), skills));
            }
            return out;
        }

        @Override public String learn(String node) {
            learned.add(node);
            var set = new java.util.HashSet<>(me.learned());
            set.add(node);
            me = new ClassScreen.Me(me.classId(), me.level(), me.xp(), me.next(), me.maxLevel(), me.guard(), me.cooldown(), me.max(),
                me.cap(), set, me.points() - 1, me.resetWait());
            return null;
        }

        @Override public boolean reset() { return true; }

        @Override public String text(String key, Map<String, String> placeholders) {
            String value = lang.getString(key);
            assertNotNull(value, key);
            for (var e : placeholders.entrySet()) value = value.replace("<" + e.getKey() + ">", e.getValue());
            return strip(value);
        }

        /** The longest era names Countries ships, so the pages are drawn at their widest. */
        @Override public String eraFor(int level) {
            return !eras ? null : switch (level) {
                case 2 -> "Copper Age";
                case 3 -> "Age of Mechanisms";
                case 4 -> "Age of Gunpowder";
                case 5 -> "Diamond Age";
                default -> null;
            };
        }

        @Override public void stance(String choice) { stances.add(choice); }
        @Override public void forget() { me = new ClassScreen.Me(null, 1, 0, 0, false, null, 0, 5, 5, Set.of(), 0, 0); }

        private static String strip(String mini) { return mini.replaceAll("<[^>]+>", ""); }
    }

    private static final class TestHost implements Host {
        private int live;
        public boolean lock() { return true; }
        public void unlock() {}
        public void apply(Patch patch) { live += patch.added().size() - patch.removed().size(); }
        public void clear() { live = 0; }
        public int live() { return live; }
        public void remask() {}
        public void prompt(Prompt prompt, Consumer<String> submit, Runnable cancel) { fail("Unexpected prompt"); }
        public void sound(String name) {}
        public void closed(Interrupt reason) { assertEquals(0, live); }
    }
}
