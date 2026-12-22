package com.leonard.animecraft.mixin;

import com.leonard.animecraft.item.MoonGodDreamEffects;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hawak ng Moon God Dream: walang AI ang mob at walang galaw ang player, pero nakakatingin pa rin. */
@Mixin(LivingEntity.class)
public abstract class BoundEntityMixin {
    @ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
    private boolean animecraft$bound(boolean immobile) {
        return immobile || MoonGodDreamEffects.isBound((LivingEntity) (Object) this);
    }
}
