package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.gear.GearVisuals;
import com.leonard.animecraft.client.ki.KiVfx;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraRollMixin {
    @Shadow @Final private Quaternionf rotation;

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void animecraft$roll(float partialTick, CallbackInfo ci) {
        float roll = GearVisuals.rollDegrees(partialTick);
        if (roll != 0.0F && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            rotation.rotateZ((float) Math.toRadians(-roll));
        }
        float shake = (float) Math.toRadians(KiVfx.shake(partialTick));
        if (shake > 0.0001F) {
            double time = System.nanoTime() / 1.0E9;
            rotation.rotateX(shake * (float) Math.sin(time * 71)).rotateY(shake * (float) Math.sin(time * 59 + 1))
                    .rotateZ(shake * (float) Math.sin(time * 47 + 2));
        }
    }
}
