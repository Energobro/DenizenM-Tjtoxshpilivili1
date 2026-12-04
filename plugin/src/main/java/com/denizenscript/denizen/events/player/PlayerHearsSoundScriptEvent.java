package com.denizenscript.denizen.events.player;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizen.utilities.packets.NetworkInterceptHelper;
import com.denizenscript.denizencore.events.ScriptEvent;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Registry;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

public class PlayerHearsSoundScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player hears sound
    //
    // @Group Player
    //
    // @Triggers when a player receives a sound packet from the server.
    //
    // @Cancellable true
    //
    // @Location true
    //
    // @Switch key:<sound_key> to only process the event if the sound matches the modern Minecraft sound key.
    // @Switch thread:network to run the path right away on the thread that sends the sound, without waiting for the main thread. A sound played from an entity still goes to the main thread, as finding the entity requires it. See <@link language Network Thread Events>.
    //
    // @Context
    // <context.sound_key> returns an ElementTag of the modern Minecraft sound key.
    // <context.sound_name> returns an ElementTag of the sound's Bukkit name.
    // <context.category> returns the name of the category the sound is from.
    // <context.is_custom> returns 'true' if the sound is custom, otherwise false.
    // <context.source_entity> returns the entity this sound came from (if any).
    // <context.location> returns the location the sound will play at.
    // <context.volume> returns the volume level.
    // <context.pitch> returns the pitch.
    //
    // @Player Always.
    //
    // @example
    // # Alerts the player with an actionbar warning when they hear a creeper priming.
    // on player hears sound key:entity.creeper.primed:
    // - actionbar "<&c>Creeper priming at <context.location.simple>!"
    //
    // @example
    // # Silences chest opening sounds directly on the network thread without waiting for the main tick.
    // on player hears sound key:block.chest.open thread:network:
    // - determine cancelled
    // -->

    public PlayerHearsSoundScriptEvent() {
        instance = this;
        registerCouldMatcher("player hears sound");
        registerSwitches("key", "thread");
    }

    public static PlayerHearsSoundScriptEvent instance;

    public Player player;
    public String soundName;
    public String category;
    public boolean isCustom;
    public Entity entity;
    public Location location;
    public float volume, pitch;

    @Override
    public boolean matches(ScriptPath path) {
        if (!threadMatches(path)) {
            return false;
        }
        if (!runInCheck(path, location)) {
            return false;
        }
        if (!runGenericSwitchCheck(path, "key", soundName)) {
            return false;
        }
        return super.matches(path);
    }

    @Override
    public ScriptEntryData getScriptEntryData() {
        return new BukkitScriptEntryData(player);
    }

    @Override
    public void init() {
        NetworkInterceptHelper.enable();
        super.init();
        buildThreadSplit();
    }

    @Override
    public void destroy() {
        entity = null;
        player = null;
        location = null;
        super.destroy();
    }

    @Override
    public ObjectTag getContext(String name) {
        switch (name) {
            case "sound_key": return new ElementTag(soundName);
            case "sound_name": {
                if (isCustom || soundName == null) {
                    return null;
                }
                try {
                    org.bukkit.Sound sound = Registry.SOUNDS.get(Utilities.parseNamespacedKey(soundName));
                    return sound == null ? null : Utilities.enumLikeToLegacyElement(sound);
                }
                catch (IllegalArgumentException ex) {
                    return null;
                }
            }
            case "category": return new ElementTag(category);
            case "is_custom": return new ElementTag(isCustom);
            case "source_entity": return entity == null ? null : new EntityTag(entity);
            case "location": return location == null ? null : new LocationTag(location);
            case "volume": return new ElementTag(volume);
            case "pitch": return new ElementTag(pitch);
        }
        return super.getContext(name);
    }

    public boolean run(Player player, String soundName, String category, boolean isCustom, Entity entity, Location location, float volume, float pitch) {
        ThreadSplit split = threadSplit;
        if (split != null && !Bukkit.isPrimaryThread()) {
            PlayerHearsSoundScriptEvent copy = (PlayerHearsSoundScriptEvent) clone();
            copy.fill(player, soundName, category, isCustom, entity, location, volume, pitch);
            try {
                return copy.fireSplitAndWait(split).cancelled;
            }
            catch (Throwable ex) {
                Debug.echoError(ex);
                return false;
            }
        }
        if (!Bukkit.isPrimaryThread()) {
            PlayerHearsSoundScriptEvent copy = (PlayerHearsSoundScriptEvent) clone();
            copy.fill(player, soundName, category, isCustom, entity, location, volume, pitch);
            return copy.fire().cancelled;
        }
        fill(player, soundName, category, isCustom, entity, location, volume, pitch);
        ScriptEvent fired = fire();
        return fired.cancelled;
    }

    public void fill(Player player, String soundName, String category, boolean isCustom, Entity entity, Location location, float volume, float pitch) {
        this.cancelled = false;
        this.perFireContext = null;
        this.player = player;
        this.soundName = soundName;
        this.category = category;
        this.isCustom = isCustom;
        this.entity = entity;
        this.location = location == null ? (entity == null ? null : entity.getLocation()) : location;
        this.volume = volume;
        this.pitch = pitch;
    }
}
