package com.leonard.animecraft.client.jutsu;

import com.leonard.animecraft.client.sword.SwordShapes;
import com.leonard.animecraft.jutsu.Jutsu;
import com.leonard.animecraft.sword.SwordStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Mga hugis ng chakra (RenderTypes.debugQuads). Mula loob palabas ang guhit para tama ang patong ng malinaw na kulay. */
public final class JutsuShapes {
    private static final int WHITE = 0xFFFFFF;
    private static final int PALE = 0xC8F0FF;
    private static final int CYAN = 0x6CCBFF;
    private static final int BLUE = 0x2E86F0;
    private static final int DEEP = 0x1450C8;

    private JutsuShapes() {
    }

    /** Teknik na nasa palad; Y ang palayo sa kamay. grow 0..1 = gaano na kabuo. */
    static void inHand(PoseStack.Pose pose, VertexConsumer buffer, Jutsu jutsu, float grow, float time) {
        switch (jutsu) {
            case RASENGAN -> rasengan(pose, buffer, Vec3.ZERO, 0.3F * grow, time, 1);
            case CHIDORI -> chidori(pose, buffer, Vec3.ZERO, grow, time);
            case RASENSHURIKEN -> {
                rasengan(pose, buffer, Vec3.ZERO, 0.3F * Math.min(1, grow * 1.5F), time, 1);
                float blades = Mth.clamp((grow - 0.45F) / 0.55F, 0, 1); // huling lumalabas ang mga talim
                if (blades > 0) {
                    blades(pose, buffer, 0.25F, 0.25F + 0.95F * blades, time, blades);
                }
            }
        }
    }

    static void rasengan(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, float time, float alpha) {
        sphere(pose, buffer, center, radius * 0.42F, argb(WHITE, alpha));
        sphere(pose, buffer, center, radius * 0.62F, argb(PALE, alpha * 0.5F));
        strands(pose, buffer, center, radius * 0.66F, radius * 0.96F, 16, time, 0.75F, 0.1F, alpha, 41);
        sphere(pose, buffer, center, radius, argb(BLUE, alpha * 0.32F));
        strands(pose, buffer, center, radius * 1.0F, radius * 1.12F, 5, time * 1.3F, 0.8F, 0.035F, alpha, 97);
    }

    public static void sphere(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, int color) {
        int rows = 9;
        int columns = 16;
        for (int i = 0; i < rows; i++) {
            double a = Math.PI * i / rows - Math.PI / 2;
            double b = Math.PI * (i + 1) / rows - Math.PI / 2;
            for (int j = 0; j < columns; j++) {
                double c = Math.PI * 2 * j / columns;
                double d = Math.PI * 2 * (j + 1) / columns;
                quad(pose, buffer, ball(center, radius, a, c), ball(center, radius, a, d), ball(center, radius, b, d),
                        ball(center, radius, b, c), color, color, color, color);
            }
        }
    }

    private static Vec3 ball(Vec3 center, double radius, double latitude, double longitude) {
        double flat = Math.cos(latitude) * radius;
        return center.add(Math.cos(longitude) * flat, Math.sin(latitude) * radius, Math.sin(longitude) * flat);
    }

    /** Mga hibla ng chakra na umiikot sa iba't ibang direksyon sa ibabaw ng bola. */
    public static void strands(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float inner, float outer, int count,
                        float time, float speed, float width, float alpha, long seed) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < count; i++) {
            Vec3 axis = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            Vec3 u = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            Vec3 v = axis.cross(u);
            double radius = Mth.lerp(random.nextFloat(), inner, outer);
            double start = random.nextDouble() * Math.PI * 2 + time * speed * (0.7 + random.nextDouble() * 0.6);
            double length = 1.4 + random.nextDouble() * 1.6;
            int color = i % 3 == 0 ? WHITE : i % 3 == 1 ? PALE : CYAN;
            int segments = 9;
            for (int s = 0; s < segments; s++) {
                double a = (double) s / segments;
                double b = (double) (s + 1) / segments;
                double wa = Math.sin(Math.PI * a) * width;
                double wb = Math.sin(Math.PI * b) * width;
                int ca = argb(color, (float) (alpha * (0.3 + 0.7 * a)));
                int cb = argb(color, (float) (alpha * (0.3 + 0.7 * b)));
                quad(pose, buffer, arc(center, u, v, axis, radius, start + a * length, -wa), arc(center, u, v, axis, radius, start + b * length, -wb),
                        arc(center, u, v, axis, radius, start + b * length, wb), arc(center, u, v, axis, radius, start + a * length, wa),
                        ca, cb, cb, ca);
            }
        }
    }

    private static Vec3 arc(Vec3 center, Vec3 u, Vec3 v, Vec3 axis, double radius, double angle, double off) {
        double flat = Math.cos(off) * radius;
        return center.add(u.scale(Math.cos(angle) * flat)).add(v.scale(Math.sin(angle) * flat)).add(axis.scale(Math.sin(off) * radius));
    }

    /** Apat na kurbadang talim ng hangin at ang malabong bilog ng bilis ng ikot (XZ plane). */
    static void blades(PoseStack.Pose pose, VertexConsumer buffer, float inner, float outer, float time, float alpha) {
        double spin = time * 1.15;
        ring(pose, buffer, inner, outer, 0, argb(CYAN, alpha * 0.2F), argb(PALE, alpha * 0.12F));
        ring(pose, buffer, outer * 0.97F, outer, 0, argb(WHITE, alpha * 0.55F), argb(WHITE, alpha * 0.55F));
        int segments = 10;
        for (int blade = 0; blade < 4; blade++) {
            double base = spin + blade * Math.PI / 2;
            for (int s = 0; s < segments; s++) {
                float a = (float) s / segments;
                float b = (float) (s + 1) / segments;
                Vec3 frontA = blade(base, a, 0, inner, outer);
                Vec3 frontB = blade(base, b, 0, inner, outer);
                Vec3 middleA = blade(base, a, 0.3, inner, outer);
                Vec3 middleB = blade(base, b, 0.3, inner, outer);
                quad(pose, buffer, frontA, frontB, middleB, middleA, argb(WHITE, alpha), argb(WHITE, alpha),
                        argb(PALE, alpha * 0.95F), argb(PALE, alpha * 0.95F));
                quad(pose, buffer, middleA, middleB, blade(base, b, 1, inner, outer), blade(base, a, 1, inner, outer),
                        argb(PALE, alpha * 0.9F), argb(PALE, alpha * 0.9F), argb(BLUE, alpha * 0.35F), argb(BLUE, alpha * 0.35F));
            }
        }
    }

    /** along: 0 = sa bola, 1 = tulis. across: 0 = talim, 1 = likod. */
    private static Vec3 blade(double base, float along, double across, float inner, float outer) {
        double angle = base - along * 0.75 - across * 0.85 * Math.pow(1 - along, 0.75);
        double radius = Mth.lerp(along, inner * 0.8F, outer);
        return new Vec3(Math.cos(angle) * radius, (0.5 - across) * 0.12 * (1 - along) * outer, Math.sin(angle) * radius);
    }

    private static void ring(PoseStack.Pose pose, VertexConsumer buffer, float inner, float outer, double y, int from, int to) {
        for (int i = 0; i < 28; i++) {
            double a = Math.PI * 2 * i / 28;
            double b = Math.PI * 2 * (i + 1) / 28;
            quad(pose, buffer, new Vec3(Math.cos(a) * inner, y, Math.sin(a) * inner), new Vec3(Math.cos(b) * inner, y, Math.sin(b) * inner),
                    new Vec3(Math.cos(b) * outer, y, Math.sin(b) * outer), new Vec3(Math.cos(a) * outer, y, Math.sin(a) * outer),
                    from, from, to, to);
        }
    }

    /** Kidlat na sumisirit mula sa kamay; nagbabago ang hugis bawat tick. */
    static void chidori(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float grow, float time) {
        RandomSource random = RandomSource.create((long) (time * 1.0F) * 7919L);
        sphere(pose, buffer, center, 0.11F * grow, argb(WHITE, 1));
        sphere(pose, buffer, center, 0.19F * grow, argb(PALE, 0.6F));
        int bolts = 4 + (int) (12 * grow);
        for (int i = 0; i < bolts; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize()
                    .scale(grow * (0.35 + random.nextDouble() * 0.75));
            bolt(pose, buffer, center, center.add(out), 0.09 * grow, 0.017F * (0.5F + grow / 2), 1, random);
        }
        sphere(pose, buffer, center, 0.34F * grow, argb(CYAN, 0.22F));
    }

    public static void bolt(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, double jag, float width, float alpha, RandomSource random) {
        SwordShapes.bolt(pose, buffer, SwordStyle.LIGHTNING, from, to, jag, width, alpha, random);
    }

    /** Pagsabog ng Rasengan: ipu-ipong lumalabas sa likod ng tinamaan (+Z ang harap) at mga bilog ng hangin. */
    static void rasenganBlast(PoseStack.Pose pose, VertexConsumer buffer, float time, float clear) {
        float alpha = Mth.clamp((14 - time) / 8, 0, 1);
        float reach = ease(time / 6);
        rasengan(pose, buffer, Vec3.ZERO, 0.9F + 1.4F * reach, time, alpha * clear);
        for (int helix = 0; helix < 6; helix++) {
            Vec3 previous = null;
            for (int s = 0; s <= 26; s++) {
                double along = s / 26.0;
                double angle = helix * Math.PI / 3 + along * 7 - time * 0.95;
                double radius = 0.5 + along * 2.1 * reach;
                Vec3 point = new Vec3(Math.cos(angle) * radius, Math.sin(angle) * radius, along * 6.5 * reach);
                if (previous != null) {
                    float width = (float) (0.17 * (1 - along * 0.6));
                    int color = argb(helix % 2 == 0 ? WHITE : CYAN, (float) (alpha * (1 - along * 0.7)));
                    beam(pose, buffer, previous, point, width, width, color, color);
                }
                previous = point;
            }
        }
        for (int i = 0; i < 2; i++) {
            shockRing(pose, buffer, (1 + i * 1.6F) + time * (0.35F - i * 0.1F), i * 1.6, argb(PALE, alpha * 0.7F));
        }
    }

    /** Bilog na nakaharap sa +Z. */
    private static void shockRing(PoseStack.Pose pose, VertexConsumer buffer, float radius, double z, int color) {
        int clear = color & 0xFFFFFF;
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            double b = Math.PI * 2 * (i + 1) / 32;
            quad(pose, buffer, new Vec3(Math.cos(a) * radius, Math.sin(a) * radius, z), new Vec3(Math.cos(b) * radius, Math.sin(b) * radius, z),
                    new Vec3(Math.cos(b) * radius * 0.78, Math.sin(b) * radius * 0.78, z), new Vec3(Math.cos(a) * radius * 0.78, Math.sin(a) * radius * 0.78, z),
                    color, color, clear, clear);
        }
    }

    static void lightningBurst(PoseStack.Pose pose, VertexConsumer buffer, float time, float clear, long seed) {
        float alpha = Mth.clamp((9 - time) / 6, 0, 1) * clear;
        RandomSource random = RandomSource.create(seed + (int) time);
        sphere(pose, buffer, Vec3.ZERO, 0.45F * alpha, argb(WHITE, alpha * 0.9F));
        for (int i = 0; i < 14; i++) {
            Vec3 to = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(1 + random.nextDouble() * 1.4);
            bolt(pose, buffer, Vec3.ZERO, to, 0.14, 0.035F, alpha, random);
        }
        sphere(pose, buffer, Vec3.ZERO, 0.9F, argb(CYAN, alpha * 0.25F));
    }

    /** Bolang hangin ng Rasenshuriken: puting gitna, umiikot na hibla, at libo-libong pinong karayom. */
    static void dome(PoseStack.Pose pose, VertexConsumer buffer, float time, float maxRadius, float duration) {
        float grow = ease(time / 6);
        float alpha = Mth.clamp((duration + 1 - time) / 5, 0, 1);
        float radius = maxRadius * grow * (1 + 0.02F * Mth.sin(time * 1.7F));
        sphere(pose, buffer, Vec3.ZERO, radius * 0.22F, argb(WHITE, alpha * 0.95F));
        sphere(pose, buffer, Vec3.ZERO, radius * 0.4F, argb(PALE, alpha * 0.35F));
        strands(pose, buffer, Vec3.ZERO, radius * 0.4F, radius * 0.95F, 34, time, 0.45F, 0.035F, alpha * 0.9F, 11);
        RandomSource random = RandomSource.create((long) time * 31L);
        for (int i = 0; i < 90; i++) {
            Vec3 at = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize()
                    .scale(radius * Math.sqrt(random.nextDouble()) * 0.95);
            Vec3 along = at.cross(new Vec3(0, 1, 0)).normalize().scale(0.35 + random.nextDouble() * 0.5).add(0, random.nextGaussian() * 0.2, 0);
            beam(pose, buffer, at, at.add(along), 0.028F, 0, argb(WHITE, alpha), argb(CYAN, alpha * 0.5F));
        }
        sphere(pose, buffer, Vec3.ZERO, radius, argb(CYAN, alpha * 0.2F));
        strands(pose, buffer, Vec3.ZERO, radius * 1.0F, radius * 1.03F, 16, time, 0.6F, 0.02F, alpha, 23);
    }

    /** Bakas ng sugod: asul na laso ng Rasengan o kidlat ng Chidori sa pagitan ng mga dinaanan. */
    static void trail(PoseStack.Pose pose, VertexConsumer buffer, Jutsu jutsu, Vec3 from, Vec3 to, float alpha, RandomSource random) {
        if (from.distanceToSqr(to) < 0.01) {
            return;
        }
        if (jutsu == Jutsu.CHIDORI) {
            for (int i = 0; i < 3; i++) {
                bolt(pose, buffer, from, to, 0.13 + i * 0.05, i == 0 ? 0.045F : 0.02F, alpha, random);
            }
        } else {
            beam(pose, buffer, from, to, 0.2F * alpha, 0.2F * alpha, argb(BLUE, alpha * 0.3F), argb(BLUE, alpha * 0.3F));
            beam(pose, buffer, from, to, 0.08F * alpha, 0.08F * alpha, argb(PALE, alpha * 0.8F), argb(PALE, alpha * 0.8F));
        }
    }

    public static float ease(float t) {
        float c = Mth.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }

    static int dust(Jutsu jutsu) {
        return jutsu == Jutsu.RASENSHURIKEN ? PALE : jutsu == Jutsu.CHIDORI ? CYAN : DEEP + 0x204020;
    }
}
