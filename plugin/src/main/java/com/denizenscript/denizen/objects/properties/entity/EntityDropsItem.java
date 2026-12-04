package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import org.bukkit.entity.EnderSignal;

public class EntityDropsItem extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name drops_item
    // @input ElementTag(Boolean)
    // @description
    // Whether an eye of ender drops an item when breaking or shatters.
    // See <@link property EntityTag.item> for controlling an eye's item.
    //
    // @tag-example
    // # Checks whether an eye of ender drops as an item instead of shattering.
    // - narrate "Drops item: <player.target.drops_item>"
    //
    // @mechanism-example
    // # Makes an eye of ender drop as an item instead of shattering.
    // - adjust <player.target> drops_item:true
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof EnderSignal;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(as(EnderSignal.class).getDropItem());
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        if (mechanism.requireBoolean()) {
            as(EnderSignal.class).setDropItem(value.asBoolean());
        }
    }

    @Override
    public String getPropertyId() {
        return "drops_item";
    }

    public static void register() {
        autoRegister("drops_item", EntityDropsItem.class, ElementTag.class, false);
    }
}
