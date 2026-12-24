package com.leonard.animecraft.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Pagsiklab ng Amaterasu sa mismong tinitigan. Itsura at tunog lang; nasa ShadowflameEffects ang sunog. */
public class ShadowflameBurstEntity extends TechniqueEntity {
    public static final int LIFE_TICKS = 26;

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(ShadowflameBurstEntity.class, EntityDataSerializers.FLOAT);

    public ShadowflameBurstEntity(EntityType<? extends ShadowflameBurstEntity> type, Level level) {
        super(type, level);
    }

    public ShadowflameBurstEntity(ServerPlayer caster, Vec3 at, float size) {
        this(ModEntityTypes.SHADOWFLAME_BURST, caster.level());
        setCaster(caster);
        entityData.set(SIZE, size);
        setPos(at);
        sound(SoundEvents.WARDEN_HEARTBEAT, 2, 0.6F);
        sound(SoundEvents.FIRECHARGE_USE, 1.5F, 0.5F);
        sound(SoundEvents.WITHER_SHOOT, 0.7F, 0.5F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE, 1F);
    }

    /** Lapad ng sumiklab. */
    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && time >= LIFE_TICKS) {
            discard();
        }
    }
}
