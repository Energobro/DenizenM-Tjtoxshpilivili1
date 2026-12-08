package com.denizenscript.denizen.scripts.commands.world;

import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.NMSVersion;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizen.utilities.entity.FakeEntity;
import com.denizenscript.denizencore.exceptions.InvalidArgumentsException;
import com.denizenscript.denizencore.objects.Argument;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.scripts.ScriptEntry;
import com.denizenscript.denizencore.scripts.commands.AbstractCommand;
import com.denizenscript.denizencore.utilities.CoreConfiguration;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public class PlaySoundCommand extends AbstractCommand {

    public PlaySoundCommand() {
        setName("playsound");
        setSyntax("playsound (<location>|...) (<player>|...) (targets:<player>|...) (source:<entity>) [sound:<name>] (volume:<#.#>) (pitch:<#.#>) (custom) (sound_category:<category_name>)");
        setRequiredArguments(2, 9);
        isProcedural = false;
        setBooleansHandled("custom");
        setPrefixesHandled("sound_category", "pitch", "volume", "source");
        // Same as playeffect: a sound is sent and forgotten, so an async script needn't stop and wait for the main thread to send it.
        setAsyncDeferrable(true);
    }

    @Override
    public boolean isAsyncSafe(ScriptEntry scriptEntry) {
        // Safe only when the line names its listeners with an explicit 'targets:'. Checked against the server's own jar:
        // CraftWorld.playSound opens seven overloads with AsyncCatcher.catchOp("play sound"), while CraftPlayer.playSound has no AsyncCatcher
        // at all and goes straight to the connection. Off-thread the world form would therefore throw, and execute() catches that into a
        // debug-level "Unable to play sound" - a silently missing sound rather than an error anyone would see.
        // A 'targets:' on the line means parseArgs has filled 'entities', so execute cannot reach the branch that goes through the world:
        // the branches left all play per player, 'source:' included - CraftPlayer's entity overloads have no AsyncCatcher either, while
        // CraftWorld's reach one through the timed form they delegate to. The plain unprefixed forms cannot be marked, and not for want of trying - locations and
        // players are told apart by type-matching positional arguments inside parseArgs, and this method is asked before parseArgs runs.
        // That is what 'targets:' exists for; it was added rather than changing how the old forms are written, so those keep working as before.
        // The other half of making this true is the sound packet handler, which fires the 'player hears sound' event and resolves an entity
        // through the live world - it now hands itself to the main thread when it isn't already there, the way the actionbar handler does.
        return scriptEntry.hasRawArgumentPrefix("targets") || scriptEntry.hasRawArgumentPrefix("target") || scriptEntry.hasRawArgumentPrefix("t");
    }

    // <--[command]
    // @Name PlaySound
    // @Syntax playsound (<location>|...) (<player>|...) (targets:<player>|...) (source:<entity>) [sound:<name>] (volume:<#.#>) (pitch:<#.#>) (custom) (sound_category:<category_name>)
    // @Required 2
    // @Maximum 9
    // @Short Plays a sound at the location, from an entity, or to a list of players.
    // @Synonyms Noise
    // @Group world
    //
    // @Description
    // Plays a sound to a player or nearby players at a location.
    // The sound is played through the player's client just like any other sounds in Minecraft.
    //
    // For a list of all sounds, check <@link url https://jd.papermc.io/paper/org/bukkit/Sound.html>
    //
    // Sounds are by default played under their normal sound type (eg zombie sounds are under the type Mobs/Animals).
    // You can optionally instead specify an alternate sound category to use.
    // For a list of all valid sound categories, check <@link url https://jd.papermc.io/paper/org/bukkit/SoundCategory.html>
    //
    // Specifying a player or list of players (without a location) will only play the sound for each player:
    // vanilla sounds will follow the player as they move, while 'custom' sounds play from their current location (and do not follow them).
    // Those players may be given as a plain unprefixed list, or with the 'targets:' prefix - the two are the same input, but only the prefixed
    // form can run off the main thread, since it is the only one an async script can recognize as naming its listeners before it parses the line.
    // If a location is specified, it will play the sound for any players that are near the location specified.
    // If both players and locations are specified, will play the sound for only those players at those locations.
    //
    // Optionally specify 'source:<entity>' to play the sound from that entity instead of from a fixed point, which makes the sound follow it
    // as it moves, and makes it stop early if the entity dies or unloads - this is how vanilla mob sounds work.
    // With no players given, everyone in range of the entity hears it. With players given, only they hear it.
    // A fake entity from <@link command fakespawn> works as a source, but only for the players it was faked to, as nobody else knows it exists:
    // with no players given the sound goes to exactly those players, and a 'targets:' player who cannot see the entity hears nothing.
    // A 'source:' cannot be combined with a location, as the two both say where the sound comes from.
    //
    // Optionally, specify 'custom' to play a custom sound added by a resource pack, changing the sound name to something like 'random.click'
    //
    // Optionally specify a pitch value (defaults to 1.0). A pitch from 0.0 to 1.0 will be deeper (sounds like a demon), and above 1.0 will be higher pitched (sounds like a fairy).
    //
    // Optionally specify a volume value (defaults to 1.0). A volume from 0.0 to 1.0 will be quieter than normal.
    // A volume above 1.0 however will not be louder - instead it will be audible from farther (approximately 1 extra chunk of distance per value, eg 2.0 is 2 more chunks, 5.0 is 5 more chunks, etc.).
    //
    // @Tags
    // <server.sound_keys>
    // <server.sound_types>
    //
    // @Usage
    // Use to play a sound for a player
    // - playsound <player> sound:ENTITY_EXPERIENCE_ORB_PICKUP pitch:1
    // @Usage
    // Use to play a sound at a location for all nearby
    // - playsound <player.location> sound:ENTITY_PLAYER_LEVELUP
    // @Usage
    // Use to notify all players with a sound
    // - playsound <server.online_players> sound:ENTITY_PLAYER_LEVELUP volume:0.5 pitch:0.8
    // @Usage
    // Use to notify all players with a sound from an async script, without stopping for the main thread
    // - playsound targets:<server.online_players> sound:ENTITY_PLAYER_LEVELUP volume:0.5 pitch:0.8
    // @Usage
    // Use to play a sound that follows an entity as it moves, for everyone nearby
    // - playsound source:<[npc]> sound:ENTITY_ENDER_DRAGON_GROWL volume:2
    // @Usage
    // Use to play a sound that follows an entity, heard by one player only
    // - playsound source:<[npc]> targets:<player> sound:ENTITY_WARDEN_HEARTBEAT
    // -->

    @Override
    public void addCustomTabCompletions(TabCompletionsBuilder tab) {
        tab.addWithPrefix("sound:", Utilities.listTypes(Sound.class));
    }

    @Override
    public void parseArgs(ScriptEntry scriptEntry) throws InvalidArgumentsException {
        for (Argument arg : scriptEntry) {
            // Checked first so a prefixed 'targets:' always claims its argument, rather than being left to the positional type-matching below.
            // Same input as the unprefixed player list, stored under the same key - the prefix exists so that the line can be recognized as
            // naming its listeners before it is parsed. See isAsyncSafe.
            if (!scriptEntry.hasObject("entities")
                    && arg.matchesPrefix("targets", "target", "t")
                    && arg.matchesArgumentList(PlayerTag.class)) {
                scriptEntry.addObject("entities", arg.asType(ListTag.class).filter(PlayerTag.class, scriptEntry));
            }
            else if (!scriptEntry.hasObject("locations")
                    && arg.matchesArgumentList(LocationTag.class)) {
                scriptEntry.addObject("locations", arg.asType(ListTag.class).filter(LocationTag.class, scriptEntry));
            }
            else if (!scriptEntry.hasObject("entities")
                    && arg.matchesArgumentList(PlayerTag.class)) {
                scriptEntry.addObject("entities", arg.asType(ListTag.class).filter(PlayerTag.class, scriptEntry));
            }
            else if (!scriptEntry.hasObject("sound")
                    && arg.limitToOnlyPrefix("sound")) {
                scriptEntry.addObject("sound", arg.asElement());
            }
            else {
                arg.reportUnhandled();
            }
        }
        if (!scriptEntry.hasObject("sound")) {
            throw new InvalidArgumentsException("Missing sound argument!");
        }
        boolean hasSource = scriptEntry.hasRawArgumentPrefix("source");
        if (hasSource && scriptEntry.hasObject("locations")) {
            throw new InvalidArgumentsException("Cannot specify both a location and a 'source:' entity - the sound comes from one or the other.");
        }
        if (!hasSource && !scriptEntry.hasObject("locations") && !scriptEntry.hasObject("entities")) {
            throw new InvalidArgumentsException("Missing location argument!");
        }
    }

    @Override
    public void execute(ScriptEntry scriptEntry) {
        List<LocationTag> locations = (List<LocationTag>) scriptEntry.getObject("locations");
        List<PlayerTag> players = (List<PlayerTag>) scriptEntry.getObject("entities");
        EntityTag source = scriptEntry.argForPrefix("source", EntityTag.class, true);
        ElementTag soundElement = scriptEntry.getElement("sound");
        ElementTag volumeElement = scriptEntry.argForPrefixAsElement("volume", "1");
        ElementTag pitchElement = scriptEntry.argForPrefixAsElement("pitch", "1");
        boolean custom = scriptEntry.argAsBoolean("custom");
        ElementTag sound_category = scriptEntry.argForPrefixAsElement("sound_category", "MASTER");
        if (scriptEntry.dbCallShouldDebug()) {
            Debug.report(scriptEntry, getName(), db("locations", locations), db("entities", players), db("source", source), soundElement, volumeElement, pitchElement, db("custom", custom));
        }
        String sound = soundElement.asString();
        float volume = volumeElement.asFloat();
        float pitch = pitchElement.asFloat();
        String category = sound_category.asString().toUpperCase();
        SoundCategory categoryEnum = category != null ? new ElementTag(category).asEnum(SoundCategory.class) : null;
        if (categoryEnum == null) {
            categoryEnum = SoundCategory.MASTER;
        }
        try {
            if (source != null) {
                Entity sourceEntity = source.getBukkitEntity();
                if (sourceEntity == null) {
                    Debug.echoError(scriptEntry, "Cannot play a sound from entity '" + source.identify() + "': it is not spawned.");
                    return;
                }
                List<PlayerTag> hearers = players;
                if (hearers == null && source.isFake) {
                    FakeEntity fake = FakeEntity.idsToEntities.get(source.getUUID());
                    if (fake == null) {
                        Debug.echoError(scriptEntry, "Cannot play a sound from entity '" + source.identify() + "': not listed in fake-entity map.");
                        return;
                    }
                    hearers = new ArrayList<>(fake.players.size());
                    for (PlayerTag player : fake.players) {
                        if (player.isOnline()) {
                            hearers.add(player);
                        }
                    }
                }
                if (hearers == null) {
                    if (custom) {
                        sourceEntity.getWorld().playSound(sourceEntity, sound, categoryEnum, volume, pitch);
                    }
                    else {
                        sourceEntity.getWorld().playSound(sourceEntity, Utilities.elementToEnumlike(soundElement, Sound.class), categoryEnum, volume, pitch);
                    }
                }
                else {
                    for (PlayerTag player : hearers) {
                        if (custom) {
                            player.getPlayerEntity().playSound(sourceEntity, sound, categoryEnum, volume, pitch);
                        }
                        else {
                            player.getPlayerEntity().playSound(sourceEntity, Utilities.elementToEnumlike(soundElement, Sound.class), categoryEnum, volume, pitch);
                        }
                    }
                }
            }
            else if (players == null) {
                if (custom) {
                    for (LocationTag location : locations) {
                        location.getWorld().playSound(location, sound, categoryEnum, volume, pitch);
                    }
                }
                else {
                    for (LocationTag location : locations) {
                        location.getWorld().playSound(location, Utilities.elementToEnumlike(soundElement, Sound.class), categoryEnum, volume, pitch);
                    }
                }
            }
            else if (locations != null) {
                for (LocationTag location : locations) {
                    for (PlayerTag player : players) {
                        if (custom) {
                            player.getPlayerEntity().playSound(location, sound, categoryEnum, volume, pitch);
                        }
                        else {
                            player.getPlayerEntity().playSound(location, Utilities.elementToEnumlike(soundElement, Sound.class), categoryEnum, volume, pitch);
                        }
                    }
                }
            }
            else {
                for (PlayerTag player : players) {
                    if (custom) {
                        player.getPlayerEntity().playSound(player.getLocation(), sound, categoryEnum, volume, pitch);
                    }
                    else {
                        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_18)) {
                            player.getPlayerEntity().playSound(player.getPlayerEntity(), Utilities.elementToEnumlike(soundElement, Sound.class), categoryEnum, volume, pitch);
                        }
                        else {
                            player.getPlayerEntity().playSound(player.getLocation(), Utilities.elementToEnumlike(soundElement, Sound.class), categoryEnum, volume, pitch);
                        }
                    }
                }
            }
        }
        catch (Exception e) {
            Debug.echoDebug(scriptEntry, "Unable to play sound.");
            if (CoreConfiguration.debugVerbose) {
                Debug.echoError(e);
            }
        }
    }
}
