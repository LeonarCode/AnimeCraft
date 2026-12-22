package com.leonard.animecraft.gear;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: bitawan ang naunang cable, o lahat. */
public record ReleaseCablePayload(boolean all) implements CustomPacketPayload {
    public static final Type<ReleaseCablePayload> TYPE = new Type<>(Animecraft.id("release_cable"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ReleaseCablePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, ReleaseCablePayload::all, ReleaseCablePayload::new);

    @Override
    public Type<ReleaseCablePayload> type() {
        return TYPE;
    }
}
