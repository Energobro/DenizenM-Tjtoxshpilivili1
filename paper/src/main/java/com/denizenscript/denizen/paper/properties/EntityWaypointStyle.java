package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import org.bukkit.entity.LivingEntity;

public class EntityWaypointStyle extends EntityProperty<ElementTag> {

    // <--[property]
    // @object EntityTag
    // @name waypoint_style
    // @input ElementTag
    // @plugin Paper
    // @description
    // The style of a living entity's icon on the locator bar. The game has "default" and "bowtie", resource packs can add more.
    // Resource pack styles are files in the "assets/<namespace>/waypoint_style" folder, written as "namespace:name".
    // See also <@link property EntityTag.waypoint_color>.
    // For the mechanism: provide no input to go back to the default style.
    //
    // @example
    // - adjust <player> waypoint_style:bowtie
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof LivingEntity;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(as(LivingEntity.class).getWaypointStyle().asMinimalString(), true);
    }

    @Override
    public boolean isDefaultValue(ElementTag value) {
        return value.asString().equals("default");
    }

    @Override
    public void setPropertyValue(ElementTag value, Mechanism mechanism) {
        as(LivingEntity.class).setWaypointStyle(value == null ? null : Utilities.parseNamespacedKey(value.asString()));
    }

    @Override
    public String getPropertyId() {
        return "waypoint_style";
    }

    public static void register() {
        autoRegisterNullable("waypoint_style", EntityWaypointStyle.class, ElementTag.class, false);
    }
}
