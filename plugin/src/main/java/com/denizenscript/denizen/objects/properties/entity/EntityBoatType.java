package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.tags.Attribute;
import org.bukkit.entity.Boat;

public class EntityBoatType extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name boat_type
    // @input ElementTag
    // @deprecated Separate boat wood types are separate entity types (e.g. 'oak_boat', 'spruce_boat', 'bamboo_raft'); use 'EntityTag.type' instead.
    // @description
    // Deprecated: separate boat wood types are separate entity types (e.g. 'oak_boat', 'spruce_boat', 'bamboo_raft').
    // Use <@link tag EntityTag.type> to check a boat's type; an existing boat's wood type can no longer be changed without spawning a new entity.
    // -->

    public static boolean describes(EntityTag boat) {
        return boat.getBukkitEntity() instanceof Boat;
    }

    @Override
    public ElementTag getPropertyValue() {
        return null;
    }

    @Override
    public ElementTag getTagValue(Attribute attribute) {
        BukkitImplDeprecations.boatType.warn(attribute.context);
        BukkitImplDeprecations.gettingBoatType.warn(attribute.context);
        return new ElementTag(as(Boat.class).getWoodType());
    }

    @Override
    public String getPropertyId() {
        return "boat_type";
    }

    @Override
    public void setPropertyValue(ElementTag type, Mechanism mechanism) {
        BukkitImplDeprecations.boatType.warn(mechanism.context);
        BukkitImplDeprecations.settingBoatType.warn(mechanism.context);
    }

    public static void register() {
        autoRegister("boat_type", EntityBoatType.class, ElementTag.class, false);
    }
}
