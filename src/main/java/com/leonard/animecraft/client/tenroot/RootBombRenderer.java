package com.leonard.animecraft.client.tenroot;

import com.leonard.animecraft.entity.RootBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RootBombRenderer extends EntityRenderer<RootBombEntity, RootBombRenderer.State> {
    RootBombRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RootBombEntity bomb, State state, float partialTick) {
        super.extractRenderState(bomb, state, partialTick);
        state.burst = bomb.isBurst();
        state.time = bomb.time(partialTick);
        state.radius = bomb.radius();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (state.burst) {
                RootShapes.burst(pose, buffer, state.time, RootBombEntity.BURST_TICKS, state.radius);
            } else {
                RootShapes.blackBall(pose, buffer, new Vec3(0, 0.5, 0), 1.1F, state.ageInTicks);
            }
        });
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(RootBombEntity bomb, float partialTick) {
        return super.getBoundingBoxForCulling(bomb, partialTick).inflate(bomb.radius() * 1.5);
    }

    public static class State extends EntityRenderState {
        private boolean burst;
        private float time;
        private float radius;
    }
}
