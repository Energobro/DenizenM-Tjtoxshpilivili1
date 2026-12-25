package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerHarvestBlockEvent;

public class PlayerHarvestsBlockScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player harvests <block>
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Cancellable true
    //
    // @Triggers when a player harvests a block without breaking it, like picking sweet berries or glow berries.
    //
    // @Context
    // <context.location> returns the LocationTag of the block.
    // <context.material> returns the MaterialTag of the block, before it was harvested.
    // <context.items> returns a ListTag(ItemTag) of the items being harvested.
    // <context.hand> returns an ElementTag of the hand used to harvest the block, can be either HAND or OFF_HAND.
    //
    // @Player Always.
    //
    // -->

    public PlayerHarvestsBlockScriptEvent() {
        registerCouldMatcher("player harvests <block>");
    }

    public PlayerHarvestBlockEvent event;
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
            case "items" -> new ListTag(event.getItemsHarvested(), ItemTag::new);
            case "hand" -> new ElementTag(event.getHand());
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerHarvestsBlock(PlayerHarvestBlockEvent event) {
        location = new LocationTag(event.getHarvestedBlock().getLocation());
        material = new MaterialTag(event.getHarvestedBlock());
        this.event = event;
        fire(event);
    }
}
