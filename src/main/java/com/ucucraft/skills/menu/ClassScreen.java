package com.ucucraft.skills.menu;

import com.ucucraft.ui.core.Argb;
import com.ucucraft.ui.core.Box;
import com.ucucraft.ui.core.Icon;
import com.ucucraft.ui.core.IconRef;
import com.ucucraft.ui.core.Label;
import com.ucucraft.ui.core.Node;
import com.ucucraft.ui.core.Spacer;
import com.ucucraft.ui.session.Kit;
import com.ucucraft.ui.session.Screen;
import com.ucucraft.ui.session.UiSession;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.text.Component;

import static net.kyori.adventure.text.Component.text;

/**
 * The class menu: your class, level, points and stance, and every class's skill tree. A tree is
 * drawn with class levels as columns (each headed by the era it needs) and branches as rows, so
 * every class has its own shape.
 */
final class ClassScreen extends Screen {

    /** What the screen reads and does. Text comes back plain, already translated. */
    interface Model {
        Me me();
        List<Info> classes();
        String text(String key, Map<String, String> placeholders);
        /** The era a country needs for this class level, plain; null when no era is listed for it. */
        String eraFor(int level);
        /** Learns a node of the viewer's tree; null when it worked, otherwise the refusal's message key. */
        String learn(String node);
        /** Gives back every point; false while the reset cooldown runs. */
        boolean reset();
        void stance(String choice);
        void forget();
    }

    /**
     * The viewer. guard is null without warrior stances; cooldown is seconds until the stance can
     * change. max is the last level; cap is the highest the country's era allows now. learned are
     * the tree nodes taken, points those left; resetWait is minutes until the tree can be reset.
     */
    record Me(String classId, int level, long xp, int next, boolean maxLevel, Boolean guard, long cooldown, int max, int cap,
              Set<String> learned, int points, long resetWait) {
        boolean capped() {
            return !maxLevel && level >= cap;
        }
    }
    record Info(String id, String name, int color, String summary, String find, String earn, List<Skill> skills) {}
    /** A tree node: its class level is its column; requires any one of, excludes all of. */
    record Skill(String id, String name, String desc, int level, int row, String icon, List<String> requires, List<String> excludes) {
        boolean root() {
            return requires.isEmpty();
        }
    }

    private enum State { LEARNED, OPEN, NO_POINTS, LEVEL, PATH, EXCLUDED }

    private static final float PILL_W = 70, PILL_H = 16, HEAD_H = 17, DETAILS_H = 44;

    private final Model model;
    private final Info page;
    private String selected;
    /** Row spacing of the tree being drawn: rows spread to fill the page, 20 to 28 apart. */
    private float rowH = 20;

    ClassScreen(Model model) { this(model, null); }
    private ClassScreen(Model model, Info page) {
        this.model = model;
        this.page = page;
    }

    ClassScreen page(Info info) { return new ClassScreen(model, info); }

    @Override public Component title() { return text(page == null ? t("menu.title") : page.name()); }
    @Override public Component hints() { return text(t(page == null ? "menu.hints" : "menu.tree-hints")); }
    // Redraw every second so the stance cooldown counts down.
    @Override public int refreshTicks() { return page == null ? 20 : 0; }

    @Override public Node<?> render(UiSession ui, float width, float height) {
        return page == null ? overview(ui, width, height) : tree(ui, width, height);
    }

    // --- Overview --------------------------------------------------------------------------

    private Box overview(UiSession ui, float width, float height) {
        Kit kit = ui.kit();
        Me me = model.me();
        Info mine = info(me.classId());
        float left = (width - 6) * .44f;
        var card = kit.card().id("mine").width(left).padding(8).gap(5);
        if (mine == null) {
            card.add(Box.row(Icon.of(IconRef.of("minecraft:paper"), 26),
                    Box.column(kit.muted(t("menu.your-class")), kit.heading(text(t("menu.none-title"))).scale(1.2f)).gap(3).grow(1))
                    .gap(8).cross(Box.Align.CENTER),
                kit.divider(),
                kit.paragraph(t("menu.none-body"), "text").preferredWidth(left - 16));
        } else {
            card.add(Box.row(scroll(mine, 28),
                    Box.column(kit.muted(t("menu.your-class")), kit.heading(text(mine.name())).scale(1.3f).minScale(.8f).color(mine.color()),
                        kit.muted(t("menu.level", "level", me.level(), "max", me.max()))).gap(3).grow(1))
                    .gap(8).cross(Box.Align.CENTER),
                kit.divider(),
                Box.row(kit.muted(t("menu.xp")),
                    kit.text(me.maxLevel() ? t("menu.xp-max") : t("menu.xp-value", "xp", me.xp(), "next", me.next())).right().grow(1))
                    .gap(5).cross(Box.Align.CENTER),
                kit.bar(me.maxLevel() ? 1 : me.xp() / (double) Math.max(1, me.next()), 3));
            card.add(me.points() > 0
                ? kit.text(t("menu.points", "points", me.points())).color(kit.c("accent")).minScale(.7f).id("points")
                : kit.muted(t(me.maxLevel() ? "menu.points-none" : "menu.points-next", "level", me.level() + 1)).minScale(.7f).id("points"));
            if (me.capped()) {
                // The bar can still fill; the level itself waits for the country.
                String era = model.eraFor(me.level() + 1);
                card.add(kit.text(era != null ? t("menu.cap-era", "level", me.level() + 1, "era", era)
                        : t("menu.cap-country", "level", me.level() + 1)).color(kit.c("warning")).minScale(.6f).id("cap"));
            } else {
                card.add(kit.paragraph(t("menu.earn", "how", mine.earn()), "text-dim").maxLines(3).preferredWidth(left - 16).id("earn"));
            }
            card.add(Spacer.of(0).grow(1));
            if (me.guard() != null) card.add(stances(ui, me));
            card.add(kit.primary("open-tree", text(t("menu.tree")), text(t("menu.tree-tip")), () -> ui.push(page(mine))));
        }
        var list = kit.sunken().id("all").grow(1).padding(6).gap(4).add(kit.muted(t("menu.all-classes")));
        var infos = model.classes();
        // Past six classes, one line each, as tall as the page allows.
        float line = infos.size() <= 6 ? 27 : Math.clamp((height - 24) / infos.size() - 2, 14, 22);
        if (infos.size() > 6) list.gap(2);
        for (Info info : infos) list.add(row(ui, info, me, line));
        return Box.row(card, list).id("classes").gap(6).height(height);
    }

    private Box stances(UiSession ui, Me me) {
        Kit kit = ui.kit();
        var row = Box.row(kit.muted(t("menu.stance"))).gap(4).padding(2, 4).cross(Box.Align.CENTER)
            .background(kit.c("surface-sunken"));
        for (String choice : List.of("assault", "guard")) {
            boolean on = me.guard() == choice.equals("guard");
            Component label = text(t("menu." + choice));
            Component tip = text(me.cooldown() > 0 && !on ? t("menu.stance-wait", "seconds", me.cooldown()) : t("menu." + choice + "-tip"));
            Runnable pick = on ? () -> {} : me.cooldown() > 0 ? null : () -> {
                model.stance(choice);
                ui.invalidate();
            };
            row.add((on ? kit.primary("stance-" + choice, label, tip, pick) : kit.button("stance-" + choice, label, tip, pick)).grow(1));
        }
        return row;
    }

    private Box row(UiSession ui, Info info, Me me, float line) {
        Kit kit = ui.kit();
        boolean mine = info.id().equals(me.classId());
        String sub = mine ? t("menu.yours", "level", me.level()) : t("menu.skill-count", "count", info.skills().size());
        boolean tall = line >= 27;
        var name = kit.text(info.name()).color(info.color());
        var row = (tall
                ? Box.row(scroll(info, 18), Box.column(name, kit.muted(sub).minScale(.8f)).gap(2).grow(1))
                : Box.row(scroll(info, line - 4), name.grow(1), kit.muted(sub).minScale(.7f)))
            .id("class-" + info.id()).height(line).padding(0, 5).gap(6).cross(Box.Align.CENTER)
            .background(kit.c("surface")).hover(kit.c("surface-hover")).hoverAccent(kit.c("accent"))
            .tooltip(text(t("menu.open-tip", "class", info.name())))
            .onClick(() -> ui.push(page(info)));
        if (mine) row.border(kit.c("accent"), 1);
        return row;
    }

    // --- Tree page -------------------------------------------------------------------------

    private Box tree(UiSession ui, float width, float height) {
        Kit kit = ui.kit();
        Me me = model.me();
        boolean mine = page.id().equals(me.classId());

        Node<?> tag = mine
            ? kit.chip(text(me.points() > 0 ? t("menu.points", "points", me.points()) : t("menu.yours", "level", me.level())),
                me.points() > 0 ? kit.c("accent") : page.color())
            : kit.muted(t("menu.skill-count", "count", page.skills().size()));
        var head = Box.row(scroll(page, 16).tooltip(text(t("menu.find") + ": " + page.find())),
                kit.heading(text(page.name())).color(page.color()), tag, Spacer.of(0).grow(1))
            .id("head").gap(6).cross(Box.Align.CENTER).height(18);
        if (mine) {
            boolean can = !me.learned().isEmpty() && me.resetWait() == 0;
            Component tip = text(me.learned().isEmpty() ? t("menu.reset-nothing")
                : me.resetWait() > 0 ? t("menu.reset-wait", "minutes", me.resetWait()) : t("menu.reset-tip"));
            head.add(kit.button("reset", text(t("menu.reset")), tip, can ? () -> ui.confirm(text(t("menu.reset-title")),
                text(t("menu.reset-body")), text(t("menu.reset-yes")), true, () -> {
                    ui.toast(text(t(model.reset() ? "menu.reset-done" : "menu.reset-nothing")));
                    selected = null;
                    ui.invalidate();
                }) : null),
                kit.danger("forget", text(t("menu.forget")), text(t("menu.forget-tip")), () -> ui.confirm(
                    text(t("menu.forget-title", "class", page.name())), text(t("menu.forget-body")), text(t("menu.forget-yes")), true,
                    () -> {
                        model.forget();
                        ui.toast(text(t("menu.forgotten")));
                        ui.back();
                    })));
        }

        float canvasW = width - 12;
        int rows = page.skills().stream().mapToInt(Skill::row).max().orElse(0) + 1;
        rowH = Math.clamp((height - 18 - 10 - DETAILS_H - 8 - HEAD_H) / rows, 20, 28);
        float canvasH = HEAD_H + rows * rowH;
        var canvas = kit.sunken().id("tree").padding(4, 6).add(canvas(ui, me, mine, canvasW, canvasH));
        return Box.column(head, canvas, details(ui, me, mine, width)).id("class-page").gap(5).height(height);
    }

    /** Lines first, then the column heads and the skills on top, each placed at its own spot. */
    private Box canvas(UiSession ui, Me me, boolean mine, float w, float h) {
        Kit kit = ui.kit();
        float col = (w - PILL_W) / 4;
        // START on both axes: each wrapper keeps its own size, so its padding is a plain offset.
        var layer = Box.stack().id("canvas").size(w, h).main(Box.Align.START).cross(Box.Align.START);
        // Unlearned links under learned ones, so a taken path reads as one line.
        for (boolean lit : new boolean[] {false, true}) {
            for (Skill skill : page.skills()) {
                for (String parentId : skill.requires()) {
                    Skill parent = skill(parentId);
                    if (parent == null) continue;
                    boolean on = mine && has(me, parent) && has(me, skill);
                    if (on != lit) continue;
                    int color = on ? page.color() : kit.c("text-dim");
                    float x1 = x(parent, col) + PILL_W, y1 = y(parent) + PILL_H / 2;
                    float x2 = x(skill, col), y2 = y(skill) + PILL_H / 2;
                    float mid = x1 + Math.min(6, (x2 - x1) / 2);
                    line(layer, x1, y1 - 1, mid - x1 + 1, 2, color, on);
                    if (y1 != y2) line(layer, mid - 1, Math.min(y1, y2) - 1, 2, Math.abs(y2 - y1) + 2, color, on);
                    line(layer, mid - 1, y2 - 1, x2 - mid + 1 - 0.01f, 2, color, on);
                }
            }
        }
        for (int level = 1; level <= 5; level++) {
            String era = model.eraFor(level);
            boolean reached = mine && level <= me.level();
            boolean blocked = mine && level > me.cap();
            int tone = reached ? kit.c("accent") : blocked ? kit.c("text-dim") : kit.c("text-muted");
            var head = Box.column(kit.muted(t("menu.level-short", "level", level)).color(tone).scale(.7f)).gap(1)
                .width(PILL_W + Math.min(col - PILL_W, 8)).id("col-" + level);
            if (era != null) head.add(kit.muted(era).color(tone).scale(.6f).minScale(.6f));
            layer.add(at((level - 1) * col, 0, head));
        }
        for (Skill skill : page.skills()) {
            layer.add(at(x(skill, col), y(skill), pill(ui, me, mine, skill)));
        }
        return layer;
    }

    private Box pill(UiSession ui, Me me, boolean mine, Skill skill) {
        Kit kit = ui.kit();
        State state = mine ? state(me, skill) : null;
        int fg = state == null || state == State.LEARNED || state == State.OPEN || state == State.NO_POINTS
            ? kit.c("text") : kit.c("text-dim");
        int bg = state == State.LEARNED ? Argb.mix(kit.c("surface"), page.color(), .38) : kit.c("surface");
        var pill = Box.row(Icon.of(IconRef.of(skill.icon()), 11).id("icon"),
                // Long names (mostly Ukrainian) wrap to a second line rather than shrink.
                com.ucucraft.ui.core.Paragraph.of(skill.name()).color(fg).scale(.6f).maxLines(2).preferredWidth(PILL_W - 20)
                    .grow(1).id("name"))
            .id("skill-" + skill.id()).size(PILL_W, PILL_H).padding(0, 3).gap(3).cross(Box.Align.CENTER)
            .background(bg).hover(kit.c("surface-hover")).hoverAccent(kit.c("accent"))
            .tooltip(text(skill.name() + " · " + skill.desc()))
            .onClick(() -> {
                selected = skill.id().equals(selected) ? null : skill.id();
                ui.invalidate();
            });
        if (state == State.LEARNED || state == null && skill.root()) pill.border(page.color(), 1);
        else if (state == State.OPEN) pill.border(kit.c("accent"), 1);
        else if (state == State.EXCLUDED) pill.border(Argb.withAlpha(kit.c("danger"), 0x99), 1);
        if (skill.id().equals(selected)) pill.border(kit.c("accent"), 2);
        return pill;
    }

    /** The strip under the tree: the chosen skill and its Learn button, or the class in short. */
    private Box details(UiSession ui, Me me, boolean mine, float width) {
        Kit kit = ui.kit();
        var strip = kit.card().id("details").grow(1).padding(5, 8).gap(3);
        Skill skill = selected == null ? null : skill(selected);
        if (skill == null) {
            strip.add(kit.paragraph(page.summary(), "text").maxLines(2).preferredWidth(width - 16).id("summary"),
                kit.paragraph(t("menu.earn", "how", page.earn()) + " · " + t("menu.pick-skill"), "text-muted").scale(.8f)
                    .maxLines(1).preferredWidth(width - 16).id("earn"));
            return strip;
        }
        State state = mine ? state(me, skill) : null;
        var words = Box.column(
                Box.row(kit.text(skill.name()).color(page.color()), status(kit, me, skill, state)).gap(6).cross(Box.Align.CENTER),
                kit.paragraph(skill.desc(), "text-muted").maxLines(2).preferredWidth(width - 100).id("desc"))
            .gap(3).grow(1).shrink(true);
        var row = Box.row(words).gap(6).cross(Box.Align.CENTER);
        if (state == State.OPEN) {
            row.add(kit.primary("learn", text(t("menu.learn")), text(t("menu.learn-tip", "skill", skill.name())), () -> {
                String refusal = model.learn(skill.id());
                ui.toast(text(refusal == null ? t("menu.learned", "skill", skill.name()) : t(refusal, "node", skill.name())));
                ui.invalidate();
            }).width(70));
        }
        return strip.add(row);
    }

    private Node<?> status(Kit kit, Me me, Skill skill, State state) {
        if (state == null) {
            String era = model.eraFor(skill.level());
            return kit.muted(era == null ? t("menu.level-short", "level", skill.level())
                : t("menu.column", "level", skill.level(), "era", era)).scale(.8f).minScale(.6f);
        }
        return switch (state) {
            case LEARNED -> kit.chip(text(t("menu.state-learned")), page.color());
            case OPEN -> kit.chip(text(t("menu.state-open")), kit.c("accent"));
            case NO_POINTS -> kit.muted(t("menu.state-no-points")).scale(.8f).minScale(.6f);
            case LEVEL -> {
                String era = model.eraFor(skill.level());
                yield kit.text(era == null ? t("menu.state-level", "level", skill.level())
                    : t("menu.state-level-era", "level", skill.level(), "era", era)).color(kit.c("warning")).scale(.8f).minScale(.55f);
            }
            case PATH -> kit.muted(t("menu.state-path", "skill", parentNames(skill))).scale(.8f).minScale(.55f);
            case EXCLUDED -> kit.text(t("menu.state-excluded", "skill", blockerName(me, skill))).color(kit.c("danger")).scale(.8f).minScale(.55f);
        };
    }

    private State state(Me me, Skill skill) {
        if (has(me, skill)) return State.LEARNED;
        if (blocker(me, skill) != null) return State.EXCLUDED;
        boolean path = skill.requires().stream().map(this::skill).anyMatch(p -> p != null && has(me, p));
        if (!path) return State.PATH;
        if (me.level() < skill.level()) return State.LEVEL;
        return me.points() > 0 ? State.OPEN : State.NO_POINTS;
    }

    private static boolean has(Me me, Skill skill) {
        return skill.root() || me.learned().contains(skill.id());
    }

    private Skill blocker(Me me, Skill skill) {
        for (Skill other : page.skills()) {
            if (has(me, other) && !other.root() && (skill.excludes().contains(other.id()) || other.excludes().contains(skill.id()))) {
                return other;
            }
        }
        return null;
    }

    private String blockerName(Me me, Skill skill) {
        Skill b = blocker(me, skill);
        return b == null ? "" : b.name();
    }

    private String parentNames(Skill skill) {
        var names = new ArrayList<String>();
        for (String id : skill.requires()) {
            Skill p = skill(id);
            if (p != null) names.add(p.name());
        }
        return String.join(" / ", names);
    }

    private Skill skill(String id) {
        return page.skills().stream().filter(s -> s.id().equals(id)).findFirst().orElse(null);
    }

    private static float x(Skill skill, float col) {
        return (Math.clamp(skill.level(), 1, 5) - 1) * col;
    }

    private float y(Skill skill) {
        return HEAD_H + skill.row() * rowH + (rowH - PILL_H) / 2 - 2;
    }

    /** Places a node at (x, y) inside a stack: a transparent wrapper whose padding is the offset. */
    private static Box at(float x, float y, Node<?> node) {
        return Box.row(node).padding(y, 0, 0, x);
    }

    /** A lit (learned) line is drawn one layer up, so it covers a grey one where they cross. */
    private static void line(Box layer, float x, float y, float w, float h, int color, boolean lit) {
        var bar = Box.row().size(Math.max(1, w), Math.max(1, h)).background(color);
        layer.add(at(x, y, lit ? bar.layerBoost(1) : bar));
    }

    // --- Helpers ---------------------------------------------------------------------------

    private static Icon scroll(Info info, float size) {
        return Icon.of(IconRef.of("model:ucucraft:class_scroll_" + info.id()), size);
    }

    private Info info(String id) {
        if (id == null) return null;
        return model.classes().stream().filter(i -> i.id().equals(id)).findFirst().orElse(null);
    }

    private String t(String key, Object... pairs) {
        var placeholders = new java.util.HashMap<String, String>();
        for (int i = 0; i + 1 < pairs.length; i += 2) placeholders.put(pairs[i].toString(), String.valueOf(pairs[i + 1]));
        return model.text(key, placeholders);
    }
}
