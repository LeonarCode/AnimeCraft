package com.leonard.animecraft.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Itim na bolang siksik sa enerhiya; sumasabog nang malawak pero hindi nakakasira ng blocks. */
public class RootBombEntity extends Projectile {
    public static final int BURST_TICKS = 22;
    private static final int FLIGHT_TICKS = 80;
    private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(RootBombEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(RootBombEntity.class, EntityDataSerializers.FLOAT);

    private float damage;
    private int time;

    public RootBombEntity(EntityType<? extends RootBombEntity> type, Level level) {
        super(type, level);
    }

    static void launch(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 direction, double speed, float radius, float damage) {
        RootBombEntity bomb = new RootBombEntity(ModEntityTypes.ROOT_BOMB, level);
        bomb.setOwner(owner);
        bomb.damage = damage;
        bomb.entityData.set(RADIUS, radius);
        bomb.setPos(from.subtract(0, bomb.getBbHeight() / 2, 0));
        bomb.setDeltaMovement(direction.normalize().scale(speed));
        level.addFreshEntity(bomb);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BURST, false);
        builder.define(RADIUS, 5F);
    }

    public boolean isBurst() {
        return entityData.get(BURST);
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    /** Tick mula nang sumabog (o lumipad). */
    public float time(float partialTick) {
        return time + partialTick;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (BURST.equals(accessor)) {
            time = 0;
        }
    }

    @Override
    public void tick() {
        super.tick();
        time++;
        if (level() instanceof ServerLevel level) {
            if (isBurst()) {
                if (time > BURST_TICKS) {
                    discard();
                }
                return;
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS || time > FLIGHT_TICKS) {
                if (hit.getType() != HitResult.Type.MISS) {
                    setPos(hit.getLocation().subtract(getDeltaMovement().normalize().scale(0.6)));
                }
                burst(level);
                return;
            }
        }
        if (!isBurst()) {
            setPos(position().add(getDeltaMovement()));
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && getOwner() instanceof LivingEntity owner && PaleEmpressEntity.whole(entity) instanceof LivingEntity living
                && TenrootEntity.isPrey(owner, living);
    }

    private void burst(ServerLevel level) {
        setDeltaMovement(Vec3.ZERO);
        needsSync = true;
        entityData.set(BURST, true);
        time = 0;
        playSound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5F);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 12, radius() * 0.4, radius() * 0.3, radius() * 0.4, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY(), getZ(), 60, radius() * 0.5, 1, radius() * 0.5, 0.08);
        if (!(getOwner() instanceof LivingEntity owner)) {
            return;
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius()),
                entity -> TenrootEntity.isPrey(owner, entity) && entity.hasLineOfSight(this))) { // ligtas ang nasa likod ng pader
            Vec3 away = victim.getBoundingBox().getCenter().subtract(position());
            double reach = Math.max(0, away.length() - victim.getBbWidth() / 2) / radius();
            if (reach <= 1 && TenrootEntity.strike(level, owner, victim, (float) (damage * (1 - reach * 0.6)))
                    && !(victim instanceof EnderDragon)) { // masyadong mabigat para tumilapon
                Vec3 push = away.multiply(1, 0, 1).normalize().scale(1.2 * (1 - reach * 0.5));
                victim.setDeltaMovement(push.x, 0.6, push.z);
                victim.needsSync = true;
                victim.syncVelocity = true;
            }
        }
    }
}
