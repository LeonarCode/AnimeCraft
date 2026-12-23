package com.leonard.animecraft.client.empress;

import com.leonard.animecraft.entity.BlackRodEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;

/** Matulis na itim na tungkod na may bakas ng lilang usok habang lumilipad. */
public class BlackRodRenderer extends EntityRenderer<BlackRodEntity, BlackRodRenderer.State> {
    public BlackRodRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlackRodEntity rod, State state, float partialTick) {
        super.extractRenderState(rod, state, partialTick);
        // Sa mga projectile, yaw = atan2(x, z) at pitch = atan2(y, layo).
        double yaw = Math.toRadians(rod.getYRot());
        double pitch = Math.toRadians(rod.getXRot());
        state.direction = new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        state.trail = rod.isStuck() ? 0 : Math.min(2.8F, (rod.tickCount + partialTick) * 0.7F); // hindi lalampas sa pinanggalingan
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            Vec3 direction = state.direction;
            Vec3 tip = direction.scale(0.45);
            Vec3 neck = direction.scale(-0.1);
            Vec3 tail = direction.scale(-1.5);
            int black = argb(0x0D0A12, 1);
            int edge = argb(0x3A3148, 1);
            beam(pose, buffer, neck, tip, 0.11F, 0, black, edge);
            beam(pose, buffer, tail, neck, 0.075F, 0.11F, black, black);
            Vec3 shine = new Vec3(0, 0.075, 0);
            beam(pose, buffer, tail.add(shine), neck.add(shine), 0.018F, 0.022F, edge, edge);
            if (state.trail > 0) {
                beam(pose, buffer, tail, tail.subtract(direction.scale(state.trail)), 0.12F, 0, argb(0x6B32A8, 0.6F), argb(0x6B32A8, 0));
            }
        });
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(BlackRodEntity rod, float partialTick) {
        return super.getBoundingBoxForCulling(rod, partialTick).inflate(3);
    }

    public static class State extends EntityRenderState {
        private Vec3 direction = Vec3.ZERO;
        private float trail;
    }
}
