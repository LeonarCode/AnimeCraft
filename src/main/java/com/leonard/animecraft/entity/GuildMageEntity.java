package com.leonard.animecraft.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Guild Mage: kaugali ng Shinobi at iron golem (pumapatay ng halimaw, gaganti lang sa player),
 * pero lumalayo at bumibira ng random na elemento sa pamamagitan ng magic circle.
 */
public class GuildMageEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> CASTING =
            SynchedEntityData.defineId(GuildMageEntity.class, EntityDataSerializers.INT);
    private static final int CAST_TICKS = 18;
    private static final double RANGE = 14;
    private static final double TOO_CLOSE = 5;

    private MagicElement lastElement;
    private float cast;
    private float previousCast;

    public GuildMageEntity(EntityType<? extends GuildMageEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CASTING, -1);
    }

    /** Elementong binubuo sa magic circle; null kapag wala. */
    public MagicElement casting() {
        int id = entityData.get(CASTING);
        return id < 0 ? null : MagicElement.values()[id];
    }

    public void startCast(MagicElement element) {
        entityData.set(CASTING, element == null ? -1 : element.ordinal());
        if (element != null) {
            playSound(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.4F);
        }
    }

    /** 0 hanggang 1: laki ng magic circle at pagtaas ng kamay sa client. */
    public float cast(float partialTick) {
        return Mth.lerp(partialTick, previousCast, cast);
    }

    /** Gitna ng magic circle, sa harap ng nakaunat na kamay. */
    public static Vec3 circle(Vec3 eye, Vec3 look) {
        return eye.add(look.scale(1.1)).subtract(0, 0.25, 0);
    }

    public void release(ServerLevel level, MagicElement element, LivingEntity target) {
        Vec3 look = target.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
        level.addFreshEntity(new MagicSpellEntity(level, this, target, element, circle(getEyePosition(), look)));
    }

    @Override
    public void tick() {
        super.tick();
        previousCast = cast;
        cast = Mth.clamp(cast + (casting() != null ? 0.12F : -0.2F), 0, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CastGoal());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 5, true, false,
                (mob, level) -> mob instanceof Enemy && !(mob instanceof Creeper)));
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return false; // gaya ng Shinobi at iron golem
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    /** Pumipili ng random na elemento, pero hindi inuulit ang kakatapos lang. */
    private MagicElement nextElement() {
        MagicElement[] all = MagicElement.values();
        MagicElement next = all[random.nextInt(all.length)];
        if (next == lastElement) {
            next = all[(next.ordinal() + 1 + random.nextInt(all.length - 1)) % all.length];
        }
        lastElement = next;
        return next;
    }

    private final class CastGoal extends Goal {
        private int cooldown;
        private int time;
        private int strafe = 1;

        private CastGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            cooldown = 5;
            setAggressive(true);
        }

        @Override
        public void stop() {
            startCast(null);
            setAggressive(false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            getLookControl().setLookAt(target, 30, 30);
            boolean sees = getSensing().hasLineOfSight(target);
            double distance = distanceTo(target);
            MagicElement element = casting();
            if (element != null) {
                getNavigation().stop();
                lookAt(target, 30, 30);
                if (++time >= CAST_TICKS) {
                    if (sees) {
                        release(level, element, target);
                    }
                    startCast(null);
                    cooldown = 20 + random.nextInt(15);
                }
                return;
            }
            if (!sees || distance > RANGE) {
                getNavigation().moveTo(target, 1.1);
            } else {
                getNavigation().stop();
                lookAt(target, 30, 30);
                if (random.nextInt(40) == 0) {
                    strafe = -strafe;
                }
                getMoveControl().strafe(distance < TOO_CLOSE ? -0.6F : 0, 0.35F * strafe);
            }
            if (--cooldown <= 0 && sees && distance <= RANGE) {
                time = 0;
                startCast(nextElement());
            }
        }
    }
}
