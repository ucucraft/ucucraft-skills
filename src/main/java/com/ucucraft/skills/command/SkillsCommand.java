package com.ucucraft.skills.command;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.SkillClass;
import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.data.PlayerProfile;
import com.ucucraft.skills.item.ScrollItem;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.minigame.MinigameManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Single entry point for /skills. */
public final class SkillsCommand implements TabExecutor {

    static final String ADMIN = "ucucraft.skills.admin";

    private static final List<String> ROOT = List.of(
            "help", "class", "tree", "learn", "stance", "minigame", "scroll", "set", "addxp", "damage", "reload");
    private static final List<String> ADMIN_ONLY = List.of("scroll", "set", "addxp", "damage", "reload");

    private final SkillsPlugin plugin;
    private final LangManager lang;
    private final ClassManager classManager;
    private final SkillClassRegistry registry;
    private final ScrollItem scroll;
    private final MinigameManager minigames;
    private final DamageMeter damage;
    private final com.ucucraft.skills.menu.ClassMenu menu;

    public SkillsCommand(SkillsPlugin plugin, LangManager lang, ClassManager classManager,
                         SkillClassRegistry registry, ScrollItem scroll, MinigameManager minigames,
                         DamageMeter damage, com.ucucraft.skills.menu.ClassMenu menu) {
        this.plugin = plugin;
        this.lang = lang;
        this.classManager = classManager;
        this.registry = registry;
        this.scroll = scroll;
        this.minigames = minigames;
        this.damage = damage;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase();
        switch (sub) {
            case "class" -> classCommand(sender, args);
            case "stance", "stances" -> {
                if (!(sender instanceof Player player)) {
                    lang.send(sender, "general.players-only");
                } else if (args.length > 2) {
                    lang.send(player, "stance.usage");
                } else {
                    classManager.warriorStance(player, args.length == 2 ? args[1] : null);
                }
            }
            case "tree", "learn" -> treeCommand(sender, sub, args);
            case "minigame" -> minigameCommand(sender, args);
            case "scroll" -> scrollCommand(sender, args);
            case "set" -> setCommand(sender, args);
            case "addxp" -> addXpCommand(sender, args);
            case "damage" -> damage.toggle(sender, args.length >= 2 ? args[1] : null);
            case "reload" -> reloadCommand(sender);
            case "help" -> help(sender);
            default -> lang.send(sender, "general.unknown-command");
        }
        return true;
    }

    private void help(CommandSender sender) {
        sender.sendMessage(lang.msg("help.header"));
        for (String entry : lang.list("help.entries")) {
            sender.sendMessage(lang.parse(entry, Map.of()));
        }
        if (!sender.hasPermission(ADMIN)) return;
        for (String entry : lang.list("help.admin-entries")) {
            sender.sendMessage(lang.parse(entry, Map.of()));
        }
    }

    private void classCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            lang.send(sender, "general.players-only");
            return;
        }
        if (args.length >= 2 && args[1].equalsIgnoreCase("remove")) {
            classManager.unassign(player);
            lang.send(player, "class.removed");
            return;
        }
        if (args.length == 3 && args[1].equalsIgnoreCase("choose")) {
            boolean done = classManager.choose(player, args[2].toLowerCase());
            lang.send(player, done ? "class.assigned" : "class.choose-refused", Map.of("class",
                    done ? lang.plain(registry.get(args[2].toLowerCase()).displayNameKey()) : args[2]));
            return;
        }
        if (classManager.retired(classManager.profile(player).classId())) {
            classManager.offerChoice(player);
            return;
        }
        // The menu when Countries can seat the player; riding, swimming or without Countries, a chat line.
        if (args.length == 1 && menu != null && menu.open(player)) {
            return;
        }
        PlayerProfile profile = classManager.profile(player);
        SkillClass skillClass = registry.get(profile.classId());
        if (skillClass == null) {
            lang.send(player, "class.none");
            return;
        }
        int next = skillClass.xpForLevel(profile.level());
        lang.send(player, "class.info", Map.of(
                "class", lang.plain(skillClass.displayNameKey()),
                "level", String.valueOf(profile.level()),
                "xp", String.valueOf((long) profile.xp()),
                "next", String.valueOf(next)));
    }

    private void minigameCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            lang.send(sender, "general.players-only");
            return;
        }
        if (args.length < 2) {
            lang.send(player, "minigame.unknown", Map.of("id", "", "list", ids()));
            return;
        }
        if (!minigames.start(player, args[1])) {
            lang.send(player, "minigame.unknown", Map.of("id", args[1], "list", ids()));
        }
    }

    private void scrollCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            lang.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            lang.send(sender, "general.players-only");
            return;
        }
        String classId = args.length >= 2 ? args[1]
                : plugin.getConfig().getString("scroll.grants", "example");
        SkillClass skillClass = registry.get(classId);
        if (skillClass == null) {
            lang.send(sender, "class.unknown", Map.of("id", classId));
            return;
        }
        player.getInventory().addItem(scroll.create(classId));
        lang.send(player, "scroll.received", Map.of("class", lang.plain(skillClass.displayNameKey())));
    }

    private void setCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            lang.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 2) {
            lang.send(sender, "general.unknown-command");
            return;
        }
        Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2])
                : (sender instanceof Player p ? p : null);
        if (target == null) {
            lang.send(sender, "general.players-only");
            return;
        }
        if (!classManager.assign(target, args[1])) {
            lang.send(sender, "class.unknown", Map.of("id", args[1]));
            return;
        }
        SkillClass skillClass = registry.get(args[1]);
        lang.send(target, "class.assigned", Map.of("class", lang.plain(skillClass.displayNameKey())));
    }

    private void addXpCommand(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            lang.send(sender, "general.no-permission");
            return;
        }
        if (args.length < 2) {
            lang.send(sender, "general.unknown-command");
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[1]);
        } catch (NumberFormatException e) {
            lang.send(sender, "general.unknown-command");
            return;
        }
        Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2])
                : (sender instanceof Player p ? p : null);
        if (target == null) {
            lang.send(sender, "general.players-only");
            return;
        }
        classManager.addXp(target, amount);
    }

    private void reloadCommand(CommandSender sender) {
        if (!sender.hasPermission(ADMIN)) {
            lang.send(sender, "general.no-permission");
            return;
        }
        plugin.reloadAll();
        lang.send(sender, "general.reloaded");
    }

    /** /skills tree [reset] lists the tree in chat; /skills learn <node> spends a point. */
    private void treeCommand(CommandSender sender, String sub, String[] args) {
        if (!(sender instanceof Player player)) {
            lang.send(sender, "general.players-only");
            return;
        }
        var profile = classManager.profile(player);
        var tree = classManager.tree(profile.classId());
        if (tree == null) {
            lang.send(player, profile.hasClass() ? "tree.none" : "class.none");
            return;
        }
        String classId = profile.classId();
        if (sub.equals("learn")) {
            if (args.length != 2) {
                lang.send(player, "tree.learn-usage");
                return;
            }
            var refusal = classManager.learn(player, args[1].toLowerCase());
            var node = tree.node(args[1].toLowerCase());
            String name = node == null ? args[1] : lang.plain("tree." + classId + "." + node.id() + ".name");
            if (refusal == null) {
                lang.send(player, "tree.learned", Map.of("node", name, "points", String.valueOf(classManager.points(player))));
            } else {
                String era = node == null ? null : classManager.eraFor(node.level());
                lang.send(player, "tree.refused-" + refusal.name().toLowerCase().replace('_', '-'), Map.of("node", name,
                        "level", node == null ? "" : String.valueOf(node.level()), "era", era == null ? "" : era));
            }
            return;
        }
        if (args.length == 2 && args[1].equalsIgnoreCase("reset")) {
            lang.send(player, classManager.resetTree(player) ? "tree.reset-done" : "tree.reset-wait",
                    Map.of("time", Math.ceilDiv(classManager.resetWait(player), 60_000) + "m"));
            return;
        }
        lang.send(player, "tree.header", Map.of("points", String.valueOf(classManager.points(player))));
        for (var node : tree.nodes()) {
            String state = tree.learned(node, profile.learned()) ? "learned"
                    : tree.refusal(node.id(), profile.level(), profile.learned()) == null ? "open" : "locked";
            lang.send(player, "tree.line-" + state, Map.of("id", node.id(), "level", String.valueOf(node.level()),
                    "node", lang.plain("tree." + classId + "." + node.id() + ".name"),
                    "desc", lang.plain("tree." + classId + "." + node.id() + ".desc")));
        }
    }

    private String ids() {
        return String.join(", ", minigames.ids());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            return filter(ROOT.stream().filter(s -> !ADMIN_ONLY.contains(s) || sender.hasPermission(ADMIN)).toList(), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("damage") && sender.hasPermission(ADMIN)) {
            return filter(List.of("on", "off"), args[1]);
        }
        String sub = args[0].toLowerCase();
        if (args.length == 2) {
            switch (sub) {
                case "class" -> {
                    return filter(List.of("remove", "choose"), args[1]);
                }
                case "tree" -> {
                    return filter(List.of("reset"), args[1]);
                }
                case "learn" -> {
                    if (!(sender instanceof Player player)) {
                        return List.of();
                    }
                    var tree = classManager.tree(classManager.profile(player).classId());
                    return tree == null ? List.of() : filter(tree.nodes().stream().filter(n -> !n.root()).map(n -> n.id()).toList(), args[1]);
                }
                case "stance", "stances" -> {
                    return filter(List.of("assault", "guard"), args[1]);
                }
                case "minigame" -> {
                    return filter(new ArrayList<>(minigames.ids()), args[1]);
                }
                case "scroll", "set" -> {
                    return filter(registry.all().stream().map(SkillClass::id).collect(Collectors.toList()), args[1]);
                }
                default -> {
                    return List.of();
                }
            }
        }
        if (args.length == 3 && sub.equals("class") && args[1].equalsIgnoreCase("choose")) {
            return filter(classManager.choices(), args[2]);
        }
        return List.of();
    }

    private static List<String> filter(List<String> options, String prefix) {
        String lower = prefix.toLowerCase();
        return options.stream().filter(o -> o.toLowerCase().startsWith(lower)).collect(Collectors.toList());
    }
}
