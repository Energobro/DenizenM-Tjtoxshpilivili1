package com.denizenscript.denizen.objects;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.abstracts.BiomeNMS;
import com.denizenscript.denizen.nms.interfaces.EntityHelper;
import com.denizenscript.denizen.nms.util.PlayerProfile;
import com.denizenscript.denizen.objects.properties.bukkit.BukkitColorExtensions;
import com.denizenscript.denizen.objects.properties.material.MaterialAttachmentFace;
import com.denizenscript.denizen.objects.properties.material.MaterialDirectional;
import com.denizenscript.denizen.objects.properties.material.MaterialDistance;
import com.denizenscript.denizen.objects.properties.material.MaterialHalf;
import com.denizenscript.denizen.scripts.commands.world.SwitchCommand;
import com.denizenscript.denizen.utilities.*;
import com.denizenscript.denizen.utilities.blocks.SpawnableHelper;
import com.denizenscript.denizen.utilities.flags.DataPersistenceFlagTracker;
import com.denizenscript.denizen.utilities.flags.LocationFlagSearchHelper;
import com.denizenscript.denizen.utilities.world.PathFinder;
import com.denizenscript.denizen.utilities.world.WorldListChangeTracker;
import com.denizenscript.denizencore.DenizenCore;
import com.denizenscript.denizencore.flags.AbstractFlagTracker;
import com.denizenscript.denizencore.flags.FlaggableObject;
import com.denizenscript.denizencore.objects.*;
import com.denizenscript.denizencore.objects.core.*;
import com.denizenscript.denizencore.objects.notable.Notable;
import com.denizenscript.denizencore.objects.notable.Note;
import com.denizenscript.denizencore.objects.notable.NoteManager;
import com.denizenscript.denizencore.tags.Attribute;
import com.denizenscript.denizencore.tags.ObjectTagProcessor;
import com.denizenscript.denizencore.tags.TagContext;
import com.denizenscript.denizencore.tags.TagManager;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.SimplexNoise;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import com.denizenscript.denizencore.utilities.text.StringHolder;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.banner.PatternType;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.sign.Side;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.block.structure.UsageMode;
import org.bukkit.entity.*;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.*;
import org.bukkit.loot.LootTable;
import org.bukkit.loot.Lootable;
import org.bukkit.material.Attachable;
import org.bukkit.material.MaterialData;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import org.bukkit.util.*;

import java.lang.ref.WeakReference;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class LocationTag extends org.bukkit.Location implements VectorObject, ObjectTag, Notable, Adjustable, FlaggableObject {

    // <--[ObjectType]
    // @name LocationTag
    // @prefix l
    // @base ElementTag
    // @implements FlaggableObject, VectorObject
    // @ExampleTagBase player.location
    // @ExampleValues <player.location>,<npc.location>
    // @ExampleForReturns
    // - teleport <player> %VALUE%
    // @format
    // The identity format for locations is <x>,<y>,<z>,<pitch>,<yaw>,<world>
    // Note that you can leave off the world, and/or pitch and yaw, and/or the z value.
    // You cannot leave off both the z and the pitch+yaw at the same time.
    // For example, 'l@1,2.15,3,45,90,space' or 'l@7.5,99,3.2'
    //
    // @description
    // A LocationTag represents a point in the world.
    //
    // Note that 'l' prefix is a lowercase 'L', the first letter in 'location'.
    //
    // This object type is flaggable.
    // Flags on this object type will be stored in the chunk file inside the world folder.
    //
    // @Matchable
    // LocationTag matchers, sometimes identified as "<location>" or "<block>":
    // "location" plaintext: always matches.
    // "block_flagged:<flag>": a Flag Matchable for location flags at the given block location.
    // "location_in:<area>": runs AreaObject checks, as defined below.
    // If none of the above are used, and the location is at a real block, a MaterialTag matchable is used. Refer to <@link objecttype MaterialTag> matchable list.
    //
    // -->

    /**
     * The world name if a world reference is bad.
     */
    public String backupWorld;
    public int trackedWorldChange;
    public WeakReference<World> internalWorld;
    private BlockData prefetchedBlock;

    public String getWorldName() {
        if (backupWorld != null) {
            return backupWorld;
        }
        World w = internalWorld == null ? null : internalWorld.get();
        if (w == null) {
            return null;
        }
        String name = w.getName();
        if (com.denizenscript.denizencore.DenizenCore.isMainThread()) {
            // A location can be shared - sitting in a definition, a flag, or a noted area - so a thread that only meant to read it must not write to it.
            // Skipping the cache off-thread costs a getName() call and nothing else. Note that getWorld() is deliberately left alone;
            // it does much more than this, and tags that need it stay main-thread-only.
            backupWorld = name;
        }
        return name;
    }

    @Override
    public World getWorld() {
        World w = internalWorld == null ? null : internalWorld.get();
        if (w != null) {
            if (trackedWorldChange == WorldListChangeTracker.changes) {
                return w;
            }
            if (backupWorld == null) {
                backupWorld = w.getName();
            }
        }
        if (backupWorld == null) {
            return null;
        }
        trackedWorldChange = WorldListChangeTracker.changes;
        w = Bukkit.getWorld(backupWorld);
        internalWorld = new WeakReference<>(w);
        super.setWorld(w);
        return w;
    }

    @Override
    public LocationTag clone() {
        return (LocationTag) super.clone();
    }

    public void makeUnique(String id) {
        NoteManager.saveAs(this, id);
    }

    @Note("Locations")
    public String getSaveObject() {
        return getX() + "," + getY() + "," + getZ() + "," + getPitch() + "," + getYaw() + "," + getWorldName();
    }

    public static String getSaved(LocationTag location) {
        return NoteManager.getSavedId(location);
    }

    @Override
    public void forget() {
        NoteManager.remove(this);
    }

    @Fetchable("l")
    public static LocationTag valueOf(String string, TagContext context) {
        if (string == null) {
            return null;
        }
        if (string.startsWith("l@")) {
            string = string.substring(2);
        }
        if (!TagManager.isStaticParsing) {
            Notable noted = NoteManager.getSavedObject(string);
            if (noted instanceof LocationTag) {
                return (LocationTag) noted;
            }
        }
        List<String> split = CoreUtilities.split(string, ',');
        try {
            int size = split.size();
            if (size < 2 || size > 6) {
                if ((context == null || context.showErrors()) && !TagManager.isStaticParsing) {
                    Debug.log("Minor: valueOf LocationTag returning null, not formatted as a LocationTag: " + string);
                }
                return null;
            }
            // If 2 values, worldless 2D location format: x,y
            // If 3 values, worldless location format: x,y,z
            // If 4 values, standard dScript location format: x,y,z,world
            // If 5 values, worldless location with pitch/yaw: x,y,z,pitch,yaw
            // If 6 values, location with pitch/yaw: x,y,z,pitch,yaw,world
            double x = Double.parseDouble(split.get(0));
            double y = Double.parseDouble(split.get(1));
            double z = 0;
            float yaw = 0, pitch = 0;
            String world = null;
            if (size > 2) {
                z = Double.parseDouble(split.get(2));
            }
            if (size == 5 || size == 6) {
                pitch = Float.parseFloat(split.get(3));
                yaw = Float.parseFloat(split.get(4));
            }
            if (size == 4 || size == 6) {
                world = split.get(size - 1);
                if (world.startsWith("w@")) {
                    world = world.substring("w@".length());
                }
            }
            return new LocationTag(world, x, y, z, yaw, pitch);
        }
        catch (Exception e) {
            if (context == null || context.showErrors()) {
                Debug.log("Minor: valueOf LocationTag returning null: " + string + "(internal exception:" + e.getMessage() + ")");
            }
            return null;
        }
    }

    public static boolean matches(String string) {
        if (string == null || string.length() == 0) {
            return false;
        }
        if (string.startsWith("l@")) {
            return true;
        }
        return LocationTag.valueOf(string, CoreUtilities.noDebugContext) != null;
    }

    @Override
    public LocationTag duplicate() {
        return clone();
    }

    /**
     * Turns a Bukkit Location into a LocationTag, which has some helpful methods
     * for working with dScript.
     *
     * @param location the Bukkit Location to reference
     */
    public LocationTag(Location location) {
        // Copying a LocationTag takes its world fields as they are rather than resolving the world: the two lines below overwrite them anyway,
        // so asking for the world here only cost a lookup in the server's world list and a write back into the source object.
        // Avoiding it is what lets the many tags that return their result through this constructor ('above', 'center', 'points_between', ...)
        // be read by an async script. See <@link language Async Tag Safety>.
        this(location instanceof LocationTag ? null : location.getWorld(),
                location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
        if (location instanceof LocationTag loctag) {
            backupWorld = loctag.backupWorld;
            internalWorld = loctag.internalWorld;
            // The world reference is normally filled by the constructor above; carry the source's across so the copy isn't left without one.
            // A source that only knows its world by name leaves this null, and getWorld() resolves it later exactly as it would have.
            super.setWorld(loctag.internalWorld == null ? null : loctag.internalWorld.get());
        }
    }

    public LocationTag(Vector vector) {
        this((World) null, vector.getX(), vector.getY(), vector.getZ(), 0, 0);
    }

    public LocationTag(World world, Vector vector) {
        this(world, vector.getX(), vector.getY(), vector.getZ(), 0, 0);
    }

    public LocationTag(World world, double x, double y) {
        this(world, x, y, 0);
    }

    /**
     * Turns a world and coordinates into a Location, which has some helpful methods
     * for working with dScript.
     *
     * @param world the world in which the location resides
     * @param x     x-coordinate of the location
     * @param y     y-coordinate of the location
     * @param z     z-coordinate of the location
     */
    public LocationTag(World world, double x, double y, double z) {
        this(world, x, y, z, 0, 0);
    }

    /**
     * Builds a location that knows its world only by name, leaving the world itself to be resolved if and when something asks for it.
     * <p>
     * The name is all {@link #getWorldName()} ever needs, and {@link #getWorld()} resolves from it on demand and caches the result -
     * it reads {@code backupWorld}/{@code internalWorld} and ignores the field on the Bukkit {@link Location} entirely, so resolving
     * eagerly here was work thrown away in every case where nothing went on to ask for the world object.
     * <p>
     * That matters for async scripts: {@code Bukkit.getWorld(name)} is a get on CraftServer.worlds, a plain LinkedHashMap.
     * The area types build locations through this constructor in loops (a polygon's shell is hundreds of them), so an off-thread
     * read of that map used to happen once per location produced. Now it happens only if the world is actually wanted.
     * <p>
     * Note this is safe only because the Bukkit Location methods that read that field directly rather than through the virtual
     * getWorld() - equals, hashCode, toString - are all overridden here, and by world *name* at that.
     */
    public LocationTag(double x, double y, double z, String worldName) {
        super(null, x, y, z);
        backupWorld = worldName;
    }

    public LocationTag(World world, double x, double y, double z, float yaw, float pitch) {
        super(world, x, y, z, EntityHelper.normalizeYaw(yaw), pitch);
        if (world != null) {
            backupWorld = world.getName();
            internalWorld = new WeakReference<>(world);
        }
    }

    /** Same as {@link #LocationTag(double, double, double, String)}, with a yaw and pitch. This is the one LocationTag.valueOf builds through. */
    public LocationTag(String worldName, double x, double y, double z, float yaw, float pitch) {
        super(null, x, y, z, EntityHelper.normalizeYaw(yaw), pitch);
        backupWorld = worldName;
    }

    public boolean isChunkLoaded() {
        return getWorld() != null && getWorld().isChunkLoaded(getBlockX() >> 4, getBlockZ() >> 4);
    }

    public boolean isChunkLoadedSafe() {
        try {
            NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
            return isChunkLoaded();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    @Override
    public Block getBlock() {
        if (getWorld() == null) {
            Debug.echoError("LocationTag trying to read block, but cannot because no world is specified.");
            return null;
        }
        return super.getBlock();
    }

    public Block getBlockForTag(Attribute attribute) {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            if (getWorld() == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                return null;
            }
            if (!isChunkLoaded()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            return super.getBlock();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public BlockData getBlockDataForTag(Attribute attribute) {
        World world = getWorld();
        if (world == null) {
            attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
            return null;
        }
        BlockData data = NMSHandler.blockHelper.getBlockDataIfLoaded(world, getBlockX(), getBlockY(), getBlockZ());
        if (data == null) {
            attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
            return null;
        }
        return data;
    }

    public Material getBlockTypeForTag(Attribute attribute) {
        BlockData data = getBlockDataForTag(attribute);
        return data == null ? null : data.getMaterial();
    }

    public static BlockState getBlockStateSafe(Block block) {
        NMSHandler.chunkHelper.changeChunkServerThread(block.getWorld());
        try {
            return block.getState();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(block.getWorld());
        }
    }

    public BiomeNMS getBiome() {
        return NMSHandler.instance.getBiomeAt(super.getBlock());
    }

    public BiomeNMS getBiomeForTag(Attribute attribute) {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            if (getWorld() == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                return null;
            }
            if (!isChunkLoaded()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            return getBiome();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public Location getHighestBlockForTag(Attribute attribute) {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            if (getWorld() == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                return null;
            }
            if (!isChunkLoaded()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            return getWorld().getHighestBlockAt(this).getLocation();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public Collection<ItemStack> getDropsForTag(Attribute attribute, ItemStack item) {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            if (getWorld() == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                return null;
            }
            if (!isChunkLoaded()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            return item == null ? super.getBlock().getDrops() : super.getBlock().getDrops(item);
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public int getExpDropForTag(Attribute attribute, ItemStack item) {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            if (getWorld() == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                return 0;
            }
            if (!isChunkLoaded()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return 0;
            }
            return NMSHandler.blockHelper.getExpDrop(super.getBlock(), item);
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public BlockState getBlockState() {
        Block block = getBlock();
        return block == null ? null : block.getState();
    }

    public BlockState getBlockStateForTag(Attribute attribute) {
        Block block = getBlockForTag(attribute);
        if (block == null) {
            return null;
        }
        return getBlockStateSafe(block);
    }

    public static boolean isSameBlock(Location a, Location b) {
        return a != null && b != null && a.getWorld() == b.getWorld() && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY() && a.getBlockZ() == b.getBlockZ();
    }

    public LocationTag getBlockLocation() {
        return new LocationTag(getWorld(), getBlockX(), getBlockY(), getBlockZ());
    }

    @Override
    public AbstractFlagTracker getFlagTracker() {
        if (getWorld() == null) {
            return null;
        }
        return new DataPersistenceFlagTracker(getChunk(), "flag_tracker_" + getBlockX() + "_" + getBlockY() + "_" + getBlockZ() + "_");
    }

    @Override
    public AbstractFlagTracker getFlagTrackerForTag() {
        if (!isChunkLoadedSafe()) {
            return null;
        }
        return getFlagTracker();
    }

    @Override
    public void reapplyTracker(AbstractFlagTracker tracker) {
        // Nothing to do.
    }

    @Override
    public String getReasonNotFlaggable() {
        if (getWorld() == null) {
            return "missing world";
        }
        if (!isChunkLoadedSafe()) {
            return "chunk is not loaded";
        }
        return "unknown reason";
    }

    @Override
    public void setPitch(float pitch) {
        super.setPitch(pitch);
    }

    // TODO: Why does this and the above exist?
    @Override
    public void setYaw(float yaw) {
        super.setYaw(yaw);
    }

    @Override
    public LocationTag add(double x, double y, double z) {
        super.add(x, y, z);
        return this;
    }

    @Override
    public LocationTag add(Vector input) {
        super.add(input);
        return this;
    }

    @Override
    public LocationTag add(Location input) {
        super.add(input.getX(), input.getY(), input.getZ());
        return this;
    }

    @Override
    public LocationTag multiply(double input) {
        super.multiply(input);
        return this;
    }

    @Override
    public void setWorld(World world) {
        super.setWorld(world);
        internalWorld = world == null ? null : new WeakReference<>(world);
        backupWorld = world == null ? null : world.getName();
    }

    public double distanceSquaredNoWorld(Location loc2) {
        return NumberConversions.square(getX() - loc2.getX()) + NumberConversions.square(getY() - loc2.getY()) + NumberConversions.square(getZ() - loc2.getZ());
    }

    public Inventory getBukkitInventory() {
        BlockState state = getBlockState();
        if (state instanceof InventoryHolder) {
            return((InventoryHolder) state).getInventory();
        }
        return null;
    }

    public InventoryTag getInventory() {
        Inventory inv = getBukkitInventory();
        if (inv != null) {
            return InventoryTag.mirrorBukkitInventory(inv);
        }
        Material type = getBlock().getType();
        if (type == Material.ANVIL || type == Material.CHIPPED_ANVIL || type == Material.DAMAGED_ANVIL) {
            return new InventoryTag(Bukkit.createInventory(null, InventoryType.ANVIL), "location", this.clone());
        }
        return null;
    }

    public BlockFace getSkullBlockFace(int rotation) {
        switch (rotation) {
            case 0:
                return BlockFace.NORTH;
            case 1:
                return BlockFace.NORTH_NORTH_EAST;
            case 2:
                return BlockFace.NORTH_EAST;
            case 3:
                return BlockFace.EAST_NORTH_EAST;
            case 4:
                return BlockFace.EAST;
            case 5:
                return BlockFace.EAST_SOUTH_EAST;
            case 6:
                return BlockFace.SOUTH_EAST;
            case 7:
                return BlockFace.SOUTH_SOUTH_EAST;
            case 8:
                return BlockFace.SOUTH;
            case 9:
                return BlockFace.SOUTH_SOUTH_WEST;
            case 10:
                return BlockFace.SOUTH_WEST;
            case 11:
                return BlockFace.WEST_SOUTH_WEST;
            case 12:
                return BlockFace.WEST;
            case 13:
                return BlockFace.WEST_NORTH_WEST;
            case 14:
                return BlockFace.NORTH_WEST;
            case 15:
                return BlockFace.NORTH_NORTH_WEST;
            default:
                return null;
        }
    }

    public byte getSkullRotation(BlockFace face) {
        switch (face) {
            case NORTH:
                return 0;
            case NORTH_NORTH_EAST:
                return 1;
            case NORTH_EAST:
                return 2;
            case EAST_NORTH_EAST:
                return 3;
            case EAST:
                return 4;
            case EAST_SOUTH_EAST:
                return 5;
            case SOUTH_EAST:
                return 6;
            case SOUTH_SOUTH_EAST:
                return 7;
            case SOUTH:
                return 8;
            case SOUTH_SOUTH_WEST:
                return 9;
            case SOUTH_WEST:
                return 10;
            case WEST_SOUTH_WEST:
                return 11;
            case WEST:
                return 12;
            case WEST_NORTH_WEST:
                return 13;
            case NORTH_WEST:
                return 14;
            case NORTH_NORTH_WEST:
                return 15;
        }
        return -1;
    }

    public static double[] getRotatedAroundX(double angle, double y, double z) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double newY = (y * cos) - (z * sin);
        double newZ = (y * sin) + (z * cos);
        return new double[] { newY, newZ };
    }

    public static double[] getRotatedAroundY(double angle, double x, double z) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double newX = (x * cos) + (z * sin);
        double newZ = (x * -sin) + (z * cos);
        return new double[] { newX, newZ };
    }

    public static double[] getRotatedAroundZ(double angle, double x, double y) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double newX = (x * cos) - (y * sin);
        double newY = (x * sin) + (y * cos);
        return new double[] { newX, newY };
    }

    public static double[] parsePointsAroundArgs(Attribute attribute) {
        MapTag inputMap = attribute.inputParameterMap();
        ElementTag radiusElement = inputMap.getRequiredObjectAs("radius", ElementTag.class, attribute);
        ElementTag amountElement = inputMap.getRequiredObjectAs("points", ElementTag.class, attribute);
        if (radiusElement == null || amountElement == null) {
            return null;
        }
        double radius = radiusElement.asDouble();
        int amount = amountElement.asInt();
        if (amount < 1) {
            attribute.echoError("Invalid amount of points! There must be at least 1 point.");
            return null;
        }
        return new double[] { radius, amount };
    }

    public static class FloodFiller {

        public Set<LocationTag> result;

        public int iterationLimit;

        public AreaContainmentObject areaLimit;

        public Material requiredMaterial;

        public String matcher;

        public TagContext context;

        public void run(LocationTag start, AreaContainmentObject area, TagContext context) {
            iterationLimit = Settings.blockTagsMaxBlocks();
            areaLimit = area;
            result = new LinkedHashSet<>();
            this.context = context;
            flood(start.getBlockLocation());
        }

        public void flood(LocationTag loc) {
            if (iterationLimit-- <= 0 || result.contains(loc) || !areaLimit.doesContainLocation(loc)) {
                return;
            }
            if (!loc.isChunkLoaded()) {
                return;
            }
            if (matcher == null ? loc.getBlock().getType() != requiredMaterial : !loc.tryAdvancedMatcher(matcher, context)) {
                return;
            }
            result.add(loc);
            flood(loc.clone().add(-1, 0, 0));
            flood(loc.clone().add(1, 0, 0));
            flood(loc.clone().add(0, 0, -1));
            flood(loc.clone().add(0, 0, 1));
            flood(loc.clone().add(0, -1, 0));
            flood(loc.clone().add(0, 1, 0));
        }
    }

    public int compare(Location loc1, Location loc2) {
        if (loc1 == null || loc2 == null || loc1.equals(loc2)) {
            return 0;
        }
        else {
            return Double.compare(distanceSquared(loc1), distanceSquared(loc2));
        }
    }

    @Override
    public int hashCode() {
        return (int) (Math.floor(getX()) + Math.floor(getY()) + Math.floor(getZ()));
    }

    @Override
    public boolean equals(Object o) {
        if (o == null) {
            return false;
        }
        if (!(o instanceof LocationTag)) {
            return false;
        }
        LocationTag other = (LocationTag) o;
        if ((other.getWorldName() == null && getWorldName() != null)
                || (getWorldName() == null && other.getWorldName() != null)
                || (getWorldName() != null && other.getWorldName() != null
                && !CoreUtilities.equalsIgnoreCase(getWorldName(), other.getWorldName()))) {
            return false;
        }
        return getX() == other.getX()
                && getY() == other.getY()
                && getZ() == other.getZ()
                && getYaw() == other.getYaw()
                && getPitch() == other.getPitch();
    }

    String prefix = "Location";

    @Override
    public String getPrefix() {
        return prefix;
    }

    @Override
    public LocationTag setPrefix(String prefix) {
        this.prefix = prefix;
        return this;
    }

    @Override
    public String debuggable() {
        String saved = getSaved(this);
        if (saved != null) {
            return "<Y>" + saved + "<GR> (" + identifyRaw().replace(",", "<G>,<GR> ") + "<GR>)";
        }
        else {
            return "<Y>" + identifyRaw().replace(",", "<G>,<Y> ");
        }
    }

    @Override
    public boolean isUnique() {
        return getSaved(this) != null;
    }

    @Override
    public String identify() {
        String saved = getSaved(this);
        if (saved != null) {
            return "l@" + saved;
        }
        return identifyRaw();
    }

    @Override
    public String identifySimple() {
        String saved = getSaved(this);
        if (saved != null) {
            return saved;
        }
        else if (getWorldName() == null) {
            return "l@" + getBlockX() + "," + getBlockY() + "," + getBlockZ();
        }
        else {
            return "l@" + getBlockX() + "," + getBlockY() + "," + getBlockZ() + "," + getWorldName();
        }
    }

    public String identifyRaw() {
        if (getYaw() != 0.0 || getPitch() != 0.0) {
            return "l@" + CoreUtilities.doubleToString(getX()) + "," + CoreUtilities.doubleToString(getY())
                    + "," + CoreUtilities.doubleToString(getZ()) + "," + CoreUtilities.floatToCleanString(getPitch())
                    + "," + CoreUtilities.floatToCleanString(getYaw())
                    + (getWorldName() != null ? "," + getWorldName() : "");
        }
        else {
            return "l@" + CoreUtilities.doubleToString(getX()) + "," + CoreUtilities.doubleToString(getY())
                    + "," + CoreUtilities.doubleToString(getZ())
                    + (getWorldName() != null ? "," + getWorldName() : "");
        }
    }

    @Override
    public String toString() {
        return identify();
    }

    @Override
    public Object getJavaObject() {
        return clone();
    }

    public static void register() {

        VectorObject.register(LocationTag.class, tagProcessor);
        AbstractFlagTracker.registerFlagHandlers(tagProcessor);

        // <--[tag]
        // @attribute <LocationTag.block_facing>
        // @returns LocationTag
        // @mechanism LocationTag.block_facing
        // @group world
        // @description
        // Returns the relative location vector of where this block is facing.
        // Only works for block types that have directionality (such as signs, chests, stairs, etc.).
        // This can return for example "1,0,0" to mean the block is facing towards the positive X axis.
        // You can use <some_block_location.add[<some_block_location.block_facing>]> to get the block directly in front of this block (based on its facing direction).
        //
        // @example
        // # Narrates the facing direction vector of the directional block the player is looking at.
        // - narrate "Facing vector: <player.cursor_on.block_facing>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "block_facing", (attribute, object) -> {
            BlockData block = object.getBlockDataForTag(attribute);
            if (block == null) {
                return null;
            }
            MaterialTag material = new MaterialTag(block);
            if (!MaterialDirectional.describes(material)) {
                return null;
            }
            Vector vec = MaterialDirectional.getFrom(material).getDirectionVector();
            if (vec == null) {
                return null;
            }
            return new LocationTag(object.getWorld(), vec);
        });

        // <--[tag]
        // @attribute <LocationTag.with_facing_direction>
        // @returns LocationTag
        // @group world
        // @description
        // Returns the location with its direction set to the block's facing direction.
        // Only works for block types that have directionality (such as signs, chests, stairs, etc.).
        // You can use <some_block_location.with_facing_direction.forward[1]> to get the block directly in front of this block (based on its facing direction).
        //
        // @example
        // # Teleports the player 1 block in front of the directional block they are looking at, facing the same direction.
        // - teleport <player> <player.cursor_on.center.with_facing_direction.forward[1]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "with_facing_direction", (attribute, object) -> {
            BlockData block = object.getBlockDataForTag(attribute);
            if (block == null) {
                return null;
            }
            MaterialTag material = new MaterialTag(block);
            if (!MaterialDirectional.describes(material)) {
                return null;
            }
            Vector facing = MaterialDirectional.getFrom(material).getDirectionVector();
            if (facing == null) {
                return null;
            }
            LocationTag result = object.clone();
            result.setDirection(facing);
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.above[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location above this location. Optionally specify a number of blocks to go up.
        // This just moves straight along the Y axis, equivalent to <@link tag VectorObject.add> with input 0,1,0 (or the input value instead of '1').
        //
        // @example
        // # Teleports the player 5 blocks straight above their current location.
        // - teleport <player> <player.location.above[5]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "above", (attribute, object) -> {
            return new LocationTag(object.clone().add(0, attribute.hasParam() ? attribute.getDoubleParam() : 1, 0));
        });

        // <--[tag]
        // @attribute <LocationTag.below[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location below this location. Optionally specify a number of blocks to go down.
        // This just moves straight along the Y axis, equivalent to <@link tag VectorObject.sub> with input 0,1,0 (or the input value instead of '1').
        //
        // @example
        // # Narrates the material of the block directly beneath the player's feet.
        // - narrate "You are standing on <player.location.below.material.name>."
        // -->
        tagProcessor.registerTag(LocationTag.class, "below", (attribute, object) -> {
            return new LocationTag(object.clone().subtract(0, attribute.hasParam() ? attribute.getDoubleParam() : 1, 0));
        });

        // <--[tag]
        // @attribute <LocationTag.forward_flat[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location in front of this location based on yaw but not pitch. Optionally specify a number of blocks to go forward.
        //
        // @example
        // # Teleports the player 5 blocks forward horizontally, ignoring their pitch.
        // - teleport <player> <player.location.forward_flat[5]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "forward_flat", (attribute, object) -> {
            Location loc = object.clone();
            loc.setPitch(0);
            Vector vector = loc.getDirection().multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().add(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.backward_flat[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location behind this location based on yaw but not pitch. Optionally specify a number of blocks to go backward.
        // This is equivalent to <@link tag LocationTag.forward_flat> in the opposite direction.
        //
        // @example
        // # Teleports the player 3 blocks backward horizontally, ignoring their pitch.
        // - teleport <player> <player.location.backward_flat[3]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "backward_flat", (attribute, object) -> {
            Location loc = object.clone();
            loc.setPitch(0);
            Vector vector = loc.getDirection().multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().subtract(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.forward[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location in front of this location based on pitch and yaw. Optionally specify a number of blocks to go forward.
        //
        // @example
        // # Plays a flame particle 2 blocks directly in front of the player's eyes.
        // - playeffect effect:flame at:<player.eye_location.forward[2]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "forward", (attribute, object) -> {
            Vector vector = object.getDirection().multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().add(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.backward[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location behind this location based on pitch and yaw. Optionally specify a number of blocks to go backward.
        // This is equivalent to <@link tag LocationTag.forward> in the opposite direction.
        //
        // @example
        // # Teleports the player 2 blocks backward along the direction they are facing.
        // - teleport <player> <player.location.backward[2]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "backward", (attribute, object) -> {
            Vector vector = object.getDirection().multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().subtract(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.left[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location to the left of this location based on pitch and yaw. Optionally specify a number of blocks to go left.
        // This is equivalent to <@link tag LocationTag.forward> with a +90 degree rotation to the yaw and the pitch set to 0.
        //
        // @example
        // # Plays a flame effect 2 blocks to the left of the player.
        // - playeffect effect:flame at:<player.location.left[2]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "left", (attribute, object) -> {
            Location loc = object.clone();
            loc.setPitch(0);
            Vector vector = loc.getDirection().rotateAroundY(Math.PI / 2).multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().add(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.right[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location to the right of this location based on pitch and yaw. Optionally specify a number of blocks to go right.
        // This is equivalent to <@link tag LocationTag.forward> with a -90 degree rotation to the yaw and the pitch set to 0.
        //
        // @example
        // # Plays a flame effect 2 blocks to the right of the player.
        // - playeffect effect:flame at:<player.location.right[2]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "right", (attribute, object) -> {
            Location loc = object.clone();
            loc.setPitch(0);
            Vector vector = loc.getDirection().rotateAroundY(Math.PI / 2).multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().subtract(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.up[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location above this location based on pitch and yaw. Optionally specify a number of blocks to go up.
        // This is equivalent to <@link tag LocationTag.forward> with a +90 degree rotation to the pitch.
        // To just get the location above this location, use <@link tag LocationTag.above> instead.
        //
        // @example
        // # Plays a flame particle 1.5 blocks above the player's line of sight relative to their pitch and yaw.
        // - playeffect effect:flame at:<player.eye_location.up[1.5]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "up", (attribute, object) -> {
            Location loc = object.clone();
            loc.setPitch(loc.getPitch() - 90);
            Vector vector = loc.getDirection().multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().add(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.down[(<#.#>)]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location below this location based on pitch and yaw. Optionally specify a number of blocks to go down.
        // This is equivalent to <@link tag LocationTag.forward> with a -90 degree rotation to the pitch.
        // To just get the location above this location, use <@link tag LocationTag.below> instead.
        //
        // @example
        // # Plays a flame particle 1 block below the player's line of sight relative to their pitch and yaw.
        // - playeffect effect:flame at:<player.eye_location.down[1]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "down", (attribute, object) -> {
            Location loc = object.clone();
            loc.setPitch(loc.getPitch() - 90);
            Vector vector = loc.getDirection().multiply(attribute.hasParam() ? attribute.getDoubleParam() : 1);
            return new LocationTag(object.clone().subtract(vector));
        });

        // <--[tag]
        // @attribute <LocationTag.relative[<location>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location relative to this location. Input is a vector location of the form left,up,forward.
        // For example, input -1,1,1 will return a location 1 block to the right, 1 block up, and 1 block forward.
        // To just get the location relative to this without rotation math, use <@link tag VectorObject.add> instead.
        //
        // @example
        // # Plays a flame particle 1 block right, 0.5 blocks up, and 2 blocks forward from the player's eyes.
        // - playeffect effect:flame at:<player.eye_location.relative[-1,0.5,2]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "relative", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag offsetLoc = attribute.paramAsType(LocationTag.class);
            if (offsetLoc == null) {
                return null;
            }

            Location loc = object.clone();
            Vector offset = loc.getDirection().multiply(offsetLoc.getZ());
            loc.setPitch(loc.getPitch() - 90);
            offset = offset.add(loc.getDirection().multiply(offsetLoc.getY()));
            loc.setPitch(0);
            offset = offset.add(loc.getDirection().rotateAroundY(Math.PI / 2).multiply(offsetLoc.getX()));

            return new LocationTag(object.clone().add(offset));
        });

        // <--[tag]
        // @attribute <LocationTag.block>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location of the block this location is on,
        // i.e. returns a location without decimals or direction.
        // Note that you almost never actually need this tag. This does not "get the block", this just rounds coordinates down.
        // If you have this in a script, it is more likely to be a mistake than actually needed.
        // Consider using <@link tag LocationTag.round_down> instead.
        //
        // @example
        // # Narrates the integer block coordinates of the player's current location without decimals or direction.
        // - narrate "Current block location: <player.location.block.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "block", (attribute, object) -> {
            return new LocationTag(object.getBlockX(), object.getBlockY(), object.getBlockZ(), object.getWorldName());
        });

        // <--[tag]
        // @attribute <LocationTag.center>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location at the center of the block this location is on.
        //
        // @example
        // # Teleports the player to the center of the block they are currently standing on.
        // - teleport <player> <player.location.center>
        // -->
        tagProcessor.registerTag(LocationTag.class, "center", (attribute, object) -> {
            // By world name rather than by world object: getWorld() resolves through Bukkit and writes the result back into the source
            // location, which a shared location can't afford off-thread. The result carries the same world either way.
            return new LocationTag(object.getBlockX() + 0.5, object.getBlockY() + 0.5, object.getBlockZ() + 0.5, object.getWorldName());
        });

        // <--[tag]
        // @attribute <LocationTag.simplex_3d>
        // @returns ElementTag(Decimal)
        // @group math
        // @description
        // Returns the 3D simplex noise value (from -1 to 1) for this location's X/Y/Z.
        // See also <@link tag util.random_simplex>
        //
        // @example
        // # Narrates the 3D simplex noise value at the player's current coordinates.
        // - narrate "3D simplex noise here: <player.location.simplex_3d.round_to[3]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "simplex_3d", (attribute, object) -> {
            return new ElementTag(SimplexNoise.noise(object.getX(), object.getY(), object.getZ()));
        });

        // <--[tag]
        // @attribute <LocationTag.random_offset[<limit>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a copy of this location, with the X/Y/Z offset by a random decimal value up to a given limit.
        // The limit can either be an X,Y,Z location vector like [3,1,3] or a single value like [3] (which is equivalent to [3,3,3]).
        // For example, for a location at 0,100,0, ".random_offset[1,2,3]" can return any decimal location within the cuboid from -1,98,-3 to 1,102,3.
        //
        // @example
        // # Teleports the player to a random offset within 5 blocks horizontally and 1 block vertically.
        // - teleport <player> <player.location.random_offset[5,1,5]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "random_offset", (attribute, object) -> {
            if (!attribute.hasParam()) {
                attribute.echoError("LocationTag.random_offset[...] must have an input.");
                return null;
            }
            Vector offsetLimit;
            if (ArgumentHelper.matchesDouble(attribute.getParam())) {
                double val = attribute.getDoubleParam();
                offsetLimit = new Vector(val, val, val);
            }
            else {
                LocationTag val = attribute.paramAsType(LocationTag.class);
                if (val == null) {
                    return null;
                }
                offsetLimit = val.toVector();
            }
            offsetLimit.setX(offsetLimit.getX() * (CoreUtilities.getRandom().nextDouble() * 2 - 1));
            offsetLimit.setY(offsetLimit.getY() * (CoreUtilities.getRandom().nextDouble() * 2 - 1));
            offsetLimit.setZ(offsetLimit.getZ() * (CoreUtilities.getRandom().nextDouble() * 2 - 1));
            LocationTag output = object.clone();
            output.add(offsetLimit);
            return output;
        });

        // <--[tag]
        // @attribute <LocationTag.highest>
        // @returns LocationTag
        // @group world
        // @description
        // Returns the location of the highest solid block at the location.
        //
        // @example
        // # Teleports the player on top of the highest solid block at their current X and Z position.
        // - teleport <player> <player.location.highest.above[1]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "highest", (attribute, object) -> {
            Location result = object.getHighestBlockForTag(attribute);
            return result == null ? null : new LocationTag(result);
        });

        // <--[tag]
        // @attribute <LocationTag.has_inventory>
        // @returns ElementTag(Boolean)
        // @group world
        // @description
        // Returns whether the block at the location has an inventory.
        //
        // @example
        // # Checks whether the block the player is looking at is a container with an inventory.
        // - if <player.cursor_on.has_inventory>:
        //     - narrate "That block has an inventory."
        // -->
        tagProcessor.registerTag(ElementTag.class, "has_inventory", (attribute, object) -> {
            return new ElementTag(object.getBlockStateForTag(attribute) instanceof InventoryHolder);
        });

        // <--[tag]
        // @attribute <LocationTag.inventory>
        // @returns InventoryTag
        // @group world
        // @description
        // Returns the InventoryTag of the block at the location. If the
        // block is not a container, returns null.
        //
        // @example
        // # Narrates how many item stacks are stored in the container block the player is looking at.
        // - if <player.cursor_on.has_inventory>:
        //     - narrate "Container holds <player.cursor_on.inventory.list_contents.size> item stacks."
        // -->
        tagProcessor.registerTag(InventoryTag.class, "inventory", (attribute, object) -> {
            if (!object.isChunkLoadedSafe()) {
                return null;
            }
            return ElementTag.handleNull(object.identify() + ".inventory", object.getInventory(), "InventoryTag", attribute.hasAlternative());
        });

        // <--[tag]
        // @attribute <LocationTag.material>
        // @returns MaterialTag
        // @group world
        // @description
        // Returns the material of the block at the location.
        //
        // @example
        // # Narrates the material name of the block the player is looking at.
        // - narrate "You are looking at <player.cursor_on.material.name>."
        // -->
        tagProcessor.registerTag(MaterialTag.class, "material", (attribute, object) -> {
            BlockData block = object.getBlockDataForTag(attribute);
            if (block == null) {
                return null;
            }
            return new MaterialTag(block);
        });

        // <--[tag]
        // @attribute <LocationTag.is_passable>
        // @returns ElementTag(Boolean)
        // @group world
        // @description
        // Returns whether the block at this location is non-solid and can be walked through.
        // Note that for example an open door is still solid, and thus will return false.
        //
        // @example
        // # Checks whether the block at the player's eye location is passable.
        // - if <player.eye_location.is_passable>:
        //     - narrate "The block at your head can be walked through."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_passable", (attribute, object) -> {
            Block block = object.getBlockForTag(attribute);
            if (block == null) {
                return null;
            }
            return new ElementTag(block.isPassable());
        });

        // <--[tag]
        // @attribute <LocationTag.collision_boxes>
        // @returns ListTag
        // @group world
        // @description
        // Returns the collision boxes of the block at the location as a flat list of corners: each box is two entries, its low corner then its high corner.
        // So a block with one box gives "<low>|<high>", the same as <@link tag EntityTag.bounding_box>, and a block with two gives "<low1>|<high1>|<low2>|<high2>".
        // The boxes are in world coordinates. Most blocks have one box, some have several (like stairs),
        // and blocks that can be walked through (like air, flowers, or an open fence gate) have none.
        // Blocks whose collision depends on what touches them (like scaffolding or powder snow) return the shape they have on their own.
        //
        // @example
        // # Narrates how many collision boxes the block the player is looking at has.
        // - narrate "Collision box count: <player.cursor_on.collision_boxes.size.div[2]>"
        // -->
        tagProcessor.registerTag(ListTag.class, "collision_boxes", (attribute, object) -> {
            World world = object.getWorld();
            if (world == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                return null;
            }
            List<BoundingBox> boxes = NMSHandler.blockHelper.getCollisionBoxesIfLoaded(world, object.getBlockX(), object.getBlockY(), object.getBlockZ());
            if (boxes == null) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            String worldName = object.getWorldName();
            ListTag result = new ListTag();
            for (BoundingBox box : boxes) {
                result.addObject(new LocationTag(box.getMinX(), box.getMinY(), box.getMinZ(), worldName));
                result.addObject(new LocationTag(box.getMaxX(), box.getMaxY(), box.getMaxZ(), worldName));
            }
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.patterns>
        // @returns ListTag
        // @mechanism LocationTag.patterns
        // @group world
        // @description
        // Lists the patterns of the banner at this location in the form "COLOR/PATTERN|COLOR/PATTERN" etc.
        // For the list of possible colors, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/DyeColor.html>.
        // For the list of possible patterns, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/block/banner/PatternType.html>.
        //
        // @example
        // # Narrates the banner patterns on the banner block the player is looking at.
        // - narrate "Banner patterns: <player.cursor_on.patterns>"
        // -->
        tagProcessor.registerTag(ListTag.class, "patterns", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Banner banner)) {
                return null;
            }
            ListTag list = new ListTag();
            for (org.bukkit.block.banner.Pattern pattern : banner.getPatterns()) {
                list.add(pattern.getColor().name() + "/" + pattern.getPattern().name());
            }
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.head_rotation>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.head_rotation
        // @group world
        // @description
        // Gets the rotation of the head at this location. Can be 1-16.
        //
        // @example
        // # Narrates the 1-16 rotation value of the skull block the player is looking at.
        // - narrate "Head rotation: <player.cursor_on.head_rotation>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "head_rotation", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Skull skull)) {
                return null;
            }
            return new ElementTag(object.getSkullRotation(skull.getRotation()) + 1);
        });

        // <--[tag]
        // @attribute <LocationTag.switched>
        // @returns ElementTag(Boolean)
        // @group world
        // @description
        // Returns whether the block at the location is considered to be switched on.
        // (For buttons, levers, etc.)
        // To change this, see <@link command Switch>
        //
        // @example
        // # Checks whether the lever or button the player is looking at is switched on.
        // - if <player.cursor_on.switched>:
        //     - narrate "That switch is currently ON."
        // -->
        tagProcessor.registerTag(ElementTag.class, "switched", (attribute, object) -> {
            return new ElementTag(SwitchCommand.switchState(object.getBlockForTag(attribute)));
        });

        // <--[tag]
        // @attribute <LocationTag.sign_contents>
        // @returns ListTag
        // @mechanism LocationTag.sign_contents
        // @group world
        // @description
        // Returns a list of lines on a sign.
        //
        // @example
        // # Narrates all lines of text on the sign the player is looking at.
        // - narrate "Sign text: <player.cursor_on.sign_contents.separated_by[ | ]>"
        // -->
        tagProcessor.registerTag(ListTag.class, "sign_contents", (attribute, object) -> {
            if (object.getBlockStateForTag(attribute) instanceof Sign sign) {
                return new ListTag(PaperAPITools.instance.getSignLines(sign), true);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_type>
        // @returns EntityTag
        // @mechanism LocationTag.spawner_type
        // @group world
        // @description
        // Returns the type of entity spawned by a mob spawner, if any.
        //
        // @example
        // # Narrates the mob type spawned by the monster spawner the player is looking at.
        // - narrate "Spawner mob: <player.cursor_on.spawner_type.type>"
        // -->
        tagProcessor.registerTag(EntityTag.class, "spawner_type", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            EntityType spawnedType = spawner.getSpawnedType();
            return spawnedType != null ? new EntityTag(spawnedType) : null;
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_display_entity>
        // @returns EntityTag
        // @group world
        // @description
        // Returns the full "display entity" for the spawner. This can contain more data than just a type.
        //
        // @example
        // # Narrates the full described display entity of the monster spawner the player is looking at.
        // - narrate "Spawner display entity: <player.cursor_on.spawner_display_entity>"
        // -->
        tagProcessor.registerTag(EntityTag.class, "spawner_display_entity", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner)) {
                return null;
            }
            EntityTag fakeEnt = NMSHandler.entityHelper.getMobSpawnerDisplayEntity(((CreatureSpawner) object.getBlockStateForTag(attribute)));
            fakeEnt.isFake = true;
            return fakeEnt.describe(attribute.context);
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_spawn_delay>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_delay_data
        // @group world
        // @description
        // Returns the current spawn delay for the spawner.
        // This changes over time between <@link tag LocationTag.spawner_minimum_spawn_delay> and <@link tag LocationTag.spawner_maximum_spawn_delay>.
        //
        // @example
        // # Narrates the current remaining spawn delay in ticks of the spawner the player is looking at.
        // - narrate "Current spawn delay: <player.cursor_on.spawner_spawn_delay> ticks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_spawn_delay", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getDelay());
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_minimum_spawn_delay>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_delay_data
        // @group world
        // @description
        // Returns the minimum spawn delay for the mob spawner.
        //
        // @example
        // # Narrates the minimum spawn delay in ticks of the spawner the player is looking at.
        // - narrate "Minimum spawn delay: <player.cursor_on.spawner_minimum_spawn_delay> ticks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_minimum_spawn_delay", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getMinSpawnDelay());
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_maximum_spawn_delay>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_delay_data
        // @group world
        // @description
        // Returns the maximum spawn delay for the mob spawner.
        //
        // @example
        // # Narrates the maximum spawn delay in ticks of the spawner the player is looking at.
        // - narrate "Maximum spawn delay: <player.cursor_on.spawner_maximum_spawn_delay> ticks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_maximum_spawn_delay", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getMaxSpawnDelay());
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_player_range>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_player_range
        // @group world
        // @description
        // Returns the maximum player range for the spawner (ie how close a player must be for this spawner to be active).
        //
        // @example
        // # Narrates how close a player must be to activate the spawner the player is looking at.
        // - narrate "Required player range: <player.cursor_on.spawner_player_range> blocks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_player_range", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getRequiredPlayerRange());
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_range>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_range
        // @group world
        // @description
        // Returns the spawn range for the spawner (the radius mobs will spawn in).
        //
        // @example
        // # Narrates the spawn radius of the spawner the player is looking at.
        // - narrate "Spawner range: <player.cursor_on.spawner_range> blocks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_range", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getSpawnRange());
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_max_nearby_entities>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_max_nearby_entities
        // @group world
        // @description
        // 	Returns the maximum nearby entities for the spawner (the radius mobs will spawn in).
        //
        // @example
        // # Narrates the maximum nearby entity cap of the spawner the player is looking at.
        // - narrate "Max nearby entities: <player.cursor_on.spawner_max_nearby_entities>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_max_nearby_entities", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getMaxNearbyEntities());
        });

        // <--[tag]
        // @attribute <LocationTag.spawner_count>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.spawner_count
        // @group world
        // @description
        // Returns the spawn count for the spawner.
        //
        // @example
        // # Narrates how many entities the spawner the player is looking at spawns per cycle.
        // - narrate "Entities per spawn: <player.cursor_on.spawner_count>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "spawner_count", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CreatureSpawner spawner)) {
                return null;
            }
            return new ElementTag(spawner.getSpawnCount());
        });

        // <--[tag]
        // @attribute <LocationTag.lock>
        // @returns ElementTag
        // @mechanism LocationTag.lock
        // @group world
        // @description
        // Returns the password to a locked container.
        //
        // @example
        // # Narrates the lock password of the locked container the player is looking at.
        // - if <player.cursor_on.is_locked>:
        //     - narrate "Container lock password: <player.cursor_on.lock>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "lock", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Lockable lock)) {
                return null;
            }
            return new ElementTag(lock.isLocked() ? lock.getLock() : null);
        });

        // <--[tag]
        // @attribute <LocationTag.is_locked>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.lock
        // @group world
        // @description
        // Returns whether the container is locked.
        //
        // @example
        // # Checks whether the lockable container the player is looking at is locked.
        // - if <player.cursor_on.is_locked>:
        //     - narrate "This container is locked."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_locked", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Lockable lock)) {
                return null;
            }
            return new ElementTag(lock.isLocked());
        });

        // <--[tag]
        // @attribute <LocationTag.is_lockable>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.lock
        // @group world
        // @description
        // Returns whether the container is lockable.
        //
        // @example
        // # Checks whether the block the player is looking at is a lockable container.
        // - if <player.cursor_on.is_lockable>:
        //     - narrate "This container can be locked."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_lockable", (attribute, object) -> {
            return new ElementTag(object.getBlockStateForTag(attribute) instanceof Lockable);
        });

        // <--[tag]
        // @attribute <LocationTag.drops[(<item>)]>
        // @returns ListTag(ItemTag)
        // @group world
        // @description
        // Returns what items the block at the location would drop if broken naturally.
        // Optionally specifier a breaker item.
        // Not guaranteed to contain exactly correct or contain all possible drops (for things like plants that drop only when grown, ores that drop random amounts, etc).
        //
        // @example
        // # Narrates the items the block the player is looking at would drop if broken with their held item.
        // - narrate "Drops: <player.cursor_on.drops[<player.item_in_hand>]>"
        // -->
        tagProcessor.registerTag(ListTag.class, "drops", (attribute, object) -> {
            ItemStack inputItem = null;
            if (attribute.hasParam()) {
                ItemTag paramItem = attribute.paramAsType(ItemTag.class);
                if (paramItem == null) {
                    return null;
                }
                inputItem = paramItem.getItemStack();
            }
            Collection<ItemStack> drops = object.getDropsForTag(attribute, inputItem);
            if (drops == null) {
                return null;
            }
            ListTag list = new ListTag();
            for (ItemStack it : drops) {
                list.addObject(new ItemTag(it));
            }
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.xp_drop[(<item>)]>
        // @returns ElementTag(Number)
        // @group world
        // @description
        // Returns how much experience, if any, the block at the location would drop if broken naturally.
        // Returns 0 if a block wouldn't drop xp.
        // Optionally specifier a breaker item.
        // Not guaranteed to contain exactly the amount that actual drops if then broken later, as the value is usually randomized.
        //
        // @example
        // # Narrates how much XP the block the player is looking at would drop if broken with their held item.
        // - narrate "Estimated XP drop: <player.cursor_on.xp_drop[<player.item_in_hand>]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "xp_drop", (attribute, object) -> {
            ItemStack inputItem = new ItemStack(Material.AIR);
            if (attribute.hasParam()) {
                ItemTag paramItem = attribute.paramAsType(ItemTag.class);
                if (paramItem == null) {
                    return null;
                }
                inputItem = paramItem.getItemStack();
            }
            return new ElementTag(object.getExpDropForTag(attribute, inputItem));
        });

        // <--[tag]
        // @attribute <LocationTag.hive_bee_count>
        // @returns ElementTag(Number)
        // @group world
        // @description
        // Returns the number of bees inside a hive.
        //
        // @example
        // # Narrates how many bees are currently inside the beehive or bee nest the player is looking at.
        // - narrate "Bees inside hive: <player.cursor_on.hive_bee_count>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "hive_bee_count", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Beehive hive)) {
                return null;
            }
            return new ElementTag(hive.getEntityCount());
        });

        // <--[tag]
        // @attribute <LocationTag.hive_max_bees>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.hive_max_bees
        // @group world
        // @description
        // Returns the maximum number of bees allowed inside a hive.
        //
        // @example
        // # Narrates the maximum number of bees allowed inside the beehive the player is looking at.
        // - narrate "Hive capacity: <player.cursor_on.hive_max_bees>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "hive_max_bees", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Beehive hive)) {
                return null;
            }
            return new ElementTag(hive.getMaxEntities());
        });

        // <--[tag]
        // @attribute <LocationTag.skull_type>
        // @returns ElementTag
        // @group world
        // @description
        // Returns the type of the skull.
        //
        // @example
        // # Narrates the skull type of the head block the player is looking at.
        // - narrate "Skull type: <player.cursor_on.skull_type>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "skull_type", (attribute, object) -> {
            BlockState blockState = object.getBlockStateForTag(attribute);
            if (blockState instanceof Skull) {
                String t = ((Skull) blockState).getSkullType().name();
                return new ElementTag(t);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.skull_name>
        // @returns ElementTag
        // @mechanism LocationTag.skull_skin
        // @group world
        // @description
        // Returns the name of the skin the skull is displaying.
        //
        // @example
        // # Narrates the skin name displayed by the player head block the player is looking at.
        // - narrate "Skull owner: <player.cursor_on.skull_name>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "skull_name", (attribute, object) -> {
            BlockState blockState = object.getBlockStateForTag(attribute);
            if (blockState instanceof Skull) {
                PlayerProfile profile = NMSHandler.blockHelper.getPlayerProfile((Skull) blockState);
                if (profile == null) {
                    return null;
                }
                String n = profile.getName();
                if (n == null) {
                    n = ((Skull) blockState).getOwningPlayer().getName();
                }
                return new ElementTag(n);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.skull_skin>
        // @returns ElementTag
        // @mechanism LocationTag.skull_skin
        // @group world
        // @description
        // Returns the skin the skull is displaying - just the name or UUID as text, not a player object.
        //
        // @example
        // # Narrates the skin UUID or name displayed by the player head block the player is looking at.
        // - narrate "Skull skin: <player.cursor_on.skull_skin>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "skull_skin", (attribute, object) -> {
            BlockState blockState = object.getBlockStateForTag(attribute);
            if (blockState instanceof Skull) {
                PlayerProfile profile = NMSHandler.blockHelper.getPlayerProfile((Skull) blockState);
                if (profile == null) {
                    return null;
                }
                String name = profile.getName();
                UUID uuid = profile.getUniqueId();
                String texture = profile.getTexture();

                // <--[tag]
                // @attribute <LocationTag.skull_skin.full>
                // @returns ElementTag
                // @mechanism LocationTag.skull_skin
                // @group world
                // @description
                // Returns the skin the skull item is displaying - just the name or UUID as text, not a player object,
                // along with the permanently cached texture property.
                // In format "uuid|texture" - separated by a pipe, but not a ListTag.
                //
                // @example
                // # Narrates the full UUID and cached texture string of the player head block the player is looking at.
                // - narrate "Skull skin data: <player.cursor_on.skull_skin.full>"
                // -->
                if (attribute.startsWith("full", 2)) {
                    attribute.fulfill(1);
                    return new ElementTag((uuid != null ? uuid : name)
                            + (texture != null ? "|" + texture : ""));
                }
                return new ElementTag(uuid != null ? uuid.toString() : name);
            }
            else {
                return null;
            }
        });

        // <--[tag]
        // @attribute <LocationTag.round>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a rounded version of the LocationTag's coordinates.
        // That is, each component (X, Y, Z, Yaw, Pitch) is rounded
        // (eg, 0.1 becomes 0.0, 0.5 becomes 1.0, 0.9 becomes 1.0).
        // This is NOT equivalent to the block coordinates. For that, use <@link tag LocationTag.round_down>.
        //
        // @example
        // # Narrates the player's location with X, Y, Z, yaw, and pitch rounded to the nearest whole number.
        // - narrate "Rounded location: <player.location.round.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "round", (attribute, object) -> {
            LocationTag result = object.clone();
            result.setX(Math.round(result.getX()));
            result.setY(Math.round(result.getY()));
            result.setZ(Math.round(result.getZ()));
            result.setYaw(Math.round(result.getYaw()));
            result.setPitch(Math.round(result.getPitch()));
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.round_up>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a rounded-upward version of the LocationTag's coordinates.
        // That is, each component (X, Y, Z, Yaw, Pitch) is rounded upward
        // (eg, 0.1 becomes 1.0, 0.5 becomes 1.0, 0.9 becomes 1.0).
        //
        // @example
        // # Narrates the player's location with each coordinate component rounded upward.
        // - narrate "Rounded-up location: <player.location.round_up.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "round_up", (attribute, object) -> {
            LocationTag result = object.clone();
            result.setX(Math.ceil(result.getX()));
            result.setY(Math.ceil(result.getY()));
            result.setZ(Math.ceil(result.getZ()));
            result.setYaw((float) Math.ceil((result.getYaw())));
            result.setPitch((float) Math.ceil(result.getPitch()));
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.round_down>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a rounded-downward version of the LocationTag's coordinates.
        // That is, each component (X, Y, Z, Yaw, Pitch) is rounded downward
        // (eg, 0.1 becomes 0.0, 0.5 becomes 0.0, 0.9 becomes 0.0).
        // This is equivalent to the block coordinates of the location.
        //
        // @example
        // # Narrates the player's location with each coordinate component rounded downward to block coordinates.
        // - narrate "Block-aligned location: <player.location.round_down.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "round_down", (attribute, object) -> {
            LocationTag result = object.clone();
            result.setX(Math.floor(result.getX()));
            result.setY(Math.floor(result.getY()));
            result.setZ(Math.floor(result.getZ()));
            result.setYaw((float) Math.floor((result.getYaw())));
            result.setPitch((float) Math.floor(result.getPitch()));
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.round_to[<#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a rounded-to-precision version of the LocationTag's coordinates.
        // That is, each component (X, Y, Z, Yaw, Pitch) is rounded to the specified decimal place
        // (eg, 0.12345 .round_to[3] returns "0.123").
        //
        // @example
        // # Rounds the player's location coordinates to 2 decimal places.
        // - narrate "Rounded location: <player.location.round_to[2]>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "round_to", (attribute, object) -> {
            if (!attribute.hasParam()) {
                attribute.echoError("The tag LocationTag.round_to[...] must have a value.");
                return null;
            }
            LocationTag result = object.clone();
            double ten = Math.pow(10, attribute.getIntParam());
            result.setX(((double) Math.round(result.getX() * ten)) / ten);
            result.setY(((double) Math.round(result.getY() * ten)) / ten);
            result.setZ(((double) Math.round(result.getZ() * ten)) / ten);
            result.setYaw((float) (Math.round(result.getYaw() * ten) / ten));
            result.setPitch((float) (Math.round(result.getPitch() * ten) / ten));
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.round_to_precision[<#.#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a rounded-to-precision version of the LocationTag's coordinates.
        // That is, each component (X, Y, Z, Yaw, Pitch) is rounded to the specified precision value
        // (0.12345 .round_to_precision[0.005] returns "0.125").
        //
        // @example
        // # Rounds the player's location coordinates to the nearest 0.5 increment.
        // - narrate "Snapped location: <player.location.round_to_precision[0.5]>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "round_to_precision", (attribute, object) -> {
            if (!attribute.hasParam()) {
                attribute.echoError("The tag LocationTag.round_to_precision[...] must have a value.");
                return null;
            }
            LocationTag result = object.clone();
            double precisionParam = attribute.getDoubleParam();
            if (precisionParam == 0) {
                attribute.echoError("Cannot round to precision 0.");
                return null;
            }
            float precision = 1f / (float) precisionParam;
            result.setX(((double) Math.round(result.getX() * precision)) / precision);
            result.setY(((double) Math.round(result.getY() * precision)) / precision);
            result.setZ(((double) Math.round(result.getZ() * precision)) / precision);
            result.setYaw(((float) Math.round(result.getYaw() * precision)) / precision);
            result.setPitch(((float) Math.round(result.getPitch() * precision)) / precision);
            return result;
        });

        // <--[tag]
        // @attribute <LocationTag.simple>
        // @returns ElementTag
        // @group identity
        // @description
        // Returns a simple version of the LocationTag's block coordinates.
        // In the format: x,y,z,world
        // For example: 1,2,3,world_nether
        //
        // @example
        // # Displays the player's simple block coordinates (x,y,z,world).
        // - narrate "You are at <player.location.simple>."
        // -->
        tagProcessor.registerTag(ElementTag.class, "simple", (attribute, object) -> {
            // <--[tag]
            // @attribute <LocationTag.simple.formatted>
            // @returns ElementTag
            // @group identity
            // @description
            // Returns the formatted simple version of the LocationTag's block coordinates.
            // In the format: X 'x', Y 'y', Z 'z', in world 'world'
            // For example, X '1', Y '2', Z '3', in world 'world_nether'
            //
            // @example
            // # Narrates the player's block coordinates in a human-readable format.
            // - narrate "Position: <player.location.simple.formatted>"
            // -->
            if (attribute.startsWith("formatted", 2)) {
                attribute.fulfill(1);
                return new ElementTag("X '" + object.getBlockX()
                        + "', Y '" + object.getBlockY()
                        + "', Z '" + object.getBlockZ()
                        + "', in world '" + object.getWorldName() + "'");
            }
            if (object.getWorldName() == null) {
                return new ElementTag(object.getBlockX() + "," + object.getBlockY() + "," + object.getBlockZ());
            }
            else {
                return new ElementTag(object.getBlockX() + "," + object.getBlockY() + "," + object.getBlockZ()
                        + "," + object.getWorldName());
            }
        });

        // <--[tag]
        // @attribute <LocationTag.ray_trace[(range=<#.#>/{200});(return=<{precise}/block/normal>);(default=<{null}/air>);(fluids=<true/{false}>);(nonsolids=<true/{false}>);(entities=<matcher>);(ignore=<entity>|...);(raysize=<#.#>/{0})]>
        // @returns LocationTag
        // @synonyms LocationTag.raycast, LocationTag.raytrace, LocationTag.ray_cast
        // @group world
        // @description
        // Traces a line from this location towards the direction it's facing, returning the location of the first hit block or (optionally) entity.
        // This tag has also been referred to as 'cursor_on' or 'precise_cursor_on' in the past.
        // For ray tracing entities, see <@link tag LocationTag.ray_trace_target>.
        // Using 'return=normal' instead replaces the old 'precise_impact_normal' tag.
        // Optionally specify:
        // range: (defaults to 200) a maximum distance (in blocks) to trace before giving up.
        // return: (defaults to precise)
        //     specify "precise" to return the exact location of the hit (if it hits a block, returns a location along the edge of the block -- but if it hits an entity, returns a location along the body of the entity)
        //     "normal" to return the normal vector of the impact location,
        //     or "block" to return the location of the block hit (if it hits an entity, returns equivalent to 'precise')
        //     For "precise" and "block", the location's direction is set to the direction of the block face hit (or entity bounding box face), pointing exactly away from whatever was hit (the 'normal' direction).
        // default: (defaults to "null")
        //     specify "null" to return null when nothing is hit,
        //     or "air" to return the location of the air at the end of the trace (NOTE: can potentially be in water or other ignored block type, not just literal air).
        // fluids: (defaults to false) specify "true" to count fluids like water as solid, or "false" to ignore them.
        // nonsolids: (defaults to false) specify "true" to count passable blocks (like tallgrass) as solid, or false to ignore them.
        // entities: (defaults to none) specify an entity matcher for entities to count as blocking the trace, "*" for any entity counts, or leave off (or empty) to ignore entities.
        // ignore: (defaults to none) optional list of EntityTags to ignore even if they match the matcher.
        // raysize: (defaults to 0) sets the radius of the ray being used to trace entities (and NOT for blocks!).
        //
        // @example
        // # Destroys whatever solid block the player is looking at.
        // - define target <player.eye_location.ray_trace[return=block]||null>
        // - if <[target]> != null:
        //     - modifyblock <[target]> air
        //
        // @example
        // # Spawns a heart wherever the player is looking, no more than 5 blocks away.
        // - playeffect effect:heart offset:0 at:<player.eye_location.ray_trace[range=5;entities=*;ignore=<player>;fluids=true;nonsolids=true;default=air]>
        //
        // @example
        // # Spawns a line of fire starting at the player's target location and spewing out in the direction of the blockface or entity hit, demonstrating the concept of a normal vector.
        // - define hit <player.eye_location.ray_trace[entities=*;ignore=<player>;fluids=true;nonsolids=true]||null>
        // - if <[hit]> != null:
        //     - playeffect effect:flame offset:0 at:<[hit].points_between[<[hit].forward[2]>].distance[0.2]>
        //
        // -->
        tagProcessor.registerTag(LocationTag.class, "ray_trace", (attribute, object) -> {
            if (object.getWorld() == null) {
                return null;
            }
            MapTag input = attribute.inputParameterMap();
            double range = input.getElement("range", "200").asDouble();
            String returnMode = input.getElement("return", "precise").asString();
            String defaultMode = input.getElement("default", "null").asString();
            boolean fluids = input.getElement("fluids", "false").asBoolean();
            boolean nonsolids = input.getElement("nonsolids", "false").asBoolean();
            String entitiesMatcher = input.getElement("entities", "").asString();
            double raySize = input.getElement("raysize", "0").asDouble();
            List<EntityTag> ignore = input.getObjectAs("ignore", ListTag.class, attribute.context, ListTag::new).filter(EntityTag.class, attribute.context);
            HashSet<UUID> ignoreIds = ignore.stream().map(EntityTag::getUUID).collect(Collectors.toCollection(HashSet::new));
            Vector direction = object.getDirection();
            RayTraceResult traced;
            if (entitiesMatcher.isEmpty()) {
                traced = object.getWorld().rayTraceBlocks(object, direction, range, fluids ? FluidCollisionMode.ALWAYS : FluidCollisionMode.NEVER, !nonsolids);
            }
            else {
                traced = object.getWorld().rayTrace(object, direction, range, fluids ? FluidCollisionMode.ALWAYS : FluidCollisionMode.NEVER, !nonsolids, raySize, (e) -> !ignoreIds.contains(e.getUniqueId()) && new EntityTag(e).tryAdvancedMatcher(entitiesMatcher, attribute.context));
            }
            if (traced != null) {
                LocationTag result = null;
                if (CoreUtilities.equalsIgnoreCase(returnMode, "block")) {
                    if (traced.getHitBlock() != null) {
                        result = new LocationTag(traced.getHitBlock().getLocation());
                    }
                    else if (CoreUtilities.equalsIgnoreCase(defaultMode, "air")) {
                        result = new LocationTag(object.getWorld(), traced.getHitPosition());
                    }
                }
                else if (CoreUtilities.equalsIgnoreCase(returnMode, "normal")) {
                    if (traced.getHitBlockFace() != null) {
                        return new LocationTag(traced.getHitBlockFace().getDirection());
                    }
                }
                else {
                    result = new LocationTag(object.getWorld(), traced.getHitPosition());
                }
                if (result != null) {
                    if (traced.getHitBlockFace() != null) {
                        result.setDirection(traced.getHitBlockFace().getDirection());
                    }
                    return result;
                }
            }
            if (CoreUtilities.equalsIgnoreCase(defaultMode, "air")) {
                return object.clone().add(direction.clone().multiply(range));
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.ray_trace_target[(range=<#.#>/{200});(blocks=<{true}/false>);(fluids=<true/{false}>);(nonsolids=<true/{false}>);(entities=<matcher>);(ignore=<entity>|...);(raysize=<#.#>/{0})]>
        // @returns EntityTag
        // @synonyms LocationTag.raycast_target, LocationTag.raytrace_target, LocationTag.ray_cast_target
        // @group world
        // @description
        // Traces a line from this location towards the direction it's facing, returning the first hit entity (if any).
        // This is similar to <@link tag LocationTag.precise_target> and <@link tag PlayerTag.target>, except offering more options for how the ray trace is performed.
        // For ray tracing locations, see <@link tag LocationTag.ray_trace>.
        // Optionally specify:
        // range: (defaults to 200) a maximum distance (in blocks) to trace before giving up.
        // blocks: (defaults to true) specify "false" to ignore all blocks, solid or nonsolid or fluid, between this location and the target entity.
        // fluids: (defaults to false) specify "true" to count fluids like water as solid, or "false" to ignore them.
        // nonsolids: (defaults to false) specify "true" to count passable blocks (like tall_grass) as solid, or "false" to ignore them.
        // entities: (defaults to none) specify an entity matcher for entities to ray trace for. Any non-matching entities along the way are ignored. Leave blank to match any entity.
        // ignore: (defaults to none) optional list of EntityTags to ignore even if they match the matcher.
        // raysize: (defaults to 0) sets the radius of the ray being used to trace entities.
        //
        // @example
        // # Removes the entity a player is looking at.
        // - define target <player.eye_location.ray_trace_target[ignore=<player>]||null>
        // - if <[target]> != null:
        //     - remove <[target]>
        //
        // @example
        // # Returns any player within the view of an NPC.
        // - define target <npc.eye_location.ray_trace_target[entities=player;raysize=2]||null>
        //
        // @example
        // # Highlights an entity through any number or types of blocks.
        // - define target <player.eye_location.ray_trace_target[ignore=<player>;blocks=false]||null>
        // - if <[target]> != null:
        //     - adjust <[target]> glowing:true
        //
        // -->
        tagProcessor.registerTag(EntityTag.class, "ray_trace_target", (attribute, object) -> {
            if (object.getWorld() == null) {
                return null;
            }
            MapTag input = attribute.inputParameterMap();
            double range = input.getElement("range", "200").asDouble();
            boolean blocks = input.getElement("blocks", "true").asBoolean();
            boolean fluids = input.getElement("fluids", "false").asBoolean();
            boolean nonsolids = input.getElement("nonsolids", "false").asBoolean();
            String entitiesMatcher = input.getElement("entities", "").asString();
            double raySize = input.getElement("raysize", "0").asDouble();
            List<EntityTag> ignore = input.getObjectAs("ignore", ListTag.class, attribute.context, ListTag::new).filter(EntityTag.class, attribute.context);
            HashSet<UUID> ignoreIds = ignore.stream().map(EntityTag::getUUID).collect(Collectors.toCollection(HashSet::new));
            Vector direction = object.getDirection();
            RayTraceResult traced;
            if (!blocks) {
                traced = object.getWorld().rayTraceEntities(object, direction, range, raySize,
                        (e) -> !ignoreIds.contains(e.getUniqueId()) && (entitiesMatcher.isEmpty() || new EntityTag(e).tryAdvancedMatcher(entitiesMatcher, attribute.context)));
            }
            else {
                traced = object.getWorld().rayTrace(object, direction, range, fluids ? FluidCollisionMode.ALWAYS : FluidCollisionMode.NEVER, !nonsolids, raySize,
                        (e) -> !ignoreIds.contains(e.getUniqueId()) && (entitiesMatcher.isEmpty() || new EntityTag(e).tryAdvancedMatcher(entitiesMatcher, attribute.context)));
            }
            if (traced != null && traced.getHitEntity() != null) {
                return new EntityTag(traced.getHitEntity());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.precise_impact_normal[(<range>)]>
        // @returns LocationTag
        // @group world
        // @deprecated use "ray_trace[return=normal]" instead.
        // @description
        // Deprecated in favor of <@link tag LocationTag.ray_trace> with input setting [return=normal].
        // -->
        tagProcessor.registerTag(LocationTag.class, "precise_impact_normal", (attribute, object) -> {
            BukkitImplDeprecations.locationOldCursorOn.warn(attribute.context);
            double range = attribute.getDoubleParam();
            if (range <= 0) {
                range = 200;
            }
            RayTraceResult traced = object.getWorld().rayTraceBlocks(object, object.getDirection(), range);
            if (traced != null && traced.getHitBlockFace() != null) {
                return new LocationTag(traced.getHitBlockFace().getDirection());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.precise_cursor_on_block[(<range>)]>
        // @returns LocationTag
        // @group world
        // @deprecated use "ray_trace[return=block]" instead.
        // @description
        // Deprecated in favor of <@link tag LocationTag.ray_trace> with input setting [return=block].
        // -->
        tagProcessor.registerTag(LocationTag.class, "precise_cursor_on_block", (attribute, object) -> {
            BukkitImplDeprecations.locationOldCursorOn.warn(attribute.context);
            double range = attribute.getDoubleParam();
            if (range <= 0) {
                range = 200;
            }
            RayTraceResult traced = object.getWorld().rayTraceBlocks(object, object.getDirection(), range);
            if (traced != null && traced.getHitBlock() != null) {
                return new LocationTag(traced.getHitBlock().getLocation());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.precise_cursor_on[(<range>)]>
        // @returns LocationTag
        // @group world
        // @deprecated use "ray_trace" instead.
        // @description
        // Deprecated in favor of <@link tag LocationTag.ray_trace> with all default settings (no input other than optionally the range).
        // -->
        tagProcessor.registerTag(LocationTag.class, "precise_cursor_on", (attribute, object) -> {
            BukkitImplDeprecations.locationOldCursorOn.warn(attribute.context);
            double range = attribute.getDoubleParam();
            if (range <= 0) {
                range = 200;
            }
            RayTraceResult traced = object.getWorld().rayTraceBlocks(object, object.getDirection(), range);
            if (traced != null && traced.getHitBlock() != null) {
                return new LocationTag(traced.getHitBlock().getWorld(), traced.getHitPosition());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.precise_target_list[<range>]>
        // @returns ListTag(EntityTag)
        // @group world
        // @description
        // Returns a list of all entities this location is pointing directly at (using precise ray trace logic), up to a given range limit.
        //
        // @example
        // # Counts all entities directly along the player's line of sight within 30 blocks.
        // - narrate "Entities aimed at: <player.eye_location.precise_target_list[30].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "precise_target_list", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double range = attribute.getDoubleParam();
            HashSet<UUID> hitIDs = new HashSet<>();
            ListTag result = new ListTag();
            Vector direction = object.getDirection();
            World world = object.getWorld();
            while (true) {
                RayTraceResult hit = world.rayTrace(object, direction, range, FluidCollisionMode.NEVER, true, 0, (e) -> !hitIDs.contains(e.getUniqueId()));
                if (hit == null || hit.getHitEntity() == null) {
                    return result;
                }
                hitIDs.add(hit.getHitEntity().getUniqueId());
                result.addObject(new EntityTag(hit.getHitEntity()));
            }
        });

        // <--[tag]
        // @attribute <LocationTag.precise_target[(<range>)]>
        // @returns EntityTag
        // @group world
        // @description
        // Returns the entity this location is pointing at, using precise ray trace logic.
        // Optionally, specify a maximum range to find the entity from (defaults to 100).
        //
        // @example
        // # Displays the type of entity the player is precisely aiming at within 50 blocks.
        // - narrate "Aiming at: <player.eye_location.precise_target[50].type.if_null[nothing]>"
        // -->
        tagProcessor.registerTag(EntityFormObject.class, "precise_target", (attribute, object) -> {
            double range = attribute.getDoubleParam();
            if (range <= 0) {
                range = 100;
            }
            RayTraceResult result;
            // <--[tag]
            // @attribute <LocationTag.precise_target[(<range>)].type[<entity_type>|...]>
            // @returns EntityTag
            // @group world
            // @description
            // Returns the entity this location is pointing at, using precise ray trace logic.
            // Optionally, specify a maximum range to find the entity from (defaults to 100).
            // Accepts a list of types to trace against (types not listed will be ignored).
            //
            // @example
            // # Narrates the zombie or skeleton the player is precisely aiming at within 40 blocks.
            // - narrate <player.eye_location.precise_target[40].type[zombie|skeleton].if_null[none]>
            // -->
            if (attribute.startsWith("type", 2) && attribute.hasContext(2)) {
                attribute.fulfill(1);
                Set<EntityType> types = new HashSet<>();
                for (String str : attribute.paramAsType(ListTag.class)) {
                    types.add(EntityTag.valueOf(str, attribute.context).getBukkitEntityType());
                }
                result = object.getWorld().rayTrace(object, object.getDirection(), range, FluidCollisionMode.NEVER, true, 0, (e) -> types.contains(e.getType()));
            }
            else {
                result = object.getWorld().rayTrace(object, object.getDirection(), range, FluidCollisionMode.NEVER, true, 0, null);
            }
            if (result != null && result.getHitEntity() != null) {
                return new EntityTag(result.getHitEntity()).getDenizenObject();
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.precise_target_position[(<range>)]>
        // @returns LocationTag
        // @group world
        // @deprecated use "ray_trace[entities=*]" instead.
        // @description
        // Deprecated in favor of <@link tag LocationTag.ray_trace> with input of [entities=*]
        // -->
        tagProcessor.registerTag(LocationTag.class, "precise_target_position", (attribute, object) -> {
            double range = attribute.getDoubleParam();
            if (range <= 0) {
                range = 100;
            }
            BukkitImplDeprecations.locationOldCursorOn.warn(attribute.context);
            RayTraceResult result;
            // <--[tag]
            // @attribute <LocationTag.precise_target_position[(<range>)].type[<entity_type>|...]>
            // @returns LocationTag
            // @group world
            // @deprecated use "ray_trace[entities=(your_types)]" instead.
            // @description
            // Deprecated in favor of <@link tag LocationTag.ray_trace> with "entities=" set to your input types as a matcher.
            // -->
            if (attribute.startsWith("type", 2) && attribute.hasContext(2)) {
                attribute.fulfill(1);
                Set<EntityType> types = new HashSet<>();
                for (String str : attribute.paramAsType(ListTag.class)) {
                    types.add(EntityTag.valueOf(str, attribute.context).getBukkitEntityType());
                }
                result = object.getWorld().rayTrace(object, object.getDirection(), range, FluidCollisionMode.NEVER, true, 0, (e) -> types.contains(e.getType()));
            }
            else {
                result = object.getWorld().rayTrace(object, object.getDirection(), range, FluidCollisionMode.NEVER, true, 0, null);
            }
            if (result != null) {
                return new LocationTag(object.getWorld(), result.getHitPosition());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.points_between[<location>]>
        // @returns ListTag(LocationTag)
        // @group math
        // @description
        // Finds all locations between this location and another, separated by 1 block-width each.
        //
        // @example
        // # Plays flame particles at 1-block intervals between the player and the world spawn.
        // - playeffect effect:flame at:<player.location.points_between[<player.world.spawn_location>]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(ListTag.class, "points_between", (attribute, object) -> {
            LocationTag target = attribute.paramAsType(LocationTag.class);
            if (target == null) {
                return null;
            }

            // <--[tag]
            // @attribute <LocationTag.points_between[<location>].distance[<#.#>]>
            // @returns ListTag(LocationTag)
            // @group math
            // @description
            // Finds all locations between this location and another, separated by the specified distance each.
            //
            // @example
            // # Plays flame particles every 0.25 blocks for 10 blocks in front of the player.
            // - playeffect effect:flame at:<player.eye_location.points_between[<player.eye_location.forward[10]>].distance[0.25]> quantity:1 offset:0
            // -->
            double rad = 1d;
            if (attribute.startsWith("distance", 2)) {
                rad = attribute.getDoubleContext(2);
                attribute.fulfill(1);
                if (rad < 0.000001) {
                    attribute.echoError("Distance value cannot be zero or negative.");
                    return null;
                }
            }
            ListTag list = new ListTag();
            org.bukkit.util.Vector rel = target.toVector().subtract(object.toVector());
            double len = rel.length();
            if (len < 0.000001) {
                return list;
            }
            if (len / rad > Settings.cache_blockTagsMaxBlocks) {
                len = rad * Settings.cache_blockTagsMaxBlocks;
            }
            rel = rel.multiply(1d / len);
            for (double i = 0d; i <= len; i += rad) {
                list.addObject(new LocationTag(object.clone().add(rel.clone().multiply(i))));
            }
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.facing_blocks[(<#>)]>
        // @returns ListTag(LocationTag)
        // @group world
        // @description
        // Finds all block locations in the direction this location is facing,
        // optionally with a custom range (default is 100).
        // For example a location at 0,0,0 facing straight up
        // will include 0,1,0 0,2,0 and so on.
        // This is an imperfect block line tracer.
        //
        // @example
        // # Counts the block locations traced along the player's gaze up to 15 blocks away.
        // - narrate "Blocks ahead: <player.eye_location.facing_blocks[15].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "facing_blocks", (attribute, object) -> {
            int range = attribute.getIntParam();
            if (range < 1) {
                range = 100;
            }
            ListTag list = new ListTag();
            try {
                NMSHandler.chunkHelper.changeChunkServerThread(object.getWorld());
                BlockIterator iterator = new BlockIterator(object, 0, range);
                while (iterator.hasNext()) {
                    list.addObject(new LocationTag(iterator.next().getLocation()));
                }
            }
            finally {
                NMSHandler.chunkHelper.restoreServerThread(object.getWorld());
            }
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.line_of_sight[<location>]>
        // @returns ElementTag(Boolean)
        // @group math
        // @description
        // Returns whether the specified location is within this location's line of sight.
        //
        // @example
        // # Checks whether the world spawn is within the player's line of sight.
        // - if <player.eye_location.line_of_sight[<player.world.spawn_location>]>:
        //     - narrate "You have a clear line of sight to spawn."
        // -->
        tagProcessor.registerTag(ElementTag.class, "line_of_sight", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag location = attribute.paramAsType(LocationTag.class);
            if (location != null) {
                try {
                    NMSHandler.chunkHelper.changeChunkServerThread(object.getWorld());
                    return new ElementTag(NMSHandler.entityHelper.canTrace(object.getWorld(), object.toVector(), location.toVector()));
                }
                finally {
                    NMSHandler.chunkHelper.restoreServerThread(object.getWorld());
                }
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.direction[(<location>)]>
        // @returns ElementTag
        // @group math
        // @description
        // Returns the compass direction between two locations.
        // If no second location is specified, returns the direction of the location.
        // Example returns include "north", "southwest", ...
        //
        // @example
        // # Narrates the compass direction the player is facing and the direction toward world spawn.
        // - narrate "Facing <player.location.direction>; spawn is <player.location.direction[<player.world.spawn_location>]>."
        // -->
        tagProcessor.registerTag(ObjectTag.class, "direction", (attribute, object) -> {
            // <--[tag]
            // @attribute <LocationTag.direction.vector>
            // @returns LocationTag
            // @group math
            // @description
            // Returns the location's direction as a one-length vector.
            //
            // @example
            // # Launches the player forward along their look direction vector.
            // - adjust <player> velocity:<player.location.direction.vector.mul[1.5]>
            // -->
            if (attribute.startsWith("vector", 2)) {
                attribute.fulfill(1);
                return new LocationTag(object.getWorld(), object.getDirection());
            }
            // Get the cardinal direction from this location to another
            LocationTag target = attribute.hasParam() ? attribute.paramAsTypeIfMatches(LocationTag.class, LocationTag::matches) : null;
            if (target != null) {
                // Subtract this location's vector from the other location's vector,
                // not the other way around

                // <--[tag]
                // @attribute <LocationTag.direction[<location>].yaw>
                // @returns ElementTag(Decimal)
                // @group math
                // @description
                // Returns the yaw direction between two locations.
                //
                // @example
                // # Displays the yaw angle from the player's location toward the world spawn.
                // - narrate "Yaw toward spawn: <player.location.direction[<player.world.spawn_location>].yaw.round_to[1]>"
                // -->
                if (attribute.startsWith("yaw", 2)) {
                    attribute.fulfill(1);
                    return new ElementTag(EntityHelper.normalizeYaw(NMSHandler.entityHelper.getYaw
                            (target.toVector().subtract(object.toVector())
                                    .normalize())));
                }
                else {
                    return new ElementTag(NMSHandler.entityHelper.getCardinal(NMSHandler.entityHelper.getYaw
                            (target.toVector().subtract(object.toVector())
                                    .normalize())));
                }
            }
            // Get a cardinal direction from this location's yaw
            else {
                return new ElementTag(NMSHandler.entityHelper.getCardinal(object.getYaw()));
            }
        });

        // <--[tag]
        // @attribute <LocationTag.rotate_yaw[<#.#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location with the yaw rotated the specified amount (eg 180 to face the location backwards).
        //
        // @example
        // # Turns the player around 180 degrees.
        // - teleport <player> <player.location.rotate_yaw[180]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "rotate_yaw", (attribute, object) -> {
            LocationTag loc = LocationTag.valueOf(object.identify(), attribute.context).clone();
            loc.setYaw(loc.getYaw() + (float) attribute.getDoubleParam());
            return loc;
        });

        // <--[tag]
        // @attribute <LocationTag.rotate_pitch[<#.#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location with the pitch rotated the specified amount. Note that this is capped to +/- 90.
        //
        // @example
        // # Tilts the player's look pitch downward by 30 degrees.
        // - teleport <player> <player.location.rotate_pitch[30]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "rotate_pitch", (attribute, object) -> {
            LocationTag loc = LocationTag.valueOf(object.identify(), attribute.context).clone();
            loc.setPitch(Math.max(-90, Math.min(90, loc.getPitch() + (float) attribute.getDoubleParam())));
            return loc;
        });

        // <--[tag]
        // @attribute <LocationTag.face[<location>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns a location containing a yaw/pitch that point from the current location
        // to the target location.
        //
        // @example
        // # Turns the player to look directly at the world spawn.
        // - teleport <player> <player.location.face[<player.world.spawn_location>]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "face", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            Location two = attribute.paramAsType(LocationTag.class);
            return new LocationTag(NMSHandler.entityHelper.faceLocation(object, two));
        });

        // <--[tag]
        // @attribute <LocationTag.facing[<entity>/<location>]>
        // @returns ElementTag(Boolean)
        // @group math
        // @description
        // Returns whether the location's yaw is facing another entity or location, within a limit of 45 degrees of yaw.
        //
        // @example
        // # Checks whether the player is facing the world spawn within the default 45-degree yaw tolerance.
        // - if <player.location.facing[<player.world.spawn_location>]>:
        //     - narrate "You are facing toward spawn."
        // -->
        tagProcessor.registerTag(ElementTag.class, "facing", (attribute, object) -> {
            if (attribute.hasParam()) {

                // The default number of degrees if there is no degrees attribute
                int degrees = 45;
                LocationTag facingLoc = attribute.paramAsTypeIfMatches(LocationTag.class, LocationTag::matches);
                if (facingLoc == null) {
                    EntityTag facingEntity = attribute.paramAsTypeIfMatches(EntityTag.class, EntityTag::matches);
                    if (facingEntity == null) {
                        attribute.echoError("Tag location.facing[...] was given an invalid facing target.");
                        return null;
                    }
                    facingLoc = facingEntity.getLocation();
                }

                // <--[tag]
                // @attribute <LocationTag.facing[<entity>/<location>].degrees[<#>(,<#>)]>
                // @returns ElementTag(Boolean)
                // @group math
                // @description
                // Returns whether the location's yaw is facing another
                // entity or location, within a specified degree range.
                // Optionally specify a pitch limit as well.
                //
                // @example
                // # Checks whether the player is looking at the world spawn within 15 degrees of yaw and 20 degrees of pitch.
                // - if <player.eye_location.facing[<player.world.spawn_location>].degrees[15,20]>:
                //     - narrate "You are looking directly at spawn."
                // -->
                if (attribute.startsWith("degrees", 2) && attribute.hasContext(2)) {
                    String context = attribute.getContext(2);
                    attribute.fulfill(1);
                    if (context.contains(",")) {
                        String yaw = context.substring(0, context.indexOf(','));
                        String pitch = context.substring(context.indexOf(',') + 1);
                        degrees = Integer.parseInt(yaw);
                        int pitchDegrees = Integer.parseInt(pitch);
                        return new ElementTag(NMSHandler.entityHelper.isFacingLocation(object, facingLoc, degrees, pitchDegrees));
                    }
                    else {
                        degrees = Integer.parseInt(context);
                    }
                }

                return new ElementTag(NMSHandler.entityHelper.isFacingLocation(object, facingLoc, degrees));
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.pitch>
        // @returns ElementTag(Decimal)
        // @group identity
        // @description
        // Returns the pitch of the object at the location.
        //
        // @example
        // # Displays the player's current look pitch angle.
        // - narrate "Current pitch: <player.location.pitch.round_to[1]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "pitch", (attribute, object) -> {
            return new ElementTag(object.getPitch());
        });

        // <--[tag]
        // @attribute <LocationTag.with_pose[<entity>/<pitch>,<yaw>]>
        // @returns LocationTag
        // @group identity
        // @description
        // Returns the location with pitch and yaw.
        //
        // @example
        // # Teleports the player to the world spawn with a pitch of 15 and a yaw of 90.
        // - teleport <player> <player.world.spawn_location.with_pose[15,90]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "with_pose", (attribute, object) -> {
            String context = attribute.getParam();
            float pitch = 0f;
            float yaw = 0f;
            if (EntityTag.matches(context)) {
                EntityTag ent = EntityTag.valueOf(context, attribute.context);
                if (ent.isSpawnedOrValidForTag()) {
                    pitch = ent.getBukkitEntity().getLocation().getPitch();
                    yaw = ent.getBukkitEntity().getLocation().getYaw();
                }
            }
            else if (context.split(",").length == 2) {
                String[] split = context.split(",");
                pitch = Float.parseFloat(split[0]);
                yaw = Float.parseFloat(split[1]);
            }
            LocationTag loc = object.clone();
            loc.setPitch(pitch);
            loc.setYaw(yaw);
            return loc;
        });

        // <--[tag]
        // @attribute <LocationTag.yaw>
        // @returns ElementTag(Decimal)
        // @group identity
        // @description
        // Returns the normalized yaw of the object at the location.
        //
        // @example
        // # Displays the player's normalized yaw angle.
        // - narrate "Current yaw: <player.location.yaw.round_to[1]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "yaw", (attribute, object) -> {
            // <--[tag]
            // @attribute <LocationTag.yaw.simple>
            // @returns ElementTag
            // @description
            // Returns the yaw as 'North', 'South', 'East', or 'West'.
            //
            // @example
            // # Displays the player's cardinal facing direction (North, South, East, or West).
            // - narrate "Heading: <player.location.yaw.simple>"
            // -->
            if (attribute.startsWith("simple", 2)) {
                attribute.fulfill(1);
                float yaw = EntityHelper.normalizeYaw(object.getYaw());
                if (yaw < 45) {
                    return new ElementTag("South");
                }
                else if (yaw < 135) {
                    return new ElementTag("West");
                }
                else if (yaw < 225) {
                    return new ElementTag("North");
                }
                else if (yaw < 315) {
                    return new ElementTag("East");
                }
                else {
                    return new ElementTag("South");
                }
            }

            // <--[tag]
            // @attribute <LocationTag.yaw.raw>
            // @returns ElementTag(Decimal)
            // @group identity
            // @description
            // Returns the raw (un-normalized) yaw of the object at the location.
            //
            // @example
            // # Displays the player's raw, un-normalized yaw angle.
            // - narrate "Raw yaw: <player.location.yaw.raw.round_to[1]>"
            // -->
            if (attribute.startsWith("raw", 2)) {
                attribute.fulfill(1);
                return new ElementTag(object.getYaw());
            }
            return new ElementTag(EntityHelper.normalizeYaw(object.getYaw()));
        });

        // <--[tag]
        // @attribute <LocationTag.rotate_around_x[<#.#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location-vector rotated around the x axis by a specified angle in radians.
        // Generally used in a format like <player.location.add[<location[0,1,0].rotate_around_x[<[some_angle]>]>]>.
        //
        // @example
        // # Rotates an offset vector 90 degrees around the X axis and plays a flame particle there.
        // - playeffect effect:flame at:<player.location.add[<location[0,2,0].rotate_around_x[<util.pi.div[2]>]>]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(LocationTag.class, "rotate_around_x", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double[] values = getRotatedAroundX(attribute.getDoubleParam(), object.getY(), object.getZ());
            Location location = object.clone();
            location.setY(values[0]);
            location.setZ(values[1]);
            return new LocationTag(location);
        });

        // <--[tag]
        // @attribute <LocationTag.rotate_around_y[<#.#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location-vector rotated around the y axis by a specified angle in radians.
        // Generally used in a format like <player.location.add[<location[1,0,0].rotate_around_y[<[some_angle]>]>]>.
        //
        // @example
        // # Rotates an offset vector 90 degrees around the Y axis and plays a flame particle there.
        // - playeffect effect:flame at:<player.location.add[<location[2,0,0].rotate_around_y[<util.pi.div[2]>]>]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(LocationTag.class, "rotate_around_y", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double[] values = getRotatedAroundY(attribute.getDoubleParam(), object.getX(), object.getZ());
            Location location = object.clone();
            location.setX(values[0]);
            location.setZ(values[1]);
            return new LocationTag(location);
        });

        // <--[tag]
        // @attribute <LocationTag.rotate_around_z[<#.#>]>
        // @returns LocationTag
        // @group math
        // @description
        // Returns the location-vector rotated around the z axis by a specified angle in radians.
        // Generally used in a format like <player.location.add[<location[1,0,0].rotate_around_z[<[some_angle]>]>]>.
        //
        // @example
        // # Rotates an offset vector 45 degrees around the Z axis and plays a flame particle there.
        // - playeffect effect:flame at:<player.location.add[<location[2,0,0].rotate_around_z[<util.pi.div[4]>]>]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(LocationTag.class, "rotate_around_z", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double[] values = getRotatedAroundZ(attribute.getDoubleParam(), object.getX(), object.getY());
            Location location = object.clone();
            location.setX(values[0]);
            location.setY(values[1]);
            return new LocationTag(location);
        });

        // <--[tag]
        // @attribute <LocationTag.points_around_x[radius=<#.#>;points=<#>]>
        // @returns ListTag(LocationTag)
        // @group math
        // @description
        // Returns a list of points in a circle around a location's x axis with the specified radius and number of points.
        // For example: <player.location.points_around_x[radius=10;points=16]>
        //
        // @example
        // # Plays flame particles in a 16-point vertical ring around the X axis centered on the player.
        // - playeffect effect:flame at:<player.location.points_around_x[radius=3;points=16]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(ListTag.class, "points_around_x", (attribute, object) -> {
            double[] values = parsePointsAroundArgs(attribute);
            if (values == null) {
                return null;
            }
            double angle = 2 * Math.PI / values[1];
            ListTag points = new ListTag();
            for (int i = 0; i < values[1]; i++) {
                double[] result = getRotatedAroundX(angle * i, values[0], 0);
                points.addObject(object.clone().add(0, result[0], result[1]));
            }
            return points;
        });

        // <--[tag]
        // @attribute <LocationTag.points_around_y[radius=<#.#>;points=<#>]>
        // @returns ListTag(LocationTag)
        // @group math
        // @description
        // Returns a list of points in a circle around a location's y axis with the specified radius and number of points.
        // For example: <player.location.points_around_y[radius=10;points=16]>
        //
        // @example
        // # Plays flame particles in a 16-point horizontal ring around the player.
        // - playeffect effect:flame at:<player.location.points_around_y[radius=3;points=16]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(ListTag.class, "points_around_y", (attribute, object) -> {
            double[] values = parsePointsAroundArgs(attribute);
            if (values == null) {
                return null;
            }
            double angle = 2 * Math.PI / values[1];
            ListTag points = new ListTag();
            for (int i = 0; i < values[1]; i++) {
                double[] result = getRotatedAroundY(angle * i, values[0], 0);
                points.addObject(object.clone().add(result[0], 0, result[1]));
            }
            return points;
        });

        // <--[tag]
        // @attribute <LocationTag.points_around_z[radius=<#.#>;points=<#>]>
        // @returns ListTag(LocationTag)
        // @group math
        // @description
        // Returns a list of points in a circle around a location's z axis with the specified radius and number of points.
        // For example: <player.location.points_around_z[radius=10;points=16]>
        //
        // @example
        // # Plays flame particles in a 16-point vertical ring around the Z axis centered on the player.
        // - playeffect effect:flame at:<player.location.points_around_z[radius=3;points=16]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(ListTag.class, "points_around_z", (attribute, object) -> {
            double[] values = parsePointsAroundArgs(attribute);
            if (values == null) {
                return null;
            }
            double angle = 2 * Math.PI / values[1];
            ListTag points = new ListTag();
            for (int i = 0; i < values[1]; i++) {
                double[] result = getRotatedAroundZ(angle * i, 0, values[0]);
                points.addObject(object.clone().add(result[0], result[1], 0));
            }
            return points;
        });

        // <--[tag]
        // @attribute <LocationTag.flood_fill[<limit>]>
        // @returns ListTag(LocationTag)
        // @group world
        // @description
        // Returns the set of all blocks, starting at the given location,
        // that can be directly reached in a way that only travels through blocks of the same type as the starting block.
        // For example, if starting at an air block inside an enclosed building, this will return all air blocks inside the building (but none outside, and no non-air blocks).
        // As another example, if starting on a block of iron_ore in the ground, this will find all other blocks of iron ore that are part of the same vein.
        // This will not travel diagonally, only the 6 cardinal directions (N/E/S/W/Up/Down).
        // As this is potentially infinite should there be any opening however small, a limit must be given.
        // The limit value can be: a CuboidTag, an EllipsoidTag, or an ElementTag(Decimal) to use as a radius.
        // Note that the returned list will not be in any particular order.
        //
        // @example
        // # Counts all connected blocks of the same material under the player within a 10-block radius.
        // - narrate "Connected blocks: <player.location.below.flood_fill[10].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "flood_fill", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            AreaContainmentObject area = CuboidTag.valueOf(attribute.getParam(), CoreUtilities.noDebugContext);
            if (area == null) {
                area = EllipsoidTag.valueOf(attribute.getParam(), CoreUtilities.noDebugContext);
            }
            if (area == null) {
                double radius = attribute.getDoubleParam();
                if (radius <= 0) {
                    return null;
                }
                area = new EllipsoidTag(object.clone(), new LocationTag(object.getWorld(), radius, radius, radius));
            }
            FloodFiller flooder = new FloodFiller();
            NMSHandler.chunkHelper.changeChunkServerThread(object.getWorld());
            try {
                if (object.getWorld() == null) {
                    attribute.echoError("LocationTag trying to read block, but cannot because no world is specified.");
                    return null;
                }
                if (!object.isChunkLoaded()) {
                    attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                    return null;
                }

                // <--[tag]
                // @attribute <LocationTag.flood_fill[<limit>].types[<matcher>]>
                // @returns ListTag(LocationTag)
                // @group world
                // @description
                // Returns the set of all blocks, starting at the given location,
                // that can be directly reached in a way that only travels through blocks that match the given LocationTag matcher.
                // This will not travel diagonally, only the 6 cardinal directions (N/E/S/W/Up/Down).
                // As this is potentially infinite for some block types (like air, stone, etc.) should there be any opening however small, a limit must be given.
                // The limit value can be: a CuboidTag, an EllipsoidTag, or an ElementTag(Decimal) to use as a radius.
                // Note that the returned list will not be in any particular order.
                // The result will be an empty list if the block at the start location is not one of the input materials.
                //
                // @example
                // # Counts all connected stone or deepslate blocks under the player within a 10-block radius.
                // - narrate "Connected rock blocks: <player.location.below.flood_fill[10].types[stone|deepslate].size>"
                // -->
                if (attribute.startsWith("types", 2) && attribute.hasContext(2)) {
                    flooder.matcher = attribute.getContext(2);
                    attribute.fulfill(1);
                }
                else {
                    flooder.requiredMaterial = object.getBlock().getType();
                }
                flooder.run(object, area, attribute.context);
            }
            finally {
                NMSHandler.chunkHelper.restoreServerThread(object.getWorld());
            }
            return new ListTag((Collection<LocationTag>) flooder.result);
        });


        // <--[tag]
        // @attribute <LocationTag.find_nearest_biome[<biome>]>
        // @returns LocationTag
        // @group finding
        // @description
        // Returns the location of the nearest block of the given biome type (or null).
        // Warning: may be extremely slow to process. Use with caution.
        //
        // @example
        // # Locates the nearest desert biome from the player's current position.
        // - narrate "Nearest desert: <player.location.find_nearest_biome[<biome[desert]>].simple.if_null[not found]>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "find_nearest_biome", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            BiomeTag biome = attribute.paramAsType(BiomeTag.class);
            if (biome == null) {
                attribute.echoError("Invalid biome input.");
                return null;
            }
            Location result = NMSHandler.worldHelper.getNearestBiomeLocation(object, biome);
            if (result == null) {
                return null;
            }
            return new LocationTag(result);
        });

        // <--[tag]
        // @attribute <LocationTag.find_blocks_flagged[<flag_name>].within[<#>]>
        // @returns ListTag(LocationTag)
        // @group finding
        // @description
        // Returns a list of blocks that have the specified flag within a radius.
        // Note: current implementation measures the center of nearby block's distance from the exact given location.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        // Searches the internal flag lists, rather than through all possible blocks.
        //
        // @example
        // # Counts all blocks flagged as 'treasure_chest' within 20 blocks of the player.
        // - narrate "Nearby treasure chests: <player.location.find_blocks_flagged[treasure_chest].within[20].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "find_blocks_flagged", (attribute, object) -> {
            if (!attribute.hasParam() || !attribute.startsWith("within", 2) || !attribute.hasContext(2)) {
                attribute.echoError("find_blocks_flagged[...].within[...] tag malformed.");
                return null;
            }
            String flagName = CoreUtilities.toLowerCase(attribute.getParam());
            attribute.fulfill(1);
            double radius = attribute.getDoubleParam();
            if (!object.isChunkLoadedSafe()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            double minPossibleX = object.getX() - radius;
            double minPossibleZ = object.getZ() - radius;
            double maxPossibleX = object.getX() + radius;
            double maxPossibleZ = object.getZ() + radius;
            int minChunkX = (int) Math.floor(minPossibleX / 16);
            int minChunkZ = (int) Math.floor(minPossibleZ / 16);
            int maxChunkX = (int) Math.ceil(maxPossibleX / 16);
            int maxChunkZ = (int) Math.ceil(maxPossibleZ / 16);
            ChunkTag testChunk = new ChunkTag(object);
            final ArrayList<LocationTag> found = new ArrayList<>();
            for (int x = minChunkX; x <= maxChunkX; x++) {
                testChunk.chunkX = x;
                for (int z = minChunkZ; z <= maxChunkZ; z++) {
                    testChunk.chunkZ = z;
                    testChunk.cachedChunk = null;
                    if (testChunk.isLoadedSafe()) {
                        LocationFlagSearchHelper.getFlaggedLocations(testChunk.getChunkForTag(attribute), flagName, (loc) -> {
                            loc.setX(loc.getX() + 0.5);
                            loc.setY(loc.getY() + 0.5);
                            loc.setZ(loc.getZ() + 0.5);
                            if (Utilities.checkLocation(object, loc, radius)) {
                                found.add(new LocationTag(loc));
                            }
                        });
                    }
                }
            }
            found.sort(object::compare);
            return new ListTag(found);
        });

        // <--[tag]
        // @attribute <LocationTag.find_entities[(<matcher>)].within[<#.#>]>
        // @returns ListTag(EntityTag)
        // @group finding
        // @description
        // Returns a list of entities within a radius, with an optional search parameter for the entity type.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        // 02.05.2026 Added new sub-tag <.unsorted> if the distance between mobs doesn't matter
        //
        // @example
        // # Counts all zombies within 25 blocks of the player.
        // - narrate "Nearby zombies: <player.location.find_entities[zombie].within[25].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "find_entities", (attribute, object) -> {
            String matcher = attribute.hasParam() ? attribute.getParam() : null;
            if (!attribute.startsWith("within", 2) || !attribute.hasContext(2)) {
                return null;
            }
            double radius = attribute.getDoubleContext(2);
            boolean unsorted = attribute.startsWith("unsorted", 3);
            attribute.fulfill(unsorted ? 2 : 1);
            BoundingBox box = BoundingBox.of(object, radius, radius, radius);
            class DistancePair implements Comparable<DistancePair> {
                final EntityTag entity;
                final double distanceSq;
                DistancePair(EntityTag entity, double distanceSq) {
                    this.entity = entity;
                    this.distanceSq = distanceSq;
                }

                @Override
                public int compareTo(DistancePair other) {
                    return Double.compare(this.distanceSq, other.distanceSq);
                }
            }

            List<DistancePair> pairs = new ArrayList<>();
            for (Entity entity : new WorldTag(object.getWorld()).getPossibleEntitiesForBoundaryForTag(box)) {
                if (Utilities.checkLocationWithBoundingBox(object, entity, radius)) {
                    EntityTag current = new EntityTag(entity);
                    if (matcher == null || current.tryAdvancedMatcher(matcher, attribute.context)) {
                        if (unsorted) {
                            pairs.add(new DistancePair(current, 0));
                        } else {
                            pairs.add(new DistancePair(current, object.distanceSquared(entity.getLocation())));
                        }
                    }
                }
            }

            if (!unsorted) {
                pairs.sort(null);
            }

            ListTag found = new ListTag();
            for (DistancePair pair : pairs) {
                found.addObject(pair.entity.getDenizenObject());
            }

            return found;
        });

        // <--[tag]
        // @attribute <LocationTag.find_blocks[(<matcher>)].within[<#.#>]>
        // @returns ListTag(LocationTag)
        // @group finding
        // @description
        // Returns a list of blocks within a radius, with an optional search parameter for the block material.
        // Note: current implementation measures the center of nearby block's distance from the exact given location.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        //
        // @example
        // # Counts all diamond ore blocks within 15 blocks of the player.
        // - narrate "Nearby diamond ore: <player.location.find_blocks[diamond_ore].within[15].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "find_blocks", (attribute, object) -> {
            String matcher = attribute.hasParam() ? attribute.getParam() : null;
            if (!attribute.startsWith("within", 2) || !attribute.hasContext(2)) {
                return null;
            }
            double radius = attribute.getDoubleContext(2);
            attribute.fulfill(1);
            if (DenizenCore.isMainThread()) {
                return findBlocks(object, matcher, radius, attribute.context, false);
            }
            if (matcher == null || !matcherReadsLiveLocation(matcher)) {
                ListTag found = findBlocks(object, matcher, radius, attribute.context, true);
                if (found != null) {
                    return found;
                }
            }
            ListTag[] result = new ListTag[1];
            DenizenCore.runOnMainThreadAndWait(() -> result[0] = findBlocks(object, matcher, radius, attribute.context, false));
            return result[0];
        });

        // <--[tag]
        // @attribute <LocationTag.find_tile_entities[(<matcher>)].within[<#.#>]>
        // @returns ListTag(LocationTag)
        // @group finding
        // @description
        // Returns a list of tile-entity blocks within a radius, with an optional search parameter for the block material.
        // This can be more efficient that <@link tag LocationTag.find_blocks.within> when only tile-entity blocks are relevant.
        // Note: current implementation measures the center of nearby block's distance from the exact given location.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        //
        // @example
        // # Counts all chest tile entities within 20 blocks of the player.
        // - narrate "Nearby chests: <player.location.find_tile_entities[chest].within[20].size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "find_tile_entities", (attribute, object) -> {
            String matcher = attribute.hasParam() ? attribute.getParam() : null;
            if (!attribute.startsWith("within", 2) || !attribute.hasContext(2)) {
                return null;
            }
            attribute.fulfill(1);
            double radius = attribute.getDoubleParam();
            ListTag found = new ListTag();
            int max = Settings.blockTagsMaxBlocks();
            int index = 0;
            if (!object.isChunkLoadedSafe()) {
                attribute.echoError("LocationTag trying to read block, but cannot because the chunk is unloaded. Use the 'chunkload' command to ensure the chunk is loaded.");
                return null;
            }
            double minPossibleX = object.getX() - radius;
            double minPossibleZ = object.getZ() - radius;
            double maxPossibleX = object.getX() + radius;
            double maxPossibleZ = object.getZ() + radius;
            int minChunkX = (int) Math.floor(minPossibleX / 16);
            int minChunkZ = (int) Math.floor(minPossibleZ / 16);
            int maxChunkX = (int) Math.ceil(maxPossibleX / 16);
            int maxChunkZ = (int) Math.ceil(maxPossibleZ / 16);
            ChunkTag testChunk = new ChunkTag(object);
            Location refLoc = object.clone();
            fullLoop:
            for (int x = minChunkX; x <= maxChunkX; x++) {
                testChunk.chunkX = x;
                for (int z = minChunkZ; z <= maxChunkZ; z++) {
                    testChunk.chunkZ = z;
                    testChunk.cachedChunk = null;
                    if (testChunk.isLoadedSafe()) {
                        for (BlockState block : testChunk.getChunkForTag(attribute).getTileEntities()) {
                            if (index++ > max) {
                                break fullLoop;
                            }
                            Location current = block.getLocation(refLoc).add(0.5, 0.5, 0.5);
                            if (Utilities.checkLocation(object, current, radius)) {
                                LocationTag actualLoc = new LocationTag(current);
                                if (matcher == null || actualLoc.tryAdvancedMatcher(matcher, attribute.context)) {
                                    found.addObject(actualLoc);
                                }
                            }
                        }
                    }
                }
            }
            found.objectForms.sort((loc1, loc2) -> object.compare((LocationTag) loc1, (LocationTag) loc2));
            return found;
        });

        // <--[tag]
        // @attribute <LocationTag.find_spawnable_blocks_within[<#.#>]>
        // @returns ListTag(LocationTag)
        // @group finding
        // @description
        // Returns a list of blocks within a radius, that are safe for spawning, with the same logic as <@link tag LocationTag.is_spawnable>.
        // Note: current implementation measures the center of nearby block's distance from the exact given location.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        //
        // @example
        // # Narrates all safe spawnable block locations within 10 blocks of the player.
        // - narrate <player.location.find_spawnable_blocks_within[10]>
        // -->
        tagProcessor.registerTag(ListTag.class, "find_spawnable_blocks_within", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double radius = attribute.getDoubleParam();
            ListTag found = new ListTag();
            int max = Settings.blockTagsMaxBlocks();
            int index = 0;
            Location tstart = object.getBlockLocation();
            double tstartY = tstart.getY();
            int radiusInt = (int) Math.ceil(radius);
            fullloop:
            for (int y = -radiusInt; y <= radiusInt; y++) {
                double newY = y + tstartY;
                if (!Utilities.isLocationYSafe(newY, object.getWorld())) {
                    continue;
                }
                for (int x = -radiusInt; x <= radiusInt; x++) {
                    for (int z = -radiusInt; z <= radiusInt; z++) {
                        index++;
                        if (index > max) {
                            break fullloop;
                        }
                        Location loc = tstart.clone().add(x + 0.5, y + 0.5, z + 0.5);
                        if (Utilities.checkLocation(object, loc, radius) && SpawnableHelper.isSpawnable(loc)) {
                            found.addObject(new LocationTag(loc.add(0, -0.5, 0)));
                        }
                    }
                }
            }
            found.objectForms.sort((loc1, loc2) -> object.compare((LocationTag) loc1, (LocationTag) loc2));
            return found;
        });

        // <--[tag]
        // @attribute <LocationTag.find_players_within[<#.#>]>
        // @returns ListTag(PlayerTag)
        // @group finding
        // @description
        // Returns a list of players within a radius.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        //
        // @example
        // # Lists the names of all players within 30 blocks of the player.
        // - narrate "Nearby players: <player.location.find_players_within[30].parse_tag[<[parse_value].name>].comma_separated>"
        // -->
        tagProcessor.registerTag(ListTag.class, "find_players_within", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double radius = attribute.getDoubleParam();
            ArrayList<PlayerTag> found = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!player.isDead() && Utilities.checkLocationWithBoundingBox(object, player, radius)) {
                    found.add(new PlayerTag(player));
                }
            }
            found.sort((pl1, pl2) -> object.compare(pl1.getLocation(), pl2.getLocation()));
            return new ListTag(found);
        });

        // <--[tag]
        // @attribute <LocationTag.find_npcs_within[<#.#>]>
        // @returns ListTag(NPCTag)
        // @group finding
        // @description
        // Returns a list of NPCs within a radius.
        // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
        //
        // @example
        // # Lists the names of all NPCs within 20 blocks of the player.
        // - narrate "Nearby NPCs: <player.location.find_npcs_within[20].parse_tag[<[parse_value].name>].comma_separated>"
        // -->
        tagProcessor.registerTag(ListTag.class, "find_npcs_within", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            double radius = attribute.getDoubleParam();
            ArrayList<NPCTag> found = new ArrayList<>();
            for (NPC npc : CitizensAPI.getNPCRegistry()) {
                if (npc.isSpawned() && Utilities.checkLocationWithBoundingBox(object, npc.getEntity(), radius)) {
                    found.add(new NPCTag(npc));
                }
            }
            found.sort((npc1, npc2) -> object.compare(npc1.getLocation(), npc2.getLocation()));
            return new ListTag(found);
        });

        tagProcessor.registerTag(ObjectTag.class, "find", (attribute, object) -> {
            if (!attribute.startsWith("within", 3) || !attribute.hasContext(3)) {
                return null;
            }
            double radius = attribute.getDoubleContext(3);

            if (attribute.startsWith("blocks", 2)) {
                BukkitImplDeprecations.locationFindEntities.warn(attribute.context);
                ArrayList<LocationTag> found = new ArrayList<>();
                List<MaterialTag> materials = new ArrayList<>();
                if (attribute.hasContext(2)) {
                    materials = attribute.contextAsType(2, ListTag.class).filter(MaterialTag.class, attribute.context);
                }
                // Avoid NPE from invalid materials
                if (materials == null) {
                    return null;
                }
                int max = Settings.blockTagsMaxBlocks();
                int index = 0;

                attribute.fulfill(2);
                Location tstart = object.getBlockLocation();
                double tstartY = tstart.getY();
                int radiusInt = (int) radius;

                fullloop:
                for (int x = -radiusInt; x <= radiusInt; x++) {
                    for (int y = -radiusInt; y <= radiusInt; y++) {
                        double newY = y + tstartY;
                        if (!Utilities.isLocationYSafe(newY, object.getWorld())) {
                            continue;
                        }
                        for (int z = -radiusInt; z <= radiusInt; z++) {
                            index++;
                            if (index > max) {
                                break fullloop;
                            }
                            if (Utilities.checkLocation(object, tstart.clone().add(x + 0.5, y + 0.5, z + 0.5), radius)) {
                                if (!materials.isEmpty()) {
                                    for (MaterialTag material : materials) {
                                        if (material.getMaterial() == new LocationTag(tstart.clone().add(x, y, z)).getBlockTypeForTag(attribute)) {
                                            found.add(new LocationTag(tstart.clone().add(x, y, z)));
                                        }
                                    }
                                }
                                else {
                                    found.add(new LocationTag(tstart.clone().add(x, y, z)));
                                }
                            }
                        }
                    }
                }
                found.sort(object::compare);
                return new ListTag(found);
            }

            // <--[tag]
            // @attribute <LocationTag.find.surface_blocks[(<material>|...)].within[<#.#>]>
            // @returns ListTag(LocationTag)
            // @group finding
            // @description
            // Returns a list of matching surface blocks within a radius.
            // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
            //
            // @example
            // # Counts grass and sand surface blocks within 10 blocks of the player.
            // - narrate "Surface blocks nearby: <player.location.find.surface_blocks[grass_block|sand].within[10].size>"
            // -->
            else if (attribute.startsWith("surface_blocks", 2)) {
                ArrayList<LocationTag> found = new ArrayList<>();
                List<MaterialTag> materials = new ArrayList<>();
                if (attribute.hasContext(2)) {
                    materials = attribute.contextAsType(2, ListTag.class).filter(MaterialTag.class, attribute.context);
                }
                // Avoid NPE from invalid materials
                if (materials == null) {
                    return null;
                }
                int max = Settings.blockTagsMaxBlocks();
                int index = 0;
                attribute.fulfill(2);
                Location blockLoc = object.getBlockLocation();
                Location loc = blockLoc.clone().add(0.5f, 0.5f, 0.5f);

                fullloop:
                for (double x = -(radius); x <= radius; x++) {
                    for (double y = -(radius); y <= radius; y++) {
                        for (double z = -(radius); z <= radius; z++) {
                            index++;
                            if (index > max) {
                                break fullloop;
                            }
                            if (Utilities.checkLocation(loc, blockLoc.clone().add(x + 0.5, y + 0.5, z + 0.5), radius)) {
                                LocationTag l = new LocationTag(blockLoc.clone().add(x, y, z));
                                if (!materials.isEmpty()) {
                                    for (MaterialTag material : materials) {
                                        if (material.getMaterial() == l.getBlockTypeForTag(attribute)) {
                                            if (new LocationTag(l.clone().add(0, 1, 0)).getBlockTypeForTag(attribute) == Material.AIR
                                                    && new LocationTag(l.clone().add(0, 2, 0)).getBlockTypeForTag(attribute) == Material.AIR
                                                    && l.getBlockTypeForTag(attribute) != Material.AIR) {
                                                found.add(new LocationTag(blockLoc.clone().add(x + 0.5, y, z + 0.5)));
                                            }
                                        }
                                    }
                                }
                                else {
                                    if (new LocationTag(l.clone().add(0, 1, 0)).getBlockTypeForTag(attribute) == Material.AIR
                                            && new LocationTag(l.clone().add(0, 2, 0)).getBlockTypeForTag(attribute) == Material.AIR
                                            && l.getBlockTypeForTag(attribute) != Material.AIR) {
                                        found.add(new LocationTag(blockLoc.clone().add(x + 0.5, y, z + 0.5)));
                                    }
                                }
                            }
                        }
                    }
                }
                found.sort(object::compare);
                return new ListTag(found);
            }

            else if (attribute.startsWith("players", 2)) {
                BukkitImplDeprecations.locationFindEntities.warn(attribute.context);
                ArrayList<PlayerTag> found = new ArrayList<>();
                attribute.fulfill(2);
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (!player.isDead() && Utilities.checkLocationWithBoundingBox(object, player, radius)) {
                        found.add(new PlayerTag(player));
                    }
                }
                found.sort((pl1, pl2) -> object.compare(pl1.getLocation(), pl2.getLocation()));
                return new ListTag(found);
            }

            else if (attribute.startsWith("npcs", 2)) {
                BukkitImplDeprecations.locationFindEntities.warn(attribute.context);
                ArrayList<NPCTag> found = new ArrayList<>();
                attribute.fulfill(2);
                for (NPC npc : CitizensAPI.getNPCRegistry()) {
                    if (npc.isSpawned() && Utilities.checkLocationWithBoundingBox(object, npc.getEntity(), radius)) {
                        found.add(new NPCTag(npc));
                    }
                }
                found.sort((npc1, npc2) -> object.compare(npc1.getLocation(), npc2.getLocation()));
                return new ListTag(found);
            }

            else if (attribute.startsWith("entities", 2)) {
                BukkitImplDeprecations.locationFindEntities.warn(attribute.context);
                ListTag ent_list = attribute.hasContext(2) ? attribute.contextAsType(2, ListTag.class) : null;
                ListTag found = new ListTag();
                attribute.fulfill(2);
                for (Entity entity : new WorldTag(object.getWorld()).getEntitiesForTag()) {
                    if (Utilities.checkLocationWithBoundingBox(object, entity, radius)) {
                        EntityTag current = new EntityTag(entity);
                        if (ent_list != null) {
                            for (String ent : ent_list) {
                                if (current.comparedTo(ent)) {
                                    found.addObject(current.getDenizenObject());
                                    break;
                                }
                            }
                        }
                        else {
                            found.addObject(current.getDenizenObject());
                        }
                    }
                }
                found.objectForms.sort((ent1, ent2) -> object.compare(((EntityFormObject) ent1).getLocation(), ((EntityFormObject) ent2).getLocation()));
                return new ListTag(found.objectForms);
            }

            // <--[tag]
            // @attribute <LocationTag.find.living_entities.within[<#.#>]>
            // @returns ListTag(EntityTag)
            // @group finding
            // @description
            // Returns a list of living entities within a radius.
            // This includes Players, mobs, NPCs, etc., but excludes dropped items, experience orbs, etc.
            // Result list is sorted by closeness (1 = closest, 2 = next closest, ... last = farthest).
            //
            // @example
            // # Counts all living entities within 20 blocks of the player.
            // - narrate "Nearby living entities: <player.location.find.living_entities.within[20].size>"
            // -->
            else if (attribute.startsWith("living_entities", 2)) {
                ListTag found = new ListTag();
                attribute.fulfill(2);
                BoundingBox box = BoundingBox.of(object, radius, radius, radius);
                for (Entity entity : new WorldTag(object.getWorld()).getPossibleEntitiesForBoundaryForTag(box)) {
                    if (entity instanceof LivingEntity
                            && Utilities.checkLocationWithBoundingBox(object, entity, radius)) {
                        found.addObject(new EntityTag(entity).getDenizenObject());
                    }
                }
                found.objectForms.sort((ent1, ent2) -> object.compare(((EntityFormObject) ent1).getLocation(), ((EntityFormObject) ent2).getLocation()));
                return new ListTag(found.objectForms);
            }

            // <--[tag]
            // @attribute <LocationTag.find.structure[<type>].within[<#.#>]>
            // @returns LocationTag
            // @deprecated Use 'LocationTag.find_structure' on 1.19+.
            // @description
            // Deprecated in favor of <@link tag LocationTag.find_structure> on 1.19+.
            // -->
            else if (attribute.startsWith("structure", 2) && attribute.hasContext(2)) {
                BukkitImplDeprecations.findStructureTags.warn(attribute.context);
                String typeName = attribute.getContext(2);
                StructureType type = StructureType.getStructureTypes().get(typeName);
                if (type == null) {
                    attribute.echoError("Invalid structure type '" + typeName + "'.");
                    return null;
                }
                attribute.fulfill(2);
                Location result = object.getWorld().locateNearestStructure(object, type, (int) radius, false);
                if (result == null) {
                    return null;
                }
                return new LocationTag(result);
            }

            // <--[tag]
            // @attribute <LocationTag.find.unexplored_structure[<type>].within[<#.#>]>
            // @returns LocationTag
            // @deprecated Use 'LocationTag.find_structure' with 'unexplored=true' on 1.19+.
            // @description
            // Deprecated in favor of <@link tag LocationTag.find_structure> with 'unexplored=true' on 1.19+.
            // -->
            else if (attribute.startsWith("unexplored_structure", 2) && attribute.hasContext(2)) {
                BukkitImplDeprecations.findStructureTags.warn(attribute.context);
                String typeName = attribute.getContext(2);
                StructureType type = StructureType.getStructureTypes().get(typeName);
                if (type == null) {
                    attribute.echoError("Invalid structure type '" + typeName + "'.");
                    return null;
                }
                attribute.fulfill(2);
                Location result = object.getWorld().locateNearestStructure(object, type, (int) radius, true);
                if (result == null) {
                    return null;
                }
                return new LocationTag(result);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.find_path[<location>]>
        // @returns ListTag(LocationTag)
        // @group finding
        // @description
        // Returns a full list of points along the path from this location to the given location.
        // Uses a max range of 100 blocks from the start.
        //
        // @example
        // # Plays flame particles along the path from the player to the world spawn.
        // - playeffect effect:flame at:<player.location.find_path[<player.world.spawn_location>]> quantity:1 offset:0
        // -->
        tagProcessor.registerTag(ListTag.class, "find_path", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag two = attribute.paramAsType(LocationTag.class);
            if (two == null) {
                return null;
            }
            List<LocationTag> locs = PathFinder.getPath(object, two);
            ListTag list = new ListTag();
            for (LocationTag loc : locs) {
                list.addObject(loc);
            }
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.format[<format>]>
        // @returns ElementTag
        // @group identity
        // @description
        // Formats a LocationTag according to a specified format input.
        // You can request x, y, z, yaw, or pitch as full "f", short "s", or block "b" format.
        // eg "fx" for "full X coordinate" (like 1.051234), "syaw" for "short yaw" (like 1.03), or "bz" for "block Z coordinate" (like 1).
        // "world" is also available to get the world name.
        // If "$" is in the format, only codes prefixed with "$" will be replaced, eg "$bx but not bx" will become "5 but not bx" (allowing the safe use of unpredictable text inside the format block).
        // @example
        // # This example does a simple format, like "1, 2, 3".
        // - narrate "You are at <player.location.format[bx, by, bz]>"
        // @example
        // # This example adds colors, uses the "$" prefix to be safe from bugs, and formats like "You are at y = 32 in Space".
        // - narrate "<&[base]>You are at <player.location.format[y = <&[emphasis]>$by <&[base]>in <&[emphasis]>$world]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, ElementTag.class, "format", (attribute, object, formatElem) -> {
            String format = formatElem.asString();
            String prefix = format.contains("$") ? "$" : "";
            format = format.replace(prefix + "world", object.getWorldName() == null ? "" : object.getWorldName());
            format = object.formatHelper(format, prefix + "b", (d) -> String.valueOf((long) Math.floor(d)));
            format = object.formatHelper(format, prefix + "f", CoreUtilities::doubleToString);
            format = object.formatHelper(format, prefix + "s", (d) -> CoreUtilities.doubleToString(Math.round(d * 100) / 100.0));
            return new ElementTag(format, true);
        });

        // <--[tag]
        // @attribute <LocationTag.formatted>
        // @returns ElementTag
        // @group identity
        // @description
        // Returns the formatted version of the LocationTag.
        // In the format: X 'x.x', Y 'y.y', Z 'z.z', in world 'world'
        // For example: X '1.0', Y '2.0', Z '3.0', in world 'world_nether'
        //
        // @example
        // # Narrates the player's current location in a human-readable format.
        // - narrate "You are at <player.location.formatted>."
        // -->
        tagProcessor.registerTag(ElementTag.class, "formatted", (attribute, object) -> {
            // <--[tag]
            // @attribute <LocationTag.formatted.citizens>
            // @returns ElementTag
            // @group identity
            // @description
            // Returns the location formatted for a Citizens command.
            // In the format: x.x:y.y:z.z:world
            // For example: 1.0:2.0:3.0:world_nether
            //
            // @example
            // # Narrates the player's current location formatted for a Citizens command.
            // - narrate <player.location.formatted.citizens>
            // -->
            if (attribute.startsWith("citizens", 2)) {
                attribute.fulfill(1);
                return new ElementTag(object.getX() + ":" + object.getY() + ":" + object.getZ() + ":" + object.getWorldName());
            }
            return new ElementTag("X '" + object.getX()
                    + "', Y '" + object.getY()
                    + "', Z '" + object.getZ()
                    + "', in world '" + object.getWorldName() + "'");
        });

        // <--[tag]
        // @attribute <LocationTag.chunk>
        // @returns ChunkTag
        // @group identity
        // @description
        // Returns the chunk that this location belongs to.
        //
        // @example
        // # Narrates the chunk containing the player's current location.
        // - narrate "Current chunk: <player.location.chunk>"
        // -->
        tagProcessor.registerTag(ChunkTag.class, "chunk", (attribute, object) -> {
            return new ChunkTag(object);
        }, "get_chunk");

        // <--[tag]
        // @attribute <LocationTag.raw>
        // @returns ElementTag
        // @group identity
        // @description
        // Returns the raw representation of this location, without any note name.
        //
        // @example
        // # Narrates the raw coordinate string of a location without any note name.
        // - narrate <player.location.raw>
        // -->
        tagProcessor.registerTag(ElementTag.class, "raw", (attribute, object) -> {
            return new ElementTag(object.identifyRaw());
        });

        // <--[tag]
        // @attribute <LocationTag.world>
        // @returns WorldTag
        // @group identity
        // @description
        // Returns the world that the location is in.
        //
        // @example
        // # Narrates the name of the world at the player's current location.
        // - narrate "World: <player.location.world.name>"
        // -->
        tagProcessor.registerTag(WorldTag.class, "world", (attribute, object) -> {
            return object.getWorldName() == null ? null : new WorldTag(object.getWorldName());
        });

        // <--[tag]
        // @attribute <LocationTag.with_yaw[<number>]>
        // @returns LocationTag
        // @group identity
        // @description
        // Returns a copy of the location with a changed yaw value.
        //
        // @example
        // # Teleports the player to their current location facing due south (yaw 0).
        // - teleport <player> <player.location.with_yaw[0]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "with_yaw", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag output = object.clone();
            output.setYaw((float) attribute.getDoubleParam());
            return output;
        });

        // <--[tag]
        // @attribute <LocationTag.with_pitch[<number>]>
        // @returns LocationTag
        // @group identity
        // @description
        // Returns a copy of the location with a changed pitch value.
        //
        // @example
        // # Teleports the player to their current location looking straight ahead (pitch 0).
        // - teleport <player> <player.location.with_pitch[0]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "with_pitch", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag output = object.clone();
            output.setPitch((float) attribute.getDoubleParam());
            return output;
        });

        // <--[tag]
        // @attribute <LocationTag.with_world[<world>]>
        // @returns LocationTag
        // @group identity
        // @description
        // Returns a copy of the location with a changed world value.
        //
        // @example
        // # Narrates a copy of the player's location moved into the main world.
        // - narrate <player.location.with_world[<world[world]>]>
        // -->
        tagProcessor.registerTag(LocationTag.class, "with_world", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag output = object.clone();
            WorldTag world = attribute.paramAsType(WorldTag.class);
            output.setWorld(world.getWorld());
            return output;
        });

        // <--[tag]
        // @attribute <LocationTag.note_name>
        // @returns ElementTag
        // @group identity
        // @description
        // Gets the name of a noted LocationTag. If the location isn't noted, this is null.
        //
        // @example
        // # Narrates the note name of the player's current location if it is noted.
        // - narrate "Note name: <player.location.note_name.if_null[none]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "note_name", (attribute, object) -> {
            String noteName = NoteManager.getSavedId((object));
            if (noteName == null) {
                return null;
            }
            return new ElementTag(noteName);
        }, "notable_name");

        // <--[tag]
        // @attribute <LocationTag.vector_to_face>
        // @returns ElementTag
        // @description
        // Returns the name of the BlockFace represented by a normal vector.
        // Result can be any of the following:
        // NORTH, EAST, SOUTH, WEST, UP, DOWN, NORTH_EAST, NORTH_WEST, SOUTH_EAST, SOUTH_WEST,
        // WEST_NORTH_WEST, NORTH_NORTH_WEST, NORTH_NORTH_EAST, EAST_NORTH_EAST, EAST_SOUTH_EAST,
        // SOUTH_SOUTH_EAST, SOUTH_SOUTH_WEST, WEST_SOUTH_WEST, SELF
        //
        // @example
        // # Narrates the block face corresponding to an upward unit vector.
        // - narrate "Face: <location[0,1,0].vector_to_face>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "vector_to_face", (attribute, object) -> {
            BlockFace face = Utilities.faceFor(object.toVector());
            if (face != null) {
                return new ElementTag(face);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.distance_squared[<location>]>
        // @returns ElementTag(Decimal)
        // @group math
        // @description
        // Returns the distance between 2 locations, squared.
        //
        // @example
        // # Checks if the player is within 10 blocks (squared distance <= 100) of the origin.
        // - if <player.location.distance_squared[<location[0,64,0,world]>]> <= 100:
        //     - narrate "You are near the origin!"
        // -->
        tagProcessor.registerTag(ElementTag.class, "distance_squared", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag toLocation = attribute.paramAsTypeIfMatches(LocationTag.class, LocationTag::matches);
            if (toLocation != null) {
                if (object.getWorldName() == null || toLocation.getWorldName() == null) {
                    return new ElementTag(object.toVector().distanceSquared(toLocation.toVector()));
                }
                if (!object.getWorldName().equalsIgnoreCase(toLocation.getWorldName())) {
                    attribute.echoError("Can't measure distance between two different worlds!");
                    return null;
                }
                return new ElementTag(object.distanceSquared(toLocation));
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.distance[<location>]>
        // @returns ElementTag(Decimal)
        // @group math
        // @description
        // Returns the distance between 2 locations.
        //
        // @example
        // # Narrates the distance in blocks between the player and the world spawn.
        // - narrate "Distance to spawn: <player.location.distance[<player.world.spawn_location>].round>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "distance", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            LocationTag toLocation = attribute.paramAsTypeIfMatches(LocationTag.class, LocationTag::matches);
            if (toLocation != null) {

                // <--[tag]
                // @attribute <LocationTag.distance[<location>].horizontal>
                // @returns ElementTag(Decimal)
                // @group math
                // @description
                // Returns the horizontal (X/Z) distance between 2 locations in the same world.
                //
                // @example
                // # Narrates the horizontal distance between the player and the world spawn.
                // - narrate "Horizontal distance: <player.location.distance[<player.world.spawn_location>].horizontal.round>"
                // -->
                // <--[tag]
                // @attribute <LocationTag.distance[<location>].horizontal.multiworld>
                // @returns ElementTag(Decimal)
                // @group math
                // @description
                // Returns the horizontal (X/Z) distance between 2 locations, ignoring whether they are in different worlds.
                //
                // @example
                // # Narrates the horizontal distance between two locations regardless of world.
                // - narrate "Horizontal distance: <location[0,64,0,world].distance[<location[30,100,40,world_nether]>].horizontal.multiworld>"
                // -->
                if (attribute.startsWith("horizontal", 2)) {
                    if (attribute.startsWith("multiworld", 3)) {
                        attribute.fulfill(2);
                        double dx = object.getX() - toLocation.getX();
                        double dz = object.getZ() - toLocation.getZ();
                        return new ElementTag(Math.sqrt(dx * dx + dz * dz));
                    }
                    attribute.fulfill(1);
                    if (object.getWorldName() != null && toLocation.getWorldName() != null && !object.getWorldName().equalsIgnoreCase(toLocation.getWorldName())) {
                        attribute.echoError("Can't measure distance between two different worlds!");
                        return null;
                    }
                    double dx = object.getX() - toLocation.getX();
                    double dz = object.getZ() - toLocation.getZ();
                    return new ElementTag(Math.sqrt(dx * dx + dz * dz));
                }

                // <--[tag]
                // @attribute <LocationTag.distance[<location>].vertical>
                // @returns ElementTag(Decimal)
                // @group math
                // @description
                // Returns the vertical (Y) distance between 2 locations in the same world.
                //
                // @example
                // # Narrates the vertical distance between the player and the world spawn.
                // - narrate "Vertical distance: <player.location.distance[<player.world.spawn_location>].vertical.round>"
                // -->
                // <--[tag]
                // @attribute <LocationTag.distance[<location>].vertical.multiworld>
                // @returns ElementTag(Decimal)
                // @group math
                // @description
                // Returns the vertical (Y) distance between 2 locations, ignoring whether they are in different worlds.
                //
                // @example
                // # Narrates the vertical distance between two locations regardless of world.
                // - narrate "Vertical distance: <location[0,64,0,world].distance[<location[0,100,0,world_nether]>].vertical.multiworld>"
                // -->
                else if (attribute.startsWith("vertical", 2)) {
                    if (attribute.startsWith("multiworld", 3)) {
                        attribute.fulfill(2);
                        return new ElementTag(Math.abs(object.getY() - toLocation.getY()));
                    }
                    attribute.fulfill(1);
                    if (object.getWorldName() != null && toLocation.getWorldName() != null && !object.getWorldName().equalsIgnoreCase(toLocation.getWorldName())) {
                        attribute.echoError("Can't measure distance between two different worlds!");
                        return null;
                    }
                    return new ElementTag(Math.abs(object.getY() - toLocation.getY()));
                }

                if (object.getWorldName() == null || toLocation.getWorldName() == null) {
                    return new ElementTag(object.toVector().distance(toLocation.toVector()));
                }

                if (!object.getWorldName().equalsIgnoreCase(toLocation.getWorldName())) {
                    attribute.echoError("Can't measure distance between two different worlds!");
                    return null;
                }
                return new ElementTag(object.distance(toLocation));
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.is_within_border>
        // @returns ElementTag(Boolean)
        // @group world
        // @description
        // Returns whether the location is within the world border.
        //
        // @example
        // # Checks whether the player's current location is inside the world border.
        // - if <player.location.is_within_border>:
        //     - narrate "You are safely inside the world border."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_within_border", (attribute, object) -> {
            World world = object.getWorld();
            if (world == null) {
                return null;
            }
            return new ElementTag(world.getWorldBorder().isInside(object));
        });

        // <--[tag]
        // @attribute <LocationTag.is_within[<area>]>
        // @returns ElementTag(Boolean)
        // @group areas
        // @description
        // Returns whether the location is within the specified area (cuboid, ellipsoid, polygon, ...).
        //
        // @example
        // # Checks whether the player is inside a specific cuboid area.
        // - if <player.location.is_within[<cuboid[world,0,64,0,10,74,10]>]>:
        //     - narrate "You are inside the region."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_within", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            EllipsoidTag ellipsoid = attribute.paramAsTypeIfMatches(EllipsoidTag.class, EllipsoidTag::matches);
            if (ellipsoid != null) {
                return new ElementTag(ellipsoid.contains(object));
            }
            PolygonTag polygon = attribute.paramAsTypeIfMatches(PolygonTag.class, PolygonTag::matches);
            if (polygon != null) {
                return new ElementTag(polygon.doesContainLocation(object));
            }
            CuboidTag cuboid = attribute.paramAsType(CuboidTag.class);
            if (cuboid != null) {
                return new ElementTag(cuboid.isInsideCuboid(object));
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.to_ellipsoid[<size>]>
        // @returns EllipsoidTag
        // @group areas
        // @description
        // Returns an ellipsoid centered at this location with the specified size.
        // Size input is a vector of x,y,z size.
        //
        // @example
        // # Creates an ellipsoid centered on the player with a radius of 5 blocks on each axis.
        // - narrate "Ellipsoid: <player.location.to_ellipsoid[5,5,5]>"
        // -->
        tagProcessor.registerTag(EllipsoidTag.class, "to_ellipsoid", (attribute, object) -> {
            if (!attribute.hasParam()) {
                attribute.echoError("to_ellipsoid[...] tag must have input.");
                return null;
            }
            return new EllipsoidTag(object.clone(), attribute.getParamObject().asType(LocationTag.class, attribute.context));
        });

        // <--[tag]
        // @attribute <LocationTag.to_cuboid[<location>]>
        // @returns CuboidTag
        // @group areas
        // @description
        // Returns a cuboid from this location to the specified location.
        //
        // @example
        // # Creates a cuboid from the player's location to 10 blocks above and narrates its volume.
        // - narrate "Volume: <player.location.to_cuboid[<player.location.above[10]>].volume>"
        // -->
        tagProcessor.registerTag(CuboidTag.class, "to_cuboid", (attribute, object) -> {
            if (!attribute.hasParam()) {
                attribute.echoError("to_cuboid[...] tag must have input.");
                return null;
            }
            return new CuboidTag(object.clone(), attribute.getParamObject().asType(LocationTag.class, attribute.context));
        });

        // <--[tag]
        // @attribute <LocationTag.biome>
        // @mechanism LocationTag.biome
        // @returns BiomeTag
        // @group world
        // @description
        // Returns the biome at the location.
        //
        // @example
        // # Narrates the name of the biome at the player's current location.
        // - narrate "Current biome: <player.location.biome.name>"
        // -->
        tagProcessor.registerTag(ObjectTag.class, "biome", (attribute, object) -> {
            BiomeNMS biome = object.getBiomeForTag(attribute);
            return biome != null ? new BiomeTag(biome) : null;
        });

        // <--[tag]
        // @attribute <LocationTag.areas[(<matcher>)]>
        // @returns ListTag(AreaObject)
        // @group areas
        // @description
        // Returns a ListTag of all noted areas that include this location.
        // Optionally, specify a matcher to only include areas that match the given AreaObject matcher text.
        // @example
        // # This example shows all areas at the player's location.
        // - narrate "You are inside: <player.location.areas.parse[note_name].formatted>"
        // @example
        // # This example finds which "Town" area the player is in.
        // - narrate "You are inside the town of <player.location.areas[town_*].first.flag[town_name].if_null[Nowhere!]>"
        // -->
        tagProcessor.registerTag(ListTag.class, "areas", (attribute, object) -> {
            String matcher = attribute.getParam();
            ListTag list = new ListTag();
            NotedAreaTracker.forEachAreaThatContains(object, (area) -> {
                if (matcher == null || area.tryAdvancedMatcher(matcher, attribute.context)) {
                    list.addObject(area);
                }
            });
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.cuboids[(<matcher>)]>
        // @returns ListTag(CuboidTag)
        // @group areas
        // @description
        // Returns a ListTag of all noted CuboidTags that include this location.
        // Optionally, specify a matcher to only include areas that match the given AreaObject matcher text.
        //
        // @example
        // # Narrates the count of noted cuboids that contain the player's current location.
        // - narrate "Cuboids here: <player.location.cuboids.size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "cuboids", (attribute, object) -> {
            String matcher = attribute.getParam();
            ListTag list = new ListTag();
            NotedAreaTracker.forEachAreaThatContains(object, (area) -> {
                if (area instanceof CuboidTag) {
                    if (matcher == null || area.tryAdvancedMatcher(matcher, attribute.context)) {
                        list.addObject(area);
                    }
                }
            });
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.ellipsoids[(<matcher>)]>
        // @returns ListTag(EllipsoidTag)
        // @group areas
        // @description
        // Returns a ListTag of all noted EllipsoidTags that include this location.
        // Optionally, specify a matcher to only include areas that match the given AreaObject matcher text.
        //
        // @example
        // # Narrates the count of noted ellipsoids that contain the player's current location.
        // - narrate "Ellipsoids here: <player.location.ellipsoids.size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "ellipsoids", (attribute, object) -> {
            String matcher = attribute.getParam();
            ListTag list = new ListTag();
            NotedAreaTracker.forEachAreaThatContains(object, (area) -> {
                if (area instanceof EllipsoidTag) {
                    if (matcher == null || area.tryAdvancedMatcher(matcher, attribute.context)) {
                        list.addObject(area);
                    }
                }
            });
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.polygons[(<matcher>)]>
        // @returns ListTag(PolygonTag)
        // @group areas
        // @description
        // Returns a ListTag of all noted PolygonTags that include this location.
        // Optionally, specify a matcher to only include areas that match the given AreaObject matcher text.
        //
        // @example
        // # Narrates the count of noted polygons that contain the player's current location.
        // - narrate "Polygons here: <player.location.polygons.size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "polygons", (attribute, object) -> {
            String matcher = attribute.getParam();
            ListTag list = new ListTag();
            NotedAreaTracker.forEachAreaThatContains(object, (area) -> {
                if (area instanceof PolygonTag) {
                    if (matcher == null || area.tryAdvancedMatcher(matcher, attribute.context)) {
                        list.addObject(area);
                    }
                }
            });
            return list;
        });

        // <--[tag]
        // @attribute <LocationTag.is_liquid>
        // @returns ElementTag(Boolean)
        // @group world
        // @description
        // Returns whether the block at the location is a liquid.
        //
        // @example
        // # Checks whether the block at the player's feet is a liquid.
        // - if <player.location.is_liquid>:
        //     - narrate "You are standing in a liquid!"
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_liquid", (attribute, object) -> {
            Block b = object.getBlockForTag(attribute);
            if (b != null) {
                try {
                    NMSHandler.chunkHelper.changeChunkServerThread(object.getWorld());
                    return new ElementTag(b.isLiquid());
                }
                finally {
                    NMSHandler.chunkHelper.restoreServerThread(object.getWorld());
                }
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.light>
        // @returns ElementTag(Number)
        // @group world
        // @description
        // Returns the total amount of light on the location.
        //
        // @example
        // # Narrates the total light level at the player's current location.
        // - narrate "Light level: <player.location.light>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "light", (attribute, object) -> {
            Block b = object.getBlockForTag(attribute);
            if (b != null) {
                try {
                    NMSHandler.chunkHelper.changeChunkServerThread(object.getWorld());

                    // <--[tag]
                    // @attribute <LocationTag.light.blocks>
                    // @returns ElementTag(Number)
                    // @group world
                    // @description
                    // Returns the amount of light from light blocks that is
                    // on the location.
                    //
                    // @example
                    // # Narrates the block light level at the player's current location.
                    // - narrate "Block light: <player.location.light.blocks>"
                    // -->
                    if (attribute.startsWith("blocks", 2)) {
                        attribute.fulfill(1);
                        return new ElementTag(object.getBlockForTag(attribute).getLightFromBlocks());
                    }

                    // <--[tag]
                    // @attribute <LocationTag.light.sky>
                    // @returns ElementTag(Number)
                    // @group world
                    // @description
                    // Returns the amount of light from the sky that is
                    // on the location.
                    //
                    // @example
                    // # Narrates the sky light level at the player's current location.
                    // - narrate "Sky light: <player.location.light.sky>"
                    // -->
                    if (attribute.startsWith("sky", 2)) {
                        attribute.fulfill(1);
                        return new ElementTag(object.getBlockForTag(attribute).getLightFromSky());
                    }
                    return new ElementTag(object.getBlockForTag(attribute).getLightLevel());
                }
                finally {
                    NMSHandler.chunkHelper.restoreServerThread(object.getWorld());
                }
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.power>
        // @returns ElementTag(Number)
        // @group world
        // @description
        // Returns the current redstone power level of a block.
        //
        // @example
        // # Narrates the redstone power level of the block beneath the player.
        // - narrate "Redstone power: <player.location.below.power>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "power", (attribute, object) -> {
            Block b = object.getBlockForTag(attribute);
            if (b != null) {
                try {
                    NMSHandler.chunkHelper.changeChunkServerThread(object.getWorld());
                    return new ElementTag(object.getBlockForTag(attribute).getBlockPower());
                }
                finally {
                    NMSHandler.chunkHelper.restoreServerThread(object.getWorld());
                }
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.lectern_page>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.lectern_page
        // @group world
        // @deprecated Use 'LocationTag.page'
        // @description
        // Deprecated in favor of <@link tag LocationTag.page>.
        // -->
        tagProcessor.registerTag(ElementTag.class, "lectern_page", (attribute, object) -> {
            BukkitImplDeprecations.lecternPage.warn(attribute.context);
            BlockState state = object.getBlockStateForTag(attribute);
            if (state instanceof Lectern lectern) {
                return new ElementTag(lectern.getPage());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.page>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.page
        // @group world
        // @description
        // Returns the current page on display in the book on this Lectern block.
        //
        // @example
        // # Narrates the current page number displayed on the lectern the player is looking at.
        // - narrate "Lectern page: <player.cursor_on.page>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "page", (attribute, object) -> {
            if (object.getBlockState() instanceof Lectern lectern) {
                return new ElementTag(lectern.getPage() + 1);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.has_loot_table>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.clear_loot_table
        // @group world
        // @description
        // Returns an element indicating whether the chest at this location has a loot-table set.
        //
        // @example
        // # Checks whether the container the player is looking at has a loot table set.
        // - if <player.cursor_on.has_loot_table>:
        //     - narrate "This container has a loot table."
        // -->
        tagProcessor.registerTag(ElementTag.class, "has_loot_table", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (state instanceof Lootable) {
                return new ElementTag(((Lootable) state).getLootTable() != null);
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.loot_table_id>
        // @returns ElementTag
        // @mechanism LocationTag.loot_table_id
        // @group world
        // @description
        // Returns an element indicating the minecraft key for the loot-table for the chest at this location (if any).
        //
        // @example
        // # Narrates the loot table ID of the container the player is looking at.
        // - narrate "Loot table: <player.cursor_on.loot_table_id.if_null[none]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "loot_table_id", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (state instanceof Lootable) {
                LootTable table = ((Lootable) state).getLootTable();
                if (table != null) {
                    return new ElementTag(table.getKey().toString());
                }
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.tree_distance>
        // @returns ElementTag(Number)
        // @group world
        // @deprecated Use MaterialTag.distance
        // @description
        // Deprecated in favor of <@link tag MaterialTag.distance>
        // Used like <[location].material.distance>
        // -->
        tagProcessor.registerTag(ElementTag.class, "tree_distance", (attribute, object) -> {
            BukkitImplDeprecations.locationDistanceTag.warn(attribute.context);
            BlockData block = object.getBlockDataForTag(attribute);
            if (block == null) {
                return null;
            }
            MaterialTag material = new MaterialTag(block);
            if (MaterialDistance.describes(material)) {
                return new ElementTag(MaterialDistance.getFrom(material).getDistance());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.command_block_name>
        // @returns ElementTag
        // @mechanism LocationTag.command_block_name
        // @group world
        // @description
        // Returns the name a command block is set to.
        //
        // @example
        // # Narrates the custom name of the command block the player is looking at.
        // - narrate "Command block name: <player.cursor_on.command_block_name>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "command_block_name", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CommandBlock cmdBlock)) {
                return null;
            }
            return new ElementTag(cmdBlock.getName());
        });

        // <--[tag]
        // @attribute <LocationTag.command_block>
        // @returns ElementTag
        // @mechanism LocationTag.command_block
        // @group world
        // @description
        // Returns the command a command block is set to.
        //
        // @example
        // # Narrates the command stored in the command block the player is looking at.
        // - narrate "Command: <player.cursor_on.command_block>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "command_block", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof CommandBlock cmdBlock)) {
                return null;
            }
            return new ElementTag(cmdBlock.getCommand());
        });

        // <--[tag]
        // @attribute <LocationTag.brewing_time>
        // @returns DurationTag
        // @mechanism LocationTag.brewing_time
        // @group world
        // @description
        // Returns the brewing time a brewing stand has left.
        //
        // @example
        // # Narrates the remaining brewing time of the brewing stand the player is looking at.
        // - narrate "Brewing time left: <player.cursor_on.brewing_time>"
        // -->
        tagProcessor.registerTag(DurationTag.class, "brewing_time", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof BrewingStand stand)) {
                return null;
            }
            return new DurationTag((long) stand.getBrewingTime());
        });

        // <--[tag]
        // @attribute <LocationTag.brewing_fuel_level>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.brewing_fuel_level
        // @group world
        // @description
        // Returns the level of fuel a brewing stand has. Each unit of fuel can power one brewing operation.
        //
        // @example
        // # Narrates the remaining fuel level of the brewing stand the player is looking at.
        // - narrate "Brewing fuel: <player.cursor_on.brewing_fuel_level>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "brewing_fuel_level", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof BrewingStand stand)) {
                return null;
            }
            return new ElementTag(stand.getFuelLevel());
        });

        // <--[tag]
        // @attribute <LocationTag.furnace_burn_duration>
        // @returns DurationTag
        // @mechanism LocationTag.furnace_burn_duration
        // @group world
        // @description
        // Returns the burn time a furnace has left.
        //
        // @example
        // # Narrates the remaining fuel burn duration of the furnace the player is looking at.
        // - narrate "Burn time left: <player.cursor_on.furnace_burn_duration>"
        // -->
        tagProcessor.registerTag(DurationTag.class, "furnace_burn_duration", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Furnace furnace)) {
                return null;
            }
            return new DurationTag((long) furnace.getBurnTime());
        });
        tagProcessor.registerTag(ElementTag.class, "furnace_burn_time", (attribute, object) -> {
            BukkitImplDeprecations.furnaceTimeTags.warn(attribute.context);
            if (!(object.getBlockStateForTag(attribute) instanceof Furnace furnace)) {
                return null;
            }
            return new ElementTag(furnace.getBurnTime());
        });

        // <--[tag]
        // @attribute <LocationTag.furnace_cook_duration>
        // @returns DurationTag
        // @mechanism LocationTag.furnace_cook_duration
        // @group world
        // @description
        // Returns the cook time a furnace has been cooking its current item for.
        //
        // @example
        // # Narrates how long the furnace the player is looking at has been cooking its current item.
        // - narrate "Cook time: <player.cursor_on.furnace_cook_duration>"
        // -->
        tagProcessor.registerTag(DurationTag.class, "furnace_cook_duration", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Furnace furnace)) {
                return null;
            }
            return new DurationTag((long) furnace.getCookTime());
        });
        tagProcessor.registerTag(ElementTag.class, "furnace_cook_time", (attribute, object) -> {
            BukkitImplDeprecations.furnaceTimeTags.warn(attribute.context);
            if (!(object.getBlockStateForTag(attribute) instanceof Furnace furnace)) {
                return null;
            }
            return new ElementTag(furnace.getCookTime());
        });

        // <--[tag]
        // @attribute <LocationTag.furnace_cook_duration_total>
        // @returns DurationTag
        // @mechanism LocationTag.furnace_cook_duration_total
        // @group world
        // @description
        // Returns the total cook time a furnace has left.
        //
        // @example
        // # Narrates the total cook duration required for the furnace the player is looking at.
        // - narrate "Total cook time: <player.cursor_on.furnace_cook_duration_total>"
        // -->
        tagProcessor.registerTag(DurationTag.class, "furnace_cook_duration_total", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Furnace furnace)) {
                return null;
            }
            return new DurationTag((long) furnace.getCookTimeTotal());
        });
        tagProcessor.registerTag(ElementTag.class, "furnace_cook_time_total", (attribute, object) -> {
            BukkitImplDeprecations.furnaceTimeTags.warn(attribute.context);
            if (!(object.getBlockStateForTag(attribute) instanceof Furnace furnace)) {
                return null;
            }
            return new ElementTag(furnace.getCookTimeTotal());
        });

        // <--[tag]
        // @attribute <LocationTag.beacon_tier>
        // @returns ElementTag(Number)
        // @group world
        // @description
        // Returns the tier level of a beacon pyramid (0-4).
        //
        // @example
        // # Narrates the pyramid tier level (0-4) of the beacon the player is looking at.
        // - narrate "Beacon tier: <player.cursor_on.beacon_tier>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "beacon_tier", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Beacon beacon)) {
                return null;
            }
            return new ElementTag(beacon.getTier());
        });

        // <--[tag]
        // @attribute <LocationTag.beacon_primary_effect>
        // @returns ElementTag
        // @mechanism LocationTag.beacon_primary_effect
        // @group world
        // @description
        // Returns the primary effect of the beacon. The return is simply a potion effect type name.
        //
        // @example
        // # Narrates the primary potion effect of the beacon the player is looking at.
        // - narrate "Primary effect: <player.cursor_on.beacon_primary_effect.if_null[none]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "beacon_primary_effect", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Beacon beacon)) {
                return null;
            }
            PotionEffect effect = beacon.getPrimaryEffect();
            if (effect == null) {
                return null;
            }
            return new ElementTag(effect.getType().getName());
        });

        // <--[tag]
        // @attribute <LocationTag.beacon_secondary_effect>
        // @returns ElementTag
        // @mechanism LocationTag.beacon_secondary_effect
        // @group world
        // @description
        // Returns the secondary effect of the beacon. The return is simply a potion effect type name.
        //
        // @example
        // # Narrates the secondary potion effect of the beacon the player is looking at.
        // - narrate "Secondary effect: <player.cursor_on.beacon_secondary_effect.if_null[none]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "beacon_secondary_effect", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Beacon beacon)) {
                return null;
            }
            PotionEffect effect = beacon.getSecondaryEffect();
            if (effect == null) {
                return null;
            }
            return new ElementTag(effect.getType().getName());
        });

        // <--[tag]
        // @attribute <LocationTag.attached_to>
        // @returns LocationTag
        // @group world
        // @description
        // Returns the block this block is attached to.
        // (For buttons, levers, signs, torches, etc).
        //
        // @example
        // # Narrates the location of the block that the targeted block is attached to.
        // - narrate "Attached to: <player.cursor_on.attached_to.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "attached_to", (attribute, object) -> {
            BlockFace face = BlockFace.SELF;
            BlockData block = object.getBlockDataForTag(attribute);
            if (block == null) {
                return null;
            }
            MaterialTag material = new MaterialTag(block);
            if (material.getMaterial() == Material.TORCH || material.getMaterial() == Material.REDSTONE_TORCH || material.getMaterial() == Material.SOUL_TORCH) {
                face = BlockFace.DOWN;
            }
            else if (material.getMaterial() == Material.WALL_TORCH || material.getMaterial() == Material.REDSTONE_WALL_TORCH || material.getMaterial() == Material.SOUL_WALL_TORCH) {
                face = ((Directional) material.getModernData()).getFacing().getOppositeFace();
            }
            else if (MaterialAttachmentFace.describes(material)) {
                face = new MaterialAttachmentFace(material).getAttachedTo();
            }
            else if (material.hasModernData() && material.getModernData() instanceof org.bukkit.block.data.type.WallSign) {
                face = ((org.bukkit.block.data.type.WallSign) material.getModernData()).getFacing().getOppositeFace();
            }
            else {
                BlockState state = object.getBlockStateForTag(attribute);
                if (state != null) {
                    MaterialData data = state.getData();
                    if (data instanceof Attachable) {
                        face = ((Attachable) data).getAttachedFace();
                    }
                }
            }
            if (face != BlockFace.SELF) {
                Block relBlock = object.getBlockForTag(attribute);
                if (relBlock == null) {
                    return null;
                }
                return new LocationTag(relBlock.getRelative(face).getLocation());
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.other_block>
        // @returns LocationTag
        // @group world
        // @description
        // If the location is part of a double-block structure (double chests, double plants, doors, beds, etc),
        // returns the location of the other block in the double-block structure.
        //
        // @example
        // # Narrates the location of the other half of a double-block structure the player is looking at.
        // - narrate "Other half: <player.cursor_on.other_block.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "other_block", (attribute, object) -> {
            BlockData b = object.getBlockDataForTag(attribute);
            if (b == null) {
                return null;
            }
            MaterialTag material = new MaterialTag(b);
            if (MaterialHalf.describes(material)) {
                Vector vec = MaterialHalf.getFrom(material).getRelativeBlockVector();
                if (vec != null) {
                    return new LocationTag(object.clone().add(vec));
                }
            }
            attribute.echoError("Block of type " + b.getMaterial().name() + " isn't supported by other_block.");
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.custom_name>
        // @returns ElementTag
        // @mechanism LocationTag.custom_name
        // @group world
        // @description
        // Returns the custom name of this block.
        // Only works for nameable blocks, such as chests and dispensers.
        //
        // @example
        // # Narrates the custom name of the container block the player is looking at.
        // - narrate "Custom name: <player.cursor_on.custom_name>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "custom_name", (attribute, object) -> {
            if (object.getBlockStateForTag(attribute) instanceof Nameable) {
                return new ElementTag(PaperAPITools.instance.getCustomName((Nameable) object.getBlockStateForTag(attribute)));
            }
            return null;
        });

        // <--[tag]
        // @attribute <LocationTag.local_difficulty>
        // @returns ElementTag(Decimal)
        // @group world
        // @description
        // Returns the local difficulty (damage scaler) at the location.
        // This is based internally on multiple factors, including <@link tag ChunkTag.inhabited_time> and <@link tag WorldTag.difficulty>.
        //
        // @example
        // # Narrates the regional local difficulty at the player's current location.
        // - narrate "Local difficulty: <player.location.local_difficulty>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "local_difficulty", (attribute, object) -> {
            return new ElementTag(NMSHandler.worldHelper.getLocalDifficulty(object));
        });

        // <--[tag]
        // @attribute <LocationTag.jukebox_record>
        // @returns ItemTag
        // @mechanism LocationTag.jukebox_record
        // @group world
        // @description
        // Returns the record item currently inside the jukebox.
        // If there's no record, will return air.
        //
        // @example
        // # Narrates the material name of the music disc inside the targeted jukebox.
        // - narrate "Record: <player.cursor_on.jukebox_record.material.name>"
        // -->
        tagProcessor.registerTag(ItemTag.class, "jukebox_record", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof Jukebox)) {
                attribute.echoError("'jukebox_record' tag is only valid for jukebox blocks.");
                return null;
            }

            return new ItemTag(((Jukebox) state).getRecord());
        });

        // <--[tag]
        // @attribute <LocationTag.jukebox_is_playing>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.jukebox_play
        // @group world
        // @description
        // Returns whether the jukebox is currently playing a song.
        //
        // @example
        // # Checks whether the targeted jukebox is currently playing a music disc.
        // - if <player.cursor_on.jukebox_is_playing>:
        //     - narrate "The jukebox is currently playing."
        // -->
        tagProcessor.registerTag(ElementTag.class, "jukebox_is_playing", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof Jukebox)) {
                attribute.echoError("'jukebox_is_playing' tag is only valid for jukebox blocks.");
                return null;
            }

            return new ElementTag(((Jukebox) state).isPlaying());
        });

        // <--[tag]
        // @attribute <LocationTag.age>
        // @returns DurationTag
        // @mechanism LocationTag.age
        // @group world
        // @description
        // Returns the age of an end gateway.
        //
        // @example
        // # Narrates the age of the end gateway block the player is looking at.
        // - narrate "Gateway age: <player.cursor_on.age>"
        // -->
        tagProcessor.registerTag(DurationTag.class, "age", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof EndGateway)) {
                attribute.echoError("'age' tag is only valid for end_gateway blocks.");
                return null;
            }

            return new DurationTag(((EndGateway) state).getAge());
        });

        // <--[tag]
        // @attribute <LocationTag.is_exact_teleport>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.is_exact_teleport
        // @group world
        // @description
        // Returns whether an end gateway is 'exact teleport' - if false, the destination will be randomly chosen *near* the destination.
        //
        // @example
        // # Checks whether the targeted end gateway teleports entities to its exact exit location.
        // - if <player.cursor_on.is_exact_teleport>:
        //     - narrate "This end gateway uses exact teleportation."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_exact_teleport", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof EndGateway)) {
                attribute.echoError("'is_exact_teleport' tag is only valid for end_gateway blocks.");
                return null;
            }

            return new ElementTag(((EndGateway) state).isExactTeleport());
        });

        // <--[tag]
        // @attribute <LocationTag.exit_location>
        // @returns LocationTag
        // @mechanism LocationTag.exit_location
        // @group world
        // @description
        // Returns the exit location of an end gateway block.
        //
        // @example
        // # Narrates the exit location configured for the targeted end gateway block.
        // - narrate "Exit location: <player.cursor_on.exit_location.simple>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "exit_location", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof EndGateway)) {
                attribute.echoError("'exit_location' tag is only valid for end_gateway blocks.");
                return null;
            }
            Location loc = ((EndGateway) state).getExitLocation();
            if (loc == null) {
                return null;
            }
            return new LocationTag(loc);
        });

        // <--[tag]
        // @attribute <LocationTag.is_in[<matcher>]>
        // @returns ElementTag(Boolean)
        // @group areas
        // @description
        // Returns whether the location is in an area, using the same logic as an event "in" switch.
        // Invalid input may produce odd error messages, as this is passed through the event system as a fake event.
        //
        // @example
        // # Checks whether the player's current location is in a desert biome.
        // - if <player.location.is_in[desert]>:
        //     - narrate "You are in a desert."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_in", (attribute, object) -> {
            if (!attribute.hasParam()) {
                return null;
            }
            return new ElementTag(BukkitScriptEvent.inCheckInternal(attribute.context, "is_in tag", object, attribute.getParam(), "is_in tag", "is_in tag"));
        });

        // <--[tag]
        // @attribute <LocationTag.campfire_items>
        // @returns ListTag(ItemTag)
        // @mechanism LocationTag.campfire_items
        // @group world
        // @description
        // Returns a list of items currently in this campfire.
        // This list has air items in empty slots, and is always sized exactly the same as the number of spaces a campfire has.
        // (A standard campfire has exactly 4 slots).
        //
        // @example
        // # Narrates the items currently placed on the campfire block the player is looking at.
        // - narrate <player.cursor_on.campfire_items>
        // -->
        tagProcessor.registerTag(ListTag.class, "campfire_items", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof Campfire)) {
                return null;
            }
            Campfire fire = (Campfire) state;
            ListTag output = new ListTag();
            for (int i = 0; i < fire.getSize(); i++) {
                output.addObject(new ItemTag(fire.getItem(i)));
            }
            return output;
        });

        // <--[tag]
        // @attribute <LocationTag.is_spawnable>
        // @returns ElementTag(Boolean)
        // @group world
        // @description
        // Returns whether the location is safe to spawn at, for a player or player-like entity.
        // Specifically this verifies that:
        // - The block above this location is air.
        // - The block at this location is non-solid.
        // - The block below this location is solid.
        // - All relevant blocks are not dangerous (like fire, lava, etc.), or unstable/small/awkward (like fences, doors, etc.) or otherwise likely to go wrong (like pressure plates).
        //
        // @example
        // # Checks whether the location one block above the player is safe to spawn at.
        // - if <player.location.above.is_spawnable>:
        //     - narrate "This location is safe to spawn at."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_spawnable", (attribute, object) -> {
            return new ElementTag(SpawnableHelper.isSpawnable(object));
        });

        // <--[tag]
        // @attribute <LocationTag.sign_glowing>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.sign_glowing
        // @group world
        // @description
        // Returns whether the location is a Sign block that is glowing.
        //
        // @example
        // # Checks whether the front of the sign block the player is looking at is glowing.
        // - if <player.cursor_on.sign_glowing>:
        //     - narrate "The front of this sign is glowing."
        // -->
        tagProcessor.registerTag(ElementTag.class, "sign_glowing", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Sign sign)) {
                attribute.echoError("Location is not a valid Sign block.");
                return null;
            }
            return new ElementTag(sign.getSide(Side.FRONT).isGlowingText());
        });

        // <--[tag]
        // @attribute <LocationTag.sign_glow_color>
        // @returns ElementTag
        // @mechanism LocationTag.sign_glow_color
        // @group world
        // @description
        // Returns the name of the glow color of the sign at the location.
        // See also <@link tag LocationTag.sign_glowing>
        //
        // @example
        // # Narrates the glow color of the front of the sign block the player is looking at.
        // - narrate "Sign glow color: <player.cursor_on.sign_glow_color>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "sign_glow_color", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Sign sign)) {
                attribute.echoError("Location is not a valid Sign block.");
                return null;
            }
            return new ElementTag(sign.getSide(Side.FRONT).getColor());
        });

        // <--[tag]
        // @attribute <LocationTag.sign_back_contents>
        // @returns ListTag
        // @mechanism LocationTag.sign_back_contents
        // @group world
        // @description
        // Returns the contents on the back of a sign block.
        // For the contents on the front, see <@link tag LocationTag.sign_contents>.
        //
        // @example
        // # Narrates the lines of text on the back of the sign block the player is looking at.
        // - narrate <player.cursor_on.sign_back_contents.separated_by[, ]>
        // -->
        tagProcessor.registerTag(ListTag.class, "sign_back_contents", (attribute, object) -> {
            if (object.getBlockStateForTag(attribute) instanceof Sign sign) {
                return new ListTag(PaperAPITools.instance.getSignBackLines(sign), true);
            }
            return null;
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sign_back_contents
        // @input ListTag
        // @description
        // Sets the contents on the back of a sign block.
        // To set the contents of the front, see <@link mechanism LocationTag.sign_contents>.
        // @tags
        // <LocationTag.sign_back_contents>
        //
        // @example
        // # Sets the lines of text on the back of the sign block the player is looking at.
        // - adjust <player.cursor_on> "sign_back_contents:Back Line 1|Back Line 2"
        // -->
        tagProcessor.registerMechanism("sign_back_contents", false, ListTag.class, (object, mechanism, input) -> {
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("This mechanism is only valid for Sign blocks.");
                return;
            }
            for (int i = 0; i < 4; i++) {
                PaperAPITools.instance.setSignBackLine(sign, i, "");
            }
            CoreUtilities.fixNewLinesToListSeparation(input);
            if (input.size() > 4) {
                mechanism.echoError("Sign can only hold four lines!");
            }
            else {
                for (int i = 0; i < input.size(); i++) {
                    PaperAPITools.instance.setSignBackLine(sign, i, input.get(i));
                }
            }
            sign.update();
        });

        // <--[tag]
        // @attribute <LocationTag.sign_back_glowing>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.sign_back_glowing
        // @group world
        // @description
        // Returns whether the back of a Sign block at this location is glowing.
        // To get the glowing state of the front, see <@link tag LocationTag.sign_glowing>.
        //
        // @example
        // # Checks whether the back of the sign block the player is looking at is glowing.
        // - if <player.cursor_on.sign_back_glowing>:
        //     - narrate "The back of this sign is glowing."
        // -->
        tagProcessor.registerTag(ElementTag.class, "sign_back_glowing", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Sign sign)) {
                attribute.echoError("Location is not a valid Sign block.");
                return null;
            }
            return new ElementTag(sign.getSide(Side.BACK).isGlowingText());
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sign_back_glowing
        // @input ElementTag(Boolean)
        // @description
        // Changes whether the back of the sign at the location is glowing.
        // To set the glowing state of the front, see <@link mechanism LocationTag.sign_glowing>.
        // @tags
        // <LocationTag.sign_back_glow_color>
        // <LocationTag.sign_back_glowing>
        //
        // @example
        // # Makes the text on the back of the sign block the player is looking at glow.
        // - adjust <player.cursor_on> sign_back_glowing:true
        // -->
        tagProcessor.registerMechanism("sign_back_glowing", false, ElementTag.class, (object, mechanism, input) -> {
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("This mechanism can only be called on Sign blocks.");
            }
            else if (mechanism.requireBoolean()) {
                sign.getSide(Side.BACK).setGlowingText(input.asBoolean());
                sign.update();
            }
        });

        // <--[tag]
        // @attribute <LocationTag.sign_back_glow_color>
        // @returns ElementTag
        // @mechanism LocationTag.sign_back_glow_color
        // @group world
        // @description
        // Returns the name of the glow color on the back of the sign at the location.
        // To get the color of the front, see <@link tag LocationTag.sign_glow_color>.
        // See also <@link tag LocationTag.sign_back_glowing>.
        //
        // @example
        // # Narrates the glow color on the back of the sign block the player is looking at.
        // - narrate "Back glow color: <player.cursor_on.sign_back_glow_color>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "sign_back_glow_color", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Sign sign)) {
                attribute.echoError("Location is not a valid Sign block.");
                return null;
            }
            return new ElementTag(sign.getSide(Side.BACK).getColor());
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sign_back_glow_color
        // @input ElementTag
        // @description
        // Changes the glow color on the back of a sign.
        // For the list of possible colors, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/DyeColor.html>.
        // Use <@link mechanism LocationTag.sign_back_glowing> to toggle whether the sign is glowing.
        // If a sign is not glowing, this is equivalent to applying a chat color to the sign.
        // To set the color of the front, see <@link mechanism LocationTag.sign_glow_color>.
        // @tags
        // <LocationTag.sign_back_glow_color>
        // <LocationTag.sign_back_glowing>
        //
        // @example
        // # Sets the glow color on the back of the sign block the player is looking at to cyan.
        // - adjust <player.cursor_on> sign_back_glow_color:cyan
        // -->
        tagProcessor.registerMechanism("sign_back_glow_color", false, ElementTag.class, (object, mechanism, input) -> {
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("This mechanism can only be called on Sign blocks.");
            }
            else if (mechanism.requireEnum(DyeColor.class)) {
                sign.getSide(Side.BACK).setColor(input.asEnum(DyeColor.class));
                sign.update();
            }
        });

        // <--[tag]
        // @attribute <LocationTag.map_color>
        // @returns ColorTag
        // @group world
        // @description
        // Returns the color of the block at the location, as seen in a map.
        //
        // @example
        // # Narrates the map color of the block directly beneath the player.
        // - narrate <player.location.below.map_color>
        // -->
        tagProcessor.registerTag(ColorTag.class, "map_color", (attribute, object) -> {
            Block block = object.getBlockForTag(attribute);
            if (block == null) {
                return null;
            }
            return BukkitColorExtensions.fromColor(NMSHandler.blockHelper.getMapColor(block));
        });

        // <--[tag]
        // @attribute <LocationTag.structure_block_data>
        // @returns MapTag
        // @mechanism LocationTag.structure_block_data
        // @group world
        // @description
        // Returns the structure block data of the structure block at the location as a map with the following keys:
        // - author: ElementTag: The name of the structure's creator. set to "?" for most vanilla structures.
        // - integrity: ElementTag(Decimal): The integrity of the structure (0-1). Lower integrity values will result in more blocks being removed when loading a structure.
        // used with the seed to determine which blocks are randomly removed to mimic "decay".
        // - metadata: ElementTag: Only applies in DATA mode, sets specific functions that can be applied to the structure,
        // check the Minecraft wiki (<@link url https://minecraft.wiki/w/Structure_Block#Data>) for more information.
        // - mirror: ElementTag: How the structure is mirrored; "NONE", "LEFT_RIGHT", or "FRONT_BACK".
        // - box_position: LocationTag: The position of the structure's bounding box, relative to the position of the structure block. Maximum allowed distance is 48 blocks in any direction.
        // - rotation: ElementTag: The rotation of the structure; "NONE", "CLOCKWISE_90", "CLOCKWISE_180", or "COUNTERCLOCKWISE_90".
        // - seed: ElementTag(Number): The seed used to determine how many blocks are removed upon loading of this structure (see "integrity" for more information).
        // - structure_name: ElementTag: The name of the structure.
        // - size: LocationTag: The size of the structure's bounding box, The maximum structure size is 48,48,48.
        // - mode: ElementTag: The structure block's mode; "CORNER", "DATA", "LOAD", or "SAVE". See also <@link mechanism MaterialTag.mode>.
        // - box_visible: ElementTag(Boolean): Whether the structure's bounding box is visible, only applies in LOAD mode.
        // - ignore_entities: ElementTag(Boolean): Whether entities in the structure are ignored, only applies in SAVE mode.
        // - show_invisible: ElementTag(Boolean): Whether invisible blocks in the structure are shown.
        //
        // @example
        // # Narrates the structure name configured in the structure block the player is looking at.
        // - narrate <player.cursor_on.structure_block_data.get[structure_name]>
        // -->
        tagProcessor.registerTag(MapTag.class, "structure_block_data", (attribute, object) -> {
            BlockState state = object.getBlockStateForTag(attribute);
            if (!(state instanceof Structure)) {
                attribute.echoError("Location is not a valid Structure block.");
                return null;
            }
            Structure structure = (Structure) state;
            MapTag output = new MapTag();
            output.putObject("author", new ElementTag(structure.getAuthor()));
            output.putObject("integrity", new ElementTag(structure.getIntegrity()));
            output.putObject("metadata", new ElementTag(structure.getMetadata()));
            output.putObject("mirror", new ElementTag(structure.getMirror()));
            output.putObject("box_position", new LocationTag(structure.getRelativePosition()));
            output.putObject("rotation", new ElementTag(structure.getRotation()));
            output.putObject("seed", new ElementTag(structure.getSeed()));
            output.putObject("structure_name", new ElementTag(structure.getStructureName()));
            output.putObject("size", new LocationTag(structure.getStructureSize()));
            output.putObject("mode", new ElementTag(structure.getUsageMode()));
            output.putObject("box_visible", new ElementTag(structure.isBoundingBoxVisible()));
            output.putObject("ignore_entities", new ElementTag(structure.isIgnoreEntities()));
            output.putObject("show_invisible", new ElementTag(structure.isShowAir()));
            return output;
        });

        // <--[tag]
        // @attribute <LocationTag.temperature>
        // @returns ElementTag(Decimal)
        // @description
        // Returns a location's temperature, based on the biome it's in.
        // If this is less than 0.15, snow will form on the ground when weather occurs in the world and a layer of ice will form over water.
        // See also <@link tag BiomeTag.temperature_at>.
        // @example
        // # Gives the player water if they are standing in a warm location.
        // - if <player.location.temperature> > 0.5:
        //   - give water_bucket
        // -->
        tagProcessor.registerTag(ElementTag.class, "temperature", (attribute, object) -> {
            BiomeNMS biome = object.getBiomeForTag(attribute);
            return biome != null ? new ElementTag(biome.getTemperatureAt(object)) : null;
        });

        // <--[tag]
        // @attribute <LocationTag.downfall_type>
        // @returns ElementTag
        // @description
        // Returns a location's downfall type (for when a world has weather), based on the biome it's in.
        // This can be RAIN, SNOW, or NONE.
        // See also <@link tag BiomeTag.downfall_at>.
        // @example
        // # Tells the linked player what the downfall type at their location is.
        // - narrate "The downfall type at your location is: <player.location.downfall_type>!"
        // -->
        tagProcessor.registerTag(ElementTag.class, "downfall_type", (attribute, object) -> {
            BiomeNMS biome = object.getBiomeForTag(attribute);
            return biome != null ? new ElementTag(biome.getDownfallTypeAt(object)) : null;
        });

        // <--[tag]
        // @attribute <LocationTag.last_interacted_slot>
        // @returns ElementTag(Number)
        // @mechanism LocationTag.last_interacted_slot
        // @description
        // Returns the last interacted slot of a Chiseled Bookshelf inventory.
        //
        // @example
        // # Narrates the last interacted slot number of the chiseled bookshelf the player is looking at.
        // - narrate <player.cursor_on.last_interacted_slot>
        // -->
        tagProcessor.registerTag(ElementTag.class, "last_interacted_slot", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof ChiseledBookshelf chiseledBookshelf)) {
                return null;
            }
            return new ElementTag(chiseledBookshelf.getLastInteractedSlot() + 1);
        });

        // <--[language]
        // @name Structure lookups
        // @group Useful Lists
        // @description
        // Structures can be located using <@link tag LocationTag.find_structure>.
        // It works similarly to the '/locate' command, and has several side effects/edge cases:
        // - The radius is in chunks, but isn't always a set square radius around the origin; certain structures may modify the amounts of chunks checked. For example, woodland mansions can potentially check up to 20,000 blocks away (or more) regardless of the radius used.
        // - Lookups can take a long amount of time (several seconds, over 10 in some cases), especially when looking for unexplored structures, which will cause the server to freeze while searching.
        // - They will not load/generate chunks (but can search not-yet-generated chunks and return a location in them).
        // - They can lead to situations where the server hangs and crashes when trying to find unexplored structures (if there aren't any/any nearby), as it keeps looking further and further out.
        // - The returned location only contains the X and Z values, and will always have a Y value of 0. Tags like <@link tag LocationTag.highest> are available, but note that they require the chunk to be loaded.
        // -->

        // <--[tag]
        // @attribute <LocationTag.find_structure[structure=<structure>;radius=<#>(;unexplored=<true/{false}>)]>
        // @returns LocationTag
        // @warning See <@link language Structure lookups> for potential issues/edge cases in structure lookups.
        // @group finding
        // @description
        // Finds the closest structure of the given type within the specified chunk radius (if any), optionally only searching for unexplored ones.
        // For a list of default structures, see <@link url https://minecraft.wiki/w/Structure#ID>.
        // Alternatively, you can specify a custom structure from a datapack, plugin, etc. as a namespaced key.
        // See also <@link tag server.structures> for all structures currently available on the server.
        // @example
        // # Use to find the desert temple closest to the player, and tell them what direction it's in.
        // - define found <player.location.find_structure[structure=desert_pyramid;radius=200].if_null[null]>
        // - if <[found]> != null:
        //   - narrate "The closet desert temple is <player.location.direction[<[found]>]> of you!"
        // - else:
        //   - narrate "No desert temple found."
        // -->
        tagProcessor.registerTag(LocationTag.class, MapTag.class, "find_structure", (attribute, object, input) -> {
            ElementTag structureName = input.getRequiredObjectAs("structure", ElementTag.class, attribute);
            ElementTag radius = input.getRequiredObjectAs("radius", ElementTag.class, attribute);
            if (structureName == null || radius == null) {
                return null;
            }
            org.bukkit.generator.structure.Structure structure = Registry.STRUCTURE.get(Utilities.parseNamespacedKey(structureName.asString()));
            if (structure == null) {
                attribute.echoError("Invalid structure specified: " + structureName + '.');
                return null;
            }
            if (!radius.isInt()) {
                attribute.echoError("Invalid radius '" + radius + " specified': must be a number.");
                return null;
            }
            ElementTag unexplored = input.getElement("unexplored", "false");
            if (!unexplored.isBoolean()) {
                attribute.echoError("Invalid 'unexplored' value '" + unexplored + "' specified: must be a boolean.");
                return null;
            }
            StructureSearchResult searchResult = object.getWorld().locateNearestStructure(object, structure, radius.asInt(), unexplored.asBoolean());
            return searchResult != null ? new LocationTag(searchResult.getLocation()) : null;
        });

        // <--[tag]
        // @attribute <LocationTag.sherds>
        // @returns MapTag
        // @mechanism LocationTag.sherds
        // @description
        // Returns a decorated pot's sherds as a map of sides to <@link objecttype MaterialTag>s of the sherds.
        // The map will always contain every side, with a brick being the default value for when a side has no sherd.
        // Valid sides are: <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/block/DecoratedPot.Side.html>.
        // Valid sherd materials are either a brick or any pottery sherd.
        // @example
        // # Tells the player if they're looking at a pot that has any sherds.
        // - if <player.cursor_on.sherds.values.contains_match[!brick].if_null[false]>:
        //   - narrate "That pot has sherds in it! You should check!"
        // - else:
        //   - narrate "Try looking somewhere else."
        // -->
        tagProcessor.registerTag(MapTag.class, "sherds", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof DecoratedPot decoratedPot)) {
                return null;
            }
            MapTag sherdsMap = new MapTag();
            for (Map.Entry<DecoratedPot.Side, Material> entry : decoratedPot.getSherds().entrySet()) {
                sherdsMap.putObject(entry.getKey().name(), new MaterialTag(entry.getValue()));
            }
            return sherdsMap;
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sherds
        // @input MapTag
        // @description
        // Sets a decorated pot's sherds, input is a map of sides to <@link objecttype MaterialTag>s of the sherds.
        // You only need to specify the sides you want to set, and the default value (for removing a side's sherd) is a brick.
        // Valid sides are: <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/block/DecoratedPot.Side.html>.
        // Valid materials are either a brick or any pottery sherd.
        // @tags
        // <LocationTag.sherds>
        // @example
        // # Sets a decorated pot's left side to a random sherd.
        // - adjust <player.cursor_on> sherds:[left=<server.vanilla_tagged_materials[decorated_pot_sherds].random>]
        // @example
        // # Removes a decorated pot's sherds.
        // - adjust <player.cursor_on> sherds:[left=brick;right=brick;front=brick;back=brick]
        // -->
        tagProcessor.registerMechanism("sherds", false, MapTag.class, (object, mechanism, input) -> {
            if (!(object.getBlockState() instanceof DecoratedPot decoratedPot)) {
                mechanism.echoError("Mechanism 'LocationTag.sherds' is only valid for decorated pots.");
                return;
            }
            for (Map.Entry<StringHolder, ObjectTag> entry : input.entrySet()) {
                DecoratedPot.Side side = ElementTag.asEnum(DecoratedPot.Side.class, entry.getKey().low);
                if (side == null) {
                    mechanism.echoError("Invalid decorated pot side specified: " + entry.getKey());
                    continue;
                }
                MaterialTag sherd = entry.getValue().asType(MaterialTag.class, mechanism.context);
                if (sherd == null || !Tag.ITEMS_DECORATED_POT_INGREDIENTS.isTagged(sherd.getMaterial())) {
                    mechanism.echoError("Invalid sherd material specified: " + entry.getValue());
                    continue;
                }
                decoratedPot.setSherd(side, sherd.getMaterial());
            }
            decoratedPot.update();
        });

        // <--[tag]
        // @attribute <LocationTag.buried_item>
        // @returns ItemTag
        // @mechanism LocationTag.buried_item
        // @description
        // Returns the item buried in a brushable block (also referred to as "suspicious blocks"). Returns air if there is no item buried.
        //
        // @example
        // # Narrates the item buried inside the suspicious block the player is looking at.
        // - narrate <player.cursor_on.buried_item>
        // -->
        tagProcessor.registerTag(ItemTag.class, "buried_item", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof BrushableBlock brushableBlock)) {
                return null;
            }
            return new ItemTag(brushableBlock.getItem());
        });

        // <--[mechanism]
        // @object LocationTag
        // @name buried_item
        // @input ItemTag
        // @description
        // Sets the buried item in a brushable block (also referred to as "suspicious blocks"). Set to air to have no item buried.
        // @tags
        // <LocationTag.buried_item>
        //
        // @example
        // # Buries a diamond inside the suspicious block the player is looking at.
        // - adjust <player.cursor_on> buried_item:<item[diamond]>
        // -->
        tagProcessor.registerMechanism("buried_item", false, ItemTag.class, (object, mechanism, item) -> {
            if (!(object.getBlockState() instanceof BrushableBlock brushableBlock)) {
                mechanism.echoError("Mechanism 'LocationTag.buried_item' is only valid for brushable blocks.");
                return;
            }
            brushableBlock.setItem(item.getItemStack());
            brushableBlock.update();
        });

        // <--[tag]
        // @attribute <LocationTag.waxed>
        // @returns ElementTag(Boolean)
        // @mechanism LocationTag.waxed
        // @group world
        // @description
        // If the location is a sign block, returns whether it is waxed (locked to prevent players editing the text).
        //
        // @example
        // # Checks whether the sign block the player is looking at is waxed.
        // - if <player.cursor_on.waxed>:
        //     - narrate "This sign is waxed and cannot be edited."
        // -->
        tagProcessor.registerTag(ElementTag.class, "waxed", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Sign sign)) {
                attribute.echoError("Location is not a valid Sign block.");
                return null;
            }
            return new ElementTag(sign.isWaxed());
        });

        // <--[mechanism]
        // @object LocationTag
        // @name waxed
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the sign at the location is waxed (locked to prevent players editing the text).
        // @tags
        // <LocationTag.waxed>
        //
        // @example
        // # Waxes the sign block the player is looking at so players cannot edit it.
        // - adjust <player.cursor_on> waxed:true
        // -->
        tagProcessor.registerMechanism("waxed", false, ElementTag.class, (object, mechanism, value) -> {
            if (!mechanism.requireBoolean()) {
                return;
            }
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("'waxed' mechanism can only be called on Sign blocks.");
                return;
            }
            sign.setWaxed(value.asBoolean());
            sign.update();
        });

        // <--[tag]
        // @attribute <LocationTag.slot[<vector>]>
        // @returns ElementTag(Number)
        // @description
        // Returns the appropriate slot based on a given point along the bookshelves' surface relative to its position.
        // It will return 0 if the given vector is not within the bounds of any slot.
        // See also <@link tag EntityTag.bookshelf_slot>
        // @Example
        // # Obtain and narrate the slot that the player right-clicked.
        // on player right clicks chiseled_bookshelf:
        // - define slot <player.eye_location.ray_trace.sub[<context.location>]>
        // - narrate <context.location.slot[<[slot]>]>
        // -->
        tagProcessor.registerTag(ElementTag.class, LocationTag.class, "slot", (attribute, object, input) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof ChiseledBookshelf chiseledBookshelf)) {
                return null;
            }
            return new ElementTag(chiseledBookshelf.getSlot(input.toVector()) + 1);
        });

        // <--[tag]
        // @attribute <LocationTag.disabled_slots>
        // @returns ListTag
        // @mechanism LocationTag.disabled_slots
        // @group world
        // @description
        // Returns which slots in a crafter are disabled.
        // The slots are arranged from left to right, top to bottom.
        //
        // @example
        // # Narrates which slots are currently disabled in the crafter block the player is looking at.
        // - narrate <player.cursor_on.disabled_slots.separated_by[, ]>
        // -->
        tagProcessor.registerTag(ListTag.class, "disabled_slots", (attribute, object) -> {
            if (!(object.getBlockStateForTag(attribute) instanceof Crafter crafter)) {
                attribute.echoError("The 'LocationTag.disabled_slots' tag can only be called on a crafter block.");
                return null;
            }
            ListTag slots = new ListTag();
            for (int i = 0; i <= 8; i++) {
                if (crafter.isSlotDisabled(i)) {
                    slots.addObject(new ElementTag(i + 1));
                }
            }
            return slots;
        });

        // <--[mechanism]
        // @object LocationTag
        // @name disabled_slots
        // @input ListTag
        // @description
        // Sets which slots in a crafter are disabled.
        // The slots are arranged from left to right, top to bottom.
        // Provide no input to enable all slots.
        // @tags
        // <LocationTag.disabled_slots>
        // @example
        // # Disables the slots in the top left and middle right
        // - adjustblock <[location]> disabled_slots:1|6
        // -->
        tagProcessor.registerMechanism("disabled_slots", false, ListTag.class, (object, mechanism, input) -> {
            if (!(object.getBlockState() instanceof Crafter crafter)) {
                mechanism.echoError("The 'LocationTag.disabled_slots' mechanism can only be called on a crafter block.");
                return;
            }
            for (int i = 0; i <= 8; i++) {
                crafter.setSlotDisabled(i, false);
            }
            for (String slot : input) {
                ElementTag element = new ElementTag(slot);
                if (!element.isInt()) {
                    mechanism.echoError("Invalid slot '" + slot + "' specified: must be an integer.");
                    continue;
                }
                int value = element.asInt();
                if (value < 1 || value > 9) {
                    mechanism.echoError("Invalid slot '" + slot + "' specified: must between 1 and 9.");
                    continue;
                }
                crafter.setSlotDisabled(value - 1, true);
            }
            crafter.update();
        });

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_type
        // @input EntityTag
        // @description
        // Sets the entity that a mob spawner will spawn.
        // Provide no input to unset (only on 1.20 and above).
        // @tags
        // <LocationTag.spawner_type>
        //
        // @example
        // # Sets the mob spawner the player is looking at to spawn zombies.
        // - adjust <player.cursor_on> spawner_type:zombie
        // -->
        tagProcessor.registerMechanism("spawner_type", false, (object, mechanism) -> {
            if (!(object.getBlockState() instanceof CreatureSpawner spawner)) {
                mechanism.echoError("Mechanism 'LocationTag.spawner_type' is only valid for spawners.");
                return;
            }
            if (!mechanism.hasValue()) {
                spawner.setSpawnedType(null);
                spawner.update();
            }
            else if (mechanism.requireObject(EntityTag.class)) {
                NMSHandler.blockHelper.setSpawnerSpawnedType(spawner, mechanism.valueAsType(EntityTag.class));
                spawner.update();
            }
        });

        // <--[mechanism]
        // @object LocationTag
        // @name last_interacted_slot
        // @input ElementTag(Number)
        // @description
        // Sets the last interacted slot of a Chiseled Bookshelf inventory.
        // @tags
        // <LocationTag.last_interacted_slot>
        //
        // @example
        // # Sets the last interacted slot of the chiseled bookshelf the player is looking at to slot 1.
        // - adjust <player.cursor_on> last_interacted_slot:1
        // -->
        tagProcessor.registerMechanism("last_interacted_slot", false, ElementTag.class, (object, mechanism, input) -> {
            if (!(object.getBlockState() instanceof ChiseledBookshelf chiseledBookshelf)) {
                mechanism.echoError("Mechanism 'LocationTag.last_interacted_slot' is only valid for Chiseled Bookshelves.");
                return;
            }
            if (mechanism.requireInteger()) {
                chiseledBookshelf.setLastInteractedSlot(input.asInt() - 1);
            }
        });

        // <--[mechanism]
        // @object LocationTag
        // @name page
        // @input ElementTag(Number)
        // @description
        // Sets the page currently displayed on the book in a lectern block.
        // @tags
        // <LocationTag.page>
        //
        // @example
        // # Sets the book in the lectern the player is looking at to display page 2.
        // - adjust <player.cursor_on> page:2
        // -->
        tagProcessor.registerMechanism("page", false, ElementTag.class, (object, mechanism, input) -> {
            if (!mechanism.requireInteger()) {
                return;
            }
            if (object.getBlockState() instanceof Lectern lectern) {
                lectern.setPage(input.asInt() - 1);
                lectern.update();
            }
            else {
                mechanism.echoError("The 'LocationTag.page' mechanism can only be called on a lectern block.");
            }
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sign_contents
        // @input ListTag
        // @description
        // Sets the contents of a sign block.
        // For MC 1.20+, this sets the contents on the front of the sign.
        // To set the contents of the back, see <@link mechanism LocationTag.sign_back_contents>.
        // @tags
        // <LocationTag.sign_contents>
        //
        // @example
        // # Sets the lines of text on the front of the sign block the player is looking at.
        // - adjust <player.cursor_on> "sign_contents:Line 1|Line 2"
        // -->
        tagProcessor.registerMechanism("sign_contents", false, ListTag.class, (object, mechanism, value) -> {
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("This mechanism is only valid for Sign blocks.");
                return;
            }
            for (int i = 0; i < 4; i++) {
                PaperAPITools.instance.setSignLine(sign, i, "");
            }
            CoreUtilities.fixNewLinesToListSeparation(value);
            if (value.size() > 4) {
                mechanism.echoError("Sign can only hold four lines!");
            }
            else {
                for (int i = 0; i < value.size(); i++) {
                    PaperAPITools.instance.setSignLine(sign, i, value.get(i));
                }
            }
            sign.update();
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sign_glowing
        // @input ElementTag(Boolean)
        // @description
        // Changes whether the sign at the location is glowing.
        // For MC 1.20+, this sets the glowing status on the front of the sign.
        // To set the glowing status of the back, see <@link mechanism LocationTag.sign_back_glowing>.
        // @tags
        // <LocationTag.sign_glow_color>
        // <LocationTag.sign_glowing>
        //
        // @example
        // # Makes the text on the front of the sign block the player is looking at glow.
        // - adjust <player.cursor_on> sign_glowing:true
        // -->
        tagProcessor.registerMechanism("sign_glowing", false, ElementTag.class, (object, mechanism, input) -> {
            if (!mechanism.requireBoolean()) {
                return;
            }
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("This mechanism can only be called on Sign blocks.");
                return;
            }
            sign.getSide(Side.FRONT).setGlowingText(input.asBoolean());
            sign.update();
        });

        // <--[mechanism]
        // @object LocationTag
        // @name sign_glow_color
        // @input ElementTag
        // @description
        // Changes the glow color of a sign.
        // For the list of possible colors, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/DyeColor.html>.
        // If a sign is not glowing, this is equivalent to applying a chat color to the sign.
        // Use <@link mechanism LocationTag.sign_glowing> to toggle whether the sign is glowing.
        // For MC 1.20+, this sets the color on the front of the sign.
        // To set the color of the back, see <@link mechanism LocationTag.sign_back_glow_color>.
        // @tags
        // <LocationTag.sign_glow_color>
        // <LocationTag.sign_glowing>
        //
        // @example
        // # Sets the glow color on the front of the sign block the player is looking at to yellow.
        // - adjust <player.cursor_on> sign_glow_color:yellow
        // -->
        tagProcessor.registerMechanism("sign_glow_color", false, ElementTag.class, (object, mechanism, input) -> {
            if (!mechanism.requireEnum(DyeColor.class)) {
                return;
            }
            if (!(object.getBlockState() instanceof Sign sign)) {
                mechanism.echoError("This mechanism can only be called on Sign blocks.");
                return;
            }
            sign.getSide(Side.FRONT).setColor(input.asEnum(DyeColor.class));
            sign.update();
        });
    }

    public static final ObjectTagProcessor<LocationTag> tagProcessor = new ObjectTagProcessor<>();

    @Override
    public ObjectTag getObjectAttribute(Attribute attribute) {
        return tagProcessor.getObjectAttribute(this, attribute);
    }

    public void applyProperty(Mechanism mechanism) {
        mechanism.echoError("Cannot apply properties to a location!");
    }

    @Override
    public void adjust(Mechanism mechanism) {

        // <--[mechanism]
        // @object LocationTag
        // @name block_facing
        // @input LocationTag
        // @description
        // Sets the facing direction of the block, as a vector.
        // @tags
        // <LocationTag.block_facing>
        //
        // @example
        // # Faces the directional block the player is looking at toward positive Z (south).
        // - adjust <player.cursor_on> block_facing:<location[0,0,1]>
        // -->
        if (mechanism.matches("block_facing") && mechanism.requireObject(LocationTag.class)) {
            Block block = getBlock();
            if (block == null) {
                return;
            }
            LocationTag faceVec = mechanism.valueAsType(LocationTag.class);
            MaterialTag material = new MaterialTag(block);
            if (!MaterialDirectional.describes(material)) {
                mechanism.echoError("LocationTag.block_facing mechanism failed: block is not directional.");
                return;
            }
            BlockFace face = Utilities.faceFor(faceVec.toVector());
            if (face == null) {
                mechanism.echoError("LocationTag.block_facing mechanism failed: invalid direction vector.");
                return;
            }
            MaterialDirectional.getFrom(material).setFacing(face);
            block.setBlockData(material.getModernData());
        }

        // <--[mechanism]
        // @object LocationTag
        // @name block_type
        // @input MaterialTag
        // @description
        // Sets the type of the block.
        // @tags
        // <LocationTag.material>
        //
        // @example
        // # Changes the block directly beneath the player to stone without triggering block physics.
        // - adjust <player.location.below> block_type:<material[stone]>
        // -->
        if (mechanism.matches("block_type") && mechanism.requireObject(MaterialTag.class)) {
            Block block = getBlock();
            if (block == null) {
                return;
            }
            MaterialTag mat = mechanism.valueAsType(MaterialTag.class);
            if (!mat.hasModernData()) {
                mechanism.echoError("LocationTag.block_type mechanism failed: '" + mat.identify() + "' is not a block material.");
                return;
            }
            block.setBlockData(mat.getModernData(), false);
        }

        // <--[mechanism]
        // @object LocationTag
        // @name biome
        // @input BiomeTag
        // @description
        // Sets the biome of the block.
        // @tags
        // <LocationTag.biome>
        //
        // @example
        // # Sets the biome at the player's location to plains.
        // - adjust <player.location> biome:<biome[plains]>
        // -->
        if (mechanism.matches("biome") && mechanism.requireObject(BiomeTag.class)) {
            Block block = getBlock();
            if (block == null) {
                return;
            }
            BiomeTag parsedBiome = mechanism.valueAsType(BiomeTag.class);
            BiomeNMS biome = parsedBiome == null ? null : parsedBiome.getBiome();
            if (biome == null) {
                mechanism.echoError("Cannot set biome to an invalid/null biome!");
            }
            else {
                biome.setTo(block);
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_custom_rules
        // @input MapTag
        // @description
        // Sets the custom spawner rules for this spawner. Input is a map, like: [sky_min=0;sky_max=15;block_min=0;block_max=15]
        //
        // @example
        // # Sets custom sky and block light spawn rules on the mob spawner the player is looking at.
        // - adjust <player.cursor_on> spawner_custom_rules:[sky_min=0;sky_max=15;block_min=0;block_max=7]
        // -->
        if (mechanism.matches("spawner_custom_rules") && mechanism.requireObject(MapTag.class) && getBlockState() instanceof CreatureSpawner) {
            CreatureSpawner spawner = ((CreatureSpawner) getBlockState());
            MapTag map = mechanism.valueAsType(MapTag.class);
            ElementTag skyMin = map.getElement("sky_min"), skyMax = map.getElement("sky_max"), blockMin = map.getElement("block_min"), blockMax = map.getElement("block_max");
            if (skyMin == null || skyMax == null || blockMin == null || blockMax == null) {
                mechanism.echoError("Invalid spawner_custom_rules input, missing map keys.");
                return;
            }
            NMSHandler.blockHelper.setSpawnerCustomRules(spawner, skyMin.asInt(), skyMax.asInt(), blockMin.asInt(), blockMax.asInt());
            spawner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_delay_data
        // @input ListTag
        // @description
        // Sets the current spawn delay, minimum spawn delay, and maximum spawn delay of the mob spawner.
        // For example, -1|200|800
        // @tags
        // <LocationTag.spawner_spawn_delay>
        // <LocationTag.spawner_minimum_spawn_delay>
        // <LocationTag.spawner_maximum_spawn_delay>
        //
        // @example
        // # Configures the spawn delay and min/max delay range on the mob spawner the player is looking at.
        // - adjust <player.cursor_on> spawner_delay_data:-1|200|800
        // -->
        if (mechanism.matches("spawner_delay_data") && getBlockState() instanceof CreatureSpawner spawner) {
            ListTag list = mechanism.valueAsType(ListTag.class);
            if (list.size() < 3) {
                return;
            }
            int delay, minDelay, maxDelay;
            try {
                delay = Integer.parseInt(list.get(0));
                minDelay = Integer.parseInt(list.get(1));
                maxDelay = Integer.parseInt(list.get(2));
            }
            catch (NumberFormatException ex) {
                mechanism.echoError("Invalid spawner_delay_data input: values must be integers.");
                return;
            }
            spawner.setDelay(delay);
            // Minecraft won't set the limits if the new max would be lower than the current min
            // or new min would be higher than the current max
            if (minDelay > spawner.getMaxSpawnDelay()) {
                spawner.setMaxSpawnDelay(maxDelay);
                spawner.setMinSpawnDelay(minDelay);
            } else {
                spawner.setMinSpawnDelay(minDelay);
                spawner.setMaxSpawnDelay(maxDelay);
            }
            spawner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_max_nearby_entities
        // @input ElementTag(Number)
        // @description
        // Sets the maximum nearby entities of the spawner.
        // @tags
        // <LocationTag.spawner_max_nearby_entities>
        //
        // @example
        // # Limits the mob spawner the player is looking at to at most 6 nearby entities.
        // - adjust <player.cursor_on> spawner_max_nearby_entities:6
        // -->
        if (mechanism.matches("spawner_max_nearby_entities") && mechanism.requireInteger() && getBlockState() instanceof CreatureSpawner) {
            CreatureSpawner spawner = ((CreatureSpawner) getBlockState());
            spawner.setMaxNearbyEntities(mechanism.getValue().asInt());
            spawner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_player_range
        // @input ElementTag(Number)
        // @description
        // Sets the maximum player range of the spawner.
        // @tags
        // <LocationTag.spawner_player_range>
        //
        // @example
        // # Sets the player activation radius of the mob spawner the player is looking at to 16 blocks.
        // - adjust <player.cursor_on> spawner_player_range:16
        // -->
        if (mechanism.matches("spawner_player_range") && mechanism.requireInteger() && getBlockState() instanceof CreatureSpawner) {
            CreatureSpawner spawner = ((CreatureSpawner) getBlockState());
            spawner.setRequiredPlayerRange(mechanism.getValue().asInt());
            spawner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_range
        // @input ElementTag(Number)
        // @description
        // Sets the spawn range of the spawner (the radius mobs will spawn in).
        // @tags
        // <LocationTag.spawner_range>
        //
        // @example
        // # Sets the spawn radius of the mob spawner the player is looking at to 4 blocks.
        // - adjust <player.cursor_on> spawner_range:4
        // -->
        if (mechanism.matches("spawner_range") && mechanism.requireInteger() && getBlockState() instanceof CreatureSpawner) {
            CreatureSpawner spawner = ((CreatureSpawner) getBlockState());
            spawner.setSpawnRange(mechanism.getValue().asInt());
            spawner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name spawner_count
        // @input ElementTag(Number)
        // @description
        // Sets the spawn count of the spawner.
        // @tags
        // <LocationTag.spawner_count>
        //
        // @example
        // # Sets the mob spawner the player is looking at to spawn 4 entities per cycle.
        // - adjust <player.cursor_on> spawner_count:4
        // -->
        if (mechanism.matches("spawner_count") && mechanism.requireInteger() && getBlockState() instanceof CreatureSpawner) {
            CreatureSpawner spawner = ((CreatureSpawner) getBlockState());
            spawner.setSpawnCount(mechanism.getValue().asInt());
            spawner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name lock
        // @input ElementTag
        // @description
        // Sets the container's lock password.
        // Locked containers can only be opened while holding an item with the name of the lock.
        // Leave blank to remove a container's lock.
        // @tags
        // <LocationTag.lock>
        // <LocationTag.is_locked>
        // <LocationTag.is_lockable>
        //
        // @example
        // # Locks the container the player is looking at so it requires an item named 'Secret Key' to open.
        // - adjust <player.cursor_on> "lock:Secret Key"
        // -->
        if (mechanism.matches("lock") && getBlockState() instanceof Lockable) {
            BlockState state = getBlockState();
            ((Lockable) state).setLock(mechanism.hasValue() ? mechanism.getValue().asString() : null);
            state.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name skull_skin
        // @input ElementTag(|ElementTag(|ElementTag))
        // @description
        // Sets the skin of a skull block.
        // The first ElementTag is a UUID.
        // Optionally, use the second ElementTag for the skin texture cache.
        // Optionally, use the third ElementTag for a player name.
        // @tags
        // <LocationTag.skull_skin>
        //
        // @example
        // # Sets the skull block the player is looking at to use the player's skin.
        // - adjust <player.cursor_on> skull_skin:<player.skull_skin>
        // -->
        if (mechanism.matches("skull_skin")) {
            final BlockState blockState = getBlockState();
            if (blockState == null) {
                return;
            }
            Material material = blockState.getType();
            if (blockState instanceof Skull) {
                ListTag list = mechanism.valueAsType(ListTag.class);
                if (list.isEmpty()) {
                    mechanism.echoError("Cannot set skull_skin to an empty value.");
                    return;
                }
                String idString = list.get(0);
                String texture = null;
                if (list.size() > 1) {
                    texture = list.get(1);
                }
                PlayerProfile profile;
                if (idString.contains("-")) {
                    UUID uuid;
                    try {
                        uuid = UUID.fromString(idString);
                    }
                    catch (IllegalArgumentException ex) {
                        mechanism.echoError("Invalid UUID '" + idString + "' for skull_skin.");
                        return;
                    }
                    String name = null;
                    if (list.size() > 2) {
                        name = list.get(2);
                    }
                    profile = new PlayerProfile(name, uuid, texture);
                }
                else {
                    profile = new PlayerProfile(idString, null, texture);
                }
                if (texture == null || profile.getUniqueId() == null) { // Load if needed
                    profile = NMSHandler.instance.fillPlayerProfile(profile);
                }
                if (texture != null) {
                    profile.setTexture(texture);
                }
                NMSHandler.blockHelper.setPlayerProfile((Skull) blockState, profile);
            }
            else {
                mechanism.echoError("Unable to set skull_skin on block of type " + material.name() + " with state " + blockState.getClass().getCanonicalName());
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name hive_max_bees
        // @input ElementTag(Number)
        // @description
        // Sets the maximum allowed number of bees in a beehive.
        // @tags
        // <LocationTag.hive_max_bees>
        //
        // @example
        // # Sets the maximum number of bees allowed in the beehive the player is looking at to 5.
        // - adjust <player.cursor_on> hive_max_bees:5
        // -->
        if (mechanism.matches("hive_max_bees") && mechanism.requireInteger()) {
            if (getBlockState() instanceof Beehive hive) {
                hive.setMaxEntities(mechanism.getValue().asInt());
                hive.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name release_bees
        // @input None
        // @description
        // Causes a beehive to release all its bees.
        // Will do nothing if the hive is empty.
        // @tags
        // <LocationTag.hive_bee_count>
        //
        // @example
        // # Releases all bees currently inside the beehive the player is looking at.
        // - adjust <player.cursor_on> release_bees
        // -->
        if (mechanism.matches("release_bees")) {
            if (getBlockState() instanceof Beehive hive) {
                hive.releaseEntities();
                hive.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name add_bee
        // @input EntityTag
        // @description
        // Adds a bee into a beehive.
        // Will do nothing if there's no room left in the hive.
        // @tags
        // <LocationTag.hive_bee_count>
        //
        // @example
        // # Adds a bee entity into the beehive the player is looking at.
        // - adjust <player.cursor_on> add_bee:<player.location.find_entities[bee].within[10].first>
        // -->
        if (mechanism.matches("add_bee") && mechanism.requireObject(EntityTag.class)) {
            EntityTag parsedEntity = mechanism.valueAsType(EntityTag.class);
            if (parsedEntity != null && getBlockState() instanceof Beehive hive && parsedEntity.getBukkitEntity() instanceof Bee bee) {
                hive.addEntity(bee);
                hive.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name command_block_name
        // @input ElementTag
        // @description
        // Sets the name of a command block.
        // @tags
        // <LocationTag.command_block_name>
        //
        // @example
        // # Sets the display name of the command block the player is looking at.
        // - adjust <player.cursor_on> command_block_name:Announcer
        // -->
        if (mechanism.matches("command_block_name")) {
            if (getBlockState() instanceof CommandBlock block) {
                block.setName(mechanism.getValue().asString());
                block.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name command_block
        // @input ElementTag
        // @description
        // Sets the command of a command block.
        // @tags
        // <LocationTag.command_block>
        //
        // @example
        // # Sets the command executed by the command block the player is looking at.
        // - adjust <player.cursor_on> "command_block:/say Hello!"
        // -->
        if (mechanism.matches("command_block")) {
            if (getBlockState() instanceof CommandBlock block) {
                block.setCommand(mechanism.getValue().asString());
                block.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name custom_name
        // @input ElementTag
        // @description
        // Sets the custom name of the block.
        // Use no value to reset the block's name.
        // @tags
        // <LocationTag.custom_name>
        //
        // @example
        // # Sets the custom name of the container block the player is looking at.
        // - adjust <player.cursor_on> "custom_name:Treasure Chest"
        // -->
        if (mechanism.matches("custom_name")) {
            if (getBlockState() instanceof Nameable) {
                String title = null;
                if (mechanism.hasValue()) {
                    title = mechanism.getValue().asString();
                }
                BlockState state = getBlockState();
                PaperAPITools.instance.setCustomName((Nameable) state, title);
                state.update(true);
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name brewing_time
        // @input DurationTag
        // @description
        // Sets the brewing time a brewing stand has left.
        // @tags
        // <LocationTag.brewing_time>
        //
        // @example
        // # Sets the remaining brewing time on the brewing stand the player is looking at to 5 seconds.
        // - adjust <player.cursor_on> brewing_time:5s
        // -->
        if (mechanism.matches("brewing_time") && mechanism.requireObject(DurationTag.class)) {
            if (getBlockState() instanceof BrewingStand stand) {
                stand.setBrewingTime(mechanism.valueAsType(DurationTag.class).getTicksAsInt());
                stand.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name brewing_fuel_level
        // @input ElementTag(Number)
        // @description
        // Sets the brewing fuel level a brewing stand has.
        // @tags
        // <LocationTag.brewing_fuel_level>
        //
        // @example
        // # Sets the fuel level of the brewing stand the player is looking at to 20.
        // - adjust <player.cursor_on> brewing_fuel_level:20
        // -->
        if (mechanism.matches("brewing_fuel_level")) {
            if (getBlockState() instanceof BrewingStand) {
                BrewingStand stand = (BrewingStand) getBlockState();
                stand.setFuelLevel(mechanism.getValue().asInt());
                stand.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name furnace_burn_duration
        // @input DurationTag
        // @description
        // Sets the burn time for a furnace in ticks. Maximum is 32767 ticks.
        // @tags
        // <LocationTag.furnace_burn_duration>
        //
        // @example
        // # Sets the remaining fuel burn duration of the furnace the player is looking at to 10 seconds.
        // - adjust <player.cursor_on> furnace_burn_duration:10s
        // -->
        if (mechanism.matches("furnace_burn_duration") && mechanism.requireObject(DurationTag.class)) {
            if (getBlockState() instanceof Furnace) {
                Furnace furnace = (Furnace) getBlockState();
                furnace.setBurnTime((short) mechanism.valueAsType(DurationTag.class).getTicks());
                furnace.update();
            }
        }
        if (mechanism.matches("furnace_burn_time")) {
            BukkitImplDeprecations.furnaceTimeTags.warn(mechanism.context);
            if (getBlockState() instanceof Furnace) {
                Furnace furnace = (Furnace) getBlockState();
                furnace.setBurnTime((short) mechanism.getValue().asInt());
                furnace.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name furnace_cook_duration
        // @input DurationTag
        // @description
        // Sets the current cook time for a furnace in ticks. Maximum is 32767 ticks.
        // @tags
        // <LocationTag.furnace_cook_duration>
        //
        // @example
        // # Sets the current item cook progress of the furnace the player is looking at to 5 seconds.
        // - adjust <player.cursor_on> furnace_cook_duration:5s
        // -->
        if (mechanism.matches("furnace_cook_duration") && mechanism.requireObject(DurationTag.class)) {
            if (getBlockState() instanceof Furnace furnace) {
                furnace.setCookTime((short) mechanism.valueAsType(DurationTag.class).getTicks());
                furnace.update();
            }
        }
        if (mechanism.matches("furnace_cook_time")) {
            BukkitImplDeprecations.furnaceTimeTags.warn(mechanism.context);
            if (getBlockState() instanceof Furnace) {
                Furnace furnace = (Furnace) getBlockState();
                furnace.setCookTime((short) mechanism.getValue().asInt());
                furnace.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name furnace_cook_duration_total
        // @input DurationTag
        // @description
        // Sets the total cook time for a furnace in ticks. Maximum is 32767 ticks.
        // @tags
        // <LocationTag.furnace_cook_duration_total>
        //
        // @example
        // # Sets the total cook duration required by the furnace the player is looking at to 10 seconds.
        // - adjust <player.cursor_on> furnace_cook_duration_total:10s
        // -->
        if (mechanism.matches("furnace_cook_duration_total") && mechanism.requireObject(DurationTag.class)) {
            if (getBlockState() instanceof Furnace furnace) {
                furnace.setCookTimeTotal((short) mechanism.valueAsType(DurationTag.class).getTicks());
                furnace.update();
            }
        }
        if (mechanism.matches("furnace_cook_time_total")) {
            BukkitImplDeprecations.furnaceTimeTags.warn(mechanism.context);
            if (getBlockState() instanceof Furnace) {
                Furnace furnace = (Furnace) getBlockState();
                furnace.setCookTimeTotal((short) mechanism.getValue().asInt());
                furnace.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name patterns
        // @input ListTag
        // @description
        // Changes the patterns of the banner at this location. Input must be in the form "COLOR/PATTERN|COLOR/PATTERN" etc.
        // For the list of possible colors, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/DyeColor.html>.
        // For the list of possible patterns, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/block/banner/PatternType.html>.
        // @tags
        // <LocationTag.patterns>
        // <server.pattern_types>
        //
        // @example
        // # Applies a white creeper pattern and a black border pattern to the banner the player is looking at.
        // - adjust <player.cursor_on> patterns:WHITE/CREEPER|BLACK/BORDER
        // -->
        if (mechanism.matches("patterns")) {
            if (!(getBlockState() instanceof Banner banner)) {
                mechanism.echoError("'patterns' mechanism can only be called on Banner blocks.");
                return;
            }
            List<org.bukkit.block.banner.Pattern> patterns = new ArrayList<>();
            ListTag list = mechanism.valueAsType(ListTag.class);
            List<String> split;
            for (String string : list) {
                try {
                    split = CoreUtilities.split(string, '/', 2);
                    patterns.add(new org.bukkit.block.banner.Pattern(DyeColor.valueOf(split.get(0).toUpperCase()),
                            PatternType.valueOf(split.get(1).toUpperCase())));
                }
                catch (Exception e) {
                    mechanism.echoError("Could not apply pattern to banner: " + string);
                }
            }
            banner.setPatterns(patterns);
            banner.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name head_rotation
        // @input ElementTag(Number)
        // @description
        // Sets the rotation of the head at this location. Must be an integer 1 to 16.
        // @tags
        // <LocationTag.head_rotation>
        //
        // @example
        // # Sets the rotation of the skull block the player is looking at to 1 (north).
        // - adjust <player.cursor_on> head_rotation:1
        // -->
        if (mechanism.matches("head_rotation") && mechanism.requireInteger()) {
            if (!(getBlockState() instanceof Skull sk)) {
                mechanism.echoError("'head_rotation' mechanism can only be called on Skull blocks.");
                return;
            }
            BlockFace face = getSkullBlockFace(mechanism.getValue().asInt() - 1);
            if (face == null) {
                mechanism.echoError("Invalid head_rotation value: must be an integer 1 to 16.");
                return;
            }
            sk.setRotation(face);
            sk.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name generate_tree
        // @input ElementTag
        // @description
        // Generates a tree at this location if possible.
        // For a list of valid tree types, see <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/TreeType.html>
        // @tags
        // <server.tree_types>
        //
        // @example
        // # Generates an oak tree at the player's current location.
        // - adjust <player.location> generate_tree:TREE
        // -->
        if (mechanism.matches("generate_tree") && mechanism.requireEnum(TreeType.class)) {
            if (getWorld() == null) {
                mechanism.echoError("LocationTag.generate_tree failed: no world is specified.");
                return;
            }
            boolean generated = getWorld().generateTree(this, TreeType.valueOf(mechanism.getValue().asString().toUpperCase()));
            if (!generated) {
                mechanism.echoError("Could not generate tree at " + identifySimple() + ". Make sure this location can naturally generate a tree!");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name beacon_primary_effect
        // @input ElementTag
        // @description
        // Sets the primary effect of a beacon, with input as just an effect type name.
        // @tags
        // <LocationTag.beacon_primary_effect>
        //
        // @example
        // # Sets the primary effect of the beacon the player is looking at to Speed.
        // - adjust <player.cursor_on> beacon_primary_effect:speed
        // -->
        if (mechanism.matches("beacon_primary_effect")) {
            if (getBlockState() instanceof Beacon beacon) {
                beacon.setPrimaryEffect(PotionEffectType.getByName(mechanism.getValue().asString().toUpperCase()));
                beacon.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name beacon_secondary_effect
        // @input ElementTag
        // @description
        // Sets the secondary effect of a beacon, with input as just an effect type name.
        // @tags
        // <LocationTag.beacon_secondary_effect>
        //
        // @example
        // # Sets the secondary effect of the beacon below the player to Regeneration.
        // - adjust <player.location.below> beacon_secondary_effect:regeneration
        // -->
        if (mechanism.matches("beacon_secondary_effect")) {
            if (getBlockState() instanceof Beacon beacon) {
                beacon.setSecondaryEffect(PotionEffectType.getByName(mechanism.getValue().asString().toUpperCase()));
                beacon.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name activate
        // @input None
        // @description
        // Activates the block at the location if possible.
        // Works for blocks like dispensers, which have explicit 'activation' methods.
        //
        // @example
        // # Activates the dispenser or dropper below the player.
        // - adjust <player.location.below> activate
        // -->
        if (mechanism.matches("activate")) {
            BlockState state = getBlockState();
            if (state == null) {
                return;
            }
            if (state instanceof Dispenser) {
                ((Dispenser) state).dispense();
            }
            else if (state instanceof Dropper) {
                ((Dropper) state).drop();
            }
            else {
                mechanism.echoError("'activate' mechanism does not work for blocks of type: " + state.getType().name());
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name lectern_page
        // @input ElementTag(Number)
        // @deprecated Use LocationTag.page
        // @description
        // Deprecated in favor of <@link tag LocationTag.page>.
        // @tags
        // <LocationTag.lectern_page>
        // -->
        if (mechanism.matches("lectern_page") && mechanism.requireInteger()) {
            BukkitImplDeprecations.lecternPage.warn(mechanism.context);
            BlockState state = getBlockState();
            if (state instanceof Lectern lectern) {
                lectern.setPage(mechanism.getValue().asInt());
                state.update();
            }
            else {
                mechanism.echoError("'lectern_page' mechanism can only be called on a lectern block.");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name clear_loot_table
        // @input None
        // @description
        // Removes the loot table from the chest at this location.
        // @tags
        // <LocationTag.has_loot_table>
        //
        // @example
        // # Clears the loot table from the chest below the player.
        // - adjust <player.location.below> clear_loot_table
        // -->
        if (mechanism.matches("clear_loot_table")) {
            BlockState state = getBlockState();
            if (state instanceof Lootable) {
                ((Lootable) state).setLootTable(null);
                state.update();
            }
            else {
                mechanism.echoError("'clear_loot_table' mechanism can only be called on a lootable block (like a chest).");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name loot_table_id
        // @input ElementTag
        // @description
        // Sets the loot table of a lootable container at this location.
        // This is the namespaced path of the loot table, provided by a datapack or Minecraft's default data.
        // @tags
        // <LocationTag.loot_table_id>
        // <LocationTag.has_loot_table>
        // @Example
        // # Sets the chest's loot table to a bonus chest
        // - adjust <[location]> loot_table_id:chests/ancient_city
        // -->
        if (mechanism.matches("loot_table_id")) {
            BlockState state = getBlockState();
            if (state instanceof Lootable) {
                LootTable table = Bukkit.getLootTable(Utilities.parseNamespacedKey(mechanism.getValue().asString()));
                if (table == null) {
                    mechanism.echoError("Invalid loot table ID.");
                    return;
                }
                ((Lootable) state).setLootTable(table);
                state.update();
            }
            else {
                mechanism.echoError("'loot_table_id' mechanism can only be called on a lootable block (like a chest).");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name jukebox_record
        // @input ItemTag
        // @description
        // Sets the record item played by a jukebox. Give no input to set the jukebox to empty.
        // See also <@link mechanism LocationTag.jukebox_play>.
        // @tags
        // <LocationTag.jukebox_record>
        //
        // @example
        // # Places a music disc into the jukebox below the player.
        // - adjust <player.location.below> jukebox_record:<item[music_disc_cat]>
        // -->
        if (mechanism.matches("jukebox_record")) {
            if (!(getBlockState() instanceof Jukebox jukebox)) {
                mechanism.echoError("'jukebox_record' mechanism can only be called on a jukebox block.");
                return;
            }
            if (mechanism.hasValue()) {
                if (!mechanism.requireObject(ItemTag.class)) {
                    return;
                }
                jukebox.setRecord(mechanism.valueAsType(ItemTag.class).getItemStack());
            }
            else {
                NMSHandler.blockHelper.makeBlockStateRaw(jukebox);
                jukebox.setRecord(null);
            }
            jukebox.update();
        }

        // <--[mechanism]
        // @object LocationTag
        // @name jukebox_play
        // @input ElementTag(Boolean)
        // @description
        // If 'true', starts playing the record inside. If 'false', stops playing any song.
        // See also <@link mechanism LocationTag.jukebox_record>.
        // @tags
        // <LocationTag.jukebox_is_playing>
        //
        // @example
        // # Starts playing the record inside the jukebox below the player.
        // - adjust <player.location.below> jukebox_play:true
        // -->
        if (mechanism.matches("jukebox_play") && mechanism.requireBoolean()) {
            BlockState state = getBlockState();
            if (state instanceof Jukebox) {
                if (mechanism.getValue().asBoolean()) {
                    Material mat = ((Jukebox) state).getRecord().getType();
                    if (mat == Material.AIR) {
                        mechanism.echoError("'jukebox_play' cannot play nothing.");
                        return;
                    }
                    ((Jukebox) state).setPlaying(mat);
                }
                else {
                    ((Jukebox) state).stopPlaying();
                }
                state.update();
            }
            else {
                mechanism.echoError("'jukebox_play' mechanism can only be called on a jukebox block.");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name age
        // @input DurationTag
        // @description
        // Sets the age of an end gateway.
        // @tags
        // <LocationTag.age>
        //
        // @example
        // # Sets the age of the end gateway below the player to 10 seconds.
        // - adjust <player.location.below> age:10s
        // -->
        if (mechanism.matches("age") && mechanism.requireObject(DurationTag.class)) {
            BlockState state = getBlockState();
            if (state instanceof EndGateway) {
                ((EndGateway) state).setAge(mechanism.valueAsType(DurationTag.class).getTicks());
                state.update();
            }
            else {
                mechanism.echoError("'age' mechanism can only be called on end gateway blocks.");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name is_exact_teleport
        // @input ElementTag(Boolean)
        // @description
        // Sets whether an end gateway is 'exact teleport' - if false, the destination will be randomly chosen *near* the destination.
        // @tags
        // <LocationTag.is_exact_teleport>
        //
        // @example
        // # Configures the end gateway below the player to teleport to its exact exit location.
        // - adjust <player.location.below> is_exact_teleport:true
        // -->
        if (mechanism.matches("is_exact_teleport") && mechanism.requireBoolean()) {
            BlockState state = getBlockState();
            if (state instanceof EndGateway) {
                ((EndGateway) state).setExactTeleport(mechanism.getValue().asBoolean());
                state.update();
            }
            else {
                mechanism.echoError("'is_exact_teleport' mechanism can only be called on end gateway blocks.");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name exit_location
        // @input LocationTag
        // @description
        // Sets the exit location of an end gateway block.
        // See also <@link mechanism LocationTag.is_exact_teleport>.
        // @tags
        // <LocationTag.exit_location>
        //
        // @example
        // # Sets the exit location of the end gateway below the player.
        // - adjust <player.location.below> exit_location:<location[100,64,100,world]>
        // -->
        if (mechanism.matches("exit_location") && mechanism.requireObject(LocationTag.class)) {
            BlockState state = getBlockState();
            if (state instanceof EndGateway) {
                ((EndGateway) state).setExitLocation(mechanism.valueAsType(LocationTag.class));
                state.update();
            }
            else {
                mechanism.echoError("'exit_location' mechanism can only be called on end gateway blocks.");
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name vanilla_tick
        // @input None
        // @description
        // Causes an immediate vanilla tick at a block location (normally processed at random according to the randomTickSpeed gamerule).
        //
        // @example
        // # Triggers an immediate random block tick at the location below the player.
        // - adjust <player.location.below> vanilla_tick
        // -->
        if (mechanism.matches("vanilla_tick")) {
            NMSHandler.blockHelper.doRandomTick(this);
        }

        // <--[mechanism]
        // @object LocationTag
        // @name apply_bonemeal
        // @input ElementTag
        // @description
        // Applies bonemeal to the block, on the given block face. Input is NORTH, EAST, SOUTH, WEST, UP, or DOWN.
        // For example: - adjust <player.location.below> apply_bonemeal:up
        //
        // @example
        // # Applies bonemeal to the top face of the block below the player.
        // - adjust <player.location.below> apply_bonemeal:up
        // -->
        if (mechanism.matches("apply_bonemeal") && mechanism.requireEnum(BlockFace.class)) {
            Block block = getBlock();
            if (block != null) {
                block.applyBoneMeal(BlockFace.valueOf(mechanism.getValue().asString().toUpperCase()));
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name campfire_items
        // @input ListTag(ItemTag)
        // @description
        // Sets the items in this campfire, as a list of items, where the index in the list directly corresponds to index in the campfire slots.
        // @tags
        // <LocationTag.campfire_items>
        //
        // @example
        // # Places raw beef and porkchop onto the campfire below the player.
        // - adjust <player.location.below> campfire_items:<list[<item[beef]>|<item[porkchop]>]>
        // -->
        if (mechanism.matches("campfire_items") && mechanism.requireObject(ListTag.class)) {
            BlockState state = getBlockState();
            if (!(state instanceof Campfire)) {
                mechanism.echoError("'campfire_items' mechanism can only be called on campfire blocks.");
            }
            else {
                Campfire fire = (Campfire) state;
                List<ItemTag> list = mechanism.valueAsType(ListTag.class).filter(ItemTag.class, mechanism.context);
                for (int i = 0; i < list.size(); i++) {
                    if (i >= fire.getSize()) {
                        mechanism.echoError("Cannot add item for index " + (i + 1) + " as the campfire can only hold " + fire.getSize() + " items.");
                        break;
                    }
                    ItemStack item = list.get(i).getItemStack();
                    fire.setCookTime(i, 0);
                    fire.setCookTimeTotal(i, 0);
                    Iterator<Recipe> recipeIterator = Bukkit.recipeIterator();
                    while (recipeIterator.hasNext()) {
                        Recipe recipe = recipeIterator.next();
                        if (recipe instanceof CampfireRecipe) {
                            if (((CampfireRecipe) recipe).getInputChoice().test(item)) {
                                fire.setCookTimeTotal(i, ((CampfireRecipe) recipe).getCookingTime());
                                break;
                            }
                        }
                    }
                    fire.setItem(i, item);
                }
                fire.update();
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name ring_bell
        // @input None
        // @description
        // Causes the bell to ring.
        //
        // @example
        // # Rings the bell below the player.
        // - adjust <player.location.below> ring_bell
        // -->
        if (mechanism.matches("ring_bell")) {
            BlockState state = getBlockState();
            if (!(state instanceof Bell)) {
                mechanism.echoError("'ring_bell' mechanism can only be called on Bell blocks.");
            }
            else {
                NMSHandler.blockHelper.ringBell((Bell) state);
            }
        }

        // <--[mechanism]
        // @object LocationTag
        // @name structure_block_data
        // @input MapTag
        // @description
        // Sets the structure block data of the structure block at the location. Input is a map with the following keys (all keys are optional):
        // - author: EntityTag: The Structure's author, can also input an ElementTag to set the name directly (set to "?" for most vanilla structures).
        // - integrity: ElementTag(Decimal): The integrity of the structure (0-1). Lower integrity values will result in more blocks being removed when loading a structure.
        // used with the seed to determine which blocks are randomly removed to mimic "decay".
        // - metadata: ElementTag: Can only be set while in DATA mode. sets specific functions that can be applied to the structure,
        // check the Minecraft wiki (<@link url https://minecraft.wiki/w/Structure_Block#Data>) for more information.
        // - mirror: ElementTag: How the structure is mirrored; "NONE", "LEFT_RIGHT", or "FRONT_BACK".
        // - box_position: LocationTag: The position of the structure's bounding box, relative to the position of the structure block. Maximum allowed distance is 48 blocks in any direction.
        // - rotation: ElementTag: The rotation of the structure; "NONE", "CLOCKWISE_90", "CLOCKWISE_180", or "COUNTERCLOCKWISE_90".
        // - seed: ElementTag(Number): The seed used to determine how many blocks are removed upon loading of this structure (see "integrity" for more information).
        // - structure_name: ElementTag: The name of the structure.
        // - size: LocationTag: The size of the structure's bounding box, The maximum structure size is 48,48,48.
        // - mode: ElementTag: The structure block's mode; "CORNER", "DATA", "LOAD", or "SAVE". See also <@link mechanism MaterialTag.mode>.
        // - box_visible: ElementTag(Boolean): Whether the structure's bounding box is visible, only applies in LOAD mode.
        // - ignore_entities: ElementTag(Boolean): Whether entities in the structure are ignored, only applies in SAVE mode.
        // - show_invisible: ElementTag(Boolean): Whether invisible blocks in the structure are shown.
        // @tags
        // <LocationTag.structure_block_data>
        //
        // @example
        // # Configures the structure block below the player to save a 10x10x10 structure.
        // - adjust <player.location.below> structure_block_data:<map[structure_name=my_house;mode=SAVE;size=10,10,10]>
        // -->
        if (mechanism.matches("structure_block_data") && mechanism.requireObject(MapTag.class)) {
            BlockState state = getBlockState();
            if (!(state instanceof Structure)) {
                mechanism.echoError("'structure_block_data' mechanism can only be called on Structure blocks.");
                return;
            }
            Structure structure = (Structure) state;
            MapTag input = mechanism.valueAsType(MapTag.class);
            ObjectTag author = input.getObject("author");
            if (author != null) {
                if (author.shouldBeType(EntityTag.class)) {
                    EntityTag entity = author.asType(EntityTag.class, mechanism.context);
                    if (!entity.isLivingEntity()) {
                        mechanism.echoError("Invalid author entity input '" + author + "': entity must be living.");
                        return;
                    }
                    structure.setAuthor(entity.getLivingEntity());
                }
                else {
                    structure.setAuthor(author.toString());
                }
            }
            ElementTag integrity = input.getElement("integrity");
            if (integrity != null) {
                float integrityFloat = integrity.isFloat() ? integrity.asFloat() : -1;
                if (integrityFloat < 0 || integrityFloat > 1) {
                    mechanism.echoError("Invalid integrity input '" + integrity + "': must be a decimal between 0 and 1.");
                    return;
                }
                structure.setIntegrity(integrityFloat);
            }
            ElementTag metadata = input.getElement("metadata");
            if (metadata != null) {
                if (structure.getUsageMode() != UsageMode.DATA) {
                    mechanism.echoError("metadata can only be set while in DATA mode.");
                    return;
                }
                structure.setMetadata(metadata.toString());
            }
            ElementTag mirror = input.getElement("mirror");
            if (mirror != null) {
                Mirror mirrorEnum = mirror.asEnum(Mirror.class);
                if (mirrorEnum == null) {
                    mechanism.echoError("Invalid mirror input '" + mirror + "': check meta docs for more information.");
                    return;
                }
                structure.setMirror(mirrorEnum);
            }
            LocationTag boxPositionLoc = input.getObjectAs("box_position", LocationTag.class, mechanism.context);
            if (boxPositionLoc != null) {
                int x = boxPositionLoc.getBlockX();
                int y = boxPositionLoc.getBlockY();
                int z = boxPositionLoc.getBlockZ();
                if (x < -48 || x > 48 || y < -48 || y > 48 || z < -48 || z > 48) {
                    mechanism.echoError("Invalid box_position input '" + boxPositionLoc + "': must be within 48 blocks of the structure block.");
                    return;
                }
                structure.setRelativePosition(new BlockVector(boxPositionLoc.toVector()));
            }
            ElementTag rotation = input.getElement("rotation");
            if (rotation != null) {
                StructureRotation rotationEnum = rotation.asEnum(StructureRotation.class);
                if (rotationEnum == null) {
                    mechanism.echoError("Invalid rotation input '" + rotation + "': check meta docs for more information.");
                    return;
                }
                structure.setRotation(rotationEnum);
            }
            ElementTag seed = input.getElement("seed");
            if (seed != null) {
                if (!seed.isInt()) {
                    mechanism.echoError("Invalid seed input '" + seed + "': must be an integer.");
                    return;
                }
                structure.setSeed(seed.asLong());
            }
            ElementTag structureName = input.getElement("structure_name");
            if (structureName != null) {
                structure.setStructureName(structureName.toString());
            }
            LocationTag sizeLoc = input.getObjectAs("size", LocationTag.class, mechanism.context);
            if (sizeLoc != null) {
                int x = sizeLoc.getBlockX();
                int y = sizeLoc.getBlockY();
                int z = sizeLoc.getBlockZ();
                if (x < 0 || x > 48 || y < 0 || y > 48 || z < 0 || z > 48) {
                    mechanism.echoError("Invalid size input '" + sizeLoc + "': cannot be larger than 48,48,48 or smaller than 0,0,0.");
                    return;
                }
                structure.setStructureSize(new BlockVector(sizeLoc.toVector()));
            }
            ElementTag mode = input.getElement("mode");
            if (mode != null) {
                UsageMode usageMode = mode.asEnum(UsageMode.class);
                if (usageMode == null) {
                    mechanism.echoError("Invalid mode input '" + mode + "': check meta docs for more information.");
                    return;
                }
                structure.setUsageMode(usageMode);
            }
            ElementTag boxVisible = input.getElement("box_visible");
            if (boxVisible != null) {
                if (!boxVisible.isBoolean()) {
                    mechanism.echoError("Invalid box_visible input '" + boxVisible + "': must be a boolean.");
                    return;
                }
                structure.setBoundingBoxVisible(boxVisible.asBoolean());
            }
            ElementTag ignoreEntities = input.getElement("ignore_entities");
            if (ignoreEntities != null) {
                if (!ignoreEntities.isBoolean()) {
                    mechanism.echoError("Invalid ignore_entities input '" + ignoreEntities + "': must be a boolean.");
                    return;
                }
                structure.setIgnoreEntities(ignoreEntities.asBoolean());
            }
            ElementTag showInvisible = input.getElement("show_invisible");
            if (showInvisible != null) {
                if (!showInvisible.isBoolean()) {
                    mechanism.echoError("Invalid show_invisible input '" + showInvisible + "': must be a boolean.");
                    return;
                }
                structure.setShowAir(showInvisible.asBoolean());
            }
            structure.update();
        }

        tagProcessor.processMechanism(this, mechanism);
    }

    public String formatHelper(String format, String prefix, Function<Double, String> formatNum) {
        if (!format.contains(prefix)) {
            return format;
        }
        return format.replace(prefix + "yaw", formatNum.apply((double) getYaw()))
                .replace(prefix + "pitch", formatNum.apply((double) getPitch()))
                .replace(prefix + "x", formatNum.apply(getX()))
                .replace(prefix + "y", formatNum.apply(getY()))
                .replace(prefix + "z", formatNum.apply(getZ()));
    }

    private static boolean matcherReadsLiveLocation(String matcher) {
        String lowered = CoreUtilities.toLowerCase(matcher);
        return lowered.contains("block_flagged:") || lowered.contains("location_in:");
    }

    private static ListTag findBlocks(LocationTag object, String matcher, double radius, TagContext context, boolean offThread) {
        World world = object.getWorld();
        if (offThread && world == null) {
            return null;
        }
        ListTag found = new ListTag();
        int max = Settings.blockTagsMaxBlocks();
        int index = 0;
        Location tstart = object.getBlockLocation();
        double tstartY = tstart.getY();
        int radiusInt = (int) Math.ceil(radius);
        fullloop:
        for (int y = -radiusInt; y <= radiusInt; y++) {
            double newY = y + tstartY;
            if (!Utilities.isLocationYSafe(newY, world)) {
                continue;
            }
            for (int x = -radiusInt; x <= radiusInt; x++) {
                for (int z = -radiusInt; z <= radiusInt; z++) {
                    index++;
                    if (index > max) {
                        break fullloop;
                    }
                    if (Utilities.checkLocation(object, tstart.clone().add(x + 0.5, y + 0.5, z + 0.5), radius)) {
                        if (matcher != null) {
                            LocationTag candidate = new LocationTag(tstart.clone().add(x, y, z));
                            if (offThread) {
                                BlockData data = NMSHandler.blockHelper.getBlockDataIfLoaded(world, candidate.getBlockX(), candidate.getBlockY(), candidate.getBlockZ());
                                if (data == null) {
                                    return null;
                                }
                                candidate.prefetchedBlock = data;
                            }
                            if (!candidate.tryAdvancedMatcher(matcher, context)) {
                                continue;
                            }
                        }
                        found.addObject(new LocationTag(tstart.clone().add(x, y, z)));
                    }
                }
            }
        }
        found.objectForms.sort((loc1, loc2) -> object.compare((LocationTag) loc1, (LocationTag) loc2));
        return found;
    }

    @Override
    public boolean advancedMatches(String matcher, TagContext context) {
        String matcherLow = CoreUtilities.toLowerCase(matcher);
        if (matcherLow.equals("location")) {
            return true;
        }
        if (matcherLow.contains(":")) {
            if (matcherLow.startsWith("block_flagged:")) {
                return BukkitScriptEvent.coreFlaggedCheck(matcher.substring("block_flagged:".length()), getFlagTracker());
            }
            if (matcherLow.startsWith("location_in:")) {
                return BukkitScriptEvent.inCheckInternal(CoreUtilities.noDebugContext, "tryLocation", this, matcher.substring("location_in:".length()), "tryLocation", "tryLocation");
            }
        }
        if (getWorld() == null) {
            return false;
        }
        if (getY() < getWorld().getMinHeight() || getY() >= getWorld().getMaxHeight()) {
            return false;
        }
        BlockData data = prefetchedBlock;
        return (data != null ? new MaterialTag(data) : new MaterialTag(getBlock())).advancedMatches(matcher, context);
    }
}
