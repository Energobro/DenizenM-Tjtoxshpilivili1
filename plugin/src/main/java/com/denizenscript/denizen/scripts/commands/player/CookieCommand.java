package com.denizenscript.denizen.scripts.commands.player;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizencore.DenizenCore;
import com.denizenscript.denizencore.exceptions.InvalidArgumentsRuntimeException;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntry;
import com.denizenscript.denizencore.scripts.commands.AbstractCommand;
import com.denizenscript.denizencore.scripts.commands.Holdable;
import com.denizenscript.denizencore.scripts.commands.generator.ArgDefaultNull;
import com.denizenscript.denizencore.scripts.commands.generator.ArgLinear;
import com.denizenscript.denizencore.scripts.commands.generator.ArgName;
import com.denizenscript.denizencore.scripts.commands.generator.ArgPrefixed;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import io.papermc.paper.connection.PlayerGameConnection;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

public class CookieCommand extends AbstractCommand implements Holdable, Listener {

    public CookieCommand() {
        setName("cookie");
        setSyntax("cookie [set/get] [key:<key>] (value:<value>)");
        setRequiredArguments(2, 3);
        isProcedural = false;
        setAsyncSafe(true);
        autoCompile();
        Bukkit.getPluginManager().registerEvents(this, Denizen.getInstance());
    }

    // <--[command]
    // @Name Cookie
    // @Syntax cookie [set/get] [key:<key>] (value:<value>)
    // @Required 2
    // @Maximum 3
    // @Short Stores a small piece of text on the linked player's client, or reads it back.
    // @Group player
    //
    // @Description
    // Stores a small piece of text on the linked player's client, or reads it back.
    //
    // The client keeps its cookies when it is moved to another server by a transfer, so they can be used to pass data on to that server.
    // See <@link mechanism PlayerTag.transfer>. Cookies are gone once the player disconnects.
    //
    // Use 'set' with a 'value' to store a cookie. If there already is a cookie with that key, it is replaced.
    // The value can be up to 5120 bytes long. Note that most non-English letters take 2 or more bytes.
    //
    // Use 'get' to ask the client for a cookie. This has to be ~waited for, like "- ~cookie get ...". Refer to <@link language ~waitable>.
    // If the client doesn't have a cookie with that key, or the player leaves before answering, no value is saved.
    //
    // The key can have a namespace, like "my_server:lobby". It can only contain English letters, numbers, and the symbols "_", "-", ".", and "/". Case is ignored.
    //
    // Cookies are stored by the player, so a player with a modified client can change them to anything.
    // Never rely on them for things like money, ranks, or permissions.
    //
    // @Tags
    // <entry[saveName].value> returns the text of the cookie when using 'get', if there is one.
    // <PlayerTag.is_transferred>
    //
    // @Usage
    // Use to send a player to another server, and tell that server which arena they picked.
    // - cookie set key:arena value:3
    // - adjust <player> transfer:play.example.com:25566
    //
    // @Usage
    // Use on that other server to find out which arena the player picked, if any.
    // - ~cookie get key:arena save:cookie
    // - narrate "You picked arena <entry[cookie].value||1>!"
    // -->

    public enum Action {SET, GET}

    public static final int MAX_COOKIE_SIZE = 5120, RESPONSE_TIMEOUT_SECONDS = 30;

    public static void autoExecute(ScriptEntry scriptEntry,
                                   @ArgName("action") @ArgLinear Action action,
                                   @ArgName("key") @ArgPrefixed String keyName,
                                   @ArgName("value") @ArgPrefixed @ArgDefaultNull String value) {
        NamespacedKey key = NamespacedKey.fromString(CoreUtilities.toLowerCase(keyName));
        if (key == null) {
            throw new InvalidArgumentsRuntimeException("Invalid cookie key '" + keyName + "': can only contain English letters, numbers, and the symbols '_', '-', '.', and '/', optionally with a namespace like 'namespace:key'.");
        }
        if ((action == Action.SET) != (value != null)) {
            throw new InvalidArgumentsRuntimeException(value == null ? "Must specify a value to set the cookie to." : "The 'value' argument can only be used with 'set'.");
        }
        if (action == Action.GET && !scriptEntry.shouldWaitFor()) {
            throw new InvalidArgumentsRuntimeException("Reading a cookie must be ~waited for, like '- ~cookie get ...'.");
        }
        PlayerTag playerTag = Utilities.getEntryPlayer(scriptEntry);
        if (playerTag == null) {
            throw new InvalidArgumentsRuntimeException("The cookie command requires a linked player.");
        }
        Player player = playerTag.getPlayerEntity();
        if (player == null || !player.isConnected()) {
            throw new InvalidArgumentsRuntimeException("Player " + playerTag.debuggable() + " is not online.");
        }
        if (action == Action.SET) {
            byte[] data = value.getBytes(StandardCharsets.UTF_8);
            if (data.length > MAX_COOKIE_SIZE) {
                throw new InvalidArgumentsRuntimeException("Cookie value is too long: " + data.length + " bytes, the limit is " + MAX_COOKIE_SIZE + ".");
            }
            storeCookie(player.getConnection(), key, data);
            scriptEntry.setFinished(true);
            return;
        }
        requestCookie(player.getConnection(), key).copy().orTimeout(RESPONSE_TIMEOUT_SECONDS, TimeUnit.SECONDS).whenComplete((data, error) -> DenizenCore.runOnMainThread(() -> {
            if (error != null) {
                Debug.echoError(scriptEntry, "Player " + playerTag.debuggable() + " did not answer the request for cookie '" + key + "'.");
            }
            scriptEntry.saveObject("value", data == null ? null : new ElementTag(new String(data, StandardCharsets.UTF_8), true));
            scriptEntry.setFinished(true);
        }));
    }

    public static class CookieRequest {

        public final CompletableFuture<byte[]> response = new CompletableFuture<>();

        public CookieRequest previous;

        public boolean outdated;
    }

    public static final Map<PlayerGameConnection, Map<NamespacedKey, CookieRequest>> requests = new WeakHashMap<>();

    public static final Executor RESPONSE_EXECUTOR = CompletableFuture.delayedExecutor(10, TimeUnit.MILLISECONDS);

    public static void storeCookie(PlayerGameConnection connection, NamespacedKey key, byte[] data) {
        synchronized (requests) {
            connection.storeCookie(key, data);
            Map<NamespacedKey, CookieRequest> playerRequests = requests.get(connection);
            CookieRequest current = playerRequests == null ? null : playerRequests.get(key);
            if (current != null) {
                current.outdated = true;
            }
        }
    }

    public static CompletableFuture<byte[]> requestCookie(PlayerGameConnection connection, NamespacedKey key) {
        synchronized (requests) {
            Map<NamespacedKey, CookieRequest> playerRequests = requests.computeIfAbsent(connection, k -> new HashMap<>());
            CookieRequest current = playerRequests.get(key);
            if (current != null && !current.outdated) {
                return current.response;
            }
            CookieRequest request = new CookieRequest();
            request.previous = current;
            playerRequests.put(key, request);
            if (current == null) {
                sendRequest(connection, key, request);
            }
            else {
                current.response.whenComplete((data, error) -> sendRequest(connection, key, request));
            }
            return request.response;
        }
    }

    public static void sendRequest(PlayerGameConnection connection, NamespacedKey key, CookieRequest request) {
        request.previous = null;
        if (request.response.isDone()) {
            return;
        }
        connection.retrieveCookie(key).whenCompleteAsync((data, error) -> {
            synchronized (requests) {
                Map<NamespacedKey, CookieRequest> playerRequests = requests.get(connection);
                if (playerRequests != null) {
                    playerRequests.remove(key, request);
                }
            }
            request.response.complete(data);
        }, RESPONSE_EXECUTOR);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Map<NamespacedKey, CookieRequest> playerRequests;
        synchronized (requests) {
            playerRequests = requests.remove(event.getPlayer().getConnection());
        }
        if (playerRequests == null) {
            return;
        }
        for (CookieRequest latest : playerRequests.values()) {
            CookieRequest request = latest;
            while (request != null) {
                CookieRequest previous = request.previous;
                request.response.complete(null);
                request = previous;
            }
        }
    }
}
