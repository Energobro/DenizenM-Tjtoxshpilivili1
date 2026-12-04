package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.npc.traits.HealthTrait;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.properties.Property;
import com.denizenscript.denizencore.tags.Attribute;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;

import java.util.List;

public class EntityHealth implements Property {

    public static boolean describes(ObjectTag entity) {
        return entity instanceof EntityTag
                && ((EntityTag) entity).isLivingEntity();
    }

    public static EntityHealth getFrom(ObjectTag entity) {
        if (!describes(entity)) {
            return null;
        }
        else {
            return new EntityHealth((EntityTag) entity);
        }
    }

    public static final String[] handledTags = new String[] {
            "health", "formatted_health", "health_max", "health_percentage", "health_data"
    };

    public static final String[] handledMechs = new String[] {
            "max_health", "health_data", "health"
    };

    public EntityHealth(EntityTag ent) {
        entity = ent;
    }

    EntityTag entity;

    @Override
    public String getPropertyString() {
        return CoreUtilities.doubleToString(entity.getLivingEntity().getHealth()) + "/" + CoreUtilities.doubleToString(entity.getLivingEntity().getMaxHealth());
    }

    @Override
    public String getPropertyId() {
        return "health_data";
    }

    public static ElementTag getHealthFormatted(EntityTag entity, Double maxHealth) {
        if (maxHealth == null) {
            maxHealth = entity.getLivingEntity().getMaxHealth();
        }
        if ((float) entity.getLivingEntity().getHealth() / maxHealth < .10) {
            return new ElementTag("dying");
        }
        else if ((float) entity.getLivingEntity().getHealth() / maxHealth < .40) {
            return new ElementTag("seriously wounded");
        }
        else if ((float) entity.getLivingEntity().getHealth() / maxHealth < .75) {
            return new ElementTag("injured");
        }
        else if ((float) entity.getLivingEntity().getHealth() / maxHealth < 1) {
            return new ElementTag("scraped");
        }
        else {
            return new ElementTag("healthy");
        }
    }

    @Override
    public ObjectTag getObjectAttribute(Attribute attribute) {

        if (attribute == null) {
            return null;
        }

        // <--[tag]
        // @attribute <EntityTag.formatted_health>
        // @returns ElementTag
        // @mechanism EntityTag.health_data
        // @group attributes
        // @description
        // Returns a formatted value of the player's current health level.
        // May be 'dying', 'seriously wounded', 'injured', 'scraped', or 'healthy'.
        //
        // @example
        // # Narrates a descriptive health status for the targeted entity.
        // - narrate "Target condition: <player.target.formatted_health>"
        // -->
        if (attribute.startsWith("formatted_health")) {
            return getHealthFormatted(entity, attribute.hasParam() ? attribute.getDoubleParam() : null);
        }

        // <--[tag]
        // @attribute <EntityTag.health_max>
        // @returns ElementTag(Decimal)
        // @mechanism EntityTag.max_health
        // @group attributes
        // @description
        // Returns the maximum health of the entity.
        //
        // @example
        // # Narrate the maximum health of the targeted entity.
        // - narrate "Max health: <player.target.health_max>"
        // -->
        if (attribute.startsWith("health_max")) {
            return new ElementTag(entity.getLivingEntity().getMaxHealth())
                    .getObjectAttribute(attribute.fulfill(1));
        }

        // <--[tag]
        // @attribute <EntityTag.health_percentage>
        // @returns ElementTag(Decimal)
        // @mechanism EntityTag.health
        // @group attributes
        // @description
        // Returns the entity's current health as a percentage.
        //
        // @example
        // # Narrate the targeted entity's current health percentage rounded to a whole number.
        // - narrate "Target health: <player.target.health_percentage.round>%"
        // -->
        if (attribute.startsWith("health_percentage")) {
            double maxHealth = entity.getLivingEntity().getMaxHealth();
            if (attribute.hasParam()) {
                maxHealth = attribute.getIntParam();
            }
            return new ElementTag((entity.getLivingEntity().getHealth() / maxHealth) * 100)
                    .getObjectAttribute(attribute.fulfill(1));
        }

        // <--[tag]
        // @attribute <EntityTag.health_data>
        // @returns ElementTag
        // @mechanism EntityTag.health
        // @group attributes
        // @description
        // Returns the current health data of the entity, in the format of current/max.
        //
        // @example
        // # Narrate the targeted entity's health in current/max format.
        // - narrate "Health data: <player.target.health_data>"
        // -->
        if (attribute.startsWith("health_data")) {
            return new ElementTag(getPropertyString())
                    .getObjectAttribute(attribute.fulfill(1));
        }

        // <--[tag]
        // @attribute <EntityTag.health>
        // @returns ElementTag(Decimal)
        // @mechanism EntityTag.health
        // @group attributes
        // @description
        // Returns the current health of the entity.
        //
        // @example
        // # Narrate the current health of the targeted entity.
        // - narrate "Current health: <player.target.health>"
        // -->
        if (attribute.startsWith("health")) {
            return new ElementTag(entity.getLivingEntity().getHealth())
                    .getObjectAttribute(attribute.fulfill(1));
        }

        return null;
    }

    @Override
    public void adjust(Mechanism mechanism) {

        // <--[mechanism]
        // @object EntityTag
        // @name max_health
        // @input ElementTag(Decimal)
        // @description
        // Sets the maximum health the entity may have.
        // The entity must be living.
        // Note to change the current health at the same time as max_health (might be needed when setting max health higher rather than lower),
        // use <@link mechanism EntityTag.health_data>.
        // @tags
        // <EntityTag.health>
        // <EntityTag.health_max>
        //
        // @example
        // # Sets an entity's maximum health to 40.
        // - adjust <player.target> max_health:40
        // -->
        if (mechanism.matches("max_health") && mechanism.requireDouble()) {
            if (entity.isCitizensNPC()) {
                if (entity.getDenizenNPC().getCitizen().hasTrait(HealthTrait.class)) {
                    entity.getDenizenNPC().getCitizen().getOrAddTrait(HealthTrait.class).setMaxhealth(mechanism.getValue().asInt());
                }
                else {
                    mechanism.echoError("NPC doesn't have health trait!");
                }
            }
            else if (entity.isLivingEntity()) {
                entity.getLivingEntity().setMaxHealth(mechanism.getValue().asDouble());
            }
            else {
                mechanism.echoError("Entity is not alive!");
            }
        }

        // <--[mechanism]
        // @object EntityTag
        // @name health_data
        // @input ElementTag(Decimal)/ElementTag(Decimal)
        // @description
        // Sets the amount of health the entity has, and the maximum health it has.
        // The entity must be living.
        // @tags
        // <EntityTag.health>
        // <EntityTag.health_max>
        //
        // @example
        // # Sets an entity's current health and maximum health to 50.
        // - adjust <player.target> health_data:50/50
        // -->
        if (mechanism.matches("health_data")) {
            if (entity.isLivingEntity()) {
                List<String> values = CoreUtilities.split(mechanism.getValue().asString(), '/');
                if (values.size() < 2) {
                    mechanism.echoError("Invalid health_data input '" + mechanism.getValue() + "': expected health/max_health.");
                    return;
                }
                try {
                    double health = Double.parseDouble(values.get(0));
                    double maxHealth = Double.parseDouble(values.get(1));
                    if (!Double.isFinite(maxHealth) || maxHealth <= 0) {
                        mechanism.echoError("Invalid health_data max_health '" + values.get(1) + "': must be a finite positive number.");
                        return;
                    }
                    if (!Double.isFinite(health) || health < 0 || health > maxHealth) {
                        mechanism.echoError("Invalid health_data health '" + values.get(0) + "': must be between 0 and max_health (" + maxHealth + ").");
                        return;
                    }
                    entity.getLivingEntity().setMaxHealth(maxHealth);
                    entity.getLivingEntity().setHealth(health);
                }
                catch (NumberFormatException ex) {
                    mechanism.echoError("Invalid health_data input '" + mechanism.getValue() + "': values must be numbers.");
                }
                catch (IllegalArgumentException ex) {
                    mechanism.echoError("Invalid health_data input '" + mechanism.getValue() + "': " + ex.getMessage());
                }
            }
            else {
                mechanism.echoError("Entity is not alive!");
            }
        }

        // <--[mechanism]
        // @object EntityTag
        // @name health
        // @input ElementTag(Decimal)
        // @description
        // Sets the amount of health the entity has.
        // The entity must be living.
        // @tags
        // <EntityTag.health>
        // <EntityTag.health_max>
        //
        // @example
        // # Set the targeted entity's current health to 10.
        // - adjust <player.target> health:10
        // -->
        if (mechanism.matches("health") && mechanism.requireDouble()) {
            if (entity.isLivingEntity()) {
                entity.getLivingEntity().setHealth(mechanism.getValue().asDouble());
            }
            else {
                mechanism.echoError("Entity is not alive!");
            }
        }
    }
}
