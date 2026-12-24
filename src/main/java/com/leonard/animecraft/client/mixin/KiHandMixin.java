package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.ki.KiVfx;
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
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person ng Turtle Wave, Spirit Bomb, Divine Repulsion at Gravity Tomb: dalawang sariling braso, hindi item. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class KiHandMixin {
    @Shadow
    private void renderPlayerArm(PoseStack poseStack, SubmitNodeCollector collector, int light, float height, float swing,
                                 HumanoidArm arm, PlayerRenderState player) {
        throw new AssertionError();
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$ki(PlayerRenderState state, FirstPersonHandsAndItemsRenderState hands, float partialTick,
                               float pitch, InteractionHand hand, float swing, ItemStack stack, float height,
                               PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || state.avatarRenderState == null || hands.isScoping) {
            return;
        }
        InteractionHand casting = KiVfx.castingHand(player, partialTick);
        if (casting != null && casting != hand) {
            ci.cancel(); // iginuhit na ng kabilang kamay ang dalawang braso
            return;
        }
        if (!KiVfx.isKi(stack)) {
            return;
        }
        ci.cancel();
        if (state.avatarRenderState.isInvisible) {
            return;
        }
        HumanoidArm main = state.avatarRenderState.mainArm;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? main : main.getOpposite();
        if (casting == null) {
            animecraft$arm(poseStack, collector, light, height, swing, arm, Vec3.ZERO, state);
            return;
        }
        KiVfx.View view = KiVfx.view(player, partialTick);
        animecraft$arm(poseStack, collector, light, 0, 0, arm, view.main(), state);
        animecraft$arm(poseStack, collector, light, 0, 0, arm.getOpposite(), view.other(), state);
        double side = arm == HumanoidArm.RIGHT ? 1 : -1;
        KiVfx.submitBall(collector, poseStack, new Vec3(side * 0.36, -0.2, -0.95), view.ball(), view.time());
    }

    @Unique
    private void animecraft$arm(PoseStack poseStack, SubmitNodeCollector collector, int light, float height, float swing,
                                HumanoidArm arm, Vec3 offset, PlayerRenderState state) {
        poseStack.pushPose();
        poseStack.translate((arm == HumanoidArm.RIGHT ? 1 : -1) * offset.x, offset.y, offset.z);
        renderPlayerArm(poseStack, collector, light, height, swing, arm, state);
        poseStack.popPose();
    }
}
