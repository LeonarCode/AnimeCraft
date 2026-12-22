package com.leonard.animecraft.mixin;

import com.leonard.animecraft.gear.GearHands;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Q habang suot ang gear: ang nakatagong totoong item ang matatapon, kaya hinaharang. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerDropMixin {
    @Inject(method = "drop(Z)V", at = @At("HEAD"), cancellable = true)
    private void animecraft$keepHiddenItem(boolean all, CallbackInfo ci) {
        if (GearHands.bladesDrawn((ServerPlayer) (Object) this)) {
            ci.cancel();
        }
    }
}
