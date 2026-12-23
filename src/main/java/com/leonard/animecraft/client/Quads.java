package com.leonard.animecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Mga pangunahing hugis na posisyon at kulay lang ang gamit, para sa mga effect na walang texture. */
public final class Quads {
    private Quads() {
    }

    public static void quad(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                            int ca, int cb, int cc, int cd) {
        vertex(pose, buffer, a, ca);
        vertex(pose, buffer, b, cb);
        vertex(pose, buffer, c, cc);
        vertex(pose, buffer, d, cd);
    }

    /** Apat na gilid na sinag mula a hanggang b; radius 0 sa dulo = matulis. */
    public static void beam(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, float ra, float rb, int ca, int cb) {
        Vec3 direction = b.subtract(a).normalize();
        Vec3 side = direction.cross(Math.abs(direction.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(direction);
        for (int i = 0; i < 4; i++) {
            Vec3 c = corner(side, up, i);
            Vec3 d = corner(side, up, i + 1);
            quad(pose, buffer, a.add(c.scale(ra)), a.add(d.scale(ra)), b.add(d.scale(rb)), b.add(c.scale(rb)),
                    ca, ca, cb, cb);
        }
    }

    private static Vec3 corner(Vec3 side, Vec3 up, int index) {
        double angle = Math.PI / 4 + index * Math.PI / 2;
        return side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 pos, int color) {
        buffer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z).setColor(color);
    }

    public static int argb(int rgb, float alpha) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    public static int shade(int rgb, float light) {
        return (int) ((rgb >> 16 & 255) * light) << 16 | (int) ((rgb >> 8 & 255) * light) << 8 | (int) ((rgb & 255) * light);
    }
}
