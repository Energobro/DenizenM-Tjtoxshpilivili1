package com.denizenscript.denizen.paper.datacomponents;

import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import io.papermc.paper.datacomponent.DataComponentTypes;

public class MaxDurabilityAdapter extends DataComponentAdapter.Valued<ElementTag, Integer> {

    // <--[property]
    // @object ItemTag
    // @name max_durability
    // @input ElementTag(Number)
    // @description
    // Controls the maximum durability (number of uses) of this item.
    // For use with <@link tag ItemTag.durability> and <@link mechanism ItemTag.durability>.
    // See also <@link language Item Components>.
    // @mechanism
    // Provide no input to reset the item to its default value.
    //
    // @tag-example
    // # Narrates the maximum durability of a diamond pickaxe.
    // - narrate <item[diamond_pickaxe].max_durability>
    //
    // @mechanism-example
    // # Sets the maximum durability of the player's held item to 500.
    // - inventory adjust slot:hand max_durability:500
    // -->

    public MaxDurabilityAdapter() {
        super(ElementTag.class, DataComponentTypes.MAX_DAMAGE, "max_durability");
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
        int maxDurability = value.asInt();
        if (maxDurability < 1) {
            mechanism.echoError("Invalid max_durability '" + maxDurability + "': must be at least 1.");
            return null;
        }
        return maxDurability;
    }
}