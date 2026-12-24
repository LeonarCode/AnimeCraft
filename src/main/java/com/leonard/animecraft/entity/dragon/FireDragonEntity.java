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

/** Classic na wyvern: dalawang paa at malalapad na pakpak. Bumubuga ng apoy at sumisisid na may kuko. */
public class FireDragonEntity extends FlyingDragonEntity {
    private static final int BREATH_TICKS = 60;
    private static final int DIVE_TICKS = 50;

    public FireDragonEntity(EntityType<? extends FireDragonEntity> type, Level level) {
        super(type, level, DragonElement.FIRE, 0.62, 13, 7);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(200, 8);
    }

    @Override
    protected List<Attack> attacks() {
        return List.of(Attack.BREATH, Attack.RUSH);
    }

    @Override
    protected Vec3 seat() {
        return new Vec3(0.4, 2.7, 0);
    }

    @Override
    protected Vec3 mouthOffset() {
        return new Vec3(4.6, 3.1, 0);
    }

    @Override
    protected void perform(ServerLevel level, Attack attack, LivingEntity target, int time) {
        if (attack == Attack.BREATH) {
            breathe(level, target, 5, victim -> victim.igniteForSeconds(4));
            if (time == WINDUP) {
                playSound(SoundEvents.ENDER_DRAGON_SHOOT, 2, 0.7F);
            }
            if (time >= WINDUP) {
                spray(level, ParticleTypes.FLAME, 8);
                spray(level, SMOKE, 1);
                if (time % 6 == 0) {
                    playSound(SoundEvents.BLAZE_SHOOT, 1.3F, 0.6F);
                }
            }
            if (time > BREATH_TICKS) {
                finish(40);
            }
            return;
        }
        if (time < WINDUP) { // aangat muna bago sumisid
            fly(position().add(0, 4, 0), 0.4);
            turnTo(target.position().subtract(position()), 14);
            return;
        }
        Vec3 path = target.position().subtract(position());
        setDeltaMovement(getDeltaMovement().lerp(path.normalize().scale(1.15), 0.25));
        turnTo(getDeltaMovement(), 14);
        burst(level, ParticleTypes.FLAME, position().add(0, 1.5, 0), 6, 1, 0.03);
        for (LivingEntity victim : preyIn(getBoundingBox().inflate(0.6))) {
            if (strike(level, victim, 11)) {
                victim.igniteForSeconds(3);
                fling(victim, getDeltaMovement().multiply(0.9, 0, 0.9).add(0, 0.55, 0));
                playSound(SoundEvents.PHANTOM_BITE, 2, 0.5F);
                burst(level, ParticleTypes.LAVA, victim.position(), 12, 0.6, 0);
                finish(50);
                return;
            }
        }
        if (time > DIVE_TICKS || path.length() < 1.5) {
            finish(40);
        }
    }
}
