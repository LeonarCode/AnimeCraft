package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.SpiritBombEntity;
import com.leonard.animecraft.entity.TurtleWaveEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Mga hugis ng ki (RenderTypes.debugQuads): bola, sinag, at pagsabog ng liwanag. */
final class KiShapes {
    private static final int WHITE = 0xFFFFFF;
    private static final int PALE = 0xC4ECFF;
    private static final int SKY = 0x62BCFF;
    private static final int BLUE = 0x2C7DF5;

    /** Mula gitna palabas: puting puso, asul na gilid, at liwanag na kumakalat sa paligid. */
    private static final float[] BALL_STOPS = {0, 0.5F, 0.78F, 0.95F, 1.02F, 1.6F};
    private static final int[] BALL_COLORS = {WHITE, WHITE, PALE, SKY, BLUE, BLUE};
    private static final float[] BALL_ALPHA = {1, 1, 1, 0.95F, 0.42F, 0};

    private KiShapes() {
    }

    /** Bolang laging nakaharap sa camera, kaya makinis ang bilog at may totoong kinang sa gilid. */
    static void ball(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 camera, float radius, float time, float alpha) {
        disc(pose, buffer, center, camera, radius * (1 + 0.03F * Mth.sin(time * 1.9F)), alpha);
        JutsuShapes.strands(pose, buffer, center, radius * 0.8F, radius * 1.0F, 9, time, 0.3F, 0.045F, alpha * 0.8F, 77);
        RandomSource random = RandomSource.create((long) (time / 2) * 911L);
        for (int i = 0; i < 4; i++) {
            Vec3 from = direction(random).scale(radius * 0.95);
            Vec3 to = from.add(direction(random).scale(radius * 0.7));
            JutsuShapes.bolt(pose, buffer, center.add(from), center.add(to), radius * 0.08, Math.min(0.045F, radius * 0.022F), alpha * 0.9F, random);
        }
    }

    private static void disc(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 camera, float radius, float alpha) {
        Vec3 normal = camera.subtract(center).normalize();
        Vec3 u = side(normal);
        Vec3 v = normal.cross(u);
        int segments = 36;
        for (int ring = 0; ring + 1 < BALL_STOPS.length; ring++) {
            int inner = argb(BALL_COLORS[ring], BALL_ALPHA[ring] * alpha);
            int outer = argb(BALL_COLORS[ring + 1], BALL_ALPHA[ring + 1] * alpha);
            double a = BALL_STOPS[ring] * radius;
            double b = BALL_STOPS[ring + 1] * radius;
            for (int i = 0; i < segments; i++) {
                double from = Math.PI * 2 * i / segments;
                double to = Math.PI * 2 * (i + 1) / segments;
                quad(pose, buffer, around(center, u, v, a, from), around(center, u, v, a, to),
                        around(center, u, v, b, to), around(center, u, v, b, from), inner, inner, outer, outer);
            }
        }
    }

    private static Vec3 side(Vec3 normal) {
        return normal.cross(Math.abs(normal.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
    }

    private static Vec3 around(Vec3 center, Vec3 u, Vec3 v, double radius, double angle) {
        return center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
    }

    private static Vec3 direction(RandomSource random) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
    }

    /** Mga sinag ng liwanag na sumisingit palabas ng iniipong bola. */
    static void rays(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float length, float time, float alpha) {
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 12; i++) {
            Vec3 axis = direction(random);
            Vec3 u = side(axis);
            double angle = time * 0.09 + random.nextDouble() * 6;
            Vec3 out = around(Vec3.ZERO, u, axis.cross(u), 1, angle);
            float flicker = 0.55F + 0.45F * Mth.sin(time * 0.7F + i * 2.1F);
            beam(pose, buffer, center, center.add(out.scale(length * flicker)), length * 0.015F, length * 0.055F,
                    argb(WHITE, alpha * 0.7F * flicker), argb(SKY, 0));
        }
    }

    // --- Turtle Wave ---

    /** @param width 1 = buo; lumiliit habang nauubos ang sinag */
    static void wave(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 direction, Vec3 camera, float length,
                     float radius, float width, float time) {
        Vec3 u = side(direction);
        Vec3 v = direction.cross(u);
        tube(pose, buffer, start, direction, u, v, length, radius, 0.64F * width, time, argb(WHITE, 1));
        tube(pose, buffer, start, direction, u, v, length, radius, 0.82F * width, time, argb(PALE, 0.32F * width));
        tube(pose, buffer, start, direction, u, v, length, radius, width, time, argb(BLUE, 0.22F * width));
        for (int helix = 0; helix < 3; helix++) {
            Vec3 previous = null;
            for (double at = 0.8; at <= length; at += 0.35) {
                Vec3 point = around(start.add(direction.scale(at)), u, v, waveRadius(at, radius, time) * 1.12 * width,
                        at * 0.75 - time * 1.2 + helix * Math.PI * 2 / 3);
                if (previous != null) {
                    float thick = 0.018F * radius * width;
                    beam(pose, buffer, previous, point, thick, thick, argb(PALE, 0.85F * width), argb(PALE, 0.85F * width));
                }
                previous = point;
            }
        }
        // Mga alon ng hangin na tumatakbo sa kahabaan ng sinag.
        for (double at = 3 + time * 1.6 % 8; at < length; at += 8) {
            double inner = waveRadius(at, radius, time) * width;
            Vec3 center = start.add(direction.scale(at));
            for (int i = 0; i < 28; i++) {
                double a = Math.PI * 2 * i / 28;
                double b = Math.PI * 2 * (i + 1) / 28;
                int from = argb(PALE, 0.6F * width);
                int to = argb(SKY, 0);
                quad(pose, buffer, around(center, u, v, inner, a), around(center, u, v, inner, b),
                        around(center, u, v, inner * 1.5, b), around(center, u, v, inner * 1.5, a), from, from, to, to);
            }
        }
        // Maliit pa ang dulo paglabas sa palad.
        float tip = Math.min(radius * 1.35F, 0.3F + length * 0.1F);
        disc(pose, buffer, start.add(direction.scale(length)), camera, tip * width, width);
    }

    private static double waveRadius(double at, float radius, float time) {
        return TurtleWaveEntity.radiusAt(at, radius) * (0.8 + 0.05 * Math.sin(at * 1.4 - time * 2.6));
    }

    private static void tube(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 direction, Vec3 u, Vec3 v,
                             float length, float radius, float scale, float time, int color) {
        int sides = 14;
        for (double at = 0; at < length; at += 1.25) {
            double end = Math.min(length, at + 1.25);
            double ra = waveRadius(at, radius, time) * scale;
            double rb = waveRadius(end, radius, time) * scale;
            Vec3 from = start.add(direction.scale(at));
            Vec3 to = start.add(direction.scale(end));
            for (int i = 0; i < sides; i++) {
                double a = Math.PI * 2 * i / sides;
                double b = Math.PI * 2 * (i + 1) / sides;
                quad(pose, buffer, around(from, u, v, ra, a), around(from, u, v, ra, b), around(to, u, v, rb, b), around(to, u, v, rb, a),
                        color, color, color, color);
            }
        }
    }

    static void waveBlast(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 camera, float power, float time) {
        float alpha = Mth.clamp(1 - time / TurtleWaveEntity.FADE_TICKS, 0, 1);
        float size = power * (2 + 5 * JutsuShapes.ease(time / 6));
        disc(pose, buffer, center, camera, size * 0.75F, alpha);
        sphere(pose, buffer, center, size, argb(SKY, alpha * 0.3F));
        rays(pose, buffer, center, size * 2, time, alpha);
    }

    // --- Spirit Bomb ---

    /** Enerhiya ng lupa, halaman at hangin: mga patak ng liwanag na umaakyat papunta sa bola. */
    static void wisps(PoseStack.Pose pose, VertexConsumer buffer, Vec3 feet, Vec3 ball, float radius, float progress, float time) {
        int count = 24 + (int) (70 * progress);
        for (int i = 0; i < count; i++) {
            float period = 34 + i % 5 * 6;
            float cycle = time / period + i * 0.618F;
            float t = cycle - Mth.floor(cycle);
            RandomSource random = RandomSource.create(i * 7919L + Mth.floor(cycle) * 104729L);
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 7 + random.nextDouble() * 20;
            Vec3 from = feet.add(Math.cos(angle) * distance, random.nextDouble() * 2, Math.sin(angle) * distance);
            Vec3 bend = from.add(0, 5 + random.nextDouble() * 8, 0);
            float alpha = Mth.clamp(time / 12, 0, 1) * Math.min(1, t * 5);
            Vec3 previous = null;
            for (int s = 0; s <= 8; s++) { // buntot na papanipis
                float at = Math.max(0, t * t - s * 0.02F);
                Vec3 point = from.lerp(bend, at).lerp(bend.lerp(ball, at), at);
                if (previous != null) {
                    float fade = 1 - s / 8.0F;
                    beam(pose, buffer, previous, point, 0.045F * (fade + 0.15F), 0.045F * fade,
                            argb(i % 3 == 0 ? WHITE : PALE, alpha * (fade + 0.2F)), argb(SKY, alpha * fade));
                }
                previous = point;
            }
        }
        // Mga bilog na hinihigop papasok sa bola.
        for (int i = 0; i < 2; i++) {
            float t = (time / 22 + i * 0.5F) % 1;
            double outer = radius * (2.3 - 1.3 * t);
            for (int k = 0; k < 40; k++) {
                double a = Math.PI * 2 * k / 40;
                double b = Math.PI * 2 * (k + 1) / 40;
                Vec3 u = new Vec3(1, i == 0 ? 0.35 : -0.35, 0).normalize();
                Vec3 v = new Vec3(0, 0, 1);
                int color = argb(PALE, 0.5F * t * progress);
                int clear = argb(SKY, 0);
                quad(pose, buffer, around(ball, u, v, outer, a), around(ball, u, v, outer, b),
                        around(ball, u, v, outer * 1.12, b), around(ball, u, v, outer * 1.12, a), color, color, clear, clear);
            }
        }
    }

    /** Liwanag na lumalamon palabas, kasabay ng paglaki ng hukay. */
    static void burst(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float time) {
        float grown = Mth.clamp(time / SpiritBombEntity.BURST_TICKS, 0, 1);
        float size = Math.max(SpiritBombEntity.RADIUS, (SpiritBombEntity.DESTROY_RADIUS + 2) * (float) Math.cbrt(grown));
        float alpha = Mth.clamp((SpiritBombEntity.BURST_TICKS + SpiritBombEntity.LINGER_TICKS - time) / SpiritBombEntity.LINGER_TICKS, 0, 1);
        disc(pose, buffer, Vec3.ZERO, camera, size * 0.55F, alpha);
        sphere(pose, buffer, Vec3.ZERO, size * 0.82F, argb(PALE, alpha * 0.3F));
        sphere(pose, buffer, Vec3.ZERO, size, argb(SKY, alpha * 0.32F));
        JutsuShapes.strands(pose, buffer, Vec3.ZERO, size * 0.85F, size * 1.02F, 26, time, 0.12F, 0.018F, alpha * 0.9F, 19);
        rays(pose, buffer, Vec3.ZERO, size * 1.9F, time, alpha);
        // Haliging liwanag hanggang langit.
        Vec3 up = new Vec3(0, 1, 0);
        for (int layer = 0; layer < 3; layer++) {
            float radius = size * (0.12F + layer * 0.09F);
            int bottom = argb(layer == 0 ? WHITE : layer == 1 ? PALE : SKY, alpha * (0.75F - layer * 0.25F));
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20;
                double b = Math.PI * 2 * (i + 1) / 20;
                Vec3 x = new Vec3(1, 0, 0);
                Vec3 z = new Vec3(0, 0, 1);
                quad(pose, buffer, around(Vec3.ZERO, x, z, radius, a), around(Vec3.ZERO, x, z, radius, b),
                        around(up.scale(90), x, z, radius, b), around(up.scale(90), x, z, radius, a), bottom, bottom, bottom & 0xFFFFFF, bottom & 0xFFFFFF);
            }
        }
        // Alon ng hangin sa lupa.
        double ring = size * (1.1 + time * 0.012);
        for (int i = 0; i < 48; i++) {
            double a = Math.PI * 2 * i / 48;
            double b = Math.PI * 2 * (i + 1) / 48;
            Vec3 x = new Vec3(1, 0, 0);
            Vec3 z = new Vec3(0, 0, 1);
            Vec3 center = new Vec3(0, 1.5, 0);
            int color = argb(WHITE, alpha * 0.55F);
            quad(pose, buffer, around(center, x, z, ring * 0.85, a), around(center, x, z, ring * 0.85, b),
                    around(center, x, z, ring * 1.15, b), around(center, x, z, ring * 1.15, a), color, color, argb(SKY, 0), argb(SKY, 0));
        }
    }

    private static void sphere(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, int color) {
        int rows = 16;
        int columns = 32;
        for (int i = 0; i < rows; i++) {
            double a = Math.PI * i / rows - Math.PI / 2;
            double b = Math.PI * (i + 1) / rows - Math.PI / 2;
            for (int j = 0; j < columns; j++) {
                double c = Math.PI * 2 * j / columns;
                double d = Math.PI * 2 * (j + 1) / columns;
                quad(pose, buffer, point(center, radius, a, c), point(center, radius, a, d), point(center, radius, b, d),
                        point(center, radius, b, c), color, color, color, color);
            }
        }
    }

    private static Vec3 point(Vec3 center, double radius, double latitude, double longitude) {
        double flat = Math.cos(latitude) * radius;
        return center.add(Math.cos(longitude) * flat, Math.sin(latitude) * radius, Math.sin(longitude) * flat);
    }
}
