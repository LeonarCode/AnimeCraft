package com.leonard.animecraft.client.jutsu;

import com.leonard.animecraft.entity.WindBladeBombEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Umiikot na shuriken habang lumilipad; bolang hangin kapag may tinamaan. */
public class RasenshurikenRenderer extends EntityRenderer<WindBladeBombEntity, RasenshurikenRenderer.State> {
    public RasenshurikenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(WindBladeBombEntity bomb, State state, float partialTick) {
        super.extractRenderState(bomb, state, partialTick);
        state.age = bomb.tickCount + partialTick;
        state.expanded = bomb.isExpanded();
        state.dome = bomb.domeAge(partialTick);
        Vec3 velocity = bomb.getDeltaMovement();
        state.yaw = (float) Math.toDegrees(Math.atan2(velocity.x, velocity.z));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        if (state.expanded) {
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                    JutsuShapes.dome(pose, buffer, state.dome, WindBladeBombEntity.DOME_RADIUS, WindBladeBombEntity.DOME_TICKS));
        } else if (state.age >= 1) { // nasa tapat pa ng mata ng naghagis sa unang tick
            poseStack.translate(0, 0.2F, 0);
            poseStack.rotate(Axis.YP.rotationDegrees(state.yaw));
            poseStack.rotate(Axis.XP.rotationDegrees(-14)); // nakaangat ang harap para kita ang mga talim
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
                JutsuShapes.rasengan(pose, buffer, Vec3.ZERO, 0.42F, state.age, 1);
                JutsuShapes.blades(pose, buffer, 0.36F, 1.7F, state.age, 1);
            });
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(WindBladeBombEntity bomb, float partialTick) {
        return super.getBoundingBoxForCulling(bomb, partialTick).inflate(bomb.isExpanded() ? WindBladeBombEntity.DOME_RADIUS : 2);
    }

    public static class State extends EntityRenderState {
        private float age;
        private float yaw;
        private float dome;
        private boolean expanded;
    }
}
