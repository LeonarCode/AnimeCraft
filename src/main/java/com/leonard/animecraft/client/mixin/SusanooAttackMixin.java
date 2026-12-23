package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.item.SusanooSlashPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Habang may Susanoo, hiwa ang left-click: walang suntok at walang pagmimina ng iisang block. */
@Mixin(Minecraft.class)
public abstract class SusanooAttackMixin {
    @Unique
    private static final int ANIMECRAFT$REPEAT_TICKS = 4;

    @Shadow
    public LocalPlayer player;
    @Shadow
    public MultiPlayerGameMode gameMode;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void animecraft$slash(CallbackInfoReturnable<Boolean> cir) {
        if (player != null && SusanooEntity.of(player) != null) {
            ClientPlayNetworking.send(SusanooSlashPayload.INSTANCE);
            cir.setReturnValue(false);
        }
    }

    /** Nakadiin: tuloy-tuloy ang hiwa. Server ang nagpapatupad ng cooldown. */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void animecraft$keepSlashing(boolean down, CallbackInfo ci) {
        if (down && player != null && gameMode != null && SusanooEntity.of(player) != null) {
            gameMode.stopDestroyBlock();
            if (player.tickCount % ANIMECRAFT$REPEAT_TICKS == 0) {
                ClientPlayNetworking.send(SusanooSlashPayload.INSTANCE);
            }
            ci.cancel();
        }
    }
}
