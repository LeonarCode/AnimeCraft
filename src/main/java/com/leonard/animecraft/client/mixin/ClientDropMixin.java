package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.gear.GearHands;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Huwag munang ipakitang natapon ang nakatagong item; haharangin din ito ng server. */
@Mixin(MultiPlayerGameMode.class)
public abstract class ClientDropMixin {
    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$keepHiddenItem(LocalPlayer player, boolean all, CallbackInfo ci) {
        if (GearHands.bladesDrawn(player)) {
            ci.cancel();
        }
    }
}
