package com.denizenscript.denizen.events.player;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizen.utilities.packets.NetworkInterceptHelper;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.JavaReflectedObjectTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import com.denizenscript.denizencore.utilities.debugging.DebugInternals;
import org.bukkit.entity.Player;

public class PlayerSendPacketScriptEvent extends BukkitScriptEvent {

    // <--[event]
    // @Events
    // player sends packet
    //
    // @Group Player
    //
    // @Triggers when a player sends a packet to the server.
    //
    // @Cancellable true
    //
    // @Switch class:<classname-matcher> to only process the event when the packet class name matches a given classname matcher.
    // @Switch thread:network to run the path right away on the network thread instead of the main thread. See <@link language Network Thread Events>.
    //
    // @Warning This event will fire extremely rapidly. Use with caution.
    //
    // @Context
    // <context.class> returns an ElementTag of the packet's class name. Note that these are spigot-mapped names, not Mojang-mapped.
    // <context.reflect_packet> returns a JavaReflectedObjectTag of the packet object.
    //
    // @Player Always.
    //
    // @example
    // # Logs matching incoming packet class names on the network thread for debugging.
    // on player sends packet class:*Swing* thread:network:
    // - debug log "<player.name> sent packet: <context.class>"
    // -->

    public PlayerSendPacketScriptEvent() {
        instance = this;
        registerCouldMatcher("player sends packet");
        registerSwitches("class", "thread");
    }

    public static PlayerSendPacketScriptEvent instance;

    public ElementTag className;
    public PlayerTag player;
    public Object packet;

    @Override
    public boolean matches(ScriptPath path) {
        if (!threadMatches(path)) {
            return false;
        }
        if (!runGenericSwitchCheck(path, "class", className.asString())) {
            return false;
        }
        return super.matches(path);
    }

    @Override
    public void init() {
        NetworkInterceptHelper.enable();
        super.init();
        buildThreadSplit();
    }

    @Override
    public ObjectTag getContext(String name) {
        switch (name) {
            case "class": return className;
            case "reflect_packet": return new JavaReflectedObjectTag(packet);
        }
        return super.getContext(name);
    }

    @Override
    public ScriptEntryData getScriptEntryData() {
        return new BukkitScriptEntryData(player, null);
    }

    public static boolean fireFor(Player player, Object packet) {
        PlayerSendPacketScriptEvent event = (PlayerSendPacketScriptEvent) instance.clone();
        event.player = new PlayerTag(player);
        event.className = new ElementTag(DebugInternals.getClassNameOpti(packet.getClass()));
        event.packet = packet;
        return event.fire().cancelled;
    }
}
