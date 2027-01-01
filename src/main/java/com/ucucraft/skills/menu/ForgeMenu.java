package com.ucucraft.skills.menu;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.smithing.GearType;
import com.ucucraft.skills.smithing.ModifierRegistry;
import com.ucucraft.skills.smithing.ModifierService;
import com.ucucraft.skills.smithing.SmithingManager;
import com.ucucraft.ui.paper.MenuHost;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/** Opens the forge window on the Countries screen host. */
public final class ForgeMenu implements SmithingManager.Chooser {

    private final MenuHost host;
    private final SmithingManager smithing;
    private final ClassManager classes;
    private final ConfigManager config;
    private final LangManager lang;
    private final ModifierRegistry registry;
    private final ModifierService modifiers;

    private ForgeMenu(MenuHost host, SmithingManager smithing, ClassManager classes, ConfigManager config, LangManager lang,
                      ModifierRegistry registry, ModifierService modifiers) {
        this.host = host;
        this.smithing = smithing;
        this.classes = classes;
        this.config = config;
        this.lang = lang;
        this.registry = registry;
        this.modifiers = modifiers;
    }

    /** Gives the anvil its window; without Countries, which draws it, forging stays luck. */
    public static ForgeMenu connect(Plugin plugin, SmithingManager smithing, ClassManager classes, ConfigManager config,
                                    LangManager lang, ModifierRegistry registry, ModifierService modifiers) {
        MenuHost host = plugin.getServer().getServicesManager().load(MenuHost.class);
        if (host == null) return null;
        ForgeMenu menu = new ForgeMenu(host, smithing, classes, config, lang, registry, modifiers);
        smithing.chooser(menu);
        return menu;
    }

    @Override
    public void open(Player player, ItemStack gear, int used, int max, Consumer<String> choose) {
        ForgeScreen.Job job = job(player, gear, used, max);
        host.openMenu(player, new ForgeScreen(new ForgeScreen.Model() {
            @Override public ForgeScreen.Job job() { return job; }
            @Override public String text(String key, Map<String, String> placeholders) { return plain(lang.component(key, placeholders)); }
            @Override public void forge(String id) { choose.accept(id); }
        }));
    }

    private ForgeScreen.Job job(Player player, ItemStack gear, int used, int max) {
        int level = classes.profile(player).level();
        var thresholds = config.raw().getIntegerList("smithing.game.stars");
        int masterpiece = config.raw().getInt("smithing.game.masterpiece", 90);
        var options = registry.positivesFor(GearType.of(gear.getType())).stream()
                .sorted(java.util.Comparator.comparingInt(m -> smithing.levelFor(m.rarity())))
                .map(m -> ForgeText.option(m, smithing.levelFor(m.rarity()), level, thresholds, masterpiece,
                        l -> config.raw().getInt("smithing.levels." + Math.clamp(l, 1, 4) + ".max-tier", 2),
                        (key, values) -> plain(lang.component(key, values))))
                .toList();
        return new ForgeScreen.Job(gearName(player, gear), gear.getType().getKey().toString(), used, max, level,
                modifiers.modifierId(gear), modifiers.modifierTier(gear), options);
    }

    /** The item's name in the player's language where the server knows it. */
    private String gearName(Player player, ItemStack gear) {
        Component name = gear.effectiveName();
        return plain(net.kyori.adventure.translation.GlobalTranslator.render(name, player.locale()));
    }

    public void closeAll(Iterable<? extends Player> players) {
        for (Player player : players) {
            var session = host.currentMenu(player);
            if (session != null && session.top() instanceof ForgeScreen) session.close();
        }
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }
}
