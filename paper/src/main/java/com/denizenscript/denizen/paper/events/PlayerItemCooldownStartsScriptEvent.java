package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.DurationTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import io.papermc.paper.event.player.PlayerItemCooldownEvent;
import io.papermc.paper.event.player.PlayerItemGroupCooldownEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerItemCooldownStartsScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player item cooldown starts
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Location true
    //
    // @Cancellable true
    //
    // @Triggers when an item of a player starts a cooldown, for example after throwing an ender pearl. On Purpur, ender pearls trigger this twice, as Purpur adds a cooldown of its own.
    //
    // @Context
    // <context.material> returns the MaterialTag of the item, if any (null when the cooldown was started for a whole cooldown group).
    // <context.group> returns an ElementTag of the cooldown group, like 'minecraft:ender_pearl'. This is the name of the item, unless the item has its own group.
    // <context.cooldown> returns a DurationTag of how long the cooldown is.
    //
    // @Determine
    // "COOLDOWN:<DurationTag>" to change how long the cooldown is.
    //
    // @Player Always.
    //
    // @Warning Using <@link command itemcooldown> in this event starts the event again. To change the cooldown, use the determination instead.
    //
    // -->

    public PlayerItemCooldownStartsScriptEvent() {
        registerCouldMatcher("player item cooldown starts");
        this.<PlayerItemCooldownStartsScriptEvent, DurationTag>registerDetermination("cooldown", DurationTag.class, (evt, context, cooldown) -> {
            evt.event.setCooldown(Math.max(0, cooldown.getTicksAsInt()));
        });
    }

    public PlayerItemGroupCooldownEvent event;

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
            case "material" -> event instanceof PlayerItemCooldownEvent itemEvent ? new MaterialTag(itemEvent.getType()) : null;
            case "group" -> new ElementTag(event.getCooldownGroup().toString(), true);
            case "cooldown" -> new DurationTag((long) event.getCooldown());
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onPlayerItemCooldownStarts(PlayerItemGroupCooldownEvent event) {
        if (event.getCooldown() <= 0 || EntityTag.isNPC(event.getPlayer())) {
            return;
        }
        this.event = event;
        fire(event);
    }
}
