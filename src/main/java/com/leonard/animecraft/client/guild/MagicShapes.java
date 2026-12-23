package com.leonard.animecraft.client.guild;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.MagicSpellEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Magic circle at mga elemento ng Guild Mage (RenderTypes.debugQuads). */
final class MagicShapes {
    private static final int WHITE = 0xFFFFFF;

    private MagicShapes() {
    }

    /** Tatlong bilog, bituing may anim na dulo, at mga rune na umiikot sa magkabilang direksyon. */
    static void circle(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 normal, float radius, float time,
                       float alpha, int color) {
        if (radius < 0.05F || alpha <= 0) {
            return;
        }
        Vec3 u = normal.cross(Math.abs(normal.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 v = normal.cross(u);
        int solid = argb(color, alpha);
        int bright = argb(WHITE, alpha * 0.9F);
        ring(pose, buffer, center, u, v, 0, radius * 0.98, argb(color, alpha * 0.1F), argb(color, alpha * 0.28F));
        ring(pose, buffer, center, u, v, radius * 0.95, radius, bright, solid);
        ring(pose, buffer, center, u, v, radius * 0.76, radius * 0.79, solid, solid);
        ring(pose, buffer, center, u, v, radius * 0.3, radius * 0.34, bright, solid);
        double spin = time * 0.07;
        for (int triangle = 0; triangle < 2; triangle++) {
            for (int i = 0; i < 3; i++) {
                double a = spin + triangle * Math.PI / 3 + i * Math.PI * 2 / 3;
                line(pose, buffer, normal, at(center, u, v, radius * 0.77, a), at(center, u, v, radius * 0.77, a + Math.PI * 2 / 3), radius * 0.018, solid);
            }
        }
        RandomSource random = RandomSource.create(17);
        for (int i = 0; i < 16; i++) { // mga rune sa pagitan ng dalawang bilog
            double a = -spin * 1.4 + i * Math.PI / 8;
            double inner = radius * (0.81 + random.nextDouble() * 0.03);
            double outer = radius * (0.88 + random.nextDouble() * 0.04);
            double lean = (random.nextDouble() - 0.5) * 0.16;
            line(pose, buffer, normal, at(center, u, v, inner, a), at(center, u, v, outer, a + lean), radius * 0.014, bright);
            line(pose, buffer, normal, at(center, u, v, inner, a + 0.1), at(center, u, v, outer, a + 0.1 - lean), radius * 0.014, bright);
        }
    }

    private static Vec3 at(Vec3 center, Vec3 u, Vec3 v, double radius, double angle) {
        return center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer, Vec3 normal, Vec3 a, Vec3 b, double width, int color) {
        Vec3 side = b.subtract(a).cross(normal).normalize().scale(width);
        quad(pose, buffer, a.subtract(side), a.add(side), b.add(side), b.subtract(side), color, color, color, color);
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 u, Vec3 v, double inner, double outer, int from, int to) {
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40;
            double b = Math.PI * 2 * (i + 1) / 40;
            quad(pose, buffer, at(center, u, v, inner, a), at(center, u, v, inner, b), at(center, u, v, outer, b), at(center, u, v, outer, a), from, from, to, to);
        }
    }

    // --- Lumilipad ---

    static void flying(PoseStack.Pose pose, VertexConsumer buffer, MagicElement element, Vec3 direction, float time) {
        RandomSource random = RandomSource.create((long) time * 613L);
        Vec3 u = direction.cross(Math.abs(direction.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 v = direction.cross(u);
        switch (element) {
            case FIRE -> {
                JutsuShapes.sphere(pose, buffer, Vec3.ZERO, 0.2F, argb(0xFFF6C0, 1));
                for (int i = 0; i < 16; i++) {
                    Vec3 from = noise(random, 0.22);
                    Vec3 to = direction.scale(-0.6 - random.nextDouble() * 1.1).add(noise(random, 0.25));
                    beam(pose, buffer, from, to, 0.11F, 0, argb(i % 2 == 0 ? 0xFFC23C : 0xFF7A1E, 0.9F), argb(0xE02A0A, 0.15F));
                }
                JutsuShapes.sphere(pose, buffer, Vec3.ZERO, 0.36F, argb(0xFF7A1E, 0.45F));
            }
            case ICE -> {
                crystal(pose, buffer, direction.scale(-0.7), direction.scale(0.8), 0.16F, 1);
                for (int i = 0; i < 5; i++) {
                    double angle = i * Math.PI * 2 / 5 + time * 0.4;
                    Vec3 off = at(Vec3.ZERO, u, v, 0.3, angle);
                    crystal(pose, buffer, off.subtract(direction.scale(0.6)), off.scale(0.6).add(direction.scale(0.3)), 0.07F, 0.95F);
                }
            }
            case WIND -> {
                for (int i = 0; i < 5; i++) { // mga gasuklay na talim na nakaharap sa target at umiikot
                    double roll = time * 0.7 + i * Math.PI / 5;
                    Vec3 side = u.scale(Math.cos(roll)).add(v.scale(Math.sin(roll)));
                    crescent(pose, buffer, direction.scale(-0.2 * i), side, direction, 0.75 - i * 0.05,
                            Math.PI / 2 - 1.3, element.color, 0.95F - i * 0.12F);
                }
            }
            case WATER -> {
                for (int strand = 0; strand < 4; strand++) {
                    Vec3 previous = null;
                    for (int s = 0; s <= 14; s++) {
                        double t = s / 14.0;
                        Vec3 point = at(direction.scale(0.25 - t * 1.7), u, v, 0.3 * (1 - t * 0.6), t * 7 - time * 0.8 + strand * Math.PI / 2);
                        if (previous != null) {
                            float width = (float) (0.075 * (1 - t));
                            int color = argb(strand % 2 == 0 ? 0xBFE6FF : element.color, (float) (0.9 - t * 0.6));
                            beam(pose, buffer, previous, point, width, width, color, color);
                        }
                        previous = point;
                    }
                }
                JutsuShapes.sphere(pose, buffer, Vec3.ZERO, 0.24F, argb(0x6CB8FF, 0.85F));
                JutsuShapes.sphere(pose, buffer, Vec3.ZERO, 0.36F, argb(element.color, 0.35F));
            }
            default -> {
            }
        }
    }

    private static Vec3 noise(RandomSource random, double scale) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(scale);
    }

    private static void crystal(PoseStack.Pose pose, VertexConsumer buffer, Vec3 tail, Vec3 tip, float width, float alpha) {
        Vec3 middle = tail.lerp(tip, 0.4);
        beam(pose, buffer, tail, middle, 0, width, argb(0x5FB6F0, alpha * 0.8F), argb(0xBFEFFF, alpha));
        beam(pose, buffer, middle, tip, width, 0, argb(0xBFEFFF, alpha), argb(WHITE, alpha));
    }

    private static void crescent(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 u, Vec3 v, double radius, double base, int color, float alpha) {
        int segments = 12;
        for (int s = 0; s < segments; s++) {
            double a = (double) s / segments;
            double b = (double) (s + 1) / segments;
            double wa = Math.sin(Math.PI * a) * radius * 0.4;
            double wb = Math.sin(Math.PI * b) * radius * 0.4;
            quad(pose, buffer, at(center, u, v, radius, base + a * 2.6), at(center, u, v, radius, base + b * 2.6),
                    at(center, u, v, radius - wb, base + b * 2.6), at(center, u, v, radius - wa, base + a * 2.6),
                    argb(WHITE, alpha), argb(WHITE, alpha), argb(color, alpha * 0.25F), argb(color, alpha * 0.25F));
        }
    }

    // --- Lumilitaw sa target ---

    static void windup(PoseStack.Pose pose, VertexConsumer buffer, MagicElement element, float time) {
        float grow = JutsuShapes.ease(time / 6);
        Vec3 up = new Vec3(0, 1, 0);
        circle(pose, buffer, new Vec3(0, 0.06, 0), up, 1.8F * grow, time * 2, 0.9F, element.color);
        if (element == MagicElement.LIGHTNING) {
            circle(pose, buffer, new Vec3(0, 6, 0), up, 2.2F * grow, time * 2, 0.9F, element.color);
        }
    }

    static void impact(PoseStack.Pose pose, VertexConsumer buffer, MagicElement element, float time) {
        float alpha = Mth.clamp(1 - time / MagicSpellEntity.IMPACT_TICKS, 0, 1);
        float grow = JutsuShapes.ease(time / 4);
        RandomSource random = RandomSource.create(29);
        Vec3 up = new Vec3(0, 1, 0);
        switch (element) {
            case EARTH -> {
                circle(pose, buffer, new Vec3(0, 0.06, 0), up, 1.8F, time * 2, alpha, element.color);
                float height = Math.min(grow, Mth.clamp((MagicSpellEntity.IMPACT_TICKS - time) / 4, 0, 1)); // babalik sa lupa
                for (int i = 0; i < 9; i++) {
                    double angle = i * Math.PI * 2 / 8;
                    boolean middle = i == 8;
                    Vec3 foot = middle ? Vec3.ZERO : new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(0.85 + random.nextDouble() * 0.4);
                    Vec3 tip = foot.scale(1.45).add(0, (middle ? 2.7 : 1.3 + random.nextDouble() * 0.8) * height, 0);
                    int color = i % 2 == 0 ? 0x7A5230 : 0x94683E;
                    beam(pose, buffer, foot.subtract(0, 0.3, 0), tip, middle ? 0.45F : 0.32F, 0.02F, argb(0x4E3420, 1), argb(color, 1));
                }
            }
            case LIGHTNING -> {
                circle(pose, buffer, new Vec3(0, 6, 0), up, 2.2F, time * 2, alpha, element.color);
                RandomSource flicker = RandomSource.create((long) time * 97L);
                for (int i = 0; i < 6; i++) {
                    Vec3 from = new Vec3(flicker.nextGaussian() * 0.5, 6, flicker.nextGaussian() * 0.5);
                    Vec3 to = i < 3 ? Vec3.ZERO : new Vec3(flicker.nextGaussian(), 0, flicker.nextGaussian());
                    zigzag(pose, buffer, from, to, i < 3 ? 0.09F : 0.04F, alpha, element.color, flicker);
                }
                JutsuShapes.sphere(pose, buffer, new Vec3(0, 0.4, 0), 0.7F * alpha, argb(0xFFF8C8, alpha * 0.8F));
            }
            default -> {
                float size = 0.5F + 1.5F * grow;
                JutsuShapes.sphere(pose, buffer, Vec3.ZERO, size * 0.4F, argb(WHITE, alpha * 0.7F));
                for (int i = 0; i < 18; i++) {
                    Vec3 out = noise(random, 1).normalize();
                    if (element == MagicElement.ICE) {
                        crystal(pose, buffer, out.scale(0.15), out.scale(size * (0.7 + random.nextDouble() * 0.5)), 0.12F, alpha);
                    } else {
                        beam(pose, buffer, out.scale(size * 0.3), out.scale(size * (0.8 + random.nextDouble() * 0.6)), 0.12F * alpha, 0,
                                argb(i % 3 == 0 ? WHITE : element.color, alpha), argb(element.color, 0.05F));
                    }
                }
                if (element == MagicElement.WIND) {
                    for (int i = 0; i < 4; i++) {
                        crescent(pose, buffer, new Vec3(0, i * 0.3 - 0.4, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1), size, time * 0.8 + i * 1.6, element.color, alpha);
                    }
                }
                JutsuShapes.sphere(pose, buffer, Vec3.ZERO, size, argb(element.color, alpha * 0.16F));
            }
        }
    }

    private static void zigzag(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, float width, float alpha, int color, RandomSource random) {
        Vec3 previous = from;
        for (int s = 1; s <= 8; s++) {
            Vec3 next = from.lerp(to, s / 8.0).add(s == 8 ? Vec3.ZERO : new Vec3(random.nextGaussian(), 0, random.nextGaussian()).scale(0.22));
            beam(pose, buffer, previous, next, width * 0.5F, width * 0.5F, argb(WHITE, alpha), argb(WHITE, alpha));
            beam(pose, buffer, previous, next, width, width, argb(color, alpha * 0.55F), argb(color, alpha * 0.55F));
            previous = next;
        }
    }
}
