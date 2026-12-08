package com.denizenscript.denizen.objects.properties.item;

import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizencore.objects.core.ElementTag;

public class ItemCustomModel {

    public static void register() {

        // <--[tag]
        // @attribute <ItemTag.has_custom_model_data>
        // @returns ElementTag(Boolean)
        // @mechanism ItemTag.custom_model_data
        // @group properties
        // @description
        // Returns whether the item has custom model data set on it.
        // See also <@link tag ItemTag.custom_model_data>.
        // -->
        ItemTag.tagProcessor.registerTag(ElementTag.class, "has_custom_model_data", (attribute, object) -> {
            return new ElementTag(!object.getBukkitMaterial().isAir() && object.getItemMeta().hasCustomModelDataComponent());
        });
    }
}
