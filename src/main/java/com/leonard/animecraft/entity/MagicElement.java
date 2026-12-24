package com.leonard.animecraft.entity;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;

/** Mga elementong salamangka ng Guild Mage at ng mga amulet. strike = lumilitaw mismo sa target sa halip na lumipad. */
public enum MagicElement {
    FIRE(0xFF6A1E, false, 5),
    ICE(0x9BE4FF, false, 5),
    WIND(0x9CF5C0, false, 5),
    WATER(0x2F8BFF, false, 5),
    EARTH(0xC58A4A, true, 7),
    LIGHTNING(0xFFE45A, true, 7);

    public final int color;
    public final boolean strike;
    public final float damage;

    MagicElement(int color, boolean strike, float damage) {
        this.color = color;
        this.strike = strike;
        this.damage = damage;
    }

    public ParticleOptions particle() {
        return switch (this) {
            case FIRE -> ParticleTypes.FLAME;
            case ICE -> ParticleTypes.SNOWFLAKE;
            case WIND -> ParticleTypes.CLOUD;
            case WATER -> ParticleTypes.SPLASH;
            case EARTH -> new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState());
            case LIGHTNING -> ParticleTypes.ELECTRIC_SPARK;
        };
    }

    SoundEvent launchSound() {
        return switch (this) {
            case FIRE -> SoundEvents.BLAZE_SHOOT;
            case ICE -> SoundEvents.PLAYER_HURT_FREEZE;
            case WIND -> SoundEvents.BREEZE_SHOOT;
            case WATER -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
            case EARTH -> SoundEvents.ROOTED_DIRT_BREAK;
            case LIGHTNING -> SoundEvents.BEACON_POWER_SELECT;
        };
    }

    SoundEvent hitSound() {
        return switch (this) {
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case ICE -> SoundEvents.GLASS_BREAK;
            case WIND -> SoundEvents.WIND_CHARGE_BURST.value();
            case WATER -> SoundEvents.PLAYER_SPLASH;
            case EARTH -> SoundEvents.MACE_SMASH_GROUND_HEAVY;
            case LIGHTNING -> SoundEvents.LIGHTNING_BOLT_IMPACT;
        };
    }
}
