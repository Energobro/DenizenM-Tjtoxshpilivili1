package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import org.bukkit.entity.Mannequin;

public class EntityImmovable extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name immovable
    // @input ElementTag(Boolean)
    // @plugin Paper
    // @description
    // Whether a mannequin stays in place, so that it can't be pushed, knocked back, or fall. It can still be teleported.
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Mannequin;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(as(Mannequin.class).isImmovable());
    }

    @Override
    public boolean isDefaultValue(ElementTag value) {
        return !value.asBoolean();
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        if (mechanism.requireBoolean()) {
            as(Mannequin.class).setImmovable(value.asBoolean());
        }
    }

    @Override
    public String getPropertyId() {
        return "immovable";
    }

    public static void register() {
        autoRegister("immovable", EntityImmovable.class, ElementTag.class, false);
    }
}
