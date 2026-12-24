package com.leonard.animecraft.entity.dragon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Mahabang dragon na gaya ni Shenron: walang pakpak, lumalangoy sa langit. May bugang hangin at ipo-ipo. */
public class WindDragonEntity extends FlyingDragonEntity {
    public WindDragonEntity(EntityType<? extends WindDragonEntity> type, Level level) {
        super(type, level, DragonElement.WIND, 0.6, 14, 8);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(180, 6);
    }

    @Override
    protected double hoverHeight() {
        return 1.2;
    }

    @Override
    protected List<Attack> attacks() {
        return List.of(Attack.BREATH, Attack.SUMMON);
    }

    @Override
    protected Vec3 seat() {
        return new Vec3(0.3, 1.8, 0);
    }

    @Override
    protected Vec3 mouthOffset() {
        return new Vec3(3.4, 1.3, 0);
    }

    @Override
    protected void perform(ServerLevel level, Attack attack, LivingEntity target, int time) {
        if (attack == Attack.BREATH) {
            Vec3 push = breathLine();
            breathe(level, target, 3, victim -> fling(victim,
                    victim.getDeltaMovement().scale(0.6).add(push.x * 0.4, 0.09, push.z * 0.4)));
            if (time >= WINDUP) {
                spray(level, ParticleTypes.CLOUD, 5);
                if (time % 8 == 0) {
                    playSound(SoundEvents.BREEZE_SHOOT, 1.6F, 0.7F);
                }
            }
            if (time > 55) {
                finish(40);
            }
            return;
        }
        if (time == 1) {
            playSound(SoundEvents.BREEZE_CHARGE, 2, 0.6F);
        }
        if (time == WINDUP + 6) {
            Vec3 ground = ground(target.position());
            DragonHazardEntity.spawn(level, this, DragonHazardEntity.Kind.TORNADO,
                    ground == null ? target.position() : ground.lerp(position().multiply(1, 0, 1).add(0, ground.y, 0), 0.2), target);
            playSound(SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 2, 0.5F);
        }
        if (time > WINDUP + 25) {
            finish(70);
        }
    }
}
