package com.leonard.animecraft.client.gear;

import com.leonard.animecraft.gear.GearHands;
import com.leonard.animecraft.gear.GearPhysics;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.gear.GearState;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** Galaw ng sariling player habang gamit ang gear: mula unang kabit ng cable hanggang paglapag. */
public final class GearFlight {
    private static final double STEER = 0.025; // bahagyang kontrol ng WASD habang nasa ere

    private static final double LAUNCH_HOP = 0.5; // paunang talon para agad makaangat sa lupa

    private static boolean flying;
    private static boolean boosting;

    private GearFlight() {
    }

    public static boolean isFlying() {
        return flying;
    }

    public static boolean isBoosting() {
        return boosting;
    }

    public static void reset() {
        flying = false;
        boosting = false;
    }

    /** True kapag ang gear na ang nagpagalaw, kaya laktawan ang vanilla travel. */
    public static boolean travel(LocalPlayer player) {
        boosting = false;
        GearState state = GearServer.state(player);
        if (!GearHands.canUseCables(player) || player.isInWater() || player.isInLava() || player.isFallFlying()) {
            flying = false;
            return false;
        }
        if (state.attached() && player.getAbilities().flying) {
            player.getAbilities().flying = false; // mas mataas ang cable kaysa creative flight
            player.onUpdateAbilities();
        }
        if (state.attached()) {
            if (!flying && player.onGround() && isAbove(state, player)) {
                player.setDeltaMovement(player.getDeltaMovement().add(0, LAUNCH_HOP, 0));
            }
            flying = true;
        } else if (player.onGround() || player.getAbilities().flying) {
            flying = false;
        }
        if (!flying) {
            return false;
        }

        Vec3 waist = player.position().add(0, player.getBbHeight() * 0.5, 0);
        if (player.onGround() && state.anchors().stream().noneMatch(anchor -> GearPhysics.isTaut(waist, anchor))) {
            return false; // nakatayo at maluwag ang cable: normal na lakad
        }

        boosting = player.input.keyPresses.jump() && !player.onGround();
        Vec3 velocity = GearPhysics.step(player.getDeltaMovement().add(steering(player)), waist,
                state.anchors(), player.getLookAngle(), boosting);
        player.setDeltaMovement(velocity);
        player.move(MoverType.SELF, velocity);
        return true;
    }

    private static boolean isAbove(GearState state, LocalPlayer player) {
        return state.anchors().getLast().y > player.getEyeY();
    }

    private static Vec3 steering(LocalPlayer player) {
        Vec2 input = player.input.getMoveVector();
        return new Vec3(input.x, 0, input.y).scale(STEER).yRot((float) Math.toRadians(-player.getYRot()));
    }
}
