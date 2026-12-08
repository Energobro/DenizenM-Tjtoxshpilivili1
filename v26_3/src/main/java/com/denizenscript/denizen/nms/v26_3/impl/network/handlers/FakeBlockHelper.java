package com.denizenscript.denizen.nms.v26_3.impl.network.handlers;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.utilities.blocks.FakeBlock;
import com.denizenscript.denizencore.utilities.ReflectionHelper;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.Strategy;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftRegistry;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.data.CraftBlockData;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class FakeBlockHelper {

    public static Field CHUNKDATA_BLOCK_ENTITIES = ReflectionHelper.getFields(ClientboundLevelChunkPacketData.class).getFirstOfType(List.class);
    public static MethodHandle CHUNKDATA_CONSTRUCTOR = ReflectionHelper.getConstructor(ClientboundLevelChunkPacketData.class, Map.class, byte[].class, List.class);
    public static MethodHandle CHUNKDATA_BUFFER_SETTER = ReflectionHelper.getFinalSetterForFirstOfType(ClientboundLevelChunkPacketData.class, byte[].class);
    public static Class CHUNKDATA_BLOCKENTITYINFO_CLASS = Arrays.stream(ClientboundLevelChunkPacketData.class.getDeclaredClasses()).filter(c -> c.getSimpleName().equals("BlockEntityInfo")).findFirst()
            .orElseGet(() -> Arrays.stream(ClientboundLevelChunkPacketData.class.getDeclaredClasses()).filter(c -> !c.isInterface()).findFirst().get());
    public static MethodHandle CHUNKDATA_BLOCK_ENTITY_CONSTRUCTOR = ReflectionHelper.getConstructor(CHUNKDATA_BLOCKENTITYINFO_CLASS, byte.class, short.class, BlockEntityType.class, Optional.class);
    public static Field CHUNKDATA_BLOCKENTITYINFO_PACKEDXZ = ReflectionHelper.getFields(CHUNKDATA_BLOCKENTITYINFO_CLASS).get("packedXZ");
    public static Field CHUNKDATA_BLOCKENTITYINFO_Y = ReflectionHelper.getFields(CHUNKDATA_BLOCKENTITYINFO_CLASS).get("y");
    public static Constructor<?> PALETTEDCONTAINER_CTOR = Arrays.stream(PalettedContainer.class.getConstructors()).filter(c -> c.getParameterCount() == 2).findFirst().get();

    public record FakeBlockEntry(int x, int y, int z, BlockState state) {
    }

    private static class AntiXrayExecutorHolder {
        static final ScheduledExecutorService INSTANCE = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread thread = new Thread(r, "Denizen-FakeBlock-AntiXray");
            thread.setDaemon(true);
            return thread;
        });
    }

    public static long antiXrayTimeoutNanos = TimeUnit.SECONDS.toNanos(5);

    public static BlockState getNMSState(FakeBlock block) {
        return ((CraftBlockData) block.material.getModernData()).getState();
    }

    public static boolean anyBlocksInSection(List<FakeBlockEntry> entries, int y) {
        int minY = y << 4;
        int maxY = (y << 4) + 16;
        for (FakeBlockEntry entry : entries) {
            if (entry.y >= minY && entry.y < maxY) {
                return true;
            }
        }
        return false;
    }

    public static MethodHandle PAPER_CHUNK_SET_READY;
    public static boolean tryPaperPatch = true;
    public static MethodHandle PAPER_CHUNK_IS_READY;
    public static boolean tryPaperReadyCheck = true;
    public static MethodHandle PAPER_CHUNKDATA_GET_EXTRA_PACKETS;
    public static boolean tryPaperExtraPackets = true;

    public static boolean setPaperReady(ClientboundLevelChunkWithLightPacket packet, boolean ready) {
        if (!Denizen.supportsPaper || !tryPaperPatch) {
            return false;
        }
        try {
            if (PAPER_CHUNK_SET_READY == null) {
                PAPER_CHUNK_SET_READY = MethodHandles.publicLookup().unreflect(ClientboundLevelChunkWithLightPacket.class.getMethod("setReady", boolean.class));
            }
            PAPER_CHUNK_SET_READY.invoke(packet, ready);
            return true;
        }
        catch (Throwable ex) {
            tryPaperPatch = false;
            Debug.echoError("Paper packet patch failed:");
            Debug.echoError(ex);
            return false;
        }
    }

    public static boolean isPaperReady(ClientboundLevelChunkWithLightPacket packet) {
        if (!Denizen.supportsPaper || !tryPaperReadyCheck) {
            return true;
        }
        try {
            if (PAPER_CHUNK_IS_READY == null) {
                PAPER_CHUNK_IS_READY = MethodHandles.publicLookup().unreflect(ClientboundLevelChunkWithLightPacket.class.getMethod("isReady"));
            }
            return (boolean) PAPER_CHUNK_IS_READY.invoke(packet);
        }
        catch (Throwable ex) {
            tryPaperReadyCheck = false;
            Debug.echoError("Paper chunk ready check failed:");
            Debug.echoError(ex);
            return true;
        }
    }

    public static boolean isOverriddenByFakeBlock(BlockPos pos, List<FakeBlockEntry> entries) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        for (FakeBlockEntry entry : entries) {
            if (entry.x == x && entry.y == y && entry.z == z) {
                return true;
            }
        }
        return false;
    }

    public static void copyFilteredExtraPackets(ClientboundLevelChunkPacketData originalData, ClientboundLevelChunkPacketData modifiedData, List<FakeBlockEntry> entries) {
        if (!Denizen.supportsPaper || !tryPaperExtraPackets) {
            return;
        }
        try {
            if (PAPER_CHUNKDATA_GET_EXTRA_PACKETS == null) {
                PAPER_CHUNKDATA_GET_EXTRA_PACKETS = MethodHandles.publicLookup().unreflect(ClientboundLevelChunkPacketData.class.getMethod("getExtraPackets"));
            }
            List<Packet<?>> originalExtra = (List<Packet<?>>) PAPER_CHUNKDATA_GET_EXTRA_PACKETS.invoke(originalData);
            if (originalExtra.isEmpty()) {
                return;
            }
            List<Packet<?>> modifiedExtra = (List<Packet<?>>) PAPER_CHUNKDATA_GET_EXTRA_PACKETS.invoke(modifiedData);
            for (Packet<?> extra : originalExtra) {
                if (extra instanceof ClientboundBlockEntityDataPacket bePacket && isOverriddenByFakeBlock(bePacket.getPos(), entries)) {
                    continue;
                }
                modifiedExtra.add(extra);
            }
        }
        catch (Throwable ex) {
            tryPaperExtraPackets = false;
            Debug.echoError("Paper chunk extraPackets copy failed:");
            Debug.echoError(ex);
        }
    }

    public static byte[] rewriteChunkSections(ClientboundLevelChunkPacketData originalData, int worldMinY, int worldMaxY, Registry<Biome> biomeRegistry, List<FakeBlockEntry> entries) throws Throwable {
        FriendlyByteBuf serial = originalData.getReadBuffer();
        FriendlyByteBuf outputSerial = new FriendlyByteBuf(Unpooled.buffer(serial.readableBytes()));
        int minChunkY = worldMinY >> 4;
        int maxChunkY = worldMaxY >> 4;
        for (int y = minChunkY; y < maxChunkY; y++) {
            int blockCount = serial.readShort();
            int fluidCount = serial.readShort();
            // reflected constructors as workaround for spigot remapper bug - Mojang "IdMap" became Spigot "IRegistry" but should be "Registry"
            PalettedContainer<BlockState> states = (PalettedContainer<BlockState>) PALETTEDCONTAINER_CTOR.newInstance(Blocks.AIR.defaultBlockState(), Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY));
            states.read(serial);
            PalettedContainer<Holder<Biome>> biomes = (PalettedContainer<Holder<Biome>>) PALETTEDCONTAINER_CTOR.newInstance(biomeRegistry.getOrThrow(Biomes.PLAINS), Strategy.createForBiomes(biomeRegistry.asHolderIdMap()));
            biomes.read(serial);
            if (anyBlocksInSection(entries, y)) {
                int minY = y << 4;
                int maxY = (y << 4) + 16;
                for (FakeBlockEntry entry : entries) {
                    int blockY = entry.y;
                    if (blockY >= minY && blockY < maxY) {
                        int blockX = entry.x & 15;
                        blockY &= 15;
                        int blockZ = entry.z & 15;
                        BlockState oldState = states.get(blockX, blockY, blockZ);
                        BlockState newState = entry.state;
                        if (oldState.isAir() && !newState.isAir()) {
                            blockCount++;
                        }
                        else if (newState.isAir() && !oldState.isAir()) {
                            blockCount--;
                        }
                        if (oldState.getFluidState().isEmpty() && !newState.getFluidState().isEmpty()) {
                            fluidCount++;
                        }
                        else if (newState.getFluidState().isEmpty() && !oldState.getFluidState().isEmpty()) {
                            fluidCount--;
                        }
                        states.set(blockX, blockY, blockZ, newState);
                    }
                }
            }
            outputSerial.writeShort(blockCount);
            outputSerial.writeShort(fluidCount);
            states.write(outputSerial);
            biomes.write(outputSerial);
        }
        return Arrays.copyOf(outputSerial.array(), outputSerial.writerIndex());
    }

    public static byte[] copyRawBuffer(ClientboundLevelChunkPacketData data) {
        FriendlyByteBuf buf = data.getReadBuffer();
        byte[] bytes = new byte[buf.readableBytes()];
        buf.readBytes(bytes);
        return bytes;
    }

    public static void scheduleAsyncChunkRewrite(ClientboundLevelChunkWithLightPacket originalPacket, ClientboundLevelChunkPacketData modifiedChunkData, ClientboundLevelChunkWithLightPacket modifiedPacket,
                                                 int worldMinY, int worldMaxY, Registry<Biome> biomeRegistry, List<FakeBlockEntry> entries, long deadlineNanos) {
        Runnable task = new Runnable() {
            @Override
            public void run() {
                try {
                    if (!isPaperReady(originalPacket)) {
                        if (System.nanoTime() - deadlineNanos < 0) {
                            AntiXrayExecutorHolder.INSTANCE.schedule(this, 1, TimeUnit.MILLISECONDS);
                            return;
                        }
                        CHUNKDATA_BUFFER_SETTER.invoke(modifiedChunkData, copyRawBuffer(originalPacket.chunkData()));
                        setPaperReady(modifiedPacket, true);
                        return;
                    }
                    byte[] outputBytes = rewriteChunkSections(originalPacket.chunkData(), worldMinY, worldMaxY, biomeRegistry, entries);
                    CHUNKDATA_BUFFER_SETTER.invoke(modifiedChunkData, outputBytes);
                    setPaperReady(modifiedPacket, true);
                }
                catch (Throwable ex) {
                    Debug.echoError(ex);
                    try {
                        CHUNKDATA_BUFFER_SETTER.invoke(modifiedChunkData, copyRawBuffer(originalPacket.chunkData()));
                    }
                    catch (Throwable ignored) {
                    }
                    setPaperReady(modifiedPacket, true);
                }
            }
        };
        AntiXrayExecutorHolder.INSTANCE.execute(task);
    }

    public static ClientboundLevelChunkWithLightPacket handleMapChunkPacket(World world, ClientboundLevelChunkWithLightPacket originalPacket, int chunkX, int chunkZ, List<FakeBlock> blocks) {
        try {
            int worldMinY = world.getMinHeight();
            int worldMaxY = world.getMaxHeight();
            List<FakeBlockEntry> entries = new ArrayList<>(blocks.size());
            for (FakeBlock block : blocks) {
                if (block.material != null) {
                    LocationTag loc = block.location;
                    entries.add(new FakeBlockEntry(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ(), getNMSState(block)));
                }
            }
            if (entries.isEmpty()) {
                return originalPacket;
            }
            List blockEntities = new ArrayList((List) CHUNKDATA_BLOCK_ENTITIES.get(originalPacket.chunkData()));
            for (int i = 0; i < blockEntities.size(); i++) {
                Object blockEnt = blockEntities.get(i);
                byte xz = CHUNKDATA_BLOCKENTITYINFO_PACKEDXZ.getByte(blockEnt);
                short y = CHUNKDATA_BLOCKENTITYINFO_Y.getShort(blockEnt);
                int x = (chunkX << 4) + ((xz >> 4) & 15);
                int z = (chunkZ << 4) + (xz & 15);
                for (FakeBlockEntry entry : entries) {
                    if (entry.x == x && entry.y == y && entry.z == z) {
                        blockEntities.remove(i--);
                        break;
                    }
                }
            }
            for (FakeBlockEntry entry : entries) {
                if (entry.y < worldMinY || entry.y >= worldMaxY) {
                    continue;
                }
                if (entry.state.getBlock() instanceof EntityBlock entityBlock) {
                    BlockEntity newBlockEnt = entityBlock.newBlockEntity(new BlockPos(entry.x, entry.y, entry.z), entry.state);
                    if (newBlockEnt != null) {
                        byte xz = (byte) (((entry.x & 15) << 4) | (entry.z & 15));
                        CompoundTag tag = newBlockEnt.getUpdateTag(CraftRegistry.getMinecraftRegistry());
                        Object newData = CHUNKDATA_BLOCK_ENTITY_CONSTRUCTOR.invoke(xz, (short) entry.y, newBlockEnt.getType(), tag.isEmpty() ? Optional.empty() : Optional.of(tag));
                        blockEntities.add(newData);
                    }
                }
            }
            Registry<Biome> biomeRegistry = ((CraftWorld) world).getHandle().registryAccess().lookupOrThrow(Registries.BIOME);
            if (!isPaperReady(originalPacket)) {
                ClientboundLevelChunkPacketData modifiedChunkData = (ClientboundLevelChunkPacketData) CHUNKDATA_CONSTRUCTOR.invokeExact(originalPacket.chunkData().getHeightmaps(), new byte[0], blockEntities);
                copyFilteredExtraPackets(originalPacket.chunkData(), modifiedChunkData, entries);
                ClientboundLevelChunkWithLightPacket duplicateCorePacket = new ClientboundLevelChunkWithLightPacket(chunkX, chunkZ, modifiedChunkData, originalPacket.lightData());
                if (!setPaperReady(duplicateCorePacket, false)) {
                    return originalPacket;
                }
                scheduleAsyncChunkRewrite(originalPacket, modifiedChunkData, duplicateCorePacket, worldMinY, worldMaxY, biomeRegistry, entries, System.nanoTime() + antiXrayTimeoutNanos);
                return duplicateCorePacket;
            }
            byte[] outputBytes = rewriteChunkSections(originalPacket.chunkData(), worldMinY, worldMaxY, biomeRegistry, entries);
            ClientboundLevelChunkPacketData modifiedChunkData = (ClientboundLevelChunkPacketData) CHUNKDATA_CONSTRUCTOR.invokeExact(originalPacket.chunkData().getHeightmaps(), outputBytes, blockEntities);
            copyFilteredExtraPackets(originalPacket.chunkData(), modifiedChunkData, entries);
            ClientboundLevelChunkWithLightPacket duplicateCorePacket = new ClientboundLevelChunkWithLightPacket(chunkX, chunkZ, modifiedChunkData, originalPacket.lightData());
            setPaperReady(duplicateCorePacket, true);
            return duplicateCorePacket;
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
        return originalPacket;
    }
}
