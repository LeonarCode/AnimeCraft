package com.leonard.animecraft.client.eye;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.client.ki.RepulsionShapes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Mga hugis ng Kamui, Gravity Tomb at Shadowflame. Lahat ay debugQuads maliban sa flame na may sariling texture. */
final class EyeShapes {
    /** Ang mismong soul fire ng mod: hindi binabago ang kulay ng apoy. */
    static final Identifier FLAME = Identifier.withDefaultNamespace("textures/block/soul_fire_0.png");
    private static final int FLAME_FRAMES = 4;
    private static final int WHITE = 0xFFFFFF;
    private static final int INK = 0x07070E;
    private static final int STEEL = 0xA9BCD0;
    private static final int VIOLET = 0x8A4DE0;
    private static final int FLAME_DARK = 0x1C0026;
    private static final int FLAME_EDGE = 0x6E1496;
    private static final int FLAME_TIP = 0xC88CE6;

    private EyeShapes() {
    }

    // --- Kamui ---

    /** Spiral ng pinilipit na espasyo na nakaharap sa camera (facing = mula gitna papunta sa camera). */
    static void vortex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 facing, float radius, float time, float alpha) {
        if (radius < 0.03F) {
            return;
        }
        Vec3 u = facing.cross(Math.abs(facing.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 v = facing.cross(u);
        int rings = 22;
        int cells = 48;
        for (int i = 0; i < rings; i++) {
            double near = (double) i / rings;
            double far = (double) (i + 1) / rings;
            for (int j = 0; j < cells; j++) {
                boolean dark = j / 4 % 2 == 0;
                int color = dark ? INK : STEEL;
                float a = alpha * edge(near) * (dark ? 0.94F : 0.62F);
                float b = alpha * edge(far) * (dark ? 0.94F : 0.62F);
                quad(pose, buffer, swirl(center, u, v, radius, near, j, cells, time), swirl(center, u, v, radius, near, j + 1, cells, time),
                        swirl(center, u, v, radius, far, j + 1, cells, time), swirl(center, u, v, radius, far, j, cells, time),
                        argb(color, a), argb(color, a), argb(color, b), argb(color, b));
            }
        }
        // Mga guhit ng hinihigop na hangin.
        RandomSource random = RandomSource.create(31);
        Vec3 front = center.add(facing.scale(0.05));
        for (int i = 0; i < 26; i++) {
            double phase = 1 - Mth.frac(random.nextFloat() + time * 0.07F);
            double base = random.nextDouble() * Math.PI * 2;
            Vec3 previous = null;
            for (int s = 0; s <= 6; s++) {
                double r = phase * 1.25 + s * 0.05;
                double angle = base + twist(r) - time * 0.35;
                Vec3 point = front.add(u.scale(Math.cos(angle) * r * radius)).add(v.scale(Math.sin(angle) * r * radius));
                if (previous != null) {
                    beam(pose, buffer, previous, point, 0.012F * radius, 0.012F * radius, argb(WHITE, alpha * 0.55F * (1 - s / 7F)), argb(WHITE, alpha * 0.55F * (1 - (s + 1) / 7F)));
                }
                previous = point;
            }
        }
    }

    private static float edge(double r) {
        return (float) Mth.clamp((1 - r) * 3.2, 0, 1);
    }

    private static double twist(double r) {
        return -2.6 * Math.log(Math.max(r, 0.04));
    }

    private static Vec3 swirl(Vec3 center, Vec3 u, Vec3 v, float radius, double r, int cell, int cells, float time) {
        double angle = Math.PI * 2 * cell / cells + twist(r) - time * 0.35;
        return center.add(u.scale(Math.cos(angle) * r * radius)).add(v.scale(Math.sin(angle) * r * radius));
    }

    /** Pagsara: kislap at manipis na bilog na biglang lumalaki. */
    static void collapse(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float size, float t) {
        float alpha = 1 - t;
        JutsuShapes.sphere(pose, buffer, Vec3.ZERO, size * 0.16F * alpha, argb(WHITE, alpha));
        RepulsionShapes.shell(pose, buffer, Vec3.ZERO, camera, size * (0.2F + 1.3F * t), alpha * 0.8F, STEEL);
    }

    // --- Gravity Tomb ---

    /** Itim na bola na may lilang gilid at mga umiikot na hibla ng grabidad. */
    static void orb(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, Vec3 camera, float radius, float time) {
        JutsuShapes.sphere(pose, buffer, at, radius, argb(INK, 1));
        RepulsionShapes.shell(pose, buffer, at, camera, radius * 1.35F, 0.95F, VIOLET);
        RandomSource random = RandomSource.create(53);
        for (int i = 0; i < 14; i++) {
            Vec3 axis = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 u = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            Vec3 v = axis.cross(u);
            double r = radius * (1.25 + random.nextDouble() * 0.6);
            double start = random.nextDouble() * 6.28 + time * (0.35 + random.nextDouble() * 0.3);
            Vec3 previous = null;
            for (int s = 0; s <= 8; s++) {
                double angle = start + s * 0.22;
                Vec3 point = at.add(u.scale(Math.cos(angle) * r)).add(v.scale(Math.sin(angle) * r));
                if (previous != null) {
                    float width = radius * 0.05F * s / 8;
                    beam(pose, buffer, previous, point, width, width, argb(i % 3 == 0 ? INK : VIOLET, s / 8F), argb(i % 3 == 0 ? INK : VIOLET, s / 8F));
                }
                previous = point;
            }
        }
    }

    /** Hatak ng grabidad: mga guhit mula sa lupa paakyat sa bola. */
    static void pull(PoseStack.Pose pose, VertexConsumer buffer, Vec3 ground, float reach, float inner, float time, float alpha) {
        RandomSource random = RandomSource.create(71);
        for (int i = 0; i < 60; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double flat = Math.sqrt(random.nextDouble()) * reach;
            Vec3 from = ground.add(Math.cos(angle) * flat, 0, Math.sin(angle) * flat);
            Vec3 to = from.normalize().scale(inner);
            float phase = Mth.frac(random.nextFloat() + time * 0.045F);
            float fade = Mth.sin(phase * Mth.PI) * alpha;
            Vec3 a = from.lerp(to, phase * phase);
            Vec3 b = from.lerp(to, Math.min(1, phase * phase + 0.1));
            beam(pose, buffer, a, b, 0, 0.05F, argb(VIOLET, 0), argb(i % 2 == 0 ? VIOLET : WHITE, fade * 0.7F));
        }
    }

    /** Alon na kumakalat sa paligid ng buwan kapag nagsara. */
    static void seal(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float radius, float t) {
        float alpha = 1 - t;
        RepulsionShapes.shell(pose, buffer, Vec3.ZERO, camera, radius * (1.05F + 0.9F * t), alpha, VIOLET);
        double ring = radius * (1.1 + 1.8 * t);
        for (int i = 0; i < 64; i++) {
            Vec3 a = new Vec3(Math.cos(Math.PI * 2 * i / 64), 0, Math.sin(Math.PI * 2 * i / 64));
            Vec3 b = new Vec3(Math.cos(Math.PI * 2 * (i + 1) / 64), 0, Math.sin(Math.PI * 2 * (i + 1) / 64));
            quad(pose, buffer, a.scale(ring * 0.8), b.scale(ring * 0.8), b.scale(ring), a.scale(ring),
                    argb(VIOLET, 0), argb(VIOLET, 0), argb(WHITE, alpha * 0.8F), argb(WHITE, alpha * 0.8F));
        }
    }

    // --- Shadowflame ---

    /** Isang dahon ng apoy na nakatayo; ang texture ang may kulay. */
    private static void flame(PoseStack.Pose pose, VertexConsumer buffer, Vec3 foot, Vec3 side, Vec3 up, int frame) {
        float top = (float) Math.floorMod(frame, FLAME_FRAMES) / FLAME_FRAMES;
        float bottom = top + 1F / FLAME_FRAMES;
        vertex(pose, buffer, foot.subtract(side), 0, bottom);
        vertex(pose, buffer, foot.add(side), 1, bottom);
        vertex(pose, buffer, foot.add(side).add(up), 1, top);
        vertex(pose, buffer, foot.subtract(side).add(up), 0, top);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float u, float v) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(0xFFFFFFFF).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    /** Apoy na bumabalot sa buong katawan at lumalampas sa ulo. */
    static void bodyFlames(PoseStack.Pose pose, VertexConsumer buffer, float width, float height, float time) {
        double size = Mth.clamp(width * 0.95, 0.55, 3);
        int rows = Math.max(1, Mth.ceil(height * 1.05 / (size * 0.8)));
        for (int row = 0; row < rows; row++) {
            double taper = 1 - 0.35 * row / rows;
            for (int i = 0; i < 6; i++) {
                double angle = Math.PI * 2 * i / 6 + row * 0.5;
                Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 side = new Vec3(-out.z, 0, out.x).scale(size * 0.5 * taper);
                double sway = Math.sin(time * 0.5 + i * 2.1 + row) * 0.12;
                Vec3 up = new Vec3(-out.x * 0.25 + sway, size * (1.2 + 0.25 * Math.sin(time * 0.7 + i * 1.7)), -out.z * 0.25);
                flame(pose, buffer, out.scale(width * 0.56 * taper).add(0, row * size * 0.8 - 0.05, 0), side, up, (int) (time * 0.8F) + i * 3 + row);
            }
        }
    }

    /** Haligi ng apoy at singsing na gumagapang palabas. */
    static void pillarFlames(PoseStack.Pose pose, VertexConsumer buffer, float size, float time, float grow, float fade) {
        double tall = (2.6 + size * 2.4) * grow * fade;
        for (int i = 0; i < 9; i++) {
            double angle = i * 0.698 + time * 0.12;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 side = new Vec3(-out.z, 0, out.x).scale(size * (0.55 + 0.1 * (i % 3)));
            double reach = size * (0.25 + 0.2 * (i % 3));
            flame(pose, buffer, out.scale(reach), side, new Vec3(-out.x * 0.3, tall * (0.7 + 0.15 * (i % 3)), -out.z * 0.3), (int) time + i);
        }
        double ring = (0.6 + 2.6 * JutsuShapes.ease(time / 9)) * Math.max(1, size * 0.8);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2 * i / 16;
            Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 side = new Vec3(-out.z, 0, out.x).scale(0.62);
            flame(pose, buffer, out.scale(ring), side, new Vec3(out.x * 0.2, (0.9 + 0.35 * (i % 2)) * grow * fade, out.z * 0.2), (int) time + i * 5);
        }
    }

    /** Kislap ng titig, alon sa lupa, at mga baga na umaakyat. */
    static void burst(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float size, float time, float fade) {
        Vec3 middle = new Vec3(0, size, 0);
        float flash = Mth.clamp(1 - time / 6, 0, 1);
        JutsuShapes.sphere(pose, buffer, middle, size * (0.4F + time * 0.25F), argb(FLAME_DARK, flash));
        RepulsionShapes.shell(pose, buffer, middle, camera, size * (0.7F + time * 0.45F), flash, FLAME_TIP);
        double ring = size * (1 + time * 0.45);
        float wave = Mth.clamp(1 - time / 11, 0, 1);
        for (int i = 0; i < 48; i++) {
            Vec3 a = new Vec3(Math.cos(Math.PI * 2 * i / 48), 0, Math.sin(Math.PI * 2 * i / 48));
            Vec3 b = new Vec3(Math.cos(Math.PI * 2 * (i + 1) / 48), 0, Math.sin(Math.PI * 2 * (i + 1) / 48));
            quad(pose, buffer, a.scale(ring * 0.55).add(0, 0.06, 0), b.scale(ring * 0.55).add(0, 0.06, 0), b.scale(ring).add(0, 0.12, 0), a.scale(ring).add(0, 0.12, 0),
                    argb(FLAME_DARK, wave * 0.7F), argb(FLAME_DARK, wave * 0.7F), argb(FLAME_EDGE, wave), argb(FLAME_EDGE, wave));
        }
        embers(pose, buffer, size * 1.6F, 3 + size * 2, time, fade, 40);
    }

    static void embers(PoseStack.Pose pose, VertexConsumer buffer, float reach, float height, float time, float alpha, int count) {
        RandomSource random = RandomSource.create(13);
        for (int i = 0; i < count; i++) {
            float phase = Mth.frac(random.nextFloat() + time * (0.02F + random.nextFloat() * 0.03F));
            double angle = random.nextDouble() * 6.28 + phase * 2;
            double flat = reach * Math.sqrt(random.nextDouble()) * (1 - 0.4 * phase);
            Vec3 at = new Vec3(Math.cos(angle) * flat, phase * height, Math.sin(angle) * flat);
            float size = 0.045F * (1 - phase);
            beam(pose, buffer, at, at.add(0, 0.09, 0), size, size, argb(i % 3 == 0 ? FLAME_TIP : i % 3 == 1 ? FLAME_EDGE : FLAME_DARK, alpha),
                    argb(i % 3 == 0 ? FLAME_TIP : FLAME_EDGE, alpha));
        }
    }

    /** Kumikinang na mata ng caster. */
    static void glint(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, Vec3 right, int color, float alpha) {
        JutsuShapes.sphere(pose, buffer, at, 0.035F, argb(WHITE, alpha));
        JutsuShapes.sphere(pose, buffer, at, 0.075F, argb(color, alpha * 0.6F));
        beam(pose, buffer, at, at.add(right.scale(0.55)).add(0, 0.05, 0), 0.028F, 0, argb(color, alpha), argb(color, 0));
        beam(pose, buffer, at, at.subtract(right.scale(0.4)), 0.022F, 0, argb(color, alpha), argb(color, 0));
    }
}
