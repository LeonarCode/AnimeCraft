package com.leonard.animecraft.entity;

import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Itim na tungkod ng Pale Empress: tuwid ang lipad, nagpapabagal at nagpapahina, at tumutusok sa pader. */
public class BlackRodEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> STUCK =
            SynchedEntityData.defineId(BlackRodEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int FLIGHT_TICKS = 60;
    private static final int STUCK_TICKS = 50;
    private static final float DAMAGE = 6;

    private int time;

    public BlackRodEntity(EntityType<? extends BlackRodEntity> type, Level level) {
        super(type, level);
    }

    public BlackRodEntity(Level level, LivingEntity owner, Vec3 from) {
        this(ModEntityTypes.BLACK_ROD, level);
        setOwner(owner);
        setPos(from);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STUCK, false);
    }

    public boolean isStuck() {
        return entityData.get(STUCK);
    }

    @Override
    public void tick() {
        super.tick();
        time++;
        if (level() instanceof ServerLevel level) {
            if (time > (isStuck() ? STUCK_TICKS : FLIGHT_TICKS)) {
                crumble(level);
                return;
            }
            if (!isStuck()) {
                HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
                if (hit.getType() != HitResult.Type.MISS) {
                    onHit(hit);
                }
            }
        }
        if (isAlive() && !isStuck()) {
            setPos(position().add(getDeltaMovement()));
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !(entity instanceof PaleEmpressEntity) && !(entity instanceof TenrootEntity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (level() instanceof ServerLevel level && PaleEmpressEntity.whole(hit.getEntity()) instanceof LivingEntity victim) {
            LivingEntity owner = getOwner() instanceof LivingEntity living ? living : null;
            boolean ascended = owner instanceof PaleEmpressEntity empress && empress.isAscended();
            if (ascended) { // bawat tungkod sa ulan ay tumatama
                ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
            }
            if (PaleEmpressEntity.wound(level, victim, damageSources().mobProjectile(this, owner), ascended ? DAMAGE * 1.8F : DAMAGE)) {
                victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), owner);
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0), owner);
            }
            setPos(hit.getLocation());
            crumble(level);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        setPos(hit.getLocation());
        setDeltaMovement(Vec3.ZERO);
        needsSync = true;
        entityData.set(STUCK, true);
        time = 0;
        playSound(SoundEvents.TRIDENT_HIT_GROUND, 1, 0.7F);
    }

    /** Nagiging abo. */
    private void crumble(ServerLevel level) {
        level.sendParticles(ParticleTypes.ASH, getX(), getY(), getZ(), 25, 0.2, 0.2, 0.2, 0.02);
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY(), getZ(), 8, 0.15, 0.15, 0.15, 0.01);
        discard();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
