package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;

public class EntityBodyStingers extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name body_stingers
    // @input ElementTag(Number)
    // @plugin Paper
    // @description
    // Controls the number of bee stingers stuck in an entity's body.
    // Note: Bee stingers will only be visible for players or player-type npcs.
    //
    // @tag-example
    // # Tells the player how many bee stingers are currently stuck in their body.
    // - narrate "You have <player.body_stingers> bee stingers stuck in you."
    //
    // @mechanism-example
    // # Sets the number of visible bee stingers stuck in the player's body to 5.
    // - adjust <player> body_stingers:5
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.isLivingEntity();
    }

    @Override
    public boolean isDefaultValue(ElementTag value) {
        return value.asInt() == 0;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(getLivingEntity().getBeeStingersInBody());
    }

    @Override
    public String getPropertyId() {
        return "body_stingers";
    }

    @Override
    public void setPropertyValue(ElementTag param, Mechanism mechanism) {
        if (mechanism.requireInteger()) {
            int count = param.asInt();
            if (count < 0) {
                mechanism.echoError("Invalid body_stingers '" + count + "': must be 0 or greater.");
                return;
            }
            getLivingEntity().setBeeStingersInBody(count);
        }
    }

    public static void register() {
        autoRegister("body_stingers", EntityBodyStingers.class, ElementTag.class, false);
    }
}
