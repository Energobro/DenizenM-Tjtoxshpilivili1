package com.denizenscript.denizen.events.player;

import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerLocaleChangeEvent;

public class PlayerLocaleChangeScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player locale change
    //
    // @Regex ^on player locale change$
    //
    // @Group Player
    //
    // @Triggers when a player changes their locale in their client settings.
    //
    // @Context
    // <context.new_locale> returns an ElementTag of the player's new locale.
    //
    // @Player Always.
    //
    // @example
    // # Saves the player's client locale when they change their language settings.
    // after player locale change:
    // - flag <player> locale:<context.new_locale>
    // - narrate "Your language is now set to <context.new_locale>."
    // -->

    public PlayerLocaleChangeScriptEvent() {
    }

    public PlayerLocaleChangeEvent event;

    @Override
    public boolean couldMatch(ScriptPath path) {
        return path.eventLower.startsWith("player locale change");
    }

    @Override
    public ScriptEntryData getScriptEntryData() {
        return new BukkitScriptEntryData(event.getPlayer());
    }

    @Override
    public ObjectTag getContext(String name) {
        if (name.equals("new_locale")) {
            return new ElementTag(event.getLocale());
        }
        return super.getContext(name);
    }

    @EventHandler
    public void onPlayerLocaleChange(PlayerLocaleChangeEvent event) {
        this.event = event;
        fire(event);
    }
}
