package com.denizenscript.denizen.paper.properties;

import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.destroystokyo.paper.ClientOption;
import com.destroystokyo.paper.SkinParts;
import net.kyori.adventure.util.TriState;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class PaperPlayerExtensions {

    public static void register() {

        // <--[tag]
        // @attribute <PlayerTag.affects_monster_spawning>
        // @returns ElementTag(Boolean)
        // @mechanism PlayerTag.affects_monster_spawning
        // @group paper
        // @Plugin Paper
        // @description
        // Returns whether the player affects monster spawning. When false, no monsters will spawn naturally because of this player.
        //
        // @example
        // # Check whether natural monster spawning is disabled around the player.
        // - if !<player.affects_monster_spawning>:
        //     - narrate "Monsters will not naturally spawn around you."
        // -->
        PlayerTag.registerOnlineOnlyTag(ElementTag.class, "affects_monster_spawning", (attribute, object) -> {
            return new ElementTag(object.getPlayerEntity().getAffectsSpawning());
        });

        // <--[tag]
        // @attribute <PlayerTag.client_options>
        // @returns MapTag
        // @group paper
        // @Plugin Paper
        // @description
        // Returns the player's client options.
        // The output map contains the following keys:
        // - 'allow_server_listings' (ElementTag(Boolean)): whether the player allows server listings. Available only on MC 1.19+.
        // - 'chat_colors_enabled' (ElementTag(Boolean)): whether the player has chat colors enabled.
        // - 'chat_visibility' (ElementTag): the player's current chat visibility option. Possible output values are: FULL, SYSTEM, HIDDEN, and UNKNOWN.
        // - 'locale' (ElementTag): the player's current locale.
        // - 'main_hand' (ElementTag): the player's main hand, either LEFT or RIGHT.
        // - 'skin_parts' (MapTag): which skin parts the player has enabled. The output map contains the following keys:
        //   - 'cape' (ElementTag(Boolean)): whether the player's cape is enabled.
        //   - 'hat' (ElementTag(Boolean)): whether the player's hat is enabled.
        //   - 'jacket' (ElementTag(Boolean)): whether the player's jacket is enabled.
        //   - 'left_sleeve' (ElementTag(Boolean)): whether the player's left sleeve is enabled.
        //   - 'right_sleeve' (ElementTag(Boolean)): whether the player's right sleeve is enabled.
        //   - 'left_pants' (ElementTag(Boolean)): whether the player's left pants is enabled.
        //   - 'right_pants' (ElementTag(Boolean)): whether the player's right pants is enabled.
        // - 'text_filtering_enabled' (ElementTag(Boolean)): whether the player has text filtering enabled. Available only on MC 1.19+.
        // - 'view_distance' (ElementTag(Number)): the player's current view distance.
        //
        // @example
        // # Narrate the player's client locale from their client options.
        // - narrate "Locale: <player.client_options.get[locale]>"
        // -->
        PlayerTag.registerOnlineOnlyTag(MapTag.class, "client_options", (attribute, object) -> {
            MapTag map = new MapTag();
            Player player = object.getPlayerEntity();
            map.putObject("allow_server_listings", new ElementTag(player.getClientOption(ClientOption.ALLOW_SERVER_LISTINGS)));
            map.putObject("text_filtering_enabled", new ElementTag(player.getClientOption(ClientOption.TEXT_FILTERING_ENABLED)));
            map.putObject("chat_colors_enabled", new ElementTag(player.getClientOption(ClientOption.CHAT_COLORS_ENABLED)));
            map.putObject("chat_visibility", new ElementTag(player.getClientOption(ClientOption.CHAT_VISIBILITY)));
            map.putObject("locale", new ElementTag(player.getClientOption(ClientOption.LOCALE)));
            map.putObject("main_hand", new ElementTag(player.getClientOption(ClientOption.MAIN_HAND)));
            MapTag skinParts = new MapTag();
            SkinParts parts = player.getClientOption(ClientOption.SKIN_PARTS);
            skinParts.putObject("cape", new ElementTag(parts.hasCapeEnabled()));
            skinParts.putObject("hat", new ElementTag(parts.hasHatsEnabled()));
            skinParts.putObject("jacket", new ElementTag(parts.hasJacketEnabled()));
            skinParts.putObject("left_sleeve", new ElementTag(parts.hasLeftSleeveEnabled()));
            skinParts.putObject("right_sleeve", new ElementTag(parts.hasRightSleeveEnabled()));
            skinParts.putObject("left_pants", new ElementTag(parts.hasLeftPantsEnabled()));
            skinParts.putObject("right_pants", new ElementTag(parts.hasRightPantsEnabled()));
            map.putObject("skin_parts", skinParts);
            map.putObject("view_distance", new ElementTag(player.getClientOption(ClientOption.VIEW_DISTANCE)));
            return map;
        });

        // <--[tag]
        // @attribute <PlayerTag.view_distance>
        // @returns ElementTag(Number)
        // @mechanism PlayerTag.view_distance
        // @group paper
        // @Plugin Paper
        // @description
        // Returns this player's view distance, or the view distance of the world they're in if unset.
        //
        // @example
        // # Narrate the player's current server-side view distance.
        // - narrate "Your view distance is <player.view_distance> chunks."
        // -->
        PlayerTag.registerOnlineOnlyTag(ElementTag.class, "view_distance", (attribute, object) -> {
            return new ElementTag(object.getPlayerEntity().getViewDistance());
        });

        // <--[mechanism]
        // @object PlayerTag
        // @name affects_monster_spawning
        // @input ElementTag(Boolean)
        // @Plugin Paper
        // @group paper
        // @description
        // Sets whether this player affects monster spawning. When false, no monsters will spawn naturally because of this player.
        // @tags
        // <PlayerTag.affects_monster_spawning>
        //
        // @example
        // # Prevent natural monster spawning around the player.
        // - adjust <player> affects_monster_spawning:false
        // -->
        PlayerTag.registerOnlineOnlyMechanism("affects_monster_spawning", ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getPlayerEntity().setAffectsSpawning(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object PlayerTag
        // @name firework_boost
        // @input ItemTag
        // @Plugin Paper
        // @group paper
        // @description
        // Firework boosts the player with the specified firework rocket.
        // The player must be gliding.
        //
        // @example
        // # Boost a gliding player with a firework rocket.
        // - if <player.gliding>:
        //     - adjust <player> firework_boost:<item[firework_rocket]>
        // -->
        PlayerTag.registerOnlineOnlyMechanism("firework_boost", ItemTag.class, (object, mechanism, input) -> {
            if (!object.getPlayerEntity().isGliding()) {
                mechanism.echoError("Cannot adjust 'firework_boost': player must be gliding.");
                return;
            }
            if (input.getBukkitMaterial() != Material.FIREWORK_ROCKET) {
                mechanism.echoError("Invalid input item '" + input + "': must be a firework rocket.");
                return;
            }
            object.getPlayerEntity().boostElytra(input.getItemStack());
        });

        // <--[mechanism]
        // @object PlayerTag
        // @name fake_op_level
        // @input ElementTag(Number)
        // @Plugin Paper
        // @group paper
        // @description
        // Sends a fake operator level to the client, enabling clientside op-required features like the debug gamemode hotkey (F3+F4).
        // Input should be a number from 0 to 4, 0 indicating not op and 4 indicating maximum level op.
        // The input number value corresponds to "op-permission-level" in the server.properties. See also <@link url https://minecraft.wiki/w/Permission_level>
        // This will be reset when a player rejoins, changes world, has their real op status changed, ...
        //
        // @example
        // # Send fake operator level 4 to the player's client to enable client-side op hotkeys.
        // - adjust <player> fake_op_level:4
        // -->
        PlayerTag.registerOnlineOnlyMechanism("fake_op_level", ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                int level = input.asInt();
                if (level < 0 || level > 4) {
                    mechanism.echoError("Invalid fake_op_level '" + level + "': must be between 0 and 4.");
                    return;
                }
                object.getPlayerEntity().sendOpLevel((byte) level);
            }
        });

        // <--[mechanism]
        // @object PlayerTag
        // @name view_distance
        // @input ElementTag(Number)
        // @Plugin Paper
        // @group paper
        // @description
        // Sets this player's view distance. Input must be a number between 2 and 32.
        // This will be reset when a player rejoins. Provide no input to unset.
        // @tags
        // <PlayerTag.view_distance>
        //
        // @example
        // # Set the player's personal view distance to 8 chunks.
        // - adjust <player> view_distance:8
        // -->
        PlayerTag.registerOnlineOnlyMechanism("view_distance", (object, mechanism) -> {
            if (!mechanism.hasValue()) {
                object.getPlayerEntity().setViewDistance(-1);
            }
            else if (mechanism.requireInteger()) {
                int distance = mechanism.getValue().asInt();
                if (distance < 2 || distance > 32) {
                    mechanism.echoError("Invalid view distance '" + distance + "': must be between 2 and 32.");
                    return;
                }
                object.getPlayerEntity().setViewDistance(distance);
            }
        });

        PlayerTag.registerOnlineOnlyTag(ElementTag.class, "flying_fall_damage", (attribute, object) -> {
            return new ElementTag(object.getPlayerEntity().hasFlyingFallDamage().toBooleanOrElse(false));
        });

        PlayerTag.registerOnlineOnlyMechanism("add_tab_completions", ListTag.class, (object, mechanism, input) -> {
            object.getPlayerEntity().addAdditionalChatCompletions(input);
        });

        PlayerTag.registerOnlineOnlyMechanism("remove_tab_completions", ListTag.class, (object, mechanism, input) -> {
            object.getPlayerEntity().removeAdditionalChatCompletions(input);
        });

        PlayerTag.registerOnlineOnlyMechanism("flying_fall_damage", ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getPlayerEntity().setFlyingFallDamage(TriState.byBoolean(input.asBoolean()));
            }
        });
    }
}
