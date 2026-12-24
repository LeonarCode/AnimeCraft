package com.leonard.animecraft.entity.dragon;

import com.leonard.animecraft.Animecraft;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client papuntang server: umatake ang sinasakyang dragon. 0 = unang atake, 1 = ikalawa. */
public record DragonCommandPayload(int slot) implements CustomPacketPayload {
    public static final Type<DragonCommandPayload> TYPE = new Type<>(Animecraft.id("dragon_command"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DragonCommandPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().map(DragonCommandPayload::new, DragonCommandPayload::slot);

    public static void initialize() {
        PayloadTypeRegistry.serverboundPlay().register(TYPE, STREAM_CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TYPE, (payload, context) -> {
            if (context.player().getVehicle() instanceof ElementalDragonEntity dragon) {
                dragon.command(context.player(), payload.slot()); // ito na ang tumitingin kung may karapatan
            }
        });
    }

    @Override
    public Type<DragonCommandPayload> type() {
        return TYPE;
    }
}
