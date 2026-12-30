package com.ucucraft.skills.runes;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import com.ucucraft.skills.util.ActionBars;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Copy Templates, a craft: one template, {@code runes.duplication.cost} and one trim material, in any order. The
 * template stays in the grid. Its first copy sets how many it allows, by the tier of the trim material laid in the
 * grid; each copy after that spends one. A copy is flagged and is never copied itself. See docs/runesmith.md.
 */
public final class TemplateCopy implements Listener {

    private static final Map<Material, TrimMaterial> TRIM_MATERIALS = Map.ofEntries(
            Map.entry(Material.COPPER_INGOT, TrimMaterial.COPPER),
            Map.entry(Material.IRON_INGOT, TrimMaterial.IRON),
            Map.entry(Material.GOLD_INGOT, TrimMaterial.GOLD),
            Map.entry(Material.LAPIS_LAZULI, TrimMaterial.LAPIS),
            Map.entry(Material.REDSTONE, TrimMaterial.REDSTONE),
            Map.entry(Material.AMETHYST_SHARD, TrimMaterial.AMETHYST),
            Map.entry(Material.EMERALD, TrimMaterial.EMERALD),
            Map.entry(Material.QUARTZ, TrimMaterial.QUARTZ),
            Map.entry(Material.DIAMOND, TrimMaterial.DIAMOND),
            Map.entry(Material.NETHERITE_INGOT, TrimMaterial.NETHERITE));

    private final SkillsPlugin plugin;
    private final LangManager lang;
    private final ConfigManager config;
    private final ClassManager classes;
    private final RuneRegistry registry;
    private final RuneRoller roller;
    private final NamespacedKey recipeKey;
    private final NamespacedKey copiesRemainingKey;
    private final NamespacedKey copyFlagKey;

    public TemplateCopy(SkillsPlugin plugin, LangManager lang, ConfigManager config, ClassManager classes,
                        RuneRegistry registry, RuneRoller roller) {
        this.plugin = plugin;
        this.lang = lang;
        this.config = config;
        this.classes = classes;
        this.registry = registry;
        this.roller = roller;
        this.recipeKey = new NamespacedKey(plugin, "template_copy");
        this.copiesRemainingKey = new NamespacedKey(plugin, "rune_template_copies_remaining");
        this.copyFlagKey = new NamespacedKey(plugin, "rune_template_is_copy");
    }

    /** What the grid would make, or why it makes nothing. */
    private record Offer(int slot, ItemStack original, ItemStack copy, int remaining, Component refusal) {}

    // --- Recipe ---------------------------------------------------------------------------------

    /** Adds the recipe. Call again after the config changes. */
    public void register() {
        Bukkit.removeRecipe(recipeKey);
        if (!enabled()) return;
        Map<Material, Integer> cost = cost();
        int slots = 2 + cost.values().stream().mapToInt(Integer::intValue).sum();
        if (slots > 9) {
            plugin.getLogger().warning("runes.duplication.cost does not fit a crafting grid (at most 7 items); templates can't be copied.");
            return;
        }
        List<Material> templates = new ArrayList<>(List.of(Material.PAPER));
        for (Rune rune : registry.all()) {
            Material template = Material.matchMaterial(rune.id().toUpperCase(java.util.Locale.ROOT) + "_ARMOR_TRIM_SMITHING_TEMPLATE");
            if (template != null) templates.add(template);
        }
        ShapelessRecipe recipe = new ShapelessRecipe(recipeKey, new ItemStack(Material.PAPER));
        recipe.addIngredient(new RecipeChoice.MaterialChoice(templates));
        recipe.addIngredient(new RecipeChoice.MaterialChoice(List.copyOf(TRIM_MATERIALS.keySet())));
        cost.forEach((material, amount) -> {
            for (int i = 0; i < amount; i++) recipe.addIngredient(material);
        });
        Bukkit.addRecipe(recipe, true);
    }

    public void unregister() {
        Bukkit.removeRecipe(recipeKey);
    }

    private boolean ours(Recipe recipe) {
        return recipe instanceof Keyed keyed && keyed.getKey().equals(recipeKey);
    }

    // --- Crafting -------------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.HIGH)
    public void preview(PrepareItemCraftEvent event) {
        if (!ours(event.getRecipe())) return;
        Offer offer = event.getView().getPlayer() instanceof Player player ? offer(player, event.getInventory().getMatrix()) : null;
        event.getInventory().setResult(offer == null ? null : offer.copy());
        if (offer != null && event.getView().getPlayer() instanceof Player player) {
            ActionBars.send(player, offer.refusal() != null ? offer.refusal()
                    : lang.component("template-copy.left", Map.of("remaining", Integer.toString(offer.remaining()))));
        }
    }

    /** One copy a click. The grid is settled here, because the original has to stay in it with one copy fewer. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void craft(CraftItemEvent event) {
        if (!ours(event.getRecipe())) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack[] grid = event.getInventory().getMatrix();
        Offer offer = offer(player, grid);
        if (offer == null || offer.copy() == null) return;
        boolean toCursor = event.getClick() == ClickType.LEFT || event.getClick() == ClickType.RIGHT;
        ItemStack held = player.getItemOnCursor();
        boolean stacks = held.isSimilar(offer.copy()) && held.getAmount() < held.getMaxStackSize();
        if (toCursor && !held.isEmpty() && !stacks) return;

        for (int i = 0; i < grid.length; i++) {
            if (i == offer.slot()) grid[i] = offer.original();
            else if (grid[i] != null) grid[i] = grid[i].getAmount() > 1 ? grid[i].asQuantity(grid[i].getAmount() - 1) : null;
        }
        event.getInventory().setMatrix(grid);
        if (!toCursor) {
            for (ItemStack left : player.getInventory().addItem(offer.copy()).values()) player.getWorld().dropItem(player.getLocation(), left);
        } else {
            player.setItemOnCursor(stacks ? held.asQuantity(held.getAmount() + 1) : offer.copy());
        }
        classes.award(player, "duplicate");
    }

    /** A crafter has no Runesmith at it. */
    @EventHandler(ignoreCancelled = true)
    public void automate(CrafterCraftEvent event) {
        if (ours(event.getRecipe())) event.setCancelled(true);
    }

    /** Shows the recipe in the recipe book. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipe(recipeKey);
    }

    /** Null when the grid holds no template at all, such as plain paper. */
    private Offer offer(Player player, ItemStack[] grid) {
        int slot = -1;
        List<Material> rest = new ArrayList<>();
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] == null || grid[i].isEmpty()) continue;
            if (slot < 0 && registry.tableEnchantment(grid[i]) != null) slot = i;
            else rest.add(grid[i].getType());
        }
        if (slot < 0 || !enabled()) return null;
        if (!classes.has(player, RunesmithClass.ID, "copy-templates")) {
            return refuse("template-copy.needs-skill", Map.of("node", lang.plain("tree." + RunesmithClass.ID + ".copy-templates.name")));
        }
        ItemStack template = grid[slot];
        if (isCopy(template)) return refuse("template-copy.is-copy", Map.of());
        if (template.getAmount() != 1) return refuse("template-copy.need-single", Map.of());
        Integer remaining = template.getPersistentDataContainer().get(copiesRemainingKey, PersistentDataType.INTEGER);
        if (remaining == null) {
            TrimMaterial material = TRIM_MATERIALS.get(CopyGrid.extra(rest, cost()));
            if (material == null) return null;
            remaining = roller.maxCopies(roller.materialTier(material)) + (int) classes.bonus(player, "extra-copies");
        }
        if (remaining <= 0) return refuse("template-copy.exhausted", Map.of());
        int left = remaining - 1;
        ItemStack original = template.clone();
        original.editMeta(meta -> meta.getPersistentDataContainer().set(copiesRemainingKey, PersistentDataType.INTEGER, left));
        ItemStack copy = template.clone();
        markCopy(copy);
        return new Offer(slot, original, copy, left, null);
    }

    private Offer refuse(String key, Map<String, String> args) {
        return new Offer(-1, null, null, 0, lang.component(key, args));
    }

    // --- Helpers --------------------------------------------------------------------------------

    /** Flags a template as a copy so it can never be copied. */
    void markCopy(ItemStack template) {
        template.editMeta(meta -> {
            meta.getPersistentDataContainer().remove(copiesRemainingKey);
            meta.getPersistentDataContainer().set(copyFlagKey, PersistentDataType.BYTE, (byte) 1);
        });
    }

    private boolean isCopy(ItemStack item) {
        return item.getPersistentDataContainer().has(copyFlagKey, PersistentDataType.BYTE);
    }

    private boolean enabled() {
        return config.raw().getBoolean("runes.enabled", true);
    }

    /** "MATERIAL:amount" per entry. */
    private Map<Material, Integer> cost() {
        Map<Material, Integer> parsed = new LinkedHashMap<>();
        for (String entry : config.raw().getStringList("runes.duplication.cost")) {
            String[] parts = entry.split(":", 2);
            Material material = Material.matchMaterial(parts[0]);
            if (material != null) parsed.merge(material, parts.length > 1 ? Integer.parseInt(parts[1].trim()) : 1, Integer::sum);
        }
        return parsed;
    }
}
