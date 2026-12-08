package com.denizenscript.denizen.nms.v26_3.impl.entities;

import com.denizenscript.denizen.nms.interfaces.ItemProjectile;
import com.denizenscript.denizen.nms.v26_3.helpers.ItemHelperImpl;
import com.denizenscript.denizencore.utilities.ReflectionHelper;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import net.kyori.adventure.util.TriState;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.CraftServer;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

import java.lang.invoke.MethodHandle;
import java.util.UUID;

public class CraftItemProjectileImpl extends CraftEntity implements ItemProjectile {

    private boolean doesBounce;

    public CraftItemProjectileImpl(CraftServer server, EntityItemProjectileImpl entity) {
        super(server, entity);
        MethodHandle handle = ReflectionHelper.getFinalSetterForFirstOfType(CraftEntity.class, EntityType.class);
        if (handle != null) {
            try {
                handle.invoke(this, EntityType.ITEM);
            }
            catch (Throwable ex) {
                Debug.echoError(ex);
            }
        }
    }

    @Override
    public EntityItemProjectileImpl getHandle() {
        return (EntityItemProjectileImpl) super.getHandle();
    }

    @Override
    public String getEntityTypeName() {
        return getType().name();
    }

    @Override
    public ItemStack getItemStack() {
        return ItemHelperImpl.asBukkitCopy(getHandle().getItemStack());
    }

    @Override
    public void setItemStack(ItemStack itemStack) {
        getHandle().setItemStack(CraftItemStack.asNMSCopy(itemStack));
    }

    @Override
    public int getPickupDelay() {
        return 0;
    }

    @Override
    public void setPickupDelay(int i) {
        // Do nothing
    }

    @Override
    public void setUnlimitedLifetime(boolean b) {
        // Do nothing
    }

    @Override
    public boolean isUnlimitedLifetime() {
        return false;
    }

    @Override
    public void setOwner(UUID uuid) {
        // Do nothing
    }

    @Override
    public UUID getOwner() {
        return null;
    }

    @Override
    public void setThrower(UUID uuid) {
        // Do nothing
    }

    @Override
    public UUID getThrower() {
        return null;
    }

    @Override
    public ProjectileSource getShooter() {
        return getHandle().projectileSource;
    }

    @Override
    public void setShooter(ProjectileSource projectileSource) {
        if (projectileSource instanceof CraftEntity) {
            getHandle().setOwner(((CraftEntity) projectileSource).getHandle());
        }
        else {
            getHandle().projectileSource = projectileSource;
        }
    }

    @Override
    public boolean doesBounce() {
        return doesBounce;
    }

    @Override
    public void setBounce(boolean doesBounce) {
        this.doesBounce = doesBounce;
    }

    @Override
    public boolean canMobPickup() {
        return false;
    }

    @Override
    public void setCanMobPickup(boolean canMobPickup) {
    }

    @Override
    public boolean canPlayerPickup() {
        return false;
    }

    @Override
    public void setCanPlayerPickup(boolean canPlayerPickup) {
    }

    @Override
    public boolean willAge() {
        return false;
    }

    @Override
    public void setWillAge(boolean willAge) {
    }

    @Override
    public int getHealth() {
        return 0;
    }

    @Override
    public void setHealth(int health) {
    }

    @Override
    public TriState getFrictionState() {
        return TriState.NOT_SET;
    }

    @Override
    public void setFrictionState(TriState state) {
    }

    @Override
    public boolean hasLeftShooter() {
        return getHandle().leftOwner;
    }

    @Override
    public void setHasLeftShooter(boolean leftShooter) {
        getHandle().leftOwner = leftShooter;
    }

    @Override
    public boolean hasBeenShot() {
        return getHandle().hasBeenShot;
    }

    @Override
    public void setHasBeenShot(boolean beenShot) {
        getHandle().hasBeenShot = beenShot;
    }

    @Override
    public boolean canHitEntity(Entity entity) {
        return getHandle().canHitEntityPublic(((CraftEntity) entity).getHandle());
    }

    @Override
    public void hitEntity(Entity entity) {
        getHandle().preHitTargetOrDeflectSelf(new EntityHitResult(((CraftEntity) entity).getHandle()));
    }

    @Override
    public void hitEntity(Entity entity, Vector vector) {
        getHandle().preHitTargetOrDeflectSelf(new EntityHitResult(((CraftEntity) entity).getHandle(), new Vec3(vector.getX(), vector.getY(), vector.getZ())));
    }

    @Override
    public UUID getOwnerUniqueId() {
        EntityReference<net.minecraft.world.entity.Entity> owner = getHandle().owner;
        return owner == null ? null : owner.getUUID();
    }
}
