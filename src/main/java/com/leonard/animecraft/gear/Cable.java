package com.leonard.animecraft.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

/** Isang nakakabit na cable: kaliwa o kanang launcher, eksaktong punto, at ang block na kinapitan. */
public record Cable(boolean left, Vec3 anchor, BlockPos block) {
    public static final StreamCodec<RegistryFriendlyByteBuf, Cable> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Cable::left,
            Vec3.STREAM_CODEC, Cable::anchor,
            BlockPos.STREAM_CODEC, Cable::block,
            Cable::new);
}
