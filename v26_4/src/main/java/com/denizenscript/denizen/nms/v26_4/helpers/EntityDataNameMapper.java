package com.denizenscript.denizen.nms.v26_4.helpers;

import com.denizenscript.denizencore.objects.ArgumentHelper;
import com.denizenscript.denizencore.objects.core.ElementTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.Ocelot;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import net.minecraft.world.entity.animal.fish.Salmon;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.entity.animal.nautilus.ZombieNautilus;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.polarbear.PolarBear;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.sniffer.Sniffer;
import net.minecraft.world.entity.animal.squid.GlowSquid;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.SpellcasterIllager;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.skeleton.Bogged;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.entity.vehicle.minecart.MinecartCommandBlock;
import net.minecraft.world.entity.vehicle.minecart.MinecartFurnace;

import java.util.HashMap;
import java.util.Map;

public class EntityDataNameMapper {

    public static final Map<Class<? extends Entity>, Map<String, Integer>> entityDataNames = new HashMap<>();

    public static void registerDataName(Class<? extends Entity> entityClass, int id, String name) {
        entityDataNames.computeIfAbsent(entityClass, k -> new HashMap<>()).put(name, id);
    }

    static {
        // Entity
        registerDataName(Entity.class, 0, "entity_flags");
        registerDataName(Entity.class, 1, "air_ticks");
        registerDataName(Entity.class, 2, "custom_name");
        registerDataName(Entity.class, 3, "custom_name_visible");
        registerDataName(Entity.class, 4, "silent");
        registerDataName(Entity.class, 5, "no_gravity");
        registerDataName(Entity.class, 6, "pose");
        registerDataName(Entity.class, 7, "frozen_ticks");

        // Interaction
        registerDataName(Interaction.class, 8, "width");
        registerDataName(Interaction.class, 9, "height");
        registerDataName(Interaction.class, 10, "responsive");

        // Display
        registerDataName(Display.class, 8, "transform_interpolation_start");
        registerDataName(Display.class, 9, "transform_interpolation_duration");
        registerDataName(Display.class, 10, "movement_interpolation_duration");
        registerDataName(Display.class, 11, "translation");
        registerDataName(Display.class, 12, "scale");
        registerDataName(Display.class, 13, "left_rotation");
        registerDataName(Display.class, 14, "right_rotation");
        registerDataName(Display.class, 15, "billboard");
        registerDataName(Display.class, 16, "brightness");
        registerDataName(Display.class, 17, "view_range");
        registerDataName(Display.class, 18, "shadow_radius");
        registerDataName(Display.class, 19, "shadow_strength");
        registerDataName(Display.class, 20, "width");
        registerDataName(Display.class, 21, "height");
        registerDataName(Display.class, 22, "glow_color");

        // Block display
        registerDataName(Display.BlockDisplay.class, 23, "material");

        // Item display
        registerDataName(Display.ItemDisplay.class, 23, "item");
        registerDataName(Display.ItemDisplay.class, 24, "model_transform");

        // Text display
        registerDataName(Display.TextDisplay.class, 23, "text");
        registerDataName(Display.TextDisplay.class, 24, "line_width");
        registerDataName(Display.TextDisplay.class, 25, "background_color");
        registerDataName(Display.TextDisplay.class, 26, "text_opacity");
        registerDataName(Display.TextDisplay.class, 27, "text_display_flags");

        // Thrown item projectile
        registerDataName(ThrowableItemProjectile.class, 8, "item");

        // Eye of ender
        registerDataName(EyeOfEnder.class, 8, "item");

        // Item
        registerDataName(ItemEntity.class, 8, "item");

        // Ominous item spawner
        registerDataName(OminousItemSpawner.class, 8, "item");

        // Experience orb
        registerDataName(ExperienceOrb.class, 8, "value");

        // Cushion
        registerDataName(Cushion.class, 8, "color");

        // Falling block
        registerDataName(FallingBlockEntity.class, 8, "spawn_position");

        // Area effect cloud
        registerDataName(AreaEffectCloud.class, 8, "radius");
        registerDataName(AreaEffectCloud.class, 9, "waiting");
        registerDataName(AreaEffectCloud.class, 10, "particle");

        // Fishing hook
        registerDataName(FishingHook.class, 8, "hooked_entity_id");
        registerDataName(FishingHook.class, 9, "catchable");

        // Abstract arrow
        registerDataName(AbstractArrow.class, 8, "abstract_arrow_flags");
        registerDataName(AbstractArrow.class, 9, "piercing_level");
        registerDataName(AbstractArrow.class, 10, "in_ground");

        // Arrow
        registerDataName(Arrow.class, 11, "color");

        // Thrown trident
        registerDataName(ThrownTrident.class, 11, "loyalty_level");
        registerDataName(ThrownTrident.class, 12, "enchantment_glint");

        // Vehicle / Boat
        registerDataName(VehicleEntity.class, 8, "shaking_ticks");
        registerDataName(VehicleEntity.class, 9, "shaking_direction");
        registerDataName(VehicleEntity.class, 10, "damage_taken");
        registerDataName(AbstractBoat.class, 11, "left_paddle_moving");
        registerDataName(AbstractBoat.class, 12, "right_paddle_moving");
        registerDataName(AbstractBoat.class, 13, "bubble_shaking_ticks");

        // End crystal
        registerDataName(EndCrystal.class, 8, "beam_target");
        registerDataName(EndCrystal.class, 9, "showing_bottom");

        // Small fireball
        registerDataName(SmallFireball.class, 8, "item");

        // Fireball
        registerDataName(Fireball.class, 8, "item");

        // Wither skull
        registerDataName(WitherSkull.class, 8, "invulnerable");

        // Firework rocket
        registerDataName(FireworkRocketEntity.class, 8, "item");
        registerDataName(FireworkRocketEntity.class, 9, "shooter_id");
        registerDataName(FireworkRocketEntity.class, 10, "shot_at_angle");

        // Hanging entity
        registerDataName(HangingEntity.class, 8, "direction");

        // Item frame
        registerDataName(ItemFrame.class, 9, "item");
        registerDataName(ItemFrame.class, 10, "rotation");

        // Painting
        registerDataName(Painting.class, 9, "painting_variant");

        // Living entity
        registerDataName(LivingEntity.class, 8, "living_entity_flags");
        registerDataName(LivingEntity.class, 9, "health");
        registerDataName(LivingEntity.class, 10, "potion_effect_color");
        registerDataName(LivingEntity.class, 11, "is_potion_effect_ambient");
        registerDataName(LivingEntity.class, 12, "arrows_in_body");
        registerDataName(LivingEntity.class, 13, "bee_stingers_in_body");
        registerDataName(LivingEntity.class, 14, "bed_location");

        // Avatar / Player
        registerDataName(Avatar.class, 15, "main_hand");
        registerDataName(Avatar.class, 16, "skin_parts");
        registerDataName(Player.class, 17, "additional_hearts");
        registerDataName(Player.class, 18, "score");
        registerDataName(Player.class, 19, "left_shoulder_entity");
        registerDataName(Player.class, 20, "right_shoulder_entity");

        // Armor stand
        registerDataName(ArmorStand.class, 15, "armor_stand_flags");
        registerDataName(ArmorStand.class, 16, "head_rotation");
        registerDataName(ArmorStand.class, 17, "body_rotation");
        registerDataName(ArmorStand.class, 18, "left_arm_rotation");
        registerDataName(ArmorStand.class, 19, "right_arm_rotation");
        registerDataName(ArmorStand.class, 20, "left_leg_rotation");
        registerDataName(ArmorStand.class, 21, "right_leg_rotation");

        // Mannequin
        registerDataName(Mannequin.class, 17, "profile");
        registerDataName(Mannequin.class, 18, "immovable");
        registerDataName(Mannequin.class, 19, "description");

        // Mob
        registerDataName(Mob.class, 15, "mob_flags");

        // Allay
        registerDataName(Allay.class, 16, "dancing");
        registerDataName(Allay.class, 17, "can_duplicate");

        // Copper golem
        registerDataName(CopperGolem.class, 16, "weather_state");
        registerDataName(CopperGolem.class, 17, "copper_golem_state");

        // Bat flags
        registerDataName(Bat.class, 16, "bat_flags");

        // Dolphin
        registerDataName(Dolphin.class, 18, "has_fish");
        registerDataName(Dolphin.class, 19, "moisture_level");

        // Abstract Fish
        registerDataName(AbstractFish.class, 16, "from_bucket");

        // PufferFish
        registerDataName(Pufferfish.class, 17, "puff_state");

        // Salmon
        registerDataName(Salmon.class, 17, "type");

        // Tadpole
        registerDataName(Tadpole.class, 17, "age_locked");

        // Glow squid
        registerDataName(GlowSquid.class, 18, "dark_ticks_remaining");

        // Tropical fish
        registerDataName(TropicalFish.class, 17, "variant");

        // Ageable mob
        registerDataName(AgeableMob.class, 16, "is_baby");
        registerDataName(AgeableMob.class, 17, "age_locked");

        // Armadillo
        registerDataName(Armadillo.class, 18, "state");

        // Chicken
        registerDataName(Chicken.class, 18, "variant");
        registerDataName(Chicken.class, 19, "sound_variant");

        // Cow
        registerDataName(Cow.class, 18, "variant");
        registerDataName(Cow.class, 19, "sound_variant");

        // Happy ghast
        registerDataName(HappyGhast.class, 18, "is_leash_holder");
        registerDataName(HappyGhast.class, 19, "stays_still");

        // Nautilus
        registerDataName(AbstractNautilus.class, 20, "is_dashing");

        // Zombie nautilus
        registerDataName(ZombieNautilus.class, 21, "variant");

        // Sniffer
        registerDataName(Sniffer.class, 18, "sniffer_state");
        registerDataName(Sniffer.class, 19, "finish_dig_time");

        // Abstract horse
        registerDataName(AbstractHorse.class, 18, "horse_flags");

        // Horse
        registerDataName(Horse.class, 19, "variant");

        // Camel
        registerDataName(Camel.class, 19, "is_dashing");
        registerDataName(Camel.class, 20, "last_pose_change");

        // Chested horse
        registerDataName(AbstractChestedHorse.class, 19, "has_chest");

        // Llama
        registerDataName(Llama.class, 20, "strength");
        registerDataName(Llama.class, 21, "variant");

        // Axolotl
        registerDataName(Axolotl.class, 18, "variant");
        registerDataName(Axolotl.class, 19, "playing_dead");
        registerDataName(Axolotl.class, 20, "from_bucket");

        // Bee
        registerDataName(Bee.class, 18, "bee_flags");
        registerDataName(Bee.class, 19, "anger_time");

        // Fox
        registerDataName(Fox.class, 18, "type");
        registerDataName(Fox.class, 19, "fox_flags");
        registerDataName(Fox.class, 20, "first_trusted_uuid");
        registerDataName(Fox.class, 21, "second_trusted_uuid");

        // Frog
        registerDataName(Frog.class, 18, "variant");
        registerDataName(Frog.class, 19, "target_id");

        // Ocelot
        registerDataName(Ocelot.class, 18, "is_trusting");

        // Panda
        registerDataName(Panda.class, 18, "ask_for_bamboo_timer");
        registerDataName(Panda.class, 19, "sneeze_timer");
        registerDataName(Panda.class, 20, "eat_timer");
        registerDataName(Panda.class, 21, "main_gene");
        registerDataName(Panda.class, 22, "hidden_gene");
        registerDataName(Panda.class, 23, "panda_flags");

        // Pig
        registerDataName(Pig.class, 18, "boost_ticks");
        registerDataName(Pig.class, 19, "variant");
        registerDataName(Pig.class, 20, "sound_variant");

        // Rabbit
        registerDataName(Rabbit.class, 18, "type");

        // Turtle
        registerDataName(Turtle.class, 18, "has_egg");
        registerDataName(Turtle.class, 19, "laying_egg");

        // Polar bear
        registerDataName(PolarBear.class, 18, "standing_up");

        // Hoglin
        registerDataName(Hoglin.class, 18, "immune_to_zombification");

        // Mooshroom
        registerDataName(MushroomCow.class, 18, "variant");

        // Sheep
        registerDataName(Sheep.class, 18, "sheep_wool_flags");

        // Strider
        registerDataName(Strider.class, 18, "boost_ticks");
        registerDataName(Strider.class, 19, "shaking");

        // Tamable animal
        registerDataName(TamableAnimal.class, 18, "tamable_animal_flags");
        registerDataName(TamableAnimal.class, 19, "owner");

        // Cat
        registerDataName(Cat.class, 20, "variant");
        registerDataName(Cat.class, 21, "lying");
        registerDataName(Cat.class, 22, "relaxed");
        registerDataName(Cat.class, 23, "collar_color");
        registerDataName(Cat.class, 24, "sound_variant");

        // Wolf
        registerDataName(Wolf.class, 20, "begging");
        registerDataName(Wolf.class, 21, "collar_color");
        registerDataName(Wolf.class, 22, "anger_time");
        registerDataName(Wolf.class, 23, "variant");
        registerDataName(Wolf.class, 24, "sound_variant");

        // Parrot
        registerDataName(Parrot.class, 20, "variant");

        // Abstract villager
        registerDataName(AbstractVillager.class, 18, "head_shake_ticks");

        // Villager
        registerDataName(Villager.class, 19, "villager_data");
        registerDataName(Villager.class, 20, "villager_data_finalized");

        // Iron golem
        registerDataName(IronGolem.class, 16, "iron_golem_flags");

        // Snow golem
        registerDataName(SnowGolem.class, 16, "snow_golem_pumpkin_flags");

        // Shulker
        registerDataName(Shulker.class, 16, "attach_face");
        registerDataName(Shulker.class, 17, "peek");
        registerDataName(Shulker.class, 18, "color");

        // Base piglin
        registerDataName(AbstractPiglin.class, 16, "immune_to_zombification");

        // Piglin
        registerDataName(Piglin.class, 17, "is_baby");
        registerDataName(Piglin.class, 18, "charging_crossbow");
        registerDataName(Piglin.class, 19, "dancing");

        // Blaze
        registerDataName(Blaze.class, 16, "blaze_flags");

        // Creeper
        registerDataName(Creeper.class, 16, "state");
        registerDataName(Creeper.class, 17, "charged");
        registerDataName(Creeper.class, 18, "ignited");

        // Goat
        registerDataName(Goat.class, 18, "screaming");
        registerDataName(Goat.class, 19, "has_left_horn");
        registerDataName(Goat.class, 20, "has_right_horn");

        // Guardian
        registerDataName(Guardian.class, 16, "spikes_retracted");
        registerDataName(Guardian.class, 17, "target_id");

        // Raider
        registerDataName(Raider.class, 16, "celebrating");

        // Pillager
        registerDataName(Pillager.class, 17, "charging_crossbow");

        // Spellcaster illager
        registerDataName(SpellcasterIllager.class, 17, "spell");

        // Witch
        registerDataName(Witch.class, 17, "drinking_potion");

        // Vex
        registerDataName(Vex.class, 16, "vex_flags");

        // Spider
        registerDataName(Spider.class, 16, "spider_flags");

        // Warden
        registerDataName(Warden.class, 16, "anger_level");

        // Wither
        registerDataName(WitherBoss.class, 16, "center_head_target");
        registerDataName(WitherBoss.class, 17, "left_head_target");
        registerDataName(WitherBoss.class, 18, "right_head_target");
        registerDataName(WitherBoss.class, 19, "invulnerable_time");

        // Zoglin
        registerDataName(Zoglin.class, 16, "is_baby");

        // Zombie
        registerDataName(Zombie.class, 16, "is_baby");
        registerDataName(Zombie.class, 17, "type"); // Unused
        registerDataName(Zombie.class, 18, "converting_in_water");
        registerDataName(Zombie.class, 19, "converting_in_powder_snow");

        // Zombie villager
        registerDataName(ZombieVillager.class, 20, "is_converting");
        registerDataName(ZombieVillager.class, 21, "villager_data");
        registerDataName(ZombieVillager.class, 22, "villager_data_finalized");

        // Skeleton
        registerDataName(Skeleton.class, 16, "converting_in_powder_snow");

        // Bogged
        registerDataName(Bogged.class, 16, "sheared");

        // Creaking
        registerDataName(Creaking.class, 16, "can_move");
        registerDataName(Creaking.class, 17, "is_active");
        registerDataName(Creaking.class, 18, "is_tearing_down");
        registerDataName(Creaking.class, 19, "home_pos");

        // Enderman
        registerDataName(Enderman.class, 16, "carried_block");
        registerDataName(Enderman.class, 17, "screaming");
        registerDataName(Enderman.class, 18, "staring");

        // Ender dragon
        registerDataName(EnderDragon.class, 16, "phase");

        // Ghast
        registerDataName(Ghast.class, 16, "attacking");

        // Phantom
        registerDataName(Phantom.class, 16, "size");

        // Abstract cube mob (Slime / MagmaCube)
        registerDataName(AbstractCubeMob.class, 18, "size");

        // Sulfur cube
        registerDataName(SulfurCube.class, 19, "max_fuse");
        registerDataName(SulfurCube.class, 20, "from_bucket");

        // Abstract minecart
        registerDataName(AbstractMinecart.class, 11, "display_block_id");
        registerDataName(AbstractMinecart.class, 12, "display_block_y");

        // Minecart furnace
        registerDataName(MinecartFurnace.class, 13, "has_fuel");

        // Minecart command block
        registerDataName(MinecartCommandBlock.class, 13, "command");
        registerDataName(MinecartCommandBlock.class, 14, "last_output");

        // Primed TNT
        registerDataName(PrimedTnt.class, 8, "fuse_ticks");
        registerDataName(PrimedTnt.class, 9, "block_state");
    }

    public static int getIdForName(Class<? extends Entity> entityClass, String name) {
        Class<?> currentClass = entityClass;
        int id = getIdFromClass(currentClass, name);
        while (id == -1) {
            currentClass = currentClass.getSuperclass();
            if (currentClass == Object.class) {
                break;
            }
            id = getIdFromClass(currentClass, name);
        }
        return id;
    }

    private static int getIdFromClass(Class<?> entityClass, String name) {
        Map<String, Integer> nameToId = entityDataNames.get(entityClass);
        int id = nameToId != null ? nameToId.getOrDefault(name, -1) : -1;
        if (id == -1 && ArgumentHelper.matchesInteger(name)) {
            id = new ElementTag(name).asInt();
        }
        return id;
    }
}
