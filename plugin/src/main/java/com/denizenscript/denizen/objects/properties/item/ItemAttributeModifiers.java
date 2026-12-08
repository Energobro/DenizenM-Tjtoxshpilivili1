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
import org.bukkit.attribute.Attribute;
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
    // where each modifier is a MapTag containing keys 'key', 'name', 'amount', 'slot', 'operation', and 'id'.
    // For use as a mechanism, this is a SET operation, meaning pre-existing modifiers are removed.
    // For format details, refer to <@link language attribute modifiers>.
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
        Multimap<Attribute, AttributeModifier> metaMap = meta.getAttributeModifiers();
        return getAttributeModifiersFor(metaMap);
    }

    @Override
    public void setPropertyValue(MapTag param, Mechanism mechanism) {
        ItemMeta meta = getItemMeta();
        if (meta == null) {
            mechanism.echoError("Cannot apply attribute modifiers to air!");
            return;
        }
        Multimap<Attribute, AttributeModifier> metaMap = LinkedHashMultimap.create();
        for (Map.Entry<StringHolder, ObjectTag> mapEntry : param.entrySet()) {
            Attribute attr = Utilities.elementToEnumlike(new ElementTag(mapEntry.getKey().str), Attribute.class);
            if (attr == null) {
                mechanism.echoError("Invalid attribute name '" + mapEntry.getKey().str + "'");
                continue;
            }
            for (ObjectTag listValue : CoreUtilities.objectToList(mapEntry.getValue(), mechanism.context)) {
                MapTag map = listValue.asType(MapTag.class, mechanism.context);
                if (map == null) {
                    mechanism.echoError("Invalid attribute modifier map '" + listValue + "'");
                    continue;
                }
                metaMap.put(attr, EntityAttributeModifiers.modiferForMap(attr, map, mechanism.context));
            }
        }
        meta.setAttributeModifiers(metaMap);
        setItemMeta(meta);
    }

    @Override
    public String getPropertyId() {
        return "attribute_modifiers";
    }

    public static MapTag getAttributeModifiersFor(Multimap<Attribute, AttributeModifier> metaMap) {
        MapTag map = new MapTag();
        if (metaMap == null) {
            return map;
        }
        for (Attribute attribute : metaMap.keys()) {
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
        // Slot must be one of: HAND, OFF_HAND, FEET, LEGS, CHEST, HEAD, BODY, or SADDLE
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
        // -->
        PropertyParser.registerMechanism(ItemAttributeModifiers.class, MapTag.class, "add_attribute_modifiers", (prop, mechanism, param) -> {
            ItemMeta meta = prop.getItemMeta();
            if (meta == null) {
                mechanism.echoError("Cannot apply attribute modifiers to air!");
                return;
            }
            for (Map.Entry<StringHolder, ObjectTag> subValue : param.entrySet()) {
                Attribute attr = Utilities.elementToEnumlike(new ElementTag(subValue.getKey().str), Attribute.class);
                if (attr == null) {
                    mechanism.echoError("Invalid attribute name '" + subValue.getKey().str + "'");
                    continue;
                }
                for (ObjectTag listValue : CoreUtilities.objectToList(subValue.getValue(), mechanism.context)) {
                    MapTag map = listValue.asType(MapTag.class, mechanism.context);
                    if (map == null) {
                        mechanism.echoError("Invalid attribute modifier map '" + listValue + "'");
                        continue;
                    }
                    meta.addAttributeModifier(attr, EntityAttributeModifiers.modiferForMap(attr, map, mechanism.context));
                }
            }
            prop.setItemMeta(meta);
        });

        // <--[mechanism]
        // @object ItemTag
        // @name remove_attribute_modifiers
        // @input ListTag
        // @description
        // Removes attribute modifiers from an item. Specify a list of attribute names or modifier keys as input.
        // See also <@link language attribute modifiers>.
        // @tags
        // <ItemTag.attribute_modifiers>
        // -->
        PropertyParser.registerMechanism(ItemAttributeModifiers.class, ListTag.class, "remove_attribute_modifiers", (prop, mechanism, param) -> {
            ItemMeta meta = prop.getItemMeta();
            if (meta == null) {
                mechanism.echoError("Cannot remove attribute modifiers from air!");
                return;
            }
            ArrayList<String> inputList = new ArrayList<>(param);
            for (String toRemove : new ArrayList<>(inputList)) {
                Attribute attr = Utilities.elementToEnumlike(new ElementTag(toRemove), Attribute.class);
                if (attr != null) {
                    inputList.remove(toRemove);
                    meta.removeAttributeModifier(attr);
                }
            }
            for (String toRemove : inputList) {
                Multimap<Attribute, AttributeModifier> metaMap = meta.getAttributeModifiers();
                if (metaMap == null) {
                    break;
                }
                UUID id = null;
                NamespacedKey key = null;
                boolean is1_21 = NMSHandler.getVersion().isAtLeast(NMSVersion.v1_21);
                if (is1_21) {
                    key = Utilities.parseNamespacedKey(toRemove);
                }
                else {
                    id = UUID.fromString(toRemove);
                }
                for (Attribute attribute : metaMap.keys()) {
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
