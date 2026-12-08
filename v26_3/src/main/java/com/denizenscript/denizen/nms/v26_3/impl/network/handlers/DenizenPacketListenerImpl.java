package com.denizenscript.denizen.nms.v26_3.impl.network.handlers;

import com.denizenscript.denizen.events.player.PlayerChangesSignScriptEvent;
import com.denizenscript.denizen.events.player.PlayerSteersEntityScriptEvent;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.v26_3.impl.network.packets.PacketInResourcePackStatusImpl;
import com.denizenscript.denizen.nms.v26_3.impl.network.packets.PacketInSteerVehicleImpl;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.scripts.commands.entity.FakeEquipCommand;
import com.denizenscript.denizen.utilities.packets.DenizenPacketHandler;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.sign.Side;
import org.bukkit.craftbukkit.block.CraftBlock;
import org.bukkit.event.block.SignChangeEvent;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;

public class DenizenPacketListenerImpl extends AbstractListenerPlayInImpl {

    public volatile BlockPos fakeSignExpected;

    public DenizenPacketListenerImpl(DenizenNetworkManagerImpl networkManager, ServerPlayer entityPlayer) {
        super(networkManager, entityPlayer, entityPlayer.connection);
    }

    @Override
    public void handlePlayerInput(final ServerboundPlayerInputPacket packet) {
        if (!PlayerSteersEntityScriptEvent.instance.eventData.isEnabled) {
            super.handlePlayerInput(packet);
            return;
        }
        DenizenPacketHandler.instance.receivePacket(player.getBukkitEntity(), new PacketInSteerVehicleImpl(packet), () -> super.handlePlayerInput(packet));
    }

    @Override
    public void handleResourcePackResponse(ServerboundResourcePackPacket packet) {
        DenizenPacketHandler.instance.receivePacket(player.getBukkitEntity(), new PacketInResourcePackStatusImpl(packet));
        super.handleResourcePackResponse(packet);
    }

    @Override
    public void handleUseItem(ServerboundUseItemPacket packet) {
        DenizenPacketHandler.instance.receivePlacePacket(player.getBukkitEntity());
        super.handleUseItem(packet);
    }

    @Override
    public void handlePlayerAction(ServerboundPlayerActionPacket packet) {
        DenizenPacketHandler.instance.receiveDigPacket(player.getBukkitEntity());
        super.handlePlayerAction(packet);
    }

    public void updateFakeHeldItem() {
        if (FakeEquipCommand.hasOverrideFor(player.getUUID())) {
            Bukkit.getScheduler().runTask(NMSHandler.getJavaPlugin(), () -> {
                if (!player.getBukkitEntity().isOnline()) {
                    return;
                }
                FakeEquipCommand.EquipmentOverride override = FakeEquipCommand.getOverrideFor(player.getUUID(), getCraftPlayer());
                if (override != null && (override.hand != null || override.offhand != null)) {
                    player.getBukkitEntity().updateInventory();
                }
            });
        }
    }

    @Override
    public void handlePunch(ServerboundPunchPacket packet) {
        updateFakeHeldItem();
        super.handlePunch(packet);
    }

    @Override
    public void handleAttack(ServerboundAttackPacket packet) {
        updateFakeHeldItem();
        super.handleAttack(packet);
    }

    @Override
    public void handleSetCarriedItem(ServerboundSetCarriedItemPacket packet) {
        if (FakeEquipCommand.hasOverrideFor(player.getUUID())) {
            Bukkit.getScheduler().runTaskLater(NMSHandler.getJavaPlugin(), () -> {
                if (!player.getBukkitEntity().isOnline()) {
                    return;
                }
                FakeEquipCommand.EquipmentOverride override = FakeEquipCommand.getOverrideFor(player.getUUID(), getCraftPlayer());
                if (override != null && override.hand != null) {
                    player.getBukkitEntity().updateInventory();
                }
            }, 2);
        }
        super.handleSetCarriedItem(packet);
    }

    @Override
    public void handleContainerClick(ServerboundContainerClickPacket packet) {
        if (packet.containerId() == 0 && FakeEquipCommand.hasOverrideFor(player.getUUID())) {
            Bukkit.getScheduler().runTaskLater(NMSHandler.getJavaPlugin(), () -> {
                if (!player.getBukkitEntity().isOnline()) {
                    return;
                }
                FakeEquipCommand.EquipmentOverride override = FakeEquipCommand.getOverrideFor(player.getUUID(), getCraftPlayer());
                if (override != null) {
                    player.getBukkitEntity().updateInventory();
                }
            }, 1);
        }
        super.handleContainerClick(packet);
    }

    @Override
    public void handleCustomPayload(ServerboundCustomPayloadPacket packet) {
        if (NMSHandler.debugPackets) {
            Debug.log("Custom packet payload: " + packet.payload().type().id().toString() + " sent from " + player.getScoreboardName());
        }
        super.handleCustomPayload(packet);
    }

    @Override
    public void handleSignUpdate(ServerboundSignUpdatePacket packet) {
        BlockPos expected = fakeSignExpected;
        if (expected != null && packet.pos().equals(expected)) {
            fakeSignExpected = null;
            Bukkit.getScheduler().runTask(NMSHandler.getJavaPlugin(), () -> {
                if (!player.getBukkitEntity().isOnline()) {
                    return;
                }
                if (player.level().isLoaded(expected)) {
                    this.connection.send(new ClientboundBlockUpdatePacket(player.level(), expected));
                }
                PlayerChangesSignScriptEvent evt = (PlayerChangesSignScriptEvent) PlayerChangesSignScriptEvent.instance.clone();
                evt.material = new MaterialTag(Material.OAK_WALL_SIGN);
                evt.location = new LocationTag(player.getBukkitEntity().getLocation());
                evt.event = new SignChangeEvent(CraftBlock.at(player.level(), expected), player.getBukkitEntity(), packet.lines().toArray(new String[4]), Side.FRONT);
                evt.fire(evt.event);
            });
            return;
        }
        super.handleSignUpdate(packet);
    }

    @Override
    public void handleMovePlayer(ServerboundMovePlayerPacket packet) {
        if (!DenizenPacketHandler.forceNoclip.isEmpty() && DenizenPacketHandler.forceNoclip.contains(player.getUUID())) {
            PacketUtils.ensureRunningOnSameThread(packet, this, player.level());
            player.noPhysics = true;
        }
        super.handleMovePlayer(packet);
    }

    // For compatibility with other plugins using Reflection weirdly...
    @Override
    public void send(Packet<?> packet) {
        super.send(packet);
    }
}
