package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityProperty;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ColorTag;
import org.bukkit.Color;
import org.bukkit.entity.LivingEntity;

public class EntityWaypointColor extends EntityProperty<ColorTag> {

    // <--[property]
    // @object EntityTag
    // @name waypoint_color
    // @input ColorTag
    // @plugin Paper
    // @description
    // The color of a living entity's icon on the locator bar, if one was set. Transparency is ignored.
    // Without it, the icon uses the color of the entity's scoreboard team, or a color picked by the game.
    // Players show up on the locator bar by default, other entities need the "waypoint_transmit_range" attribute, see <@link mechanism EntityTag.attribute_base_values>.
    // For the mechanism: provide no input to remove the color.
    //
    // @example
    // # Marks the linked player in gold.
    // - adjust <player> waypoint_color:#ffaa00
    //
    // @example
    // # Spawns a villager that players can find on the locator bar from up to 500 blocks away.
    // - spawn villager[attribute_base_values=[waypoint_transmit_range=500];waypoint_color=lime] <player.location>
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof LivingEntity;
    }

    @Override
    public ColorTag getPropertyValue() {
        Color color = as(LivingEntity.class).getWaypointColor();
        return color == null ? null : new ColorTag(color.getRed(), color.getGreen(), color.getBlue());
    }

    @Override
    public void setPropertyValue(ColorTag value, Mechanism mechanism) {
        as(LivingEntity.class).setWaypointColor(value == null ? null : Color.fromRGB(value.red, value.green, value.blue));
    }

    @Override
    public String getPropertyId() {
        return "waypoint_color";
    }

    public static void register() {
        autoRegisterNullable("waypoint_color", EntityWaypointColor.class, ColorTag.class, false);
    }
}
