package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.titan.TitanInput;
import com.leonard.animecraft.titan.TitanCommandPayload;
import com.leonard.animecraft.titan.TitanShift;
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

/** Habang titan: suntok ang left-click at hampas ang right-click, sa halip na pagmimina o paggamit ng item. */
@Mixin(Minecraft.class)
public abstract class TitanAttackMixin {
    @Unique
    private static final int ANIMECRAFT$REPEAT = 4;

    @Shadow
    public LocalPlayer player;
    @Shadow
    public MultiPlayerGameMode gameMode;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void animecraft$punch(CallbackInfoReturnable<Boolean> cir) {
        if (TitanInput.command(player, TitanCommandPayload.PUNCH)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void animecraft$keepPunching(boolean down, CallbackInfo ci) {
        if (down && player != null && gameMode != null && TitanShift.isShifted(player)) {
            gameMode.stopDestroyBlock();
            if (player.tickCount % ANIMECRAFT$REPEAT == 0) {
                TitanInput.command(player, TitanCommandPayload.PUNCH);
            }
            ci.cancel();
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$smash(CallbackInfo ci) {
        if (TitanInput.command(player, TitanCommandPayload.SMASH)) {
            ci.cancel();
        }
    }
}
