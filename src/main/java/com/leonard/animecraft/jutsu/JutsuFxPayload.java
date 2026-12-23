package com.leonard.animecraft.jutsu;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Server papuntang client: lumipat sa bagong yugto ang teknik ng isang player. */
public record JutsuFxPayload(int entityId, int jutsuId, int phaseId, boolean offHand, int windup, Vec3 pos, float yaw, float pitch)
        implements CustomPacketPayload {
    /**
     * CHARGE = nag-iipon, RUSH = sumusugod o inihagis, GRIND = nakadikit ang Rasengan sa tinamaan,
     * BLAST = sumabog, STRIKE = tinamaan ng Chidori, END = tapos o hindi natuloy.
     */
    public enum Phase {CHARGE, RUSH, GRIND, BLAST, STRIKE, END}

    public static final Type<JutsuFxPayload> TYPE = new Type<>(Animecraft.id("jutsu_fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, JutsuFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, JutsuFxPayload::entityId,
            ByteBufCodecs.VAR_INT, JutsuFxPayload::jutsuId,
            ByteBufCodecs.VAR_INT, JutsuFxPayload::phaseId,
            ByteBufCodecs.BOOL, JutsuFxPayload::offHand,
            ByteBufCodecs.VAR_INT, JutsuFxPayload::windup,
            Vec3.STREAM_CODEC, JutsuFxPayload::pos,
            ByteBufCodecs.FLOAT, JutsuFxPayload::yaw,
            ByteBufCodecs.FLOAT, JutsuFxPayload::pitch,
            JutsuFxPayload::new);

    public Jutsu jutsu() {
        return Jutsu.values()[jutsuId];
    }

    public Phase phase() {
        return Phase.values()[phaseId];
    }

    @Override
    public Type<JutsuFxPayload> type() {
        return TYPE;
    }
}
