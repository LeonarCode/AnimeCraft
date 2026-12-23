package com.leonard.animecraft.item;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: G habang may aktibong Susanoo, babalik sa normal. */
public record SusanooDismissPayload() implements CustomPacketPayload {
    public static final SusanooDismissPayload INSTANCE = new SusanooDismissPayload();
    public static final Type<SusanooDismissPayload> TYPE = new Type<>(Animecraft.id("susanoo_dismiss"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SusanooDismissPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SusanooDismissPayload> type() {
        return TYPE;
    }
}
