package com.leonard.animecraft.client.eye;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.KamuiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KamuiRenderer extends EntityRenderer<KamuiEntity, KamuiRenderer.State> {
    public KamuiRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(KamuiEntity kamui, State state, float partialTick) {
        super.extractRenderState(kamui, state, partialTick);
        state.time = kamui.time(partialTick);
        state.size = kamui.size();
        state.swallowed = kamui.swallowed(partialTick);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        Vec3 facing = camera.normalize();
        float open = JutsuShapes.ease(state.time / KamuiEntity.OPEN_TICKS);
        float shut = JutsuShapes.ease((state.time - KamuiEntity.GONE_TICKS + 5) / 6);
        float radius = (0.6F + state.size * 0.95F) * open * (1 - shut) * (1 + 0.05F * Mth.sin(state.time * 0.9F));
        // Nasa likod ng target habang buo pa ito, saka lumilipat sa mismong gitna habang nahihigop.
        Vec3 center = facing.scale(-state.size * 0.45 * (1 - state.swallowed));
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            EyeShapes.vortex(pose, buffer, center, facing, radius, state.time, open);
            float closing = (state.time - KamuiEntity.GONE_TICKS) / (KamuiEntity.CLOSE_TICKS - KamuiEntity.GONE_TICKS);
            if (closing >= 0 && closing < 1) {
                EyeShapes.collapse(pose, buffer, camera, state.size, closing);
            }
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(KamuiEntity kamui, float partialTick) {
        return super.getBoundingBoxForCulling(kamui, partialTick).inflate(kamui.size() * 1.5 + 1);
    }

    public static class State extends EntityRenderState {
        private float time;
        private float size;
        private float swallowed;
    }
}
