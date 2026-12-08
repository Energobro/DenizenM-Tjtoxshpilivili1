package com.denizenscript.denizen.utilities.packets;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.events.player.*;
import com.denizenscript.denizen.nms.interfaces.packets.PacketInResourcePackStatus;
import com.denizenscript.denizen.nms.interfaces.packets.PacketInSteerVehicle;
import com.denizenscript.denizen.nms.interfaces.packets.PacketOutChat;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.scripts.commands.server.ExecuteCommand;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.UUID;

public class DenizenPacketHandler {

    public static DenizenPacketHandler instance;

    public static HashSet<UUID> forceNoclip = new HashSet<>();

    public void receivePacket(final Player player, final PacketInResourcePackStatus resourcePackStatus) {
        if (!ResourcePackStatusScriptEvent.instance.eventData.isEnabled) {
            return;
        }
        Bukkit.getScheduler().runTask(Denizen.getInstance(), () -> {
            ResourcePackStatusScriptEvent event = ResourcePackStatusScriptEvent.instance;
            event.status = new ElementTag(resourcePackStatus.getStatus());
            event.player = PlayerTag.mirrorBukkitPlayer(player);
            event.fire();
        });
    }

    public boolean receivePacket(final Player player, final PacketInSteerVehicle steerVehicle, Runnable allow) {
        if (!PlayerSteersEntityScriptEvent.instance.eventData.isEnabled) {
            allow.run();
            return false;
        }
        Runnable process = () -> {
            if (!player.isInsideVehicle()) {
                allow.run();
                return;
            }
            PlayerSteersEntityScriptEvent event = PlayerSteersEntityScriptEvent.instance;
            event.player = PlayerTag.mirrorBukkitPlayer(player);
            event.entity = new EntityTag(player.getVehicle());
            event.sideways = new ElementTag(steerVehicle.getLeftwardInput());
            event.forward = new ElementTag(steerVehicle.getForwardInput());
            event.jump = new ElementTag(steerVehicle.getJumpInput());
            event.dismount = new ElementTag(steerVehicle.getDismountInput());
            event.cancelled = false;
            event.modifyCancellation = (c) -> event.cancelled = c;
            event.fire();
            if (!event.cancelled) {
                allow.run();
            }
        };
        if (Bukkit.isPrimaryThread()) {
            process.run();
        }
        else {
            Bukkit.getScheduler().runTask(Denizen.getInstance(), () -> {
                if (player.isOnline()) {
                    process.run();
                }
            });
        }
        return false;
    }

    public static boolean isHoldingRaisable(Player player) {
        return PlayerRaiseLowerItemScriptEvent.raisableItems.contains(player.getEquipment().getItemInMainHand().getType())
                || PlayerRaiseLowerItemScriptEvent.raisableItems.contains(player.getEquipment().getItemInOffHand().getType());
    }

    public void receivePlacePacket(final Player player) {
        if (!PlayerRaiseLowerItemScriptEvent.instance.eventData.isEnabled) {
            return;
        }
        Bukkit.getScheduler().runTask(Denizen.getInstance(), () -> {
            if (player.isOnline() && isHoldingRaisable(player)) {
                PlayerRaiseLowerItemScriptEvent.signalDidRaise(player);
            }
        });
    }

    public void receiveDigPacket(final Player player) {
        if (Denizen.supportsPaper || !PlayerRaiseLowerItemScriptEvent.instance.eventData.isEnabled) {
            return;
        }
        Bukkit.getScheduler().runTask(Denizen.getInstance(), () -> {
            if (player.isOnline() && isHoldingRaisable(player)) {
                PlayerRaiseLowerItemScriptEvent.signalDidLower(player, "lower");
            }
        });
    }

    public boolean shouldInterceptChatPacket() {
        return !ExecuteCommand.silencedPlayers.isEmpty()
                || PlayerReceivesMessageScriptEvent.instance.loaded
                || PlayerReceivesActionbarScriptEvent.instance.loaded;
    }

    public PlayerReceivesMessageScriptEvent sendPacket(final Player player, final PacketOutChat chat) {
        if (!chat.isActionbar() && ExecuteCommand.silencedPlayers.contains(player.getUniqueId())) {
            PlayerReceivesMessageScriptEvent event = (PlayerReceivesMessageScriptEvent) PlayerReceivesMessageScriptEvent.instance.clone();
            event.cancelled = true;
            return event;
        }
        if (chat.getMessage() == null) {
            return null;
        }
        final PlayerReceivesMessageScriptEvent event = chat.isActionbar() ? PlayerReceivesActionbarScriptEvent.instance : PlayerReceivesMessageScriptEvent.instance;
        if (event.loaded) {
            try {
                return event.fireFor(player, chat.getMessage(), chat.getRawJson(), chat.isSystem());
            }
            catch (Exception e) {
                Debug.echoError(e);
                return null;
            }
        }
        return null;
    }
}