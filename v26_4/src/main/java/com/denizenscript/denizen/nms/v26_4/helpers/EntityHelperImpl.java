package com.denizenscript.denizen.nms.v26_4.helpers;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.nms.interfaces.EntityHelper;
import com.denizenscript.denizen.nms.v26_4.Handler;
import com.denizenscript.denizen.nms.v26_4.impl.network.handlers.AbstractListenerPlayInImpl;
import com.denizenscript.denizen.nms.v26_4.impl.network.handlers.DenizenNetworkManagerImpl;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.properties.entity.EntityState;
import com.denizenscript.denizen.utilities.PaperAPITools;
import com.denizenscript.denizen.utilities.Utilities;
import com.denizenscript.denizen.utilities.packets.NetworkInterceptHelper;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.denizenscript.denizencore.scripts.commands.core.ReflectionSetCommand;
import com.denizenscript.denizencore.utilities.ReflectionHelper;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import com.denizenscript.denizencore.utilities.text.StringHolder;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.kyori.adventure.nbt.CompoundBinaryTag;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerLookAtPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.dedicated.DedicatedPlayerList;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.block.data.BlockData;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.CraftCreatureSpawner;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.bukkit.craftbukkit.entity.*;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.util.CraftChatMessage;
import org.bukkit.entity.*;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.network.protocol.game.VecDelta;
import net.minecraft.network.protocol.game.VecDeltaCodec;

public class EntityHelperImpl extends EntityHelper {

    public static final MethodHandle ENTITY_ONGROUND_SETTER = ReflectionHelper.getFinalSetter(net.minecraft.world.entity.Entity.class, "onGround", boolean.class);

    public static final EntityDataAccessor<Boolean> ENDERMAN_DATA_ACCESSOR_SCREAMING = ReflectionHelper.getFieldValue(Enderman.class, "DATA_CREEPY", null);

    @Override
    public void setInvisible(Entity entity, boolean invisible) {
        ((CraftEntity) entity).getHandle().setInvisible(invisible);
    }

    @Override
    public boolean isInvisible(Entity entity) {
        return ((CraftEntity) entity).getHandle().isInvisible();
    }

    @Override
    public void setPose(Entity entity, Pose pose) {
        ((CraftEntity) entity).getHandle().setPose(net.minecraft.world.entity.Pose.values()[pose.ordinal()]);
    }

    @Override
    public double getDamageTo(LivingEntity attacker, Entity target) {
        double damage = 0;
        AttributeInstance attrib = attacker.getAttribute(Attribute.ATTACK_DAMAGE);
        if (attrib != null) {
            damage = attrib.getValue();
        }
        if (damage <= 0) {
            return 0;
        }
        if (target == null) {
            // Target is required as of MC 1.21, so if unspecified just assume target is equivalent to attacker
            target = attacker;
        }
        DamageSource source;
        net.minecraft.world.entity.Entity nmsTarget = ((CraftEntity) target).getHandle();
        ServerLevel nmsWorld = ((CraftWorld) attacker.getWorld()).getHandle();
        if (attacker instanceof CraftPlayer playerAttacker) {
            source = nmsTarget.level().damageSources().playerAttack(playerAttacker.getHandle());
        }
        else {
            source = nmsTarget.level().damageSources().mobAttack(((CraftLivingEntity) attacker).getHandle());
        }
        net.minecraft.world.entity.LivingEntity nmsLivingTarget = nmsTarget instanceof net.minecraft.world.entity.LivingEntity living ? living : null;
        if (nmsLivingTarget != null ? nmsLivingTarget.isInvulnerableTo(nmsWorld, source) : nmsTarget.isInvulnerableToBase(source)) {
            return 0;
        }
        if (attacker.getEquipment() != null) {
            damage = EnchantmentHelper.modifyDamage(nmsWorld, CraftItemStack.asNMSCopy(attacker.getEquipment().getItemInMainHand()), nmsTarget, source, (float) damage);
        }
        if (nmsLivingTarget == null) {
            return damage;
        }
        damage = CombatRules.getDamageAfterAbsorb(nmsLivingTarget, (float) damage, source, (float) nmsLivingTarget.getArmorValue(), (float) nmsLivingTarget.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
        float enchantDamageModifier = EnchantmentHelper.getDamageProtection(nmsWorld, nmsLivingTarget, source);
        if (enchantDamageModifier > 0) {
            damage = CombatRules.getDamageAfterMagicAbsorb((float) damage, enchantDamageModifier);
        }
        return damage;
    }

    public static final MethodHandle LIVINGENTITY_AUTOSPINATTACK_SETTER = ReflectionHelper.getFinalSetter(net.minecraft.world.entity.LivingEntity.class, "autoSpinAttackTicks");
    public static final MethodHandle LIVINGENTITY_SETLIVINGENTITYFLAG = ReflectionHelper.getMethodHandle(net.minecraft.world.entity.LivingEntity.class, "setLivingEntityFlag", int.class, boolean.class);

    @Override
    public void setRiptide(Entity entity, boolean state) {
        try {
            net.minecraft.world.entity.LivingEntity nmsEntity = ((CraftLivingEntity) entity).getHandle();
            LIVINGENTITY_AUTOSPINATTACK_SETTER.invoke(nmsEntity, state ? 0 : 1);
            LIVINGENTITY_SETLIVINGENTITYFLAG.invoke(nmsEntity, 4, true);
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
    }

    @Override
    public void forceInteraction(Player player, Location location) {
        ServerPlayer nmsPlayer = ((CraftPlayer) player).getHandle();
        ServerLevel nmsLevel = ((CraftWorld) location.getWorld()).getHandle();
        BlockState blockState = BlockHelperImpl.getNMSState(location.getBlock());
        BlockHitResult hitResult = new BlockHitResult(new Vec3(location.getX(), location.getY(), location.getZ()), Direction.UP, Handler.toBlockPos(location), false);
        InteractionResult result = blockState.useItemOn(nmsPlayer.getMainHandItem(), nmsLevel, nmsPlayer, InteractionHand.MAIN_HAND, hitResult);
        if (result instanceof InteractionResult.TryEmptyHandInteraction) {
            blockState.useWithoutItem(nmsLevel, nmsPlayer, hitResult);
        }
    }

    @Override
    public CompoundBinaryTag getNbtData(Entity entity) {
        CompoundTag nmsTag = Handler.useValueOutput(((CraftEntity) entity).getHandle()::saveAsPassenger);
        return NBTAdapter.toAPI(nmsTag);
    }

    @Override
    public void setNbtData(Entity entity, CompoundBinaryTag compoundTag) {
        Handler.useValueInput(NBTAdapter.toNMS(compoundTag), ((CraftEntity) entity).getHandle()::load);
    }

    /*
        Entity Movement
     */

    private final static Map<UUID, BukkitTask> followTasks = new HashMap<>();

    @Override
    public void stopFollowing(Entity follower) {
        if (follower == null) {
            return;
        }
        UUID uuid = follower.getUniqueId();
        BukkitTask task = followTasks.remove(uuid);
        if (task != null) {
            task.cancel();
        }
    }

    @Override
    public void stopWalking(Entity entity) {
        if (((CraftEntity) entity).getHandle() instanceof Mob nmsMob) {
            nmsMob.getNavigation().stop();
        }
    }

    @Override
    public void follow(final Entity target, final Entity follower, final double speed, final double lead,
                       final double maxRange, final boolean allowWander, final boolean teleport) {
        if (target == null || follower == null) {
            return;
        }

        final net.minecraft.world.entity.Entity nmsEntityFollower = ((CraftEntity) follower).getHandle();
        if (!(nmsEntityFollower instanceof Mob nmsFollower)) {
            return;
        }
        final PathNavigation followerNavigation = nmsFollower.getNavigation();

        UUID uuid = follower.getUniqueId();

        BukkitTask oldTask = followTasks.remove(uuid);
        if (oldTask != null) {
            oldTask.cancel();
        }

        final int locationNearInt = (int) Math.floor(lead);
        final boolean hasMax = maxRange > lead;

        followTasks.put(uuid, new BukkitRunnable() {

            private boolean inRadius = false;

            public void run() {
                if (!target.isValid() || !follower.isValid()) {
                    this.cancel();
                    followTasks.remove(uuid);
                    return;
                }
                followerNavigation.setSpeedModifier(2D);
                Location targetLocation = target.getLocation();
                Path path;

                if (hasMax && !Utilities.checkLocation(targetLocation, follower.getLocation(), maxRange)
                        && !target.isDead() && target.isOnGround()) {
                    if (!inRadius) {
                        if (teleport) {
                            follower.teleport(Utilities.getWalkableLocationNear(targetLocation, locationNearInt));
                        }
                        else {
                            cancel();
                            followTasks.remove(uuid);
                            return;
                        }
                    }
                    else {
                        inRadius = false;
                        path = followerNavigation.createPath(targetLocation.getX(), targetLocation.getY(), targetLocation.getZ(), 0);
                        if (path != null) {
                            followerNavigation.moveTo(path, 1D);
                            followerNavigation.setSpeedModifier(2D);
                        }
                    }
                }
                else if (!inRadius && !Utilities.checkLocation(targetLocation, follower.getLocation(), lead)) {
                    path = followerNavigation.createPath(targetLocation.getX(), targetLocation.getY(), targetLocation.getZ(), 0);
                    if (path != null) {
                        followerNavigation.moveTo(path, 1D);
                        followerNavigation.setSpeedModifier(2D);
                    }
                }
                else {
                    inRadius = true;
                }
                if (inRadius && !allowWander) {
                    followerNavigation.stop();
                }
                nmsFollower.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
            }
        }.runTaskTimer(NMSHandler.getJavaPlugin(), 0, 10));
    }

    @Override
    public void walkTo(final LivingEntity entity, Location location, Double speed, final Runnable callback) {
        if (entity == null || location == null) {
            if (callback != null) {
                Bukkit.getScheduler().runTask(NMSHandler.getJavaPlugin(), callback);
            }
            return;
        }
        net.minecraft.world.entity.Entity nmsEntity = ((CraftEntity) entity).getHandle();
        if (!(nmsEntity instanceof final Mob nmsMob)) {
            if (callback != null) {
                Bukkit.getScheduler().runTask(NMSHandler.getJavaPlugin(), callback);
            }
            return;
        }
        final PathNavigation entityNavigation = nmsMob.getNavigation();
        final Path path;
        final boolean aiDisabled = !entity.hasAI();
        if (aiDisabled) {
            entity.setAI(true);
            try {
                ENTITY_ONGROUND_SETTER.invoke(nmsMob, true);
            }
            catch (Throwable ex) {
                Debug.echoError(ex);
            }
        }
        path = entityNavigation.createPath(location.getX(), location.getY(), location.getZ(), 1);
        if (path != null) {
            nmsMob.getGoalSelector().enableControlFlag(Goal.Flag.MOVE);
            entityNavigation.moveTo(path, 1D);
            final double oldSpeed = nmsMob.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
            if (speed != null) {
                nmsMob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed);
            }
            new BukkitRunnable() {
                @Override
                public void run() {
                    if (!entity.isValid()) {
                        if (callback != null) {
                            callback.run();
                        }
                        cancel();
                        return;
                    }
                    if (aiDisabled && entity instanceof Wolf wolf) {
                        wolf.setAngry(false);
                    }
                    if (entityNavigation.isDone() || path.isDone()) {
                        if (callback != null) {
                            callback.run();
                        }
                        if (speed != null) {
                            nmsMob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(oldSpeed);
                        }
                        if (aiDisabled) {
                            entity.setAI(false);
                        }
                        cancel();
                    }
                }
            }.runTaskTimer(NMSHandler.getJavaPlugin(), 1, 1);
        }
        //if (!Utilities.checkLocation(location, entity.getLocation(), 20)) {
        // TODO: generate waypoints to the target location?
        else {
            entity.teleport(location);
            if (aiDisabled) {
                entity.setAI(false);
            }
            if (callback != null) {
                Bukkit.getScheduler().runTask(NMSHandler.getJavaPlugin(), callback);
            }
        }
    }

    @Override
    public void sendAllUpdatePackets(Entity entity) {
        ChunkMap tracker = ((ServerLevel) ((CraftEntity) entity).getHandle().level()).getChunkSource().chunkMap;
        ChunkMap.TrackedEntity entityTracker = tracker.entityMap.get(entity.getEntityId());
        if (entityTracker == null) {
            return;
        }
        try {
            ServerEntity serverEntity = (ServerEntity) PacketHelperImpl.ENTITY_TRACKER_ENTRY_GETTER.get(entityTracker);
            serverEntity.sendChanges();
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
    }

    /*
        Hide Entity
     */

    @Override
    public void sendHidePacket(Player pl, Entity entity) {
        if (entity instanceof Player player) {
            pl.hidePlayer(Denizen.getInstance(), player);
            return;
        }
        ServerPlayer nmsPlayer = ((CraftPlayer) pl).getHandle();
        if (nmsPlayer.connection != null && !pl.equals(entity)) {
            ChunkMap.TrackedEntity entry = nmsPlayer.level().getChunkSource().chunkMap.entityMap.get(entity.getEntityId());
            if (entry != null) {
                entry.removePlayer(nmsPlayer);
            }
            if (Denizen.supportsPaper) { // Workaround for Paper issue
                nmsPlayer.connection.send(new ClientboundRemoveEntitiesPacket(entity.getEntityId()));
            }
        }
    }

    @Override
    public void sendShowPacket(Player pl, Entity entity) {
        if (entity instanceof Player player) {
            pl.showPlayer(Denizen.getInstance(), player);
            return;
        }
        ServerPlayer nmsPlayer = ((CraftPlayer) pl).getHandle();
        if (nmsPlayer.connection != null && !pl.equals(entity)) {
            ChunkMap.TrackedEntity entry = nmsPlayer.level().getChunkSource().chunkMap.entityMap.get(entity.getEntityId());
            if (entry != null) {
                entry.removePlayer(nmsPlayer);
                entry.updatePlayer(nmsPlayer);
            }
        }
    }

    @Override
    public void rotate(Entity entity, float yaw, float pitch) {
        // If this entity is a real player instead of a player type NPC,
        // it will appear to be online
        if (entity instanceof Player player && player.isOnline()) {
            NetworkInterceptHelper.enable();
            float relYaw = (yaw - entity.getLocation().getYaw()) % 360;
            if (relYaw > 180) {
                relYaw -= 360;
            }
            final float actualRelYaw = relYaw;
            float relPitch = pitch - entity.getLocation().getPitch();
            NMSHandler.packetHelper.sendRelativeLookPacket(player, actualRelYaw, relPitch);
        }
        else if (entity instanceof LivingEntity) {
            if (entity instanceof EnderDragon) {
                yaw = normalizeYaw(yaw - 180);
            }
            look(entity, yaw, pitch);
        }
        else {
            net.minecraft.world.entity.Entity handle = ((CraftEntity) entity).getHandle();
            handle.setYRot(yaw - 360);
            handle.setXRot(pitch);
        }
    }

    @Override
    public float getBaseYaw(LivingEntity entity) {
        return ((CraftLivingEntity) entity).getHandle().yBodyRot;
    }

    @Override
    public void look(Entity entity, float yaw, float pitch) {
        net.minecraft.world.entity.Entity handle = ((CraftEntity) entity).getHandle();
        if (handle == null) {
            Debug.echoError("Cannot set look direction for unspawned entity " + entity.getUniqueId());
            return;
        }
        handle.setYRot(yaw);
        if (handle instanceof net.minecraft.world.entity.LivingEntity nmsLivingEntity) {
            while (yaw < -180.0F) {
                yaw += 360.0F;
            }
            while (yaw >= 180.0F) {
                yaw -= 360.0F;
            }
            nmsLivingEntity.yBodyRotO = yaw;
            if (!(handle instanceof net.minecraft.world.entity.player.Player)) {
                nmsLivingEntity.setYBodyRot(yaw);
            }
            nmsLivingEntity.setYHeadRot(yaw);
        }
        handle.setXRot(pitch);
    }

    private static HitResult rayTrace(World world, Vector start, Vector end) {
        try {
            NMSHandler.chunkHelper.changeChunkServerThread(world);
            return ((CraftWorld) world).getHandle().clip(new ClipContext(new Vec3(start.getX(), start.getY(), start.getZ()),
                    new Vec3(end.getX(), end.getY(), end.getZ()),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, CollisionContext.empty()));
        }
        finally {
            NMSHandler.chunkHelper.restoreServerThread(world);
        }
    }

    @Override
    public boolean canTrace(World world, Vector start, Vector end) {
        HitResult pos = rayTrace(world, start, end);
        if (pos == null) {
            return true;
        }
        return pos.getType() == HitResult.Type.MISS;
    }

    @Override
    public void snapPositionTo(Entity entity, Vector vector) {
        ((CraftEntity) entity).getHandle().setPosRaw(vector.getX(), vector.getY(), vector.getZ());
    }

    @Override
    public void move(Entity entity, Vector vector) {
        ((CraftEntity) entity).getHandle().move(MoverType.SELF, new Vec3(vector.getX(), vector.getY(), vector.getZ()));
    }

    @Override
    public boolean internalLook(Player player, Location at) {
        PacketHelperImpl.send(player, new ClientboundPlayerLookAtPacket(EntityAnchorArgument.Anchor.EYES, at.getX(), at.getY(), at.getZ()));
        return true;
    }

    public static long entityToPacket(double x) {
        return Mth.lfloor(x * 4096.0D);
    }

    @Override
    public void fakeMove(Entity entity, Vector vector) {
        // 26.3 carries the movement as one VecDelta instead of three packed shorts, and the codec is what turns an
        // offset into one. A fresh codec has a zero base, so encoding the vector straight away yields exactly that offset.
        VecDelta delta = new VecDeltaCodec().tryEncode(new Vec3(vector.getX(), vector.getY(), vector.getZ()));
        if (delta == null) {
            delta = VecDelta.ZERO;
        }
        ClientboundMoveEntityPacket packet = new ClientboundMoveEntityPacket.Pos(entity.getEntityId(), delta, entity.isOnGround());
        for (Player player : getPlayersThatSee(entity)) {
            PacketHelperImpl.send(player, packet);
        }
    }

    @Override
    public void fakeTeleport(Entity entity, Location location) {
        net.minecraft.world.entity.Entity nmsEntity = ((CraftEntity) entity).getHandle();
        Vec3 position = new Vec3(location.getX(), location.getY(), location.getZ());
        Vec3 deltaMovement = nmsEntity.getDeltaMovement();
        float yRot = location.getYaw();
        float xRot = location.getPitch();
        PositionMoveRotation positionMoveRotation = new PositionMoveRotation(position, deltaMovement, yRot, xRot);
        ClientboundTeleportEntityPacket packet = new ClientboundTeleportEntityPacket(entity.getEntityId(), positionMoveRotation, Collections.emptySet(), entity.isOnGround());
        for (Player player : getPlayersThatSee(entity)) {
            PacketHelperImpl.send(player, packet);
        }
    }

    @Override
    public void clientResetLoc(Entity entity) {
        ClientboundTeleportEntityPacket packet = new ClientboundTeleportEntityPacket(entity.getEntityId(), PositionMoveRotation.of(((CraftEntity) entity).getHandle()), Set.of(), entity.isOnGround());
        for (Player player : getPlayersThatSee(entity)) {
            PacketHelperImpl.send(player, packet);
        }
    }

    @Override
    public void teleport(Entity entity, Location loc) {
        net.minecraft.world.entity.Entity nmsEntity = ((CraftEntity) entity).getHandle();
        nmsEntity.setYRot(loc.getYaw());
        nmsEntity.setXRot(loc.getPitch());
        if (nmsEntity instanceof ServerPlayer) {
            nmsEntity.teleportTo(loc.getX(), loc.getY(), loc.getZ());
        }
        nmsEntity.setPos(loc.getX(), loc.getY(), loc.getZ());
    }

    @Override
    public void setBoundingBox(Entity entity, BoundingBox box) {
        ((CraftEntity) entity).getHandle().setBoundingBox(new AABB(box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ()));
    }

    public static final Field EXPERIENCE_ORB_AGE = ReflectionHelper.getFields(net.minecraft.world.entity.ExperienceOrb.class).get("age", int.class);

    @Override
    public void setTicksLived(Entity entity, int ticks) {
        // Bypass Spigot's must-be-at-least-1-tick requirement, as negative tick counts are useful
        ((CraftEntity) entity).getHandle().tickCount = ticks;
        if (entity instanceof CraftFallingBlock craftFallingBlock) {
            craftFallingBlock.getHandle().time = ticks;
        }
        else if (entity instanceof CraftItem craftItem) {
            ((ItemEntity) craftItem.getHandle()).age = ticks;
        }
        else if (entity instanceof CraftExperienceOrb craftExperienceOrb) {
            try {
                EXPERIENCE_ORB_AGE.setInt(craftExperienceOrb.getHandle(), ticks);
            }
            catch (Throwable ex) {
                Debug.echoError(ex);
            }
        }
    }

    @Override
    public void setHeadAngle(LivingEntity entity, float angle) {
        ((CraftLivingEntity) entity).getHandle().setYHeadRot(angle);
    }

    @Override
    public void setEndermanAngry(org.bukkit.entity.Enderman enderman, boolean angry) {
        ((CraftEnderman) enderman).getHandle().getEntityData().set(ENDERMAN_DATA_ACCESSOR_SCREAMING, angry);
    }

    public static class FakeDamageSrc extends DamageSource { public DamageSource real; public FakeDamageSrc(DamageSource src) { super(null); real = src; } }

    public static DamageSource withKnownCause(DamageSource src, EntityDamageEvent.DamageCause cause) {
        return src.knownCause(cause);
    }

    public static DamageSources backupDamageSources;

    public static DamageSources getReusableDamageSources() {
        if (backupDamageSources == null) {
            backupDamageSources = ((CraftWorld) Bukkit.getWorlds().get(0)).getHandle().damageSources();
        }
        return backupDamageSources;
    }

    public static DamageSource getSourceFor(net.minecraft.world.entity.Entity nmsSource, EntityDamageEvent.DamageCause cause, net.minecraft.world.entity.Entity nmsSourceProvider) {
        DamageSources sources = nmsSourceProvider == null ? getReusableDamageSources() : nmsSourceProvider.level().damageSources();
        DamageSource src = sources.generic();
        if (nmsSource != null) {
            if (nmsSource instanceof net.minecraft.world.entity.player.Player nmsPlayer) {
                src = nmsSource.level().damageSources().playerAttack(nmsPlayer);
            }
            else if (nmsSource instanceof net.minecraft.world.entity.LivingEntity nmsLivingEntity) {
                src = nmsSource.level().damageSources().mobAttack(nmsLivingEntity);
            }
        }
        if (cause == null) {
            return src;
        }
        return switch (cause) {
            case CONTACT -> sources.cactus();
            case ENTITY_ATTACK -> sources.mobAttack(nmsSource instanceof net.minecraft.world.entity.LivingEntity nmsLivingEntity ? nmsLivingEntity : null);
            case ENTITY_SWEEP_ATTACK -> src != sources.generic() ? withKnownCause(src, cause) : src;
            case PROJECTILE -> sources.thrown(nmsSource, nmsSource != null && nmsSource.getBukkitEntity() instanceof Projectile projectile
                        && projectile.getShooter() instanceof CraftEntity shooter ? shooter.getHandle() : null);
            case SUFFOCATION -> sources.inWall();
            case FALL -> sources.fall();
            case FIRE -> sources.inFire();
            case FIRE_TICK -> sources.onFire();
            case MELTING -> withKnownCause(sources.onFire(), cause);
            case LAVA -> sources.lava();
            case DROWNING -> sources.drown();
            case BLOCK_EXPLOSION -> nmsSource instanceof PrimedTnt primedTnt ? sources.explosion(primedTnt, primedTnt.getOwner()) : sources.explosion(null);
            case ENTITY_EXPLOSION -> sources.explosion(nmsSource, null);
            case VOID -> sources.fellOutOfWorld();
            case LIGHTNING -> sources.lightningBolt();
            case STARVATION -> sources.starve();
            case POISON -> withKnownCause(sources.magic(), cause);
            case MAGIC -> sources.magic();
            case WITHER -> sources.wither();
            case FALLING_BLOCK -> sources.fallingBlock(nmsSource);
            case THORNS -> sources.thorns(nmsSource);
            case DRAGON_BREATH -> sources.dragonBreath();
            case CUSTOM -> sources.generic();
            case FLY_INTO_WALL -> sources.flyIntoWall();
            case HOT_FLOOR -> sources.hotFloor();
            case CAMPFIRE -> sources.campfire();
            case CRAMMING -> sources.cramming();
            case DRYOUT -> sources.dryOut();
            case FREEZE -> sources.freeze();
            case SONIC_BOOM -> sources.sonicBoom(nmsSource);
            case WORLD_BORDER -> sources.outOfBorder();
            case KILL -> sources.genericKill();
            case SUICIDE -> new FakeDamageSrc(src);
        };
    }

    @Override
    public void damage(LivingEntity target, float amount, EntityTag source, Location sourceLoc, EntityDamageEvent.DamageCause cause) {
        if (target == null) {
            return;
        }
        net.minecraft.world.entity.LivingEntity nmsTarget = ((CraftLivingEntity) target).getHandle();
        net.minecraft.world.entity.Entity nmsSource = source == null ? null : ((CraftEntity) source.getBukkitEntity()).getHandle();
        DamageSource src = getSourceFor(nmsSource, cause, nmsTarget);
        if (src instanceof FakeDamageSrc fakeDamageSrc) {
            src = fakeDamageSrc.real;
            if (fireFakeDamageEvent(target, source, sourceLoc, cause, amount).isCancelled()) {
                return;
            }
        }
        nmsTarget.hurt(src, amount);
    }

    @Override
    public void setLastHurtBy(LivingEntity mob, LivingEntity damager) {
        ((CraftLivingEntity) mob).getHandle().setLastHurtByMob(((CraftLivingEntity) damager).getHandle());
    }

    public static final Field FALLINGBLOCK_BLOCK_STATE = findFallingBlockStateField();

    private static Field findFallingBlockStateField() {
        for (Field f : FallingBlockEntity.class.getDeclaredFields()) {
            if (f.getType() == BlockState.class && !Modifier.isStatic(f.getModifiers())) {
                f.setAccessible(true);
                return f;
            }
        }
        return null;
    }

    @Override
    public void setFallingBlockType(FallingBlock fallingBlock, BlockData block) {
        BlockState state = ((CraftBlockData) block).getState();
        FallingBlockEntity nmsEntity = ((CraftFallingBlock) fallingBlock).getHandle();
        try {
            FALLINGBLOCK_BLOCK_STATE.set(nmsEntity, state);
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
    }

    @Override
    public EntityTag getMobSpawnerDisplayEntity(CreatureSpawner spawner) {
        SpawnerBlockEntity nmsSpawner = BlockHelperImpl.getTE((CraftCreatureSpawner) spawner);
        ServerLevel level = ((CraftWorld) spawner.getWorld()).getHandle();
        net.minecraft.world.entity.Entity nmsEntity = nmsSpawner.getSpawner().getOrCreateDisplayEntity(level, nmsSpawner.getBlockPos());
        return nmsEntity == null ? null : new EntityTag(nmsEntity.getBukkitEntity());
    }



    public static final Field ZOMBIE_AFFLICTION_TIME = ReflectionHelper.getFields(net.minecraft.world.entity.ConversionTracker.class).get("afflictionTime", int.class);

    @Override
    public int getInWaterTime(Zombie zombie) {
        try {
            // 26.3 keeps this on the zombie's drowning tracker. The field is public on Paper but private in the
            // Spigot mappings this compiles against, so it is read reflectively rather than directly.
            return ZOMBIE_AFFLICTION_TIME.getInt(((CraftZombie) zombie).getHandle().drowningTracker);
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
            return 0;
        }
    }

    @Override
    public void setInWaterTime(Zombie zombie, int ticks) {
        try {
            ((CraftZombie) zombie).getHandle().setInWaterTime(ticks);
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
    }

    public static final MethodHandle TRACKING_RANGE_SETTER = ReflectionHelper.getFinalSetterForFirstOfType(ChunkMap.TrackedEntity.class, int.class);

    @Override
    public void setTrackingRange(Entity entity, int range) {
        try {
            ChunkMap map = ((CraftWorld) entity.getWorld()).getHandle().getChunkSource().chunkMap;
            ChunkMap.TrackedEntity entry = map.entityMap.get(entity.getEntityId());
            if (entry != null) {
                TRACKING_RANGE_SETTER.invoke(entry, range);
            }
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
    }

    @Override
    public boolean isAggressive(org.bukkit.entity.Mob mob) {
        return ((CraftMob) mob).getHandle().isAggressive();
    }

    @Override
    public void setAggressive(org.bukkit.entity.Mob mob, boolean aggressive) {
        ((CraftMob) mob).getHandle().setAggressive(aggressive);
    }

    // Use reflection because Paper changes the method return type
    public static final MethodHandle PLAYERLIST_REMOVE = ReflectionHelper.getMethodHandle(PlayerList.class, "remove", ServerPlayer.class);

    @Override
    public void setUUID(Entity entity, UUID id) {
        try {
            net.minecraft.world.entity.Entity nmsEntity = ((CraftEntity) entity).getHandle();
            nmsEntity.stopRiding();
            nmsEntity.getPassengers().forEach(net.minecraft.world.entity.Entity::stopRiding);
            Level level = nmsEntity.level();
            DedicatedPlayerList playerList = ((CraftServer) Bukkit.getServer()).getHandle();
            if (nmsEntity instanceof ServerPlayer nmsPlayer) {
                PLAYERLIST_REMOVE.invoke(playerList, nmsPlayer);
            }
            else {
                nmsEntity.remove(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            }
            nmsEntity.unsetRemoved();
            nmsEntity.setUUID(id);
            if (nmsEntity instanceof ServerPlayer nmsPlayer) {
                playerList.placeNewPlayer(DenizenNetworkManagerImpl.getConnection(nmsPlayer), nmsPlayer, AbstractListenerPlayInImpl.createCookie(nmsPlayer));
            }
            else {
                level.addFreshEntity(nmsEntity);
            }
        }
        catch (Throwable ex) {
            Debug.echoError(ex);
        }
    }

    public static final Field SynchedEntityData_itemsById = ReflectionHelper.getFields(SynchedEntityData.class).get("itemsById");

    public static Int2ObjectMap<SynchedEntityData.DataItem<Object>> getDataItems(Entity entity) {
        try {
            SynchedEntityData.DataItem<Object>[] itemsArray = (SynchedEntityData.DataItem<Object>[]) SynchedEntityData_itemsById.get(((CraftEntity) entity).getHandle().getEntityData());
            Int2ObjectMap<SynchedEntityData.DataItem<Object>> map = new Int2ObjectOpenHashMap<>();
            if (itemsArray != null) {
                for (SynchedEntityData.DataItem<Object> item : itemsArray) {
                    if (item != null) {
                        map.put(item.getAccessor().id(), item);
                    }
                }
            }
            return map;
        }
        catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    public static void convertToInternalData(Entity entity, MapTag internalData, BiConsumer<SynchedEntityData.DataItem<Object>, Object> processConverted) {
        Int2ObjectMap<SynchedEntityData.DataItem<Object>> dataItemsById = getDataItems(entity);
        for (Map.Entry<StringHolder, ObjectTag> entry : internalData.entrySet()) {
            int id = EntityDataNameMapper.getIdForName(((CraftEntity) entity).getHandle().getClass(), entry.getKey().low);
            if (id == -1) {
                Debug.echoError("Invalid internal data key: " + entry.getKey());
                return;
            }
            SynchedEntityData.DataItem<Object> dataItem = dataItemsById.get(id);
            if (dataItem == null) {
                Debug.echoError("Invalid internal data id '" + id + "': couldn't be matched to any internal data for entity of type '" + entity.getType() + "'.");
                return;
            }

            Object converted = null;
            Class<?> expectedType = dataItem.getValue() != null ? dataItem.getValue().getClass() : Object.class;
            String typeName = expectedType.getName();

            try {
                if (typeName.equals("io.papermc.paper.adventure.AdventureComponent")) {
                    Object kyoriComponent = PaperAPITools.instance.parseToKyori(entry.getValue().toString());
                    if (kyoriComponent != null) {
                        Class<?> advCompClass = Class.forName("io.papermc.paper.adventure.AdventureComponent");
                        Class<?> kyoriCompClass = Class.forName("net.kyori.adventure.text.Component");
                        converted = advCompClass.getConstructor(kyoriCompClass).newInstance(kyoriComponent);
                    }
                }
                else if (Component.class.isAssignableFrom(expectedType)) {
                    String json = PaperAPITools.instance.parseTextToAdventureJson(entry.getValue().toString());
                    if (json != null) {
                        converted = CraftChatMessage.fromJSON(json);
                    }
                }

                else if (expectedType == Optional.class && (entry.getKey().low.equals("custom_name") || entry.getKey().low.equals("text"))) {
                    String json = PaperAPITools.instance.parseTextToAdventureJson(entry.getValue().toString());
                    if (json != null) {
                        Component nmsComponent = CraftChatMessage.fromJSON(json);
                        converted = Optional.ofNullable(nmsComponent);
                    }
                }
                else {
                    converted = ReflectionSetCommand.convertObjectTypeFor(expectedType, entry.getValue());
                }
            } catch (Throwable ex) {
                Debug.echoError("Failed to parse fakeinternaldata for '" + entry.getKey() + "': " + ex.getMessage());
            }

            if (converted != null) {
                processConverted.accept(dataItem, converted);
            }
        }
    }

    @Override
    public List<Object> convertInternalEntityDataValues(Entity entity, MapTag internalData) {
        List<Object> dataValues = new ArrayList<>(internalData.size());
        convertToInternalData(entity, internalData, (dataItem, converted) -> dataValues.add(PacketHelperImpl.createEntityData(dataItem.getAccessor(), converted)));
        return dataValues;
    }

    @Override
    public void modifyInternalEntityData(Entity entity, MapTag internalData) {
        SynchedEntityData nmsEntityData = ((CraftEntity) entity).getHandle().getEntityData();
        convertToInternalData(entity, internalData, (dataItem, converted) -> nmsEntityData.set(dataItem.getAccessor(), converted));
    }

    @Override
    public void startUsingItem(LivingEntity entity, EquipmentSlot hand) {
        ((CraftLivingEntity) entity).getHandle().startUsingItem(hand == EquipmentSlot.HAND ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    @Override
    public void stopUsingItem(LivingEntity entity) {
        ((CraftLivingEntity) entity).getHandle().stopUsingItem();
    }

    @Override
    public void openHorseInventory(Player player, AbstractHorse horse) {
        net.minecraft.world.entity.animal.equine.AbstractHorse nmsHorse = ((CraftAbstractHorse) horse).getHandle();
        ((CraftPlayer) player).getHandle().openHorseInventory(nmsHorse, nmsHorse.inventory);
    }

    private CompoundTag getRawEntityNBT(net.minecraft.world.entity.Entity entity) {
        return Handler.useValueOutput(entity::saveWithoutId);
    }

    @Override
    public CompoundBinaryTag getRawNBT(Entity entity) {
        return NBTAdapter.toAPI(getRawEntityNBT(((CraftEntity) entity).getHandle()));
    }

    @Override
    public void modifyRawNBT(Entity entity, CompoundBinaryTag tag) {
        net.minecraft.world.entity.Entity nmsEntity = ((CraftEntity) entity).getHandle();
        CompoundTag nmsTag = NBTAdapter.toNMS(tag);
        CompoundTag nmsMergedTag = getRawEntityNBT(nmsEntity).merge(nmsTag);
        UUID uuid = nmsEntity.getUUID();
        Handler.useValueInput(nmsMergedTag, nmsEntity::load);
        nmsEntity.setUUID(uuid);
    }

    @Override
    public EntityState.ArmadilloState getArmadilloState(org.bukkit.entity.Armadillo entity) {
        Armadillo armadillo = (Armadillo) ((CraftEntity) entity).getHandle();
        return switch (armadillo.getState()) {
            case IDLE -> EntityState.ArmadilloState.IDLE;
            case ROLLING -> EntityState.ArmadilloState.ROLLING;
            case SCARED -> EntityState.ArmadilloState.SCARED;
            case UNROLLING -> EntityState.ArmadilloState.UNROLLING;
        };
    }

    @Override
    public void setArmadilloState(org.bukkit.entity.Armadillo entity, EntityState.ArmadilloState state) {
        Armadillo armadillo = (Armadillo) ((CraftEntity) entity).getHandle();
        armadillo.switchToState(switch (state) {
            case IDLE -> Armadillo.ArmadilloState.IDLE;
            case ROLLING -> Armadillo.ArmadilloState.ROLLING;
            case SCARED -> Armadillo.ArmadilloState.SCARED;
            case UNROLLING -> Armadillo.ArmadilloState.UNROLLING;
        });
    }
}
