package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.MoonGodDreamEffects;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Isang Turtle Wave mula pag-iipon hanggang pagsabog. Nakadikit sa may-ari at hindi sine-save. */
public class TurtleWaveEntity extends Entity {
    public enum Phase {CHARGE, FIRE, FADE}

    public static final int FULL_CHARGE = 40;
    public static final int FIRE_TICKS = 36;
    public static final int FADE_TICKS = 14;
    public static final float RADIUS = 2.5F;

    private static final int MIN_CHARGE = 12;
    private static final float MIN_POWER = 0.4F;
    private static final double RANGE = 40;
    private static final double SPEED = 3.5; // haba na nadadagdag bawat tick
    private static final double STEP = 1.5;
    private static final double MAX_TURN = Math.toRadians(2.2); // mabigat igalaw ang sinag
    private static final int HIT_EVERY = 4;
    private static final float DAMAGE = 6;
    private static final float BLAST_POWER = 4;
    private static final int COOLDOWN_TICKS = 360;

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(TurtleWaveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(TurtleWaveEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(TurtleWaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(TurtleWaveEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3fc> DIRECTION = SynchedEntityData.defineId(TurtleWaveEntity.class, EntityDataSerializers.VECTOR3);

    private InteractionHand hand = InteractionHand.MAIN_HAND;
    private boolean precharged;
    private int time; // ticks sa kasalukuyang yugto
    private Phase lastPhase = Phase.CHARGE;
    private float oldLength;
    private float shownLength;
    private Vec3 oldDirection = Vec3.ZERO;
    private Vec3 shownDirection = Vec3.ZERO;

    public TurtleWaveEntity(EntityType<? extends TurtleWaveEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param precharged buo na ang bola (pagdating gamit ang kunai), hindi na hihintayin ang pagbitaw */
    public TurtleWaveEntity(ServerPlayer owner, InteractionHand hand, boolean precharged) {
        this(ModEntityTypes.TURTLE_WAVE, owner.level());
        this.hand = hand;
        this.precharged = precharged;
        entityData.set(OWNER, owner.getId());
        follow(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(PHASE, 0);
        builder.define(POWER, 0.0F);
        builder.define(LENGTH, 0.0F);
        builder.define(DIRECTION, new Vector3f(0, 0, 1));
    }

    /** True habang nag-iipon o bumubuga ang player, para hindi makasabay ang ibang teknik. */
    public static boolean isActive(Player player) {
        return !player.level().getEntitiesOfClass(TurtleWaveEntity.class, player.getBoundingBox().inflate(4),
                wave -> wave.isAlive() && wave.entityData.get(OWNER) == player.getId() && wave.phase() != Phase.FADE).isEmpty();
    }

    /** Sa pagitan ng dalawang palad na nakaunat. */
    public static Vec3 muzzle(Vec3 eye, Vec3 direction) {
        return eye.add(direction.scale(0.9)).subtract(0, 0.4, 0);
    }

    /** Makitid sa palad, lumalapad palayo. */
    public static double radiusAt(double distance, double full) {
        return Math.min(full, 0.4 + distance * 0.35);
    }

    public Player owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    /** Sa client, nagpapalit lang kasabay ng pag-reset ng time sa tick, para walang kumukurap na frame. */
    public Phase phase() {
        return level().isClientSide() ? lastPhase : syncedPhase();
    }

    private Phase syncedPhase() {
        return Phase.values()[entityData.get(PHASE)];
    }

    public float power() {
        return entityData.get(POWER);
    }

    public float phaseTime(float partialTick) {
        return time + partialTick;
    }

    public float length(float partialTick) {
        return Mth.lerp(partialTick, oldLength, shownLength);
    }

    public Vec3 direction(float partialTick) {
        return oldDirection.lerp(shownDirection, partialTick).normalize();
    }

    @Override
    public void tick() {
        baseTick();
        if (level() instanceof ServerLevel level) {
            if (!(owner() instanceof ServerPlayer owner) || !owner.isAlive() || owner.isSpectator() || MoonGodDreamEffects.isBound(owner)) {
                discard();
                return;
            }
            follow(owner);
            switch (phase()) {
                case CHARGE -> charge(owner);
                case FIRE -> fire(level, owner);
                case FADE -> {
                    if (time >= FADE_TICKS) {
                        discard();
                    }
                }
            }
            time++;
            return;
        }
        Player owner = owner();
        if (owner != null) {
            follow(owner);
        }
        time++;
        Vec3 direction = new Vec3(entityData.get(DIRECTION));
        if (syncedPhase() != lastPhase) {
            if (lastPhase == Phase.CHARGE) {
                shownDirection = direction;
            }
            lastPhase = syncedPhase();
            time = 0;
        }
        oldDirection = shownDirection;
        shownDirection = direction;
        oldLength = shownLength;
        shownLength = entityData.get(LENGTH);
    }

    private void follow(Player owner) {
        setPos(owner.getX(), owner.getY() + 1, owner.getZ());
    }

    private void charge(ServerPlayer owner) {
        if (!owner.getItemInHand(hand).is(ModItems.TURTLE_WAVE)) {
            discard();
            return;
        }
        if (precharged ? time >= 3 : !owner.isUsingItem()) {
            if (!precharged && time < MIN_CHARGE) {
                discard(); // pitik lang: walang lalabas
                return;
            }
            float charge = precharged ? 1 : Math.min(1, (float) time / FULL_CHARGE);
            entityData.set(POWER, Mth.lerp(charge, MIN_POWER, 1));
            entityData.set(DIRECTION, owner.getLookAngle().toVector3f());
            owner.getCooldowns().addCooldown(owner.getItemInHand(hand), COOLDOWN_TICKS);
            enter(Phase.FIRE);
            sound(owner.position(), SoundEvents.WARDEN_SONIC_BOOM, 2.5F, 1.3F);
            sound(owner.position(), SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5F, 0.6F);
            return;
        }
        float pitch = 0.8F + Math.min(1, (float) time / FULL_CHARGE);
        if (time == 0) {
            sound(owner.position(), SoundEvents.BEACON_ACTIVATE, 0.9F, 1.6F);
        }
        if (time % 6 == 0) {
            sound(owner.position(), SoundEvents.CONDUIT_AMBIENT_SHORT, 1.2F, pitch);
        }
        if (time == FULL_CHARGE) {
            sound(owner.position(), SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.8F); // puno na
        }
    }

    private void enter(Phase phase) {
        entityData.set(PHASE, phase.ordinal());
        time = -1; // magiging 0 sa dulo ng tick
    }

    private void fire(ServerLevel level, ServerPlayer owner) {
        Vec3 direction = new Vec3(entityData.get(DIRECTION));
        Vec3 look = owner.getLookAngle();
        double angle = Math.acos(Mth.clamp(direction.dot(look), -1, 1));
        if (angle > 1.0E-3) {
            direction = direction.lerp(look, Math.min(1, MAX_TURN / angle)).normalize();
            entityData.set(DIRECTION, direction.toVector3f());
        }
        owner.resetFallDistance();
        double full = RADIUS * power();
        Vec3 start = muzzle(owner.getEyePosition(), direction);
        double length = carve(level, start, direction, Math.min(RANGE, entityData.get(LENGTH) + SPEED), full);
        entityData.set(LENGTH, (float) length);
        Vec3 tip = start.add(direction.scale(length));
        push(level, owner, start, tip, direction, full);
        if (time % 5 == 0) {
            sound(start, SoundEvents.BREEZE_WHIRL, 1.8F, 0.5F);
            sound(tip, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5F, 0.7F);
        }
        if (time >= FIRE_TICKS) {
            enter(Phase.FADE);
            level.explode(owner, null, null, tip.x, tip.y, tip.z, BLAST_POWER * power(), false, Level.ExplosionInteraction.TNT,
                    ParticleTypes.EXPLOSION_EMITTER, ParticleTypes.EXPLOSION_EMITTER, WeightedList.of(), SoundEvents.GENERIC_EXPLODE);
        }
    }

    /** Inuukit ang daraanan ng sinag. Ibinabalik ang haba: putol sa hindi nababasag gaya ng bedrock. */
    private static double carve(ServerLevel level, Vec3 start, Vec3 direction, double length, double full) {
        for (double distance = 0; distance <= length; distance += STEP) {
            Vec3 point = start.add(direction.scale(distance));
            BlockPos center = BlockPos.containing(point);
            if (level.getBlockState(center).getDestroySpeed(level, center) < 0) {
                return distance;
            }
            double radius = radiusAt(distance, full);
            int reach = (int) Math.ceil(radius);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
                if (pos.distToCenterSqr(point) <= radius * radius) {
                    breakBlock(level, pos);
                }
            }
        }
        return length;
    }

    /** Walang item drops: libo-libong block ang nasisira. */
    static void breakBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.isAir() && !(state.getBlock() instanceof LiquidBlock) && state.getDestroySpeed(level, pos) >= 0) {
            level.destroyBlock(pos, false);
        }
    }

    /** Tinatangay ng sinag ang mga tinatamaan habang paulit-ulit na nasusunog. */
    private void push(ServerLevel level, ServerPlayer owner, Vec3 start, Vec3 tip, Vec3 direction, double radius) {
        DamageSource source = level.damageSources().playerAttack(owner);
        for (LivingEntity victim : SwordServer.targets(owner, new AABB(start, tip).inflate(radius), victim -> {
            AABB box = victim.getBoundingBox().inflate(radius * 0.8);
            return box.contains(start) || box.contains(tip) || box.clip(start, tip).isPresent();
        })) {
            victim.setDeltaMovement(direction.scale(0.9 * power()));
            victim.needsSync = true;
            victim.syncVelocity = true; // para makarating din sa mismong player
            if (time % HIT_EVERY == 0) {
                ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
                victim.hurtServer(level, source, DAMAGE * power());
            }
        }
    }

    private void sound(Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
