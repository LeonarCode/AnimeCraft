package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.gear.GearVisuals;
import com.leonard.animecraft.client.sword.SwordPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Pose sa lipad: nakahawi palikod ang mga braso (kaya nakasunod ang mga talim) at binti. Sakop din nito ang armor model. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Shadow @Final public ModelPart head;
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void animecraft$flightPose(HumanoidRenderState state, CallbackInfo ci) {
        SwordPose sword = state.getDataOrDefault(SwordPose.KEY, SwordPose.NONE);
        if (sword.amount() > 0.0F) {
            animecraft$pose(rightArm, sword.amount(), sword.rightX(), sword.rightZ());
            animecraft$pose(leftArm, sword.amount(), sword.leftX(), sword.leftZ());
        }
        float lean = state.getDataOrDefault(GearVisuals.LEAN, 0.0F);
        if (lean <= 0.01F) {
            return;
        }
        boolean slashing = state.swingAnimation > 0.0F;
        float sway = Mth.sin(state.ageInTicks * 0.35F) * 0.05F;
        // Habang humihiwa: nakabuka ang dalawang espada para maging bilog ang hiwa sa pag-ikot.
        animecraft$pose(rightArm, lean, slashing ? 0.0F : 1.3F + sway, slashing ? 1.45F : 0.45F);
        animecraft$pose(leftArm, lean, slashing ? 0.0F : 1.3F - sway, slashing ? -1.45F : -0.45F);
        animecraft$pose(rightLeg, lean, 0.25F + sway, 0.06F);
        animecraft$pose(leftLeg, lean, 0.7F - sway, -0.06F);
        head.xRot -= 0.9F * lean; // nakatingin pa rin sa pupuntahan
    }

    private static void animecraft$pose(ModelPart part, float amount, float xRot, float zRot) {
        part.xRot = Mth.lerp(amount, part.xRot, xRot);
        part.yRot = Mth.lerp(amount, part.yRot, 0.0F);
        part.zRot = Mth.lerp(amount, part.zRot, zRot);
    }
}
