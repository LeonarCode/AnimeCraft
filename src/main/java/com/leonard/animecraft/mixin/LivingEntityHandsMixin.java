package com.leonard.animecraft.mixin;

import com.leonard.animecraft.gear.GearHands;
import com.leonard.animecraft.item.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dito dumadaan ang lahat ng pagbasa ng hawak na item. Huwag ilipat sa PlayerEquipment: iyon
 * ang binabasa ng inventory slots, kaya makukuha ng player ang virtual na espada mula roon.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityHandsMixin {
    @Unique
    private ItemStack animecraft$mainBlade;
    @Unique
    private ItemStack animecraft$offBlade;

    @Inject(method = "getItemBySlot", at = @At("HEAD"), cancellable = true)
    private void animecraft$showBlades(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
        boolean main = slot == EquipmentSlot.MAINHAND;
        if (!main && slot != EquipmentSlot.OFFHAND) {
            return;
        }
        if (!((Object) this instanceof Player player) || !GearHands.bladesDrawn(player)) {
            return;
        }
        if (animecraft$mainBlade == null) {
            animecraft$mainBlade = new ItemStack(ModItems.ODM_BLADE);
            animecraft$offBlade = new ItemStack(ModItems.ODM_BLADE);
        }
        cir.setReturnValue(main ? animecraft$mainBlade : animecraft$offBlade);
    }
}
