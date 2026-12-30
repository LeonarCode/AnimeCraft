package com.leonard.animecraft.client;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Puwesto ng pangalawang buwan sa langit, para doon mismo pumunta ang umaakyat na Gravity Tomb. */
public final class SecondMoonSky {
    /** Layo mula sa totoong buwan, sa degrees. */
    public static final float SIDE = 21;
    public static final float AHEAD = -9;

    private static float moonAngle;

    private SecondMoonSky() {
    }

    public static void track(float angle) {
        moonAngle = angle;
    }

    /** Direksyon mula sa tumitingin; kapareho ng mga ikot sa SkyRenderer at SecondMoonMixin. */
    public static Vec3 direction() {
        // JOML gaya ng PoseStack: baligtad ang ikot ng Vec3.xRot at zRot.
        return new Vec3(new Vector3f(0, 1, 0).rotateX((float) Math.toRadians(AHEAD)).rotateZ((float) Math.toRadians(SIDE))
                .rotateX(moonAngle).rotateY((float) Math.toRadians(-90)));
    }
}
