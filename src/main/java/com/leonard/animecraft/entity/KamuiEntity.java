package com.leonard.animecraft.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Kamui: pumipilipit ang espasyo sa gitna ng target, hinihigop siya nang paikot, saka sumasara. */
public class KamuiEntity extends TechniqueEntity {
    public static final int OPEN_TICKS = 8;
    public static final int GONE_TICKS = 34;
    public static final int CLOSE_TICKS = 40;

    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(KamuiEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(KamuiEntity.class, EntityDataSerializers.FLOAT);

    private LivingEntity target;
    private Vec3 anchor = Vec3.ZERO;

    public KamuiEntity(EntityType<? extends KamuiEntity> type, Level level) {
        super(type, level);
    }

    public KamuiEntity(ServerPlayer caster, LivingEntity target) {
        this(ModEntityTypes.KAMUI, caster.level());
        setCaster(caster);
        this.target = target;
        target.stopRiding();
        anchor = target.position();
        entityData.set(TARGET, target.getId());
        entityData.set(SIZE, Math.max(target.getBbWidth(), target.getBbHeight()));
        setPos(target.getBoundingBox().getCenter());
        sound(SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.5F, 0.5F);
        sound(SoundEvents.CONDUIT_ACTIVATE, 1.5F, 0.6F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(TARGET, -1);
        builder.define(SIZE, 1F);
    }

    public int targetId() {
        return entityData.get(TARGET);
    }

    /** Pinakamahabang sukat ng target. */
    public float size() {
        return entityData.get(SIZE);
    }

    /** 0 = buo pa ang target, 1 = tuluyan nang nahigop. */
    public float swallowed(float partialTick) {
        float t = Mth.clamp((time(partialTick) - OPEN_TICKS) / (GONE_TICKS - OPEN_TICKS), 0, 1);
        return t * t;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        if (time <= GONE_TICKS) {
            if (target == null || !target.isAlive() || target.level() != level()) {
                discard();
                return;
            }
            hold();
            if (time % 6 == 0) {
                sound(SoundEvents.PORTAL_TRAVEL, 0.12F, 1.2F + time * 0.02F);
            }
        }
        if (time == GONE_TICKS) {
            target.ejectPassengers();
            target.discard(); // nasa ibang dimensyon na: walang drops, walang death message
            sound(SoundEvents.ENDERMAN_TELEPORT, 1.5F, 0.5F);
            sound(SoundEvents.CONDUIT_DEACTIVATE, 1.5F, 0.8F);
        } else if (time >= CLOSE_TICKS) {
            discard();
        }
    }

    /** Walang binabago sa mob na maiiwan sa save, kaya ligtas kahit mag-exit sa gitna ng teknik. */
    private void hold() {
        target.setPos(anchor);
        target.setDeltaMovement(Vec3.ZERO);
        target.resetFallDistance();
        if (target instanceof Mob mob) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
        if (target instanceof Creeper creeper) {
            creeper.setSwellDir(-1);
        }
    }
}
