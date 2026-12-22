package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.gear.GearHands;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftUseMixin {
    @Shadow
    public LocalPlayer player;
    @Shadow
    public MultiPlayerGameMode gameMode;

    /** Sa ere, laging cable ang right-click kahit may pinto o mob sa harap. */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$fireInAir(CallbackInfo ci) {
        if (player != null && gameMode != null && GearHands.bladesDrawn(player) && !player.onGround()) {
            gameMode.useItem(player, InteractionHand.MAIN_HAND);
            ci.cancel();
        }
    }

    /** Ang ikalawang tawag ay ang auto-repeat habang nakadiin: isang cable lang dapat bawat pindot. */
    @WrapWithCondition(method = "handleKeybinds", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;startUseItem()V", ordinal = 1))
    private boolean animecraft$noAutoRepeat(Minecraft client) {
        return player == null || !GearHands.bladesDrawn(player);
    }
}
