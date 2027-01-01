package com.ucucraft.skills.menu;

import com.ucucraft.ui.core.Argb;
import com.ucucraft.ui.core.Box;
import com.ucucraft.ui.core.Icon;
import com.ucucraft.ui.core.IconRef;
import com.ucucraft.ui.core.Node;
import com.ucucraft.ui.core.Paragraph;
import com.ucucraft.ui.core.Spacer;
import com.ucucraft.ui.session.Kit;
import com.ucucraft.ui.session.Screen;
import com.ucucraft.ui.session.UiSession;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;

import static net.kyori.adventure.text.Component.text;

/**
 * The forge window: every modifier the gear in hand can get, what each star of it gives and what it
 * takes. The smith picks one and hammers at it, trusts to luck, or mends the wear.
 */
final class ForgeScreen extends Screen {

    /** What the screen reads and does. Text comes back plain, already translated. */
    interface Model {
        Job job();
        String text(String key, Map<String, String> placeholders);
        /** Starts the hammering; null is luck. The window is closed already. */
        void forge(String id);
        /** Starts the hammering that mends the gear. The window is closed already. */
        void repair();
    }

    /** The gear on the anvil. current is its modifier's id or null, stars how many of it. */
    record Job(String gear, String icon, int used, int max, int level, String current, int stars, List<Option> options, Repair repair) {}

    /** Mending: percent of the gear worn off, the material it takes and the player has, and the percent of the wear any hammering mends. Null where it can't be mended. */
    record Repair(String material, int worn, int needs, int has, int least) {}

    /** A modifier: what it is for, the smith level that can pick it, and its stars from the first. */
    record Option(String id, String name, int level, List<Star> stars) {}

    /** One star's name and effects. score is the hammering it takes now, or -1 until the smith reaches level. */
    record Star(String name, String effects, int score, int level) {}

    private static final int GOLD = 0xFFF2B84B;
    private static final float GAP = 3;

    private final Model model;
    private String selected;
    private boolean luck, mending;

    ForgeScreen(Model model) {
        this.model = model;
        Job job = model.job();
        this.selected = job.current();
        this.mending = job.repair() != null && job.used() >= job.max();
    }

    @Override public Component title() { return text(t("forge.title")); }
    @Override public Component hints() { return text(t("forge.hints")); }

    @Override public Node<?> render(UiSession ui, float width, float height) {
        Kit kit = ui.kit();
        Job job = model.job();
        int left = Math.max(0, job.max() - job.used());
        var head = Box.row(Icon.of(IconRef.of(job.icon()), 16), kit.heading(text(job.gear())).minScale(.6f), Spacer.of(0).grow(1),
                kit.chip(text(t("forge.left", "left", left, "max", job.max())), left > 1 ? kit.c("accent") : kit.c("warning")))
            .id("head").gap(6).cross(Box.Align.CENTER).height(18);
        float bodyH = height - 18 - 5, listW = (width - 6) * .5f;
        return Box.column(head, Box.row(list(ui, job, listW, bodyH), details(ui, job, width - 6 - listW)).gap(6).height(bodyH))
            .id("forge").gap(5).height(height);
    }

    private Box list(UiSession ui, Job job, float width, float height) {
        int count = job.options().size() + 1, rows = Math.ceilDiv(count, 2);
        int lines = rows + (job.repair() == null ? 0 : 1);
        float cellW = (width - 8 - GAP) / 2, cellH = Math.min(22, (height - 8 - GAP * (lines - 1)) / lines);
        var column = ui.kit().sunken().id("options").width(width).padding(4).gap(GAP);
        if (job.repair() != null) column.add(repairCell(ui, job.repair(), width - 8, cellH));
        for (int r = 0; r < rows; r++) {
            var row = Box.row().gap(GAP);
            for (int i = r * 2; i < Math.min(count, r * 2 + 2); i++) {
                row.add(i < job.options().size() ? cell(ui, job, job.options().get(i), cellW, cellH) : luckCell(ui, cellW, cellH));
            }
            column.add(row);
        }
        return column;
    }

    private Box cell(UiSession ui, Job job, Option option, float w, float h) {
        Kit kit = ui.kit();
        boolean open = job.level() >= option.level(), has = option.id().equals(job.current());
        var cell = tile(ui, "option-" + option.id(), option.name(), open ? kit.c("text") : kit.c("text-dim"), w, h, has || !open ? 26 : 9,
            option.id().equals(selected) && !luck && !mending, () -> {
                luck = mending = false;
                selected = option.id();
            });
        if (has) cell.background(Argb.mix(kit.c("surface"), GOLD, .25)).add(kit.text("★".repeat(job.stars())).color(GOLD).scale(.6f));
        else if (!open) cell.add(kit.text(t("forge.level-short", "level", option.level())).color(kit.c("warning")).scale(.6f));
        return cell;
    }

    private Box luckCell(UiSession ui, float w, float h) {
        return tile(ui, "option-luck", t("forge.luck"), ui.kit().c("accent"), w, h, 9, luck && !mending, () -> {
            luck = true;
            mending = false;
        });
    }

    private Box repairCell(UiSession ui, Repair repair, float w, float h) {
        Kit kit = ui.kit();
        String worn = repair.worn() == 0 ? t("forge.repair-whole") : t("forge.repair-worn", "worn", repair.worn());
        return tile(ui, "option-repair", t("forge.repair"), kit.c("accent"), w, h, 70, mending, () -> mending = true)
            .add(kit.text(worn).color(repair.worn() == 0 ? kit.c("text-dim") : kit.c("text-muted")).scale(.6f));
    }

    private static Box tile(UiSession ui, String id, String name, int color, float w, float h, float taken, boolean on, Runnable pick) {
        Kit kit = ui.kit();
        var tile = Box.row(Paragraph.of(name).color(color).scale(.65f).maxLines(2).preferredWidth(w - taken).grow(1))
            .id(id).size(w, h).padding(0, 4).gap(2).cross(Box.Align.CENTER)
            .background(kit.c("surface")).hover(kit.c("surface-hover")).hoverAccent(kit.c("accent"))
            .onClick(() -> {
                pick.run();
                ui.invalidate();
            });
        if (on) tile.border(kit.c("accent"), 1);
        return tile;
    }

    private Box details(UiSession ui, Job job, float width) {
        Kit kit = ui.kit();
        float inner = width - 14;
        var card = kit.card().id("details").width(width).padding(6, 7).gap(4);
        if (mending) return repairDetails(ui, job.repair(), card, inner);
        Option option = luck ? null : job.options().stream().filter(o -> o.id().equals(selected)).findFirst().orElse(null);
        if (option == null) {
            card.add(kit.text(t(luck ? "forge.luck" : "forge.pick")).color(kit.c("accent")),
                kit.paragraph(t(luck ? "forge.luck-body" : "forge.how"), "text").scale(.8f).preferredWidth(inner).maxLines(9));
        } else {
            card.add(kit.text(option.name()).color(kit.c("accent")).minScale(.6f));
            for (int i = 0; i < option.stars().size(); i++) {
                Star star = option.stars().get(i);
                boolean within = star.score() >= 0, has = option.id().equals(job.current()) && job.stars() == i + 1;
                String needs = has ? t("forge.has") : !within ? t("forge.needs-level", "level", star.level())
                    : star.score() == 0 ? t("forge.always") : t("forge.needs-score", "score", star.score());
                card.add(Box.column(
                        Box.row(kit.text("★".repeat(i + 1)).color(within ? GOLD : kit.c("text-dim")).scale(.65f),
                            kit.text(star.name()).color(within ? kit.c("text") : kit.c("text-dim")).scale(.75f).minScale(.5f).grow(1),
                            kit.text(needs).color(has ? GOLD : within ? kit.c("text-muted") : kit.c("warning")).scale(.65f))
                            .gap(4).cross(Box.Align.CENTER),
                        kit.paragraph(star.effects(), within ? "text-muted" : "text-dim").scale(.65f).preferredWidth(inner).maxLines(2))
                    .gap(1.5f));
            }
        }
        card.add(Spacer.of(0).grow(1));
        if (option != null || luck) {
            boolean left = job.used() < job.max(), open = left && (luck || job.level() >= option.level());
            if (left && !open) card.add(kit.text(t("forge.locked", "level", option.level())).color(kit.c("warning")).scale(.7f).minScale(.5f));
            String id = luck ? null : option.id();
            card.add(kit.primary("forge-go", text(t(left ? "forge.go" : "forge.spent")), text(t("forge.go-tip")), !open ? null : () -> {
                ui.close();
                model.forge(id);
            }));
        }
        return card;
    }

    private Box repairDetails(UiSession ui, Repair repair, Box card, float inner) {
        Kit kit = ui.kit();
        boolean worn = repair.worn() > 0, enough = repair.has() >= repair.needs();
        card.add(kit.text(t("forge.repair")).color(kit.c("accent")),
            kit.paragraph(t("forge.repair-body", "least", repair.least()), "text").scale(.8f).preferredWidth(inner).maxLines(8));
        if (worn) card.add(kit.paragraph(t("forge.repair-cost", "needs", repair.needs(), "material", repair.material(), "has", repair.has()),
            enough ? "text-muted" : "warning").scale(.8f).preferredWidth(inner).maxLines(3));
        else card.add(kit.text(t("forge.repair-whole")).color(kit.c("text-muted")).scale(.8f));
        return card.add(Spacer.of(0).grow(1)).add(kit.primary("forge-go", text(t("forge.repair-go")), text(t("forge.repair-tip")),
            !worn || !enough ? null : () -> {
                ui.close();
                model.repair();
            }));
    }

    private String t(String key, Object... pairs) {
        var placeholders = new HashMap<String, String>();
        for (int i = 0; i + 1 < pairs.length; i += 2) placeholders.put(pairs[i].toString(), String.valueOf(pairs[i + 1]));
        return model.text(key, placeholders);
    }
}
