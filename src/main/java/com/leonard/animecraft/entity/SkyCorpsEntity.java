package com.leonard.animecraft.entity;

import com.leonard.animecraft.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Sundalo ng Sky Corps — mga titan lang ang tinutugis. Kumakabit ng cable sa core, umiikot sa
 * likod ng titan, hihiwa, saka sisipa palayo para umulit. Gaganti lang sa iba kapag inatake.
 */
public class SkyCorpsEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> CABLE_TARGET =
            SynchedEntityData.defineId(SkyCorpsEntity.class, EntityDataSerializers.INT);
    private static final int NO_CABLE = -1;
    private static final double CABLE_RANGE = 32;
    private static final double FLIGHT_SPEED = 0.85;
    private static final double SLASH_REACH = 2.4;
    private static final int MAX_FLIGHT_TICKS = 80;
    private static final int RELOAD_TICKS = 30;

    private int reload = 10;
    private float flight;
    private float previousFlight;

    public SkyCorpsEntity(EntityType<? extends SkyCorpsEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0) // dagdag pa ang tama ng blade
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CABLE_TARGET, NO_CABLE);
    }

    public boolean isGrappling() {
        return entityData.get(CABLE_TARGET) != NO_CABLE;
    }

    /** Titan na kinakabitan ng cable, o null; gumagana rin sa client para sa pagguhit. */
    public StonehideTitanEntity cableTarget() {
        return isGrappling() && level().getEntity(entityData.get(CABLE_TARGET)) instanceof StonehideTitanEntity titan ? titan : null;
    }

    /** 0 hanggang 1: pose ng paglipad sa client. */
    public float flight(float partialTick) {
        return Mth.lerp(partialTick, previousFlight, flight);
    }

    @Override
    public void tick() {
        super.tick();
        previousFlight = flight;
        flight = Mth.clamp(flight + (isGrappling() ? 0.25F : -0.15F), 0, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GrappleGoal());
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, StonehideTitanEntity.class, 8.0F, 1.1, 1.3)); // hindi lalaban sa paanan
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true) {
            @Override
            public boolean canUse() {
                return !(getTarget() instanceof StonehideTitanEntity) && super.canUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SkyCorpsEntity.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, StonehideTitanEntity.class, false) {
            /** Kita ang higante kahit may puno sa pagitan; laging humihingi ng line of sight ang vanilla. */
            @Override
            protected void findTarget() {
                double range = getFollowDistance();
                target = level().getEntitiesOfClass(StonehideTitanEntity.class, getBoundingBox().inflate(range),
                                titan -> titan.isAlive() && distanceTo(titan) <= range).stream()
                        .min(Comparator.comparingDouble(SkyCorpsEntity.this::distanceToSqr)).orElse(null);
            }
        });
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        EntitySpawnReason reason, SpawnGroupData group) {
        equip(EquipmentSlot.MAINHAND, new ItemStack(ModItems.ODM_BLADE));
        equip(EquipmentSlot.OFFHAND, new ItemStack(ModItems.ODM_BLADE));
        equip(EquipmentSlot.CHEST, new ItemStack(ModItems.VERTICAL_GEAR));
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Hindi nahuhulog: ang blade ay hindi totoong item, at ang gear ay ginagawa mula sa Titan Core. */
    private void equip(EquipmentSlot slot, ItemStack stack) {
        setItemSlot(slot, stack);
        setDropChance(slot, 0);
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false;
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false; // sinasalo ng gas ng gear ang pagbagsak
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (reload > 0) {
            reload--;
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    private final class GrappleGoal extends Goal {
        private int time;
        private int side;
        private boolean done;

        private GrappleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return reload == 0 && !isPassenger() && getTarget() instanceof StonehideTitanEntity titan && titan.isAlive()
                    && distanceTo(titan) < CABLE_RANGE;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && time < MAX_FLIGHT_TICKS && getTarget() instanceof StonehideTitanEntity titan && titan.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            time = 0;
            done = false;
            StonehideTitanEntity titan = (StonehideTitanEntity) getTarget();
            Vec3 right = titan.facing(1).cross(new Vec3(0, 1, 0));
            side = position().subtract(titan.position()).dot(right) >= 0 ? 1 : -1; // sa mas malapit na gilid iikot
            entityData.set(CABLE_TARGET, titan.getId());
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().add(0, 0.6, 0));
            playSound(SoundEvents.CROSSBOW_SHOOT, 1, 1.4F);
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level) || !(getTarget() instanceof StonehideTitanEntity titan)) {
                return;
            }
            time++;
            Vec3 core = titan.corePosition(1);
            Vec3 facing = titan.facing(1);
            Vec3 body = getBoundingBox().getCenter();
            boolean behind = body.subtract(titan.position()).dot(facing) < -titan.getBbWidth() * 0.6;
            Vec3 goal = behind ? core.subtract(facing.scale(1.6))
                    : core.add(facing.cross(new Vec3(0, 1, 0)).scale(side * titan.getBbWidth() * 1.4)).subtract(facing.scale(2.2));
            Vec3 wanted = goal.subtract(body);
            wanted = wanted.normalize().scale(Math.min(FLIGHT_SPEED, 0.2 + wanted.length() * 0.4));
            setDeltaMovement(getDeltaMovement().lerp(wanted, 0.3));
            needsSync = true;

            Vec3 look = (behind ? core : goal).subtract(body);
            float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            getLookControl().setLookAt(core);
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.45), getZ(), 1, 0.05, 0.05, 0.05, 0.02); // gas

            if (behind && body.distanceTo(core) < SLASH_REACH) {
                slash(level, titan, core, facing);
            }
        }

        private void slash(ServerLevel level, StonehideTitanEntity titan, Vec3 core, Vec3 facing) {
            swingForAttack(InteractionHand.MAIN_HAND);
            doHurtTarget(level, titan);
            Vec3 at = core.subtract(facing.scale(0.6));
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 3, 0.5, 0.4, 0.5, 0);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_SWEEP, getSoundSource(), 1.5F, 1.3F);
            setDeltaMovement(facing.scale(-0.7).add(0, 0.45, 0)); // sipa palayo
            needsSync = true;
            done = true;
        }

        @Override
        public void stop() {
            entityData.set(CABLE_TARGET, NO_CABLE);
            reload = RELOAD_TICKS;
        }
    }
}
