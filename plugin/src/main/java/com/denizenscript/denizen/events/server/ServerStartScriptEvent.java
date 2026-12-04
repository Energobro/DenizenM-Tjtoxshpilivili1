package com.denizenscript.denizen.events.server;

import com.denizenscript.denizen.events.BukkitScriptEvent;

public class ServerStartScriptEvent extends BukkitScriptEvent {

    // <--[event]
    // @Events
    // server start
    //
    // @Group Server
    //
    // @Triggers when the server starts.
    //
    // @example
    // # Records a startup timestamp flag and announces completion to console when the server starts.
    // on server start:
    // - flag server last_startup:<util.time_now>
    // - announce to_console "Server startup completed at <util.time_now.format>."
    // -->

    public ServerStartScriptEvent() {
        instance = this;
        registerCouldMatcher("server start");
    }

    public static ServerStartScriptEvent instance;
}
