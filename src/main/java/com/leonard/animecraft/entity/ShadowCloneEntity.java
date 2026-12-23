package com.leonard.animecraft.entity;

import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.jutsu.Jutsu;
import com.leonard.animecraft.jutsu.JutsuItem;
import com.leonard.animecraft.jutsu.JutsuServer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Shadow Clone — kaugali ng alagang wolf: laging nakasunod sa may-ari (nagte-teleport kapag naiwan),
 * inaatake ang inaatake niya, at ipinagtatanggol siya. Nagiging usok kapag namatay o pagkatapos ng
 * {@link #LIFESPAN_TICKS}. Kapag may hawak na jutsu ang may-ari, ginagamit din ito ng clone paminsan-minsan.
 *
 * Synced ang may-ari sa TamableAnimal, kaya alam ng client kung kaninong skin ang ire-render.
 */
public class ShadowCloneEntity extends TamableAnimal {
    private static final int LIFESPAN_TICKS = 600; // 30 segundo
    private static final double LEAVE_FIGHT_DISTANCE = 24;
    private int lifetime;
    private int jutsuCooldown = 10 + random.nextInt(40);

    public ShadowCloneEntity(EntityType<? extends ShadowCloneEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public void setOwner(Player owner) {
        setTame(true, false);
        super.setOwner(owner);
    }

    public UUID getOwnerUUID() {
        return getOwnerReference() == null ? null : getOwnerReference().getUUID();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new JutsuGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.25, 4.0F, 2.0F));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    /** Lahat ng inaatake ng may-ari, maliban sa sarili niyang mga clone, Susanoo at alaga. */
    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !(owner instanceof Player player) || !GearServer.isOwn(player, target)
                && !(target instanceof Player other && !player.canHarmPlayer(other));
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (jutsuCooldown > 0) {
            jutsuCooldown--;
        }
        if (++lifetime >= LIFESPAN_TICKS) {
            vanish(level);
        } else if (getTarget() != null && getOwner() != null && distanceTo(getOwner()) > LEAVE_FIGHT_DISTANCE) {
            setTarget(null); // iiwan ang laban para sumunod
        }
    }

    /** Puting usok gaya ng kage bunshin, walang naiiwang katawan. */
    public void vanish(ServerLevel level) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 25, 0.3, 0.5, 0.3, 0.03);
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY(0.5), getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.6F);
        discard();
    }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level) {
            vanish(level);
        }
    }

    /** Random sa mga jutsu na hawak ng may-ari sa alinmang kamay; null kapag wala. */
    private Jutsu ownerJutsu() {
        List<Jutsu> held = new ArrayList<>();
        for (InteractionHand hand : InteractionHand.values()) {
            if (getOwner() != null && getOwner().getItemInHand(hand).getItem() instanceof JutsuItem item) {
                held.add(item.jutsu());
            }
        }
        return held.isEmpty() ? null : held.get(random.nextInt(held.size()));
    }

    /** Haharap sa kalaban habang nag-iipon; false kapag wala nang aatakehin. */
    public boolean aimJutsu() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            return false;
        }
        Vec3 look = target.getBoundingBox().getCenter().subtract(getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-look.x, look.z));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        setXRot((float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
        return true;
    }

    /** Random ang pagitan ng mga jutsu, kaya may halong suntok at hindi sabay-sabay ang mga clone. */
    private final class JutsuGoal extends Goal {
        private Jutsu jutsu;

        private JutsuGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (jutsuCooldown > 0 || target == null || !target.isAlive() || !(getOwner() instanceof ServerPlayer owner)
                    || owner.level() != level()) {
                return false;
            }
            jutsu = ownerJutsu();
            return jutsu != null && distanceTo(target) < (jutsu == Jutsu.RASENSHURIKEN ? 20 : 9)
                    && getSensing().hasLineOfSight(target);
        }

        @Override
        public void start() {
            getNavigation().stop();
            JutsuServer.cast(ShadowCloneEntity.this, (ServerPlayer) getOwner(), jutsu);
        }

        @Override
        public boolean canContinueToUse() {
            return JutsuServer.isCasting(ShadowCloneEntity.this);
        }

        @Override
        public void stop() {
            jutsuCooldown = jutsu.cooldown + random.nextInt(60);
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }
}
