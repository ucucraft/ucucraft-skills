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
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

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

    public ModifierService(Plugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
        this.idKey = new NamespacedKey(plugin, "modifier_id");
        this.tierKey = new NamespacedKey(plugin, "modifier_tier");
        this.debuffKey = new NamespacedKey(plugin, "modifier_debuff");
        this.rerollKey = new NamespacedKey(plugin, "reroll_count");
        this.makerKey = new NamespacedKey(plugin, "maker");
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

        attributes(data, GearType.slotOf(item.getType())).forEach(meta::addAttributeModifier);

        Component proxy = lang.parse(data.name(), Map.of()).decoration(TextDecoration.ITALIC, false);
        meta.displayName(proxy.append(Component.text(" "))
                .append(Component.translatable(item.getType()))
                .decoration(TextDecoration.ITALIC, false));
        pdc.set(makerKey, PersistentDataType.STRING, maker.getUniqueId() + " " + maker.getName());
        meta.lore(List.of(lang.component("smithing.modifier-lore", Map.of(
                "name", data.name(),
                "tier", stars(tier, modifier.maxTier())))
                .decoration(TextDecoration.ITALIC, false),
                lang.component("smithing.maker-lore", Map.of("player", maker.getName()))
                        .decoration(TextDecoration.ITALIC, false)));

        item.setItemMeta(meta);
    }

    /**
     * Gives an item the current numbers of the modifier it carries. Its stars, forges, name and lore
     * stay as they are. Returns whether anything changed; a modifier that no longer exists is left alone.
     */
    public boolean refresh(ItemStack item, ModifierRegistry registry) {
        Modifier modifier = registry.get(modifierId(item));
        ModifierTier data = modifier == null ? null : modifier.tier(modifierTier(item));
        if (data == null) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        Map<Attribute, AttributeModifier> now = new HashMap<>();
        for (Map.Entry<Attribute, AttributeModifier> e : ourAttributes(meta)) {
            now.put(e.getKey(), e.getValue());
        }
        if (now.equals(attributes(data, GearType.slotOf(item.getType())))) {
            return false;
        }
        if (!item.isDataOverridden(DataComponentTypes.ATTRIBUTE_MODIFIERS)) {
            meta.setAttributeModifiers(item.getType().getDefaultAttributeModifiers());
        }
        removeOurAttributes(meta);
        attributes(data, GearType.slotOf(item.getType())).forEach(meta::addAttributeModifier);
        item.setItemMeta(meta);
        return true;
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
        meta.lore(null);
        item.setItemMeta(meta);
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
        String namespace = plugin.getName().toLowerCase(java.util.Locale.ROOT);
        return modifiers.entries().stream()
                .filter(e -> e.getValue().getKey().getNamespace().equals(namespace)
                        && e.getValue().getKey().getKey().startsWith("mod_"))
                .map(e -> Map.entry(e.getKey(), e.getValue())).toList();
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
