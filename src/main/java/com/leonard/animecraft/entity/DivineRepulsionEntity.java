package com.leonard.animecraft.entity;

import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/**
 * Alon ng Divine Repulsion: katahimikan habang iniipon ang pwersa (GATHER), saka bilog na alon mula sa caster (PUSH)
 * na sunud-sunod na tumatangay sa maabutan nito — mob, bala at lupa — hanggang mawala (FADE).
 * Nasa paanan ng caster ang puwesto; oras lang ang batayan ng yugto kaya magkatugma ang server at client.
 */
public class DivineRepulsionEntity extends Entity {
    public static final int GATHER_TICKS = 12;
    public static final int PUSH_TICKS = 10;
    public static final int FADE_TICKS = 16;
    public static final float RADIUS = 14;
    private static final int QUICK_GATHER_TICKS = 3; // pagdating gamit ang Twin Fang Kunai

    private static final int CRATER_DEPTH = 3; // hindi masasaktan sa pagbagsak ang caster
    private static final float MAX_RESISTANCE = 100; // hindi natitinag ang obsidian
    private static final float MIN_DAMAGE = 40;
    private static final float CORE_DAMAGE = 113; // kapantay ng dating pagsabog sa mismong tabi ng caster
    private static final double KNOCKBACK = 3.5;
    private static final int MAX_DEBRIS = 70;
    private static final int DEBRIS_PER_TICK = 10;

    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(DivineRepulsionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> QUICK = SynchedEntityData.defineId(DivineRepulsionEntity.class, EntityDataSerializers.BOOLEAN);

    private final Set<Integer> pushed = new HashSet<>();
    private int time;
    private int debris;

    public DivineRepulsionEntity(EntityType<? extends DivineRepulsionEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public DivineRepulsionEntity(ServerPlayer caster, boolean quick) {
        this(ModEntityTypes.DIVINE_REPULSION, caster.level());
        entityData.set(CASTER, caster.getId());
        entityData.set(QUICK, quick);
        setPos(caster.position());
        sound(SoundEvents.WARDEN_SONIC_CHARGE, 1.5F, 1.5F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CASTER, -1);
        builder.define(QUICK, false);
    }

    /** Gumagana rin sa client. */
    public Entity caster() {
        return level().getEntity(entityData.get(CASTER));
    }

    private int gatherTicks() {
        return entityData.get(QUICK) ? QUICK_GATHER_TICKS : GATHER_TICKS;
    }

    /** 0 hanggang 1: gaano na kaipon ang pwersa. */
    public float gather(float partialTick) {
        return Mth.clamp((time + partialTick) / gatherTicks(), 0, 1);
    }

    /** Ticks mula nang kumawala ang alon; negatibo habang nag-iipon pa. */
    public float pushTime(float partialTick) {
        return time + partialTick - gatherTicks();
    }

    /** Harap ng alon: mabilis sa simula, bumabagal sa dulo. */
    public static float radius(float pushTime) {
        float left = 1 - Mth.clamp(pushTime / PUSH_TICKS, 0, 1);
        return RADIUS * (1 - left * left);
    }

    @Override
    public void tick() {
        baseTick();
        time++;
        float push = pushTime(0);
        if (push <= 0) {
            Entity caster = caster();
            if (caster != null) {
                setPos(caster.position());
            }
            if (!level().isClientSide() && (caster == null || !caster.isAlive())) {
                discard();
                return;
            }
        }
        if (!(level() instanceof ServerLevel level)) {
            if (push > 0 && push <= PUSH_TICKS) {
                dust(radius(push));
            }
            return;
        }
        if (push == 0) {
            release(level);
        } else if (push > 0 && push <= PUSH_TICKS && caster() instanceof ServerPlayer caster) {
            throwBack(level, caster, radius(push));
            carve(level, radius(push - 1), radius(push));
        } else if (push > PUSH_TICKS + FADE_TICKS) {
            discard();
        }
    }

    private void release(ServerLevel level) {
        sound(SoundEvents.WARDEN_SONIC_BOOM, 4, 0.6F);
        sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5F);
        sound(SoundEvents.WIND_CHARGE_BURST.value(), 4, 0.5F);
        sound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 3, 0.6F);
    }

    private Vec3 center() {
        return position().add(0, 0.9, 0);
    }

    /** Bawat kalaban ay isang beses lang tinatangay, sa sandaling maabutan ng alon. */
    private void throwBack(ServerLevel level, ServerPlayer caster, float radius) {
        Vec3 center = center();
        AABB area = new AABB(center, center).inflate(radius);
        DamageSource source = level.damageSources().playerAttack(caster);
        for (LivingEntity victim : SwordServer.targets(caster, area, victim -> distance(victim, center) <= radius)) {
            if (!pushed.add(victim.getId())) {
                continue;
            }
            float near = 1 - (float) distance(victim, center) / RADIUS;
            ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
            victim.hurtServer(level, source, Math.max(MIN_DAMAGE, CORE_DAMAGE * near * near));
            Vec3 away = away(victim, center);
            double strength = KNOCKBACK * Math.max(0.4, near);
            victim.setDeltaMovement(away.x * strength, Math.max(away.y, 0.35) * strength, away.z * strength);
            victim.needsSync = true;
            victim.syncVelocity = true; // para makarating din sa mismong player
        }
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, area,
                shot -> shot.getOwner() != caster && distance(shot, center) <= radius)) {
            shot.setDeltaMovement(away(shot, center).scale(Math.max(1.6, shot.getDeltaMovement().length())));
            shot.needsSync = true;
        }
    }

    /** Pinakamalapit na bahagi ng katawan ang batayan. */
    private static double distance(Entity entity, Vec3 center) {
        return Math.sqrt(entity.getBoundingBox().distanceToSqr(center));
    }

    private static Vec3 away(Entity entity, Vec3 center) {
        Vec3 away = entity.getBoundingBox().getCenter().subtract(center);
        return away.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : away.normalize();
    }

    /** Inaalis ang lahat sa ibabaw ng lupa at ginagawang mababaw na mangkok ang lupa, kasabay ng harap ng alon. */
    private void carve(ServerLevel level, float from, float to) {
        BlockPos feet = BlockPos.containing(getX(), getY() + 0.1, getZ());
        int reach = Mth.ceil(to);
        int thrown = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-reach, -CRATER_DEPTH, -reach), feet.offset(reach, reach, reach))) {
            double distance = Math.sqrt(pos.distSqr(feet));
            double flat = Math.sqrt(Mth.square(pos.getX() - feet.getX()) + Mth.square(pos.getZ() - feet.getZ()));
            int depth = feet.getY() - pos.getY();
            if (distance > to || distance <= from && from > 0
                    || depth > 0 && depth > Math.round(CRATER_DEPTH * (1 - flat * flat / (RADIUS * RADIUS)))) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0
                    || state.getBlock().getExplosionResistance() >= MAX_RESISTANCE) {
                continue;
            }
            if (state.canOcclude() && !state.hasBlockEntity() && thrown < DEBRIS_PER_TICK && debris < MAX_DEBRIS && random.nextInt(10) == 0) {
                thrown++;
                debris++;
                launch(level, pos.immutable(), state);
            } else {
                TurtleWaveEntity.breakBlock(level, pos);
            }
        }
    }

    /** Tipak ng lupa na lumilipad palayo at nadudurog pagbagsak. */
    private void launch(ServerLevel level, BlockPos pos, BlockState state) {
        FallingBlockEntity chunk = FallingBlockEntity.fall(level, pos, state);
        chunk.disableDrop();
        chunk.dropItem = false;
        Vec3 out = away(chunk, center()).multiply(1, 0, 1).normalize();
        double speed = 0.5 + random.nextDouble() * 0.7;
        chunk.setDeltaMovement(out.x * speed, 0.45 + random.nextDouble() * 0.6, out.z * speed);
        chunk.needsSync = true;
    }

    /** Client: alikabok at piraso ng lupa sa harap ng alon. */
    private void dust(float radius) {
        for (int i = 0; i < 46; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 at = position().add(out.scale(radius));
            BlockPos ground = BlockPos.containing(at.x, at.y - 0.5, at.z);
            for (int down = 0; down < 5 && level().getBlockState(ground).isAir(); down++) {
                ground = ground.below();
            }
            BlockState state = level().getBlockState(ground);
            double y = ground.getY() + 1.1;
            if (!state.isAir()) {
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, y, at.z, out.x * 0.5, 0.35 + random.nextDouble() * 0.4, out.z * 0.5);
            }
            if (i % 3 == 0) {
                level().addParticle(ParticleTypes.CLOUD, at.x, y + random.nextDouble() * 0.6, at.z, out.x * 0.55, 0.06 + random.nextDouble() * 0.12, out.z * 0.55);
            }
        }
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Laki ng entity ang batayan ng vanilla, hindi ng effect. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
