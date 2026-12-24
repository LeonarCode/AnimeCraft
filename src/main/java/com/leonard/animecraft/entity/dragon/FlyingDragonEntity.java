package com.leonard.animecraft.entity.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Mga lumilipad: umiikot sa langit, lumalapag para magpahinga, at sinusundan ang may-ari. */
public abstract class FlyingDragonEntity extends ElementalDragonEntity {
    private static final int SOAR_TICKS = 500;
    private static final int REST_TICKS = 500;
    private static final double TELEPORT_DISTANCE = 56;

    private final double speed;
    private final double orbitRadius;
    private final double orbitHeight;
    private double orbit = random.nextDouble() * Math.PI * 2;
    private int orbitDirection = random.nextBoolean() ? 1 : -1;
    private int mood = random.nextInt(SOAR_TICKS);
    private boolean soaring = random.nextBoolean();
    private Vec3 home;
    private Vec3 ownerSpot = Vec3.ZERO;
    private int ownerStill;

    protected FlyingDragonEntity(EntityType<? extends FlyingDragonEntity> type, Level level, DragonElement element,
                                 double speed, double orbitRadius, double orbitHeight) {
        super(type, level, element);
        this.speed = speed;
        this.orbitRadius = orbitRadius;
        this.orbitHeight = orbitHeight;
    }

    /** Taas mula sa lupa kapag nagpapahinga; 0 kapag may mga paa. */
    protected double hoverHeight() {
        return 0;
    }

    @Override
    protected Vec3 riddenMouth() {
        return hoverHeight() == 0 ? new Vec3(0.7, -1.6, 0) : Vec3.ZERO; // walang mahabang leeg ang Wind
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Walang hatak ng hangin: ang {@link #fly} ang may hawak ng bilis. */
    @Override
    public void travel(Vec3 input) {
        if (getControllingPassenger() instanceof Player rider) {
            glide(rider, input);
        } else if (level().isClientSide()) {
            super.travel(input);
        } else {
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    @Override
    public boolean isFlyingVehicle() {
        return true;
    }

    /** Lipad ng nakasakay: kung saan nakatingin, doon ang punta; lumulutang kapag walang pinipindot. */
    private void glide(Player rider, Vec3 input) {
        Vec3 wanted = steering(rider, input).scale(speed * 1.5);
        boolean idle = input.lengthSqr() < 1.0E-4;
        if (onGround()) {
            wanted = idle ? new Vec3(0, -0.08, 0) : wanted.add(0, 0.15, 0); // aangat pagsulong
        }
        setDeltaMovement(getDeltaMovement().lerp(wanted, idle ? 0.12 : 0.08));
        move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    protected void steer(ServerLevel level, LivingEntity target) {
        if (home == null) {
            home = position();
        }
        if (attack() == Attack.RUSH) {
            return; // ang atake ang nagmamaneho
        }
        LivingEntity owner = getOwner();
        LivingEntity tempter = target == null ? tempter() : null;
        if (target != null) {
            fight(target);
        } else if (isOrderedToSit()) {
            land(position());
        } else if (tempter != null) {
            approach(tempter);
        } else if (owner != null && owner.level() == level && !hasPassenger(owner)) {
            follow(level, owner);
        } else {
            roam();
        }
    }

    private void fight(LivingEntity target) {
        if (horizontalCollision || random.nextInt(160) == 0) {
            orbitDirection = -orbitDirection;
        }
        boolean aiming = attack() != Attack.NONE;
        if (aiming) { // nananatili sa panig nito; kapag lumampas sa target, mababaligtad ang buga
            Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
            away = away.lengthSqr() < 0.01 ? facing(1).scale(-1) : away.normalize();
            Vec3 goal = target.position().add(away.scale(orbitRadius * 0.75)).add(0, orbitHeight, 0);
            fly(new Vec3(goal.x, Math.max(goal.y, clearance(goal)), goal.z), 0.3);
            turnTo(target.position().subtract(position()), 9);
        } else {
            circle(target.position(), orbitRadius, orbitHeight, 1);
        }
        getLookControl().setLookAt(target, 40, 40);
    }

    private void roam() {
        if (--mood <= 0) {
            soaring = !soaring;
            mood = (soaring ? SOAR_TICKS : REST_TICKS) + random.nextInt(300);
        }
        if (soaring) {
            circle(home, 26, 16 + Math.sin(tickCount * 0.02) * 3, 0.7);
        } else {
            land(position());
        }
    }

    private void approach(LivingEntity player) {
        Vec3 away = position().subtract(player.position()).multiply(1, 0, 1);
        Vec3 spot = player.position().add(away.normalize().scale(3.5));
        if (away.length() < 6) {
            land(position());
        } else {
            fly(new Vec3(spot.x, player.getY() + Math.min(5, away.length() * 0.3), spot.z), speed * 0.7);
        }
        if (away.length() < 8) {
            turnTo(away.scale(-1), 6);
        }
        getLookControl().setLookAt(player, 30, 30);
    }

    private void follow(ServerLevel level, LivingEntity owner) {
        ownerStill = owner.position().distanceToSqr(ownerSpot) < 0.01 ? ownerStill + 1 : 0;
        ownerSpot = owner.position();
        if (distanceTo(owner) > TELEPORT_DISTANCE) {
            Vec3 arrive = owner.position().add(0, orbitHeight + 4, 0);
            if (level.noCollision(this, getDimensions(getPose()).makeBoundingBox(arrive))) {
                snapTo(arrive.x, arrive.y, arrive.z, getYRot(), 0);
                setDeltaMovement(Vec3.ZERO);
            }
        } else if (ownerStill > 60) { // tatabi sa may-ari kapag nakatayo lang ito
            approach(owner);
        } else {
            circle(owner.position(), 9, 8, 1);
        }
    }

    private void circle(Vec3 center, double radius, double height, double pace) {
        orbit += speed * 0.8 * pace / radius * orbitDirection;
        Vec3 goal = center.add(Math.cos(orbit) * radius, height, Math.sin(orbit) * radius);
        fly(new Vec3(goal.x, Math.max(goal.y, clearance(goal)), goal.z), speed * Math.max(pace, 0.6));
    }

    /** Ligtas na taas sa ibabaw ng mga puno at bundok sa daraanan. */
    private double clearance(Vec3 goal) {
        Vec3 ahead = position().add(goal.subtract(position()).normalize().scale(8));
        double height = -Double.MAX_VALUE;
        for (Vec3 spot : new Vec3[]{position(), ahead}) {
            BlockPos pos = BlockPos.containing(spot);
            if (level().hasChunkAt(pos)) {
                height = Math.max(height, level().getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) + 3);
            }
        }
        return height;
    }

    protected void fly(Vec3 goal, double pace) {
        Vec3 offset = goal.subtract(position());
        Vec3 wanted = offset.length() < 0.4 ? Vec3.ZERO : offset.normalize().scale(Math.min(pace, offset.length() * 0.15));
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.12));
        if (attack() == Attack.NONE && getDeltaMovement().horizontalDistance() > 0.05) { // sa atake, sa target nakaharap
            turnTo(getDeltaMovement(), 8);
        }
        if (tickCount % 22 == 0 && !onGround() && hoverHeight() == 0) {
            playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.9F, element.voice);
        }
    }

    private void land(Vec3 spot) {
        Vec3 ground = ground(spot);
        double height = ground == null ? 0 : getY() - ground.y - hoverHeight();
        double fall = ground == null || onGround() && hoverHeight() == 0 ? 0 : -Math.clamp(height * 0.12, -0.2, 0.35);
        Vec3 now = getDeltaMovement();
        // Dahan-dahang pababa pero laging nakadikit sa lupa kapag nakalapag na.
        setDeltaMovement(now.x * 0.8, now.y + ((onGround() ? -0.08 : Math.min(fall, hoverHeight() == 0 ? -0.06 : fall)) - now.y) * 0.3, now.z * 0.8);
    }
}
