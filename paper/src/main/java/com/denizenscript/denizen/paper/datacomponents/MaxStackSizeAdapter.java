package com.denizenscript.denizen.paper.datacomponents;

import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import io.papermc.paper.datacomponent.DataComponentTypes;

public class MaxStackSizeAdapter extends DataComponentAdapter.Valued<ElementTag, Integer> {

    // <--[property]
    // @object ItemTag
    // @name max_stack_size
    // @input ElementTag(Number)
    // @description
    // Controls an item's max stack size <@link language Item Components>.
    // @mechanism
    // Provide no input to reset the item to its default value.
    //
    // @tag-example
    // # Narrates the maximum stack size of the player's held item.
    // - narrate <player.item_in_hand.max_stack_size>
    //
    // @mechanism-example
    // # Sets the maximum stack size of the player's held item to 64.
    // - inventory adjust slot:hand max_stack_size:64
    // -->

    public MaxStackSizeAdapter() {
        super(ElementTag.class, DataComponentTypes.MAX_STACK_SIZE, "max_stack_size");
    }

    @Override
    public ElementTag toDenizen(Integer value) {
        return new ElementTag(value);
    }

    @Override
    public Integer fromDenizen(ElementTag value, Mechanism mechanism) {
        if (!mechanism.requireInteger()) {
            return null;
        }
        int stackSize = value.asInt();
        if (stackSize < 1 || stackSize > 99) {
            mechanism.echoError("Invalid max_stack_size '" + stackSize + "': must be between 1 and 99.");
            return null;
        }
        return stackSize;
    }
}