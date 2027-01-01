package com.ucucraft.skills.menu;

import static org.junit.jupiter.api.Assertions.*;

import com.ucucraft.skills.smithing.ForgeRules;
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
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Draws the forge window for every kind of gear from the shipped files, and clicks through it. */
class ForgeScreenTest {
    private static final UiConfig CONFIG = UiConfig.defaults();

    @Test void everyModifierOfEveryGearFits() throws IOException {
        for (String locale : List.of("en", "uk")) {
            for (String gear : List.of("weapon", "spear", "tool", "armor")) {
                var model = new FakeModel(locale, gear, 3, null, 0);
                var ui = open(model);
                preview(ui, locale + "-forge-" + gear);
                for (var option : model.job.options()) {
                    click(ui, "option-" + option.id());
                    preview(ui, locale + "-forge-" + gear + "-" + option.id());
                }
                click(ui, "option-luck");
                preview(ui, locale + "-forge-" + gear + "-luck");
            }
        }
    }

    @Test void pickLuckAndLevels() throws IOException {
        var model = new FakeModel("en", "tool", 2, "swift-digging", 2);
        var ui = open(model);
        preview(ui, "en-forge-again");
        click(ui, "option-far-reach");
        var go = ui.frame().hitById("forge-go");
        if (go != null) {
            ui.pointer(go.bounds().cx(), go.bounds().cy());
            settle(ui);
            ui.click(Node.Click.PRIMARY);
            settle(ui);
        }
        assertTrue(ui.isOpen() && model.forged.isEmpty(), "a rare modifier waits for level 3");
        click(ui, "option-precise");
        click(ui, "forge-go");
        assertEquals(List.of("precise"), model.forged);
        assertFalse(ui.isOpen());

        model = new FakeModel("en", "armor", 1, null, 0);
        ui = open(model);
        click(ui, "option-luck");
        click(ui, "forge-go");
        assertEquals(Arrays.asList((String) null), model.forged);
    }

    @Test void wornGearIsMended() throws IOException {
        for (String locale : List.of("en", "uk")) {
            var ui = open(new FakeModel(locale, "armor", 4, null, 0));
            click(ui, "option-repair");
            preview(ui, locale + "-forge-repair-short");
            press(ui);
            assertTrue(ui.isOpen(), "one ingot of two is not enough");

            var model = new FakeModel(locale, "tool", 4, "precise", 3).with(7, new ForgeScreen.Repair("Diamond", 100, 2, 64, 40));
            ui = open(model);
            preview(ui, locale + "-forge-repair-spent");
            click(ui, "option-precise");
            preview(ui, locale + "-forge-spent");
            press(ui);
            assertTrue(ui.isOpen() && model.forged.isEmpty(), "no forges left");
            click(ui, "option-repair");
            click(ui, "forge-go");
            assertFalse(ui.isOpen());
            assertEquals(1, model.repaired);

            ui = open(new FakeModel(locale, "weapon", 4, null, 0).with(0, new ForgeScreen.Repair("Diamond", 0, 0, 3, 40)));
            click(ui, "option-repair");
            preview(ui, locale + "-forge-repair-whole");
            press(ui);
            assertTrue(ui.isOpen(), "nothing to mend");
        }
    }

    /** Clicks the button even where it is greyed out. */
    private static void press(UiSession ui) {
        var go = ui.frame().hitById("forge-go");
        if (go == null) return;
        ui.pointer(go.bounds().cx(), go.bounds().cy());
        settle(ui);
        ui.click(Node.Click.PRIMARY);
        settle(ui);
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
        assertTrue(ui.open(new ForgeScreen(model)));
        ui.anchored();
        return ui;
    }

    private static void settle(UiSession ui) {
        for (int i = 0; i <= CONFIG.clickCooldown(); i++) ui.tick();
        if (ui.isOpen()) ui.render();
    }

    private static void preview(UiSession ui, String name) throws IOException {
        Path dir = Files.createDirectories(Path.of(System.getProperty("ui.previewDir", "build/ui-previews")));
        ImageIO.write(Rasterizer.panel(ui.frame(), 3, Rasterizer.Mode.TEXT, false), "png", dir.resolve(name + ".png").toFile());
        var errors = VisualLint.errors(VisualLint.check(ui.frame(), VisualLint.Rules.defaults(CONFIG.entityBudget())));
        assertTrue(errors.isEmpty(), name + ": " + errors);
        assertFalse(ui.frame().ops().stream().anyMatch(op -> op instanceof DrawOp.TextOp line
            && FontMetrics.plain(line.text()).endsWith("…")), name + ": cut text");
    }

    /** The shipped modifiers and words, without a server (whose registries attributes need). */
    private static final class FakeModel implements ForgeScreen.Model {
        final YamlConfiguration lang;
        final List<String> forged = new ArrayList<>();
        ForgeScreen.Job job;
        int repaired;

        FakeModel(String locale, String gear, int level, String current, int stars) {
            lang = YamlConfiguration.loadConfiguration(new File("src/main/resources/lang/" + locale + ".yml"));
            var config = YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));
            var options = new ArrayList<ForgeScreen.Option>();
            for (File file : new File("src/main/resources/modifiers/positive").listFiles()) {
                var yaml = YamlConfiguration.loadConfiguration(file);
                if (!yaml.getStringList("categories").contains(gear)) continue;
                var list = new ArrayList<ForgeScreen.Star>();
                for (int star = 1; star <= 4; star++) {
                    int score = score(config, star, level), needs = 1;
                    while (score(config, star, needs) < 0) needs++;
                    var parts = new ArrayList<String>();
                    for (String kind : List.of("attributes", "spear", "work")) {
                        var values = yaml.getConfigurationSection("tiers." + star + "." + kind);
                        if (values != null) for (String id : values.getKeys(false)) {
                            parts.add(text("forge.stat." + (kind.equals("spear") ? "spear-" + id : id), Map.of("value", "+00.5%")));
                        }
                    }
                    list.add(new ForgeScreen.Star(yaml.getString("tiers." + star + ".name").replaceAll("<[^>]+>", ""),
                        String.join(" · ", parts), score, needs));
                }
                String id = file.getName().replace(".yml", "");
                options.add(new ForgeScreen.Option(id, lang.getString("forge.for." + id),
                    config.getInt("smithing.choice.levels." + yaml.getString("rarity")), list));
            }
            options.sort(Comparator.comparingInt(ForgeScreen.Option::level));
            job = new ForgeScreen.Job("Relentless Diamond Chestplate", "minecraft:diamond_chestplate", 2, 7, level, current, stars, options, new ForgeScreen.Repair("Netherite Ingot", 74, 2, 1, 40));
        }

        private static int score(YamlConfiguration config, int star, int level) {
            return ForgeRules.scoreFor(star, config.getIntegerList("smithing.game.stars"),
                config.getInt("smithing.levels." + level + ".max-tier"), config.getInt("smithing.game.masterpiece"));
        }

        @Override public ForgeScreen.Job job() { return job; }
        @Override public void forge(String id) { forged.add(id); }
        @Override public void repair() { repaired++; }

        FakeModel with(int used, ForgeScreen.Repair repair) {
            job = new ForgeScreen.Job(job.gear(), job.icon(), used, job.max(), job.level(), job.current(), job.stars(), job.options(), repair);
            return this;
        }

        @Override public String text(String key, Map<String, String> placeholders) {
            String value = lang.getString(key);
            assertNotNull(value, key);
            for (var e : placeholders.entrySet()) value = value.replace("<" + e.getKey() + ">", e.getValue());
            return value.replaceAll("<[^>]+>", "");
        }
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
