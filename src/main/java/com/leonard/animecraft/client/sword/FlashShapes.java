package com.leonard.animecraft.client.sword;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Dilaw na kislap ng teleport ng Twin Fang Kunai (RenderTypes.debugQuads). */
public final class FlashShapes {
    static final int TICKS = 12;
    private static final int GOLD = 0xFFC400;
    private static final int YELLOW = 0xFFE23A;
    private static final int CORE = 0xFFFBD8;
    private static final int RING_SEGMENTS = 40;

    private FlashShapes() {
    }

    /** Buntot ng lumilipad na kunai: maliwanag sa talim, nawawala sa dulo. */
    public static void trail(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to) {
        beam(pose, buffer, from, to, 0.16F, 0.02F, argb(GOLD, 0.35F), argb(GOLD, 0));
        beam(pose, buffer, from, to, 0.06F, 0, argb(CORE, 0.95F), argb(YELLOW, 0.1F));
    }

    /** Guhit ng liwanag mula sa pinanggalingan hanggang sa binagsakan; nauubos mula sa likod. */
    static void streak(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, float time, RandomSource random) {
        float alpha = Mth.clamp(1 - time / 8, 0, 1);
        if (alpha <= 0 || from.distanceToSqr(to) < 0.25) {
            return;
        }
        Vec3 start = from.lerp(to, SwordPose.ease(time / 9));
        beam(pose, buffer, start, to, 0.1F * alpha, 0.42F * alpha, argb(GOLD, 0), argb(GOLD, 0.45F * alpha));
        beam(pose, buffer, start, to, 0.03F * alpha, 0.16F * alpha, argb(YELLOW, 0.4F * alpha), argb(CORE, alpha));
        for (int i = 0; i < 12; i++) {
            Vec3 offset = new Vec3(random.nextGaussian() * 0.35, random.nextGaussian() * 0.55, random.nextGaussian() * 0.35);
            double at = random.nextDouble() * 0.8;
            Vec3 a = start.lerp(to, at).add(offset);
            Vec3 b = start.lerp(to, at + 0.2).add(offset);
            beam(pose, buffer, a, b, 0, 0.025F, argb(YELLOW, 0), argb(i % 3 == 0 ? CORE : YELLOW, alpha));
        }
    }

    /** Bilog na selyo sa lupa: dalawang singsing at mga guhit na umiikot. */
    static void seal(PoseStack.Pose pose, VertexConsumer buffer, Vec3 feet, float time) {
        float alpha = Mth.clamp((TICKS - time) / 6, 0, 1);
        float size = Mth.lerp(SwordPose.ease(time / 4), 0.3F, 1.0F);
        Vec3 center = feet.add(0, 0.03, 0);
        double spin = time * 0.12;
        ring(pose, buffer, center, 1.32F * size, 1.45F * size, argb(YELLOW, alpha));
        ring(pose, buffer, center, 0.78F * size, 0.85F * size, argb(GOLD, alpha));
        ring(pose, buffer, center, 0, 1.4F * size, argb(GOLD, alpha * 0.18F));
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6 + spin;
            double width = i % 3 == 0 ? 0.09 : 0.035;
            double inner = (i % 3 == 0 ? 0.3 : 0.92) * size;
            quad(pose, buffer, around(center, angle - width, inner), around(center, angle + width, inner),
                    around(center, angle + width * 0.6, 1.26 * size), around(center, angle - width * 0.6, 1.26 * size),
                    argb(CORE, alpha), argb(CORE, alpha), argb(YELLOW, alpha), argb(YELLOW, alpha));
        }
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float inner, float outer, int color) {
        for (int i = 0; i < RING_SEGMENTS; i++) {
            double a = i * Math.PI * 2 / RING_SEGMENTS;
            double b = (i + 1) * Math.PI * 2 / RING_SEGMENTS;
            quad(pose, buffer, around(center, a, inner), around(center, b, inner), around(center, b, outer),
                    around(center, a, outer), color, color, color, color);
        }
    }

    private static Vec3 around(Vec3 center, double angle, double radius) {
        return center.add(Math.sin(angle) * radius, 0, Math.cos(angle) * radius);
    }

    /** First person: mga guhit ng bilis sa gilid ng tingin (+Z ang harap); bakante ang gitna para kita ang target. */
    static void rush(PoseStack.Pose pose, VertexConsumer buffer, float time, RandomSource random) {
        float alpha = Mth.clamp(1 - time / 7, 0, 1);
        for (int i = 0; i < 34; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = 1.3 + random.nextDouble() * 1.4;
            double near = 1.6 + random.nextDouble() * 1.5 + time * 0.5;
            Vec3 a = new Vec3(Math.cos(angle) * radius, Math.sin(angle) * radius, near);
            Vec3 b = a.add(0, 0, 2 + random.nextDouble() * 2);
            beam(pose, buffer, a, b, 0.03F, 0, argb(i % 4 == 0 ? CORE : YELLOW, alpha), argb(GOLD, 0));
        }
    }
}
