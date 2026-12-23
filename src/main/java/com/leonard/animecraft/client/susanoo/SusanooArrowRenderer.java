package com.leonard.animecraft.client.susanoo;

import com.leonard.animecraft.entity.SusanooArrowEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Mahabang palasong enerhiya na nakaturo sa direksyon ng lipad, hindi umiikot paharap sa camera. */
public class SusanooArrowRenderer extends EntityRenderer<SusanooArrowEntity, SusanooArrowRenderer.State> {
    private static final double LENGTH = 4.2;

    public SusanooArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SusanooArrowEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        Vec3 velocity = entity.getDeltaMovement();
        if (velocity.lengthSqr() > 1.0E-4) {
            Vector3f direction = new Vector3f((float) velocity.x, (float) velocity.y, (float) velocity.z).normalize();
            state.rotation = new Quaternionf().rotationTo(new Vector3f(0, 0, 1), direction);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0, 0.25F, 0);
        poseStack.rotate(state.rotation);
        poseStack.scale(1.7F, 1.7F, 1.0F);
        collector.submitCustomGeometry(poseStack, RenderTypes.lightning(),
                (pose, buffer) -> EnergyShapes.arrow(pose, buffer, -LENGTH * 0.8, LENGTH, 1.0F));
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(SusanooArrowEntity entity, float partialTick) {
        return super.getBoundingBoxForCulling(entity, partialTick).inflate(LENGTH);
    }

    public static class State extends EntityRenderState {
        private Quaternionf rotation = new Quaternionf();
    }
}
