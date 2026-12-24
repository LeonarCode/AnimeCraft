package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.titan.ShiftedTitan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Titan ang iguguhit sa halip na katawan, armor at hawak ng player. Nananatili ang pangalan sa itaas. */
@Mixin(LivingEntityRenderer.class)
public abstract class ShiftedTitanMixin extends EntityRenderer<LivingEntity, LivingEntityRenderState> {
    protected ShiftedTitanMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"), cancellable = true)
    private void animecraft$titan(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                  CameraRenderState camera, CallbackInfo ci) {
        ShiftedTitan titan = state instanceof AvatarRenderState ? state.getData(ShiftedTitan.KEY) : null;
        if (titan != null) {
            if (!state.isInvisible) {
                ShiftedTitan.submit(titan, (AvatarRenderState) state, poseStack, collector);
            }
            submitNameDisplay(state, poseStack, collector, camera);
            ci.cancel();
        }
    }
}
