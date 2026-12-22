package com.leonard.animecraft.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Para hindi ma-kick ("flying is not enabled") ang nakabitin sa cable sa dedicated server. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface FloatingCountAccessor {
    @Accessor("aboveGroundTickCount")
    void animecraft$setAboveGroundTickCount(int ticks);
}
