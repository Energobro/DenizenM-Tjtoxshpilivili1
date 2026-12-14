package com.denizenscript.denizen.paper.events;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.paper.utilities.FormattedTextHelper;
import com.denizenscript.denizen.utilities.implementation.BukkitScriptEntryData;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.scripts.ScriptEntryData;
import io.papermc.paper.connection.PlayerGameConnection;
import io.papermc.paper.event.player.PlayerCustomClickEvent;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.nbt.api.BinaryTagHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerCustomClickScriptEvent extends BukkitScriptEvent implements Listener {

    // <--[event]
    // @Events
    // player custom click
    //
    // @Switch id:<id> to only process the event if the click's namespaced id matches the specified matcher, like 'shop:buy' or 'shop:*'.
    //
    // @Plugin Paper
    //
    // @Group Paper
    //
    // @Triggers when a player clicks text with a CUSTOM click action, see <@link tag ElementTag.on_click> and <@link tag &click>.
    //
    // @Context
    // <context.id> returns the namespaced id of the click, like 'shop:buy'.
    // <context.payload> returns the text payload of the click, if it has one.
    //
    // @Player Always.
    //
    // @Warning A modified client can send any id with any payload, so check the payload before acting on it, the same as you would for a command.
    //
    // -->

    public PlayerCustomClickScriptEvent() {
        registerCouldMatcher("player custom click");
        registerSwitches("id");
    }

    public PlayerCustomClickEvent event;
    public Player player;
    public String id;

    @Override
    public boolean matches(ScriptPath path) {
        if (!runGenericSwitchCheck(path, "id", id)) {
            return false;
        }
        return super.matches(path);
    }

    @Override
    public ScriptEntryData getScriptEntryData() {
        return new BukkitScriptEntryData(player);
    }

    @Override
    public ObjectTag getContext(String name) {
        switch (name) {
            case "id":
                return new ElementTag(id, true);
            case "payload":
                BinaryTagHolder payload = event.getTag();
                if (payload == null) {
                    return null;
                }
                String text = FormattedTextHelper.snbtStringValue(payload.string());
                if (text == null) {
                    text = payload.string();
                }
                return text.isEmpty() ? null : new ElementTag(text, true);
        }
        return super.getContext(name);
    }

    @EventHandler
    public void onCustomClick(PlayerCustomClickEvent event) {
        if (!(event.getCommonConnection() instanceof PlayerGameConnection connection)) {
            return;
        }
        Key key = event.getIdentifier();
        if (key.namespace().equals("denizen") && key.value().equals("clickable")) {
            return;
        }
        this.event = event;
        this.player = connection.getPlayer();
        this.id = key.asString();
        fire(event);
    }
}
