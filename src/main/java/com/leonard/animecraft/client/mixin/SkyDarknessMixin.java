package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.SpiritBombDarkness;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Kumukupas ang araw at buwan kasabay ng dilim; kung hindi, maliwanag na araw sa itim na langit. */
@Mixin(SkyRenderer.class)
public abstract class SkyDarknessMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void animecraft$fadeSun(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        state.rainBrightness *= 1.0F - SpiritBombDarkness.level(partialTick);
    }
}
