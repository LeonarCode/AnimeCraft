package com.leonard.animecraft.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Mga nakakabit na cable ng isang player, pinakaluma muna. Hindi nababago; bawat kilos ay bagong state. */
public record GearState(List<Cable> cables, boolean nextLeft) {
    public static final int MAX_CABLES = 2;
    public static final GearState EMPTY = new GearState(List.of(), true);

    public static final StreamCodec<RegistryFriendlyByteBuf, GearState> STREAM_CODEC = StreamCodec.composite(
            Cable.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_CABLES)), GearState::cables,
            ByteBufCodecs.BOOL, GearState::nextLeft,
            GearState::new);

    public GearState {
        cables = List.copyOf(cables);
    }

    public boolean attached() {
        return !cables.isEmpty();
    }

    public List<Vec3> anchors() {
        return cables.stream().map(Cable::anchor).toList();
    }

    /** Kapag puno na, papalitan ang pinakaluma. Laging sa bakanteng launcher lalabas ang bago. */
    public GearState fire(Vec3 anchor, BlockPos block) {
        List<Cable> next = new ArrayList<>(cables.size() == MAX_CABLES ? cables.subList(1, MAX_CABLES) : cables);
        boolean left = next.isEmpty() ? nextLeft : !next.getFirst().left();
        next.add(new Cable(left, anchor, block));
        return new GearState(next, !left);
    }

    public GearState releaseOldest() {
        return attached() ? new GearState(cables.subList(1, cables.size()), nextLeft) : this;
    }

    public GearState releaseAll() {
        return new GearState(List.of(), nextLeft);
    }
}
