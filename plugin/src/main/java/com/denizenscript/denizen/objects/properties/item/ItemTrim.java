package com.denizenscript.denizen.objects.properties.item;

import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import org.bukkit.Registry;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;

public class ItemTrim extends ItemProperty<MapTag> {

    // <--[property]
    // @object ItemTag
    // @name trim
    // @input MapTag
    // @description
    // An armor item's trim.
    // Allowed keys: material, pattern.
    // Valid material values can be found here: <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/inventory/meta/trim/TrimMaterial.html>
    // Valid pattern values can be found here: <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/inventory/meta/trim/TrimPattern.html>
    // Valid values also include ones added by datapacks, plugins, etc. as a namespaced key.
    // For the mechanism, if an item already has a trim, you can omit either material or pattern to keep the original data while also changing the other option.
    // For example, if you only want to change the pattern and not the material, you can omit the material, and it will use the already existing material.
    // @mechanism
    // To remove the trim provide no input.
    //
    // @tag-example
    // # Narrate the trim pattern and material on the armor item the player is holding.
    // - if <player.item_in_hand.trim.exists>:
    //     - narrate "Trim: <player.item_in_hand.trim.get[pattern]> (<player.item_in_hand.trim.get[material]>)"
    //
    // @mechanism-example
    // # Give the player a diamond chestplate with a gold sentry armor trim.
    // - give <item[diamond_chestplate].with[trim=<map[material=gold;pattern=sentry]>]>
    // -->

    public static boolean describes(ItemTag item) {
        return item.getItemMeta() instanceof ArmorMeta;
    }

    @Override
    public MapTag getPropertyValue() {
        ArmorTrim currentTrim = ((ArmorMeta) getItemMeta()).getTrim();
        if (currentTrim == null) {
            return null;
        }
        MapTag map = new MapTag();
        map.putObject("material", new ElementTag(Utilities.namespacedKeyToString(currentTrim.getMaterial().getKey()), true));
        map.putObject("pattern", new ElementTag(Utilities.namespacedKeyToString(currentTrim.getPattern().getKey()), true));
        return map;
    }

    @Override
    public boolean isDefaultValue(MapTag map) {
        return map.isEmpty();
    }

    @Override
    public String getPropertyId() {
        return "trim";
    }

    @Override
    public void setPropertyValue(MapTag map, Mechanism mechanism) {
        ArmorMeta meta = (ArmorMeta) getItemMeta();
        ArmorTrim newTrim;
        if (map == null) {
            newTrim = null;
        }
        else {
            ElementTag mat = map.getElement("material");
            ElementTag pat = map.getElement("pattern");
            ArmorTrim currentTrim = meta.getTrim();
            if (mat == null && currentTrim == null) {
                mechanism.echoError("The armor piece must have a material already if you want to omit it!");
                return;
            }
            if (pat == null && currentTrim == null) {
                mechanism.echoError("The armor piece must have a pattern already if you want to omit it!");
                return;
            }
            TrimMaterial material;
            if (mat == null) {
                material = currentTrim.getMaterial();
            }
            else {
                try {
                    material = Registry.TRIM_MATERIAL.get(Utilities.parseNamespacedKey(mat.asString()));
                }
                catch (IllegalArgumentException ex) {
                    material = null;
                }
            }
            if (material == null) {
                mechanism.echoError("Invalid trim material '" + mat + "'.");
                return;
            }
            TrimPattern pattern;
            if (pat == null) {
                pattern = currentTrim.getPattern();
            }
            else {
                try {
                    pattern = Registry.TRIM_PATTERN.get(Utilities.parseNamespacedKey(pat.asString()));
                }
                catch (IllegalArgumentException ex) {
                    pattern = null;
                }
            }
            if (pattern == null) {
                mechanism.echoError("Invalid trim pattern '" + pat + "'.");
                return;
            }
            newTrim = new ArmorTrim(material, pattern);
        }
        meta.setTrim(newTrim);
        setItemMeta(meta);
    }

    public static void register() {
        autoRegisterNullable("trim", ItemTrim.class, MapTag.class, false);
    }
}
