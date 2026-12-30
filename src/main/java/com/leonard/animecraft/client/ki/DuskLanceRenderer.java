package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.entity.DuskLanceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Mga talim at prism sa harap ng may-ari habang nag-iipon; nakapirming sinag pagkaputok. */
public class DuskLanceRenderer extends EntityRenderer<DuskLanceEntity, DuskLanceRenderer.State> {
    public DuskLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DuskLanceEntity lance, State state, float partialTick) {
        super.extractRenderState(lance, state, partialTick);
        Player owner = lance.owner();
        state.released = lance.released();
        state.visible = state.released || owner != null;
        if (!state.visible) {
            return;
        }
        state.phaseTime = lance.phaseTime(partialTick);
        state.power = lance.power();
        state.length = lance.length();
        state.direction = state.released ? lance.direction() : owner.getViewVector(partialTick);
        Vec3 start = state.released ? lance.start() : DuskLanceEntity.muzzle(owner.getEyePosition(partialTick), state.direction);
        state.start = start.subtract(state.x, state.y, state.z);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!state.visible) {
            return;
        }
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (state.released) {
                DuskLanceShapes.release(pose, buffer, state.start, state.direction, state.length, state.power, state.phaseTime);
            } else {
                DuskLanceShapes.charge(pose, buffer, state.start, state.direction, state.phaseTime);
            }
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(DuskLanceEntity lance, float partialTick) {
        return super.getBoundingBoxForCulling(lance, partialTick).inflate(lance.length() + 8);
    }

    public static class State extends EntityRenderState {
        private boolean visible;
        private boolean released;
        private float phaseTime;
        private float power;
        private float length;
        private Vec3 start = Vec3.ZERO;
        private Vec3 direction = Vec3.ZERO;
    }
}
