package com.leonard.animecraft.gear;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: itago o ilabas ang mga espada. */
public record ToggleBladesPayload() implements CustomPacketPayload {
    public static final ToggleBladesPayload INSTANCE = new ToggleBladesPayload();
    public static final Type<ToggleBladesPayload> TYPE = new Type<>(Animecraft.id("toggle_blades"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleBladesPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<ToggleBladesPayload> type() {
        return TYPE;
    }
}
