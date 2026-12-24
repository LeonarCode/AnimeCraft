package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.titan.ShiftedTitan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: mga braso ng titan sa halip na kamay at item. */
@Mixin(value = FirstPersonHandsAndItemsRenderer.class, priority = 900) // mauuna sa ibang pose ng kamay
public abstract class TitanHandMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$titanArm(PlayerRenderState state, FirstPersonHandsAndItemsRenderState hands, float partialTick,
                                     float pitch, InteractionHand hand, float swing, ItemStack stack, float height,
                                     PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        ShiftedTitan titan = player == null ? null : ShiftedTitan.of(player, partialTick);
        if (titan == null || state.avatarRenderState == null) {
            return;
        }
        HumanoidArm main = state.avatarRenderState.mainArm;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
        ShiftedTitan.submitArm(titan, state.avatarRenderState, arm == HumanoidArm.RIGHT, poseStack, collector, light);
        ci.cancel();
    }
}
