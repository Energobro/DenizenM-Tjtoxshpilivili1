package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import io.papermc.paper.event.player.PlayerFailMoveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerFailsToMoveScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player fails to move
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Triggers when the server refuses a player's movement and puts them back, for example when they move too quickly or into a block.
    //
    // @Context
    // <context.from> returns the LocationTag the player was at.
    // <context.to> returns the LocationTag the player tried to move to.
    // <context.reason> returns an ElementTag of the reason. Refer to <@link url https://jd.papermc.io/paper/io/papermc/paper/event/player/PlayerFailMoveEvent.FailReason.html>.
    //
    // @Player Always.
    //
    // -->

    public PlayerFailsToMoveScriptEvent() {
        registerCouldMatcher("player fails to move");
    }

    public PlayerFailMoveEvent event;
    public LocationTag from;

    @Override
    public boolean matches(ScriptPath path) {
        if (!runInCheck(path, from)) {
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
            case "from" -> from;
            case "to" -> new LocationTag(event.getTo());
            case "reason" -> new ElementTag(event.getFailReason());
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerFailsToMove(PlayerFailMoveEvent event) {
        from = new LocationTag(event.getFrom());
        this.event = event;
        fire(event);
    }
}
