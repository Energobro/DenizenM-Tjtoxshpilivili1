package com.denizenscript.denizen.utilities.blocks;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.NMSVersion;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.packets.NetworkInterceptHelper;
import com.denizenscript.denizencore.objects.core.DurationTag;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Creates a temporary fake block and shows it to a PlayerTag.
 */
public class FakeBlock {

    public static class FakeBlockMap {

        // Read off the main thread by <player.fake_block_locations> and <player.fake_block[...]>, while showfake and the expiry tasks write it
        // from the main thread. A plain HashMap can be restructured by a put or a remove while a reader is walking it, so this one is concurrent.
        public Map<LocationTag, FakeBlock> byLocation = new ConcurrentHashMap<>();

        // Main thread only, deliberately left plain: it is written here beside byLocation, and read only by the chunk and block-update packet
        // handlers, which cannot run off-thread - DenizenNetworkManagerImpl skips the whole interception layer for a packet sent from another
        // thread, bar the few types listed there, and none of those are block packets. Anything that starts writing this off-thread must
        // make the per-chunk lists safe too, not just the map.
        public Map<ChunkCoordinate, List<FakeBlock>> byChunk = new HashMap<>();

        public FakeBlock getOrAdd(PlayerTag player, LocationTag location) {
            location = new LocationTag(location.getBlockX(), location.getBlockY(), location.getBlockZ(), location.getWorldName());
            FakeBlock block = byLocation.get(location);
            if (block != null) {
                return block;
            }
            block = new FakeBlock(player, location);
            byLocation.put(location, block);
            List<FakeBlock> chunkBlocks = byChunk.computeIfAbsent(block.chunkCoord, k -> new ArrayList<>());
            block.chunkIndex = chunkBlocks.size();
            chunkBlocks.add(block);
            return block;
        }

        public void remove(FakeBlock block) {
            if (byLocation.remove(block.location) != null) {
                List<FakeBlock> chunkBlocks = byChunk.get(block.chunkCoord);
                if (chunkBlocks != null) {
                    int last = chunkBlocks.size() - 1;
                    int index = block.chunkIndex;
                    if (index <= last && chunkBlocks.get(index) == block) {
                        FakeBlock moved = chunkBlocks.remove(last);
                        if (index != last) {
                            chunkBlocks.set(index, moved);
                            moved.chunkIndex = index;
                        }
                    }
                    else {
                        chunkBlocks.remove(block);
                    }
                    if (chunkBlocks.isEmpty()) {
                        byChunk.remove(block.chunkCoord);
                    }
                }
            }
        }
    }

    // Concurrent for the same reason as byLocation above: the PlayerTag fake-block tags read it off the main thread. Every write is still on the main thread.
    public final static Map<UUID, FakeBlockMap> blocks = new ConcurrentHashMap<>();

    public static FakeBlock getFakeBlockFor(UUID id, LocationTag location) {
        FakeBlockMap map = blocks.get(id);
        if (map == null) {
            return null;
        }
        return map.byLocation.get(location);
    }

    public static List<FakeBlock> getFakeBlocksFor(UUID id, ChunkCoordinate chunkCoord) {
        FakeBlockMap map = blocks.get(id);
        if (map == null) {
            return null;
        }
        return map.byChunk.get(chunkCoord);
    }

    public final PlayerTag player;
    public final LocationTag location;
    public final ChunkCoordinate chunkCoord;
    // Volatile because <player.fake_block[...]> hands this field straight back off the main thread, and updateBlock writes it *after* the
    // block has already been published into byLocation - without it a reader could find the block and still see the previous material, or null.
    public volatile MaterialTag material;
    private final long order = nextOrder++;
    private long expiresAt = 0;
    private int chunkIndex;

    private FakeBlock(PlayerTag player, LocationTag location) {
        this.player = player;
        this.location = location;
        this.chunkCoord = new ChunkCoordinate(location);
    }

    public static void showFakeBlockTo(List<PlayerTag> players, LocationTag location, MaterialTag material, DurationTag duration, boolean sendNow) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        NetworkInterceptHelper.enable();
        for (PlayerTag player : players) {
            if (!player.isOnline() || !player.isValid()) {
                continue;
            }
            UUID uuid = player.getPlayerEntity().getUniqueId();
            FakeBlockMap playerBlocks = blocks.computeIfAbsent(uuid, k -> new FakeBlockMap());
            FakeBlock block = playerBlocks.getOrAdd(player, location);
            block.updateBlock(material, duration, sendNow);
        }
    }

    public static void stopShowingTo(List<PlayerTag> players, final LocationTag location) {
        for (PlayerTag player : players) {
            FakeBlockMap playerBlocks = blocks.get(player.getUUID());
            if (playerBlocks != null) {
                FakeBlock block = playerBlocks.byLocation.get(location);
                if (block != null) {
                    block.cancelBlock();
                }
            }
        }
    }

    // Main thread only: written from cancelBlock/updateBlock and from the scheduled task itself, which the Bukkit scheduler runs on the main thread.
    public static HashMap<ChunkCoordinate, BukkitTask> scheduled = new HashMap<>();

    private static final TreeSet<FakeBlock> expiring = new TreeSet<>(Comparator.comparingLong((FakeBlock block) -> block.expiresAt).thenComparingLong(block -> block.order));
    private static BukkitTask expiryTask = null;
    private static long nextOrder = 0;

    public static void scheduleChunkRefresh(World world, ChunkCoordinate coord) {
        BukkitTask task = scheduled.get(coord);
        if (task != null && !task.isCancelled()) {
            return;
        }
        scheduled.put(coord, Bukkit.getScheduler().runTaskLater(Denizen.getInstance(), () -> {
            try {
                world.refreshChunk(coord.x, coord.z);
            }
            finally {
                scheduled.remove(coord);
            }
        }, 1));
    }

    private static void expireBlocks() {
        long now = Bukkit.getCurrentTick();
        while (!expiring.isEmpty() && expiring.first().expiresAt <= now) {
            FakeBlock block = expiring.pollFirst();
            block.expiresAt = 0;
            block.cancelBlock();
        }
        if (expiring.isEmpty()) {
            expiryTask.cancel();
            expiryTask = null;
        }
    }

    private void clearExpiry() {
        if (expiresAt != 0) {
            expiring.remove(this);
            expiresAt = 0;
        }
    }

    private void scheduleExpiry(long ticks) {
        expiresAt = Bukkit.getCurrentTick() + ticks;
        expiring.add(this);
        if (expiryTask == null) {
            expiryTask = Bukkit.getScheduler().runTaskTimer(Denizen.getInstance(), FakeBlock::expireBlocks, 1, 1);
        }
    }

    public void cancelBlock() {
        clearExpiry();
        material = null;
        FakeBlockMap mapping = blocks.get(player.getUUID());
        if (mapping != null) {
            mapping.remove(this);
            if (mapping.byChunk.isEmpty()) {
                blocks.remove(player.getUUID());
            }
        }
        if (player.isOnline()) {
            World world = location.getWorld();
            if (world != null) {
                scheduleChunkRefresh(world, chunkCoord);
                if (!NMSHandler.getVersion().isAtLeast(NMSVersion.v1_18)) {
                    player.getPlayerEntity().sendBlockChange(location, location.getBlock().getBlockData());
                }
            }
        }
    }

    private void updateBlock(MaterialTag material, DurationTag duration, boolean sendNow) {
        clearExpiry();
        this.material = material;
        World world = location.getWorld();
        if (world != null && player.hasChunkLoaded(location.getChunk())) {
            if (sendNow || !NMSHandler.getVersion().isAtLeast(NMSVersion.v1_18)) {
                player.getPlayerEntity().sendBlockChange(location, material.getModernData());
            }
            scheduleChunkRefresh(world, chunkCoord);
        }
        if (duration != null && duration.getTicks() > 0) {
            scheduleExpiry(duration.getTicks());
        }
    }
}