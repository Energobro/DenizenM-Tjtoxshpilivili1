package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.TradeTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import org.bukkit.entity.AbstractVillager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.TradeSelectEvent;

public class PlayerSelectsTradeScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player selects trade
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Cancellable true
    //
    // @Triggers when a player clicks one of the trades in the list of a merchant's trading menu.
    //
    // @Context
    // <context.merchant> returns the EntityTag of the villager or wandering trader, if any (may be null for example with 'opentrades' command usage).
    // <context.trade> returns the TradeTag that was selected.
    // <context.index> returns an ElementTag(Number) of the position of the trade in the list, starting at 1.
    //
    // @Player Always.
    //
    // -->

    public PlayerSelectsTradeScriptEvent() {
        registerCouldMatcher("player selects trade");
    }

    public TradeSelectEvent event;

    @Override
    public boolean matches(ScriptPath path) {
        if (!runInCheck(path, event.getWhoClicked().getLocation())) {
            return false;
        }
        return super.matches(path);
    }

    @Override
    public ScriptEntryData getScriptEntryData() {
        return new BukkitScriptEntryData((Player) event.getWhoClicked());
    }

    @Override
    public ObjectTag getContext(String name) {
        return switch (name) {
            case "merchant" -> event.getMerchant() instanceof AbstractVillager villager ? new EntityTag(villager).getDenizenObject() : null;
            case "trade" -> new TradeTag(event.getMerchant().getRecipe(event.getIndex())).duplicate();
            case "index" -> new ElementTag(event.getIndex() + 1);
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerSelectsTrade(TradeSelectEvent event) {
        if (event.getIndex() < 0 || event.getIndex() >= event.getMerchant().getRecipeCount()) {
            return;
        }
        this.event = event;
        fire(event);
    }
}
