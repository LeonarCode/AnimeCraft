package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.entity.DivineRepulsionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DivineRepulsionRenderer extends EntityRenderer<DivineRepulsionEntity, DivineRepulsionRenderer.State> {
    public DivineRepulsionRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DivineRepulsionEntity wave, State state, float partialTick) {
        super.extractRenderState(wave, state, partialTick);
        state.gather = wave.gather(partialTick);
        state.push = wave.pushTime(partialTick);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (state.push < 0) {
                RepulsionShapes.gather(pose, buffer, camera, state.gather, state.ageInTicks);
            } else {
                RepulsionShapes.push(pose, buffer, camera, state.push);
            }
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(DivineRepulsionEntity wave, float partialTick) {
        return super.getBoundingBoxForCulling(wave, partialTick).inflate(DivineRepulsionEntity.RADIUS * 2);
    }

    public static class State extends EntityRenderState {
        private float gather;
        private float push;
    }
}
