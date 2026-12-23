package com.leonard.animecraft.client.jutsu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;

/** Third person: chakra sa dulo ng palad, sumusunod sa bawat pose ng braso. */
public final class JutsuHandLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    public JutsuHandLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        for (HumanoidArm arm : HumanoidArm.values()) {
            JutsuVfx.Hand hand = state.getDataOrDefault(arm == HumanoidArm.RIGHT ? JutsuVfx.RIGHT : JutsuVfx.LEFT, null);
            if (hand == null || state.isInvisible) {
                continue;
            }
            poseStack.pushPose();
            getParentModel().translateToHand(state, arm, poseStack);
            poseStack.translate(arm == HumanoidArm.RIGHT ? -0.06F : 0.06F, 0.68F + 0.27F * hand.grow(), 0);
            JutsuVfx.submitHand(collector, poseStack, hand);
            poseStack.popPose();
        }
    }
}
