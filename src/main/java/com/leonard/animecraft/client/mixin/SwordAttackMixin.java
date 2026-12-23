package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.sword.AnimeSwordItem;
import com.leonard.animecraft.sword.SwordSlashPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hawak ang espadang anime: bawat left-click ay hiwang may effect, may tinatamaan man o wala. */
@Mixin(Minecraft.class)
public abstract class SwordAttackMixin {
    @Shadow
    public LocalPlayer player;
    @Shadow
    public HitResult hitResult;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void animecraft$swordSlash(CallbackInfoReturnable<Boolean> cir) {
        if (player == null || player.isSpectator() || player.isHandsBusy() || SusanooEntity.of(player) != null) {
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof AnimeSwordItem)) {
            return;
        }
        ClientPlayNetworking.send(SwordSlashPayload.INSTANCE);
        // Block, bangka, painting atbp.: tuloy ang normal na click. Mob o hangin: ang hiwa na ang bahala.
        boolean normalClick = hitResult != null && (hitResult.getType() == HitResult.Type.BLOCK
                || hitResult instanceof EntityHitResult hit && !(hit.getEntity() instanceof LivingEntity));
        if (!normalClick) {
            player.swing(InteractionHand.MAIN_HAND, stack.getAttackAnimation(), true);
            cir.setReturnValue(false);
        }
    }
}
