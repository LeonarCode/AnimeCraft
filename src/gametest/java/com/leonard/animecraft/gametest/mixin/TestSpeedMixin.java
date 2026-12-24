package com.leonard.animecraft.gametest.mixin;

import com.leonard.animecraft.gametest.ClientSequenceTest;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hindi pinapabilis ng "/tick rate" ang client; dito iyon ginagawa. Pareho pa rin ang bilang ng ticks ng bawat test. */
@Mixin(Minecraft.class)
public abstract class TestSpeedMixin {
    @Inject(method = "getTickTargetMillis", at = @At("RETURN"), cancellable = true)
    private void animecraft$fast(float millis, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(1000.0F / ClientSequenceTest.TICK_RATE);
    }
}
