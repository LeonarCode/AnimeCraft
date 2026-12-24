package com.leonard.animecraft.titan;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Galaw ng player na nag-titan at kung kailan ito nagsimula (game time). Naka-sync sa lahat. */
public record TitanForm(Action action, long since) {
    /** BITE: tao pa siya, kinakagat ang kamay bago tumama ang kidlat. */
    public enum Action {BITE, RISE, IDLE, PUNCH_RIGHT, PUNCH_LEFT, SMASH}

    public static final int BITE_TICKS = 10;
    public static final int RISE_TICKS = 30;
    public static final int GROW_TICKS = 10;
    public static final int PUNCH_TICKS = 13;
    public static final int PUNCH_STRIKE = 5;
    public static final int SMASH_TICKS = 28;
    public static final int SMASH_STRIKE = 15;

    public static final StreamCodec<RegistryFriendlyByteBuf, TitanForm> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, form -> form.action.ordinal(),
            ByteBufCodecs.VAR_LONG, TitanForm::since,
            (action, since) -> new TitanForm(Action.values()[Math.floorMod(action, Action.values().length)], since));
}
