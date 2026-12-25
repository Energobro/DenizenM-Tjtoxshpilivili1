package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.EntityFormObject;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizen.utilities.entity.HideEntitiesHelper;
import com.denizenscript.denizencore.objects.core.DurationTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.destroystokyo.paper.entity.ai.Goal;
import io.papermc.paper.entity.Shearable;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Goat;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.EquipmentSlot;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

public class PaperEntityExtensions {

    public static void register() {

        // <--[tag]
        // @attribute <EntityTag.spawn_reason>
        // @returns ElementTag
        // @group paper
        // @Plugin Paper
        // @description
        // Returns the entity's spawn reason.
        // Valid spawn reasons can be found at <@link url https://jd.papermc.io/paper/org/bukkit/event/entity/CreatureSpawnEvent.SpawnReason.html>
        // -->
        EntityTag.registerSpawnedOnlyTag(ElementTag.class, "spawn_reason", (attribute, entity) -> {
            return new ElementTag(entity.getBukkitEntity().getEntitySpawnReason());
        });

        // <--[tag]
        // @attribute <EntityTag.xp_spawn_reason>
        // @returns ElementTag
        // @group paper
        // @Plugin Paper
        // @description
        // If the entity is an experience orb, returns its spawn reason.
        // Valid spawn reasons can be found at <@link url https://jd.papermc.io/paper/org/bukkit/entity/ExperienceOrb.SpawnReason.html>
        // -->
        EntityTag.registerSpawnedOnlyTag(ElementTag.class, "xp_spawn_reason", (attribute, entity) -> {
            if (!(entity.getBukkitEntity() instanceof ExperienceOrb experienceOrb)) {
                attribute.echoError("Entity " + entity + " is not an experience orb.");
                return null;
            }
            return new ElementTag(experienceOrb.getSpawnReason());
        });

        // <--[mechanism]
        // @object EntityTag
        // @name restock_trades
        // @input None
        // @Plugin Paper
        // @group paper
        // @description
        // Restocks a villager's trades.
        // Note: this mechanism will fire the <@link event villager replenishes trade> event for every trade the villager is offering.
        // This mechanism also updates the villager's demand for offers, which may cause item trade prices to rise or fall.
        // -->
        EntityTag.registerSpawnedOnlyMechanism("restock_trades", false, (object, mechanism) -> {
            if (object.getBukkitEntity() instanceof Villager villager) {
                villager.restock();
            }
        });

        // <--[tag]
        // @attribute <EntityTag.xp_trigger>
        // @returns EntityTag
        // @group paper
        // @Plugin Paper
        // @description
        // If the entity is an experience orb, returns the entity that triggered it spawning (if any).
        // For example, if a player killed an entity this would return the player.
        // -->
        EntityTag.registerSpawnedOnlyTag(EntityFormObject.class, "xp_trigger", (attribute, entity) -> {
            if (!(entity.getBukkitEntity() instanceof ExperienceOrb experienceOrb)) {
                attribute.echoError("Entity " + entity + " is not an experience orb.");
                return null;
            }
            UUID uuid = experienceOrb.getTriggerEntityId();
            if (uuid == null) {
                return null;
            }
            Entity e = EntityTag.getEntityForID(uuid);
            if (e == null) {
                return null;
            }
            return new EntityTag(e).getDenizenObject();
        });

        // <--[tag]
        // @attribute <EntityTag.xp_source>
        // @returns EntityTag
        // @group paper
        // @Plugin Paper
        // @description
        // If the entity is an experience orb, returns the entity that it was created from (if any).
        // For example, if the xp orb was spawned from breeding this would return the baby.
        // -->
        EntityTag.registerSpawnedOnlyTag(EntityFormObject.class, "xp_source", (attribute, entity) -> {
            if (!(entity.getBukkitEntity() instanceof ExperienceOrb experienceOrb)) {
                attribute.echoError("Entity " + entity + " is not an experience orb.");
                return null;
            }
            UUID uuid = experienceOrb.getSourceEntityId();
            if (uuid == null) {
                return null;
            }
            Entity e = EntityTag.getEntityForID(uuid);
            if (e == null) {
                return null;
            }
            return new EntityTag(e).getDenizenObject();
        });

        // <--[tag]
        // @attribute <EntityTag.spawn_location>
        // @returns LocationTag
        // @group paper
        // @Plugin Paper
        // @description
        // Returns the initial spawn location of this entity.
        // -->
        EntityTag.registerSpawnedOnlyTag(LocationTag.class, "spawn_location", (attribute, entity) -> {
            Location loc = entity.getBukkitEntity().getOrigin();
            return loc != null ? new LocationTag(loc) : null;
        });

        // <--[tag]
        // @attribute <EntityTag.from_spawner>
        // @returns ElementTag(Boolean)
        // @group paper
        // @Plugin Paper
        // @description
        // Returns whether the entity was spawned from a spawner.
        // -->
        EntityTag.registerSpawnedOnlyTag(ElementTag.class, "from_spawner", (attribute, entity) -> {
            return new ElementTag(entity.getBukkitEntity().fromMobSpawner());
        });

        // <--[mechanism]
        // @object EntityTag
        // @name goat_ram
        // @input EntityTag
        // @Plugin Paper
        // @group paper
        // @description
        // Causes a goat to ram the specified entity.
        // -->
        EntityTag.registerSpawnedOnlyMechanism("goat_ram", false, EntityTag.class, (object, mechanism, input) -> {
            if (object.getBukkitEntity() instanceof Goat goat) {
                goat.ram(input.getLivingEntity());
            }
        });

        // <--[tag]
        // @attribute <EntityTag.collides_at[<location>]>
        // @returns ElementTag(Boolean)
        // @group paper
        // @Plugin Paper
        // @description
        // Returns whether the entity's bounding box would collide if the entity was moved to the given location.
        // This checks for any colliding entities (like boats and shulkers), the world border and regular blocks.
        // (Note that this won't load chunks at the location.)
        // -->
        EntityTag.tagProcessor.registerTag(ElementTag.class, LocationTag.class, "collides_at", (attribute, entity, location) -> {
            if (!entity.isSpawnedOrValidForTag()) {
                if (!attribute.hasAlternative()) {
                    attribute.echoError("Entity is not spawned, but tag 'collides_at' requires the entity be spawned, for entity: " + entity.debuggable());
                }
                return null;
            }
            return new ElementTag(entity.getBukkitEntity().collidesAt(location));
        });

        // <--[tag]
        // @attribute <EntityTag.active_item>
        // @returns ItemTag
        // @group paper
        // @Plugin Paper
        // @description
        // Returns the item the entity is using right now, if any. For example, the food it eats, the bow it draws, or the shield it blocks with.
        // The item can be in either hand. An item that is only held isn't being used, see <@link tag EntityTag.item_in_hand> and <@link tag EntityTag.item_in_offhand> for that.
        // See also <@link tag EntityTag.is_hand_raised>.
        // -->
        EntityTag.registerSpawnedOnlyTag(ItemTag.class, "active_item", (attribute, entity) -> {
            if (!(entity.getBukkitEntity() instanceof LivingEntity livingEntity)) {
                attribute.echoError("Entity " + entity + " is not a living entity.");
                return null;
            }
            return livingEntity.hasActiveItem() ? new ItemTag(livingEntity.getActiveItem().clone()) : null;
        });

        // <--[tag]
        // @attribute <EntityTag.active_item_duration>
        // @returns DurationTag
        // @group paper
        // @Plugin Paper
        // @description
        // Returns how long the entity has been using its current item, if it is using one. See <@link tag EntityTag.active_item>.
        // -->
        EntityTag.registerSpawnedOnlyTag(DurationTag.class, "active_item_duration", (attribute, entity) -> {
            if (!(entity.getBukkitEntity() instanceof LivingEntity livingEntity)) {
                attribute.echoError("Entity " + entity + " is not a living entity.");
                return null;
            }
            return livingEntity.hasActiveItem() ? new DurationTag((long) livingEntity.getActiveItemUsedTime()) : null;
        });

        // <--[tag]
        // @attribute <EntityTag.tracked_by>
        // @returns ListTag(PlayerTag)
        // @group paper
        // @Plugin Paper
        // @description
        // Returns a list of all players that are currently tracking the entity, that is, all players whose client knows that the entity exists.
        // Being tracked doesn't mean the player is looking at the entity, or that nothing blocks the view.
        // Players the entity is hidden from aren't included, see for example <@link mechanism PlayerTag.hide_entity>.
        // See also <@link event player tracks entity>.
        // -->
        EntityTag.registerSpawnedOnlyTag(ListTag.class, "tracked_by", (attribute, entity) -> {
            Entity tracked = entity.getBukkitEntity();
            return new ListTag(tracked.getTrackedBy(), player -> !HideEntitiesHelper.playerShouldHide(player.getUniqueId(), tracked), PlayerTag::new);
        });

        // <--[tag]
        // @attribute <EntityTag.goals>
        // @returns ListTag
        // @mechanism EntityTag.remove_goals
        // @group paper
        // @Plugin Paper
        // @description
        // If the entity is a mob, returns a list of the AI goals it currently has, for example "zombie_attack" or "float".
        // Includes goals the mob isn't performing right now. Each goal name is only listed once, even if the mob has several goals with that name.
        // Vanilla goal names can be found at <@link url https://jd.papermc.io/paper/com/destroystokyo/paper/entity/ai/VanillaGoal.html>.
        // Note that mobs like villagers or wardens use a different AI system, so they have few goals or none at all.
        // -->
        EntityTag.registerSpawnedOnlyTag(ListTag.class, "goals", (attribute, entity) -> {
            if (!(entity.getBukkitEntity() instanceof Mob mob)) {
                attribute.echoError("Entity " + entity + " is not a mob, so it has no goals.");
                return null;
            }
            LinkedHashSet<String> goals = new LinkedHashSet<>();
            for (Goal<Mob> goal : Bukkit.getMobGoals().getAllGoals(mob)) {
                goals.add(Utilities.namespacedKeyToString(goal.getKey().getNamespacedKey()));
            }
            return new ListTag(goals);
        });

        // <--[mechanism]
        // @object EntityTag
        // @name remove_goals
        // @input ListTag
        // @Plugin Paper
        // @group paper
        // @description
        // Removes the specified AI goals from a mob. Goals the mob doesn't have are ignored.
        // Goals aren't saved, so the mob has all of its usual goals again after it is unloaded and loaded back.
        // Some mobs also add certain goals back on their own, for example a skeleton does when its held item changes.
        // @tags
        // <EntityTag.goals>
        //
        // @example
        // # Makes the zombie you're looking at stop attacking.
        // - adjust <player.target> remove_goals:zombie_attack|nearest_attackable
        // -->
        EntityTag.registerSpawnedOnlyMechanism("remove_goals", false, ListTag.class, (object, mechanism, input) -> {
            if (!(object.getBukkitEntity() instanceof Mob mob)) {
                mechanism.echoError("Entity " + object + " is not a mob, so it has no goals.");
                return;
            }
            Set<NamespacedKey> keys = new HashSet<>();
            for (String goal : input) {
                keys.add(Utilities.parseNamespacedKey(goal));
            }
            for (Goal<Mob> goal : Bukkit.getMobGoals().getAllGoals(mob)) {
                if (keys.contains(goal.getKey().getNamespacedKey())) {
                    Bukkit.getMobGoals().removeGoal(mob, goal);
                }
            }
        });

        // <--[mechanism]
        // @object EntityTag
        // @name damage_item
        // @input MapTag
        // @Plugin Paper
        // @group paper
        // @description
        // Damages the given equipment slot for the given amount.
        // This runs all vanilla logic associated with damaging an item like gamemode and enchantment checks, events, stat changes, advancement triggers, and notifying clients to play break animations.
        // Input is a map with "slot" as a valid equipment slot, and "amount" as the damage amount to be dealt.
        // Valid equipment slot values can be found at <@link url https://jd.papermc.io/paper/org/bukkit/inventory/EquipmentSlot.html>.
        //
        // @example
        // # Damages your precious boots! :(
        // - adjust <player> damage_item:[slot=feet;amount=45]
        // -->
        EntityTag.registerSpawnedOnlyMechanism("damage_item", false, MapTag.class, (object, mechanism, input) -> {
            ElementTag slot = input.getElement("slot");
            ElementTag amount = input.getElement("amount");
            if (slot == null || !slot.matchesEnum(EquipmentSlot.class)) {
                mechanism.echoError("Must specify a valid equipment slot to damage.");
                return;
            }
            if (amount == null || !amount.isInt()) {
                mechanism.echoError("Must specify a valid amount to damage this item for.");
                return;
            }
            object.getLivingEntity().damageItemStack(slot.asEnum(EquipmentSlot.class), amount.asInt());
        });

        // <--[mechanism]
        // @object EntityTag
        // @name shear
        // @input ElementTag
        // @Plugin Paper
        // @group paper
        // @description
        // Shears entities in the same way as a player can do using shears, including drops.
        // If the entity is not ready to be sheared, there will be no drops but the sound will still play.
        //
        // This mech will:
        // - Shear a sheep
        // - Harvest a bogged
        // - Harvest a mooshroom (note: entity data will be lost as Minecraft will remove the entity and spawn an entirely new cow instead)
        // - Derp a snowman (i.e. remove the pumpkin)
        //
        // Optionally, specify a sound source to change the source of the sound.
        // Valid sound sources can be found here: <@link url https://jd.advntr.dev/api/latest/net/kyori/adventure/sound/Sound.Source.html>.
        //
        // @example
        // # Shears the entity you're looking at.
        // - adjust <player.target> shear
        //
        // -->
        EntityTag.registerSpawnedOnlyMechanism("shear", false, (object, mechanism) -> {
            if (!(object.getBukkitEntity() instanceof Shearable shearable)) {
                return;
            }
            if (!mechanism.hasValue()) {
                shearable.shear();
                return;
            }
            ElementTag input = mechanism.getValue();
            if (!mechanism.requireEnum(Sound.Source.class)) {
                mechanism.echoError("Invalid sound source specified: " + input);
                return;
            }
            Sound.Source source = input.asEnum(Sound.Source.class);
            shearable.shear(source);
        });
    }
}
