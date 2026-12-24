package com.leonard.animecraft.client.eye;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.ShadowflameBurstEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ShadowflameBurstRenderer extends EntityRenderer<ShadowflameBurstEntity, ShadowflameBurstRenderer.State> {
    public ShadowflameBurstRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ShadowflameBurstEntity burst, State state, float partialTick) {
        super.extractRenderState(burst, state, partialTick);
        state.time = burst.time(partialTick);
        state.size = burst.size();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        float grow = JutsuShapes.ease(state.time / 4);
        float fade = 1 - JutsuShapes.ease((state.time - 12) / (ShadowflameBurstEntity.LIFE_TICKS - 12));
        if (fade > 0.03F) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(EyeShapes.FLAME), (pose, buffer) ->
                    EyeShapes.pillarFlames(pose, buffer, state.size, state.time, grow, fade));
        }
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                EyeShapes.burst(pose, buffer, camera, state.size, state.time, fade));
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(ShadowflameBurstEntity burst, float partialTick) {
        return super.getBoundingBoxForCulling(burst, partialTick).inflate(4 + burst.size() * 3);
    }

    public static class State extends EntityRenderState {
        private float time;
        private float size = 1;
    }
}
