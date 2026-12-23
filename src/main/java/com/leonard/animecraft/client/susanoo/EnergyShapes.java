package com.leonard.animecraft.client.susanoo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Mga hugis na gawa sa liwanag (RenderTypes.lightning). Sa bow at palaso, +Z ang harap at +Y ang taas. */
final class EnergyShapes {
    private static final int HALO = 0x8A3DFF;
    private static final int CORE = 0xE9D6FF;
    private static final int BOW_SEGMENTS = 14;
    private static final double BOW_HALF_HEIGHT = 1.6;

    private EnergyShapes() {
    }

    /** @param draw 0 = maluwag, 1 = sagad ang hila; @param arrow may nakakabit na palaso */
    static void bow(PoseStack.Pose pose, VertexConsumer buffer, float draw, float alpha, boolean arrow) {
        Vec3 previous = limb(-1, draw);
        for (int i = 1; i <= BOW_SEGMENTS; i++) {
            double t = -1 + 2.0 * i / BOW_SEGMENTS;
            Vec3 next = limb(t, draw);
            float width = (float) (0.085 - 0.055 * Math.abs(t));
            glow(pose, buffer, previous, next, width, width, alpha);
            previous = next;
        }
        // Mga pakpak sa dulo ng bow.
        glow(pose, buffer, limb(1, draw), limb(1, draw).add(0, 0.22, 0.2), 0.05F, 0.0F, alpha);
        glow(pose, buffer, limb(-1, draw), limb(-1, draw).add(0, -0.22, 0.2), 0.05F, 0.0F, alpha);

        Vec3 nock = new Vec3(0, 0, limb(1, draw).z - draw * 0.95);
        glow(pose, buffer, limb(1, draw), nock, 0.012F, 0.012F, alpha);
        glow(pose, buffer, limb(-1, draw), nock, 0.012F, 0.012F, alpha);
        if (arrow) {
            arrow(pose, buffer, nock.z, 0.4 + 1.9 * Math.min(1.0F, draw * 1.4F), alpha);
        }
    }

    private static Vec3 limb(double t, float draw) {
        double bend = 0.45 + 0.35 * draw;
        return new Vec3(0, BOW_HALF_HEIGHT * t * (1 - 0.14 * draw), -bend * t * t);
    }

    /** Palasong nakaturo sa +Z, mula tailZ. */
    static void arrow(PoseStack.Pose pose, VertexConsumer buffer, double tailZ, double length, float alpha) {
        Vec3 tail = new Vec3(0, 0, tailZ);
        Vec3 neck = new Vec3(0, 0, tailZ + length * 0.84);
        glow(pose, buffer, tail, neck, 0.03F, 0.045F, alpha);
        glow(pose, buffer, neck, new Vec3(0, 0, tailZ + length), 0.15F, 0.0F, alpha);
        for (int i = 0; i < 4; i++) {
            double angle = Math.PI / 4 + i * Math.PI / 2;
            Vec3 out = new Vec3(Math.cos(angle) * 0.2, Math.sin(angle) * 0.2, -0.22);
            glow(pose, buffer, tail.add(0, 0, 0.3), tail.add(out), 0.03F, 0.0F, alpha);
        }
    }

    /**
     * Gasuklay na hiwa. Anggulo 0 ang harap (+Z), positibo ang kaliwa (+X).
     * @param tail @param head simula at dulo ng hiwa sa radians
     */
    static void crescent(PoseStack.Pose pose, VertexConsumer buffer, float tail, float head, float radius, float alpha) {
        int segments = 28;
        for (int i = 0; i < segments; i++) {
            float a = (float) i / segments;
            float b = (float) (i + 1) / segments;
            strip(pose, buffer, tail, head, a, b, radius, 3.2F, 1.25F, HALO, alpha * 0.6F);
            strip(pose, buffer, tail, head, a, b, radius - 0.12F, 1.2F, 0.5F, CORE, alpha * 0.9F);
        }
    }

    /** Isang piraso ng gasuklay: pahigang talim at patayong gilid, para kita saanmang anggulo. */
    private static void strip(PoseStack.Pose pose, VertexConsumer buffer, float tail, float head, float a, float b,
                              float radius, float depth, float height, int color, float alpha) {
        float angleA = Mth.lerp(a, tail, head);
        float angleB = Mth.lerp(b, tail, head);
        float sizeA = taper(a);
        float sizeB = taper(b);
        int colorA = argb(color, alpha * a);
        int colorB = argb(color, alpha * b);
        int clear = color & 0xFFFFFF;
        Vec3 outA = polar(angleA, radius);
        Vec3 outB = polar(angleB, radius);
        quad(pose, buffer, outA, outB, polar(angleB, radius - depth * sizeB), polar(angleA, radius - depth * sizeA),
                colorA, colorB, clear, clear);
        for (int side = -1; side <= 1; side += 2) {
            quad(pose, buffer, outA, outB, outB.add(0, side * height * sizeB, 0), outA.add(0, side * height * sizeA, 0),
                    colorA, colorB, clear, clear);
        }
    }

    private static float taper(float t) {
        return (float) Math.sqrt(Math.max(0.0F, Math.sin(Math.PI * Math.min(1.0F, 0.08F + t * 0.9F))));
    }

    private static Vec3 polar(float angle, float radius) {
        return new Vec3(Math.sin(angle) * radius, 0, Math.cos(angle) * radius);
    }

    private static void glow(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, float ra, float rb, float alpha) {
        beam(pose, buffer, a, b, ra * 2.4F, rb * 2.4F, argb(HALO, alpha * 0.35F));
        beam(pose, buffer, a, b, ra, rb, argb(CORE, alpha * 0.9F));
    }

    private static void beam(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, float ra, float rb, int color) {
        Vec3 direction = b.subtract(a).normalize();
        Vec3 side = direction.cross(Math.abs(direction.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(direction);
        for (int i = 0; i < 4; i++) {
            Vec3 c = corner(side, up, i);
            Vec3 d = corner(side, up, i + 1);
            quad(pose, buffer, a.add(c.scale(ra)), a.add(d.scale(ra)), b.add(d.scale(rb)), b.add(c.scale(rb)),
                    color, color, color, color);
        }
    }

    private static Vec3 corner(Vec3 side, Vec3 up, int index) {
        double angle = Math.PI / 4 + index * Math.PI / 2;
        return side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             int ca, int cb, int cc, int cd) {
        vertex(pose, buffer, a, ca);
        vertex(pose, buffer, b, cb);
        vertex(pose, buffer, c, cc);
        vertex(pose, buffer, d, cd);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 pos, int color) {
        buffer.addVertex(pose, (float) pos.x, (float) pos.y, (float) pos.z).setColor(color);
    }

    private static int argb(int rgb, float alpha) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb;
    }
}
