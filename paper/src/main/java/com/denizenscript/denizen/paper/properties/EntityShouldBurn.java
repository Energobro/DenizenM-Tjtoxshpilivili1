package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import org.bukkit.entity.*;

public class EntityShouldBurn extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name should_burn
    // @input ElementTag(Boolean)
    // @plugin Paper
    // @description
    // If the entity is a Zombie, AbstractSkeleton (Skeleton, Stray, Bogged, WitherSkeleton, Parched), or Phantom, controls whether it should burn in daylight.
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Zombie
                || entity.getBukkitEntity() instanceof Phantom
                || entity.getBukkitEntity() instanceof AbstractSkeleton;
    }

    @Override
    public ElementTag getPropertyValue() {
        if (getEntity() instanceof Zombie zombie) {
            return new ElementTag(zombie.shouldBurnInDay());
        }
        else if (getEntity() instanceof Phantom phantom) {
            return new ElementTag(phantom.shouldBurnInDay());
        }
        else {
            return new ElementTag(as(AbstractSkeleton.class).shouldBurnInDay());
        }
    }

    @Override
    public String getPropertyId() {
        return "should_burn";
    }

    @Override
    public void setPropertyValue(ElementTag param, Mechanism mechanism) {
        if (mechanism.requireBoolean()) {
            if (getEntity() instanceof Zombie zombie) {
                zombie.setShouldBurnInDay(param.asBoolean());
            }
            else if (getEntity() instanceof Phantom phantom) {
                phantom.setShouldBurnInDay(param.asBoolean());
            }
            else {
                as(AbstractSkeleton.class).setShouldBurnInDay(param.asBoolean());
            }
        }
    }

    public static void register() {
        autoRegister("should_burn", EntityShouldBurn.class, ElementTag.class, false);
    }
}
