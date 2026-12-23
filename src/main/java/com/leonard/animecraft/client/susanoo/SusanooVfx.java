package com.leonard.animecraft.client.susanoo;

import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.entity.SusanooEntity.Action;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Gasuklay ng hiwa sa harap ng may-ari, at ang bow na nakikita niya sa first person. */
public final class SusanooVfx {
    private static final float SWEEP_START = 1.5F;
    private static final float SWEEP_TICKS = 4.0F;
    private static final float FADE_TICKS = 5.0F;
    private static final float SWEEP_ANGLE = (float) Math.toRadians(78);
    private static final float ROLL = 14.0F;

    private SusanooVfx() {
    }

    public static void initialize() {
        LevelRenderEvents.COLLECT_SUBMITS.register(SusanooVfx::render);
    }

    /** 0 hanggang 1: gaano na kahila ang bow. Bumabagal habang sumasagad, at biglang bumabalik pagbitaw. */
    static float draw(float time) {
        if (time < SusanooEntity.DRAW_TICKS) {
            float t = Mth.clamp((time - 4) / (SusanooEntity.DRAW_TICKS - 7), 0.0F, 1.0F);
            return 1 - (1 - t) * (1 - t);
        }
        return Math.max(0.0F, 1 - (time - SusanooEntity.DRAW_TICKS) / 1.5F);
    }

    /** Lumilitaw ang bow sa simula at naglalaho pagkatapos ng tira. */
    static float bowAlpha(float time) {
        return Mth.clamp(time / 4, 0.0F, 1.0F) * Mth.clamp((SusanooEntity.BOW_TICKS - time) / 4, 0.0F, 1.0F);
    }

    private static void render(LevelRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) {
            return;
        }
        float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 camera = context.levelState().cameraRenderState.pos;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof SusanooEntity susanoo) || susanoo.getAction() == Action.NONE) {
                continue;
            }
            Player owner = susanoo.getOwnerPlayer();
            if (owner == null) {
                continue;
            }
            float time = susanoo.actionTime(partialTick);
            Vec3 eye = owner.getEyePosition(partialTick).subtract(camera);
            if (susanoo.getAction() != Action.BOW) {
                slash(context, susanoo, eye, time);
            } else if (owner == client.player && client.options.getCameraType().isFirstPerson()) {
                firstPersonBow(context, owner, eye, time, partialTick);
            }
        }
    }

    private static void slash(LevelRenderContext context, SusanooEntity susanoo, Vec3 eye, float time) {
        float sweep = (time - SWEEP_START) / SWEEP_TICKS;
        float fade = 1 - (time - SWEEP_START - SWEEP_TICKS) / FADE_TICKS;
        if (sweep <= 0 || fade <= 0) {
            return;
        }
        float eased = 1 - (1 - Math.min(1, sweep)) * (1 - Math.min(1, sweep));
        // SLASH_LEFT: mula kanan pakaliwa. Kaliwa ng tumitingin ang +X.
        float direction = susanoo.getAction() == Action.SLASH_LEFT ? 1 : -1;
        float head = direction * Mth.lerp(eased, -SWEEP_ANGLE, SWEEP_ANGLE);
        float tail = direction * Mth.lerp(Math.max(0, 1 - fade) * 0.6F, -SWEEP_ANGLE, SWEEP_ANGLE);
        float alpha = Math.min(1, fade);
        float radius = 5.2F + Math.max(0, sweep) * 0.5F;

        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(eye.x, eye.y - 0.35, eye.z);
        poseStack.rotateDegrees(Axis.YP, -susanoo.slashYaw());
        poseStack.rotateDegrees(Axis.XP, susanoo.slashPitch());
        poseStack.rotateDegrees(Axis.ZP, direction * ROLL);
        context.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.lightning(),
                (pose, buffer) -> EnergyShapes.crescent(pose, buffer, tail, head, radius, alpha));
        poseStack.popPose();
    }

    private static void firstPersonBow(LevelRenderContext context, Player owner, Vec3 eye, float time, float partialTick) {
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(eye.x, eye.y, eye.z);
        poseStack.rotateDegrees(Axis.YP, -owner.getViewYRot(partialTick));
        poseStack.rotateDegrees(Axis.XP, owner.getViewXRot(partialTick));
        poseStack.translate(0.75F, -0.3F, 3.1F); // sa kaliwa: tanaw ang target at walang harang ang hawak na item
        poseStack.rotateDegrees(Axis.ZP, -16.0F);
        submitBow(context.submitNodeCollector(), poseStack, time);
        poseStack.popPose();
    }

    static void submitBow(SubmitNodeCollector collector, PoseStack poseStack, float time) {
        float draw = draw(time);
        float alpha = bowAlpha(time);
        boolean arrow = time < SusanooEntity.DRAW_TICKS && time > 4;
        collector.submitCustomGeometry(poseStack, RenderTypes.lightning(),
                (pose, buffer) -> EnergyShapes.bow(pose, buffer, draw, alpha, arrow));
    }
}
