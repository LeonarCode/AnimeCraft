package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.jutsu.JutsuVfx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: sariling braso na may chakra sa palad ang makikita, hindi item. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class JutsuHandMixin {
    @Shadow
    private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector collector, int light, float height, float swing,
                                 HumanoidArm arm, PlayerRenderState player) {
        throw new AssertionError();
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$chakra(PlayerRenderState state, FirstPersonHandsAndItemsRenderState hands, float partialTick,
                                   float pitch, InteractionHand hand, float swing, ItemStack stack, float height,
                                   PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || state.avatarRenderState == null || hands.isScoping) {
            return;
        }
        JutsuVfx.Hand chakra = JutsuVfx.hand(player, hand, partialTick);
        if (chakra == null) {
            return;
        }
        ci.cancel();
        if (state.avatarRenderState.isInvisible) {
            return;
        }
        HumanoidArm main = state.avatarRenderState.mainArm;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1 : -1;
        JutsuVfx.View view = JutsuVfx.view(player, hand, partialTick);

        poseStack.pushPose();
        poseStack.translate(side * view.x(), view.y(), view.z());
        poseStack.pushPose();
        renderPlayerArm(poseStack, collector, light, height, swing, arm, state);
        poseStack.popPose();
        poseStack.translate(side * 0.44F, -0.2F - height * 0.6F, -0.95F);
        poseStack.scale(0.55F, 0.55F, 0.55F);
        JutsuVfx.submitHand(collector, poseStack, chakra);
        poseStack.popPose();

        if (view.swirl() && player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND).isEmpty()) {
            poseStack.pushPose();
            float angle = chakra.time() * 1.3F;
            poseStack.translate(side * (0.3F + Mth.sin(angle) * 0.07F), 0.24F + Mth.cos(angle) * 0.05F, -0.15F);
            renderPlayerArm(poseStack, collector, light, 0, 0, arm.getOpposite(), state);
            poseStack.popPose();
        }
    }
}
