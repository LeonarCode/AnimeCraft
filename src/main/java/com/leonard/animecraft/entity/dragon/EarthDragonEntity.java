package com.leonard.animecraft.entity.dragon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.List;

/** Reptile na apat ang paa at batong baluti; hindi lumilipad. Nanunuwag at nagpapatusok ng bato mula sa lupa. */
public class EarthDragonEntity extends ElementalDragonEntity {
    private static final double CHARGE_SPEED = 0.95;
    private static final int CHARGE_TICKS = 26;
    private static final double SLAM_RADIUS = 5;
    private Vec3 charge = Vec3.ZERO;

    public EarthDragonEntity(EntityType<? extends EarthDragonEntity> type, Level level) {
        super(type, level, DragonElement.EARTH);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(260, 16)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.STEP_HEIGHT, 1.6);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new BusyGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, this::isFood, false));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.3, 12, 6));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected List<Attack> attacks() {
        return List.of(Attack.RUSH, Attack.SUMMON);
    }

    @Override
    protected boolean canStart(Attack attack, LivingEntity target) {
        return onGround() && distanceTo(target) < 18 && (attack == Attack.SUMMON || distanceTo(target) > 5);
    }

    @Override
    protected Vec3 seat() {
        return new Vec3(1.5, 3.0, 0);
    }

    @Override
    protected boolean canCommand(Attack attack) {
        return onGround();
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        return new Vec3(rider.xxa * 0.5, 0, rider.zza > 0 ? rider.zza : rider.zza * 0.4);
    }

    @Override
    protected float getRiddenSpeed(Player rider) {
        return 0.3F;
    }

    /** Hindi lumilipad, pero tumatalon sa Space. */
    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        if (rider.isJumping() && canSimulateMovement()) {
            Vec3 now = getDeltaMovement();
            if (isInWater()) {
                setDeltaMovement(now.x, Math.min(0.3, now.y + 0.06), now.z);
            } else if (onGround()) {
                setDeltaMovement(now.x, 0.75, now.z);
            }
        }
    }

    @Override
    protected Vec3 mouthOffset() {
        return new Vec3(4, 1.6, 0);
    }

    @Override
    protected void steer(ServerLevel level, LivingEntity target) {
        // Pathfinding ang nagpapalakad dito.
    }

    private BlockParticleOption dust() {
        BlockState ground = getBlockStateOn();
        return new BlockParticleOption(ParticleTypes.BLOCK, ground.isAir() ? Blocks.STONE.defaultBlockState() : ground);
    }

    @Override
    protected void perform(ServerLevel level, Attack attack, LivingEntity target, int time) {
        if (time < WINDUP) {
            turnTo(target.position().subtract(position()), 12);
            burst(level, dust(), position().add(facing(1).scale(2)), 5, 0.8, 0.1);
            return;
        }
        if (attack == Attack.SUMMON) {
            if (time == WINDUP) {
                slam(level);
            }
            if (time > WINDUP + 22) {
                finish(50);
            }
            return;
        }
        if (time == WINDUP) {
            charge = target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(CHARGE_SPEED);
        }
        turnTo(charge, 40);
        setDeltaMovement(charge.x, getDeltaMovement().y, charge.z);
        burst(level, dust(), position().add(0, 0.3, 0), 14, 1.2, 0.15);
        if (time % 5 == 0) {
            playSound(SoundEvents.RAVAGER_STEP, 2, 0.5F);
        }
        for (LivingEntity victim : preyIn(getBoundingBox().inflate(0.8, 0.2, 0.8).move(charge))) {
            if (strike(level, victim, 13)) {
                fling(victim, charge.scale(1.2).add(0, 0.75, 0));
                playSound(SoundEvents.RAVAGER_ATTACK, 2, 0.5F);
            }
        }
        if (horizontalCollision && time > WINDUP + 2) { // bumangga sa pader: matagal bago makabawi
            playSound(SoundEvents.MACE_SMASH_GROUND, 2, 0.6F);
            burst(level, dust(), mouth(1), 50, 1, 0.2);
            finish(90);
        } else if (time > WINDUP + CHARGE_TICKS) {
            finish(50);
        }
    }

    /** Hampas ng dalawang paa, saka tatlong hanay ng batong tulis papunta sa kalaban. */
    private void slam(ServerLevel level) {
        Vec3 front = position().add(facing(1).scale(2.5));
        for (int i = 0; i < 40; i++) {
            double angle = i * Math.PI / 20;
            Vec3 at = front.add(Math.cos(angle) * SLAM_RADIUS * 0.8, 0.2, Math.sin(angle) * SLAM_RADIUS * 0.8);
            burst(level, dust(), at, 5, 0.3, 0.15);
        }
        playSound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2.5F, 0.5F);
        for (LivingEntity victim : preyIn(getBoundingBox().inflate(SLAM_RADIUS, 1, SLAM_RADIUS))) {
            if (victim.position().subtract(front).horizontalDistance() < SLAM_RADIUS && Math.abs(victim.getY() - getY()) < 1.5
                    && strike(level, victim, 8)) {
                Vec3 away = victim.position().subtract(position()).multiply(1, 0, 1).normalize().scale(0.5);
                fling(victim, away.add(0, 0.5, 0));
            }
        }
        for (int lane = -1; lane <= 1; lane++) {
            Vec3 line = facing(1).yRot(lane * 0.35F);
            for (int i = 0; i < 9; i++) {
                Vec3 ground = ground(position().add(line.scale(4 + i * 1.5)));
                if (ground != null && Math.abs(ground.y - getY()) < 5) {
                    DragonHazardEntity.spawn(level, this, DragonHazardEntity.Kind.SPIKE, ground, null).delay(i * 2);
                }
            }
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 1.2F, 0.5F);
    }

    /** Pinipigilan ang paglalakad habang umaatake. */
    private final class BusyGoal extends Goal {
        private BusyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return attack() != Attack.NONE || caller() != null;
        }

        @Override
        public void tick() {
            if (attack() == Attack.NONE && caller() != null) { // hinihintay ang lumalapit na mage
                getLookControl().setLookAt(caller(), 30, 30);
            }
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }
}
