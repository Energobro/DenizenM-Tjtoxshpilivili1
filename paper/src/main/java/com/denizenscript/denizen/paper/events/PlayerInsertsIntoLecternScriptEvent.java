package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import io.papermc.paper.event.player.PlayerInsertLecternBookEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerInsertsIntoLecternScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player inserts <item> into lectern
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Cancellable true
    //
    // @Triggers when a player puts a book on a lectern.
    //
    // @Context
    // <context.location> returns the LocationTag of the lectern.
    // <context.item> returns the ItemTag of the book.
    //
    // @Player Always.
    //
    // -->

    public PlayerInsertsIntoLecternScriptEvent() {
        registerCouldMatcher("player inserts <item> into lectern");
    }

    public PlayerInsertLecternBookEvent event;
    public LocationTag location;
    public ItemTag item;

    @Override
    public boolean matches(ScriptPath path) {
        if (!path.tryArgObject(2, item)) {
            return false;
        }
        if (!runInCheck(path, location)) {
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
            case "location" -> location;
            case "item" -> item;
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerInsertsIntoLectern(PlayerInsertLecternBookEvent event) {
        location = new LocationTag(event.getBlock().getLocation());
        item = new ItemTag(event.getBook());
        this.event = event;
        fire(event);
    }
}
