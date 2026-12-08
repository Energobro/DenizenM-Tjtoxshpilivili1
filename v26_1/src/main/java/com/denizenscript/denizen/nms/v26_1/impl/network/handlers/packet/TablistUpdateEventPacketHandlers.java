package com.denizenscript.denizen.nms.v26_1.impl.network.handlers.packet;

import com.denizenscript.denizen.events.player.PlayerReceivesTablistUpdateScriptEvent;
import com.denizenscript.denizen.nms.v26_1.Handler;
import com.denizenscript.denizen.nms.v26_1.impl.ProfileEditorImpl;
import com.denizenscript.denizen.nms.v26_1.impl.network.handlers.DenizenNetworkManagerImpl;
import com.denizenscript.denizen.utilities.PaperAPITools;
import com.denizenscript.denizencore.DenizenCore;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import com.google.common.base.Joiner;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class TablistUpdateEventPacketHandlers {

    public static void registerHandlers() {
        DenizenNetworkManagerImpl.registerPacketHandler(ClientboundPlayerInfoUpdatePacket.class, TablistUpdateEventPacketHandlers::processTablistPacket);
        DenizenNetworkManagerImpl.registerPacketHandler(ClientboundPlayerInfoRemovePacket.class, TablistUpdateEventPacketHandlers::processTablistPacket);
    }

    public static boolean tablistBreakOnlyOnce = false;

    // TODO: properly rebundle the packet instead of splitting it up
    public static Packet<ClientGamePacketListener> processTablistPacket(DenizenNetworkManagerImpl networkManager, Packet<ClientGamePacketListener> packet) {
        if (!PlayerReceivesTablistUpdateScriptEvent.instance.eventData.isEnabled) {
            return packet;
        }
        if (!DenizenCore.isMainThread()) {
            // A packet handler runs on whichever thread sent the packet, and the tablist command is async-safe now, so that can be a script's own thread.
            // What this does below is fire ordinary scripts through a shared event instance and, when one edits an entry, send replacement packets
            // in place of the original - none of which belongs off the main thread. So the whole thing goes over and this side waits.
            // The wait only ever happens on a server that actually handles this event - without one loaded, the check above returns first.
            Packet<ClientGamePacketListener>[] result = new Packet[] {packet};
            try {
                DenizenCore.runOnMainThreadAndWait(() -> result[0] = processTablistPacket(networkManager, packet));
            }
            catch (Throwable ex) {
                Debug.echoError(ex);
            }
            return result[0];
        }
        if (packet instanceof ClientboundPlayerInfoUpdatePacket) {
            ClientboundPlayerInfoUpdatePacket infoPacket = (ClientboundPlayerInfoUpdatePacket) packet;
            String mode = "";
            for (ClientboundPlayerInfoUpdatePacket.Action action : infoPacket.actions()) {
                switch (action) {
                    case ADD_PLAYER:
                        mode = "add";
                        break;
                    case UPDATE_LATENCY:
                        mode = mode.isEmpty() ? "update_latency" : mode + "|update_latency";
                        break;
                    case UPDATE_GAME_MODE:
                        mode = mode.isEmpty() ? "update_gamemode" : mode + "|update_gamemode";
                        break;
                    case UPDATE_DISPLAY_NAME:
                        mode = mode.isEmpty() ? "update_display" : mode + "|update_display";
                        break;
                    case UPDATE_LISTED:
                        mode = mode.isEmpty() ? "update_listed" : mode + "|update_listed";
                        break;
                    case INITIALIZE_CHAT:
                        mode = mode.isEmpty() ? "initialize_chat" : mode + "|initialize_chat";
                        break;
                    case UPDATE_LIST_ORDER:
                        mode = mode.isEmpty() ? "update_list_order" : mode + "|update_list_order";
                        break;
                    case UPDATE_HAT:
                        mode = mode.isEmpty() ? "update_hat" : mode + "|update_hat";
                        break;
                    default:
                        break;
                }
            }
            if (mode.isEmpty()) {
                if (!tablistBreakOnlyOnce) {
                    tablistBreakOnlyOnce = true;
                    Debug.echoError("Tablist packet processing failed: unknown action " + Joiner.on(", ").join(infoPacket.actions()));
                }
                return packet;
            }
            boolean isOverriding = false;
            for (ClientboundPlayerInfoUpdatePacket.Entry update : infoPacket.entries()) {
                GameProfile profile = update.profile();
                String texture = null, signature = null;
                if (profile != null && profile.properties().containsKey("textures")) {
                    Property property = profile.properties().get("textures").stream().findFirst().get();
                    texture = property.value();
                    signature = property.signature();
                }
                String modeText = update.gameMode() == null ? null : update.gameMode().name();
                UUID profileId = profile != null ? profile.id() : update.profileId();
                String profileName = profile != null ? profile.name() : null;
                PlayerReceivesTablistUpdateScriptEvent.TabPacketData data = new PlayerReceivesTablistUpdateScriptEvent.TabPacketData(mode, profileId, update.listed(), profileName,
                        update.displayName() == null ? null : Handler.stringifyNMSComponent(update.displayName()), modeText, texture, signature, update.latency());
                PlayerReceivesTablistUpdateScriptEvent.fire(networkManager.player.getBukkitEntity(), data);
                if (data.modified) {
                    if (!isOverriding) {
                        isOverriding = true;
                        for (ClientboundPlayerInfoUpdatePacket.Entry priorUpdate : infoPacket.entries()) {
                            if (priorUpdate == update) {
                                break;
                            }
                            networkManager.oldManager.send(ProfileEditorImpl.createInfoPacket(infoPacket.actions(), Collections.singletonList(priorUpdate)));
                        }
                    }
                    if (!data.cancelled) {
                        GameProfile newProfile = (profile != null || data.name != null) ? ProfileEditorImpl.createGameProfile(data.id, data.name, data.texture, data.signature) : null;
                        ClientboundPlayerInfoUpdatePacket.Entry entry = new ClientboundPlayerInfoUpdatePacket.Entry(data.id, newProfile, data.isListed, data.latency, data.gamemode == null ? null : GameType.byName(CoreUtilities.toLowerCase(data.gamemode)),
                                data.display == null ? null : Handler.parseNMSComponent(data.display, PaperAPITools.BaseColor.WHITE), update.showHat(), update.listOrder(), update.chatSession());
                        networkManager.oldManager.send(ProfileEditorImpl.createInfoPacket(infoPacket.actions(), Collections.singletonList(entry)));
                    }
                }
                else if (isOverriding) {
                    networkManager.oldManager.send(ProfileEditorImpl.createInfoPacket(infoPacket.actions(), Collections.singletonList(update)));
                }
            }
            return isOverriding ? null : packet;
        }
        else if (packet instanceof ClientboundPlayerInfoRemovePacket) {
            ClientboundPlayerInfoRemovePacket removePacket = (ClientboundPlayerInfoRemovePacket) packet;
            boolean modified = false;
            List<UUID> altIds = new ArrayList<>(((ClientboundPlayerInfoRemovePacket) packet).profileIds());
            for (UUID id : ((ClientboundPlayerInfoRemovePacket) packet).profileIds()) {
                PlayerReceivesTablistUpdateScriptEvent.TabPacketData data = new PlayerReceivesTablistUpdateScriptEvent.TabPacketData("remove", id, false, null, null, null, null, null, 0);
                PlayerReceivesTablistUpdateScriptEvent.fire(networkManager.player.getBukkitEntity(), data);
                if (data.modified && data.cancelled) {
                    modified = true;
                    altIds.remove(id);
                }
            }
            if (modified) {
                return new ClientboundPlayerInfoRemovePacket(altIds);
            }
        }
        return packet;
    }
}
