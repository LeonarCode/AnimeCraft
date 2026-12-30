package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.SupernovaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ang bumabagsak na araw, ang pagliit nito, at ang kumakalat na apoy. */
public class SupernovaRenderer extends EntityRenderer<SupernovaEntity, SupernovaRenderer.State> {
    public SupernovaRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SupernovaEntity nova, State state, float partialTick) {
        super.extractRenderState(nova, state, partialTick);
        state.phase = nova.phase();
        state.phaseTime = nova.phaseTime(partialTick);
        state.time = nova.tickCount + partialTick;
        state.front = nova.front(partialTick);
        state.fade = nova.fade(partialTick);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            float radius = switch (state.phase) {
                case FALL -> SupernovaEntity.RADIUS;
                case SINK -> SupernovaEntity.RADIUS * (1 + 0.04F * (float) Math.sin(state.time * 3));
                case COLLAPSE -> SupernovaEntity.RADIUS * (1 - 0.93F * JutsuShapes.ease(state.phaseTime / (SupernovaEntity.COLLAPSE_TICKS - 2)));
                case BURST -> 0;
            };
            if (radius > 0) {
                SupernovaShapes.sun(pose, buffer, Vec3.ZERO, camera, radius, state.time);
            } else {
                SupernovaShapes.burst(pose, buffer, camera, state.front, state.fade, state.phaseTime);
            }
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(SupernovaEntity nova, float partialTick) {
        return super.getBoundingBoxForCulling(nova, partialTick).inflate(nova.phase() == SupernovaEntity.Phase.BURST ? 200 : 24);
    }

    public static class State extends EntityRenderState {
        private SupernovaEntity.Phase phase = SupernovaEntity.Phase.FALL;
        private float phaseTime;
        private float time;
        private float front;
        private float fade;
    }
}
