package com.ucucraft.skills.menu;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.SkillClass;
import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.PlayerProfile;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.ui.paper.MenuHost;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

/** Opens the class menu on the Countries screen host. Absent Countries, /skills class stays a chat line. */
public final class ClassMenu {

    private final MenuHost host;
    private final ClassManager classes;
    private final SkillClassRegistry registry;
    private final LangManager lang;
    private final ConfigManager config;

    private ClassMenu(MenuHost host, ClassManager classes, SkillClassRegistry registry, LangManager lang, ConfigManager config) {
        this.host = host;
        this.classes = classes;
        this.registry = registry;
        this.lang = lang;
        this.config = config;
    }

    /** Null when Countries, which owns the menu pack and seat, is not installed. */
    public static ClassMenu connect(SkillsPlugin plugin, ClassManager classes, SkillClassRegistry registry,
                                    LangManager lang, ConfigManager config) {
        if (plugin.getServer().getPluginManager().getPlugin("Countries") == null) return null;
        try {
            MenuHost host = plugin.getServer().getServicesManager().load(MenuHost.class);
            if (host == null) return null;
            ClassMenu menu = new ClassMenu(host, classes, registry, lang, config);
            menu.addTile(plugin);
            return menu;
        } catch (NoClassDefFoundError e) {
            return null;
        }
    }

    /** A Classes tile on the Countries main screen; Countries drops it when Skills disables. */
    private void addTile(SkillsPlugin plugin) {
        try {
            host.addTile(new com.ucucraft.ui.paper.MenuTile(plugin, "classes", "minecraft:paper",
                player -> plain("menu.tile"),
                player -> {
                    PlayerProfile p = classes.profile(player);
                    SkillClass skillClass = p.hasClass() ? registry.get(p.classId()) : null;
                    return skillClass == null ? plain("menu.tile-none") : PlainTextComponentSerializer.plainText().serialize(
                        lang.component("menu.tile-class", Map.of("class", plain(skillClass.displayNameKey()),
                            "level", String.valueOf(p.level()))));
                },
                player -> plain("menu.tile-tip"),
                player -> new ClassScreen(model(player))));
        } catch (NoSuchMethodError | NoClassDefFoundError olderCountries) {
            // A Countries build without hall tiles: /skills class still opens the menu.
        }
    }

    /** False when the player cannot sit down for a menu right now, so the caller can answer in chat. */
    public boolean open(Player player) {
        if (!host.canOpen(player)) return false;
        host.openMenu(player, new ClassScreen(model(player)));
        return true;
    }

    public void closeAll(Iterable<? extends Player> players) {
        try {
            host.removeTile("classes");
        } catch (NoSuchMethodError olderCountries) {
            // Nothing was added.
        }
        for (Player player : players) {
            var session = host.currentMenu(player);
            if (session != null && session.top() instanceof ClassScreen) session.close();
        }
    }

    private ClassScreen.Model model(Player player) {
        return new ClassScreen.Model() {
            @Override public ClassScreen.Me me() {
                PlayerProfile p = classes.profile(player);
                SkillClass skillClass = p.hasClass() ? registry.get(p.classId()) : null;
                int max = config.maxLevel();
                if (skillClass == null) return new ClassScreen.Me(null, 1, 0, 0, false, null, 0, max, max, java.util.Set.of(), 0, 0);
                boolean stances = p.hasWarriorStances() && config.raw().getBoolean("warrior.enabled", true);
                long wait = Math.max(0, Math.ceilDiv(p.nextStanceSwitch() - System.currentTimeMillis(), 1000));
                return new ClassScreen.Me(skillClass.id(), p.level(), (long) p.xp(), skillClass.xpForLevel(p.level()),
                    p.level() >= max, stances ? p.inGuardStance() : null, wait, max, classes.levelCap(player),
                    java.util.Set.copyOf(p.learned()), classes.points(player), Math.ceilDiv(classes.resetWait(player), 60_000));
            }

            @Override public List<ClassScreen.Info> classes() { return infos(); }

            @Override public String text(String key, Map<String, String> placeholders) {
                return PlainTextComponentSerializer.plainText().serialize(lang.component(key, placeholders));
            }

            @Override public String eraFor(int level) { return classes.eraFor(level); }

            @Override public String learn(String node) {
                var refusal = classes.learn(player, node);
                return refusal == null ? null : "tree.refused-" + refusal.name().toLowerCase().replace('_', '-');
            }

            @Override public boolean reset() { return classes.resetTree(player); }

            @Override public void stance(String choice) { classes.warriorStance(player, choice); }

            @Override public void forget() { classes.unassign(player); }
        };
    }

    /** The classes the menu lists, in menu.order, each with its menu.classes.* text. */
    private List<ClassScreen.Info> infos() {
        var out = new ArrayList<ClassScreen.Info>();
        for (String id : config.raw().getStringList("menu.order")) {
            if (!registry.exists(id)) continue;
            var skills = new ArrayList<ClassScreen.Skill>();
            var tree = classes.tree(id);
            if (tree != null) {
                for (var node : tree.nodes()) {
                    String base = "tree." + id + "." + node.id();
                    skills.add(new ClassScreen.Skill(node.id(), plain(base + ".name"), plain(base + ".desc"), node.level(), node.row(),
                        node.icon(), node.requires(), node.excludes()));
                }
            }
            out.add(new ClassScreen.Info(id, plain(registry.get(id).displayNameKey()), colour(id),
                plain("menu.classes." + id + ".summary"), plain("menu.classes." + id + ".find"),
                plain("menu.classes." + id + ".earn"), skills));
        }
        return out;
    }

    private int colour(String id) {
        String hex = config.raw().getString("menu.colours." + id, "#e6d3a3").replace("#", "");
        try {
            return 0xFF000000 | Integer.parseInt(hex, 16);
        } catch (NumberFormatException e) {
            return 0xFFE6D3A3;
        }
    }

    private String plain(String key) {
        return PlainTextComponentSerializer.plainText().serialize(lang.component(key));
    }
}
