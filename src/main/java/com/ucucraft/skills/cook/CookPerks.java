package com.ucucraft.skills.cook;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.CookClass;
import com.ucucraft.skills.config.ConfigManager;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/** Bigger harvests, fuller plates, and meals that do good to whoever stands near. */
public final class CookPerks implements Listener {

    /** Vanilla field crops and the seed each is replanted with. */
    static final Map<Material, Material> SEEDS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.NETHER_WART, Material.NETHER_WART);

    private final ConfigManager config;
    private final ClassManager classes;
    private final Map<UUID, Long> mealReady = new HashMap<>();
    private final Set<UUID> replanting = new HashSet<>();

    public CookPerks(ConfigManager config, ClassManager classes) {
        this.config = config;
        this.classes = classes;
    }

    // --- The table --------------------------------------------------------------------------

    @EventHandler(ignoreCancelled = true)
    public void onFill(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || event.getItem() == null || !classes.is(player, CookClass.ID)) {
            return;
        }
        int gain = event.getFoodLevel() - player.getFoodLevel();
        if (gain > 0) {
            double extra = gain * config.raw().getDouble("cook.more-food-per-level", 0.10) * classes.profile(player).level();
            event.setFoodLevel(Math.min(20, event.getFoodLevel() + rounded(extra)));
        }
    }

    /** A cooked meal warms the Cook, feeds people near and, with Feast, warms them too. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMeal(PlayerItemConsumeEvent event) {
        Player cook = event.getPlayer();
        if (!classes.is(cook, CookClass.ID) || !meal(event.getItem())) {
            return;
        }
        int share = (int) classes.bonus(cook, "share-food");
        int warm = (int) classes.bonus(cook, "meal-regeneration");
        int hearty = (int) classes.bonus(cook, "meal-absorption");
        long now = System.currentTimeMillis();
        if (share + warm + hearty <= 0 || now < mealReady.getOrDefault(cook.getUniqueId(), 0L)) {
            return;
        }
        mealReady.put(cook.getUniqueId(), now + config.raw().getLong("cook.meal-cooldown-seconds", 45) * 1000);
        warm(cook, warm, hearty);
        double radius = config.raw().getDouble("cook.table-radius", 6);
        for (Player guest : cook.getWorld().getNearbyPlayers(cook.getLocation(), radius)) {
            if (guest.equals(cook) || guest.isDead() || guest.getGameMode() == GameMode.SPECTATOR) {
                continue;
            }
            if (share > 0 && guest.getFoodLevel() < 20) {
                guest.setFoodLevel(Math.min(20, guest.getFoodLevel() + share));
                guest.setSaturation(Math.min(guest.getFoodLevel(), guest.getSaturation() + share));
                guest.playSound(guest.getLocation(), Sound.ENTITY_GENERIC_EAT, 0.7f, 1f);
            }
            if (hearty > 0) {
                warm(guest, warm, hearty);
            }
        }
    }

    private static void warm(Player player, int regenerationSeconds, int absorptionSeconds) {
        if (regenerationSeconds > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, regenerationSeconds * 20, 0));
        }
        if (absorptionSeconds > 0) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, absorptionSeconds * 20, 0));
        }
        if (regenerationSeconds + absorptionSeconds > 0) {
            player.getWorld().spawnParticle(Particle.HEART, player.getLocation().add(0, 2, 0), 3, 0.3, 0.2, 0.3, 0);
        }
    }

    /** Cooked or prepared: worth at least a baked potato and not raw meat. */
    static boolean meal(ItemStack item) {
        var food = item.getData(DataComponentTypes.FOOD);
        return food != null && food.nutrition() >= 5 && item.getType() != Material.ROTTEN_FLESH;
    }

    @EventHandler(ignoreCancelled = true)
    public void onSick(EntityPotionEffectEvent event) {
        if (event.getCause() != EntityPotionEffectEvent.Cause.FOOD || !(event.getEntity() instanceof Player player)
                || event.getNewEffect() == null || !classes.has(player, CookClass.ID, "iron-stomach")) {
            return;
        }
        PotionEffectType type = event.getNewEffect().getType();
        if (type.equals(PotionEffectType.HUNGER) || type.equals(PotionEffectType.POISON) || type.equals(PotionEffectType.NAUSEA)) {
            event.setCancelled(true);
        }
    }

    // --- The kitchen ------------------------------------------------------------------------

    @EventHandler(priority = EventPriority.MONITOR)
    public void onOven(FurnaceExtractEvent event) {
        Player player = event.getPlayer();
        int amount = event.getItemAmount();
        if (amount <= 0 || !event.getItemType().isEdible() || !classes.is(player, CookClass.ID)) {
            return;
        }
        double chance = classes.bonus(player, "extra-cooked");
        int extra = 0;
        for (int i = 0; i < amount; i++) {
            if (ThreadLocalRandom.current().nextDouble() < chance) {
                extra++;
            }
        }
        if (extra > 0) {
            player.getInventory().addItem(new ItemStack(event.getItemType(), extra)).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
        classes.award(player, "cook", amount);
    }

    // --- The field --------------------------------------------------------------------------

    /** Right-click a ripe crop: it is broken like any block, so claims are asked, and planted again. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onReap(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND || block == null
                || !SEEDS.containsKey(block.getType()) || player.isSneaking() || player.getGameMode() == GameMode.CREATIVE
                || event.useInteractedBlock() == org.bukkit.event.Event.Result.DENY
                || !ripe(block.getBlockData()) || !classes.has(player, CookClass.ID, "reaper")) {
            return;
        }
        event.setCancelled(true);
        Material crop = block.getType();
        replanting.add(player.getUniqueId());
        boolean broken = player.breakBlock(block);
        // Still there: nothing dropped a seed to plant again.
        boolean seedless = replanting.remove(player.getUniqueId());
        if (broken && !seedless && block.getType().isAir()) {
            block.setType(crop);
        }
        player.swingMainHand();
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHarvest(BlockDropItemEvent event) {
        Player player = event.getPlayer();
        Material crop = event.getBlockState().getType();
        if (event.getItems().isEmpty() || !(SEEDS.containsKey(crop) || crop == Material.COCOA)
                || !ripe(event.getBlockState().getBlockData()) || !classes.is(player, CookClass.ID)) {
            return;
        }
        Material seed = SEEDS.get(crop);
        Item produce = event.getItems().stream().filter(item -> item.getItemStack().getType() != seed).findFirst()
                .orElse(event.getItems().getFirst());
        if (lucky(player)) {
            produce.setItemStack(produce.getItemStack().add());
        }
        if (seed != null && replanting.contains(player.getUniqueId())) {
            for (Item item : event.getItems()) {
                ItemStack stack = item.getItemStack();
                if (stack.getType() == seed) {
                    if (stack.getAmount() > 1) {
                        item.setItemStack(stack.subtract());
                    } else {
                        event.getItems().remove(item);
                    }
                    replanting.remove(player.getUniqueId());
                    break;
                }
            }
        }
        classes.award(player, "harvest");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPick(PlayerHarvestBlockEvent event) {
        Player player = event.getPlayer();
        if (event.getItemsHarvested().isEmpty() || !classes.is(player, CookClass.ID)) {
            return;
        }
        if (lucky(player)) {
            event.getItemsHarvested().getFirst().add();
        }
        classes.award(player, "harvest");
    }

    boolean lucky(Player player) {
        return ThreadLocalRandom.current().nextDouble() < classes.bonus(player, "extra-harvest");
    }

    private static boolean ripe(BlockData data) {
        return data instanceof Ageable crop && crop.getAge() == crop.getMaximumAge();
    }

    /** A whole number that averages to the value. */
    private static int rounded(double value) {
        int whole = (int) value;
        return whole + (ThreadLocalRandom.current().nextDouble() < value - whole ? 1 : 0);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        mealReady.remove(event.getPlayer().getUniqueId());
    }
}
