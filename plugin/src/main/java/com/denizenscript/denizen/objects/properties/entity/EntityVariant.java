package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.utilities.PaperAPITools;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.utilities.ReflectionHelper;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import org.bukkit.entity.*;

import java.lang.invoke.MethodHandle;

public class EntityVariant extends EntityProperty<ElementTag> {

    // TODO: once the plugin.yml API version is 1.21, replace with direct method calls (see https://github.com/DenizenScript/Denizen/pull/2727)
    public static final MethodHandle COW_GET_VARIANT, COW_SET_VARIANT;

    static {
        Class<?> cowClass = ReflectionHelper.getClassOrThrow("org.bukkit.entity.Cow");
        COW_GET_VARIANT = ReflectionHelper.getMethodHandle(cowClass, "getVariant");
        COW_SET_VARIANT = ReflectionHelper.getMethodHandle(cowClass, "setVariant", Cow.Variant.class);
    }

    // <--[property]
    // @object EntityTag
    // @name variant
    // @input ElementTag
    // @description
    // Controls which variant a chicken, copper golem, cow, pig, wolf, or zombie nautilus is.
    // A list of valid chicken variants can be found at <@link url https://jd.papermc.io/paper/org/bukkit/entity/Chicken.Variant.html>.
    // A list of valid copper golem variants can be found at <@link url https://jd.papermc.io/paper/io/papermc/paper/world/WeatheringCopperState.html>.
    // A list of valid cow variants can be found at <@link url https://jd.papermc.io/paper/org/bukkit/entity/Cow.Variant.html>.
    // A list of valid pig variants can be found at <@link url https://jd.papermc.io/paper/org/bukkit/entity/Pig.Variant.html>.
    // A list of valid wolf variants can be found at <@link url https://jd.papermc.io/paper/org/bukkit/entity/Wolf.Variant.html>.
    // A list of valid zombie nautilus variants can be found at <@link url https://jd.papermc.io/paper/org/bukkit/entity/ZombieNautilus.Variant.html>.
    // -->

    public static boolean describes(EntityTag entityTag) {
        Entity entity = entityTag.getBukkitEntity();
        return entity instanceof Wolf
                || entity instanceof Chicken
                || entity instanceof CopperGolem
                || entity.getType() == EntityType.COW
                || entity instanceof Pig
                || entity instanceof ZombieNautilus;
    }

    @Override
    public ElementTag getPropertyValue() {
        if (getEntity() instanceof Wolf wolf) {
            return new ElementTag(Utilities.namespacedKeyToString(wolf.getVariant().getKey()), true);
        }
        else if (getEntity() instanceof Chicken chicken) {
            return new ElementTag(Utilities.namespacedKeyToString(chicken.getVariant().getKey()), true);
        }
        else if (getEntity() instanceof CopperGolem copperGolem) {
            return new ElementTag(PaperAPITools.instance.getCopperGolemState(copperGolem), true);
        }
        else if (getEntity() instanceof Cow cow) {
            try {
                return new ElementTag(Utilities.namespacedKeyToString(((Cow.Variant) COW_GET_VARIANT.invoke(cow)).getKey()), true);
            }
            catch (Throwable e) {
                Debug.echoError(e);
                return null;
            }
        }
        else if (getEntity() instanceof Pig pig) {
            return new ElementTag(Utilities.namespacedKeyToString(pig.getVariant().getKey()), true);
        }
        else if (getEntity() instanceof ZombieNautilus zombieNautilus) {
            return new ElementTag(Utilities.namespacedKeyToString(zombieNautilus.getVariant().getKey()), true);
        }
        return null;
    }

    @Override
    public void setPropertyValue(ElementTag variant, Mechanism mechanism) {
        if (getEntity() instanceof Wolf wolf) {
            Wolf.Variant wolfVariant = Utilities.elementToRequiredEnumLike(variant, Wolf.Variant.class, mechanism);
            if (wolfVariant != null) {
                wolf.setVariant(wolfVariant);
            }
        }
        else if (getEntity() instanceof Chicken chicken) {
            Chicken.Variant chickenVariant = Utilities.elementToRequiredEnumLike(variant, Chicken.Variant.class, mechanism);
            if (chickenVariant != null) {
                chicken.setVariant(chickenVariant);
            }
        }
        else if (getEntity() instanceof CopperGolem copperGolem) {
            PaperAPITools.instance.setCopperGolemState(variant, copperGolem, mechanism);
        }
        else if (getEntity() instanceof Cow cow) {
            Cow.Variant cowVariant = Utilities.elementToRequiredEnumLike(variant, Cow.Variant.class, mechanism);
            if (cowVariant != null) {
                try {
                    COW_SET_VARIANT.invoke(cow, cowVariant);
                }
                catch (Throwable e) {
                    Debug.echoError(e);
                }
            }
        }
        else if (getEntity() instanceof Pig pig) {
            Pig.Variant pigVariant = Utilities.elementToRequiredEnumLike(variant, Pig.Variant.class, mechanism);
            if (pigVariant != null) {
                pig.setVariant(pigVariant);
            }
        }
        else if (getEntity() instanceof ZombieNautilus zombieNautilus) {
            ZombieNautilus.Variant zombieNautilusVariant = Utilities.elementToRequiredEnumLike(variant, ZombieNautilus.Variant.class, mechanism);
            if (zombieNautilusVariant != null) {
                zombieNautilus.setVariant(zombieNautilusVariant);
            }
        }
    }

    @Override
    public String getPropertyId() {
        return "variant";
    }

    public static void register() {
        autoRegister("variant", EntityVariant.class, ElementTag.class, false);
    }
}
