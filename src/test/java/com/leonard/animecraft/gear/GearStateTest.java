package com.leonard.animecraft.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class GearStateTest {
    private static final Vec3 A = new Vec3(1, 0, 0);
    private static final Vec3 B = new Vec3(2, 0, 0);
    private static final Vec3 C = new Vec3(3, 0, 0);

    private static GearState fire(GearState state, Vec3 anchor) {
        return state.fire(anchor, BlockPos.containing(anchor));
    }

    private static List<Vec3> anchors(GearState state) {
        return state.cables().stream().map(Cable::anchor).toList();
    }

    @Test
    void firesAlternateSides() {
        GearState state = fire(fire(GearState.EMPTY, A), B);
        assertNotEquals(state.cables().get(0).left(), state.cables().get(1).left());
    }

    @Test
    void alternatesEvenWhenReleasedBetweenShots() {
        GearState first = fire(GearState.EMPTY, A);
        GearState second = fire(first.releaseAll(), B);
        assertNotEquals(first.cables().get(0).left(), second.cables().get(0).left());
    }

    @Test
    void thirdShotReplacesOldest() {
        GearState two = fire(fire(GearState.EMPTY, A), B);
        GearState three = fire(two, C);
        assertEquals(List.of(B, C), anchors(three));
        assertEquals(two.cables().get(0).left(), three.cables().get(1).left());
    }

    @Test
    void releaseOldestKeepsNewest() {
        assertEquals(List.of(B), anchors(fire(fire(GearState.EMPTY, A), B).releaseOldest()));
    }

    @Test
    void refireAfterReleaseUsesTheFreeSide() {
        GearState one = fire(fire(GearState.EMPTY, A), B).releaseOldest();
        GearState two = fire(one, C);
        assertNotEquals(two.cables().get(0).left(), two.cables().get(1).left());
    }

    @Test
    void releaseOnEmptyIsEmpty() {
        assertEquals(List.of(), GearState.EMPTY.releaseOldest().cables());
        assertEquals(List.of(), GearState.EMPTY.releaseAll().cables());
    }
}
