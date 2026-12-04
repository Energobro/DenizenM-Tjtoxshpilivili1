package com.denizenscript.denizen.objects.properties.item;

import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.NMSVersion;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.properties.entity.EntityAttributeModifiers;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.denizenscript.denizencore.objects.properties.PropertyParser;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.text.StringHolder;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;

public class ItemAttributeModifiers extends ItemProperty<MapTag> {

    // <--[property]
    // @object ItemTag
    // @name attribute_modifiers
    // @input MapTag
    // @description
    // Controls the attribute modifiers of an item, with key as the attribute name and value as a list of modifiers,
    // where each modifier is a MapTag containing keys 'name', 'amount', 'slot', 'operation', and 'id'.
    // For use as a mechanism, this is a SET operation, meaning pre-existing modifiers are removed.
    // For format details, refer to <@link language attribute modifiers>.
    //
    // @tag-example
    // # Narrates the custom attribute modifiers on the item in the player's hand.
    // - narrate <player.item_in_hand.attribute_modifiers>
    //
    // @mechanism-example
    // # Sets a +10 attack damage attribute modifier on the item in the player's hand, replacing existing modifiers.
    // - definemap attributes:
    //     attack_damage:
    //         1:
    //             key: my_project:bonus_damage
    //             operation: ADD_NUMBER
    //             amount: 10
    //             slot: mainhand
    // - inventory adjust slot:hand attribute_modifiers:<[attributes]>
    // -->

    public static boolean describes(ItemTag item) {
        return true;
    }

    @Override
    public boolean isDefaultValue(MapTag map) {
        return map.isEmpty();
    }

    @Override
    public MapTag getPropertyValue() {
        ItemMeta meta = getItemMeta();
        if (meta == null) {
            return null;
        }
        Multimap<org.bukkit.attribute.Attribute, AttributeModifier> metaMap = meta.getAttributeModifiers();
        return getAttributeModifiersFor(metaMap);
    }

    @Override
    public void setPropertyValue(MapTag param, Mechanism mechanism) {
        ItemMeta meta = getItemMeta();
        if (meta == null) {
            return;
        }
        Multimap<org.bukkit.attribute.Attribute, AttributeModifier> metaMap = LinkedHashMultimap.create();
        for (Map.Entry<StringHolder, ObjectTag> mapEntry : param.entrySet()) {
            org.bukkit.attribute.Attribute attr = Utilities.elementToRequiredEnumLike(new ElementTag(mapEntry.getKey().str), org.bukkit.attribute.Attribute.class, mechanism);
            if (attr == null) {
                continue;
            }
            for (ObjectTag listValue : CoreUtilities.objectToList(mapEntry.getValue(), mechanism.context)) {
                AttributeModifier modifier = EntityAttributeModifiers.modiferForMap(attr, listValue.asType(MapTag.class, mechanism.context), mechanism.context);
                if (modifier != null) {
                    metaMap.put(attr, modifier);
                }
            }
        }
        meta.setAttributeModifiers(metaMap);
        setItemMeta(meta);
    }

    @Override
    public String getPropertyId() {
        return "attribute_modifiers";
    }

    public static MapTag getAttributeModifiersFor(Multimap<org.bukkit.attribute.Attribute, AttributeModifier> metaMap) {
        MapTag map = new MapTag();
        if (metaMap == null) {
            return map;
        }
        for (org.bukkit.attribute.Attribute attribute : metaMap.keys()) {
            Collection<AttributeModifier> modifiers = metaMap.get(attribute);
            if (modifiers.isEmpty()) {
                continue;
            }
            ListTag subList = new ListTag();
            for (AttributeModifier modifier : modifiers) {
                subList.addObject(EntityAttributeModifiers.mapify(modifier));
            }
            map.putObject(attribute.name(), subList);
        }
        return map;
    }

    public static void register() {
        autoRegister("attribute_modifiers", ItemAttributeModifiers.class, MapTag.class, false);

        // <--[tag]
        // @attribute <ItemTag.default_attribute_modifiers[<slot>]>
        // @returns MapTag
        // @group properties
        // @description
        // Returns a map of all default attribute modifiers on the item based purely on its material type, for the given slot,
        // in the same format as <@link tag ItemTag.attribute_modifiers>
        // Slot must be one of: HAND, OFF_HAND, FEET, LEGS, CHEST, or HEAD
        //
        // @example
        // # Narrates the default attribute modifiers of a diamond sword when held in the main hand.
        // - narrate <item[diamond_sword].default_attribute_modifiers[hand]>
        // -->
        PropertyParser.registerTag(ItemAttributeModifiers.class, MapTag.class, "default_attribute_modifiers", (attribute, prop) -> {
            if (!attribute.hasParam() || !NMSHandler.getVersion().isAtLeast(NMSVersion.v1_18)) {
                return null;
            }
            EquipmentSlot slot = attribute.getParamElement().asEnum(EquipmentSlot.class);
            if (slot == null) {
                attribute.echoError("Invalid slot specified: " + attribute.getParam());
                return null;
            }
            return getAttributeModifiersFor(prop.getMaterial().getDefaultAttributeModifiers(slot));
        });

        // <--[mechanism]
        // @object ItemTag
        // @name add_attribute_modifiers
        // @input MapTag
        // @description
        // Adds attribute modifiers to an item without altering existing modifiers.
        // For input format details, refer to <@link language attribute modifiers>.
        // @tags
        // <ItemTag.attribute_modifiers>
        //
        // @example
        // # Adds a +20 max health attribute modifier to the player's helmet.
        // - definemap attributes:
        //     max_health:
        //         1:
        //             key: my_project:add_health
        //             operation: ADD_NUMBER
        //             amount: 20
        //             slot: head
        // - inventory adjust slot:head add_attribute_modifiers:<[attributes]>
        // -->
        PropertyParser.registerMechanism(ItemAttributeModifiers.class, MapTag.class, "add_attribute_modifiers", (prop, mechanism, param) -> {
            ItemMeta meta = prop.getItemMeta();
            if (meta == null) {
                return;
            }
            for (Map.Entry<StringHolder, ObjectTag> subValue : param.entrySet()) {
                org.bukkit.attribute.Attribute attr = Utilities.elementToRequiredEnumLike(new ElementTag(subValue.getKey().str), org.bukkit.attribute.Attribute.class, mechanism);
                if (attr == null) {
                    continue;
                }
                for (ObjectTag listValue : CoreUtilities.objectToList(subValue.getValue(), mechanism.context)) {
                    AttributeModifier modifier = EntityAttributeModifiers.modiferForMap(attr, listValue.asType(MapTag.class, mechanism.context), mechanism.context);
                    if (modifier != null) {
                        try {
                            meta.addAttributeModifier(attr, modifier);
                        }
                        catch (IllegalArgumentException ex) {
                            if (!"Modifier is already applied on this attribute!".equals(ex.getMessage())) {
                                mechanism.echoError("Cannot add attribute modifier: " + ex.getMessage());
                            }
                            else if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_21)) {
                                mechanism.echoError("Cannot add attribute with key '" + modifier.getKey() + "' as the item already has a modifier with the same key.");
                            }
                            else {
                                mechanism.echoError("Cannot add attribute with ID '" + modifier.getUniqueId() + "' as the item already has a modifier with the same ID.");
                            }
                        }
                    }
                }
            }
            prop.setItemMeta(meta);
        });

        // <--[mechanism]
        // @object ItemTag
        // @name remove_attribute_modifiers
        // @input ListTag
        // @description
        // Removes attribute modifiers from an item. Specify a list of attribute names or modifier keys (UUIDs on versions below MC 1.21) as input.
        // See also <@link language attribute modifiers>.
        // @tags
        // <ItemTag.attribute_modifiers>
        //
        // @example
        // # Removes all attack_damage modifiers from the item in the player's hand.
        // - inventory adjust slot:hand remove_attribute_modifiers:attack_damage
        // -->
        PropertyParser.registerMechanism(ItemAttributeModifiers.class, ListTag.class, "remove_attribute_modifiers", (prop, mechanism, param) -> {
            ItemMeta meta = prop.getItemMeta();
            if (meta == null) {
                return;
            }
            ArrayList<String> inputList = new ArrayList<>(param);
            for (String toRemove : new ArrayList<>(inputList)) {
                org.bukkit.attribute.Attribute attr = Utilities.elementToEnumlike(new ElementTag(toRemove), org.bukkit.attribute.Attribute.class, false);
                if (attr != null) {
                    inputList.remove(toRemove);
                    meta.removeAttributeModifier(attr);
                }
            }
            Multimap<org.bukkit.attribute.Attribute, AttributeModifier> metaMap = meta.getAttributeModifiers();
            if (metaMap == null || metaMap.isEmpty()) {
                prop.setItemMeta(meta);
                return;
            }
            for (String toRemove : inputList) {
                UUID id = null;
                NamespacedKey key = null;
                boolean is1_21 = NMSHandler.getVersion().isAtLeast(NMSVersion.v1_21);
                if (is1_21) {
                    try {
                        key = Utilities.parseNamespacedKey(toRemove);
                    }
                    catch (IllegalArgumentException ex) {
                        mechanism.echoError("Invalid attribute modifier key '" + toRemove + "'.");
                        continue;
                    }
                }
                else {
                    id = UUID.fromString(toRemove);
                }
                for (org.bukkit.attribute.Attribute attribute : metaMap.keySet()) {
                    for (AttributeModifier modifer : metaMap.get(attribute)) {
                        if (is1_21 ? modifer.getKey().equals(key) : modifer.getUniqueId().equals(id)) {
                            meta.removeAttributeModifier(attribute, modifer);
                            break;
                        }
                    }
                }
            }
            prop.setItemMeta(meta);
        });
    }
}
