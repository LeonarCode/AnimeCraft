package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.MoonDreamSky;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.MoonPhase;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Malaking pulang buwan ng Moon God Dream, nakaharap sa nakatingin kahit tanghali. */
@Mixin(SkyRenderer.class)
public abstract class RedMoonMixin {
    @Unique
    private static final float ANIMECRAFT$ELEVATION = 24.0F;
    @Unique
    private static final float ANIMECRAFT$SIZE = 2.6F;

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void animecraft$dreamSky(ClientLevel level, float partialTick, Camera camera, SkyRenderState state, CallbackInfo ci) {
        float dream = MoonDreamSky.level(partialTick);
        if (dream > 0.0F) {
            state.rainBrightness *= 1.0F - dream; // araw; may sariling liwanag ang pulang buwan sa ibaba
            state.moonPhase = MoonPhase.FULL_MOON;
        }
    }

    @Inject(method = "renderMoon", at = @At("HEAD"))
    private void animecraft$placeMoon(RenderPass pass, MoonPhase phase, float brightness, PoseStack poseStack, CallbackInfo ci) {
        if (MoonDreamSky.level() > 0.0F) {
            poseStack.setIdentity();
            poseStack.rotateDegrees(Axis.YP, -MoonDreamSky.moonYaw());
            poseStack.rotateDegrees(Axis.XP, 90.0F - ANIMECRAFT$ELEVATION);
        }
    }

    @ModifyArg(method = "renderMoon", index = 2, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;applyCelestialBodyTransform(Lcom/mojang/blaze3d/vertex/PoseStack;FF)Lorg/joml/Matrix4f;"))
    private float animecraft$growMoon(float size) {
        return MoonDreamSky.level() > 0.0F ? size * ANIMECRAFT$SIZE : size;
    }

    @ModifyArg(method = "renderMoon", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/DynamicGpuData;writeTransform(Lorg/joml/Matrix4f;Lorg/joml/Vector4f;)Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;"))
    private Vector4f animecraft$redMoon(Vector4f color) {
        float dream = MoonDreamSky.level();
        return dream > 0.0F ? new Vector4f(1.0F, 0.10F, 0.10F, dream) : color;
    }
}
