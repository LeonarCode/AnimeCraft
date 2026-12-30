package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.MoonDreamSky;
import com.leonard.animecraft.client.SecondMoonSky;
import com.leonard.animecraft.entity.SecondMoon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Iginuguhit ulit ang buwan, mas maliit at mamula-mula, sa tabi ng totoo. */
@Mixin(SkyRenderer.class)
public abstract class SecondMoonMixin {
    @Unique
    private static final float ANIMECRAFT$SECOND_SIZE = 0.62F;
    @Unique
    private boolean animecraft$second;

    @Shadow
    private void renderMoon(RenderPass pass, MoonPhase phase, float brightness, PoseStack poseStack) {
        throw new AssertionError();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void animecraft$trackMoon(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        SecondMoonSky.track(state.moonAngle);
    }

    @Inject(method = "renderMoon", at = @At("TAIL"))
    private void animecraft$secondMoon(RenderPass pass, MoonPhase phase, float brightness, PoseStack poseStack, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (animecraft$second || client.level == null || MoonDreamSky.level() > 0) { // nag-iisa ang pulang buwan ng Moon God Dream
            return;
        }
        float glow = SecondMoon.brightness(client.level, client.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        if (glow <= 0) {
            return;
        }
        animecraft$second = true;
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.ZP, SecondMoonSky.SIDE);
        poseStack.rotateDegrees(Axis.XP, SecondMoonSky.AHEAD);
        renderMoon(pass, MoonPhase.FULL_MOON, brightness * glow, poseStack);
        poseStack.popPose();
        animecraft$second = false;
    }

    @ModifyArg(method = "renderMoon", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;applyCelestialBodyTransform(Lcom/mojang/blaze3d/vertex/PoseStack;FF)Lorg/joml/Matrix4f;"))
    private float animecraft$shrink(float size) {
        return animecraft$second ? size * ANIMECRAFT$SECOND_SIZE : size;
    }

    @ModifyArg(method = "renderMoon", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/DynamicGpuData;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private Vector4f animecraft$redden(Vector4f color) {
        return animecraft$second ? new Vector4f(1, 0.62F, 0.56F, color.w()) : color;
    }
}
