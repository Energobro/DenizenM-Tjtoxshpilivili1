package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.nms.interfaces.EntityHelper;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.properties.Property;
import com.denizenscript.denizencore.objects.properties.PropertyParser;
import org.bukkit.attribute.AttributeInstance;

public class EntityArmorBonus implements Property {

    public static boolean describes(ObjectTag entity) {
        return entity instanceof EntityTag
                && ((EntityTag) entity).isLivingEntity();
    }

    public static EntityArmorBonus getFrom(ObjectTag entity) {
        if (!describes(entity)) {
            return null;
        }
        else {
            return new EntityArmorBonus((EntityTag) entity);
        }
    }

    public static final String[] handledMechs = new String[] {
            "armor_bonus"
    };

    public EntityArmorBonus(EntityTag ent) {
        entity = ent;
    }

    EntityTag entity;

    @Override
    public String getPropertyString() {
        AttributeInstance attr = getAttribute();
        if (attr == null) {
            return null;
        }
        double value = attr.getValue();
        return value > 0 ? String.valueOf(value) : null;
    }

    @Override
    public String getPropertyId() {
        return "armor_bonus";
    }

    public AttributeInstance getAttribute() {
        return entity.getLivingEntity().getAttribute(EntityHelper.ATTRIBUTE_ARMOR);
    }

    public static void register() {

        // <--[tag]
        // @attribute <EntityTag.armor_bonus>
        // @returns ElementTag(Decimal)
        // @mechanism EntityTag.armor_bonus
        // @group attributes
        // @description
        // Returns the entity's base armor bonus.
        //
        // @example
        // # Narrates the player's current base armor bonus.
        // - narrate "Armor bonus: <player.armor_bonus>"
        // -->
        PropertyParser.registerTag(EntityArmorBonus.class, ElementTag.class, "armor_bonus", (attribute, object) -> {
            AttributeInstance attr = object.getAttribute();
            return attr == null ? null : new ElementTag(attr.getValue());
        });
    }

    @Override
    public void adjust(Mechanism mechanism) {

        // <--[mechanism]
        // @object EntityTag
        // @name armor_bonus
        // @input ElementTag(Decimal)
        // @description
        // Sets the entity's base armor bonus.
        // @tags
        // <EntityTag.armor_bonus>
        //
        // @example
        // # Sets an entity's base armor bonus to 10.
        // - adjust <player.target> armor_bonus:10
        // -->
        if (mechanism.matches("armor_bonus") && mechanism.requireDouble()) {
            AttributeInstance attr = getAttribute();
            if (attr != null) {
                attr.setBaseValue(mechanism.getValue().asDouble());
            }
        }

    }
}
