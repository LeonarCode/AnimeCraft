package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.eye.EyeVfx;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pinipilipit ng Kamui ang mismong katawan, at itim na apoy ang bumabalot dito sa halip na kahel. */
@Mixin(LivingEntityRenderer.class)
public abstract class EyeVictimMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void animecraft$victim(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
        EyeVfx.Victim victim = EyeVfx.victim(entity, partialTick);
        state.setData(EyeVfx.Victim.KEY, victim);
        if (victim != null) {
            state.displayFireAnimation &= !victim.burning();
            state.shadowRadius *= 1 - victim.swallowed();
        }
    }

    @WrapMethod(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
    private void animecraft$twist(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  CameraRenderState camera, Operation<Void> original) {
        EyeVfx.Victim victim = state.getData(EyeVfx.Victim.KEY);
        if (victim == null) {
            original.call(state, poseStack, collector, camera);
            return;
        }
        poseStack.pushPose();
        if (victim.spin() != 0) {
            EyeVfx.twist(victim, state, poseStack, camera);
        }
        original.call(state, poseStack, collector, camera);
        if (victim.burning()) {
            EyeVfx.burn(state, poseStack, collector);
        }
        poseStack.popPose();
    }
}
