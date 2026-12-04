package com.denizenscript.denizen.objects;

import com.denizenscript.denizen.events.BukkitScriptEvent;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.NMSVersion;
import com.denizenscript.denizen.nms.abstracts.BiomeNMS;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizen.utilities.flags.WorldFlagHandler;
import com.denizenscript.denizen.utilities.world.GameRuleReflect;
import com.denizenscript.denizencore.flags.AbstractFlagTracker;
import com.denizenscript.denizencore.flags.FlaggableObject;
import com.denizenscript.denizencore.objects.Adjustable;
import com.denizenscript.denizencore.objects.Fetchable;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.DurationTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.denizenscript.denizencore.tags.Attribute;
import com.denizenscript.denizencore.tags.ObjectTagProcessor;
import com.denizenscript.denizencore.tags.TagContext;
import com.denizenscript.denizencore.tags.TagRunnable;
import com.denizenscript.denizencore.utilities.CoreConfiguration;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.*;
import org.bukkit.boss.DragonBattle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.world.TimeSkipEvent;
import org.bukkit.util.BoundingBox;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class WorldTag implements ObjectTag, Adjustable, FlaggableObject {

    // <--[ObjectType]
    // @name WorldTag
    // @prefix w
    // @base ElementTag
    // @implements FlaggableObject
    // @ExampleTagBase player.location.world
    // @ExampleValues <player.location.world>,space
    // @ExampleForReturns
    // - adjust %VALUE% destroy
    // @ExampleForReturns
    // - adjust %VALUE% full_time:0
    // @format
    // The identity format for worlds is the name of the world it should be associated with.
    // For example, to reference the world named 'world1', use simply 'world1'.
    // World names are case insensitive.
    //
    // @description
    // A WorldTag represents a world on the server.
    //
    // This object type is flaggable.
    // Flags on this object type will be stored in the world folder in a file named 'denizen_flags.dat', like "server/world/denizen_flags.dat".
    //
    // @Matchable
    // WorldTag matchers, sometimes identified as "<world>":
    // "world" plaintext: always matches.
    // World name: matches if the world has the given world name, using advanced matchers.
    // "world_flagged:<flag>": a Flag Matchable for WorldTag flags.
    //
    // -->

    @Fetchable("w")
    public static WorldTag valueOf(String string, TagContext context) {
        return valueOf(string, context == null || context.showErrors());
    }

    public static WorldTag valueOf(String string, boolean announce) {
        if (string == null) {
            return null;
        }
        string = string.replace("w@", "");
        World returnable = null;
        for (World world : Bukkit.getWorlds()) {
            if (world.getName().equalsIgnoreCase(string)) {
                returnable = world;
            }
        }
        if (returnable != null) {
            return new WorldTag(returnable);
        }
        else if (announce) {
            Debug.echoError("Invalid World! '" + string + "' could not be found.");
        }
        return null;
    }

    public static boolean matches(String arg) {
        arg = arg.replace("w@", "");
        World returnable = null;
        for (World world : Bukkit.getWorlds()) {
            if (world.getName().equalsIgnoreCase(arg)) {
                returnable = world;
            }
        }
        return returnable != null;
    }

    @Override
    public AbstractFlagTracker getFlagTracker() {
        return WorldFlagHandler.worldFlagTrackers.get(getName());
    }

    // Deliberately not marked isFlagTrackerAsyncSafe, though the lookup itself would allow it: the map is concurrent and the name is a stored field.
    // What stops it is unloading - the handler pulls the tracker out of the map and then saves it, so a write that arrives off-thread after that
    // save lands in a tracker nobody will ever write to disk. On the main thread an unload cannot interleave with a flag write at all.

    @Override
    public void reapplyTracker(AbstractFlagTracker tracker) {
        // Nothing to do.
    }

    @Override
    public String getReasonNotFlaggable() {
        return "is the world loaded?";
    }

    public World getWorld() {
        return Bukkit.getWorld(world_name);
    }

    public String getName() {
        return world_name;
    }

    public List<Entity> getEntities() {
        return getWorld().getEntities();
    }

    public List<Entity> getEntitiesForTag() {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            return getWorld().getEntities();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public final Collection<Entity> getPossibleEntitiesForBoundary(BoundingBox box) {
        // Bork-prevention: getNearbyEntities loops over chunks, so for large boxes just get the direct entity list, as that's probably better than a loop over unloaded chunks
        if (box.getWidthX() > 512 || box.getWidthZ() > 512) {
            return getWorld().getEntities();
        }
        return getWorld().getNearbyEntities(box);
    }

    public Collection<Entity> getPossibleEntitiesForBoundaryForTag(BoundingBox box) {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            return getPossibleEntitiesForBoundary(box);
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public List<LivingEntity> getLivingEntitiesForTag() {
        NMSHandler.chunkHelper.changeChunkServerThread(getWorld());
        try {
            return getWorld().getLivingEntities();
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(getWorld());
        }
    }

    public <T> T getGameRuleOrDefault(GameRule<T> gameRule) {
        World world = getWorld();
        T value = world.getGameRuleValue(gameRule);
        if (value == null) {
            value = world.getGameRuleDefault(gameRule);
            if (value == null) {
                throw new IllegalStateException("World " + world_name + " contains no GameRule " + GameRuleReflect.getName(gameRule));
            }
        }
        return value;
    }

    private String prefix;
    String world_name;

    public WorldTag(World world) {
        this(null, world);
    }

    public WorldTag(String worldName) {
        prefix = "World";
        this.world_name = worldName;
    }

    public WorldTag(String prefix, World world) {
        if (prefix == null) {
            this.prefix = "World";
        }
        else {
            this.prefix = prefix;
        }
        this.world_name = world.getName();
    }

    @Override
    public String getPrefix() {
        return prefix;
    }

    @Override
    public boolean isUnique() {
        return true;
    }

    @Override
    public String identify() {
        return "w@" + world_name;

    }

    @Override
    public String identifySimple() {
        return identify();
    }

    @Override
    public String toString() {
        return identify();
    }

    @Override
    public Object getJavaObject() {
        return getWorld();
    }

    @Override
    public ObjectTag setPrefix(String prefix) {
        this.prefix = prefix;
        return this;
    }

    public static void register() {

        AbstractFlagTracker.registerFlagHandlers(tagProcessor);

        /////////////////////
        //   ENTITY LIST ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.entities[(<matcher>)]>
        // @returns ListTag(EntityTag)
        // @description
        // Returns a list of entities in this world.
        // Optionally specify an entity type matcher to filter down to.
        //
        // @example
        // # Counts all zombies currently in the player's world.
        // - narrate "Zombies in world: <player.world.entities[zombie].size>"
        // -->
        registerTag(ListTag.class, "entities", (attribute, object) -> {
            ListTag entities = new ListTag();
            String matcher = attribute.hasParam() ? attribute.getParam() : null;
            for (Entity entity : object.getEntitiesForTag()) {
                EntityTag current = new EntityTag(entity);
                if (matcher == null || current.tryAdvancedMatcher(matcher, attribute.context)) {
                    entities.addObject(current.getDenizenObject());
                }
            }
            return entities;
        });

        // <--[tag]
        // @attribute <WorldTag.living_entities>
        // @returns ListTag(EntityTag)
        // @description
        // Returns a list of living entities in this world.
        // This includes Players, mobs, NPCs, etc., but excludes dropped items, experience orbs, etc.
        //
        // @example
        // # Narrates how many living entities are currently in the player's world.
        // - narrate "Living entities: <player.world.living_entities.size>"
        // -->
        registerTag(ListTag.class, "living_entities", (attribute, object) -> {
            ListTag entities = new ListTag();
            for (Entity entity : object.getLivingEntitiesForTag()) {
                entities.addObject(new EntityTag(entity).getDenizenObject());
            }
            return entities;
        });

        // <--[tag]
        // @attribute <WorldTag.players>
        // @returns ListTag(PlayerTag)
        // @description
        // Returns a list of online players in this world.
        //
        // @example
        // # Sends a message to every player currently in the main world.
        // - narrate "Hello, world!" targets:<world[world].players>
        // -->
        registerTag(ListTag.class, "players", (attribute, object) -> {
            ListTag players = new ListTag();
            for (Player player : object.getWorld().getPlayers()) {
                if (!EntityTag.isNPC(player)) {
                    players.addObject(new PlayerTag(player));
                }
            }
            return players;
        });

        // <--[tag]
        // @attribute <WorldTag.spawned_npcs>
        // @returns ListTag(NPCTag)
        // @description
        // Returns a list of spawned NPCs in this world.
        //
        // @example
        // # Narrates the number of spawned NPCs in the player's world.
        // - narrate "Spawned NPCs: <player.world.spawned_npcs.size>"
        // -->
        registerTag(ListTag.class, "spawned_npcs", (attribute, object) -> {
            ListTag npcs = new ListTag();
            World thisWorld = object.getWorld();
            for (NPC npc : CitizensAPI.getNPCRegistry()) {
                if (npc.isSpawned() && npc.getStoredLocation().getWorld().equals(thisWorld)) {
                    npcs.addObject(new NPCTag(npc));
                }
            }
            return npcs;
        });

        // <--[tag]
        // @attribute <WorldTag.npcs>
        // @returns ListTag(NPCTag)
        // @description
        // Returns a list of all NPCs in this world.
        //
        // @example
        // # Narrates the names of all NPCs in the player's world.
        // - narrate "World NPCs: <player.world.npcs.parse[name]>"
        // -->
        registerTag(ListTag.class, "npcs", (attribute, object) -> {
            ListTag npcs = new ListTag();
            World thisWorld = object.getWorld();
            for (NPC npc : CitizensAPI.getNPCRegistry()) {
                Location location = npc.getStoredLocation();
                if (location != null) {
                    World world = location.getWorld();
                    if (world != null && world.equals(thisWorld)) {
                        npcs.addObject(new NPCTag(npc));
                    }
                }
            }
            return npcs;
        });

        /////////////////////
        //   GEOGRAPHY ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.can_generate_structures>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the world will generate structures.
        //
        // @example
        // # Checks whether structure generation is enabled in the player's world.
        // - if <player.world.can_generate_structures>:
        //     - narrate "This world generates structures."
        // -->
        registerTag(ElementTag.class, "can_generate_structures", (attribute, object) -> {
            return new ElementTag(object.getWorld().canGenerateStructures());
        });

        // <--[tag]
        // @attribute <WorldTag.loaded_chunks>
        // @returns ListTag(ChunkTag)
        // @description
        // Returns a list of all the currently loaded chunks.
        //
        // @example
        // # Narrates how many chunks are currently loaded in the main world.
        // - narrate "Loaded chunks: <world[world].loaded_chunks.size>"
        // -->
        registerTag(ListTag.class, "loaded_chunks", (attribute, object) -> {
            ListTag chunks = new ListTag();
            for (Chunk ent : object.getWorld().getLoadedChunks()) {
                chunks.addObject(new ChunkTag(ent));
            }

            return chunks;
        });

        // <--[tag]
        // @attribute <WorldTag.sea_level>
        // @returns ElementTag(Number)
        // @description
        // Returns the level of the sea.
        //
        // @example
        // # Narrates the sea level height of the player's world.
        // - narrate "Sea level is Y=<player.world.sea_level>."
        // -->
        registerTag(ElementTag.class, "sea_level", (attribute, object) -> {
            return new ElementTag(object.getWorld().getSeaLevel());
        });

        // <--[tag]
        // @attribute <WorldTag.max_height>
        // @returns ElementTag(Number)
        // @description
        // Returns the maximum block height of the world.
        //
        // @example
        // # Narrates the maximum build height of the player's world.
        // - narrate "Max world height: <player.world.max_height>"
        // -->
        registerTag(ElementTag.class, "max_height", (attribute, object) -> {
            return new ElementTag(object.getWorld().getMaxHeight());
        });

        // <--[tag]
        // @attribute <WorldTag.min_height>
        // @returns ElementTag(Number)
        // @description
        // Returns the minimum block height of the world.
        //
        // @example
        // # Narrates the minimum block height of the player's world.
        // - narrate "Min world height: <player.world.min_height>"
        // -->
        registerTag(ElementTag.class, "min_height", (attribute, object) -> {
            return new ElementTag(object.getWorld().getMinHeight());
        });

        // <--[tag]
        // @attribute <WorldTag.spawn_location>
        // @returns LocationTag
        // @mechanism WorldTag.spawn_location
        // @description
        // Returns the spawn location of the world.
        //
        // @example
        // # Teleports the player to the spawn location of the main world.
        // - teleport <player> <world[world].spawn_location>
        // -->
        registerTag(LocationTag.class, "spawn_location", (attribute, object) -> {
            return new LocationTag(object.getWorld().getSpawnLocation());
        });

        // <--[tag]
        // @attribute <WorldTag.world_type>
        // @returns ElementTag
        // @description
        // Returns the world type of the world.
        // Can return any enum from: <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/WorldType.html>
        //
        // @example
        // # Narrates the generator world type of the player's world.
        // - narrate "World type: <player.world.world_type>"
        // -->
        registerTag(ElementTag.class, "world_type", (attribute, object) -> {
            return new ElementTag(object.getWorld().getWorldType().getName());
        });

        /////////////////////
        //   IDENTIFICATION ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.name>
        // @returns ElementTag
        // @description
        // Returns the name of the world.
        //
        // @example
        // # Narrates the name of the world the player is currently in.
        // - narrate "You are in world: <player.world.name>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "name", (attribute, object) -> {
            return new ElementTag(object.world_name);
        });

        // <--[tag]
        // @attribute <WorldTag.seed>
        // @returns ElementTag
        // @description
        // Returns the world seed.
        //
        // @example
        // # Narrates the seed of the main world.
        // - narrate "World seed: <world[world].seed>"
        // -->
        registerTag(ElementTag.class, "seed", (attribute, object) -> {
            return new ElementTag(object.getWorld().getSeed());
        });

        /////////////////////
        //   SETTINGS ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.allows_animals>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether animals can spawn in this world.
        //
        // @example
        // # Checks whether animals are allowed to spawn in the player's world.
        // - if <player.world.allows_animals>:
        //     - narrate "Animals can spawn here."
        // -->
        registerTag(ElementTag.class, "allows_animals", (attribute, object) -> {
            return new ElementTag(object.getWorld().getAllowAnimals());
        });

        // <--[tag]
        // @attribute <WorldTag.allows_monsters>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether monsters can spawn in this world.
        //
        // @example
        // # Checks whether monsters are allowed to spawn in the player's world.
        // - if !<player.world.allows_monsters>:
        //     - narrate "Monsters cannot spawn in this world."
        // -->
        registerTag(ElementTag.class, "allows_monsters", (attribute, object) -> {
            return new ElementTag(object.getWorld().getAllowMonsters());
        });

        // <--[tag]
        // @attribute <WorldTag.allows_pvp>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether player versus player combat is allowed in this world.
        //
        // @example
        // # Checks whether PvP combat is enabled in the player's world.
        // - if <player.world.allows_pvp>:
        //     - narrate "PvP is enabled in this world."
        // -->
        registerTag(ElementTag.class, "allows_pvp", (attribute, object) -> {
            return new ElementTag(object.getWorld().getPVP());
        });

        // <--[tag]
        // @attribute <WorldTag.auto_save>
        // @returns ElementTag(Boolean)
        // @mechanism WorldTag.auto_save
        // @description
        // Returns whether the world automatically saves.
        //
        // @example
        // # Checks whether automatic saving is enabled for the main world.
        // - narrate "Auto-save enabled: <world[world].auto_save>"
        // -->
        registerTag(ElementTag.class, "auto_save", (attribute, object) -> {
            return new ElementTag(object.getWorld().isAutoSave());
        });

        // <--[tag]
        // @attribute <WorldTag.ambient_spawn_limit>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.ambient_spawn_limit
        // @description
        // Returns the number of ambient mobs that can spawn in a chunk in this world.
        //
        // @example
        // # Narrates the ambient mob spawn limit per chunk in the player's world.
        // - narrate "Ambient spawn limit: <player.world.ambient_spawn_limit>"
        // -->
        registerTag(ElementTag.class, "ambient_spawn_limit", (attribute, object) -> {
            return new ElementTag(object.getWorld().getAmbientSpawnLimit());
        });

        // <--[tag]
        // @attribute <WorldTag.animal_spawn_limit>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.animal_spawn_limit
        // @description
        // Returns the number of animals that can spawn in a chunk in this world.
        //
        // @example
        // # Narrates the animal spawn limit per chunk in the player's world.
        // - narrate "Animal spawn limit: <player.world.animal_spawn_limit>"
        // -->
        registerTag(ElementTag.class, "animal_spawn_limit", (attribute, object) -> {
            return new ElementTag(object.getWorld().getAnimalSpawnLimit());
        });

        // <--[tag]
        // @attribute <WorldTag.monster_spawn_limit>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.monster_spawn_limit
        // @description
        // Returns the number of monsters that can spawn in a chunk in this world.
        //
        // @example
        // # Narrates the monster spawn limit per chunk in the player's world.
        // - narrate "Monster spawn limit: <player.world.monster_spawn_limit>"
        // -->
        registerTag(ElementTag.class, "monster_spawn_limit", (attribute, object) -> {
            return new ElementTag(object.getWorld().getMonsterSpawnLimit());
        });

        // <--[tag]
        // @attribute <WorldTag.water_animal_spawn_limit>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.water_animal_spawn_limit
        // @description
        // Returns the number of water animals that can spawn in a chunk in this world.
        //
        // @example
        // # Narrates the water animal spawn limit per chunk in the player's world.
        // - narrate "Water animal spawn limit: <player.world.water_animal_spawn_limit>"
        // -->
        registerTag(ElementTag.class, "water_animal_spawn_limit", (attribute, object) -> {
            return new ElementTag(object.getWorld().getWaterAnimalSpawnLimit());
        });

        // <--[tag]
        // @attribute <WorldTag.difficulty>
        // @returns ElementTag
        // @mechanism WorldTag.difficulty
        // @description
        // Returns the name of the difficulty level.
        //
        // @example
        // # Narrates the difficulty level of the player's world.
        // - narrate "World difficulty: <player.world.difficulty>"
        // -->
        registerTag(ElementTag.class, "difficulty", (attribute, object) -> {
            return new ElementTag(object.getWorld().getDifficulty());
        });

        // <--[tag]
        // @attribute <WorldTag.hardcore>
        // @returns ElementTag(Boolean)
        // @mechanism WorldTag.hardcore
        // @description
        // Returns whether the world is in hardcore mode.
        //
        // @example
        // # Checks whether the player's world is in hardcore mode.
        // - if <player.world.hardcore>:
        //     - narrate "This world is set to hardcore mode!"
        // -->
        registerTag(ElementTag.class, "hardcore", (attribute, object) -> {
            return new ElementTag(object.getWorld().isHardcore());
        });

        // <--[tag]
        // @attribute <WorldTag.keep_spawn>
        // @returns ElementTag(Boolean)
        // @mechanism WorldTag.keep_spawn
        // @description
        // Returns whether the world's spawn area should be kept loaded into memory.
        //
        // @example
        // # Narrates whether the main world's spawn area is kept loaded in memory.
        // - narrate "Keep spawn loaded: <world[world].keep_spawn>"
        // -->
        registerTag(ElementTag.class, "keep_spawn", (attribute, object) -> {
            return new ElementTag(object.getWorld().getKeepSpawnInMemory());
        });

        // <--[tag]
        // @attribute <WorldTag.ticks_per_animal_spawn>
        // @returns DurationTag
        // @mechanism WorldTag.ticks_per_animal_spawns
        // @description
        // Returns the world's ticks per animal spawn value.
        //
        // @example
        // # Narrates the interval between animal spawn attempts in the player's world.
        // - narrate "Ticks per animal spawn: <player.world.ticks_per_animal_spawn.in_ticks>"
        // -->
        registerTag(DurationTag.class, "ticks_per_animal_spawn", (attribute, object) -> {
            return new DurationTag(object.getWorld().getTicksPerAnimalSpawns());
        });

        // <--[tag]
        // @attribute <WorldTag.ticks_per_monster_spawn>
        // @returns DurationTag
        // @mechanism WorldTag.ticks_per_monster_spawns
        // @description
        // Returns the world's ticks per monster spawn value.
        //
        // @example
        // # Narrates the interval between monster spawn attempts in the player's world.
        // - narrate "Ticks per monster spawn: <player.world.ticks_per_monster_spawn.in_ticks>"
        // -->
        registerTag(DurationTag.class, "ticks_per_monster_spawn", (attribute, object) -> {
            return new DurationTag(object.getWorld().getTicksPerMonsterSpawns());
        });

        // <--[tag]
        // @attribute <WorldTag.duration_since_created>
        // @mechanism WorldTag.duration_since_created
        // @returns DurationTag
        // @description
        // Returns the total duration of time since this world was first created.
        //
        // @example
        // # Narrates the total in-game time elapsed since the main world was created.
        // - narrate "World age: <world[world].duration_since_created>"
        // -->
        registerTag(DurationTag.class, "duration_since_created", (attribute, object) -> {
            return new DurationTag(object.getWorld().getGameTime());
        });

        /////////////////////
        //   TIME ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.time>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.time
        // @description
        // Returns the relative in-game time of this world.
        //
        // @example
        // # Narrates the current relative time of day in ticks for the player's world.
        // - narrate "World time: <player.world.time>"
        // -->
        registerTag(ObjectTag.class, "time", (attribute, object) -> {
            // <--[tag]
            // @attribute <WorldTag.time.duration>
            // @returns DurationTag
            // @description
            // Deprecated in favor of <@link tag WorldTag.time_duration>
            // @deprecated Use <@link tag WorldTag.time_duration> instead.
            // -->
            if (attribute.startsWith("duration", 2)) {
                BukkitImplDeprecations.timeSubTags.warn(attribute.context);
                attribute.fulfill(1);
                return new DurationTag(object.getWorld().getTime());
            }

            // <--[tag]
            // @attribute <WorldTag.time.full>
            // @returns DurationTag
            // @description
            // Deprecated in favor of <@link tag WorldTag.time_full>
            // @deprecated Use <@link tag WorldTag.time_full> instead.
            // -->
            else if (attribute.startsWith("full", 2)) {
                BukkitImplDeprecations.timeSubTags.warn(attribute.context);
                attribute.fulfill(1);
                return new DurationTag(object.getWorld().getFullTime());
            }

            // <--[tag]
            // @attribute <WorldTag.time.period>
            // @returns ElementTag
            // @description
            // Deprecated in favor of <@link tag WorldTag.time_period>
            // @deprecated Use <@link tag WorldTag.time_period> instead.
            // -->
            else if (attribute.startsWith("period", 2)) {
                BukkitImplDeprecations.timeSubTags.warn(attribute.context);
                attribute.fulfill(1);

                long time = object.getWorld().getTime();
                String period;

                if (time >= 23000) {
                    period = "dawn";
                }
                else if (time >= 13500) {
                    period = "night";
                }
                else if (time >= 12500) {
                    period = "dusk";
                }
                else {
                    period = "day";
                }

                return new ElementTag(period);
            }
            else {
                return new ElementTag(object.getWorld().getTime());
            }
        });

        // <--[tag]
        // @attribute <WorldTag.time_duration>
        // @returns DurationTag
        // @description
        // Returns the relative in-game time of this world as a duration.
        //
        // @example
        // # Narrates the relative in-game time of the player's world as a duration.
        // - narrate "World time: <player.world.time_duration>"
        // -->
        registerTag(DurationTag.class, "time_duration", (attribute, object) -> {
            return new DurationTag(object.getWorld().getTime());
        });

        // <--[tag]
        // @attribute <WorldTag.time_full>
        // @returns DurationTag
        // @description
        // Returns the in-game time of this world.
        //
        // @example
        // # Narrates the total in-game time of the player's world.
        // - narrate "Full world time: <player.world.time_full>"
        // -->
        registerTag(DurationTag.class, "time_full", (attribute, object) -> {
            return new DurationTag(object.getWorld().getFullTime());
        });

        // <--[tag]
        // @attribute <WorldTag.time_period>
        // @returns ElementTag
        // @description
        // Returns the time as 'day', 'night', 'dawn', or 'dusk'.
        //
        // @example
        // # Checks the current time period of the player's world.
        // - if <player.world.time_period> == night:
        //     - narrate "Night has fallen!"
        // -->
        registerTag(ElementTag.class, "time_period", (attribute, object) -> {
            long time = object.getWorld().getTime();
            String period;

            if (time >= 23000) {
                period = "dawn";
            }
            else if (time >= 13500) {
                period = "night";
            }
            else if (time >= 12500) {
                period = "dusk";
            }
            else {
                period = "day";
            }
            return new ElementTag(period);
        });

        // <--[tag]
        // @attribute <WorldTag.moon_phase>
        // @returns ElementTag(Number)
        // @description
        // Returns the current phase of the moon, as a number from 1 to 8.
        //
        // @example
        // # Narrates the current moon phase (1 to 8) in the player's world.
        // - narrate "Moon phase: <player.world.moon_phase>"
        // -->
        registerTag(ElementTag.class, "moon_phase", (attribute, object) -> {
            return new ElementTag((int) ((object.getWorld().getFullTime() / 24000) % 8) + 1);
        }, "moonphase");

        /////////////////////
        //   WEATHER ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.has_storm>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether there is currently a storm in this world.
        // ie, whether it is raining. To check for thunder, use <@link tag WorldTag.thundering>.
        //
        // @example
        // # Checks whether it is currently raining or storming in the player's world.
        // - if <player.world.has_storm>:
        //     - narrate "Take shelter, a storm is active!"
        // -->
        registerTag(ElementTag.class, "has_storm", (attribute, object) -> {
            return new ElementTag(object.getWorld().hasStorm());
        });

        // <--[tag]
        // @attribute <WorldTag.thunder_duration>
        // @returns DurationTag
        // @mechanism WorldTag.thunder_duration
        // @description
        // Returns the duration of thunder.
        //
        // @example
        // # Narrates the remaining thunder duration in the player's world.
        // - narrate "Thunder duration: <player.world.thunder_duration>"
        // -->
        registerTag(DurationTag.class, "thunder_duration", (attribute, object) -> {
            return new DurationTag((long) object.getWorld().getThunderDuration());
        });

        // <--[tag]
        // @attribute <WorldTag.thundering>
        // @returns ElementTag(Boolean)
        // @mechanism WorldTag.thundering
        // @description
        // Returns whether it is currently thundering in this world.
        //
        // @example
        // # Checks whether it is currently thundering in the player's world.
        // - if <player.world.thundering>:
        //     - narrate "Watch out for lightning!"
        // -->
        registerTag(ElementTag.class, "thundering", (attribute, object) -> {
            return new ElementTag(object.getWorld().isThundering());
        });

        // <--[tag]
        // @attribute <WorldTag.weather_duration>
        // @returns DurationTag
        // @mechanism WorldTag.weather_duration
        // @description
        // Returns the duration of storms.
        //
        // @example
        // # Narrates the remaining weather duration in the player's world.
        // - narrate "Weather duration: <player.world.weather_duration>"
        // -->
        registerTag(DurationTag.class, "weather_duration", (attribute, object) -> {
            return new DurationTag((long) object.getWorld().getWeatherDuration());
        });

        // <--[tag]
        // @attribute <WorldTag.environment>
        // @returns ElementTag
        // @description
        // Returns the environment of the world: NORMAL, NETHER, or THE_END.
        //
        // @example
        // # Checks if the player is currently in a Nether world.
        // - if <player.world.environment> == NETHER:
        //     - narrate "You are in the Nether!"
        // -->
        registerTag(ElementTag.class, "environment", (attribute, object) -> {
            return new ElementTag(object.getWorld().getEnvironment());
        });

        /////////////////////
        //   WORLD BORDER ATTRIBUTES
        /////////////////

        // <--[tag]
        // @attribute <WorldTag.border_size>
        // @returns ElementTag(Decimal)
        // @description
        // Returns the size of the world border in this world.
        //
        // @example
        // # Narrates the diameter of the world border in the player's world.
        // - narrate "World border size: <player.world.border_size> blocks"
        // -->
        registerTag(ElementTag.class, "border_size", (attribute, object) -> {
            return new ElementTag(object.getWorld().getWorldBorder().getSize());
        });

        // <--[tag]
        // @attribute <WorldTag.border_center>
        // @returns LocationTag
        // @description
        // Returns the center of the world border in this world.
        //
        // @example
        // # Narrates the center location of the world border in the player's world.
        // - narrate "Border center: <player.world.border_center.simple>"
        // -->
        registerTag(LocationTag.class, "border_center", (attribute, object) -> {
            return new LocationTag(object.getWorld().getWorldBorder().getCenter());
        });

        // <--[tag]
        // @attribute <WorldTag.border_damage>
        // @returns ElementTag(Decimal)
        // @description
        // Returns the amount of damage caused by crossing the world border in this world.
        //
        // @example
        // # Narrates the damage per second dealt outside the world border.
        // - narrate "Border damage: <player.world.border_damage>"
        // -->
        registerTag(ElementTag.class, "border_damage", (attribute, object) -> {
            return new ElementTag(object.getWorld().getWorldBorder().getDamageAmount());
        });

        // <--[tag]
        // @attribute <WorldTag.border_damage_buffer>
        // @returns ElementTag(Decimal)
        // @description
        // Returns the damage buffer of the world border in this world.
        //
        // @example
        // # Narrates how many blocks past the world border a player can go before taking damage.
        // - narrate "Border damage buffer: <player.world.border_damage_buffer> blocks"
        // -->
        registerTag(ElementTag.class, "border_damage_buffer", (attribute, object) -> {
            return new ElementTag(object.getWorld().getWorldBorder().getDamageBuffer());
        });

        // <--[tag]
        // @attribute <WorldTag.border_warning_distance>
        // @returns ElementTag(Number)
        // @description
        // Returns the warning distance of the world border in this world.
        //
        // @example
        // # Narrates the distance from the world border at which players see the red warning tint.
        // - narrate "Border warning distance: <player.world.border_warning_distance> blocks"
        // -->
        registerTag(ElementTag.class, "border_warning_distance", (attribute, object) -> {
            return new ElementTag(object.getWorld().getWorldBorder().getWarningDistance());
        });

        // <--[tag]
        // @attribute <WorldTag.border_warning_time>
        // @returns DurationTag
        // @description
        // Returns warning time of the world border in this world as a duration.
        //
        // @example
        // # Narrates the world border warning time as a duration.
        // - narrate "Border warning time: <player.world.border_warning_time>"
        // -->
        registerTag(DurationTag.class, "border_warning_time", (attribute, object) -> {
            return new DurationTag(object.getWorld().getWorldBorder().getWarningTime());
        });

        // <--[tag]
        // @attribute <WorldTag.gamerule[<gamerule>]>
        // @returns ElementTag
        // @description
        // Returns the current value of the specified gamerule in the world.
        // Errors if the gamerule isn't enabled in that world, as some are gated behind experimental features.
        //
        // @example
        // # Checks whether the keep_inventory gamerule is enabled in the player's world.
        // - if <player.world.gamerule[keep_inventory]>:
        //     - narrate "You will keep your items upon death."
        // -->
        registerTag(ElementTag.class, "gamerule", (attribute, object) -> {
            if (!attribute.hasParam()) {
                attribute.echoError("The tag 'worldtag.gamerule[...]' must have an input value.");
                return null;
            }
            GameRule<?> rule = GameRuleReflect.getByName(attribute.getParam());
            if (rule == null) {
                attribute.echoError("Invalid game rule specified: " + attribute.getParam() + '.');
                return null;
            }
            Object result = GameRuleReflect.getValue(object.getWorld(), rule);
            if (result == null) {
                attribute.echoError("Game rule '" + attribute.getParam() + "' is not enabled in world '" + object.getName() + "'.");
                return null;
            }
            return new ElementTag(result.toString(), true);
        });

        // <--[tag]
        // @attribute <WorldTag.gamerule_map>
        // @returns MapTag
        // @description
        // Returns a map of all the current values of all gamerules in the world.
        //
        // @example
        // # Narrates a map of all gamerules and their values in the player's world.
        // - narrate <player.world.gamerule_map>
        // -->
        registerTag(MapTag.class, "gamerule_map", (attribute, object) -> {
            MapTag map = new MapTag();
            for (GameRule<?> rule : GameRuleReflect.values()) {
                Object result = GameRuleReflect.getValue(object.getWorld(), rule);
                if (result != null) {
                    map.putObject(GameRuleReflect.getName(rule), new ElementTag(result.toString(), true));
                }
            }
            return map;
        });

        // <--[tag]
        // @attribute <WorldTag.dragon_portal_location>
        // @returns LocationTag
        // @description
        // Returns the location of the ender dragon exit portal, if any (only for end worlds).
        //
        // @example
        // # Narrates the location of the ender dragon exit portal in the End world, if present.
        // - narrate "End portal location: <world[world_the_end].dragon_portal_location.simple.if_null[none]>"
        // -->
        registerTag(LocationTag.class, "dragon_portal_location", (attribute, object) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                attribute.echoError("Provided world is not an end world!");
                return null;
            }
            if (battle.getEndPortalLocation() == null) {
                return null;
            }
            return new LocationTag(battle.getEndPortalLocation());
        });

        // <--[tag]
        // @attribute <WorldTag.ender_dragon>
        // @returns EntityTag
        // @description
        // Returns the ender dragon entity currently fighting in this world, if any (only for end worlds).
        //
        // @example
        // # Narrates the ender dragon's health if one is currently fighting in the End world.
        // - if <world[world_the_end].ender_dragon.exists>:
        //     - narrate "Ender dragon health: <world[world_the_end].ender_dragon.health>"
        // -->
        registerTag(EntityTag.class, "ender_dragon", (attribute, object) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                return null;
            }
            if (battle.getEnderDragon() == null) {
                return null;
            }
            return new EntityTag(battle.getEnderDragon());
        });

        // <--[tag]
        // @attribute <WorldTag.gateway_locations>
        // @returns ListTag(LocationTag)
        // @description
        // Returns a list of possible gateway portal locations, if any (only for end worlds).
        // Not all of these will necessarily generate.
        // In current implementation, this is a list of exactly 20 locations in a circle around the world origin (with radius of 96 blocks).
        //
        // @example
        // # Narrates the number of possible End gateway portal locations in the End world.
        // - narrate "Gateway locations: <world[world_the_end].gateway_locations.size>"
        // -->
        registerTag(ListTag.class, "gateway_locations", (attribute, object) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                return null;
            }
            ListTag list = new ListTag();
            for (int i = 0; i < 20; i++) {
                // This math based on EndDragonFight#spawnNewGateway
                int x = (int) Math.floor(96.0D * Math.cos(2.0D * (-Math.PI + (Math.PI / 20.0) * i)));
                int z = (int) Math.floor(96.0D * Math.sin(2.0D * (-Math.PI + (Math.PI / 20.0) * i)));
                list.addObject(new LocationTag(object.getWorld(), x, 75, z));
            }
            return list;
        });

        // <--[tag]
        // @attribute <WorldTag.biomes>
        // @returns ListTag(BiomeTag)
        // @description
        // Returns a list of all biomes in this world (including custom biomes).
        //
        // @example
        // # Narrates the number of biomes available in the player's current world.
        // - narrate "Available biomes: <player.world.biomes.size>"
        // -->
        registerTag(ListTag.class, "biomes", (attribute, object) -> {
            ListTag output = new ListTag();
            for (BiomeNMS biome : NMSHandler.instance.getBiomes(object.getWorld())) {
                output.addObject(new BiomeTag(biome));
            }
            return output;
        });

        // <--[tag]
        // @attribute <WorldTag.view_distance>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.view_distance
        // @group properties
        // @description
        // Returns the view distance of this world. Chunks are visible to players inside this radius.
        // See also <@link tag WorldTag.simulation_distance>
        //
        // @example
        // # Narrates the chunk view distance of the player's current world.
        // - narrate "View distance: <player.world.view_distance> chunks"
        // -->
        registerTag(ElementTag.class, "view_distance", (attribute, world) -> {
            // Note: mechanism is paper-only, in PaperWorldProperties
            return new ElementTag(world.getWorld().getViewDistance());
        });

        // <--[tag]
        // @attribute <WorldTag.simulation_distance>
        // @returns ElementTag(Number)
        // @mechanism WorldTag.simulation_distance
        // @group properties
        // @description
        // Returns the simulation distance of this world. Chunks inside of this radius to players are ticked and processed.
        // See also <@link tag WorldTag.view_distance>
        //
        // @example
        // # Narrates the chunk simulation distance of the player's current world.
        // - narrate "Simulation distance: <player.world.simulation_distance> chunks"
        // -->
        registerTag(ElementTag.class, "simulation_distance", (attribute, world) -> {
            // Note: mechanism is paper-only, in PaperWorldProperties
            return new ElementTag(world.getWorld().getSimulationDistance());
        });

        // <--[tag]
        // @attribute <WorldTag.enough_sleeping[(<#>)]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether enough players are sleeping to prepare for the night to advance.
        // Typically used before checking <@link tag WorldTag.enough_deep_sleeping>
        // By default, automatically checks the players_sleeping_percentage gamerule,
        // but this can optionally be overridden by specifying a percentage integer.
        // Any integer above 100 will always yield 'false'. Requires at least one player to be sleeping to return 'true'.
        //
        // @example
        // # Checks whether at least 50 percent of players in the world are currently sleeping.
        // - if <player.world.enough_sleeping[50]>:
        //     - narrate "At least half of the players are sleeping!"
        // -->
        registerTag(ElementTag.class, "enough_sleeping", (attribute, world) -> {
            int percentage;
            if (attribute.hasParam()) {
                percentage = attribute.getIntParam();
            }
            else {
                percentage = world.getGameRuleOrDefault(GameRule.PLAYERS_SLEEPING_PERCENTAGE);
            }
            return new ElementTag(NMSHandler.worldHelper.areEnoughSleeping(world.getWorld(), percentage));
        });

        // <--[tag]
        // @attribute <WorldTag.enough_deep_sleeping[(<#>)]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether enough players have been in bed long enough for the night to advance (generally 100 ticks).
        // Loops through all online players, so is typically used after checking <@link tag WorldTag.enough_sleeping>
        // By default, automatically checks the players_sleeping_percentage gamerule,
        // but this can optionally be overridden by specifying a percentage integer.
        // Any integer above 100 will always yield 'false'. Requires at least one player to be sleeping to return 'true'.
        //
        // @example
        // # Checks whether at least 50 percent of players are deeply sleeping to advance the night.
        // - if <player.world.enough_deep_sleeping[50]>:
        //     - narrate "Enough players are deeply sleeping to skip the night!"
        // -->
        registerTag(ElementTag.class, "enough_deep_sleeping", (attribute, world) -> {
            int percentage;
            if (attribute.hasParam()) {
                percentage = attribute.getIntParam();
            }
            else {
                percentage = world.getGameRuleOrDefault(GameRule.PLAYERS_SLEEPING_PERCENTAGE);
            }
            return new ElementTag(NMSHandler.worldHelper.areEnoughDeepSleeping(world.getWorld(), percentage));
        });

        // <--[tag]
        // @attribute <WorldTag.sky_darkness>
        // @returns ElementTag(Number)
        // @description
        // Returns the current darkness level of the sky in this world.
        // This is determined by an equation that factors in rain, thunder, and time of day.
        // When 4 or higher, players are typically allowed to sleep through the night.
        //
        // @example
        // # Narrates the current sky darkness level in the player's world.
        // - narrate "Sky darkness level: <player.world.sky_darkness>"
        // -->
        registerTag(ElementTag.class, "sky_darkness", (attribute, world) -> {
            return new ElementTag(NMSHandler.worldHelper.getSkyDarken(world.getWorld()));
        });

        // <--[tag]
        // @attribute <WorldTag.is_day>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether it is considered day in this world. Players are not allowed to sleep at this time.
        // Note that in certain worlds, this and <@link tag WorldTag.is_night> can both be 'false'! (The nether, for example!)
        // In typical worlds, this is 'true' if <@link tag WorldTag.sky_darkness> is less than 4.
        // To check the current time without storm interference, see <@link tag WorldTag.time> and related tags.
        //
        // @example
        // # Narrates a message if it is currently daytime in the player's world.
        // - if <player.world.is_day>:
        //     - narrate "It is currently daytime!"
        // -->
        registerTag(ElementTag.class, "is_day", (attribute, world) -> {
            return new ElementTag(NMSHandler.worldHelper.isDay(world.getWorld()));
        });

        // <--[tag]
        // @attribute <WorldTag.is_night>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether it is considered night in this world. Players are typically allowed to sleep at this time.
        // Note that in certain worlds, this and <@link tag WorldTag.is_day> can both be 'false'! (The nether, for example!)
        // In typical worlds, this is 'true' if <@link tag WorldTag.sky_darkness> is 4 or higher.
        // To check the current time without storm interference, see <@link tag WorldTag.time> and related tags.
        //
        // @example
        // # Narrates a warning if it is currently nighttime in the player's world.
        // - if <player.world.is_night>:
        //     - narrate "Watch out, it is nighttime!"
        // -->
        registerTag(ElementTag.class, "is_night", (attribute, world) -> {
            return new ElementTag(NMSHandler.worldHelper.isNight(world.getWorld()));
        });

        // <--[tag]
        // @attribute <WorldTag.first_dragon_killed>
        // @returns ElementTag(Boolean)
        // @mechanism WorldTag.first_dragon_killed
        // @description
        // Returns whether the ender dragon has been killed in this world before.
        // Only works if the world is an end world.
        //
        // @example
        // # Narrates whether the first ender dragon has been killed in the End world.
        // - narrate "First dragon killed: <world[world_the_end].first_dragon_killed>"
        // -->
        registerTag(ElementTag.class, "first_dragon_killed", (attribute, object) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                attribute.echoError("Provided world is not an end world!");
                return null;
            }
            return new ElementTag(battle.hasBeenPreviouslyKilled());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name respawn_dragon
        // @input None
        // @description
        // Initiates the respawn sequence of the ender dragon as if a player placed 4 end crystals on the portal.
        // Only works if the world is an end world.
        //
        // @example
        // # Initiates the ender dragon respawn sequence in the End world.
        // - adjust <world[world_the_end]> respawn_dragon
        // -->
        tagProcessor.registerMechanism("respawn_dragon", false, (object, mechanism) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                mechanism.echoError("Provided world is not an end world!");
                return;
            }
            if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_20)) { // workaround for upstream bug
                battle.initiateRespawn(List.of());
            }
            else {
                battle.initiateRespawn();
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name reset_crystals
        // @input None
        // @description
        // Resets the end crystals located on the obsidian pillars in this world.
        // Only works if the world is an end world.
        //
        // @example
        // # Resets the end crystals on the obsidian pillars in the End world.
        // - adjust <world[world_the_end]> reset_crystals
        // -->
        tagProcessor.registerMechanism("reset_crystals", false, (object, mechanism) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                mechanism.echoError("Provided world is not an end world!");
                return;
            }
            battle.resetCrystals();
        });

        // <--[mechanism]
        // @object WorldTag
        // @name respawn_phase
        // @input ElementTag
        // @description
        // Set the current respawn phase of the ender dragon. Valid phases can be found at <@link url https://jd.papermc.io/paper/1.21.3/org/bukkit/boss/DragonBattle.RespawnPhase.html>
        // Only works if the world is an end world.
        //
        // @example
        // # Sets the ender dragon respawn phase in the End world to start.
        // - adjust <world[world_the_end]> respawn_phase:start
        // -->
        tagProcessor.registerMechanism("respawn_phase", false, ElementTag.class, (object, mechanism, input) -> {
            DragonBattle battle = object.getWorld().getEnderDragonBattle();
            if (battle == null) {
                mechanism.echoError("Provided world is not an end world!");
                return;
            }
            if (mechanism.requireEnum(DragonBattle.RespawnPhase.class)) {
                battle.setRespawnPhase(input.asEnum(DragonBattle.RespawnPhase.class));
            }
        });

        if (NMSHandler.getVersion().isAtLeast(NMSVersion.v1_20)) {

            // <--[mechanism]
            // @object WorldTag
            // @name first_dragon_killed
            // @input ElementTag(Boolean)
            // @description
            // Set whether the first ender dragon was killed already.
            // Toggling this value won't really affect anything in the end world, but may be useful when creating custom end worlds.
            // Only works if the world is an end world.
            // @tags
            // <WorldTag.first_dragon_killed>
            //
            // @example
            // # Marks the first ender dragon as already killed in the End world.
            // - adjust <world[world_the_end]> first_dragon_killed:true
            // -->
            tagProcessor.registerMechanism("first_dragon_killed", false, ElementTag.class, (object, mechanism, input) -> {
                DragonBattle battle = object.getWorld().getEnderDragonBattle();
                if (battle == null) {
                    mechanism.echoError("Provided world is not an end world!");
                    return;
                }
                if (mechanism.requireBoolean()) {
                    battle.setPreviouslyKilled(input.asBoolean());
                }
            });
        }

        // <--[mechanism]
        // @object WorldTag
        // @name ambient_spawn_limit
        // @input ElementTag(Number)
        // @description
        // Sets the limit for number of ambient mobs that can spawn in a chunk in this world.
        // @tags
        // <WorldTag.ambient_spawn_limit>
        //
        // @example
        // # Sets the ambient mob spawn limit per chunk in the player's world to 15.
        // - adjust <player.world> ambient_spawn_limit:15
        // -->
        tagProcessor.registerMechanism("ambient_spawn_limit", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                object.getWorld().setAmbientSpawnLimit(input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name animal_spawn_limit
        // @input ElementTag(Number)
        // @description
        // Sets the limit for number of animals that can spawn in a chunk in this world.
        // @tags
        // <WorldTag.animal_spawn_limit>
        //
        // @example
        // # Sets the animal spawn limit per chunk in the player's world to 10.
        // - adjust <player.world> animal_spawn_limit:10
        // -->
        tagProcessor.registerMechanism("animal_spawn_limit", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                object.getWorld().setAnimalSpawnLimit(input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name auto_save
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the world will automatically save edits.
        // @tags
        // <WorldTag.auto_save>
        //
        // @example
        // # Enables automatic world saving for the main world.
        // - adjust <world[world]> auto_save:true
        // -->
        tagProcessor.registerMechanism("auto_save", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getWorld().setAutoSave(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name difficulty
        // @input ElementTag
        // @description
        // Sets the difficulty level of this world.
        // Possible values: Peaceful, Easy, Normal, Hard.
        // @tags
        // <WorldTag.difficulty>
        //
        // @example
        // # Sets the difficulty of the player's world to hard.
        // - adjust <player.world> difficulty:hard
        // -->
        tagProcessor.registerMechanism("difficulty", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireEnum(Difficulty.class)) {
                object.getWorld().setDifficulty(input.asEnum(Difficulty.class));
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name hardcore
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the world is hardcore mode.
        // @tags
        // <WorldTag.hardcore>
        //
        // @example
        // # Enables hardcore mode in the player's world.
        // - adjust <player.world> hardcore:true
        // -->
        tagProcessor.registerMechanism("hardcore", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getWorld().setHardcore(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name save
        // @input None
        // @description
        // Saves the world to file.
        //
        // @example
        // # Saves the main world to disk.
        // - adjust <world[world]> save
        // -->
        tagProcessor.registerMechanism("save", false, (object, mechanism) -> {
            object.getWorld().save();
        });

        // <--[mechanism]
        // @object WorldTag
        // @name destroy
        // @input None
        // @description
        // Unloads the world from the server without saving chunks, then destroys all data that is part of the world.
        // Require config setting 'Commands.Delete.Allow file deletion'.
        //
        // @example
        // # Unloads and permanently deletes a temporary world from disk.
        // - adjust <world[temp_world]> destroy
        // -->
        tagProcessor.registerMechanism("destroy", false, (object, mechanism) -> {
            File folder = object.getWorld().getWorldFolder();
            object.unloadWorldClean(mechanism, false);
            if (object.getWorld() != null) {
                return;
            }
            if (!CoreConfiguration.allowFileDeletion) {
                mechanism.echoError("Unable to destroy world due to config setting, refer to 'WorldTag.destroy' meta documentation.");
                return;
            }
            try {
                CoreUtilities.deleteDirectory(folder);
            }
            catch (Exception ex) {
                Debug.echoError(ex);
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name force_unload
        // @input None
        // @description
        // Unloads the world from the server without saving chunks.
        //
        // @example
        // # Forcefully unloads a temporary world without saving its chunks.
        // - adjust <world[temp_world]> force_unload
        // -->
        tagProcessor.registerMechanism("force_unload", false, (object, mechanism) -> {
            object.unloadWorldClean(mechanism, false);
        });

        // <--[mechanism]
        // @object WorldTag
        // @name full_time
        // @input ElementTag(Number)
        // @description
        // Sets the in-game time on the server.
        // @tags
        // <WorldTag.time.full>
        //
        // @example
        // # Sets the full in-game time of the player's world to 24000 ticks.
        // - adjust <player.world> full_time:24000
        // -->
        tagProcessor.registerMechanism("full_time", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                object.getWorld().setFullTime(input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name keep_spawn
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the world's spawn area should be kept loaded into memory.
        // @tags
        // <WorldTag.keep_spawn>
        //
        // @example
        // # Keeps the main world's spawn area loaded in memory.
        // - adjust <world[world]> keep_spawn:true
        // -->
        tagProcessor.registerMechanism("keep_spawn", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getWorld().setKeepSpawnInMemory(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name monster_spawn_limit
        // @input ElementTag(Number)
        // @description
        // Sets the limit for number of monsters that can spawn in a chunk in this world.
        // @tags
        // <WorldTag.monster_spawn_limit>
        //
        // @example
        // # Sets the monster spawn limit per chunk in the player's world to 70.
        // - adjust <player.world> monster_spawn_limit:70
        // -->
        tagProcessor.registerMechanism("monster_spawn_limit", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                object.getWorld().setMonsterSpawnLimit(input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name allow_pvp
        // @input ElementTag(Boolean)
        // @description
        // Sets whether player versus player combat is allowed in this world.
        // @tags
        // <WorldTag.allows_pvp>
        //
        // @example
        // # Disables player versus player combat in the main world.
        // - adjust <world[world]> allow_pvp:false
        // -->
        tagProcessor.registerMechanism("allow_pvp", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getWorld().setPVP(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name spawn_location
        // @input LocationTag
        // @description
        // Sets the spawn location of this world. (This ignores the world value of the LocationTag.)
        // @tags
        // <WorldTag.spawn_location>
        //
        // @example
        // # Sets the spawn location of the player's world to the player's current location.
        // - adjust <player.world> spawn_location:<player.location>
        // -->
        tagProcessor.registerMechanism("spawn_location", false, LocationTag.class, (object, mechanism, input) -> {
            object.getWorld().setSpawnLocation(input.getBlockX(), input.getBlockY(), input.getBlockZ(), input.getYaw());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name storming
        // @input ElementTag(Boolean)
        // @description
        // Sets whether there is a storm.
        // @tags
        // <WorldTag.has_storm>
        //
        // @example
        // # Starts a storm in the player's world.
        // - adjust <player.world> storming:true
        // -->
        tagProcessor.registerMechanism("storming", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getWorld().setStorm(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name thunder_duration
        // @input DurationTag
        // @description
        // Sets the duration of thunder.
        // @tags
        // <WorldTag.thunder_duration>
        //
        // @example
        // # Sets the remaining thunder duration in the player's world to 5 minutes.
        // - adjust <player.world> thunder_duration:5m
        // -->
        tagProcessor.registerMechanism("thunder_duration", false, DurationTag.class, (object, mechanism, input) -> {
            object.getWorld().setThunderDuration(input.getTicksAsInt());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name thundering
        // @input ElementTag(Boolean)
        // @description
        // Sets whether it is thundering.
        // @tags
        // <WorldTag.thundering>
        //
        // @example
        // # Enables thunder in the player's world.
        // - adjust <player.world> thundering:true
        // -->
        tagProcessor.registerMechanism("thundering", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getWorld().setThundering(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name ticks_per_animal_spawns
        // @input DurationTag
        // @description
        // Sets the time between animal spawns.
        // @tags
        // <WorldTag.ticks_per_animal_spawn>
        //
        // @example
        // # Sets the time between animal spawn attempts in the player's world to 20 seconds.
        // - adjust <player.world> ticks_per_animal_spawns:20s
        // -->
        tagProcessor.registerMechanism("ticks_per_animal_spawns", false, DurationTag.class, (object, mechanism, input) -> {
            object.getWorld().setTicksPerAnimalSpawns(input.getTicksAsInt());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name ticks_per_monster_spawns
        // @input DurationTag
        // @description
        // Sets the time between monster spawns.
        // @tags
        // <WorldTag.ticks_per_monster_spawn>
        //
        // @example
        // # Sets the time between monster spawn attempts in the player's world to 1 tick.
        // - adjust <player.world> ticks_per_monster_spawns:1t
        // -->
        tagProcessor.registerMechanism("ticks_per_monster_spawns", false, DurationTag.class, (object, mechanism, input) -> {
            object.getWorld().setTicksPerMonsterSpawns(input.getTicksAsInt());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name time
        // @input ElementTag(Number)
        // @description
        // Sets the relative in-game time on the server.
        // @tags
        // <WorldTag.time>
        //
        // @example
        // # Sets the relative time of day in the player's world to noon.
        // - adjust <player.world> time:6000
        // -->
        tagProcessor.registerMechanism("time", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                object.getWorld().setTime(input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name unload
        // @input None
        // @description
        // Unloads the world from the server and saves chunks.
        //
        // @example
        // # Saves chunks and unloads a temporary world from the server.
        // - adjust <world[temp_world]> unload
        // -->
        tagProcessor.registerMechanism("unload", false, (object, mechanism) -> {
            object.unloadWorldClean(mechanism, true);
        });

        // <--[mechanism]
        // @object WorldTag
        // @name water_animal_spawn_limit
        // @input ElementTag(Number)
        // @description
        // Sets the limit for number of water animals that can spawn in a chunk in this world.
        // @tags
        // <WorldTag.water_animal_spawn_limit>
        //
        // @example
        // # Sets the water animal spawn limit per chunk in the player's world to 5.
        // - adjust <player.world> water_animal_spawn_limit:5
        // -->
        tagProcessor.registerMechanism("water_animal_spawn_limit", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                object.getWorld().setWaterAnimalSpawnLimit(input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name weather_duration
        // @input DurationTag
        // @description
        // Set the remaining time of the current conditions.
        // @tags
        // <WorldTag.weather_duration>
        //
        // @example
        // # Sets the remaining duration of the current weather in the player's world to 10 minutes.
        // - adjust <player.world> weather_duration:10m
        // -->
        tagProcessor.registerMechanism("weather_duration", false, DurationTag.class, (object, mechanism, input) -> {
            object.getWorld().setWeatherDuration(input.getTicksAsInt());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name advance_ticks
        // @input ElementTag(Number)
        // @description
        // Advances this world's day the specified number of ticks WITHOUT firing any events.
        // Useful for manually adjusting the daylight cycle without firing an event every tick, for example.
        //
        // @example
        // # Advances the time in the player's world by 1000 ticks without firing events.
        // - adjust <player.world> advance_ticks:1000
        // -->
        tagProcessor.registerMechanism("advance_ticks", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireInteger()) {
                NMSHandler.worldHelper.setDayTime(object.getWorld(), object.getWorld().getFullTime() + input.asInt());
            }
        });

        // <--[mechanism]
        // @object WorldTag
        // @name duration_since_created
        // @input DurationTag
        // @description
        // Changes the world's internal time-since-created value.
        // @tags
        // <WorldTag.duration_since_created>
        //
        // @example
        // # Sets the main world's internal time-since-created value to 1 day.
        // - adjust <world[world]> duration_since_created:1d
        // -->
        tagProcessor.registerMechanism("duration_since_created", false, DurationTag.class, (object, mechanism, input) -> {
            NMSHandler.worldHelper.setGameTime(object.getWorld(), input.getTicks());
        });

        // <--[mechanism]
        // @object WorldTag
        // @name skip_night
        // @input None
        // @description
        // Skips to the next day as if enough players slept through the night.
        // NOTE: This ignores the advance_time gamerule!
        //
        // @example
        // # Skips the night in the player's world as if players slept until morning.
        // - adjust <player.world> skip_night
        // -->
        tagProcessor.registerMechanism("skip_night", false, (object, mechanism) -> {
            // general logic from NMS world tick
            World world = object.getWorld();
            long worldTime = world.getFullTime();
            long nextDay = worldTime + 24000L;
            long skipAmount = nextDay - nextDay % 24000L - worldTime;
            TimeSkipEvent event = createNightSkipEvent(world, skipAmount);
            if (event != null) {
                Bukkit.getPluginManager().callEvent(event);
                if (event.isCancelled()) {
                    return;
                }
                skipAmount = event.getSkipAmount();
            }
            NMSHandler.worldHelper.setDayTime(world, worldTime + skipAmount);
            NMSHandler.worldHelper.wakeUpAllPlayers(world);
            // minor change: prior to 1.18, hasStorm/isRaining was not checked
            if (object.getGameRuleOrDefault(GameRuleReflect.WEATHER_CYCLE_GAMERULE) && world.hasStorm()) {
                NMSHandler.worldHelper.clearWeather(world);
            }
        });
    }

    private static volatile java.lang.reflect.Constructor<TimeSkipEvent> timeSkipEventConstructor;
    private static volatile Object timeSkipNightReason;

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static TimeSkipEvent createNightSkipEvent(World world, long skipAmount) {
        try {
            if (timeSkipEventConstructor == null || timeSkipNightReason == null) {
                for (java.lang.reflect.Constructor<?> ctor : TimeSkipEvent.class.getConstructors()) {
                    Class<?>[] params = ctor.getParameterTypes();
                    if (params.length == 3 && params[0] == World.class && params[1].isEnum() && params[2] == long.class) {
                        timeSkipNightReason = Enum.valueOf((Class<? extends Enum>) params[1], "NIGHT_SKIP");
                        timeSkipEventConstructor = (java.lang.reflect.Constructor<TimeSkipEvent>) ctor;
                        break;
                    }
                }
            }
            if (timeSkipEventConstructor != null && timeSkipNightReason != null) {
                return timeSkipEventConstructor.newInstance(world, timeSkipNightReason, skipAmount);
            }
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
        return null;
    }

    public static ObjectTagProcessor<WorldTag> tagProcessor = new ObjectTagProcessor<>();

    public static <R extends ObjectTag> void registerTag(Class<R> returnType, String name, TagRunnable.ObjectInterface<WorldTag, R> runnable, String... variants) {
        tagProcessor.registerTag(returnType, name, (attribute, object) -> {
            if (object.getWorld() == null) {
                attribute.echoError("World '" + object.world_name + "' is unloaded, cannot process tag.");
                return null;
            }
            return runnable.run(attribute, object);
        }, variants);
    }

    @Override
    public ObjectTag getObjectAttribute(Attribute attribute) {
        return tagProcessor.getObjectAttribute(this, attribute);
    }

    @Override
    public void adjust(Mechanism mechanism) {
        if (getWorld() == null) {
            mechanism.echoError("World '" + world_name + "' is unloaded, cannot adjust.");
            return;
        }
        tagProcessor.processMechanism(this, mechanism);
    }

    public void applyProperty(Mechanism mechanism) {
        mechanism.echoError("Cannot apply properties to a world!");
    }

    public void unloadWorldClean(Mechanism mechanism, boolean doSave) {
        for (Player pl : new ArrayList<>(getWorld().getPlayers())) {
            if (pl.isOnline()) {
                mechanism.echoError("For WorldTag." + mechanism.getName() + " mechanism, Player " + pl.getUniqueId() + "/" + pl.getName() + " is inside world and will be kicked.");
                pl.kickPlayer("World being destroyed.");
            }
        }
        if (!Bukkit.getServer().unloadWorld(getWorld(), doSave)) {
            mechanism.echoError("WorldTag." + mechanism.getName() + " for world " + world_name + " was refused by the System. Are you sure (A) this world is even loaded, (B) all players have been removed, and (C) this is not the default world?");
        }
    }

    @Override
    public boolean advancedMatches(String matcher, TagContext context) {
        String matcherLow = CoreUtilities.toLowerCase(matcher);
        if (matcherLow.equals("world")) {
            return true;
        }
        if (matcherLow.startsWith("world_flagged:")) {
            return BukkitScriptEvent.coreFlaggedCheck(matcher.substring("world_flagged:".length()), getFlagTracker());
        }
        return BukkitScriptEvent.runGenericCheck(matcher, getName());
    }
}
