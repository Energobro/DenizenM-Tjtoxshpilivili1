package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.NMSVersion;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.tags.Attribute;
import org.bukkit.TreeSpecies;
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
        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_21)) {
            return null;
        }
        return new ElementTag(as(Boat.class).getWoodType());
    }

    @Override
    public ElementTag getTagValue(Attribute attribute) {
        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_19)) {
            BukkitImplDeprecations.boatType.warn(attribute.context);
        }
        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_21)) {
            BukkitImplDeprecations.gettingBoatType.warn(attribute.context);
        }
        return new ElementTag(as(Boat.class).getWoodType());
    }

    @Override
    public String getPropertyId() {
        return "boat_type";
    }

    @Override
    public void setPropertyValue(ElementTag type, Mechanism mechanism) {
        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_19)) {
            BukkitImplDeprecations.boatType.warn(mechanism.context);
        }
        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_21)) {
            BukkitImplDeprecations.settingBoatType.warn(mechanism.context);
            return;
        }
        if (mechanism.requireEnum(TreeSpecies.class)) {
            as(Boat.class).setWoodType(type.asEnum(TreeSpecies.class));
        }
    }

    public static void register() {
        autoRegister("boat_type", EntityBoatType.class, ElementTag.class, false);
    }
}
