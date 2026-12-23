package com.leonard.animecraft.sword;

import com.leonard.animecraft.Animecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** Server papuntang client: anong effect ang iguguhit, saan galing, at gaano kalayo ang aabutin. */
public record SwordFxPayload(int entityId, int code, Vec3 origin, float yaw, float pitch, float length)
        implements CustomPacketPayload {
    /** WINDUP = nag-iipon, LAUNCH = signature move, WAVE = maliit na Getsuga, IMPACT = tama o pagsabog. */
    public enum Kind {SLASH_1, SLASH_2, SLASH_3, WINDUP, LAUNCH, WAVE, IMPACT}

    public static final Type<SwordFxPayload> TYPE = new Type<>(Animecraft.id("sword_fx"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SwordFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SwordFxPayload::entityId,
            ByteBufCodecs.VAR_INT, SwordFxPayload::code,
            Vec3.STREAM_CODEC, SwordFxPayload::origin,
            ByteBufCodecs.FLOAT, SwordFxPayload::yaw,
            ByteBufCodecs.FLOAT, SwordFxPayload::pitch,
            ByteBufCodecs.FLOAT, SwordFxPayload::length,
            SwordFxPayload::new);

    public static SwordFxPayload of(int entityId, SwordStyle style, Kind kind, Vec3 origin,
                                    float yaw, float pitch, float length) {
        return new SwordFxPayload(entityId, style.ordinal() * Kind.values().length + kind.ordinal(),
                origin, yaw, pitch, length);
    }

    public SwordStyle style() {
        return SwordStyle.values()[code / Kind.values().length];
    }

    public Kind kind() {
        return Kind.values()[code % Kind.values().length];
    }

    @Override
    public Type<SwordFxPayload> type() {
        return TYPE;
    }
}
