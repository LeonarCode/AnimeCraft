package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.entity.SpiritBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Dambuhalang bola habang bumabagsak at bumabaon, saka ang pagsabog ng liwanag. */
public class SpiritBombRenderer extends EntityRenderer<SpiritBombEntity, SpiritBombRenderer.State> {
    public SpiritBombRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SpiritBombEntity bomb, State state, float partialTick) {
        super.extractRenderState(bomb, state, partialTick);
        state.phase = bomb.phase();
        state.phaseTime = bomb.phaseTime(partialTick);
        state.time = bomb.tickCount + partialTick;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (state.phase == SpiritBombEntity.Phase.BURST) {
                KiShapes.burst(pose, buffer, camera, state.phaseTime);
                return;
            }
            boolean sinking = state.phase == SpiritBombEntity.Phase.SINK;
            float pulse = sinking ? 1 + 0.05F * (float) Math.sin(state.time * 3) : 1;
            KiShapes.rays(pose, buffer, Vec3.ZERO, SpiritBombEntity.RADIUS * (sinking ? 3 : 2), state.time, sinking ? 1 : 0.5F);
            KiShapes.ball(pose, buffer, Vec3.ZERO, camera, SpiritBombEntity.RADIUS * pulse, state.time, 1);
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(SpiritBombEntity bomb, float partialTick) {
        return super.getBoundingBoxForCulling(bomb, partialTick).inflate(bomb.phase() == SpiritBombEntity.Phase.BURST ? 90 : 12);
    }

    public static class State extends EntityRenderState {
        private SpiritBombEntity.Phase phase = SpiritBombEntity.Phase.FALL;
        private float phaseTime;
        private float time;
    }
}
