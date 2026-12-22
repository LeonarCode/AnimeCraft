package com.leonard.animecraft.client.mixin;

import com.leonard.animecraft.client.gear.GearFlight;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void animecraft$gearTravel(Vec3 input, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player && GearFlight.travel(player)) {
            ci.cancel();
        }
    }
}
