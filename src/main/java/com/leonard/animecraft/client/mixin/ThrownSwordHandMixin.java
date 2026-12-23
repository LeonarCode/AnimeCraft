package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.sword.SwordVfx;
import com.leonard.animecraft.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Wala sa kamay ang Hagoromo Blade habang lumilipad ito (first person). */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ThrownSwordHandMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void animecraft$hideThrown(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTick,
                                       float pitch, InteractionHand hand, float swing, ItemStack stack, float height,
                                       PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        if (stack.is(ModItems.HAGOROMO_BLADE) && SwordVfx.isThrown(Minecraft.getInstance().player)) {
            ci.cancel();
        }
    }
}
