package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.MoonDreamSky;
import com.leonard.animecraft.client.SpiritBombDarkness;
import com.leonard.animecraft.client.SupernovaGlow;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Camera lang ang gumagamit ng probe na ito: dito kinukuha ang kulay ng langit, hamog at liwanag. */
@Mixin(EnvironmentAttributeProbe.class)
public abstract class EnvironmentDarknessMixin {
    @ModifyReturnValue(method = "getValue", at = @At("RETURN"))
    private Object animecraft$darken(Object value, EnvironmentAttribute<?> attribute, float partialTick) {
        Object moon = MoonDreamSky.tint(attribute, value, partialTick);
        return SpiritBombDarkness.dim(attribute, SupernovaGlow.tint(attribute, moon, partialTick), partialTick);
    }
}
