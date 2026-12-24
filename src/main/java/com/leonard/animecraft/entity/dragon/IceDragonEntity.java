package com.leonard.animecraft.entity.dragon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Apat na paa, pakpak na kristal at koronang yelo. Nagpapatigas ang hininga; nagpapaulan ng tulis. */
public class IceDragonEntity extends FlyingDragonEntity {
    /** Ilang tick na sunod-sunod sa loob ng buga bago tumigas. */
    private static final int FREEZE_AFTER = 20;
    private int chilled;

    public IceDragonEntity(EntityType<? extends IceDragonEntity> type, Level level) {
        super(type, level, DragonElement.ICE, 0.55, 11, 6);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(190, 10);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected List<Attack> attacks() {
        return List.of(Attack.BREATH, Attack.SUMMON);
    }

    @Override
    protected Vec3 seat() {
        return new Vec3(0.4, 2.7, 0);
    }

    @Override
    protected Vec3 mouthOffset() {
        return new Vec3(4.3, 3.3, 0);
    }

    @Override
    protected void perform(ServerLevel level, Attack attack, LivingEntity target, int time) {
        if (attack == Attack.BREATH) {
            if (time <= 1) {
                chilled = 0;
            }
            breathe(level, target, 4, victim -> chill(level, victim, victim == target));
            if (time >= WINDUP) {
                spray(level, ParticleTypes.SNOWFLAKE, 10);
                if (time % 8 == 0) {
                    playSound(SoundEvents.PLAYER_HURT_FREEZE, 1.5F, 0.6F);
                }
            }
            if (time > 60) {
                finish(45);
            }
            return;
        }
        if (time >= WINDUP && time % 4 == 0) {
            boolean direct = time % 8 == 0;
            Vec3 spot = target.position().add(target.getDeltaMovement().multiply(6, 0, 6));
            if (!direct) {
                spot = spot.add((random.nextDouble() - 0.5) * 7, 0, (random.nextDouble() - 0.5) * 7);
            }
            Vec3 ground = ground(spot);
            DragonHazardEntity.spawn(level, this, DragonHazardEntity.Kind.ICICLE, ground == null ? spot : ground, null);
        }
        if (time > WINDUP + 36) {
            finish(55);
        }
    }

    private void chill(ServerLevel level, LivingEntity victim, boolean main) {
        victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2), this);
        if (!victim.canFreeze()) { // hal. nakasuot ng leather
            return;
        }
        victim.setTicksFrozen(Math.min(victim.getTicksFrozen() + 6, victim.getTicksRequiredToFreeze() + 60));
        if (main && ++chilled == FREEZE_AFTER) {
            DragonHazardEntity.spawn(level, this, DragonHazardEntity.Kind.PRISON, victim.position(), victim);
        }
    }
}
