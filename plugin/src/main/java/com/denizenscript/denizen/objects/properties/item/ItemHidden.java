package com.denizenscript.denizen.objects.properties.item;

import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.properties.Property;
import com.denizenscript.denizencore.tags.Attribute;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.ItemMeta;

public class ItemHidden implements Property {

    private static ItemFlag resolveHideItemDataFlag() {
        try {
            return ItemFlag.valueOf("HIDE_ADDITIONAL_TOOLTIP");
        }
        catch (IllegalArgumentException ex) {
            return ItemFlag.valueOf("HIDE_POTION_EFFECTS");
        }
    }

    public static final ItemFlag HIDE_ITEM_DATA_FLAG = resolveHideItemDataFlag();

    public static boolean describes(ObjectTag item) {
        // All items can have hides
        return item instanceof ItemTag && ((ItemTag) item).getBukkitMaterial() != Material.AIR;
    }

    public static ItemHidden getFrom(ObjectTag _item) {
        if (!describes(_item)) {
            return null;
        }
        else {
            return new ItemHidden((ItemTag) _item);
        }
    }

    public static final String[] handledTags = new String[] {
            "flags", "hides"
    };

    public static final String[] handledMechs = new String[] {
            "flags", "hides"
    };

    public ItemHidden(ItemTag _item) {
        item = _item;
    }

    @Deprecated
    public ListTag flags() {
        ListTag output = new ListTag();
        if (item.getItemMeta() == null) {
            return output;
        }
        for (ItemFlag flag : item.getItemMeta().getItemFlags()) {
            output.add(flag.name());
        }
        return output;
    }

    public ListTag hides() {
        ListTag output = new ListTag();
        if (item.getItemMeta() == null) {
            return output;
        }
        for (ItemFlag flag : item.getItemMeta().getItemFlags()) {
            if (flag == HIDE_ITEM_DATA_FLAG) {
                output.add("ITEM_DATA");
            }
            else {
                output.add(flag.name().substring("HIDE_".length()));
            }
        }
        return output;
    }

    ItemTag item;

    @Override
    public ObjectTag getObjectAttribute(Attribute attribute) {

        if (attribute == null) {
            return null;
        }

        // <--[tag]
        // @attribute <ItemTag.hides>
        // @returns ListTag
        // @mechanism ItemTag.hides
        // @group properties
        // @description
        // Returns a list of item data types to be hidden from view on this item.
        // Valid hide types include: ATTRIBUTES, DESTROYS, ENCHANTS, PLACED_ON, ITEM_DATA, UNBREAKABLE, and DYE
        // ITEM_DATA hides potion effects, banner patterns, etc.
        //
        // @example
        // # Narrates the tooltip sections hidden on the player's held item.
        // - narrate <player.item_in_hand.hides>
        // -->
        if (attribute.startsWith("hides")) {
            return hides().getObjectAttribute(attribute.fulfill(1));
        }
        if (attribute.startsWith("flags")) {
            BukkitImplDeprecations.itemFlagsProperty.warn(attribute.context);
            return flags().getObjectAttribute(attribute.fulfill(1));
        }

        return null;
    }

    @Override
    public String getPropertyString() {
        ListTag hidden = hides();
        if (hidden.size() > 0) {
            if (hidden.size() == ItemFlag.values().length) {
                return "ALL";
            }
            return hidden.identify();
        }
        else {
            return null;
        }
    }

    @Override
    public String getPropertyId() {
        return "hides";
    }

    @Override
    public void adjust(Mechanism mechanism) {

        // <--[mechanism]
        // @object ItemTag
        // @name hides
        // @input ListTag
        // @description
        // Sets the item's list of data types to hide.
        // Valid hide types include: ATTRIBUTES, DESTROYS, ENCHANTS, PLACED_ON, ITEM_DATA, UNBREAKABLE, DYE, or ALL.
        // ITEM_DATA hides potion effects, banner patterns, etc.
        // Use "ALL" to automatically hide all hideable item data.
        // @tags
        // <ItemTag.hides>
        //
        // @example
        // # Hide enchantment and attribute lines from the tooltip of the player's held item.
        // - inventory adjust slot:hand hides:<list[ENCHANTS|ATTRIBUTES]>
        // -->
        if (mechanism.matches("flags") || mechanism.matches("hides")) {
            if (mechanism.matches("flags")) {
                BukkitImplDeprecations.itemFlagsProperty.warn(mechanism.context);
            }
            ItemMeta meta = item.getItemMeta();
            if (meta == null) {
                return;
            }
            meta.removeItemFlags(ItemFlag.values());
            ListTag new_hides = mechanism.valueAsType(ListTag.class);
            for (String str : new_hides) {
                str = str.toUpperCase();
                if (!str.startsWith("HIDE_")) {
                    str = "HIDE_" + str;
                }
                if (str.equals("HIDE_ALL")) {
                    meta.addItemFlags(ItemFlag.values());
                }
                else if (str.equals("HIDE_ITEM_DATA") || str.equals("HIDE_POTION_EFFECTS") || str.equals("HIDE_ADDITIONAL_TOOLTIP")) {
                    meta.addItemFlags(HIDE_ITEM_DATA_FLAG);
                }
                else {
                    try {
                        meta.addItemFlags(ItemFlag.valueOf(str));
                    }
                    catch (IllegalArgumentException ex) {
                        mechanism.echoError("Invalid hide type '" + str + "'.");
                    }
                }
            }
            item.setItemMeta(meta);
        }

    }
}
