package com.ucucraft.skills.smithing;

import com.ucucraft.skills.lang.LangManager;
import com.google.common.collect.Multimap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The single place that reads/writes a modifier on an item (PDC + attribute modifiers + name/lore). */
public final class ModifierService {

    private final Plugin plugin;
    private final LangManager lang;
    private final NamespacedKey idKey;
    private final NamespacedKey tierKey;
    private final NamespacedKey debuffKey;
    private final NamespacedKey rerollKey;
    private final NamespacedKey makerKey;
    private final NamespacedKey spearKey;
    private final NamespacedKey craftKey;
    private final NamespacedKey crafterKey;

    public ModifierService(Plugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
        this.idKey = new NamespacedKey(plugin, "modifier_id");
        this.tierKey = new NamespacedKey(plugin, "modifier_tier");
        this.debuffKey = new NamespacedKey(plugin, "modifier_debuff");
        this.rerollKey = new NamespacedKey(plugin, "reroll_count");
        this.makerKey = new NamespacedKey(plugin, "maker");
        this.spearKey = new NamespacedKey(plugin, "spear_base");
        this.craftKey = new NamespacedKey(plugin, "craft_bonus");
        this.crafterKey = new NamespacedKey(plugin, "crafter");
    }

    /** Applies (or replaces) a modifier on the item, updating attributes, name and lore, signed by its maker. */
    public void apply(ItemStack item, Modifier modifier, int tier, Player maker) {
        ModifierTier data = modifier.tier(tier);
        if (data == null) {
            return;
        }
        ItemMeta meta = item.getItemMeta();
        if (!item.isDataOverridden(DataComponentTypes.ATTRIBUTE_MODIFIERS)) {
            meta.setAttributeModifiers(item.getType().getDefaultAttributeModifiers());
        }
        removeOurAttributes(meta);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(idKey, PersistentDataType.STRING, modifier.id());
        pdc.set(tierKey, PersistentDataType.INTEGER, tier);
        pdc.set(debuffKey, PersistentDataType.BOOLEAN, !modifier.positive());

        expected(item, meta, data).forEach(e -> meta.addAttributeModifier(e.getKey(), e.getValue()));

        Component proxy = lang.parse(data.name(), Map.of()).decoration(TextDecoration.ITALIC, false);
        meta.displayName(proxy.append(Component.text(" "))
                .append(meta.hasItemName() ? meta.itemName() : Component.translatable(item.getType()))
                .decoration(TextDecoration.ITALIC, false));
        pdc.set(makerKey, PersistentDataType.STRING, maker.getUniqueId() + " " + maker.getName());
        List<Component> lore = new ArrayList<>();
        lore.add(lang.component("smithing.modifier-lore", Map.of("name", data.name(), "tier", stars(tier, modifier.maxTier()))));
        lore.addAll(effects(data));
        lore.add(lang.component("smithing.maker-lore", Map.of("player", maker.getName())));
        craftLine(pdc).ifPresent(lore::add);
        meta.lore(lore.stream().map(line -> line.decoration(TextDecoration.ITALIC, false)).toList());

        item.setItemMeta(meta);
        work(item, data.spear());
    }

    /**
     * Marks gear a blacksmith crafted: bonus is the share its damage, digging speed, protection and
     * durability are better by. It stays through every forge.
     */
    public void craft(ItemStack item, double bonus, Player smith) {
        ItemMeta meta = item.getItemMeta();
        if (!item.isDataOverridden(DataComponentTypes.ATTRIBUTE_MODIFIERS)) {
            meta.setAttributeModifiers(item.getType().getDefaultAttributeModifiers());
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(craftKey, PersistentDataType.DOUBLE, bonus);
        pdc.set(crafterKey, PersistentDataType.STRING, smith.getName());
        expected(item, meta, null).forEach(e -> meta.addAttributeModifier(e.getKey(), e.getValue()));
        if (meta instanceof Damageable worn) {
            int durability = worn.hasMaxDamage() ? worn.getMaxDamage() : item.getType().getMaxDurability();
            worn.setMaxDamage((int) Math.round(durability * (1 + bonus)));
        }
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        craftLine(pdc).ifPresent(line -> lore.add(line.decoration(TextDecoration.ITALIC, false)));
        meta.lore(lore);
        item.setItemMeta(meta);
    }

    public boolean isSmithMade(ItemStack item) {
        return read(item, craftKey, PersistentDataType.DOUBLE) != null;
    }

    private java.util.Optional<Component> craftLine(PersistentDataContainer pdc) {
        Double bonus = pdc.get(craftKey, PersistentDataType.DOUBLE);
        return bonus == null ? java.util.Optional.empty() : java.util.Optional.of(lang.component("smithing.craft-lore", Map.of(
                "value", number(bonus * 100), "player", pdc.getOrDefault(crafterKey, PersistentDataType.STRING, "?"))));
    }

    /**
     * A tool or weapon made into another material on the smithing table keeps the old material's numbers
     * once it has any of ours. This gives it the new material's own, with the work on top.
     */
    public boolean remake(ItemStack item) {
        Double bonus = read(item, craftKey, PersistentDataType.DOUBLE);
        String id = modifierId(item);
        GearType type = GearType.of(item.getType());
        if (bonus == null && id == null || type == null || type == GearType.ARMOR) return false;
        if (type == GearType.SPEAR) {
            item.resetData(DataComponentTypes.ATTACK_RANGE);
            item.resetData(DataComponentTypes.KINETIC_WEAPON);
        }
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().remove(spearKey);
        meta.setAttributeModifiers(item.getType().getDefaultAttributeModifiers());
        if (bonus != null && meta instanceof Damageable worn) {
            worn.setMaxDamage((int) Math.round(item.getType().getMaxDurability() * (1 + bonus)));
        }
        if (id != null && meta.hasDisplayName()) {
            // The name was written out as "<modifier> <item>"; its first part is the modifier's.
            Component shown = meta.displayName();
            if (shown.children().size() >= 2) {
                List<Component> parts = new ArrayList<>(shown.children());
                parts.set(parts.size() - 1, Component.translatable(item.getType()));
                meta.displayName(shown.children(parts));
            }
        }
        item.setItemMeta(meta);
        return true;
    }

    /** What the item's tooltip doesn't list by itself, one line each. */
    private List<Component> effects(ModifierTier data) {
        SpearWork work = data.spear();
        List<Component> lines = new ArrayList<>();
        if (work.reach() != 0) lines.add(lang.component("smithing.spear-reach", Map.of("value", number(work.reach()))));
        if (work.charge() != 0) lines.add(lang.component("smithing.spear-charge", Map.of("value", number(work.charge() * 100))));
        if (work.ready() != 0) lines.add(lang.component("smithing.spear-ready", Map.of("value", number(work.ready() / 20.0))));
        if (data.work().wear() != 0) lines.add(lang.component("smithing.work-wear", Map.of("value", number(data.work().wear() * 100))));
        if (data.work().bounty() != 0) lines.add(lang.component("smithing.work-bounty", Map.of("value", number(data.work().bounty() * 100))));
        return lines;
    }

    static String number(double value) {
        return new java.math.BigDecimal(value).setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    /** Sets a spear's own numbers to its first ones plus the work. Returns whether anything changed. */
    private boolean work(ItemStack item, SpearWork work) {
        SpearWork.Base now = SpearWork.Base.of(item);
        if (now == null) return false;
        String kept = read(item, spearKey, PersistentDataType.STRING);
        if (kept == null && work.equals(SpearWork.NONE)) return false;
        SpearWork.Base base = kept == null ? now : SpearWork.Base.parse(kept);
        SpearWork.Base next = base.with(work);
        if (kept == null) {
            ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(spearKey, PersistentDataType.STRING, base.text());
            item.setItemMeta(meta);
        }
        if (next.equals(now)) return false;
        next.write(item);
        return true;
    }

    /**
     * Gives an item the current numbers of the modifier it carries. Its stars, forges, name and lore
     * stay as they are. Returns whether anything changed; a modifier that no longer exists is left alone.
     */
    public boolean refresh(ItemStack item, ModifierRegistry registry) {
        String id = modifierId(item);
        Modifier modifier = registry.get(id);
        ModifierTier data = modifier == null ? null : modifier.tier(modifierTier(item));
        if (data == null && (id != null || !isSmithMade(item))) {
            return false;
        }
        boolean reworked = data != null && work(item, data.spear());
        ItemMeta meta = item.getItemMeta();
        var expected = expected(item, meta, data);
        if (java.util.Set.copyOf(ourAttributes(meta)).equals(java.util.Set.copyOf(expected))) {
            return reworked;
        }
        if (!item.isDataOverridden(DataComponentTypes.ATTRIBUTE_MODIFIERS)) {
            meta.setAttributeModifiers(item.getType().getDefaultAttributeModifiers());
        }
        removeOurAttributes(meta);
        expected.forEach(e -> meta.addAttributeModifier(e.getKey(), e.getValue()));
        item.setItemMeta(meta);
        return true;
    }

    /** Every attribute modifier of ours the item should carry: its modifier's (data may be null) and its maker's bonus. */
    private List<Map.Entry<Attribute, AttributeModifier>> expected(ItemStack item, ItemMeta meta, ModifierTier data) {
        EquipmentSlotGroup slot = GearType.slotOf(item.getType());
        List<Map.Entry<Attribute, AttributeModifier>> out = new ArrayList<>();
        if (data != null) attributes(data, slot).forEach((attribute, modifier) -> out.add(Map.entry(attribute, modifier)));
        Double bonus = meta.getPersistentDataContainer().get(craftKey, PersistentDataType.DOUBLE);
        if (bonus == null) return out;
        craftBonus(GearType.of(item.getType()), item.getType().name().endsWith("_AXE"), bonus,
                attribute -> own(item, meta, attribute)).forEach((attribute, amount) -> out.add(Map.entry(attribute, new AttributeModifier(
                new NamespacedKey(plugin, "craft_" + attribute.getKey().getKey() + "_" + slot), amount,
                AttributeModifier.Operation.ADD_NUMBER, slot))));
        return out;
    }

    /** The maker's bonus in numbers; own gives what the item itself adds to an attribute. */
    static Map<Attribute, Double> craftBonus(GearType type, boolean axe, double bonus, java.util.function.ToDoubleFunction<Attribute> own) {
        Map<Attribute, Double> out = new HashMap<>();
        if (type == GearType.WEAPON || type == GearType.SPEAR || axe) {
            // A hand deals 1 by itself, and the tooltip counts it in.
            out.put(Attribute.ATTACK_DAMAGE, bonus * (1 + own.applyAsDouble(Attribute.ATTACK_DAMAGE)));
        }
        if (type == GearType.TOOL) out.put(Attribute.BLOCK_BREAK_SPEED, bonus);
        if (type == GearType.ARMOR) {
            out.put(Attribute.ARMOR, bonus * own.applyAsDouble(Attribute.ARMOR));
            out.put(Attribute.ARMOR_TOUGHNESS, bonus * own.applyAsDouble(Attribute.ARMOR_TOUGHNESS));
        }
        out.replaceAll((attribute, amount) -> Math.round(amount * 1000) / 1000.0);
        out.values().removeIf(amount -> amount <= 0);
        return out;
    }

    /** What the item adds to an attribute without our work. */
    private double own(ItemStack item, ItemMeta meta, Attribute attribute) {
        Multimap<Attribute, AttributeModifier> all = meta.hasAttributeModifiers() ? meta.getAttributeModifiers()
                : item.getType().getDefaultAttributeModifiers();
        return all.get(attribute).stream().filter(m -> !ours(m) && m.getOperation() == AttributeModifier.Operation.ADD_NUMBER)
                .mapToDouble(AttributeModifier::getAmount).sum();
    }

    /**
     * The tier's modifiers for an item worn or held in that slot. The slot is part of the key: a player
     * has one modifier per key and attribute, so pieces sharing a key would replace each other's bonus.
     */
    private Map<Attribute, AttributeModifier> attributes(ModifierTier data, EquipmentSlotGroup slot) {
        Map<Attribute, AttributeModifier> modifiers = new HashMap<>();
        data.attributes().forEach((attribute, amount) -> modifiers.put(attribute, new AttributeModifier(
                new NamespacedKey(plugin, modifierKey(attribute.getKey().getKey(), slot)),
                amount, AttributeModifier.Operation.ADD_NUMBER, slot)));
        return modifiers;
    }

    static String modifierKey(String attribute, EquipmentSlotGroup slot) {
        return "mod_" + attribute + "_" + slot;
    }

    /** Strips any modifier from the item, reverting attributes, name and lore. */
    public void clearModifier(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        removeOurAttributes(meta);
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.remove(idKey);
        pdc.remove(tierKey);
        pdc.remove(debuffKey);
        pdc.remove(makerKey);
        meta.displayName(null);
        meta.lore(craftLine(pdc).map(line -> List.of(line.decoration(TextDecoration.ITALIC, false))).orElse(null));
        expected(item, meta, null).forEach(e -> meta.addAttributeModifier(e.getKey(), e.getValue()));
        item.setItemMeta(meta);
        work(item, SpearWork.NONE);
    }

    public boolean hasModifier(ItemStack item) {
        return read(item, idKey, PersistentDataType.STRING) != null;
    }

    /** The stored modifier id, or null if the item carries none. */
    public String modifierId(ItemStack item) {
        return read(item, idKey, PersistentDataType.STRING);
    }

    /** The stored modifier tier, or 0 if the item carries none. */
    public int modifierTier(ItemStack item) {
        Integer tier = read(item, tierKey, PersistentDataType.INTEGER);
        return tier == null ? 0 : tier;
    }

    public boolean isDebuff(ItemStack item) {
        Boolean debuff = read(item, debuffKey, PersistentDataType.BOOLEAN);
        return debuff != null && debuff;
    }

    public int rerollCount(ItemStack item) {
        Integer count = read(item, rerollKey, PersistentDataType.INTEGER);
        return count == null ? 0 : count;
    }

    public void incrementReroll(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(rerollKey, PersistentDataType.INTEGER, rerollCount(item) + 1);
        item.setItemMeta(meta);
    }

    private <T, Z> Z read(ItemStack item, NamespacedKey key, PersistentDataType<T, Z> type) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(key, type);
    }

    private List<Map.Entry<Attribute, AttributeModifier>> ourAttributes(ItemMeta meta) {
        Multimap<Attribute, AttributeModifier> modifiers = meta.getAttributeModifiers();
        if (modifiers == null) {
            return List.of();
        }
        return modifiers.entries().stream()
                .filter(e -> ours(e.getValue()))
                .map(e -> Map.entry(e.getKey(), e.getValue())).toList();
    }

    private boolean ours(AttributeModifier modifier) {
        NamespacedKey key = modifier.getKey();
        return key.getNamespace().equals(idKey.getNamespace()) && (key.getKey().startsWith("mod_") || key.getKey().startsWith("craft_"));
    }

    private void removeOurAttributes(ItemMeta meta) {
        for (Map.Entry<Attribute, AttributeModifier> e : ourAttributes(meta)) {
            meta.removeAttributeModifier(e.getKey(), e.getValue());
        }
    }

    private static String stars(int tier, int maxTier) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < maxTier; i++) {
            sb.append(i < tier ? '★' : '☆');
        }
        return sb.toString();
    }
}
