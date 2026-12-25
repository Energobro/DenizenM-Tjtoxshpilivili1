package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import io.papermc.paper.event.player.PlayerClientLoadedWorldEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerLoadsWorldScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player loads world
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Triggers when a player's client is done loading the world after joining or respawning, and the loading screen is gone. Since Minecraft 26.4, this also triggers after switching to another world.
    //
    // @Context
    // <context.timeout> returns an ElementTag(Boolean) of whether the client never reported being done, and the server stopped waiting for it.
    //
    // @Player Always.
    //
    // -->

    public PlayerLoadsWorldScriptEvent() {
        registerCouldMatcher("player loads world");
    }

    public PlayerClientLoadedWorldEvent event;

    @Override
    public boolean matches(ScriptPath path) {
        if (!runInCheck(path, event.getPlayer().getLocation())) {
            return false;
        }
        return super.matches(path);
    }

    @Override
    public ScriptEntryData getScriptEntryData() {
        return new BukkitScriptEntryData(event.getPlayer());
    }

    @Override
    public ObjectTag getContext(String name) {
        return switch (name) {
            case "timeout" -> new ElementTag(event.isTimeout());
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerLoadsWorld(PlayerClientLoadedWorldEvent event) {
        this.event = event;
        fire(event);
    }
}
