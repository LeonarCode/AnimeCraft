package com.leonard.animecraft.titan;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: left-click, right-click, o G habang titan ang player. */
public record TitanCommandPayload(int command) implements CustomPacketPayload {
    public static final int PUNCH = 0;
    public static final int SMASH = 1;
    public static final int REVERT = 2;

    public static final Type<TitanCommandPayload> TYPE = new Type<>(Animecraft.id("titan_command"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TitanCommandPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, TitanCommandPayload::command, TitanCommandPayload::new);

    @Override
    public Type<TitanCommandPayload> type() {
        return TYPE;
    }
}
