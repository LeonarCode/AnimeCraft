package com.leonard.animecraft.mixin;

import com.leonard.animecraft.gear.GearHands;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Direktang binabasa ng pagmimina ang napiling slot, kaya gumagana pa rin ang nakatagong pickaxe kung wala ito. */
@Mixin(Player.class)
public abstract class PlayerMiningMixin {
    @ModifyExpressionValue(method = {"getDestroySpeed", "hasCorrectToolForDrops"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;getSelectedItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack animecraft$mineWithBlade(ItemStack selected) {
        Player player = (Player) (Object) this;
        return GearHands.bladesDrawn(player) ? player.getMainHandItem() : selected;
    }
}
