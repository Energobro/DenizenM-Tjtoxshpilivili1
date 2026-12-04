package com.denizenscript.denizen.paper.datacomponents;

import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ColorTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import org.bukkit.Color;

public class CustomModelDataAdapter extends DataComponentAdapter.Valued<ObjectTag, CustomModelData> {

    // <--[property]
    // @object ItemTag
    // @name custom_model_data
    // @input MapTag
    // @description
    // Controls the custom model data component of the item.
    // The map can include keys:
    // - "floats", ListTag of ElementTag(Decimal) - float values for range_dispatch model type.
    // - "strings", ListTag of ElementTag - string values for select model type.
    // - "flags", ListTag of ElementTag(Boolean) - boolean values for condition model type.
    // - "colors", ListTag of ColorTag - RGB color values for model tints.
    // Alternatively, provide a single number to set only a float value (legacy behavior).
    // @mechanism
    // Provide no input to reset the item to its default value.
    //
    // @tag-example
    // # Narrates the custom model data map of the player's held item.
    // - narrate <player.item_in_hand.custom_model_data>
    //
    // @mechanism-example
    // # Sets custom model data floats and strings on the player's held item.
    // - inventory adjust slot:hand custom_model_data:<map[floats=<list[1001]>;strings=<list[ruby_sword]>]>
    // -->

    public CustomModelDataAdapter() {
        super(ObjectTag.class, DataComponentTypes.CUSTOM_MODEL_DATA, "custom_model_data");
    }

    @Override
    public ObjectTag toDenizen(CustomModelData value) {
        MapTag map = new MapTag();
        if (!value.floats().isEmpty()) {
            ListTag floats = new ListTag();
            for (float f : value.floats()) {
                floats.addObject(new ElementTag(f));
            }
            map.putObject("floats", floats);
        }
        if (!value.strings().isEmpty()) {
            ListTag strings = new ListTag();
            for (String s : value.strings()) {
                strings.addObject(new ElementTag(s));
            }
            map.putObject("strings", strings);
        }
        if (!value.flags().isEmpty()) {
            ListTag flags = new ListTag();
            for (boolean b : value.flags()) {
                flags.addObject(new ElementTag(b));
            }
            map.putObject("flags", flags);
        }
        if (!value.colors().isEmpty()) {
            ListTag colors = new ListTag();
            for (Color c : value.colors()) {
                colors.addObject(ColorTag.fromRGB(c.asRGB()));
            }
            map.putObject("colors", colors);
        }
        return map;
    }

    @Override
    public CustomModelData fromDenizen(ObjectTag value, Mechanism mechanism) {
        CustomModelData.Builder builder = CustomModelData.customModelData();
        if (value instanceof ElementTag el && el.isFloat()) {
            builder.addFloat(el.asFloat());
            return builder.build();
        }

        MapTag map = value instanceof MapTag m ? m : MapTag.valueOf(value.toString(), mechanism.context);
        if (map == null) {
            mechanism.echoError("Invalid custom_model_data value - must be a number or a MapTag.");
            return null;
        }
        if (map.containsKey("floats")) {
            ListTag floats = map.getObject("floats").asType(ListTag.class, mechanism.context);
            if (floats != null) {
                for (String entry : floats) {
                    ElementTag el = new ElementTag(entry);
                    if (el.isFloat()) {
                        builder.addFloat(el.asFloat());
                    }
                    else {
                        mechanism.echoError("Invalid float in custom_model_data floats: " + entry);
                    }
                }
            }
        }

        if (map.containsKey("strings")) {
            ListTag strings = map.getObject("strings").asType(ListTag.class, mechanism.context);
            if (strings != null) {
                for (String entry : strings) {
                    builder.addString(entry);
                }
            }
        }

        if (map.containsKey("flags")) {
            ListTag flags = map.getObject("flags").asType(ListTag.class, mechanism.context);
            if (flags != null) {
                for (String entry : flags) {
                    ElementTag el = new ElementTag(entry);
                    if (el.isBoolean()) {
                        builder.addFlag(el.asBoolean());
                    }
                    else {
                        mechanism.echoError("Invalid boolean in custom_model_data flags: " + entry);
                    }
                }
            }
        }

        if (map.containsKey("colors")) {
            ListTag colors = map.getObject("colors").asType(ListTag.class, mechanism.context);
            if (colors != null) {
                for (String entry : colors) {
                    ColorTag color = ColorTag.valueOf(entry, mechanism.context);
                    if (color != null) {
                        builder.addColor(Color.fromRGB(color.asRGB()));
                    }
                    else {
                        mechanism.echoError("Invalid color in custom_model_data colors: " + entry);
                    }
                }
            }
        }
        return builder.build();
    }
}