package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

/**
 * Ang dambuhalang bola ng Spirit Bomb: dahan-dahang bumabagsak at tinatangay ang nadadaanan (FALL),
 * bumabaon sa lupa (SINK), saka sumasabog (BURST).
 *
 * Hinahati ang pagsira ng blocks sa maraming tick (BLOCKS_PER_TICK) dahil nagfi-freeze ang laro
 * kapag isang bagsakan. Mula gitna palabas ang pila, kaya kasabay ng liwanag ang paglaki ng hukay.
 */
public class SpiritBombEntity extends ThrowableItemProjectile {
    public enum Phase {FALL, SINK, BURST}

    public static final float RADIUS = 4;
    public static final int DESTROY_RADIUS = 20;
    /** Tagal bago maabot ng hukay ang buong lapad: dami ng block sa bola / BLOCKS_PER_TICK. */
    public static final int BURST_TICKS = 56;
    public static final int LINGER_TICKS = 16;

    private static final int BLOCKS_PER_TICK = 600;
    private static final double SPEED = 0.9;
    private static final double SINK_SPEED = 0.16;
    private static final int SINK_TICKS = 18;
    private static final int MAX_FALL_TICKS = 160; // itinapon sa langit: sasabog din kalaunan
    private static final double AIM_RANGE = 120;
    private static final float EXPLOSION_POWER = 12;
    private static final double DAMAGE_RADIUS = 40;
    private static final float DAMAGE = 1000;
    private static final double KNOCKBACK = 10;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SpiritBombEntity.class, EntityDataSerializers.INT);

    private final Deque<BlockPos> pendingBlocks = new ArrayDeque<>();
    private Phase lastPhase = Phase.FALL;
    private int time;

    public SpiritBombEntity(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public SpiritBombEntity(Level level, Player owner, ItemStack stack) {
        super(ModEntityTypes.SPIRIT_BOMB, owner, level, stack);
        Vec3 start = center(owner, owner.position(), owner.getYRot(), 1);
        Vec3 eye = owner.getEyePosition();
        Vec3 aim = level.clip(new ClipContext(eye, eye.add(owner.getLookAngle().scale(AIM_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getLocation();
        setPos(start.x, start.y, start.z);
        setDeltaMovement(aim.subtract(start).normalize().scale(SPEED));
    }

    /** Laki ng bola habang iniipon. */
    public static float radius(float progress) {
        float t = Mth.clamp(progress, 0, 1);
        return 0.35F + (RADIUS - 0.35F) * t * t * (3 - 2 * t);
    }

    /** Puwesto ng bola sa itaas ng caster; bababa kapag may kisame. */
    public static Vec3 center(Player caster, Vec3 feet, float yaw, float progress) {
        return center(caster, feet, yaw, progress, radius(progress));
    }

    static Vec3 center(Player caster, Vec3 feet, float yaw, float progress, float radius) {
        Vec3 eye = feet.add(0, caster.getEyeHeight(), 0);
        Vec3 center = eye.add(Vec3.directionFromRotation(0, yaw).scale(2.5 * progress))
                .add(0, 0.8 + 1.4 * progress + radius, 0);
        BlockHitResult ceiling = caster.level().clip(new ClipContext(eye, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        return ceiling.getType() == HitResult.Type.MISS ? center : ceiling.getLocation().subtract(0, 0.5, 0);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.SPIRIT_BOMB;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PHASE, 0);
    }

    /** Sa client, nagpapalit lang kasabay ng pag-reset ng time sa tick, para walang kumukurap na frame. */
    public Phase phase() {
        return level().isClientSide() ? lastPhase : syncedPhase();
    }

    private Phase syncedPhase() {
        return Phase.values()[entityData.get(PHASE)];
    }

    public float phaseTime(float partialTick) {
        return time + partialTick;
    }

    /** Sariling galaw: mabagal at tuwid, walang gravity o hila ng hangin. */
    @Override
    public void tick() {
        baseTick();
        if (syncedPhase() != lastPhase) {
            lastPhase = syncedPhase();
            time = 0;
        }
        time++;
        if (phase() != Phase.BURST) {
            Vec3 next = position().add(getDeltaMovement());
            setPos(next.x, next.y, next.z);
        }
        if (level() instanceof ServerLevel level) {
            switch (phase()) {
                case FALL -> fall(level);
                case SINK -> sink(level);
                case BURST -> burst(level);
            }
        }
    }

    private void fall(ServerLevel level) {
        Vec3 velocity = getDeltaMovement();
        Vec3 ahead = position().add(velocity.normalize().scale(1.5));
        boolean ground = level.clip(new ClipContext(position(), ahead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() != HitResult.Type.MISS;
        boolean body = false;
        for (LivingEntity victim : victims(level, RADIUS)) {
            body |= victim.getBoundingBox().inflate(1).contains(position());
            carry(victim, velocity);
        }
        if (time % 8 == 1) {
            sound(level, SoundEvents.CONDUIT_AMBIENT, 4, 0.5F);
        }
        if (ground || body || time >= MAX_FALL_TICKS) {
            entityData.set(PHASE, Phase.SINK.ordinal());
            setDeltaMovement(velocity.normalize().scale(SINK_SPEED));
            needsSync = true;
            sound(level, SoundEvents.LIGHTNING_BOLT_IMPACT, 4, 0.5F);
        }
    }

    /** Nakadiin sa lupa at kinakain ito bago tuluyang sumabog. */
    private void sink(ServerLevel level) {
        int reach = (int) RADIUS;
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
            if (pos.distToCenterSqr(position()) <= RADIUS * RADIUS) {
                TurtleWaveEntity.breakBlock(level, pos);
            }
        }
        victims(level, RADIUS).forEach(victim -> carry(victim, getDeltaMovement()));
        if (time % 5 == 0) {
            sound(level, SoundEvents.WARDEN_HEARTBEAT, 4, 0.6F + time * 0.05F);
        }
        if (time >= SINK_TICKS) {
            detonate(level);
        }
    }

    private void burst(ServerLevel level) {
        for (int i = 0; i < BLOCKS_PER_TICK && !pendingBlocks.isEmpty(); i++) {
            TurtleWaveEntity.breakBlock(level, pendingBlocks.poll());
        }
        if (pendingBlocks.isEmpty() && time >= BURST_TICKS + LINGER_TICKS) {
            discard();
        }
    }

    private List<LivingEntity> victims(ServerLevel level, double reach) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(reach),
                victim -> victim != getOwner() && victim.isAlive() && !victim.isSpectator());
    }

    private static void carry(LivingEntity victim, Vec3 velocity) {
        victim.setDeltaMovement(velocity);
        victim.needsSync = true;
        victim.syncVelocity = true; // para makarating din sa mismong player
    }

    private void detonate(ServerLevel level) {
        entityData.set(PHASE, Phase.BURST.ordinal());
        setDeltaMovement(Vec3.ZERO);
        needsSync = true;
        Vec3 center = position();

        List<LivingEntity> victims = victims(level, DAMAGE_RADIUS);
        level.explode(getOwner(), center.x, center.y, center.z, EXPLOSION_POWER, Level.ExplosionInteraction.TNT);
        DamageSource source = level.damageSources().thrown(this, getOwner());
        for (LivingEntity victim : victims) {
            victim.hurtServer(level, source, DAMAGE);
            Vec3 away = victim.position().subtract(center);
            double distance = Math.max(away.length(), 0.5);
            Vec3 direction = away.scale(1 / distance);
            double strength = KNOCKBACK * Math.max(0.2, 1 - distance / DAMAGE_RADIUS);
            carry(victim, victim.getDeltaMovement().add(direction.x * strength,
                    Math.max(direction.y, 0.5) * strength, direction.z * strength));
        }
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
        sound(level, SoundEvents.GENERIC_EXPLODE.value(), 8, 0.5F);
        sound(level, SoundEvents.LIGHTNING_BOLT_THUNDER, 8, 0.6F);
        sound(level, SoundEvents.END_PORTAL_SPAWN, 3, 0.7F);
        queueBlocks();
    }

    private void queueBlocks() {
        BlockPos center = blockPosition();
        List<BlockPos> sphere = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-DESTROY_RADIUS, -DESTROY_RADIUS, -DESTROY_RADIUS),
                center.offset(DESTROY_RADIUS, DESTROY_RADIUS, DESTROY_RADIUS))) {
            if (pos.distSqr(center) <= DESTROY_RADIUS * DESTROY_RADIUS) {
                sphere.add(pos.immutable());
            }
        }
        sphere.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        pendingBlocks.addAll(sphere);
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Hindi maipagpapatuloy ang kalahating pagsabog pagkatapos mag-restart. */
    @Override
    public boolean shouldBeSaved() {
        return phase() == Phase.FALL && super.shouldBeSaved();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }
}
