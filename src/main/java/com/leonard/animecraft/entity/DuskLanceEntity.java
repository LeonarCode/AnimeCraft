package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.MoonGodDreamEffects;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import com.leonard.animecraft.sword.SwordServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** Isang Dusk Lance: sumusunod sa may-ari habang nag-iipon, nakapirmi na sa mundo pagkaputok. Hindi sine-save. */
public class DuskLanceEntity extends Entity {
    public static final int FULL_CHARGE = 30;
    public static final int SLAM_START = 24; // dito nagsisimulang magsara ang dalawang talim
    public static final int RELEASE_TICKS = 32;

    private static final int MIN_CHARGE = 12;
    private static final float MIN_POWER = 0.4F;
    private static final double RANGE = 64;
    private static final double TUNNEL_RADIUS = 1.5;
    private static final double HIT_RADIUS = 0.6;
    private static final double CARVE_PER_TICK = 8; // hinahati ang pagbasag para hindi bumigat ang isang tick
    private static final float DAMAGE = 45;
    private static final int COOLDOWN_TICKS = 400;

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(DuskLanceEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> RELEASED = SynchedEntityData.defineId(DuskLanceEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(DuskLanceEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(DuskLanceEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3fc> START = SynchedEntityData.defineId(DuskLanceEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3fc> DIRECTION = SynchedEntityData.defineId(DuskLanceEntity.class, EntityDataSerializers.VECTOR3);

    private InteractionHand hand = InteractionHand.MAIN_HAND;
    private boolean precharged;
    private int time; // ticks sa kasalukuyang yugto
    private boolean shownReleased;
    private Vec3 beamStart = Vec3.ZERO;
    private Vec3 beamDirection = Vec3.ZERO;

    public DuskLanceEntity(EntityType<? extends DuskLanceEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** @param precharged buo na ang prism (pagdating gamit ang kunai), hindi na hihintayin ang pagbitaw */
    public DuskLanceEntity(ServerPlayer owner, InteractionHand hand, boolean precharged) {
        this(ModEntityTypes.DUSK_LANCE, owner.level());
        this.hand = hand;
        this.precharged = precharged;
        entityData.set(OWNER, owner.getId());
        follow(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
        builder.define(RELEASED, false);
        builder.define(POWER, 0.0F);
        builder.define(LENGTH, 0.0F);
        builder.define(START, new Vector3f());
        builder.define(DIRECTION, new Vector3f(0, 0, 1));
    }

    /** True habang nag-iipon ang player, para hindi makasabay ang ibang teknik. */
    public static boolean isActive(Player player) {
        return !player.level().getEntitiesOfClass(DuskLanceEntity.class, player.getBoundingBox().inflate(4),
                lance -> lance.isAlive() && lance.entityData.get(OWNER) == player.getId() && !lance.released()).isEmpty();
    }

    /** Sa harap ng mga palad, mas mababa sa tingin para hindi matakpan ang tinatarget. */
    public static Vec3 muzzle(Vec3 eye, Vec3 direction) {
        return eye.add(direction.scale(1.5)).subtract(0, 0.4, 0);
    }

    public Player owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    /** Sa client, nagpapalit lang kasabay ng pag-reset ng time sa tick, para walang kumukurap na frame. */
    public boolean released() {
        return level().isClientSide() ? shownReleased : entityData.get(RELEASED);
    }

    public float power() {
        return entityData.get(POWER);
    }

    public float phaseTime(float partialTick) {
        return time + partialTick;
    }

    public float length() {
        return entityData.get(LENGTH);
    }

    public Vec3 start() {
        return new Vec3(entityData.get(START));
    }

    public Vec3 direction() {
        return new Vec3(entityData.get(DIRECTION));
    }

    @Override
    public void tick() {
        baseTick();
        if (level() instanceof ServerLevel level) {
            if (entityData.get(RELEASED)) {
                carve(level);
                if (time >= RELEASE_TICKS) {
                    discard();
                }
            } else if (owner() instanceof ServerPlayer owner && owner.isAlive() && !owner.isSpectator() && !MoonGodDreamEffects.isBound(owner)
                    && owner.getItemInHand(hand).is(ModItems.DUSK_LANCE)) {
                follow(owner);
                charge(level, owner);
            } else {
                discard();
            }
            time++;
            return;
        }
        time++;
        if (entityData.get(RELEASED) && !shownReleased) {
            shownReleased = true;
            time = 0;
        }
        Player owner = owner();
        if (!shownReleased && owner != null) {
            follow(owner);
        }
    }

    private void follow(Player owner) {
        setPos(owner.getX(), owner.getY() + 1, owner.getZ());
    }

    private void charge(ServerLevel level, ServerPlayer owner) {
        if (precharged ? time >= 3 : !owner.isUsingItem()) {
            if (!precharged && time < MIN_CHARGE) {
                discard(); // pitik lang: walang lalabas
                return;
            }
            release(level, owner);
            return;
        }
        if (time == 0) {
            sound(owner.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.6F, 0.6F);
        }
        if (time < SLAM_START && time % 4 == 0) { // tahimik mula sa pagsara hanggang sa salpukan
            sound(owner.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.6F + 1.3F * time / SLAM_START);
        }
        if (time == FULL_CHARGE) {
            sound(owner.position(), SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.6F);
            sound(owner.position(), SoundEvents.BEACON_POWER_SELECT, 1.2F, 1.9F);
        }
    }

    private void release(ServerLevel level, ServerPlayer owner) {
        float power = Mth.lerp(precharged ? 1 : Math.min(1, (float) time / FULL_CHARGE), MIN_POWER, 1);
        beamDirection = owner.getLookAngle();
        beamStart = muzzle(owner.getEyePosition(), beamDirection);
        double length = reach(level, beamStart, beamDirection);
        entityData.set(POWER, power);
        entityData.set(START, beamStart.toVector3f());
        entityData.set(DIRECTION, beamDirection.toVector3f());
        entityData.set(LENGTH, (float) length);
        entityData.set(RELEASED, true);
        time = -1; // magiging 0 sa dulo ng tick
        owner.getCooldowns().addCooldown(owner.getItemInHand(hand), COOLDOWN_TICKS);

        Vec3 tip = beamStart.add(beamDirection.scale(length));
        pierce(level, owner, tip, power);
        sound(beamStart, SoundEvents.WARDEN_SONIC_BOOM, 2.5F, 1.8F);
        sound(beamStart, SoundEvents.TRIDENT_THUNDER.value(), 1.5F, 1.6F);
        sound(beamStart, SoundEvents.GLASS_BREAK, 1.5F, 0.6F);
        sound(tip, SoundEvents.AMETHYST_CLUSTER_BREAK, 3, 0.5F);
    }

    /** Haba ng sinag: putol sa hindi nababasag gaya ng bedrock, at sa hindi pa naka-load na lugar. */
    private static double reach(ServerLevel level, Vec3 start, Vec3 direction) {
        for (double distance = 0; distance < RANGE; distance += 0.25) {
            BlockPos pos = BlockPos.containing(start.add(direction.scale(distance)));
            if (!level.isLoaded(pos) || level.getBlockState(pos).getDestroySpeed(level, pos) < 0) {
                return distance;
            }
        }
        return RANGE;
    }

    /** Isang tama sa bawat nasa linya, mula mismo sa mata para tamaan din ang nakadikit. */
    private void pierce(ServerLevel level, ServerPlayer owner, Vec3 tip, float power) {
        Vec3 from = owner.getEyePosition();
        DamageSource source = level.damageSources().playerAttack(owner);
        for (LivingEntity victim : SwordServer.targets(owner, new AABB(from, tip).inflate(HIT_RADIUS), victim -> {
            AABB box = victim.getBoundingBox().inflate(HIT_RADIUS);
            return box.contains(from) || box.contains(tip) || box.clip(from, tip).isPresent();
        })) {
            ((DamageCooldownAccessor) victim).animecraft$setDamageCooldown(0);
            victim.hurtServer(level, source, DAMAGE * power);
        }
    }

    private void carve(ServerLevel level) {
        double length = entityData.get(LENGTH);
        double radius = TUNNEL_RADIUS * power();
        int reach = (int) Math.ceil(radius);
        double end = Math.min(length, (time + 1) * CARVE_PER_TICK);
        for (double distance = time * CARVE_PER_TICK; distance < end; distance++) {
            Vec3 point = beamStart.add(beamDirection.scale(distance));
            BlockPos center = BlockPos.containing(point);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach), center.offset(reach, reach, reach))) {
                if (level.isLoaded(pos) && pos.distToCenterSqr(point) <= radius * radius) {
                    TurtleWaveEntity.breakBlock(level, pos);
                }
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
