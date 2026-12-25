package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.WorldTag;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.DurationTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import io.papermc.paper.event.world.border.WorldBorderBoundsChangeFinishEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class WorldBorderFinishesMovingScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // worldborder finishes moving
    //
    // @Switch world:<world> to only process the event when a specified world's border finishes moving.
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Triggers when a world border that was slowly changing its size reaches the new size.
    //
    // @Context
    // <context.world> returns the WorldTag the border is in.
    // <context.old_size> returns an ElementTag(Decimal) of the size the border had before.
    // <context.new_size> returns an ElementTag(Decimal) of the size the border has now.
    // <context.duration> returns a DurationTag of how long the change took.
    //
    // -->

    public WorldBorderFinishesMovingScriptEvent() {
        registerCouldMatcher("worldborder finishes moving");
        registerSwitches("world");
    }

    public WorldBorderBoundsChangeFinishEvent event;
    public WorldTag world;

    @Override
    public boolean matches(ScriptPath path) {
        if (!path.tryObjectSwitch("world", world)) {
            return false;
        }
        return super.matches(path);
    }

    @Override
    public ObjectTag getContext(String name) {
        return switch (name) {
            case "world" -> world;
            case "old_size" -> new ElementTag(event.getOldSize());
            case "new_size" -> new ElementTag(event.getNewSize());
            case "duration" -> new DurationTag((long) event.getDuration());
            default -> super.getContext(name);
        };
    }

    @EventHandler
    public void onWorldBorderFinishesMoving(WorldBorderBoundsChangeFinishEvent event) {
        world = new WorldTag(event.getWorld());
        this.event = event;
        fire(event);
    }
}
