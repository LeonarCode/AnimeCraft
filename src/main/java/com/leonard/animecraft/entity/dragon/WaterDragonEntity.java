package com.leonard.animecraft.entity.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Sea serpent ng karagatan. Bumubuga ng sinag ng tubig, at kumakagat para hilahin ang biktima pailalim. */
public class WaterDragonEntity extends ElementalDragonEntity {
    private static final EntityDataAccessor<Integer> VICTIM =
            SynchedEntityData.defineId(WaterDragonEntity.class, EntityDataSerializers.INT);
    private static final double SPEED = 0.42;
    private static final float BREAK_FREE_DAMAGE = 8;
    private static final int HOLD_TICKS = 60;
    private double orbit = random.nextDouble() * Math.PI * 2;
    private int grabbedAt;
    private Vec3 wander;

    public WaterDragonEntity(EntityType<? extends WaterDragonEntity> type, Level level) {
        super(type, level, DragonElement.WATER);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(200, 6);
    }

    /** Malapit sa ibabaw ng malalim na tubig. */
    public static boolean canSpawnInOcean(EntityType<WaterDragonEntity> type, ServerLevelAccessor level,
                                          EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return rare(level, reason, pos, random, 1500) && pos.getY() < level.getSeaLevel() - 3 && pos.getY() > level.getSeaLevel() - 12
                && level.getFluidState(pos.below(4)).is(FluidTags.WATER) && level.getFluidState(pos.above(2)).is(FluidTags.WATER);
    }

    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this); // ayos lang ang tubig
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(VICTIM, -1);
    }

    public LivingEntity victim() {
        return level().getEntity(entityData.get(VICTIM)) instanceof LivingEntity victim ? victim : null;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Sa tubig, ang {@link #swim} ang may hawak ng bilis; sa labas nito ay bumabagsak na parang isda. */
    @Override
    public void travel(Vec3 input) {
        if (getControllingPassenger() instanceof Player rider) {
            ride(rider, input);
        } else if (isInWater() && !level().isClientSide()) {
            move(MoverType.SELF, getDeltaMovement());
        } else {
            super.travel(input);
        }
    }

    @Override
    protected List<Attack> attacks() {
        return List.of(Attack.BREATH, Attack.RUSH);
    }

    @Override
    protected boolean canStart(Attack attack, LivingEntity target) {
        // Nasa tubig o nasa gilid lang nito ang kayang sakmalin.
        return attack == Attack.BREATH ? super.canStart(attack, target)
                : distanceTo(target) < 16 && isInWater() && (target.isInWater() || water(target.position().subtract(0, 1.2, 0)));
    }

    @Override
    protected Vec3 seat() {
        return new Vec3(0.2, 1.7, 0);
    }

    @Override
    protected boolean canCommand(Attack attack) {
        return attack == Attack.BREATH || isInWater();
    }

    /** Sisid at langoy kung saan nakatingin; tatalon palabas ng tubig sa Space, at gagapang lang sa lupa. */
    private void ride(Player rider, Vec3 input) {
        Vec3 now = getDeltaMovement();
        if (isInWater()) {
            Vec3 wanted = steering(rider, input).scale(SPEED * 2);
            boolean surface = !water(position().add(0, 1.4, 0));
            if (surface && input.y > 0 && input.z > 0) {
                now = new Vec3(now.x * 1.2, 0.75, now.z * 1.2);
            } else {
                now = now.lerp(surface && wanted.y > 0 ? wanted.multiply(1, 0, 1) : wanted, 0.1);
            }
        } else {
            double grip = onGround() ? 0.6 : 0.98;
            now = new Vec3(now.x * grip, now.y - 0.07, now.z * grip);
            if (onGround() && input.z > 0) {
                now = now.add(Vec3.directionFromRotation(0, rider.getYRot()).scale(0.05));
            }
        }
        setDeltaMovement(now);
        move(MoverType.SELF, now);
    }

    @Override
    protected Vec3 mouthOffset() {
        return new Vec3(2.7, 1.3, 0);
    }

    private boolean water(Vec3 spot) {
        return level().getFluidState(BlockPos.containing(spot)).is(FluidTags.WATER);
    }

    @Override
    protected void steer(ServerLevel level, LivingEntity target) {
        if (!isInWater()) {
            if (onGround() && random.nextInt(12) == 0) { // pumipiglas pabalik sa tubig
                Vec3 sea = nearestWater();
                Vec3 hop = sea.subtract(position()).multiply(1, 0, 1).normalize().scale(0.5);
                setDeltaMovement(hop.x, 0.42, hop.z);
                turnTo(hop, 60);
            }
            return;
        }
        if (attack() == Attack.RUSH) {
            return;
        }
        LivingEntity tempter = target == null ? tempter() : null;
        LivingEntity owner = getOwner();
        if (target != null) {
            orbit += 0.02;
            swim(target.position().add(Math.cos(orbit) * 9, -1, Math.sin(orbit) * 9), attack() == Attack.NONE ? SPEED : 0.1);
            if (attack() != Attack.NONE) {
                turnTo(target.position().subtract(position()), 9);
            }
            getLookControl().setLookAt(target, 40, 40);
        } else if (isOrderedToSit()) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
        } else if (tempter != null) {
            Vec3 away = position().subtract(tempter.position());
            swim(tempter.position().add(away.multiply(1, 0, 1).normalize().scale(3)), SPEED * 0.7);
            turnTo(away.scale(-1), 6);
        } else if (owner != null && owner.level() == level && !hasPassenger(owner) && distanceTo(owner) > 14) {
            if (distanceTo(owner) > 48 && owner.isInWater()) {
                snapTo(owner.getX(), owner.getY() - 3, owner.getZ(), getYRot(), 0);
            }
            swim(owner.position(), SPEED * 1.3);
        } else {
            if (wander == null || tickCount % 100 == 0 || position().distanceTo(wander) < 3) {
                Vec3 spot = position().add((random.nextDouble() - 0.5) * 36, (random.nextDouble() - 0.5) * 8, (random.nextDouble() - 0.5) * 36);
                wander = level.hasChunkAt(BlockPos.containing(spot)) && water(spot) ? spot : position().add(facing(1).scale(-6));
            }
            swim(wander, SPEED * 0.6);
        }
    }

    private Vec3 nearestWater() {
        Vec3 nearest = null;
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-10, -4, -10), blockPosition().offset(10, 2, 10))) {
            Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (level().getFluidState(pos).is(FluidTags.WATER) && (nearest == null || distanceToSqr(center) < distanceToSqr(nearest))) {
                nearest = center;
            }
        }
        return nearest != null ? nearest : position().add(random.nextDouble() - 0.5, 0, random.nextDouble() - 0.5);
    }

    /** Hindi lalabas sa tubig: hihinto sa baybayin at hindi lalampas sa ibabaw. */
    private void swim(Vec3 goal, double pace) {
        Vec3 offset = goal.subtract(position());
        Vec3 wanted = offset.length() < 0.5 ? Vec3.ZERO : offset.normalize().scale(Math.min(pace, offset.length() * 0.15));
        Vec3 front = wanted.multiply(1, 0, 1).normalize().scale(2.5);
        if (!water(position().add(front).add(0, 0.5, 0))) {
            wanted = new Vec3(0, wanted.y, 0);
        }
        if (wanted.y > -0.05 && !water(position().add(0, 2, 0))) { // likod lang ang nakalitaw
            wanted = new Vec3(wanted.x, water(position().add(0, 1.4, 0)) ? 0 : -0.08, wanted.z);
        }
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.15));
        if (getDeltaMovement().horizontalDistance() > 0.04) {
            turnTo(getDeltaMovement(), 7);
        }
    }

    @Override
    protected void finish(int rest) {
        entityData.set(VICTIM, -1);
        super.finish(rest);
    }

    @Override
    protected void perform(ServerLevel level, Attack attack, LivingEntity target, int time) {
        if (attack == Attack.BREATH) {
            Vec3 push = breathLine();
            breathe(level, target, 5, victim -> fling(victim,
                    victim.getDeltaMovement().scale(0.5).add(push.x * 0.25, 0.03, push.z * 0.25)));
            if (time >= WINDUP) {
                spray(level, ParticleTypes.SPLASH, 14);
                spray(level, ParticleTypes.BUBBLE_POP, 5);
                if (time % 8 == 0) {
                    playSound(SoundEvents.GENERIC_SPLASH, 1.5F, 0.6F);
                }
            }
            if (time > 55) {
                finish(40);
            }
            return;
        }
        LivingEntity victim = victim();
        if (victim != null) {
            drag(level, victim, time - grabbedAt);
            return;
        }
        if (time < WINDUP) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            turnTo(target.position().subtract(position()), 14);
            burst(level, ParticleTypes.BUBBLE, mouth(1), 6, 0.6, 0.1);
            return;
        }
        Vec3 path = target.getBoundingBox().getCenter().subtract(mouth(1));
        if (isInWater()) {
            setDeltaMovement(getDeltaMovement().lerp(path.normalize().scale(0.95), 0.3));
            turnTo(path, 16);
        }
        if (getBoundingBox().inflate(1.2).intersects(target.getBoundingBox()) || path.length() < 2) {
            if (isPrey(target) && strike(level, target, 7)) {
                target.stopRiding();
                entityData.set(VICTIM, target.getId());
                grabbedAt = time;
                playSound(SoundEvents.PHANTOM_BITE, 2, 0.5F);
            } else {
                finish(30);
            }
        } else if (time > WINDUP + 40) {
            finish(30);
        }
    }

    /** Nakakagat ang biktima habang lumalangoy pailalim. */
    private void drag(ServerLevel level, LivingEntity victim, int held) {
        if (!isPrey(victim) || held > HOLD_TICKS || distanceTo(victim) > 10) {
            finish(70);
            return;
        }
        Vec3 down = facing(1).scale(0.12).add(0, -0.22, 0);
        setDeltaMovement(isInWater() ? getDeltaMovement().lerp(down, 0.15) : getDeltaMovement());
        turnTo(facing(1).add(facing(1).cross(new Vec3(0, 0.12, 0))), 8); // paikot habang lumulubog
        Vec3 pull = mouth(1).subtract(0, victim.getBbHeight() / 2, 0).subtract(victim.position());
        fling(victim, pull.scale(0.4).add(getDeltaMovement()));
        burst(level, ParticleTypes.BUBBLE, victim.getBoundingBox().getCenter(), 5, 0.4, 0.1);
        if (held % 15 == 14) {
            strike(level, victim, 3);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && amount >= BREAK_FREE_DAMAGE && victim() != null) {
            finish(60); // napabitaw
        }
        return hurt;
    }
}
