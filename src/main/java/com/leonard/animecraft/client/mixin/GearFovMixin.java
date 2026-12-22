package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.gear.GearVisuals;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lumalawak ang tanaw habang bumibilis. */
@Mixin(AbstractClientPlayer.class)
public abstract class GearFovMixin {
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void animecraft$speedFov(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
        if ((Object) this instanceof LocalPlayer) {
            cir.setReturnValue(cir.getReturnValueF() * (1.0F + 0.28F * GearVisuals.speedFactor(1.0F) * effectScale));
        }
    }
}
