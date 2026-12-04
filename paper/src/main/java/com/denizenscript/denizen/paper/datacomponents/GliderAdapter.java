package com.denizenscript.denizen.paper.datacomponents;

import io.papermc.paper.datacomponent.DataComponentTypes;

public class GliderAdapter extends DataComponentAdapter.NonValued {

    // <--[property]
    // @object ItemTag
    // @name glider
    // @input ElementTag(Boolean)
    // @description
    // Controls whether an item can be used to glide when equipped (like elytras by default), see <@link language Item Components>.
    // @mechanism
    // Provide no input to reset the item to its default value.
    //
    // @tag-example
    // # Checks whether the player's held item can be used to glide when equipped.
    // - narrate <player.item_in_hand.glider>
    //
    // @mechanism-example
    // # Enables gliding on the player's held item.
    // - inventory adjust slot:hand glider:true
    // -->

    public GliderAdapter() {
        super(DataComponentTypes.GLIDER, "glider");
    }
}