package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Shinobi — ugaling iron golem: pumapatay ng masasamang mob (maliban sa creeper), at gaganti lang
 * sa player kapag sinaktan. Nagte-teleport na parang Enderman: habang gumagala, sa likod ng
 * malayong kalaban, at bilang iwas sa mga pana.
 */
public class ShinobiEntity extends PathfinderMob {
    private static final int WANDER_RANGE = 32;
    private static final int DODGE_RANGE = 12;
    private static final int STRIKE_COOLDOWN = 60;
    private static final double STRIKE_MIN_DISTANCE = 3.5;

    private int wanderCooldown = nextWander();
    private int strikeCooldown;

    public ShinobiEntity(EntityType<? extends ShinobiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3.0) // dagdag pa ang tama ng katana
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** Gaya ng mga hayop: sa maliwanag na lupa, para hindi sa mga kuweba lumabas. */
    public static boolean canSpawn(EntityType<? extends Mob> type, LevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        return checkMobSpawnRules(type, level, reason, pos, random) && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                (mob, level) -> mob instanceof Enemy && !(mob instanceof Creeper)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData group) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SHINOBI_KATANA));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false; // gaya ng iron golem, hindi basta nawawala
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        if (strikeCooldown > 0) {
            strikeCooldown--;
        }
        if (target != null) {
            if (strikeCooldown == 0 && distanceTo(target) > STRIKE_MIN_DISTANCE && teleportBehind(target)) {
                strikeCooldown = STRIKE_COOLDOWN;
            }
        } else if (--wanderCooldown <= 0 && !isLeashed()) {
            wanderCooldown = nextWander();
            teleportNearby(WANDER_RANGE);
        }
    }

    /** 10 hanggang 20 segundo bawat lipat habang walang kalaban. */
    private int nextWander() {
        return 200 + random.nextInt(200);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE) && isAlive() && !isNoAi() && !isInvulnerableTo(level, source)) {
            Vec3 from = position();
            if (teleportNearby(DODGE_RANGE)) { // Kawarimi: troso ang tinamaan, hindi siya
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LOG.defaultBlockState()),
                        from.x, from.y + 1, from.z, 40, 0.2, 0.5, 0.2, 0.05);
                level.playSound(null, from.x, from.y, from.z, SoundEvents.WOOD_BREAK, getSoundSource(), 1, 0.9F);
                if (source.getEntity() instanceof LivingEntity shooter) {
                    setLastHurtByMob(shooter); // naiwasan man, gaganti pa rin
                }
                return false;
            }
        }
        return super.hurtServer(level, source, amount);
    }

    private boolean teleportBehind(LivingEntity target) {
        Vec3 facing = Vec3.directionFromRotation(0, target.getYRot());
        double gap = target.getBbWidth() / 2 + 0.9;
        Vec3 behind = target.position().subtract(facing.scale(gap));
        Vec3 front = target.position().add(facing.scale(gap));
        if (!teleport(behind) && !teleport(front)) {
            return false;
        }
        Vec3 toTarget = target.position().subtract(position());
        float yaw = (float) Math.toDegrees(Math.atan2(-toTarget.x, toTarget.z));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        return true;
    }

    private boolean teleportNearby(int range) {
        for (int i = 0; i < 16; i++) {
            Vec3 spot = position().add((random.nextDouble() - 0.5) * 2 * range, random.nextInt(17) - 8,
                    (random.nextDouble() - 0.5) * 2 * range);
            if (spot.distanceToSqr(position()) > 16 && teleport(spot)) {
                return true;
            }
        }
        return false;
    }

    /** Ibababa sa lupa; hindi lilipat kung may harang, tubig, o wala pang chunk doon. */
    private boolean teleport(Vec3 spot) {
        Vec3 from = position();
        if (isPassenger() || !(level() instanceof ServerLevel level) || !level.getWorldBorder().isWithinBounds(spot)
                || !randomTeleport(spot.x, spot.y, spot.z, false, BlockTags.ENDERMAN_DOES_NOT_TELEPORT_TO)) {
            return false;
        }
        getNavigation().stop();
        smoke(level, from);
        smoke(level, position());
        return true;
    }

    /** Sa client: biglang lilitaw sa pinaglipatan, hindi dudulas papunta roon. */
    @Override
    public void onInterpolationStart(InterpolationHandler handler) {
        super.onInterpolationStart(handler);
        Vec3 to = handler.target().position();
        if (level().isClientSide() && to.distanceToSqr(position()) > 4) {
            snapTo(to, handler.target().yRot(), handler.target().xRot());
            handler.cancel();
        }
    }

    /** Shunshin: puting usok, konting dahon at mabilis na hangin. */
    private void smoke(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 1, at.z, 30, 0.3, 0.6, 0.3, 0.04);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.8, at.z, 8, 0.3, 0.5, 0.3, 0.01);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState()),
                at.x, at.y + 1, at.z, 12, 0.4, 0.6, 0.4, 0.1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, getSoundSource(), 0.6F, 1.6F);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hurt = super.doHurtTarget(level, target);
        if (hurt) {
            Vec3 middle = position().lerp(target.position(), 0.6);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, middle.x, getY(0.6), middle.z, 1, 0, 0, 0, 0);
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1, 1.2F);
        }
        return hurt;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }
}
