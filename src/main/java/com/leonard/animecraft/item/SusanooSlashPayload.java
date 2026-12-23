package com.leonard.animecraft.item;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: left-click habang may aktibong Susanoo. */
public record SusanooSlashPayload() implements CustomPacketPayload {
    public static final SusanooSlashPayload INSTANCE = new SusanooSlashPayload();
    public static final Type<SusanooSlashPayload> TYPE = new Type<>(Animecraft.id("susanoo_slash"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SusanooSlashPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SusanooSlashPayload> type() {
        return TYPE;
    }
}
