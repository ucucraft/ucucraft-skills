package com.ucucraft.skills;

import com.ucucraft.skills.runes.TrimTable;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.SkillClassRegistry;
import com.ucucraft.skills.classes.impl.BlacksmithClass;
import com.ucucraft.skills.classes.impl.ExampleClass;
import com.ucucraft.skills.classes.impl.HunterClass;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.classes.impl.ThiefClass;
import com.ucucraft.skills.classes.impl.WarriorClass;
import com.ucucraft.skills.command.DamageMeter;
import com.ucucraft.skills.command.SkillsCommand;
import com.ucucraft.skills.config.BalanceDefaults;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.DataStore;
import com.ucucraft.skills.data.YamlDataStore;
import com.ucucraft.skills.item.ScrollItem;
import com.ucucraft.skills.item.ScrollListener;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.minigame.MinigameManager;
import com.ucucraft.skills.minigame.games.RhythmMinigame;
import com.ucucraft.skills.minigame.games.SequenceMemoryMinigame;
import com.ucucraft.skills.minigame.games.SpeedClickingMinigame;
import com.ucucraft.skills.minigame.games.SpeedTypingMinigame;
import com.ucucraft.skills.hunter.GlowService;
import com.ucucraft.skills.hunter.HunterCombat;
import com.ucucraft.skills.hunter.HunterCrossbow;
import com.ucucraft.skills.hunter.HunterManager;
import com.ucucraft.skills.hunter.HunterSteadyAim;
import com.ucucraft.skills.runes.EnchantmentGate;
import com.ucucraft.skills.runes.ResonanceService;
import com.ucucraft.skills.runes.RuneRegistry;
import com.ucucraft.skills.runes.TemplateCopy;
import com.ucucraft.skills.runes.RuneRoller;
import com.ucucraft.skills.runes.RuneService;
import com.ucucraft.skills.runes.RunesmithManager;
import com.ucucraft.skills.smithing.ModifierRegistry;
import com.ucucraft.skills.smithing.ModifierRoller;
import com.ucucraft.skills.smithing.ModifierService;
import com.ucucraft.skills.smithing.SmithingManager;
import com.ucucraft.skills.thief.CountriesHook;
import com.ucucraft.skills.thief.ThiefStealth;
import com.ucucraft.skills.thief.Lockpick;
import com.ucucraft.skills.thief.ThiefCombat;
import com.ucucraft.skills.thief.ThiefManager;
import com.ucucraft.skills.thief.ThiefPickpocket;
import com.ucucraft.skills.thief.ThiefSmoke;
import com.ucucraft.skills.warrior.WarriorCombat;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

/** Entry point. Wires the modules together and registers listeners and the command. */
public final class SkillsPlugin extends JavaPlugin {

    private ConfigManager configManager;
    private LangManager lang;
    private ClassManager classManager;
    private MinigameManager minigameManager;
    private ModifierRegistry modifierRegistry;
    private com.ucucraft.skills.smithing.ModifierRefresh modifierRefresh;
    private RuneRegistry runeRegistry;
    private TemplateCopy templateCopy;
    private TrimTable trimTable;
    private com.ucucraft.skills.menu.ClassMenu classMenu;

    @Override
    public void onEnable() {
        BalanceDefaults.upgrade(this);
        saveDefaultConfig();
        reloadConfig();

        configManager = new ConfigManager(this);
        lang = new LangManager(this, configManager);

        DataStore dataStore = new YamlDataStore(this);
        SkillClassRegistry classRegistry = new SkillClassRegistry();
        classRegistry.register(new ExampleClass(configManager));
        classRegistry.register(new BlacksmithClass(configManager));
        classRegistry.register(new HunterClass(configManager));
        classRegistry.register(new ThiefClass(configManager));
        WarriorClass warriorClass = new WarriorClass(configManager);
        classRegistry.register(warriorClass);
        classRegistry.register(new RunesmithClass(configManager));
        classRegistry.register(new com.ucucraft.skills.classes.impl.FisherClass(configManager));
        classRegistry.register(new com.ucucraft.skills.classes.impl.TravellerClass(configManager));
        classRegistry.register(new com.ucucraft.skills.classes.impl.CookClass(configManager));
        classRegistry.register(new com.ucucraft.skills.classes.impl.HarpoonerClass(configManager));

        classManager = new ClassManager(dataStore, classRegistry, lang, configManager);

        ScrollItem scrollItem = new ScrollItem(this, configManager, classRegistry, lang);

        minigameManager = new MinigameManager(this, lang, configManager, classManager);
        minigameManager.register(new SpeedTypingMinigame());
        minigameManager.register(new SpeedClickingMinigame());
        minigameManager.register(new RhythmMinigame());
        minigameManager.register(new SequenceMemoryMinigame());
        minigameManager.register(new com.ucucraft.skills.minigame.games.ForgeMinigame());

        modifierRegistry = new ModifierRegistry(this);
        modifierRegistry.load();
        ModifierService modifierService = new ModifierService(this, lang);
        modifierRefresh = new com.ucucraft.skills.smithing.ModifierRefresh(modifierService, modifierRegistry);
        getServer().getPluginManager().registerEvents(modifierRefresh, this);
        ModifierRoller modifierRoller = new ModifierRoller(configManager, modifierRegistry);
        if (getServer().getPluginManager().isPluginEnabled("UcucraftItems")) {
            try {
                new SmithingManager(classManager, configManager, lang, modifierService, modifierRegistry, modifierRoller,
                        minigameManager).register(this);
            } catch (NoClassDefFoundError missingHammerApi) {
                getLogger().warning("Blacksmith hammer requires UcucraftItems 1.1.0 or later.");
            }
        }

        HunterManager hunterManager = new HunterManager(this, lang, configManager, classManager,
                modifierService, modifierRoller, modifierRegistry);
        GlowService glowService = new GlowService(this, configManager, classManager);
        HunterCombat hunterCombat = new HunterCombat(this, configManager, classManager,
                modifierService, modifierRegistry, glowService);
        HunterCrossbow hunterCrossbow = new HunterCrossbow(this, configManager, classManager);
        HunterSteadyAim hunterSteadyAim = new HunterSteadyAim(this, configManager, classManager, lang);
        // Expose the glow ability so other plugins can install a custom GlowPolicy.
        getServer().getServicesManager().register(GlowService.class, glowService, this,
                org.bukkit.plugin.ServicePriority.Normal);

        Lockpick lockpick = new Lockpick(configManager);
        ThiefManager thiefManager = new ThiefManager(lang, configManager, classManager,
                minigameManager, lockpick, new CountriesHook());
        ThiefCombat thiefCombat = new ThiefCombat(configManager, classManager);
        ThiefPickpocket thiefPickpocket = new ThiefPickpocket(configManager, classManager, lang, minigameManager);
        ThiefSmoke thiefSmoke = new ThiefSmoke(configManager, classManager, lang);
        try {
            ThiefStealth.register(this, configManager, classManager);
        } catch (NoClassDefFoundError noCountries) {
            // Countries absent: no intrusion alerts to soften.
        }

        getServer().getPluginManager().registerEvents(new com.ucucraft.skills.classes.KillXp(classManager), this);
        WarriorCombat combat = new WarriorCombat(this, configManager, classManager);
        getServer().getPluginManager().registerEvents(combat, this);
        getServer().getOnlinePlayers().forEach(combat::clearLegacyStance);

        var harpooner = new com.ucucraft.skills.harpooner.HarpoonerCombat(this, configManager, classManager, lang);
        getServer().getPluginManager().registerEvents(harpooner, this);
        getServer().getScheduler().runTaskTimer(this, harpooner, 2, 2);
        var traveller = new com.ucucraft.skills.traveller.TravellerPerks(this, configManager, classManager);
        getServer().getPluginManager().registerEvents(traveller, this);
        getServer().getScheduler().runTaskTimer(this, traveller, 20, 20);
        var cook = new com.ucucraft.skills.cook.CookPerks(configManager, classManager);
        getServer().getPluginManager().registerEvents(cook, this);
        if (getServer().getPluginManager().isPluginEnabled("UcucraftItems")) {
            try {
                getServer().getPluginManager().registerEvents(
                        new com.ucucraft.skills.fisher.FisherPerks(this, configManager, classManager), this);
                getServer().getPluginManager().registerEvents(
                        new com.ucucraft.skills.cook.FarmHarvest(classManager, cook), this);
            } catch (NoClassDefFoundError oldItems) {
                getLogger().warning("Fisher perks need a UcucraftItems build with the fishing events.");
            }
        }

        // Runesmith: the trim table, template copies and curse stripping, plus the vanilla enchant cap.
        runeRegistry = new RuneRegistry(this);
        runeRegistry.load();
        RuneRoller runeRoller = new RuneRoller(configManager);
        RuneService runeService = new RuneService(this, lang);
        EnchantmentGate enchantmentGate = new EnchantmentGate(configManager, runeRegistry, runeService, classManager);
        trimTable = new TrimTable(runeRegistry, enchantmentGate, lang, configManager, classManager);
        getServer().getPluginManager().registerEvents(trimTable, this);
        RunesmithManager runesmithManager = new RunesmithManager(lang, configManager, classManager,
                runeRegistry, runeService, modifierService);
        templateCopy = new TemplateCopy(this, lang, configManager, classManager, runeRegistry, runeRoller);
        templateCopy.register();
        getServer().getPluginManager().registerEvents(templateCopy, this);
        ResonanceService resonanceService = new ResonanceService(configManager, lang, classManager,
                runeService, runeRegistry, enchantmentGate);

        getServer().getPluginManager().registerEvents(new com.ucucraft.skills.smithing.DiamondTemper(classManager), this);
        getServer().getPluginManager().registerEvents(classManager, this);
        getServer().getPluginManager().registerEvents(minigameManager, this);
        getServer().getPluginManager().registerEvents(hunterManager, this);
        getServer().getPluginManager().registerEvents(glowService, this);
        getServer().getPluginManager().registerEvents(hunterCombat, this);
        getServer().getPluginManager().registerEvents(hunterCrossbow, this);
        getServer().getPluginManager().registerEvents(hunterSteadyAim, this);
        hunterSteadyAim.start();
        thiefManager.register(this);
        getServer().getPluginManager().registerEvents(thiefCombat, this);
        getServer().getPluginManager().registerEvents(thiefPickpocket, this);
        getServer().getPluginManager().registerEvents(thiefSmoke, this);
        getServer().getPluginManager().registerEvents(runesmithManager, this);
        getServer().getPluginManager().registerEvents(resonanceService, this);
        getServer().getPluginManager().registerEvents(enchantmentGate, this);
        if (getServer().getPluginManager().isPluginEnabled("UcucraftItems")) {
            try {
                getServer().getPluginManager().registerEvents(new com.ucucraft.skills.runes.ShimmerReclaim(
                        configManager, lang, classManager, runeRegistry, runeService, enchantmentGate,
                        templateCopy), this);
                getServer().getPluginManager().registerEvents(new com.ucucraft.skills.item.ShimmerScrolls(
                        configManager, classRegistry, scrollItem), this);
            } catch (NoClassDefFoundError oldItems) {
                getLogger().warning("Shimmer template reclaim needs a UcucraftItems build with ShimmerDissolveEvent.");
            }
        }
        getServer().getPluginManager().registerEvents(
                new ScrollListener(scrollItem, classManager, classRegistry, lang), this);
        getServer().getPluginManager().registerEvents(
                new com.ucucraft.skills.item.ItemLooks(this, scrollItem, classRegistry, runeRegistry), this);

        DamageMeter damageMeter = new DamageMeter(this, lang);
        getServer().getPluginManager().registerEvents(damageMeter, this);
        try {
            classMenu = com.ucucraft.skills.menu.ClassMenu.connect(this, classManager, classRegistry, lang, configManager);
        } catch (NoClassDefFoundError noCountries) {
            getLogger().info("Countries isn't installed: the class menu is off; /skills tree and /skills learn work in chat.");
        }
        Objects.requireNonNull(getCommand("skills")).setExecutor(new SkillsCommand(
                this, lang, classManager, classRegistry, scrollItem, minigameManager, damageMeter, classMenu));
    }

    @Override
    public void onDisable() {
        if (trimTable != null) trimTable.closeViews();
        if (templateCopy != null) templateCopy.unregister();
        if (classMenu != null) classMenu.closeAll(getServer().getOnlinePlayers());
        if (classManager != null) {
            classManager.saveAll();
        }
    }

    /** Reload config, language, modifiers, and runes at runtime. */
    public void reloadAll() {
        configManager.reload();
        lang.reload();
        classManager.reloadTrees();
        modifierRegistry.load();
        getServer().getOnlinePlayers().forEach(modifierRefresh::refresh);
        runeRegistry.load();
        templateCopy.register();
    }
}
