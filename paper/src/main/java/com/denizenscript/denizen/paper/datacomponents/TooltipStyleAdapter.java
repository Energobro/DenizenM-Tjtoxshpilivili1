package com.denizenscript.denizen.paper.datacomponents;

import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.key.Key;

public class TooltipStyleAdapter extends DataComponentAdapter.Valued<ElementTag, Key> {

    // <--[property]
    // @object ItemTag
    // @name tooltip_style
    // @input ElementTag
    // @description
    // Controls the namespaced key of the tooltip style (background and frame) used for the item's tooltip, see <@link language Item Components>.
    // This can be used to display custom tooltip styles from your own resource packs.
    // @mechanism
    // Provide no input to reset the item to its default value.
    //
    // @tag-example
    // # Narrates the tooltip style key of the player's held item.
    // - narrate <player.item_in_hand.tooltip_style.if_null[none]>
    //
    // @mechanism-example
    // # Sets a custom tooltip style on the player's held item.
    // - inventory adjust slot:hand tooltip_style:my_pack:custom_tooltip
    // -->

    public TooltipStyleAdapter() {
        super(ElementTag.class, DataComponentTypes.TOOLTIP_STYLE, "tooltip_style");
    }

    @Override
    public ElementTag toDenizen(Key value) {
        return new ElementTag(value.asMinimalString(), true);
    }

    @Override
    public Key fromDenizen(ElementTag value, Mechanism mechanism) {
        try {
            return Utilities.parseNamespacedKey(value.asString());
        }
        catch (IllegalArgumentException ex) {
            mechanism.echoError("Invalid tooltip_style namespaced key '" + value + "': " + ex.getMessage());
            return null;
        }
    }
}
