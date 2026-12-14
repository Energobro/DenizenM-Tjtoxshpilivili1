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
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.DataLayer;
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

    public static final BlockState LIGHT_TOGGLE = Blocks.LIGHT.defaultBlockState();
    public static final BlockState AIR = Blocks.AIR.defaultBlockState();
    public static final byte[] FULL_LIGHT_LAYER = new DataLayer(15).getData();
    public static final byte[] EMPTY_LIGHT_LAYER = new byte[DataLayer.SIZE];

    public static BlockState getNMSState(FakeBlock block) {
        return ((CraftBlockData) block.material.getModernData()).getState();
    }

    public static boolean hasLight(DataLayer layer) {
        if (layer == null || layer.isEmpty()) {
            return false;
        }
        for (byte value : layer.getData()) {
            if (value != 0) {
                return true;
            }
        }
        return false;
    }

    public static DataLayer readLightLayer(BitSet mask, List<byte[]> updates, int index) {
        return mask.get(index) ? new DataLayer(updates.get(mask.get(0, index).cardinality())) : null;
    }

    public static void removeLightLayer(BitSet mask, BitSet emptyMask, List<byte[]> updates, int index) {
        if (mask.get(index)) {
            updates.remove(mask.get(0, index).cardinality());
            mask.clear(index);
        }
        emptyMask.clear(index);
    }

    public static void stripSectionLight(ClientboundLightUpdatePacketData light, int index, boolean naturalLoad, boolean skyLit) {
        removeLightLayer(light.blockYMask(), light.emptyBlockYMask(), light.blockUpdates(), index);
        removeLightLayer(light.skyYMask(), light.emptySkyYMask(), light.skyUpdates(), index);
        if (naturalLoad) {
            light.skyYMask().set(index);
            light.skyUpdates().add(light.skyYMask().get(0, index).cardinality(), skyLit ? FULL_LIGHT_LAYER : EMPTY_LIGHT_LAYER);
        }
    }

    public static ClientboundLightUpdatePacketData copyLightData(ClientboundLightUpdatePacketData light) {
        return new ClientboundLightUpdatePacketData((BitSet) light.skyYMask().clone(), (BitSet) light.blockYMask().clone(), (BitSet) light.emptySkyYMask().clone(),
                (BitSet) light.emptyBlockYMask().clone(), new ArrayList<>(light.skyUpdates()), new ArrayList<>(light.blockUpdates()));
    }

    public static ClientboundSectionBlocksUpdatePacket buildSectionPatch(SectionPos sectionPos, PalettedContainer<BlockState> states, boolean[] fakeOffsets, DataLayer blockLight, boolean lit) {
        short[] offsets = new short[4096];
        int count = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                boolean solidBelow = false;
                for (int y = 0; y < 16; y++) {
                    int offset = x << 8 | z << 4 | y;
                    BlockState state = states.get(x, y, z);
                    boolean air = state.isAir();
                    if (fakeOffsets[offset] || (lit && (air ? solidBelow : blockLight != null && blockLight.get(x, y, z) != 0 && !state.hasBlockEntity()))) {
                        offsets[count++] = (short) offset;
                    }
                    solidBelow = !air;
                }
            }
        }
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(16 + count * 8));
        buf.writeLong(sectionPos.asLong());
        buf.writeVarInt(count * 2);
        for (int i = 0; i < count; i++) {
            int offset = offsets[i];
            BlockState state = states.get(offset >> 8, offset & 15, offset >> 4 & 15);
            buf.writeVarLong((long) Block.getId(state.getLightEmission() == 0 ? LIGHT_TOGGLE : AIR) << 12 | offset);
            buf.writeVarLong((long) Block.getId(state) << 12 | offset);
        }
        return ClientboundSectionBlocksUpdatePacket.STREAM_CODEC.decode(buf);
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

    public static List<Packet<?>> getPaperExtraPackets(ClientboundLevelChunkPacketData data) {
        if (!Denizen.supportsPaper || !tryPaperExtraPackets) {
            return null;
        }
        try {
            if (PAPER_CHUNKDATA_GET_EXTRA_PACKETS == null) {
                PAPER_CHUNKDATA_GET_EXTRA_PACKETS = MethodHandles.publicLookup().unreflect(ClientboundLevelChunkPacketData.class.getMethod("getExtraPackets"));
            }
            return (List<Packet<?>>) PAPER_CHUNKDATA_GET_EXTRA_PACKETS.invoke(data);
        }
        catch (Throwable ex) {
            tryPaperExtraPackets = false;
            Debug.echoError("Paper chunk extraPackets access failed:");
            Debug.echoError(ex);
            return null;
        }
    }

    public static void addFilteredExtraPackets(ClientboundLevelChunkPacketData originalData, List into, List<FakeBlockEntry> entries) {
        List<Packet<?>> originalExtra = getPaperExtraPackets(originalData);
        if (originalExtra == null) {
            return;
        }
        for (Packet<?> extra : originalExtra) {
            if (extra instanceof ClientboundBlockEntityDataPacket bePacket && isOverriddenByFakeBlock(bePacket.getPos(), entries)) {
                continue;
            }
            into.add(extra);
        }
    }

    public static void copyFilteredExtraPackets(ClientboundLevelChunkPacketData originalData, ClientboundLevelChunkPacketData modifiedData, List<FakeBlockEntry> entries) {
        List<Packet<?>> modifiedExtra = getPaperExtraPackets(modifiedData);
        if (modifiedExtra != null) {
            addFilteredExtraPackets(originalData, modifiedExtra, entries);
        }
    }

    public static Packet<ClientGamePacketListener> bundleWithPatches(ClientboundLevelChunkWithLightPacket chunkPacket, ClientboundLevelChunkPacketData originalData, ClientboundLevelChunkPacketData modifiedData,
                                                                     List<FakeBlockEntry> entries, List<Packet<? super ClientGamePacketListener>> patches) {
        if (patches.isEmpty()) {
            copyFilteredExtraPackets(originalData, modifiedData, entries);
            return chunkPacket;
        }
        List<Packet<? super ClientGamePacketListener>> packets = new ArrayList<>(patches.size() + 1);
        packets.add(chunkPacket);
        addFilteredExtraPackets(originalData, packets, entries);
        packets.addAll(patches);
        return new ClientboundBundlePacket(packets);
    }

    public static byte[] rewriteChunkSections(ClientboundLevelChunkPacketData originalData, int chunkX, int chunkZ, int worldMinY, int worldMaxY, Registry<Biome> biomeRegistry, List<FakeBlockEntry> entries,
                                              ClientboundLightUpdatePacketData light, boolean naturalLoad, List<Packet<? super ClientGamePacketListener>> patches) throws Throwable {
        FriendlyByteBuf serial = originalData.getReadBuffer();
        FriendlyByteBuf outputSerial = new FriendlyByteBuf(Unpooled.buffer(serial.readableBytes()));
        int minChunkY = worldMinY >> 4;
        int maxChunkY = worldMaxY >> 4;
        int sectionCount = maxChunkY - minChunkY;
        boolean[] fakeSections = new boolean[sectionCount];
        for (FakeBlockEntry entry : entries) {
            int section = (entry.y >> 4) - minChunkY;
            if (section >= 0 && section < sectionCount) {
                fakeSections[section] = true;
            }
        }
        DataLayer[] blockLight = new DataLayer[sectionCount];
        boolean[] skyLit = new boolean[sectionCount];
        boolean[] litSections = new boolean[sectionCount];
        if (light != null) {
            boolean hadSkyLight = false;
            for (int section = 0; section < sectionCount; section++) {
                if (fakeSections[section]) {
                    blockLight[section] = readLightLayer(light.blockYMask(), light.blockUpdates(), section + 1);
                    boolean sky = hasLight(readLightLayer(light.skyYMask(), light.skyUpdates(), section + 1));
                    hadSkyLight |= sky;
                    skyLit[section] = naturalLoad ? hadSkyLight : sky;
                    litSections[section] = skyLit[section] || hasLight(blockLight[section]);
                }
            }
        }
        boolean[] fakeOffsets = new boolean[4096];
        List<Packet<? super ClientGamePacketListener>> sectionPatches = new ArrayList<>();
        for (int y = minChunkY; y < maxChunkY; y++) {
            int blockCount = serial.readShort();
            int fluidCount = serial.readShort();
            // reflected constructors as workaround for spigot remapper bug - Mojang "IdMap" became Spigot "IRegistry" but should be "Registry"
            PalettedContainer<BlockState> states = (PalettedContainer<BlockState>) PALETTEDCONTAINER_CTOR.newInstance(Blocks.AIR.defaultBlockState(), Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY));
            states.read(serial);
            PalettedContainer<Holder<Biome>> biomes = (PalettedContainer<Holder<Biome>>) PALETTEDCONTAINER_CTOR.newInstance(biomeRegistry.getOrThrow(Biomes.PLAINS), Strategy.createForBiomes(biomeRegistry.asHolderIdMap()));
            biomes.read(serial);
            int section = y - minChunkY;
            if (fakeSections[section]) {
                Arrays.fill(fakeOffsets, false);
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
                        fakeOffsets[blockX << 8 | blockZ << 4 | blockY] = true;
                    }
                }
                if (light != null) {
                    sectionPatches.add(buildSectionPatch(SectionPos.of(chunkX, y, chunkZ), states, fakeOffsets, blockLight[section], litSections[section]));
                }
            }
            outputSerial.writeShort(blockCount);
            outputSerial.writeShort(fluidCount);
            states.write(outputSerial);
            biomes.write(outputSerial);
        }
        if (light != null) {
            for (int section = 0; section < sectionCount; section++) {
                if (fakeSections[section]) {
                    stripSectionLight(light, section + 1, naturalLoad, skyLit[section]);
                }
            }
            patches.addAll(sectionPatches);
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
                                                 int chunkX, int chunkZ, int worldMinY, int worldMaxY, Registry<Biome> biomeRegistry, List<FakeBlockEntry> entries,
                                                 ClientboundLightUpdatePacketData light, boolean naturalLoad, List<Packet<? super ClientGamePacketListener>> patches, long deadlineNanos) {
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
                    byte[] outputBytes = rewriteChunkSections(originalPacket.chunkData(), chunkX, chunkZ, worldMinY, worldMaxY, biomeRegistry, entries, light, naturalLoad, patches);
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

    public static Packet<ClientGamePacketListener> handleMapChunkPacket(World world, ClientboundLevelChunkWithLightPacket originalPacket, int chunkX, int chunkZ, List<FakeBlock> blocks, boolean naturalLoad) {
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
            ClientboundLightUpdatePacketData light = copyLightData(originalPacket.lightData());
            List<Packet<? super ClientGamePacketListener>> patches = new ArrayList<>();
            if (!isPaperReady(originalPacket)) {
                ClientboundLevelChunkPacketData modifiedChunkData = (ClientboundLevelChunkPacketData) CHUNKDATA_CONSTRUCTOR.invokeExact(originalPacket.chunkData().getHeightmaps(), new byte[0], blockEntities);
                copyFilteredExtraPackets(originalPacket.chunkData(), modifiedChunkData, entries);
                List<Packet<?>> extraPackets = getPaperExtraPackets(modifiedChunkData);
                if (extraPackets != null) {
                    extraPackets.add(new ClientboundBundlePacket(patches));
                }
                ClientboundLevelChunkWithLightPacket duplicateCorePacket = new ClientboundLevelChunkWithLightPacket(chunkX, chunkZ, modifiedChunkData, light);
                if (!setPaperReady(duplicateCorePacket, false)) {
                    return originalPacket;
                }
                scheduleAsyncChunkRewrite(originalPacket, modifiedChunkData, duplicateCorePacket, chunkX, chunkZ, worldMinY, worldMaxY, biomeRegistry, entries,
                        extraPackets == null ? null : light, naturalLoad, patches, System.nanoTime() + antiXrayTimeoutNanos);
                return duplicateCorePacket;
            }
            byte[] outputBytes = rewriteChunkSections(originalPacket.chunkData(), chunkX, chunkZ, worldMinY, worldMaxY, biomeRegistry, entries, light, naturalLoad, patches);
            ClientboundLevelChunkPacketData modifiedChunkData = (ClientboundLevelChunkPacketData) CHUNKDATA_CONSTRUCTOR.invokeExact(originalPacket.chunkData().getHeightmaps(), outputBytes, blockEntities);
            ClientboundLevelChunkWithLightPacket duplicateCorePacket = new ClientboundLevelChunkWithLightPacket(chunkX, chunkZ, modifiedChunkData, light);
            setPaperReady(duplicateCorePacket, true);
            return bundleWithPatches(duplicateCorePacket, originalPacket.chunkData(), modifiedChunkData, entries, patches);
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
        return originalPacket;
    }
}
