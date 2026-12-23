package com.leonard.animecraft.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Mask Wraith — mabagal pero malakas. Sa malayo, nag-iipon ito ng enerhiya sa maskara saka
 * umuungol ng tuwid na sinag. Naka-lock ang direksyon bago pumutok, kaya kayang iwasan.
 */
public class MaskWraithEntity extends Monster {
    private static final EntityDataAccessor<Boolean> CHARGING =
            SynchedEntityData.defineId(MaskWraithEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int CHARGE_TICKS = 25;
    private static final int LOCK_TICK = 18;
    private static final int HOWL_COOLDOWN = 100;
    private static final double HOWL_RANGE = 16;
    private static final float HOWL_DAMAGE = 8;

    private int howlCooldown;
    private float charge;
    private float previousCharge;

    public MaskWraithEntity(EntityType<? extends MaskWraithEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 36.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHARGING, false);
    }

    public boolean isCharging() {
        return entityData.get(CHARGING);
    }

    /** 0 hanggang 1, para sa pose sa client. */
    public float charge(float partialTick) {
        return Mth.lerp(partialTick, previousCharge, charge);
    }

    @Override
    public void tick() {
        super.tick();
        previousCharge = charge;
        charge = Mth.clamp(charge + (isCharging() ? 0.12F : -0.2F), 0, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HowlGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (howlCooldown > 0) {
            howlCooldown--;
        }
    }

    private Vec3 mouth(Vec3 direction) {
        return new Vec3(getX(), getEyeY() - 0.1, getZ()).add(direction.scale(0.7));
    }

    private void howl(ServerLevel level, Vec3 direction) {
        Vec3 from = mouth(direction);
        Vec3 to = level.clip(new ClipContext(from, from.add(direction.scale(HOWL_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                entity -> entity != this && !(entity instanceof MaskWraithEntity) && entity.isAlive())) {
            AABB body = victim.getBoundingBox().inflate(0.4);
            if ((body.contains(from) || body.clip(from, to).isPresent())
                    && victim.hurtServer(level, damageSources().indirectMagic(this, this), HOWL_DAMAGE)) {
                victim.push(direction.x * 0.8, 0.25, direction.z * 0.8);
            }
        }
        double length = to.distanceTo(from);
        Vec3 side = direction.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(direction);
        for (double at = 0; at < length; at += 0.2) { // dalawang pumipilipit na hibla sa paligid ng sinag
            Vec3 center = from.add(direction.scale(at));
            for (int strand = 0; strand < 2; strand++) {
                double angle = at * 2.2 + strand * Math.PI;
                Vec3 spot = center.add(side.scale(Math.cos(angle) * 0.35)).add(up.scale(Math.sin(angle) * 0.35));
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, spot.x, spot.y, spot.z, 1, 0, 0, 0, 0.005);
            }
            level.sendParticles(ParticleTypes.GLOW, center.x, center.y, center.z, 1, 0.05, 0.05, 0.05, 0);
        }
        level.sendParticles(ParticleTypes.SCULK_SOUL, to.x, to.y, to.z, 12, 0.3, 0.3, 0.3, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GHAST_SCREAM, getSoundSource(), 1.5F, 0.6F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.WARDEN_SONIC_BOOM, getSoundSource(), 0.8F, 1.4F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    public float getVoicePitch() {
        return 0.5F; // malalim na bulong
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    private final class HowlGoal extends Goal {
        private int time;
        private Vec3 direction = Vec3.ZERO;

        private HowlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return howlCooldown == 0 && target != null && target.isAlive() && distanceTo(target) > 3
                    && distanceTo(target) < HOWL_RANGE - 2 && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return time < CHARGE_TICKS && getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            direction = getLookAngle();
            getNavigation().stop();
            entityData.set(CHARGING, true);
            playSound(SoundEvents.WARDEN_SONIC_CHARGE, 1.0F, 1.5F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (!(level() instanceof ServerLevel level) || target == null) {
                return;
            }
            time++;
            if (time <= LOCK_TICK) {
                direction = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
                getLookControl().setLookAt(target, 30, 30);
            }
            Vec3 mouth = mouth(direction);
            level.sendParticles(ParticleTypes.SCULK_SOUL, mouth.x, mouth.y, mouth.z, 1, 0.25, 0.25, 0.25, 0.01);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mouth.x, mouth.y, mouth.z, 1 + time / 8, 0.12, 0.12, 0.12, 0.01);
            if (time == CHARGE_TICKS) {
                howl(level, direction);
            }
        }

        @Override
        public void stop() {
            entityData.set(CHARGING, false);
            howlCooldown = HOWL_COOLDOWN;
        }
    }
}
