package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import org.bukkit.entity.Mannequin;
import org.bukkit.inventory.MainHand;

public class EntityMainHand extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name main_hand
    // @input ElementTag
    // @plugin Paper
    // @description
    // A mannequin's main hand, either LEFT or RIGHT. Defaults to RIGHT.
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof Mannequin;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(as(Mannequin.class).getMainHand());
    }

    @Override
    public boolean isDefaultValue(ElementTag value) {
        return value.asEnum(MainHand.class) == MainHand.RIGHT;
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        if (mechanism.requireEnum(MainHand.class)) {
            as(Mannequin.class).setMainHand(value.asEnum(MainHand.class));
        }
    }

    @Override
    public String getPropertyId() {
        return "main_hand";
    }

    public static void register() {
        autoRegister("main_hand", EntityMainHand.class, ElementTag.class, false);
    }
}
