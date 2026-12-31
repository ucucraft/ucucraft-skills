package com.ucucraft.skills.runes;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Who gets which enchantment level, decided where an enchantment is made: an Enchanter's table and
 * anvil reach the vanilla maximum, everything else stops at {@code enchanting.default-max-level}.
 * Finished items are never touched, so gear keeps its levels when it changes hands.
 */
public final class EnchantmentGate implements Listener {

    private final ConfigManager config;
    private final RuneService runes;
    private final ClassManager classes;

    public EnchantmentGate(ConfigManager config, RuneService runes, ClassManager classes) {
        this.config = config;
        this.runes = runes;
        this.classes = classes;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (!enabled()) return;
        boolean enchanter = enchanter(event.getEnchanter());
        EnchantmentOffer[] offers = event.getOffers();
        for (int i = 0; i < offers.length; i++) {
            EnchantmentOffer offer = offers[i];
            if (offer == null) continue;
            int max = tableCap(offer.getEnchantment(), enchanter);
            if (max == 0) {
                offers[i] = null;
            } else if (offer.getEnchantmentLevel() > max) {
                offer.setEnchantmentLevel(max);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnchantItem(EnchantItemEvent event) {
        if (!enabled()) return;
        boolean enchanter = enchanter(event.getEnchanter());
        Map<Enchantment, Integer> toAdd = event.getEnchantsToAdd();
        toAdd.entrySet().removeIf(entry -> tableCap(entry.getKey(), enchanter) == 0);
        toAdd.replaceAll((enchant, level) -> Math.min(level, tableCap(enchant, enchanter)));
        if (toAdd.isEmpty()) event.setCancelled(true);
    }

    boolean enchanter(Player player) {
        return RunesmithClass.ID.equalsIgnoreCase(classes.profile(player).classId());
    }

    /** Two inputs in an anvil are the Enchanter's work; anyone may rename. */
    private boolean restrictedAnvil(Inventory top, Player player) {
        if (!(top instanceof AnvilInventory)) return false;
        ItemStack right = top.getItem(1);
        return right != null && !right.isEmpty() && !enchanter(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void takeAnvilResult(InventoryClickEvent event) {
        if (event.getRawSlot() == 2 && event.getWhoClicked() instanceof Player player
                && restrictedAnvil(event.getView().getTopInventory(), player)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (event.getView().getPlayer() instanceof Player player && restrictedAnvil(event.getInventory(), player)) {
            event.setResult(null);
            return;
        }
        ItemStack result = event.getResult();
        if (enabled() && result != null && removeBanned(result)) event.setResult(result);
    }

    @EventHandler
    public void onVillagerTrade(VillagerAcquireTradeEvent event) {
        if (!enabled()) return;
        MerchantRecipe replacement = cappedTrade(event.getRecipe());
        if (replacement != null) event.setRecipe(replacement);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMerchantOpen(InventoryOpenEvent event) {
        if (!enabled() || !(event.getInventory() instanceof MerchantInventory inventory)) return;
        var merchant = inventory.getMerchant();
        for (int i = 0; i < merchant.getRecipeCount(); i++) {
            MerchantRecipe replacement = cappedTrade(merchant.getRecipe(i));
            if (replacement != null) merchant.setRecipe(i, replacement);
        }
    }

    private MerchantRecipe cappedTrade(MerchantRecipe recipe) {
        ItemStack result = recipe.getResult();
        if (!clampStack(result)) return null;
        MerchantRecipe replacement = new MerchantRecipe(result, recipe.getUses(), recipe.getMaxUses(),
                recipe.hasExperienceReward(), recipe.getVillagerExperience(), recipe.getPriceMultiplier(),
                recipe.getDemand(), recipe.getSpecialPrice(), recipe.shouldIgnoreDiscounts());
        replacement.setIngredients(recipe.getIngredients());
        return replacement;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMobDrops(EntityDeathEvent event) {
        if (!enabled() || event.getEntity() instanceof Player) return;
        for (ItemStack drop : event.getDrops()) {
            if (!pickedUp(event.getEntity(), drop)) clampStack(drop);
        }
    }

    /** Gear a mob took from the ground always drops again, and it may be a player's own. */
    private static boolean pickedUp(LivingEntity mob, ItemStack drop) {
        EntityEquipment worn = mob.getEquipment();
        if (worn == null) return false;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (mob.canUseEquipmentSlot(slot) && worn.getDropChance(slot) >= 1 && drop.isSimilar(worn.getItem(slot))) return true;
        }
        return false;
    }

    @EventHandler
    public void onLootGenerate(LootGenerateEvent event) {
        if (enabled()) event.getLoot().forEach(this::clampStack);
    }

    @EventHandler
    public void onPlayerFish(PlayerFishEvent event) {
        if (!enabled() || event.getState() != PlayerFishEvent.State.CAUGHT_FISH
                || !(event.getCaught() instanceof Item item)) {
            return;
        }
        ItemStack stack = item.getItemStack();
        if (clampStack(stack)) item.setItemStack(stack);
    }

    @EventHandler
    public void onPrepareGrindstone(PrepareGrindstoneEvent event) {
        // Vanilla's grindstone can't strip a rune-curse from an old carve; only Strip Curses can.
        if (enabled() && (runes.isCursed(event.getInventory().getItem(0)) || runes.isCursed(event.getInventory().getItem(1)))) {
            event.setResult(null);
        }
    }

    private boolean enabled() {
        return config.raw().getBoolean("enchanting.enabled", true);
    }

    private int tableCap(Enchantment enchantment, boolean enchanter) {
        if (isBanned(enchantment)) return 0;
        return enchanter ? enchantment.getMaxLevel() : cap(enchantment);
    }

    /** Highest level without an Enchanter. What no table offers is found, so its finds are whole. */
    private int cap(Enchantment enchantment) {
        if (isBanned(enchantment)) return 0;
        String id = enchantment.getKey().getKey();
        if (config.raw().getStringList("enchanting.found-only").contains(id)) return enchantment.getMaxLevel();
        int fallback = config.raw().getInt("enchanting.default-max-level", 1);
        return Math.clamp(config.raw().getInt("enchanting.overrides." + id, fallback), 0, enchantment.getMaxLevel());
    }

    /** Whether this enchantment is off for everyone ({@code enchanting.banned}). */
    public boolean isBanned(Enchantment enchantment) {
        return enchantment != null && config.raw().getStringList("enchanting.banned").stream()
                .anyMatch(enchantment.getKey().getKey()::equalsIgnoreCase);
    }

    private boolean removeBanned(ItemStack stack) {
        boolean changed = false;
        for (Enchantment enchantment : Map.copyOf(stack.getEnchantments()).keySet()) {
            if (isBanned(enchantment)) {
                stack.removeEnchantment(enchantment);
                changed = true;
            }
        }
        return changed;
    }

    /** Lowers a fresh item from loot, a trade or the hook to the ordinary cap. */
    private boolean clampStack(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return false;
        ItemMeta meta = stack.getItemMeta();
        boolean changed = false;
        for (Map.Entry<Enchantment, Integer> e : new LinkedHashMap<>(meta.getEnchants()).entrySet()) {
            int max = cap(e.getKey());
            if (e.getValue() <= max) continue;
            changed = true;
            meta.removeEnchant(e.getKey());
            if (max > 0) meta.addEnchant(e.getKey(), max, true);
        }
        if (meta instanceof EnchantmentStorageMeta stored) {
            for (Map.Entry<Enchantment, Integer> e : new LinkedHashMap<>(stored.getStoredEnchants()).entrySet()) {
                int max = cap(e.getKey());
                if (e.getValue() <= max) continue;
                changed = true;
                stored.removeStoredEnchant(e.getKey());
                if (max > 0) stored.addStoredEnchant(e.getKey(), max, true);
            }
        }
        if (changed) stack.setItemMeta(meta);
        return changed;
    }
}
