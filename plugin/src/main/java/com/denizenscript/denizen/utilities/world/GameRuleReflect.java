package com.denizenscript.denizen.utilities.world;

import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.utilities.ReflectionHelper;
import org.bukkit.GameRule;
import org.bukkit.World;

import java.lang.invoke.MethodHandle;

public class GameRuleReflect {

    private static final MethodHandle GAMERULE_VALUES = ReflectionHelper.getMethodHandle(GameRule.class, "values");
    private static final MethodHandle GAMERULE_GET_BY_NAME = ReflectionHelper.getMethodHandle(GameRule.class, "getByName", String.class);
    private static final MethodHandle GAMERULE_GET_TYPE = ReflectionHelper.getMethodHandle(GameRule.class, "getType");

    public static final boolean MODERN_GAMERULE_NAMING = true;
    public static final GameRule<Boolean> WEATHER_CYCLE_GAMERULE = getByName("advance_weather");

    public static GameRule<?>[] values() {
        try {
            return (GameRule<?>[]) GAMERULE_VALUES.invokeExact();
        }
        catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> GameRule<T> getByName(String name) {
        try {
            return (GameRule<T>) GAMERULE_GET_BY_NAME.invokeExact(name);
        }
        catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    public static String getName(GameRule<?> gameRule) {
        return Utilities.keyedToString(gameRule);
    }

    public static Class<?> getType(GameRule<?> gameRule) {
        try {
            return (Class<?>) GAMERULE_GET_TYPE.invokeExact(gameRule);
        }
        catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }

    public static <T> T getValue(World world, GameRule<T> gameRule) {
        return world.isGameRule(getName(gameRule)) ? world.getGameRuleValue(gameRule) : null;
    }
}
