package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.gear.GearVisuals;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hilig ng buong katawan pasulong, at ikot sa sariling axis kapag humihiwa sa ere. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Unique
    private static final float ANIMECRAFT$HIP_HEIGHT = 0.85F; // dito rin lumalabas ang cables

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void animecraft$extractLean(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        state.setData(GearVisuals.LEAN, avatar instanceof Player player ? GearVisuals.lean(player, partialTick) : 0.0F);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL"))
    private void animecraft$lean(AvatarRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        float lean = state.getDataOrDefault(GearVisuals.LEAN, 0.0F);
        if (lean <= 0.01F) {
            return;
        }
        poseStack.translate(0.0F, ANIMECRAFT$HIP_HEIGHT, 0.0F);
        poseStack.rotate(Axis.XP.rotationDegrees(-62.0F * lean));
        if (state.swingAnimation > 0.0F) {
            poseStack.rotate(Axis.YP.rotationDegrees(360.0F * state.swingAnimation));
        }
        poseStack.translate(0.0F, -ANIMECRAFT$HIP_HEIGHT, 0.0F);
    }
}
