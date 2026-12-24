package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.eye.EyeVfx;
import com.leonard.animecraft.client.gear.GearVisuals;
import com.leonard.animecraft.client.guild.MagicVfx;
import com.leonard.animecraft.client.jutsu.JutsuVfx;
import com.leonard.animecraft.client.ki.KiVfx;
import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.client.sword.SwordVfx;
import com.leonard.animecraft.client.titan.ShiftedTitan;
import com.leonard.animecraft.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hilig ng buong katawan pasulong, at ikot sa sariling axis kapag humihiwa sa ere. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Unique
    private static final float ANIMECRAFT$HIP_HEIGHT = 0.85F; // dito rin lumalabas ang cables

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("TAIL"))
    private void animecraft$extractLean(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        state.setData(GearVisuals.LEAN, avatar instanceof Player player ? GearVisuals.lean(player, partialTick) : 0.0F);
        state.setData(SwordPose.KEY, avatar instanceof Player player ? animecraft$pose(player, partialTick) : SwordPose.NONE);
        state.setData(ShiftedTitan.KEY, avatar instanceof Player player ? ShiftedTitan.of(player, partialTick) : null);
        JutsuVfx.Hand right = avatar instanceof Player player ? JutsuVfx.hand(player, HumanoidArm.RIGHT, partialTick) : null;
        JutsuVfx.Hand left = avatar instanceof Player player ? JutsuVfx.hand(player, HumanoidArm.LEFT, partialTick) : null;
        state.setData(JutsuVfx.RIGHT, right);
        state.setData(JutsuVfx.LEFT, left);
        if (right != null || KiVfx.isKi(state.rightHandItemStack)) { // chakra ang iguguhit ng JutsuHandLayer, hindi ang item
            state.rightHandItemState.clear();
        }
        if (left != null || KiVfx.isKi(state.leftHandItemStack)) {
            state.leftHandItemState.clear();
        }
        if (avatar instanceof Player player && SwordVfx.isThrown(player)) { // nasa ere ang espada, wala sa kamay
            if (state.rightHandItemStack.is(ModItems.HAGOROMO_BLADE)) {
                state.rightHandItemState.clear();
            }
            if (state.leftHandItemStack.is(ModItems.HAGOROMO_BLADE)) {
                state.leftHandItemState.clear();
            }
        }
    }

    @Unique
    private static SwordPose animecraft$pose(Player player, float partialTick) {
        SwordPose bite = ShiftedTitan.bite(player, partialTick);
        if (bite != SwordPose.NONE) {
            return bite;
        }
        SwordPose sword = SwordVfx.pose(player, partialTick);
        if (sword != SwordPose.NONE) {
            return sword;
        }
        SwordPose jutsu = JutsuVfx.pose(player, partialTick);
        if (jutsu != SwordPose.NONE) {
            return jutsu;
        }
        SwordPose ki = KiVfx.pose(player, partialTick);
        if (ki != SwordPose.NONE) {
            return ki;
        }
        SwordPose eye = EyeVfx.pose(player, partialTick);
        return eye == SwordPose.NONE ? MagicVfx.pose(player, partialTick) : eye;
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL"))
    private void animecraft$lean(AvatarRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
        SwordPose sword = state.getDataOrDefault(SwordPose.KEY, SwordPose.NONE);
        if (sword.lean() != 0.0F || sword.spin() != 0.0F) {
            poseStack.rotate(Axis.YP.rotationDegrees(sword.spin()));
            poseStack.rotate(Axis.XP.rotationDegrees(-sword.lean()));
        }
        float lean = state.getDataOrDefault(GearVisuals.LEAN, 0.0F);
        if (lean <= 0.01F) {
            return;
        }
        poseStack.translate(0.0F, ANIMECRAFT$HIP_HEIGHT, 0.0F);
        poseStack.rotate(Axis.XP.rotationDegrees(-62.0F * lean));
        if (state.swingAnimation > 0.0F) {
            poseStack.rotate(Axis.YP.rotationDegrees(360.0F * state.swingAnimation));
        }
        poseStack.translate(0.0F, -ANIMECRAFT$HIP_HEIGHT, 0.0F);
    }
}
