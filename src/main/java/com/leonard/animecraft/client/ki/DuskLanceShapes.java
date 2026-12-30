package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.DuskLanceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;
import static com.leonard.animecraft.client.Quads.shade;

/** Mga hugis ng Dusk Lance (RenderTypes.debugQuads): dalawang talim, prism, mga frame, sinag at bubog. */
final class DuskLanceShapes {
    private static final int WHITE = 0xFFFFFF;
    private static final int INDIGO = 0x160A38;
    private static final int VIOLET = 0x8B3DFF;
    private static final int LILAC = 0xCDA8FF;
    private static final int MINT = 0x74FFC8;
    private static final int GOLD = 0xFFBE3C;
    private static final int[] FRAME_COLORS = {MINT, GOLD, LILAC};

    private DuskLanceShapes() {
    }

    private static Vec3 side(Vec3 axis) {
        return axis.cross(Math.abs(axis.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
    }

    private static Vec3 around(Vec3 center, Vec3 u, Vec3 v, double radius, double angle) {
        return center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
    }

    static void charge(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 direction, float time) {
        Vec3 u = side(direction);
        Vec3 v = u.cross(direction);
        float slam = Mth.clamp((time - DuskLanceEntity.SLAM_START) / (DuskLanceEntity.FULL_CHARGE - DuskLanceEntity.SLAM_START), 0, 1);
        if (slam < 1) {
            blades(pose, buffer, center, direction, u, v, time, slam * slam * slam);
            return;
        }
        float formed = time - DuskLanceEntity.FULL_CHARGE;
        prism(pose, buffer, center, direction, u, v, 0.12F + 0.05F * Math.max(0, 1 - formed / 6), 0.75F, time * 0.25F, 1);
        for (int i = 0; i < FRAME_COLORS.length; i++) {
            float open = JutsuShapes.ease((formed - i * 2) / 5);
            if (open > 0) {
                frame(pose, buffer, center.add(direction.scale(frameDistance(i))), u, v, 0.5F * open,
                        (i % 2 == 0 ? 1 : -1) * time * 0.06F, 0, FRAME_COLORS[i], open);
            }
        }
        if (formed < 9) { // puting flash na hugis bituin
            float fade = 1 - formed / 9;
            for (int i = 0; i < 8; i++) {
                float reach = (i % 2 == 0 ? 2.2F : 1.1F) * JutsuShapes.ease(formed / 3 + 0.3F);
                beam(pose, buffer, center, around(center, u, v, reach, i * Math.PI / 4), 0.2F * fade, 0, argb(WHITE, 1), argb(LILAC, fade));
            }
        }
    }

    private static double frameDistance(int index) {
        return 1.1 + index * 0.9;
    }

    /** Makinis ang ikot ng mint; pautal-utal at kumikislap ang ginto. */
    private static void blades(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 direction, Vec3 u, Vec3 v, float time, float slam) {
        float grow = JutsuShapes.ease(time / 8);
        double radius = Mth.lerp(slam, 0.85 - 0.25 * Math.min(1, time / DuskLanceEntity.SLAM_START), 0.05);
        double mint = Math.PI + spin(time);
        double gold = spin((float) Math.floor(time / 2) * 2 + 2 * JutsuShapes.ease(time % 2)); // hinto, saka lundag
        float flicker = 0.9F + 0.1F * Mth.sin(Mth.floor(time) * 2.7F);
        for (int i = 0; i < 6; i++) { // mga hibla ng liwanag na humihila sa dalawa
            Vec3 a = around(center, u, v, radius * 0.9, mint + (i - 2.5) * 0.28);
            Vec3 b = around(center, u, v, radius * 0.9, gold - (i - 2.5) * 0.28);
            Vec3 middle = a.lerp(b, 0.5).add(direction.scale(0.22 * Math.sin(time * 0.9 + i * 1.9)));
            float alpha = grow * (0.35F + 0.4F * time / DuskLanceEntity.FULL_CHARGE);
            beam(pose, buffer, a, middle, 0.008F, 0.016F, argb(MINT, alpha), argb(LILAC, alpha));
            beam(pose, buffer, middle, b, 0.016F, 0.008F, argb(LILAC, alpha), argb(GOLD, alpha));
        }
        crescent(pose, buffer, center, direction, u, v, radius, mint, grow, MINT, 1);
        crescent(pose, buffer, center, direction, u, v, radius, gold, grow, GOLD, flicker);
    }

    private static double spin(float time) {
        return time * 0.1 + time * time * 0.012;
    }

    /** Pakurbang talim na may apat na tapyas at matulis na dulo. */
    private static void crescent(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 axis, Vec3 u, Vec3 v,
                                 double radius, double angle, float grow, int color, float light) {
        int segments = 10;
        double span = 2.1 * grow;
        Vec3[] last = null;
        for (int s = 0; s <= segments; s++) {
            double t = (double) s / segments;
            double thick = Math.sin(Math.PI * t) * grow;
            double at = angle + (t - 0.5) * span;
            Vec3 spine = around(center, u, v, radius, at);
            Vec3 out = around(Vec3.ZERO, u, v, 1, at);
            Vec3[] ring = {spine.add(out.scale(0.17 * thick)), spine.add(axis.scale(0.07 * thick)),
                    spine.subtract(out.scale(0.07 * thick)), spine.subtract(axis.scale(0.07 * thick))};
            if (last != null) {
                for (int i = 0; i < 4; i++) {
                    int near = argb(shade(color, light * (i % 2 == 0 ? 1 : 0.82F)), 1);
                    int edge = i == 0 || i == 3 ? argb(shade(WHITE, light), 1) : near; // maliwanag ang labas na gilid
                    int a = i == 0 ? edge : near;
                    int b = i == 3 ? edge : near;
                    quad(pose, buffer, last[i], last[(i + 1) % 4], ring[(i + 1) % 4], ring[i], a, b, b, a);
                }
            }
            last = ring;
        }
    }

    /** Mahabang kristal na anim ang tapyas, matulis ang dalawang dulo. */
    private static void prism(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 axis, Vec3 u, Vec3 v,
                              double radius, double half, double turn, float alpha) {
        Vec3 back = center.subtract(axis.scale(half));
        Vec3 front = center.add(axis.scale(half));
        Vec3 low = center.subtract(axis.scale(half * 0.5));
        Vec3 high = center.add(axis.scale(half * 0.35));
        for (int i = 0; i < 6; i++) {
            double a = turn + i * Math.PI / 3;
            double b = a + Math.PI / 3;
            int dark = argb(shade(VIOLET, 0.55F + 0.15F * (i % 3)), alpha);
            int light = argb(i % 2 == 0 ? LILAC : VIOLET, alpha);
            Vec3 la = around(low, u, v, radius, a);
            Vec3 lb = around(low, u, v, radius, b);
            Vec3 ha = around(high, u, v, radius, a);
            Vec3 hb = around(high, u, v, radius, b);
            quad(pose, buffer, back, back, lb, la, dark, dark, dark, dark);
            quad(pose, buffer, la, lb, hb, ha, dark, dark, light, light);
            quad(pose, buffer, ha, hb, front, front, light, light, argb(WHITE, alpha), argb(WHITE, alpha));
        }
    }

    /** @param apart layo ng apat na gilid sa isa't isa habang nababasag */
    private static void frame(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 u, Vec3 v, float radius, float turn,
                              float apart, int color, float alpha) {
        for (int i = 0; i < 4; i++) {
            double a = turn + i * Math.PI / 2;
            double b = a + Math.PI / 2;
            Vec3 off = around(Vec3.ZERO, u, v, apart, (a + b) / 2);
            Vec3 from = around(center, u, v, radius, a).add(off);
            Vec3 to = around(center, u, v, radius, b).add(off);
            beam(pose, buffer, from, to, 0.022F, 0.022F, argb(color, alpha), argb(color, alpha));
            beam(pose, buffer, from.lerp(center.add(off), 0.18), to.lerp(center.add(off), 0.18), 0.008F, 0.008F,
                    argb(WHITE, alpha * 0.7F), argb(WHITE, alpha * 0.7F));
        }
    }

    static void release(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 direction, float length, float power, float time) {
        Vec3 u = side(direction);
        Vec3 v = u.cross(direction);
        float width = power * (time < 7 ? 1 + 0.35F * Math.max(0, 1 - time / 3) : 1 - JutsuShapes.ease((time - 7) / 6));
        if (width > 0.01F) {
            lance(pose, buffer, start, direction, u, v, length, width, time);
        }
        for (int i = 0; i < FRAME_COLORS.length; i++) { // sunod-sunod na nababasag
            float broken = time - i * 1.5F;
            float alpha = 1 - Mth.clamp(broken / 9, 0, 1);
            if (alpha > 0) {
                float out = JutsuShapes.ease(broken / 9);
                frame(pose, buffer, start.add(direction.scale(frameDistance(i))), u, v, 0.5F + 0.7F * out, time * 0.1F, 1.1F * out, FRAME_COLORS[i], alpha);
            }
        }
        shards(pose, buffer, start, direction, u, v, length, power, time);
        if (time < 14) { // mga tinik ng kristal sa dulo
            Vec3 tip = start.add(direction.scale(length));
            RandomSource random = RandomSource.create(31);
            float alpha = 1 - time / 14;
            for (int i = 0; i < 14; i++) {
                Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
                double reach = power * (1.5 + random.nextDouble() * 3) * JutsuShapes.ease(time / 4 + 0.2F);
                beam(pose, buffer, tip, tip.add(out.scale(reach)), 0.16F * power * alpha, 0, argb(i % 3 == 0 ? MINT : VIOLET, alpha), argb(LILAC, alpha));
            }
        }
    }

    /** Madilim na gitna, malinaw na violet na katawan, at anim na gilid na mint. */
    private static void lance(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 direction, Vec3 u, Vec3 v,
                              float length, float width, float time) {
        hexTube(pose, buffer, start, direction, u, v, length, 0.24F * width, argb(INDIGO, 1));
        hexTube(pose, buffer, start, direction, u, v, length, 0.33F * width, argb(VIOLET, 0.3F));
        hexTube(pose, buffer, start, direction, u, v, length, 0.46F * width, argb(VIOLET, 0.34F));
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3;
            Vec3 from = start.add(direction.scale(Math.min(2, length)));
            beam(pose, buffer, start, around(from, u, v, 0.45 * width, angle), 0.01F, 0.022F * width, argb(WHITE, 1), argb(MINT, 1));
            beam(pose, buffer, around(from, u, v, 0.45 * width, angle), around(start.add(direction.scale(length)), u, v, 0.45 * width, angle),
                    0.022F * width, 0.022F * width, argb(MINT, 1), argb(MINT, 1));
        }
        for (double at = 3 + time * 5 % 6; at < length; at += 6) { // mga tapyas na tumatakbo palayo
            frame(pose, buffer, start.add(direction.scale(at)), u, v, 0.85F * width, (float) at * 0.4F, 0, LILAC, Math.min(1, width));
        }
    }

    private static void hexTube(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 direction, Vec3 u, Vec3 v,
                                float length, double radius, int color) {
        double neck = Math.min(2, length); // matulis sa palad
        for (double at = 0; at < length; ) {
            double end = at == 0 ? neck : Math.min(length, at + 8);
            Vec3 from = start.add(direction.scale(at));
            Vec3 to = start.add(direction.scale(end));
            double near = at == 0 ? radius * 0.1 : radius;
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3;
                double b = a + Math.PI / 3;
                quad(pose, buffer, around(from, u, v, near, a), around(from, u, v, near, b), around(to, u, v, radius, b),
                        around(to, u, v, radius, a), color, color, color, color);
            }
            at = end;
        }
    }

    /** Guhit ng kristal na naiiwan sa hangin, saka nadudurog at nahuhulog. */
    private static void shards(PoseStack.Pose pose, VertexConsumer buffer, Vec3 start, Vec3 direction, Vec3 u, Vec3 v,
                               float length, float power, float time) {
        float fall = Math.max(0, time - 18);
        float alpha = Math.min(JutsuShapes.ease((time - 3) / 5), 1 - Mth.clamp(fall / (DuskLanceEntity.RELEASE_TICKS - 19), 0, 1));
        if (alpha <= 0) {
            return;
        }
        RandomSource random = RandomSource.create(7);
        for (double at = 2.5; at < length; at += 0.55) {
            Vec3 drift = around(Vec3.ZERO, u, v, random.nextDouble() * 0.3 * power, random.nextDouble() * Math.PI * 2);
            Vec3 center = start.add(direction.scale(at)).add(drift).add(drift.scale(fall * 0.12)).subtract(0, fall * fall * 0.006, 0);
            Vec3 axis = direction.add(random.nextGaussian() * 0.35, random.nextGaussian() * 0.35, random.nextGaussian() * 0.35).normalize();
            double half = (0.12 + random.nextDouble() * 0.22) * power;
            int color = random.nextInt(6) == 0 ? MINT : random.nextBoolean() ? VIOLET : LILAC;
            Vec3 tail = center.subtract(axis.scale(half));
            Vec3 head = center.add(axis.scale(half));
            float thick = (float) half * 0.28F;
            beam(pose, buffer, tail, center, 0, thick, argb(shade(color, 0.7F), alpha), argb(color, alpha));
            beam(pose, buffer, center, head, thick, 0, argb(color, alpha), argb(WHITE, alpha));
        }
    }
}
