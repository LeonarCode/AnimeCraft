package com.leonard.animecraft.client.sword;

import com.leonard.animecraft.sword.SwordStyle;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;
import static com.leonard.animecraft.client.Quads.shade;

/** Mga hugis ng effect ng espada. Lahat ay +Z ang harap, +Y ang taas, +X ang kaliwa. */
public final class SwordShapes {
    /** Isang guhit ng kulay sa lapad ng hiwa: 0 = talim sa labas, 1 = loob. */
    private record Band(float from, float to, int fromColor, int toColor, float fromAlpha, float toAlpha) {
    }

    private static final int SEGMENTS = 30;

    private SwordShapes() {
    }

    /** Magkakatabing banda, parang patong-patong na kulay sa anime at ukiyo-e. */
    private static List<Band> bands(SwordStyle style) {
        return switch (style) {
            case GETSUGA -> List.of(
                    new Band(0, 0.1F, 0xFF2036, 0xD00018, 1, 1),
                    new Band(0.1F, 0.62F, 0x12030A, 0x050104, 0.97F, 0.97F),
                    new Band(0.62F, 0.74F, 0xC00016, 0xFF2036, 1, 0.9F),
                    new Band(0.74F, 1, 0xE00820, 0x500008, 0.6F, 0));
            case WATER -> List.of(
                    new Band(0, 0.13F, 0xFFFFFF, 0xF2FCFF, 1, 1),
                    new Band(0.13F, 0.34F, 0x9FE4FF, 0x62C4F7, 0.95F, 0.95F),
                    new Band(0.34F, 0.4F, 0xFFFFFF, 0xFFFFFF, 0.95F, 0.95F),
                    new Band(0.4F, 0.66F, 0x2F8FE8, 0x1F6AD0, 0.92F, 0.9F),
                    new Band(0.66F, 0.7F, 0xD8F4FF, 0xD8F4FF, 0.9F, 0.9F),
                    new Band(0.7F, 1, 0x174BB0, 0x0B2C80, 0.85F, 0));
            case FLAME -> List.of(
                    new Band(0, 0.22F, 0xFF5A00, 0xFF8A00, 0.95F, 0.97F),
                    new Band(0.22F, 0.5F, 0xFFA61A, 0xFFD94A, 0.97F, 0.97F),
                    new Band(0.5F, 0.64F, 0xFFF6C8, 0xFFF0A0, 1, 0.95F),
                    new Band(0.64F, 1, 0xFF9A1A, 0xE02800, 0.8F, 0));
            case LIGHTNING -> List.of(
                    new Band(0, 0.16F, 0xFFFFFF, 0xFFFFFF, 1, 1),
                    new Band(0.16F, 0.4F, 0xA8E4FF, 0x5CB8FF, 0.9F, 0.75F),
                    new Band(0.4F, 1, 0x3C8CFF, 0x1C3CFF, 0.5F, 0));
            case HAGOROMO -> List.of(
                    new Band(0, 0.14F, 0xFFFFFF, 0xF6E4FF, 1, 1),
                    new Band(0.14F, 0.42F, 0xD69AFF, 0xA83CFF, 0.95F, 0.85F),
                    new Band(0.42F, 1, 0x8A1CF0, 0x4A00B0, 0.65F, 0));
            case FLASH -> List.of(
                    new Band(0, 0.12F, 0xFFFFFF, 0xFFFBD8, 1, 1),
                    new Band(0.12F, 0.34F, 0xFFF07A, 0xFFDC28, 0.97F, 0.92F),
                    new Band(0.34F, 0.4F, 0xFFFFFF, 0xFFF6B0, 0.95F, 0.9F),
                    new Band(0.4F, 1, 0xFFC400, 0xFF9A00, 0.7F, 0));
        };
    }

    private static int edgeColor(SwordStyle style) {
        return switch (style) {
            case GETSUGA -> 0xE00018;
            case WATER -> 0xFFFFFF;
            case FLAME -> 0xFF4A00;
            case LIGHTNING -> 0xBFEAFF;
            case HAGOROMO -> 0xD9A0FF;
            case FLASH -> 0xFFE23A;
        };
    }

    static int glowColor(SwordStyle style) {
        return switch (style) {
            case GETSUGA -> 0xFF1030;
            case WATER -> 0x3C9CFF;
            case FLAME -> 0xFF6A10;
            case LIGHTNING -> 0x60B4FF;
            case HAGOROMO -> 0x9A20FF;
            case FLASH -> 0xFFC400;
        };
    }

    /** Haba ng dila ng apoy, bula ng alon, o usok ng Getsuga sa gilid ng hiwa. */
    private static float edge(SwordStyle style, int index, float time) {
        float wave = Mth.sin(index * 2.1F + time * 1.1F);
        return switch (style) {
            case GETSUGA -> 0.08F + 0.22F * Math.abs(wave);
            case WATER -> 0.08F + 0.16F * Math.abs(Mth.sin(index * 0.8F - time * 0.6F));
            case FLAME -> 0.15F + 0.5F * Math.abs(wave);
            case LIGHTNING, HAGOROMO -> 0.03F;
            case FLASH -> index % 4 == 0 ? 0.45F : 0.03F; // matatalim na kislap
        };
    }

    /**
     * Gasuklay na hiwa. Bahagyang nakahilig ang talim (parang kono) para kita ang lapad nito kahit first person.
     * @param even true = pantay ang magkabilang dulo (lumilipad na Getsuga), false = manipis ang buntot
     */
    static void crescent(PoseStack.Pose pose, VertexConsumer buffer, SwordStyle style, float tail, float head,
                         float radius, float depth, float slope, float alpha, float time, boolean even) {
        List<Band> bands = bands(style);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = (float) i / SEGMENTS;
            float b = (float) (i + 1) / SEGMENTS;
            float angleA = Mth.lerp(a, tail, head);
            float angleB = Mth.lerp(b, tail, head);
            float sizeA = taper(a, even);
            float sizeB = taper(b, even);
            float alphaA = alpha * (even ? 1 : Math.min(1, a * 2.2F));
            float alphaB = alpha * (even ? 1 : Math.min(1, b * 2.2F));
            for (Band band : bands) {
                quad(pose, buffer,
                        point(angleA, band.from * sizeA, radius, depth, slope), point(angleB, band.from * sizeB, radius, depth, slope),
                        point(angleB, band.to * sizeB, radius, depth, slope), point(angleA, band.to * sizeA, radius, depth, slope),
                        argb(band.fromColor, band.fromAlpha * alphaA), argb(band.fromColor, band.fromAlpha * alphaB),
                        argb(band.toColor, band.toAlpha * alphaB), argb(band.toColor, band.toAlpha * alphaA));
            }
            float spike = edge(style, i, time) * (sizeA + sizeB) / 2;
            float lag = style == SwordStyle.WATER ? 0.5F : -0.6F; // nahuhuli ang dila ng apoy sa galaw ng talim
            Vec3 tip = point(Mth.lerp(0.5F + lag, angleA, angleB), -spike / depth, radius, depth, slope);
            quad(pose, buffer, point(angleA, 0, radius, depth, slope), point(angleB, 0, radius, depth, slope), tip, tip,
                    argb(edgeColor(style), alphaA), argb(edgeColor(style), alphaB),
                    argb(edgeColor(style), alphaB * 0.6F), argb(edgeColor(style), alphaB * 0.6F));
        }
    }

    /** Malambot na liwanag sa paligid ng talim (RenderTypes.lightning). */
    static void crescentGlow(PoseStack.Pose pose, VertexConsumer buffer, SwordStyle style, float tail, float head,
                             float radius, float depth, float slope, float alpha, boolean even) {
        int clear = argb(glowColor(style), 0);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = (float) i / SEGMENTS;
            float b = (float) (i + 1) / SEGMENTS;
            float angleA = Mth.lerp(a, tail, head);
            float angleB = Mth.lerp(b, tail, head);
            float sizeA = taper(a, even);
            float sizeB = taper(b, even);
            int colorA = argb(glowColor(style), alpha * sizeA * (even ? 1 : a));
            int colorB = argb(glowColor(style), alpha * sizeB * (even ? 1 : b));
            Vec3 edgeA = point(angleA, 0, radius, depth, slope);
            Vec3 edgeB = point(angleB, 0, radius, depth, slope);
            quad(pose, buffer, edgeA, edgeB, point(angleB, -0.55F * sizeB, radius, depth, slope),
                    point(angleA, -0.55F * sizeA, radius, depth, slope), colorA, colorB, clear, clear);
            quad(pose, buffer, edgeA, edgeB, edgeB.add(0, 0.5 * sizeB, 0), edgeA.add(0, 0.5 * sizeA, 0),
                    colorA, colorB, clear, clear);
        }
    }

    private static float taper(float t, boolean even) {
        float at = even ? t : 0.03F + t * 0.93F;
        return (float) Math.pow(Math.max(0, Math.sin(Math.PI * at)), even ? 0.8 : 0.55);
    }

    private static Vec3 point(float angle, float inward, float radius, float depth, float slope) {
        double r = radius - inward * depth;
        return new Vec3(Math.sin(angle) * r, -inward * depth * slope, Math.cos(angle) * r);
    }

    /** Baling-baling kidlat mula a hanggang b (RenderTypes.lightning). */
    public static void bolt(PoseStack.Pose pose, VertexConsumer buffer, SwordStyle style, Vec3 a, Vec3 b, double jag,
                     float width, float alpha, RandomSource random) {
        int halo = style == SwordStyle.HAGOROMO ? 0x7A10E8 : 0x3C8CFF;
        int core = style == SwordStyle.HAGOROMO ? 0xC56BFF : 0xF0FAFF;
        int segments = Math.max(3, (int) (a.distanceTo(b) * 2));
        Vec3 previous = a;
        for (int i = 1; i <= segments; i++) {
            Vec3 next = a.lerp(b, (double) i / segments);
            if (i < segments) {
                next = next.add(random.nextGaussian() * jag, random.nextGaussian() * jag, random.nextGaussian() * jag);
            }
            glowBeam(pose, buffer, previous, next, width, width, halo, core, alpha);
            if (random.nextInt(4) == 0) {
                Vec3 branch = next.add(random.nextGaussian() * jag * 3, random.nextGaussian() * jag * 3, random.nextGaussian() * jag * 3);
                glowBeam(pose, buffer, next, branch, width * 0.6F, 0, halo, core, alpha);
            }
            previous = next;
        }
    }

    /** Dila ng enerhiya na may sariling kulay kahit maliwanag ang langit (RenderTypes.debugQuads). */
    static void aura(PoseStack.Pose pose, VertexConsumer buffer, SwordStyle style, Vec3 hilt, Vec3 tip, float charge,
                     float time, RandomSource random) {
        List<Band> bands = bands(style);
        Vec3 blade = tip.subtract(hilt);
        for (int i = 0; i < 16; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian() * 0.4, random.nextGaussian()).normalize();
            Vec3 root = hilt.add(blade.scale(random.nextDouble()));
            double length = charge * (0.25 + 0.3 * Math.abs(Math.sin(time * 0.9 + i * 1.9)));
            Band band = bands.get(i % 3);
            beam(pose, buffer, root, root.add(out.scale(length)).add(blade.normalize().scale(length * 1.3)), 0.075F * charge, 0,
                    argb(band.fromColor, 0.95F), argb(edgeColor(style), 0.7F));
        }
        for (int i = 0; i < 14; i++) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            float cycle = 1 - (time * 0.16F + random.nextFloat()) % 1.0F; // papasok sa talim
            Vec3 at = hilt.lerp(tip, 0.6).add(direction.scale(0.2 + cycle * 1.3));
            beam(pose, buffer, at, at.add(direction.scale(0.3)), 0.022F, 0.006F, argb(edgeColor(style), charge * (1 - cycle * 0.5F)),
                    argb(bands.get(1).fromColor, charge * (1 - cycle)));
        }
    }

    static void glowBeam(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 b, float ra, float rb,
                         int halo, int core, float alpha) {
        int outer = argb(halo, alpha * 0.35F);
        int inner = argb(core, alpha * 0.95F);
        beam(pose, buffer, a, b, ra * 2.6F, rb * 2.6F, outer, outer);
        beam(pose, buffer, a, b, ra, rb, inner, inner);
    }

    /** Tigreng apoy ni Rengoku, tumatakbo papuntang +Z; mga 2 blocks ang lapad ng ulo. */
    static void tiger(PoseStack.Pose pose, VertexConsumer buffer, float time, float alpha) {
        float bite = 0.35F + 0.65F * Math.abs(Mth.sin(time * 0.45F)); // buka ng bibig
        int fur = 0xFF8A1E;
        int stripe = 0x8A1C00;
        int cream = 0xFFE08A;
        box(pose, buffer, -1, -0.6, -1, 2, 1.6, 1.8, fur, alpha);
        box(pose, buffer, -0.6, -0.55, 0.8, 1.2, 0.75, 0.75, cream, alpha);
        box(pose, buffer, -0.22, 0.05, 1.5, 0.44, 0.2, 0.12, 0x5A1400, alpha);
        double drop = 0.75 + bite * 0.55;
        box(pose, buffer, -0.55, -0.35 - drop, 0.3, 1.1, 0.28, 1.15, cream, alpha);
        box(pose, buffer, -0.45, -0.1 - drop, 0.35, 0.9, drop - 0.4, 0.5, 0xC01400, alpha); // lalamunan
        for (int side = -1; side <= 1; side += 2) {
            beam(pose, buffer, new Vec3(side * 0.42, -0.5, 1.35), new Vec3(side * 0.4, -1.0, 1.4), 0.13F, 0, white(alpha), white(alpha));
            beam(pose, buffer, new Vec3(side * 0.38, -0.1 - drop, 1.25), new Vec3(side * 0.36, 0.3 - drop, 1.3), 0.1F, 0, white(alpha), white(alpha));
            box(pose, buffer, side * 0.72 - 0.28, 0.95, -0.55, 0.56, 0.55, 0.3, fur, alpha);
            box(pose, buffer, side * 0.72 - 0.14, 1.02, -0.28, 0.28, 0.33, 0.06, stripe, alpha);
            box(pose, buffer, side * 0.55 - 0.24, 0.32, 0.8, 0.48, 0.24, 0.06, 0xFFFFE8, alpha);
            box(pose, buffer, side * 0.5 - 0.07, 0.32, 0.86, 0.14, 0.24, 0.03, 0x7A0000, alpha);
            box(pose, buffer, side * 0.55 - 0.32, 0.6, 0.8, 0.64, 0.12, 0.1, stripe, alpha); // kilay, para mukhang galit
            for (int i = 0; i < 3; i++) {
                box(pose, buffer, side * 1.01 - 0.02, -0.35 + i * 0.42, -0.55 + i * 0.1, 0.04, 0.16, 1.0, stripe, alpha);
            }
            // Mga paang humahakbang.
            double step = Mth.sin(time * 0.7F + (side > 0 ? 0 : Mth.PI)) * 0.9;
            Vec3 shoulder = new Vec3(side * 0.95, -0.7, -1.3);
            Vec3 paw = new Vec3(side * 1.0, -1.45 + Math.max(0, step) * 0.4, -0.5 + step);
            beam(pose, buffer, shoulder, paw, 0.42F, 0.34F, argb(0xE05A00, alpha), argb(fur, alpha));
            box(pose, buffer, paw.x - 0.34, paw.y - 0.25, paw.z - 0.2, 0.68, 0.4, 0.75, cream, alpha);
        }
        box(pose, buffer, -0.1, 0.98, -0.6, 0.2, 0.06, 1.35, stripe, alpha);
        // Katawan, mga hita at guhit: ito ang nakikita ng nagpakawala mula sa likod.
        double bounce = Math.sin(time * 0.7) * 0.1;
        box(pose, buffer, -0.8, -0.65 + bounce, -3.4, 1.6, 1.4, 2.5, fur, alpha);
        for (int i = 0; i < 4; i++) {
            box(pose, buffer, -0.83, -0.2 + bounce, -3.2 + i * 0.6, 1.66, 0.98, 0.22, stripe, alpha);
        }
        for (int side = -1; side <= 1; side += 2) { // guhit sa puwitan
            box(pose, buffer, side * 0.55 - 0.25, 0.3 + bounce, -3.58, 0.5, 0.13, 0.18, stripe, alpha);
            box(pose, buffer, side * 0.6 - 0.2, -0.05 + bounce, -3.58, 0.4, 0.13, 0.18, stripe, alpha);
        }
        box(pose, buffer, -0.3, -0.6 + bounce, -3.44, 0.6, 0.45, 0.05, cream, alpha);
        for (int side = -1; side <= 1; side += 2) {
            double step = Mth.sin(time * 0.7F + (side > 0 ? Mth.PI : 0)) * 0.8;
            Vec3 paw = new Vec3(side * 0.8, -1.45 + Math.max(0, step) * 0.4, -3.1 + step);
            beam(pose, buffer, new Vec3(side * 0.75, -0.3 + bounce, -3.0), paw, 0.5F, 0.3F, argb(fur, alpha), argb(0xE05A00, alpha));
            box(pose, buffer, paw.x - 0.3, paw.y - 0.2, paw.z - 0.2, 0.6, 0.35, 0.7, cream, alpha);
        }
        Vec3 tail = new Vec3(0, 0.5 + bounce, -3.3);
        for (int i = 1; i <= 5; i++) {
            Vec3 next = new Vec3(Math.sin(time * 0.35 + i * 0.7) * 0.22 * i, 0.5 + i * 0.32, -3.3 - i * 0.3);
            beam(pose, buffer, tail, next, 0.2F, i == 5 ? 0.02F : 0.18F, argb(i % 2 == 0 ? stripe : fur, alpha), argb(i == 5 ? 0xFFE08A : fur, alpha));
            tail = next;
        }
        // Kiling at apoy sa gulugod, pahangin palikod.
        for (int i = 0; i < 18; i++) {
            double angle = Math.PI * (-0.15 + 1.3 * i / 17);
            double length = 0.7 + 0.5 * Math.abs(Math.sin(i * 1.7 + time * 0.9));
            Vec3 out = new Vec3(Math.cos(angle), Math.sin(angle), 0);
            Vec3 root = out.scale(0.95).add(0, 0.1, -0.85);
            beam(pose, buffer, root, root.add(out.scale(length * 0.55)).add(0, 0, -length), 0.26F, 0,
                    argb(i % 2 == 0 ? 0xFFD040 : 0xFF6A0A, alpha), argb(0xFF2A00, alpha * 0.6F));
        }
        for (int i = 0; i < 7; i++) {
            double height = 0.5 + 0.35 * Math.abs(Math.sin(i * 2.3 + time * 0.8));
            Vec3 root = new Vec3(0, 0.7 + bounce, -1.1 - i * 0.35);
            beam(pose, buffer, root, root.add(0, height, -0.45), 0.2F, 0, argb(0xFFB52A, alpha), argb(0xFF3000, alpha * 0.7F));
        }
    }

    /** Ulo ng water dragon ni Tanjiro, nakaharap sa +Z. */
    static void dragonHead(PoseStack.Pose pose, VertexConsumer buffer, float time, float alpha) {
        int blue = 0x2F8FE8;
        int light = 0x8AD8FF;
        double open = 0.16 + 0.2 * Math.abs(Math.sin(time * 0.4));
        box(pose, buffer, -0.5, -0.32, -0.7, 1.0, 0.75, 1.1, blue, alpha);
        box(pose, buffer, -0.36, -0.2, 0.4, 0.72, 0.42, 1.0, light, alpha);
        box(pose, buffer, -0.3, -0.42 - open, 0.1, 0.6, 0.2, 1.15, 0xE8FAFF, alpha);
        for (int side = -1; side <= 1; side += 2) {
            box(pose, buffer, side * 0.2 - 0.09, 0.2, 1.15, 0.18, 0.14, 0.2, blue, alpha); // butas ng ilong
            box(pose, buffer, side * 0.42 - 0.13, 0.12, 0.38, 0.26, 0.2, 0.08, 0xFFF2A0, alpha);
            box(pose, buffer, side * 0.42 - 0.18, 0.32, 0.3, 0.36, 0.12, 0.2, 0xFFFFFF, alpha);
            for (int i = 0; i < 3; i++) {
                double z = 0.6 + i * 0.3;
                beam(pose, buffer, new Vec3(side * 0.3, -0.18, z), new Vec3(side * 0.3, -0.42, z), 0.07F, 0, white(alpha), white(alpha));
            }
            Vec3 horn = new Vec3(side * 0.3, 0.4, -0.3);
            Vec3 bend = new Vec3(side * 0.55, 0.85, -0.9);
            beam(pose, buffer, horn, bend, 0.12F, 0.09F, white(alpha), white(alpha));
            beam(pose, buffer, bend, new Vec3(side * 0.6, 1.0, -1.5), 0.09F, 0, white(alpha), white(alpha));
            Vec3 whisker = new Vec3(side * 0.75, -0.05 + Math.sin(time * 0.5) * 0.15, 0.7);
            beam(pose, buffer, new Vec3(side * 0.34, 0, 1.2), whisker, 0.04F, 0.03F, white(alpha), white(alpha));
            beam(pose, buffer, whisker, new Vec3(side * 1.1, 0.15 + Math.sin(time * 0.5 + 1) * 0.25, -0.3), 0.03F, 0, white(alpha), white(alpha));
        }
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            Vec3 out = new Vec3(Math.cos(angle) * 0.5, Math.sin(angle) * 0.42, 0);
            beam(pose, buffer, out.add(0, 0, -0.5), out.scale(1.8).add(0, 0, -1.3 - 0.25 * Math.sin(time * 0.7 + i)), 0.17F, 0,
                    argb(i % 2 == 0 ? 0xFFFFFF : light, alpha), argb(light, alpha * 0.7F));
        }
    }

    /** Katawan ng dragon sa mga puntong binigay; 0 ang ulo. Puti ang tiyan, asul ang likod, bula ang palikpik. */
    static void dragonBody(PoseStack.Pose pose, VertexConsumer buffer, List<Vec3> spine, float alpha) {
        int last = spine.size() - 1;
        for (int i = 0; i < last; i++) {
            Vec3 a = spine.get(i);
            Vec3 b = spine.get(i + 1);
            if (a.distanceToSqr(b) < 1.0E-5) {
                continue;
            }
            Ring ringA = Ring.at(spine, i, 0.5 * (1 - 0.85 * i / last));
            Ring ringB = Ring.at(spine, i + 1, 0.5 * (1 - 0.85 * (i + 1) / last));
            float fade = alpha * Math.min(1, (last - i) / 6.0F);
            for (int side = 0; side < 8; side++) {
                double height = Math.sin((side + 0.5) * Math.PI / 4);
                int color = height < -0.5 ? 0xEAFAFF : height < 0 ? 0x8AD8FF : height < 0.5 ? 0x3FA0F0 : 0x1B5FC8;
                int tone = argb(shade(color, i % 2 == 0 ? 1 : 0.9F), fade);
                quad(pose, buffer, ringA.point(side), ringA.point(side + 1), ringB.point(side + 1), ringB.point(side),
                        tone, tone, tone, tone);
            }
            Vec3 fin = ringB.point(2).add(ringB.up.scale(ringB.radius * (i % 2 == 0 ? 1.1 : 0.5)));
            quad(pose, buffer, ringA.point(2), ringB.point(2), fin, fin, argb(0xFFFFFF, fade), argb(0xFFFFFF, fade),
                    argb(0xFFFFFF, fade), argb(0xFFFFFF, fade));
        }
    }

    private record Ring(Vec3 center, Vec3 side, Vec3 up, double radius) {
        private static Ring at(List<Vec3> spine, int index, double radius) {
            Vec3 forward = spine.get(Math.max(0, index - 1)).subtract(spine.get(Math.min(spine.size() - 1, index + 1))).normalize();
            Vec3 side = forward.cross(Math.abs(forward.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            return new Ring(spine.get(index), side, side.cross(forward), radius);
        }

        private Vec3 point(int index) {
            double angle = index * Math.PI / 4;
            return center.add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
        }
    }

    private static int white(float alpha) {
        return argb(0xFFFFFF, alpha);
    }

    private static void box(PoseStack.Pose pose, VertexConsumer buffer, double x, double y, double z,
                            double w, double h, double d, int rgb, float alpha) {
        Vec3 a = new Vec3(x, y, z);
        Vec3 dx = new Vec3(w, 0, 0);
        Vec3 dy = new Vec3(0, h, 0);
        Vec3 dz = new Vec3(0, 0, d);
        side(pose, buffer, a.add(dy), dx, dz, argb(rgb, alpha));
        side(pose, buffer, a, dx, dz, argb(shade(rgb, 0.62F), alpha));
        side(pose, buffer, a, dy, dz, argb(shade(rgb, 0.8F), alpha));
        side(pose, buffer, a.add(dx), dy, dz, argb(shade(rgb, 0.8F), alpha));
        side(pose, buffer, a.add(dz), dx, dy, argb(shade(rgb, 0.94F), alpha));
        side(pose, buffer, a, dx, dy, argb(shade(rgb, 0.7F), alpha));
    }

    private static void side(PoseStack.Pose pose, VertexConsumer buffer, Vec3 a, Vec3 u, Vec3 v, int color) {
        quad(pose, buffer, a, a.add(u), a.add(u).add(v), a.add(v), color, color, color, color);
    }
}
