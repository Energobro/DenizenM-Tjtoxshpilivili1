package com.denizenscript.denizen.paper.datacomponents;

import com.denizenscript.denizen.paper.utilities.FormattedTextHelper;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import io.papermc.paper.datacomponent.DataComponentTypes;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class ItemNameAdapter extends DataComponentAdapter.Valued<ElementTag, Component> {

    // <--[property]
    // @object ItemTag
    // @name item_name
    // @input ElementTag
    // @description
    // Controls the item's default name.
    // The item's default name cannot be modified by a player and is displayed when <@link mechanism ItemTag.display> is not set.
    // If a display name is set, item_name will still retain its original value but will be hidden.
    // See also <@link language Item Components>.
    // @mechanism
    // Provide no input to reset the item to its default value.
    // @tag
    // By default, this will return the item's vanilla display name.
    //
    // @tag-example
    // # Narrates the default item name of the player's held item.
    // - narrate <player.item_in_hand.item_name>
    //
    // @mechanism-example
    // # Sets the default item name of the player's held item.
    // - inventory adjust slot:hand "item_name:<aqua>Enchanted Relic"
    // -->

    public ItemNameAdapter() {
        super(ElementTag.class, DataComponentTypes.ITEM_NAME, "item_name");
    }

    @Override
    public ElementTag toDenizen(Component value) {
        return new ElementTag(FormattedTextHelper.stringify(value), true);
    }

    @Override
    public Component fromDenizen(ElementTag value, Mechanism mechanism) {
        return FormattedTextHelper.parse(value.toString(), NamedTextColor.WHITE);
    }
}