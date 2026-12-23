package com.leonard.animecraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Stonehide Titan — higanteng gawa sa lupa at bato. Kalahati lang ang tama sa balat nito;
 * ang umiilaw na core sa likod ang kahinaan, na maaabot lang ng lumilipad, umaakyat o pumapana.
 */
public class StonehideTitanEntity extends Monster {
    private static final EntityDataAccessor<Boolean> STOMPING =
            SynchedEntityData.defineId(StonehideTitanEntity.class, EntityDataSerializers.BOOLEAN);
    private static final float CORE_MULTIPLIER = 2.5F;
    private static final float HIDE_MULTIPLIER = 0.5F;
    private static final int STOMP_WINDUP = 18;
    private static final int STOMP_COOLDOWN = 80;
    private static final double STOMP_RADIUS = 6;
    private static final float STOMP_DAMAGE = 9;

    private int stompCooldown = 20;
    private float stomp;
    private float previousStomp;

    public StonehideTitanEntity(EntityType<? extends StonehideTitanEntity> type, Level level) {
        super(type, level);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 160.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 2.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    /** Sa ibabaw at sa dilim gaya ng ibang kalaban, pero isa lang sa bawat tatlong subok ang tuloy. */
    public static boolean canSpawn(EntityType<StonehideTitanEntity> type, ServerLevelAccessor level,
                                   EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return random.nextInt(3) == 0 && checkSurfaceMonstersSpawnRules(type, level, reason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STOMPING, false);
    }

    public boolean isStomping() {
        return entityData.get(STOMPING);
    }

    /** 0 hanggang 1: gaano kataas ang nakaambang paa, para sa pose sa client. */
    public float stomp(float partialTick) {
        return Mth.lerp(partialTick, previousStomp, stomp);
    }

    public Vec3 facing(float partialTick) {
        return Vec3.directionFromRotation(0, Mth.rotLerp(partialTick, yBodyRotO, yBodyRot));
    }

    /** Gitna ng umiilaw na core sa likod; dito rin kumakabit ang cable ng Sky Corps. */
    public Vec3 corePosition(float partialTick) {
        return getPosition(partialTick).add(0, getBbHeight() * 0.68, 0).subtract(facing(partialTick).scale(getBbHeight() * 0.14));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StompGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SkyCorpsEntity.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, true));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        previousStomp = stomp;
        stomp = Mth.clamp(stomp + (isStomping() ? 0.08F : -0.35F), 0, 1);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (stompCooldown > 0) {
            stompCooldown--;
        }
    }

    /** Nasa likod at nasa kalahating taas pataas ang umatake (o ang palaso). */
    private boolean hitsCore(Entity attacker) {
        Vec3 offset = attacker.getBoundingBox().getCenter().subtract(position());
        Vec3 flat = new Vec3(offset.x, 0, offset.z).normalize();
        return flat.dot(facing(1)) < -0.25 && offset.y > getBbHeight() * 0.45;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity attacker = source.getDirectEntity();
        if (attacker == null) {
            return super.hurtServer(level, source, amount);
        }
        boolean core = hitsCore(attacker);
        boolean hurt = super.hurtServer(level, source, amount * (core ? CORE_MULTIPLIER : HIDE_MULTIPLIER));
        if (hurt && core) {
            Vec3 at = corePosition(1);
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 10, 0.4, 0.4, 0.4, 0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SHROOMLIGHT.defaultBlockState()),
                    at.x, at.y, at.z, 30, 0.5, 0.5, 0.5, 0.1);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_GOLEM_DAMAGE, getSoundSource(), 1.5F, 0.6F);
        }
        return hurt;
    }

    private void crash(ServerLevel level) {
        BlockState ground = getBlockStateOn();
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.BLOCK,
                ground.isAir() ? Blocks.DIRT.defaultBlockState() : ground);
        for (int i = 0; i < 48; i++) { // singsing ng alikabok hanggang sa gilid ng abot
            double angle = i * Math.PI / 24;
            double radius = i % 2 == 0 ? STOMP_RADIUS * 0.5 : STOMP_RADIUS * 0.95;
            level.sendParticles(dust, getX() + Math.cos(angle) * radius, getY() + 0.2, getZ() + Math.sin(angle) * radius,
                    6, 0.3, 0.2, 0.3, 0.15);
        }
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.3, getZ(), 16, 2, 0.1, 2, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.MACE_SMASH_GROUND_HEAVY, getSoundSource(), 2, 0.6F);

        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(position(), position()).inflate(STOMP_RADIUS, 1.5, STOMP_RADIUS), entity -> entity != this && entity.isAlive()
                        && !(entity instanceof StonehideTitanEntity) && Math.abs(entity.getY() - getY()) < 1.2)) {
            Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1);
            if (away.length() <= STOMP_RADIUS && victim.hurtServer(level, damageSources().mobAttack(this), STOMP_DAMAGE)) {
                Vec3 push = away.normalize().scale(0.6);
                victim.push(push.x, 0.55, push.z);
            }
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WARDEN_STEP, 2, 0.5F);
    }

    @Override
    public float getVoicePitch() {
        return 0.5F;
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    private final class StompGoal extends Goal {
        private int time;

        private StompGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return stompCooldown == 0 && onGround() && target != null && target.isAlive()
                    && Math.abs(target.getY() - getY()) < 1.2 && distanceTo(target) < STOMP_RADIUS;
        }

        @Override
        public boolean canContinueToUse() {
            return time < STOMP_WINDUP;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            getNavigation().stop();
            entityData.set(STOMPING, true);
            playSound(SoundEvents.RAVAGER_ROAR, 2, 0.6F);
        }

        @Override
        public void tick() {
            if (++time == STOMP_WINDUP && level() instanceof ServerLevel level) {
                crash(level);
            }
        }

        @Override
        public void stop() {
            entityData.set(STOMPING, false);
            stompCooldown = STOMP_COOLDOWN;
        }
    }
}
