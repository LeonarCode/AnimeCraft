package com.leonard.animecraft.client.ki;

import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.leonard.animecraft.entity.DivineRepulsionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;
import static com.leonard.animecraft.client.Quads.quad;

/** Alon ng Divine Repulsion (RenderTypes.debugQuads): halos walang kulay na pwersa, gilid lang ang kita. Nasa paanan ang (0,0,0). */
public final class RepulsionShapes {
    private static final int WHITE = 0xFFFFFF;
    private static final int PALE = 0xE4DCFF;
    private static final int VIOLET = 0x9A6BE0;
    private static final int DUST = 0xCBBEA6;
    private static final Vec3 CHEST = new Vec3(0, 0.9, 0);

    private RepulsionShapes() {
    }

    /** Mga bilog ng mata sa lupa at hanging hinihigop papunta sa caster. */
    static void gather(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float grow, float time) {
        float open = JutsuShapes.ease(grow * 2.5F);
        for (int i = 1; i <= 5; i++) {
            double radius = i * 0.85 * open * (1 - 0.25 * grow * grow);
            band(pose, buffer, 0.05, radius - 0.05, radius + 0.05, 0.05, argb(VIOLET, open * 0.9F), argb(PALE, open * 0.9F));
        }
        band(pose, buffer, 0.04, 0, 4.4 * open, 0.04, argb(VIOLET, open * 0.32F), argb(VIOLET, open * 0.05F));
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < 44; i++) {
            Vec3 out = direction(random, -0.1);
            float phase = Mth.frac(random.nextFloat() + time * 0.13F);
            double from = 7 * (1 - phase) + 0.9;
            float alpha = Mth.sin(phase * Mth.PI) * grow * 0.8F;
            beam(pose, buffer, CHEST.add(out.scale(from)), CHEST.add(out.scale(from + 1.3)), 0.022F, 0, argb(WHITE, alpha), argb(PALE, 0));
        }
        shell(pose, buffer, CHEST, camera, Mth.lerp(grow * grow, 5, 1.1F), grow * 0.8F, PALE);
    }

    static void push(PoseStack.Pose pose, VertexConsumer buffer, Vec3 camera, float time) {
        float radius = DivineRepulsionEntity.radius(time);
        float after = Math.max(0, time - DivineRepulsionEntity.PUSH_TICKS);
        float alpha = 1 - JutsuShapes.ease(after / DivineRepulsionEntity.FADE_TICKS);
        radius += after * 0.12F; // dumudulas pa nang kaunti habang nawawala
        float flash = Mth.clamp(1 - time / 4, 0, 1);
        if (flash > 0 && camera.distanceTo(CHEST) > 2) {
            JutsuShapes.sphere(pose, buffer, CHEST, 0.5F + time * 0.5F, argb(WHITE, flash * 0.4F));
            shell(pose, buffer, CHEST, camera, 1.3F + time * 1.2F, flash, WHITE);
        }
        dustWall(pose, buffer, radius, alpha, time);
        band(pose, buffer, 0.1, radius * 0.72, radius, 0.12, argb(WHITE, 0), argb(WHITE, alpha * 0.55F));
        for (int layer = 2; layer >= 0; layer--) {
            float size = radius * (1 - layer * 0.17F);
            shell(pose, buffer, CHEST, camera, size, alpha * (0.95F - layer * 0.28F), layer == 0 ? WHITE : PALE);
        }
        // Manipis na singaw na humihiwa sa hangin nang mas mabilis kaysa sa alon.
        float vapor = alpha * Mth.clamp(1 - time / 16, 0, 1);
        band(pose, buffer, 1.3, radius * 1.12, radius * 1.3, 1.6, argb(WHITE, vapor * 0.6F), argb(PALE, 0));
        band(pose, buffer, 1.3, radius * 1.02, radius * 1.12, 1.3, argb(WHITE, 0), argb(WHITE, vapor * 0.6F));
        streaks(pose, buffer, radius, alpha, time);
    }

    /** Hangin na pumupunit palabas; sa first person, ito ang nagiging mga guhit ng bilis. */
    private static void streaks(PoseStack.Pose pose, VertexConsumer buffer, float radius, float alpha, float time) {
        float strength = alpha * Mth.clamp(1.3F - time / 14, 0, 1);
        RandomSource random = RandomSource.create(23);
        for (int i = 0; i < 110; i++) {
            Vec3 out = direction(random, 0.02);
            double start = radius * (0.35 + random.nextDouble() * 0.5);
            double end = Math.min(radius * 1.25, start + 1.5 + random.nextDouble() * radius * 0.5);
            beam(pose, buffer, CHEST.add(out.scale(start)), CHEST.add(out.scale(end)), 0, 0.02F + 0.0035F * radius,
                    argb(PALE, 0), argb(WHITE, strength * (0.35F + random.nextFloat() * 0.5F)));
        }
    }

    /** Pader ng alikabok na itinataboy sa lupa. */
    private static void dustWall(PoseStack.Pose pose, VertexConsumer buffer, float radius, float alpha, float time) {
        int parts = 72;
        double[] heights = new double[parts];
        RandomSource random = RandomSource.create(5);
        float rise = Mth.clamp(time / 5, 0, 1);
        for (int i = 0; i < parts; i++) {
            heights[i] = (1.1 + random.nextDouble() * 3.4) * rise * (0.5 + 0.5 * alpha);
        }
        double[] smooth = new double[parts]; // pinapakinis para maging ulap, hindi mga tatsulok
        for (int i = 0; i < parts; i++) {
            smooth[i] = (heights[(i + parts - 1) % parts] + 2 * heights[i] + heights[(i + 1) % parts]) / 4;
        }
        for (int layer = 0; layer < 3; layer++) {
            double foot = radius * (0.98 - layer * 0.07);
            int low = argb(DUST, alpha * (0.8F - layer * 0.18F));
            int clear = argb(DUST, 0);
            for (int i = 0; i < parts; i++) {
                int next = (i + 1) % parts;
                double ha = smooth[(i + layer * 17) % parts];
                double hb = smooth[(next + layer * 17) % parts];
                quad(pose, buffer, ring(foot, -0.6, i, parts), ring(foot, -0.6, i + 1, parts),
                        ring(foot + hb * 0.45, hb, i + 1, parts), ring(foot + ha * 0.45, ha, i, parts), low, low, clear, clear);
            }
        }
    }

    /** Bolang salamin: maliwanag ang gilid mula sa labas; mga kulot ng pwersa naman ang kita mula sa loob. */
    public static void shell(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, Vec3 camera, float radius, float alpha, int color) {
        int rows = 32;
        int columns = 44;
        boolean inside = camera.distanceTo(center) < radius;
        Vec3[][] points = new Vec3[rows + 1][columns + 1];
        int[][] colors = new int[rows + 1][columns + 1];
        for (int i = 0; i <= rows; i++) {
            double latitude = Math.PI * i / rows - Math.PI / 2;
            for (int j = 0; j <= columns; j++) {
                double longitude = Math.PI * 2 * j / columns;
                Vec3 normal = new Vec3(Math.cos(longitude) * Math.cos(latitude), Math.sin(latitude), Math.sin(longitude) * Math.cos(latitude));
                points[i][j] = center.add(normal.scale(radius));
                double rim = 1 - Math.abs(normal.dot(points[i][j].subtract(camera).normalize()));
                double ripple = Math.pow(0.5 + 0.5 * Math.sin(latitude * 16 + Math.sin(longitude * 5) * 0.7 + radius), 3);
                colors[i][j] = argb(color, (float) (alpha * (inside ? 0.05 + 0.34 * ripple : 0.05 + 0.85 * rim * rim * rim)));
            }
        }
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                quad(pose, buffer, points[i][j], points[i][j + 1], points[i + 1][j + 1], points[i + 1][j],
                        colors[i][j], colors[i][j + 1], colors[i + 1][j + 1], colors[i + 1][j]);
            }
        }
    }

    /** Patag o nakahilig na bilog mula inner hanggang outer. */
    private static void band(PoseStack.Pose pose, VertexConsumer buffer, double innerY, double inner, double outer, double outerY, int from, int to) {
        int parts = 56;
        for (int i = 0; i < parts; i++) {
            quad(pose, buffer, ring(inner, innerY, i, parts), ring(inner, innerY, i + 1, parts),
                    ring(outer, outerY, i + 1, parts), ring(outer, outerY, i, parts), from, from, to, to);
        }
    }

    private static Vec3 ring(double radius, double y, int index, int parts) {
        double angle = Math.PI * 2 * index / parts;
        return new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius);
    }

    private static Vec3 direction(RandomSource random, double lowest) {
        double y = lowest + random.nextDouble() * (0.95 - lowest);
        double angle = random.nextDouble() * Math.PI * 2;
        double flat = Math.sqrt(1 - y * y);
        return new Vec3(Math.cos(angle) * flat, y, Math.sin(angle) * flat);
    }
}
