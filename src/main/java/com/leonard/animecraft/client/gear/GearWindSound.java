package com.leonard.animecraft.client.gear;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Hugong ng hangin na lumalakas kasabay ng bilis, at tumitigil paglapag. */
final class GearWindSound extends AbstractTickableSoundInstance {
    private final LocalPlayer player;

    GearWindSound(LocalPlayer player) {
        super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.05F;
        this.pitch = 1.2F;
    }

    @Override
    public void tick() {
        float speed = GearVisuals.speedFactor(1.0F);
        if (player.isRemoved() || (!GearFlight.isFlying() && speed < 0.03F)) {
            stop();
            return;
        }
        x = player.getX();
        y = player.getY();
        z = player.getZ();
        volume = 0.02F + speed * 0.6F;
        pitch = 1.0F + speed * 0.5F;
    }
}
