package com.leonard.animecraft.client.guild;

import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.MagicSpellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class MagicSpellRenderer extends EntityRenderer<MagicSpellEntity, MagicSpellRenderer.State> {
    public MagicSpellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MagicSpellEntity spell, State state, float partialTick) {
        super.extractRenderState(spell, state, partialTick);
        state.element = spell.element();
        state.impact = spell.isImpact();
        state.time = spell.time(partialTick);
        state.size = spell.size();
        Vec3 velocity = spell.getDeltaMovement();
        state.direction = velocity.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : velocity.normalize();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.scale(state.size, state.size, state.size);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (state.impact) {
                MagicShapes.impact(pose, buffer, state.element, state.time);
            } else if (state.element.strike) {
                MagicShapes.windup(pose, buffer, state.element, state.time);
            } else {
                MagicShapes.flying(pose, buffer, state.element, state.direction, state.time);
            }
        });
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(MagicSpellEntity spell, float partialTick) {
        return super.getBoundingBoxForCulling(spell, partialTick).inflate(3 * spell.size()).expandTowards(0, 5 * spell.size(), 0);
    }

    public static class State extends EntityRenderState {
        private MagicElement element = MagicElement.FIRE;
        private boolean impact;
        private float time;
        private float size = 1;
        private Vec3 direction = Vec3.ZERO;
    }
}
