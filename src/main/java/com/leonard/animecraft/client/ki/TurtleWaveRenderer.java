package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.TurtleWaveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bola sa tagiliran habang nag-iipon, sinag habang bumubuga. */
public class TurtleWaveRenderer extends EntityRenderer<TurtleWaveEntity, TurtleWaveRenderer.State> {
    public TurtleWaveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TurtleWaveEntity wave, State state, float partialTick) {
        super.extractRenderState(wave, state, partialTick);
        Player owner = wave.owner();
        state.visible = owner != null;
        if (owner == null) {
            return;
        }
        Minecraft client = Minecraft.getInstance();
        state.ownView = owner == client.player && client.options.getCameraType().isFirstPerson();
        state.phase = wave.phase();
        state.phaseTime = wave.phaseTime(partialTick);
        state.time = wave.tickCount + partialTick;
        state.power = wave.power();
        state.length = wave.length(partialTick);
        Vec3 origin = new Vec3(state.x, state.y, state.z);
        if (state.phase == TurtleWaveEntity.Phase.CHARGE) {
            Vec3 forward = Vec3.directionFromRotation(0, owner.getPreciseBodyRotation(partialTick));
            Vec3 side = new Vec3(-forward.z, 0, forward.x).scale(owner.getMainArm() == HumanoidArm.RIGHT ? 0.55 : -0.55);
            state.start = owner.getPosition(partialTick).add(0, 0.95, 0).add(side).add(forward.scale(-0.05)).subtract(origin);
        } else {
            state.direction = wave.direction(partialTick);
            state.start = TurtleWaveEntity.muzzle(owner.getEyePosition(partialTick), state.direction).subtract(origin);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        // Sa sariling mata, ang KiHandMixin ang gumuguhit ng bola sa pagitan ng mga palad.
        if (!state.visible || state.phase == TurtleWaveEntity.Phase.CHARGE && state.ownView) {
            return;
        }
        Vec3 camera = cameraState.pos.subtract(state.x, state.y, state.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            if (state.phase == TurtleWaveEntity.Phase.CHARGE) {
                float grow = Math.min(1, state.phaseTime / TurtleWaveEntity.FULL_CHARGE);
                KiShapes.rays(pose, buffer, state.start, 0.6F + 1.6F * grow, state.time, grow);
                KiShapes.ball(pose, buffer, state.start, camera, 0.08F + 0.24F * grow, state.time, 1);
                return;
            }
            boolean fading = state.phase == TurtleWaveEntity.Phase.FADE;
            float width = fading ? 1 - JutsuShapes.ease(state.phaseTime / 7) : 1;
            if (width > 0.02F) {
                KiShapes.wave(pose, buffer, state.start, state.direction, camera, state.length,
                        TurtleWaveEntity.RADIUS * state.power, width, state.time);
                if (!state.ownView) { // matatakpan ang mata ng caster
                    KiShapes.ball(pose, buffer, state.start, camera, 0.45F * width, state.time, width);
                }
            }
            if (fading) {
                KiShapes.waveBlast(pose, buffer, state.start.add(state.direction.scale(state.length)), camera, state.power, state.phaseTime);
            }
        });
        super.submit(state, poseStack, collector, cameraState);
    }

    @Override
    protected AABB getBoundingBoxForCulling(TurtleWaveEntity wave, float partialTick) {
        return super.getBoundingBoxForCulling(wave, partialTick).inflate(wave.length(partialTick) + 8);
    }

    public static class State extends EntityRenderState {
        private boolean visible;
        private boolean ownView;
        private TurtleWaveEntity.Phase phase = TurtleWaveEntity.Phase.CHARGE;
        private float phaseTime;
        private float time;
        private float power;
        private float length;
        private Vec3 start = Vec3.ZERO;
        private Vec3 direction = Vec3.ZERO;
    }
}
