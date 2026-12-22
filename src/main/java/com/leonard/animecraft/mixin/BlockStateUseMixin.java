package com.leonard.animecraft.mixin;

import com.leonard.animecraft.item.ModItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Para sa mga block, parang walang hawak: bukas pa rin ang pinto, pero walang makapagtatago ng espada. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateUseMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void animecraft$ignoreBlade(ItemStack stack, Level level, Player player, InteractionHand hand,
                                        BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (stack.is(ModItems.ODM_BLADE)) {
            cir.setReturnValue(InteractionResult.TRY_WITH_EMPTY_HAND);
        }
    }
}
