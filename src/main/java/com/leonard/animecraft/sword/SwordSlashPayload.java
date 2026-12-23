package com.leonard.animecraft.sword;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: left-click habang hawak ang isang espadang anime. */
public record SwordSlashPayload() implements CustomPacketPayload {
    public static final SwordSlashPayload INSTANCE = new SwordSlashPayload();
    public static final Type<SwordSlashPayload> TYPE = new Type<>(Animecraft.id("sword_slash"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SwordSlashPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<SwordSlashPayload> type() {
        return TYPE;
    }
}
