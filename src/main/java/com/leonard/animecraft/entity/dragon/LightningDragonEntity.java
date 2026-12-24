package com.leonard.animecraft.entity.dragon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Payat, apat ang pakpak, at parang kidlat ang buntot. Sumusugod nang paliko-liko at nagpapatama ng kidlat. */
public class LightningDragonEntity extends FlyingDragonEntity {
    private static final int DASH_TICKS = 6;
    private static final int DASH_EVERY = 14;
    private static final int DASHES = 3;
    private static final double DASH_SPEED = 2.4;
    private final Set<Integer> struck = new HashSet<>();
    private Vec3 dash = Vec3.ZERO;

    public LightningDragonEntity(EntityType<? extends LightningDragonEntity> type, Level level) {
        super(type, level, DragonElement.LIGHTNING, 0.8, 13, 7);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(150, 4);
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt bolt) {
        heal(20); // kumakain ng kidlat
    }

    @Override
    protected List<Attack> attacks() {
        return List.of(Attack.RUSH, Attack.SUMMON);
    }

    @Override
    protected Vec3 seat() {
        return new Vec3(0.4, 2.4, 0);
    }

    @Override
    protected Vec3 mouthOffset() {
        return new Vec3(4.0, 2.6, 0);
    }

    @Override
    protected void perform(ServerLevel level, Attack attack, LivingEntity target, int time) {
        burst(level, ParticleTypes.ELECTRIC_SPARK, position().add(0, 1.5, 0), 4, 1.3, 0.1);
        if (attack == Attack.SUMMON) {
            if (time >= WINDUP && (time - WINDUP) % 9 == 0) {
                Vec3 spot = target.position().add(target.getDeltaMovement().multiply(5, 0, 5));
                Vec3 ground = ground(spot);
                DragonHazardEntity.spawn(level, this, DragonHazardEntity.Kind.STRIKE, ground == null ? spot : ground, null);
            }
            if (time > WINDUP + 40) {
                finish(50);
            }
            return;
        }
        int step = time - WINDUP;
        if (step < 0) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            turnTo(target.position().subtract(position()), 20);
            return;
        }
        int phase = step % DASH_EVERY;
        if (step >= DASH_EVERY * DASHES) {
            finish(45);
            return;
        }
        if (phase == 0) {
            struck.clear();
            dash = target.getBoundingBox().getCenter().subtract(position().add(0, 1, 0)).normalize().scale(DASH_SPEED);
            playSound(SoundEvents.TRIDENT_RIPTIDE_3.value(), 2, 1.4F);
            playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 1, 1.8F);
        }
        if (phase >= DASH_TICKS) { // lilingon at aangat para sa susunod na sugod
            setDeltaMovement(getDeltaMovement().scale(0.45).add(0, 0.12, 0));
            turnTo(target.position().subtract(position()), 40);
            return;
        }
        setDeltaMovement(dash);
        turnTo(dash, 60);
        AABB swept = getBoundingBox().expandTowards(dash).inflate(0.4);
        for (LivingEntity victim : preyIn(swept)) {
            if (struck.add(victim.getId()) && strike(level, victim, 9)) {
                fling(victim, dash.scale(0.25).add(0, 0.45, 0));
                burst(level, ParticleTypes.ELECTRIC_SPARK, victim.getBoundingBox().getCenter(), 40, 0.5, 0.6);
                playSound(SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5F, 1.2F);
            }
        }
    }
}
