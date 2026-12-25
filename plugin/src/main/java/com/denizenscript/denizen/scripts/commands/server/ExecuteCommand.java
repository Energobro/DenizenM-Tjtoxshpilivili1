package com.denizenscript.denizen.scripts.commands.server;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.utilities.command.scripted.DenizenCommandSender;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.utilities.packets.NetworkInterceptHelper;
import com.denizenscript.denizencore.exceptions.InvalidArgumentsException;
import com.denizenscript.denizencore.objects.Argument;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntry;
import com.denizenscript.denizencore.scripts.commands.AbstractCommand;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.ReflectionHelper;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

public class ExecuteCommand extends AbstractCommand {

    public ExecuteCommand() {
        setName("execute");
        setSyntax("execute [as_player/as_op/as_npc/as_server] [<Bukkit-command>] (silent)");
        setRequiredArguments(2, 3);
        isProcedural = false;
        setBooleansHandled("silent");
    }

    // <--[command]
    // @Name Execute
    // @Syntax execute [as_player/as_op/as_npc/as_server] [<Bukkit-command>] (silent)
    // @Required 2
    // @Maximum 3
    // @Short Executes an arbitrary server command as if the player, NPC, or server typed it in.
    // @Group server
    //
    // @Description
    // Allows the execution of server commands through a Denizen script.
    // Commands can be executed as the server, as an npc, as an opped player, or as a player, as though it was typed by the respective source.
    //
    // Note that you should generally avoid using 'as_op', which is only meant for very specific special cases. 'as_server' is usually a better option.
    //
    // Note: do not include the slash at the start. A slash at the start will be interpreted equivalent to typing two slashes at the front in-game.
    //
    // Note that this is a Denizen script command that executes Bukkit commands.
    // This can be considered the inverse of '/ex' (a Bukkit command that executes Denizen script commands).
    //
    // The 'silent' option can be specified with 'as_server' to hide the output. Note that 'silent' might or might not work with different plugins depending on how they operate.
    // It can also be used with 'as_player' or 'as_op' to use network interception to silence the command output to player chat.
    //
    // Generally, you should never use this to execute a vanilla command, there is almost always a script command that should be used instead.
    // Usually the 'execute' command should be reserved for interacting with external plugins.
    //
    // @Tags
    // <entry[saveName].output> returns the output to an as_server sender. Only contains what the command answered right away, not what it answers later on.
    //
    // @Usage
    // Use to execute the save-all command as the server.
    // - execute as_server "save-all"
    //
    // @Usage
    // Use to make the linked (non-op) player execute a command that normally only ops can use. Generally avoid ever doing this.
    // - execute as_op "staffsay hi"
    // -->

    enum Type {AS_SERVER, AS_NPC, AS_PLAYER, AS_OP}

    public DenizenCommandSender dcs = new DenizenCommandSender();

    public static final Class<?> VANILLA_COMMAND_WRAPPER = ReflectionHelper.getClassOrThrow("org.bukkit.craftbukkit.command.VanillaCommandWrapper");

    private static CommandSender getServerSenderFor(DenizenCommandSender sender, String commandLine) {
        int space = commandLine.indexOf(' ');
        Command command = Bukkit.getCommandMap().getCommand(space == -1 ? commandLine : commandLine.substring(0, space));
        if (!VANILLA_COMMAND_WRAPPER.isInstance(command)) {
            return NMSHandler.instance.getConsoleProxy(sender);
        }
        return Bukkit.createCommandSender(message -> sender.sendMessage(message));
    }
    // Copy-on-write, as the chat packet handler reads this on whatever thread sent the message - which an async script's own thread now can be -
    // while this command adds and removes on the main thread. Silencing is rare and reading is not, which is exactly what this list type is for.
    public static final List<UUID> silencedPlayers = new CopyOnWriteArrayList<>();

    @Override
    public void parseArgs(ScriptEntry scriptEntry) throws InvalidArgumentsException {
        for (Argument arg : scriptEntry) {
            if (arg.matches("asplayer", "as_player")
                    && !scriptEntry.hasObject("type")) {
                if (!Utilities.entryHasPlayer(scriptEntry)) {
                    throw new InvalidArgumentsException("Must have a Player link when using AS_PLAYER.");
                }
                scriptEntry.addObject("type", new ElementTag("AS_PLAYER"));
            }
            else if (arg.matches("asop", "as_op")
                    && !scriptEntry.hasObject("type")) {
                if (!Utilities.entryHasPlayer(scriptEntry)) {
                    throw new InvalidArgumentsException("Must have a Player link when using AS_OP.");
                }
                scriptEntry.addObject("type", new ElementTag("AS_OP"));
            }
            else if (arg.matches("asnpc", "as_npc")
                    && !scriptEntry.hasObject("type")) {
                if (!Utilities.entryHasNPC(scriptEntry)) {
                    throw new InvalidArgumentsException("Must have a NPC link when using AS_NPC.");
                }
                scriptEntry.addObject("type", new ElementTag("AS_NPC"));
            }
            else if (arg.matches("asserver", "as_server")
                    && !scriptEntry.hasObject("type")) {
                scriptEntry.addObject("type", new ElementTag("AS_SERVER"));
            }
            else if (!scriptEntry.hasObject("command")) {
                scriptEntry.addObject("command", arg.getRawElement());
            }
            else {
                arg.reportUnhandled();
            }
        }
        if (!scriptEntry.hasObject("type")) {
            throw new InvalidArgumentsException("Missing execution type!");
        }
        if (!scriptEntry.hasObject("command")) {
            throw new InvalidArgumentsException("Missing command text!");
        }
    }

    @Override
    public void execute(ScriptEntry scriptEntry) {
        ElementTag cmd = scriptEntry.getElement("command");
        ElementTag type = scriptEntry.getElement("type");
        boolean silent = scriptEntry.argAsBoolean("silent");
        if (scriptEntry.dbCallShouldDebug()) {
            Debug.report(scriptEntry, getName(), type, cmd, db("silent", silent));
        }
        String command = cmd.asString();
        switch (Type.valueOf(type.asString())) {
            case AS_PLAYER:
                try {
                    Player player = Utilities.getEntryPlayer(scriptEntry).getPlayerEntity();
                    if (player == null) {
                        Debug.echoError(scriptEntry, "Cannot EXECUTE AS_PLAYER unless the Player is online.");
                        return;
                    }
                    PlayerCommandPreprocessEvent pcpe = new PlayerCommandPreprocessEvent(player, "/" + command);
                    Bukkit.getPluginManager().callEvent(pcpe);
                    if (!pcpe.isCancelled()) {
                        if (silent) {
                            NetworkInterceptHelper.enable();
                            silencedPlayers.add(player.getUniqueId());
                        }
                        try {
                            player.performCommand(pcpe.getMessage().startsWith("/") ?
                                    pcpe.getMessage().substring(1) : pcpe.getMessage());
                        }
                        finally {
                            if (silent) {
                                silencedPlayers.remove(player.getUniqueId());
                            }
                        }
                    }
                }
                catch (Throwable e) {
                    Debug.echoError(scriptEntry, "Exception while executing command as player.");
                    Debug.echoError(scriptEntry, e);
                }
                break;
            case AS_OP:
                if (CoreUtilities.equalsIgnoreCase(command, "stop")) {
                    Debug.echoError("Please use as_server to execute 'stop'.");
                    return;
                }
                Player player = Utilities.getEntryPlayer(scriptEntry).getPlayerEntity();
                if (player == null) {
                    Debug.echoError(scriptEntry, "Cannot EXECUTE AS_OP unless the Player is online.");
                    return;
                }
                boolean isOp = player.isOp();
                if (!isOp) {
                    NMSHandler.playerHelper.setTemporaryOp(player, true);
                }
                try {
                    PlayerCommandPreprocessEvent pcpe = new PlayerCommandPreprocessEvent(player, "/" + command);
                    Bukkit.getPluginManager().callEvent(pcpe);
                    if (!pcpe.isCancelled()) {
                        if (silent) {
                            NetworkInterceptHelper.enable();
                            silencedPlayers.add(player.getUniqueId());
                        }
                        try {
                            player.performCommand(pcpe.getMessage().startsWith("/") ?
                                    pcpe.getMessage().substring(1) : pcpe.getMessage());
                        }
                        finally {
                            if (silent) {
                                silencedPlayers.remove(player.getUniqueId());
                            }
                        }
                    }
                }
                catch (Throwable e) {
                    Debug.echoError(scriptEntry, "Exception while executing command as OP.");
                    Debug.echoError(scriptEntry, e);
                }
                finally {
                    if (!isOp) {
                        NMSHandler.playerHelper.setTemporaryOp(player, false);
                    }
                }
                break;
            case AS_NPC:
                if (!Utilities.getEntryNPC(scriptEntry).isSpawned()) {
                    Debug.echoError(scriptEntry, "Cannot EXECUTE AS_NPC unless the NPC is Spawned.");
                    return;
                }
                if (Utilities.getEntryNPC(scriptEntry).getEntity().getType() != EntityType.PLAYER) {
                    Debug.echoError(scriptEntry, "Cannot EXECUTE AS_NPC unless the NPC is Player-Type.");
                    return;
                }
                Player npcPlayer = (Player) Utilities.getEntryNPC(scriptEntry).getEntity();
                npcPlayer.setOp(true);
                try {
                    npcPlayer.performCommand(command);
                }
                catch (Throwable e) {
                    Debug.echoError(scriptEntry, "Exception while executing command as NPC-OP.");
                    Debug.echoError(scriptEntry, e);
                }
                finally {
                    npcPlayer.setOp(false);
                }
                break;
            case AS_SERVER:
                DenizenCommandSender sender = new DenizenCommandSender();
                sender.silent = silent;
                dcs = sender;
                ServerCommandEvent sce = new ServerCommandEvent(sender, command);
                Bukkit.getPluginManager().callEvent(sce);
                if (!sce.isCancelled()) {
                    Denizen.getInstance().getServer().dispatchCommand(getServerSenderFor(sender, sce.getCommand()), sce.getCommand());
                }
                scriptEntry.saveObject("output", sender.getOutputList());
                break;
        }
    }
}
