package com.leonard.animecraft.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Teknik ng mata na nagaganap sa isang lugar: alam ng server at client ang caster at ang oras nito. */
public abstract class TechniqueEntity extends Entity {
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(TechniqueEntity.class, EntityDataSerializers.INT);

    protected int time;

    protected TechniqueEntity(EntityType<? extends TechniqueEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    protected void setCaster(LivingEntity caster) {
        entityData.set(CASTER, caster.getId());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CASTER, -1);
    }

    public Entity caster() {
        return level().getEntity(entityData.get(CASTER));
    }

    public float time(float partialTick) {
        return time + partialTick;
    }

    @Override
    public void tick() {
        baseTick();
        time++;
    }

    protected void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Laki ng entity ang batayan ng vanilla, hindi ng effect. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
    }
}
