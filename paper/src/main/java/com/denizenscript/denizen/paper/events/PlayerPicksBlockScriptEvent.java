package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import io.papermc.paper.event.player.PlayerPickBlockEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerPicksBlockScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player picks <block>
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Cancellable true
    //
    // @Triggers when a player uses the 'pick block' key (middle mouse button by default) on a block. Does not trigger for blocks that have no item, like fire.
    //
    // @Context
    // <context.location> returns the LocationTag of the block.
    // <context.material> returns the MaterialTag of the block.
    //
    // @Player Always.
    //
    // -->

    public PlayerPicksBlockScriptEvent() {
        registerCouldMatcher("player picks <block>");
    }

    public PlayerPickBlockEvent event;
    public LocationTag location;
    public MaterialTag material;

    @Override
    public boolean matches(ScriptPath path) {
        if (!path.tryArgObject(2, material)) {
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
            case "material" -> material;
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerPicksBlock(PlayerPickBlockEvent event) {
        location = new LocationTag(event.getBlock().getLocation());
        material = new MaterialTag(event.getBlock());
        this.event = event;
        fire(event);
    }
}
