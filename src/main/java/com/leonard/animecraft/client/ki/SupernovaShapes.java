package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.SupernovaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Mga hugis ng Supernova (RenderTypes.debugQuads): araw na may kumukulong lava, solar flare, at pader ng apoy. */
final class SupernovaShapes {
    private static final int WHITE = 0xFFFFFF;
    private static final int CREAM = 0xFFF3B8;
    private static final int GOLD = 0xFFC02E;
    private static final int ORANGE = 0xFF7A12;
    private static final int RED = 0xD52A08;
    private static final int DARK = 0x7A1204;
    /** Mula sa malamig na bitak hanggang sa pinakamainit. */
    private static final int[] HEAT = {DARK, RED, ORANGE, GOLD, CREAM};
    private static final int ROWS = 36;
    private static final int COLUMNS = 72;
    private static final Vec3 X = new Vec3(1, 0, 0);
    private static final Vec3 Z = new Vec3(0, 0, 1);

    private SupernovaShapes() {
    }

    static void sun(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 camera, float radius, float time) {
        surface(pose, buffer, center, radius, time, 1, 0.52F);
        corona(pose, buffer, center, camera, radius, time);
        flares(pose, buffer, center, radius, time);
    }

    /** Balat ng araw: 3D noise ang kulay, kaya walang dugtungan at kumukulo habang umiikot. */
    private static void surface(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, float time, float alpha, float heat) {
        Vec3[][] points = new Vec3[ROWS + 1][COLUMNS + 1];
        int[][] colors = new int[ROWS + 1][COLUMNS + 1];
        for (int i = 0; i <= ROWS; i++) {
            double latitude = Math.PI * i / ROWS - Math.PI / 2;
            for (int j = 0; j <= COLUMNS; j++) {
                double longitude = Math.PI * 2 * (j % COLUMNS) / COLUMNS + time * 0.012;
                double flat = Math.cos(latitude);
                Vec3 normal = new Vec3(Math.cos(longitude) * flat, Math.sin(latitude), Math.sin(longitude) * flat);
                points[i][j] = center.add(normal.scale(radius));
                // Umiikot ang balat pero hindi ang noise, kaya parang dumadaloy ang lava.
                colors[i][j] = argb(heat(heat + boil(normal, time)), alpha);
            }
        }
        for (int i = 0; i < ROWS; i++) {
            for (int j = 0; j < COLUMNS; j++) {
                quad(pose, buffer, points[i][j], points[i][j + 1], points[i + 1][j + 1], points[i + 1][j],
                        colors[i][j], colors[i][j + 1], colors[i + 1][j + 1], colors[i + 1][j]);
            }
        }
    }

    /** -0.6 hanggang 0.6: malalaking batik, saka manipis na ugat ng apoy. */
    private static float boil(Vec3 at, float time) {
        float large = noise(at.x * 2.6 + 9, at.y * 2.6 + time * 0.018, at.z * 2.6 + 5);
        float veins = 1 - Math.abs(noise(at.x * 5.5 + 31, at.y * 5.5 - time * 0.03, at.z * 5.5 + 17) * 2 - 1);
        return (large - 0.5F) * 0.7F + (veins * veins * veins - 0.3F) * 0.75F;
    }

    private static int heat(float value) {
        float at = Mth.clamp(value, 0, 0.999F) * (HEAT.length - 1);
        int index = (int) at;
        return mix(HEAT[index], HEAT[index + 1], at - index);
    }

    private static int mix(int from, int to, float t) {
        return (int) Mth.lerp(t, from >> 16 & 255, to >> 16 & 255) << 16 | (int) Mth.lerp(t, from >> 8 & 255, to >> 8 & 255) << 8
                | (int) Mth.lerp(t, from & 255, to & 255);
    }

    private static float noise(double x, double y, double z) {
        int ix = Mth.floor(x);
        int iy = Mth.floor(y);
        int iz = Mth.floor(z);
        float fx = smooth((float) (x - ix));
        float fy = smooth((float) (y - iy));
        float fz = smooth((float) (z - iz));
        return Mth.lerp(fz, Mth.lerp(fy, Mth.lerp(fx, hash(ix, iy, iz), hash(ix + 1, iy, iz)),
                        Mth.lerp(fx, hash(ix, iy + 1, iz), hash(ix + 1, iy + 1, iz))),
                Mth.lerp(fy, Mth.lerp(fx, hash(ix, iy, iz + 1), hash(ix + 1, iy, iz + 1)),
                        Mth.lerp(fx, hash(ix, iy + 1, iz + 1), hash(ix + 1, iy + 1, iz + 1))));
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    private static float hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ h >>> 13) * 1103515245;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535.0F;
    }

    /** Liyab sa gilid, laging nakaharap sa camera; nakasunod sa totoong gilid ng bola kahit malapit ang tumitingin. */
    private static void corona(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 camera, float radius, float time) {
        Vec3 toward = camera.subtract(center);
        double distance = Math.max(toward.length(), radius * 1.05);
        double edge = radius * distance / Math.sqrt(distance * distance - radius * radius);
        Vec3 normal = toward.normalize();
        Vec3 u = side(normal);
        Vec3 v = normal.cross(u);
        int segments = 72;
        double[] tongues = new double[segments];
        for (int i = 0; i < segments; i++) {
            double angle = Math.PI * 2 * i / segments;
            float flame = noise(Math.cos(angle) * 5 + 40, Math.sin(angle) * 5 + 40, time * 0.09);
            tongues[i] = edge * (1.12 + 0.55 * flame * flame);
        }
        for (int i = 0; i < segments; i++) {
            int next = (i + 1) % segments;
            double a = Math.PI * 2 * i / segments;
            double b = Math.PI * 2 * (i + 1) / segments;
            strip(pose, buffer, center, u, v, a, b, edge * 0.97, edge * 0.97, tongues[i], tongues[next], argb(GOLD, 0.9F), argb(RED, 0));
            strip(pose, buffer, center, u, v, a, b, edge * 0.97, edge * 0.97, edge * 2.1, edge * 2.1, argb(ORANGE, 0.38F), argb(ORANGE, 0));
        }
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 u, Vec3 v, double a, double b,
                              double innerA, double innerB, double outerA, double outerB, int inner, int outer) {
        quad(pose, buffer, around(center, u, v, innerA, a), around(center, u, v, innerB, b),
                around(center, u, v, outerB, b), around(center, u, v, outerA, a), inner, inner, outer, outer);
    }

    /** Mga arko ng apoy na umaangat sa balat ng araw at bumabalik. */
    private static void flares(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, float time) {
        for (int i = 0; i < 9; i++) {
            float cycle = time / (26 + i % 4 * 7) + i * 0.37F;
            float life = cycle - Mth.floor(cycle);
            RandomSource random = RandomSource.create(i * 7919L + Mth.floor(cycle) * 104729L);
            Vec3 from = direction(random);
            Vec3 to = from.add(direction(random).scale(0.55)).normalize();
            double height = (0.25 + 0.4 * random.nextDouble()) * Mth.sin(life * Mth.PI);
            float alpha = Mth.sin(life * Mth.PI);
            Vec3 previous = null;
            for (int s = 0; s <= 12; s++) {
                double t = s / 12.0;
                Vec3 point = center.add(from.lerp(to, t).normalize().scale(radius * (0.98 + height * Math.sin(t * Math.PI))));
                if (previous != null) {
                    // Makapal sa ugat, manipis at mas pula sa tuktok.
                    float a = flareWidth(s - 1);
                    float b = flareWidth(s);
                    beam(pose, buffer, previous, point, radius * 0.04F * a, radius * 0.04F * b, argb(RED, alpha * 0.4F * a), argb(RED, alpha * 0.4F * b));
                    beam(pose, buffer, previous, point, radius * 0.013F * a, radius * 0.013F * b, argb(GOLD, alpha * a), argb(GOLD, alpha * b));
                }
                previous = point;
            }
        }
    }

    private static float flareWidth(int step) {
        return 1 - 0.7F * Mth.sin(step / 12.0F * Mth.PI);
    }

    /** Mga guhit ng init na hinihigop ng lumalaking araw. */
    static void gather(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, float progress, float time) {
        int count = 16 + (int) (40 * progress);
        for (int i = 0; i < count; i++) {
            float cycle = time / (14 + i % 5 * 3) + i * 0.618F;
            float t = cycle - Mth.floor(cycle);
            RandomSource random = RandomSource.create(i * 6151L + Mth.floor(cycle) * 104729L);
            Vec3 out = direction(random);
            double start = radius * 1.2 + 4 + random.nextDouble() * 8;
            double head = Mth.lerp(t * t, start, radius);
            double tail = Mth.lerp(Math.max(0, t * t - 0.12), start, radius);
            float alpha = Math.min(1, t * 3) * 0.8F;
            beam(pose, buffer, center.add(out.scale(tail)), center.add(out.scale(head)), 0, 0.05F + 0.05F * progress, argb(RED, 0), argb(GOLD, alpha));
        }
    }

    /** @param front layo ng apoy; kasabay ito ng paglaki ng hukay */
    static void burst(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float front, float fade, float time) {
        // Puting kislap na lumalamon sa lahat sa unang mga sandali.
        float flash = Mth.clamp(1 - time / 14, 0, 1);
        if (flash > 0) {
            surface(pose, buffer, Vec3.ZERO, 10 + 50 * JutsuShapes.ease(time / 8), time, flash, 1.6F);
        }
        // Ang puso ng sabog: araw na lumalaki habang numinipis.
        float core = fade * Mth.clamp(1.2F - time / 75, 0, 1);
        if (core > 0) {
            surface(pose, buffer, Vec3.ZERO, 6 + 30 * JutsuShapes.ease(time / 45), time * 2, core, 0.7F);
        }
        if (front < 1 || fade <= 0) {
            return;
        }
        wall(pose, buffer, front, 7 + front * 0.16F, time, fade);
        ring(pose, buffer, front * 0.55, front, 1.2, argb(RED, 0), argb(ORANGE, 0.55F * fade));
        ring(pose, buffer, front, front * 1.12, 2, argb(CREAM, 0.8F * fade), argb(GOLD, 0));
        // Alon ng hangin sa langit, nauuna sa apoy.
        float shock = Mth.clamp(1 - time / 45, 0, 1);
        if (shock > 0) {
            ring(pose, buffer, time * 3.2, time * 3.2 + 14, 26, argb(CREAM, 0), argb(CREAM, 0.6F * shock));
        }
        pillar(pose, buffer, 5 + front * 0.07F, fade * Mth.clamp(1.3F - time / 90, 0, 1));
    }

    /** Gumugulong na pader ng apoy sa unahan ng sabog. */
    private static void wall(PoseStack.Pose pose, VertexConsumer buffer, float radius, float height, float time, float alpha) {
        int segments = 120;
        int layers = 5;
        for (int i = 0; i < segments; i++) {
            double a = Math.PI * 2 * i / segments;
            double b = Math.PI * 2 * (i + 1) / segments;
            for (int layer = 0; layer < layers; layer++) {
                float low = (float) layer / layers;
                float high = (float) (layer + 1) / layers;
                quad(pose, buffer, flame(radius, height, a, low, time), flame(radius, height, b, low, time),
                        flame(radius, height, b, high, time), flame(radius, height, a, high, time),
                        flameColor(radius, a, low, time, alpha), flameColor(radius, b, low, time, alpha),
                        flameColor(radius, b, high, time, alpha), flameColor(radius, a, high, time, alpha));
            }
        }
    }

    private static Vec3 flame(float radius, float height, double angle, float up, float time) {
        float tall = 0.55F + 0.9F * noise(Math.cos(angle) * radius * 0.16, time * 0.08, Math.sin(angle) * radius * 0.16);
        double out = radius * (1 - 0.1 * up * up); // nakakulot papasok ang tuktok
        return new Vec3(Math.cos(angle) * out, -4 + (height * tall + 4) * up, Math.sin(angle) * out);
    }

    private static int flameColor(float radius, double angle, float up, float time, float alpha) {
        float lick = noise(Math.cos(angle) * radius * 0.3, up * 4 - time * 0.2, Math.sin(angle) * radius * 0.3);
        return argb(heat(1.05F - up * 0.95F + (lick - 0.5F) * 0.7F), alpha * (1 - up * up) * (0.65F + 0.35F * lick));
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer buffer, double inner, double outer, double y, int from, int to) {
        Vec3 center = new Vec3(0, y, 0);
        for (int i = 0; i < 96; i++) {
            strip(pose, buffer, center, X, Z, Math.PI * 2 * i / 96, Math.PI * 2 * (i + 1) / 96, inner, inner, outer, outer, from, to);
        }
    }

    /** Haligi ng liwanag hanggang langit. */
    private static void pillar(PoseStack.Pose pose, VertexConsumer buffer, float radius, float alpha) {
        if (alpha <= 0) {
            return;
        }
        Vec3 top = new Vec3(0, 180, 0);
        int[] colors = {WHITE, CREAM, GOLD, GOLD, ORANGE, ORANGE};
        for (int layer = 0; layer < colors.length; layer++) {
            double wide = radius * (0.6 + layer * 0.4);
            int bottom = argb(colors[layer], alpha * (0.6F - layer * 0.09F));
            int clear = argb(colors[layer], 0);
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24;
                double b = Math.PI * 2 * (i + 1) / 24;
                quad(pose, buffer, around(Vec3.ZERO, X, Z, wide, a), around(Vec3.ZERO, X, Z, wide, b),
                        around(top, X, Z, wide, b), around(top, X, Z, wide, a), bottom, bottom, clear, clear);
            }
        }
    }

    private static Vec3 side(Vec3 normal) {
        return normal.cross(Math.abs(normal.y) > 0.95 ? X : new Vec3(0, 1, 0)).normalize();
    }

    private static Vec3 around(Vec3 center, Vec3 u, Vec3 v, double radius, double angle) {
        return center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
    }

    private static Vec3 direction(RandomSource random) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
    }
}
