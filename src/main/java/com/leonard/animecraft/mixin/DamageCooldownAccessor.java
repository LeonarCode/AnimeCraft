package com.leonard.animecraft.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Para buo ang damage ng bawat tama ng move na sunod-sunod, hal. water dragon. */
@Mixin(LivingEntity.class)
public interface DamageCooldownAccessor {
    @Accessor("damageCooldownTime")
    void animecraft$setDamageCooldown(int ticks);
}
