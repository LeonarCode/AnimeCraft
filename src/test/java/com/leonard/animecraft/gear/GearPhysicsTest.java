package com.leonard.animecraft.gear;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GearPhysicsTest {
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);

    private static Vec3 step(Vec3 velocity, Vec3... anchors) {
        return GearPhysics.step(velocity, Vec3.ZERO, List.of(anchors), FORWARD, false);
    }

    @Test
    void noCablesKeepsMomentum() {
        Vec3 v = step(new Vec3(1, 0, 0));
        assertTrue(v.x > 0.95);
        assertTrue(v.y < 0);
    }

    @Test
    void cablePullsTowardAnchor() {
        Vec3 v = step(Vec3.ZERO, new Vec3(20, 10, 0));
        assertTrue(v.x > 0);
        assertTrue(v.y > 0);
    }

    @Test
    void twoCablesPullBetween() {
        Vec3 v = step(Vec3.ZERO, new Vec3(20, 10, 10), new Vec3(20, 10, -10));
        assertTrue(v.x > 0);
        assertEquals(0, v.z, 1e-9);
    }

    @Test
    void tautCableRemovesOutwardSpeedOnly() {
        Vec3 v = step(new Vec3(1, -1, 0), new Vec3(0, 20, 0));
        assertTrue(v.y >= -1e-9);
        assertTrue(v.x > 0.9);
    }

    @Test
    void boostAddsLookDirection() {
        Vec3 boosted = GearPhysics.step(Vec3.ZERO, Vec3.ZERO, List.of(), FORWARD, true);
        assertTrue(boosted.z > step(Vec3.ZERO).z);
    }

    @Test
    void speedIsCapped() {
        assertTrue(step(new Vec3(9, 9, 9)).length() <= GearPhysics.MAX_SPEED + 1e-9);
    }

    @Test
    void anchorAtPlayerIsFinite() {
        Vec3 v = step(new Vec3(1, 0, 0), Vec3.ZERO);
        assertTrue(Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z));
    }

    @Test
    void damageScales() {
        assertEquals(0F, GearPhysics.damageFor(0.39));
        assertEquals(6F, GearPhysics.damageFor(0.4), 1e-4);
        assertEquals(13F, GearPhysics.damageFor(1.4), 1e-4);
        assertEquals(20F, GearPhysics.damageFor(2.4), 1e-4);
        assertEquals(20F, GearPhysics.damageFor(5), 1e-4);
    }

    @Test
    void crossesUsesPathNotItsBoundingBox() {
        Vec3 to = new Vec3(10, 0, 10);
        assertTrue(GearPhysics.crosses(Vec3.ZERO, to, AABB.ofSize(new Vec3(5, 0, 5), 1, 1, 1)));
        assertFalse(GearPhysics.crosses(Vec3.ZERO, to, AABB.ofSize(new Vec3(9, 0, 1), 1, 1, 1)));
    }

    /** Dapat kayang iangat ng isang pahilis na cable ang player laban sa gravity. */
    @Test
    void slantedCableStillLiftsPlayer() {
        Vec3 pos = Vec3.ZERO;
        Vec3 velocity = Vec3.ZERO;
        Vec3 anchor = new Vec3(20, 10, 0);
        for (int i = 0; i < 60 && pos.distanceTo(anchor) > 3; i++) {
            velocity = GearPhysics.step(velocity, pos, List.of(anchor), FORWARD, false);
            pos = pos.add(velocity);
        }
        assertTrue(pos.distanceTo(anchor) <= 3, "ended at " + pos);
    }
}
