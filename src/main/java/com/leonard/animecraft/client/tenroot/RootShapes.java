package com.leonard.animecraft.client.tenroot;

import com.leonard.animecraft.client.dragon.DragonVfx;
import com.leonard.animecraft.client.jutsu.JutsuShapes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;

/** Itim na bola, bunga ng puno, at mga tanikala ng gapos. */
public final class RootShapes {
    private static final Vec3 X = new Vec3(1, 0, 0);
    private static final Vec3 Z = new Vec3(0, 0, 1);

    private RootShapes() {
    }

    /** Itim na puso, lilang balat, at pulang kidlat sa paligid. */
    public static void blackBall(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float radius, float age) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        JutsuShapes.sphere(pose, buffer, center, radius, argb(0x08030D, 1));
        JutsuShapes.sphere(pose, buffer, center, radius * 1.1F, argb(0x5A1489, 0.2F));
        JutsuShapes.sphere(pose, buffer, center, radius * 1.28F, argb(0xC22BD0, 0.13F));
        for (int i = 0; i < 3; i++) {
            double tilt = i * 1.05 + age * 0.03;
            Vec3 u = new Vec3(Math.cos(tilt), Math.sin(tilt) * 0.8, 0.3).normalize();
            Vec3 v = u.cross(new Vec3(0.2, 0.3, 1)).normalize();
            vfx.ring(center, u, v, radius * 1.16, radius * 0.035F, 20, age * 0.4 + i * 2, 4.4, argb(i == 0 ? 0xFF4A5A : 0xB45CFF, 0.95F));
        }
        RandomSource random = RandomSource.create((long) (age / 2) * 37);
        for (int i = 0; i < 4; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            vfx.bolt(center.add(out.scale(radius)), center.add(out.scale(radius * 1.8)), radius * 0.4, radius * 0.03F, random, 0xFFD0D8, 0xE0203A);
        }
    }

    /** Mga patak ng itim at pulang enerhiyang hinihigop papunta sa bola. */
    public static void gather(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float charge, float age) {
        RandomSource random = RandomSource.create(17);
        for (int i = 0; i < 46; i++) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            double t = 1 - (random.nextDouble() + age * 0.045) % 1;
            Vec3 from = center.add(direction.scale(0.5 + t * 6));
            int color = i % 2 == 0 ? 0xE0203A : 0x2A0A3E;
            beam(pose, buffer, from, from.subtract(direction.scale(0.7)), 0.07F, 0.02F, argb(color, (float) (1 - t)), argb(color, (float) (1 - t)));
        }
        blackBall(pose, buffer, center, 0.15F + charge * 1.15F, age);
    }

    /** Lumalaking simboryo ng dilim na may putok ng liwanag sa simula. */
    public static void burst(PoseStack.Pose pose, VertexConsumer buffer, float time, float duration, float reach) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        float t = Mth.clamp(time / duration, 0, 1);
        float grow = JutsuShapes.ease(Math.min(1, t * 2.2F));
        float fade = 1 - Mth.clamp((t - 0.45F) / 0.55F, 0, 1);
        float radius = reach * grow;
        if (t < 0.2F) {
            JutsuShapes.sphere(pose, buffer, Vec3.ZERO, reach * 0.5F * (1 + t * 3), argb(0xFFE8F0, 1 - t * 5));
        }
        JutsuShapes.sphere(pose, buffer, Vec3.ZERO, radius * 0.8F, argb(0x0A0310, 0.85F * fade));
        JutsuShapes.sphere(pose, buffer, Vec3.ZERO, radius * 0.92F, argb(0x6A189C, 0.45F * fade));
        JutsuShapes.sphere(pose, buffer, Vec3.ZERO, radius, argb(0xE0305A, 0.3F * fade));
        vfx.ring(new Vec3(0, 0.1, 0), X, Z, radius * 1.35, 0.22F * fade, 40, 0, Math.PI * 2, argb(0xFF5A78, fade));
        vfx.ring(new Vec3(0, 0.1, 0), X, Z, radius * 1.1, 0.14F * fade, 40, 0, Math.PI * 2, argb(0xC46CFF, fade));
        RandomSource random = RandomSource.create((long) time * 91);
        for (int i = 0; i < 10; i++) {
            Vec3 out = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()), random.nextGaussian()).normalize();
            vfx.bolt(out.scale(radius * 0.8), out.scale(radius * 1.35), 0.9, 0.05F * fade, random, 0xFFD0D8, 0xE0203A);
        }
    }

    /** Bungang nakabitin sa baging: mapulang bola na may paikot na guhit at dahon. */
    static void fruit(PoseStack.Pose pose, VertexConsumer buffer, Vec3 center, float size, float age) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        Vec3 swing = center.add(Math.sin(age * 0.05) * 0.12, 0, Math.cos(age * 0.043) * 0.12);
        float radius = 0.85F * size;
        beam(pose, buffer, new Vec3(center.x, center.y + 2.6, center.z), swing.add(0, radius * 0.9, 0), 0.09F, 0.06F, argb(0x4A3A2C, 1), argb(0x5E4A36, 1));
        JutsuShapes.sphere(pose, buffer, swing, radius, argb(0xC93A3E, 1));
        for (int i = 0; i < 5; i++) { // paikot na guhit gaya ng sa bunga ng banal na puno
            double y = (i - 2) * 0.34;
            double around = Math.sqrt(Math.max(0, 1 - y * y)) * radius * 1.02;
            vfx.ring(swing.add(0, y * radius, 0), X, new Vec3(0, 0.25, 1).normalize(), around, 0.045F * size, 22, i * 1.3, 4.6, argb(0xFFE3B0, 1));
        }
        JutsuShapes.sphere(pose, buffer, swing, radius * 1.18F, argb(0xFF7A6A, 0.2F));
        JutsuShapes.sphere(pose, buffer, swing, radius * (1.5F + 0.08F * Mth.sin(age * 0.15F)), argb(0xFFC27A, 0.1F));
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2 + 0.5;
            beam(pose, buffer, swing.add(0, radius * 0.95, 0), swing.add(Math.cos(angle) * radius, radius * 1.15, Math.sin(angle) * radius), 0.16F * size, 0,
                    argb(0x4E7A34, 1), argb(0x8AB85A, 1));
        }
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 18; i++) {
            double t = (random.nextDouble() + age * 0.012) % 1;
            double angle = random.nextDouble() * 6.28 + t * 3;
            vfx.cube(swing.add(Math.cos(angle) * (0.8 + t), t * 2 - 1, Math.sin(angle) * (0.8 + t)), 0.05 * size, angle, argb(0xFFD890, (float) Math.sin(t * Math.PI)));
        }
    }

    /** Mga singsing ng selyo na sumisikip sa katawan ng halimaw. */
    static void seal(PoseStack.Pose pose, VertexConsumer buffer, float progress, float age) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        for (int i = 0; i < 6; i++) {
            double appear = Mth.clamp(progress * 7 - i, 0, 1);
            if (appear <= 0) {
                continue;
            }
            double radius = 4.6 + (1 - appear) * 4 - progress * 0.7;
            double tilt = Math.sin(i * 2.3) * 0.3;
            Vec3 u = new Vec3(1, tilt, 0).normalize();
            Vec3 v = new Vec3(0, -tilt * 0.6, 1).normalize();
            Vec3 center = new Vec3(0, 0.8 + i * 1.25, 0);
            double turn = age * 0.09 * (i % 2 == 0 ? 1 : -1);
            vfx.ring(center, u, v, radius, 0.1F, 44, turn, Math.PI * 2, argb(0x1A0508, (float) appear));
            for (int k = 0; k < 16; k++) { // kawing ng tanikala
                double angle = turn + k * Math.PI / 8;
                Vec3 at = center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
                vfx.cube(at, 0.2, angle, argb(k % 2 == 0 ? 0xFF2A3A : 0xFFB0A0, (float) appear));
            }
        }
    }

    /** Pulang sinulid ng kapangyarihan mula sa kamay ng Empress hanggang sa mata ng halimaw. */
    public static void tethers(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, float strength, float age) {
        Vec3 line = to.subtract(from);
        Vec3 side = DragonVfx.side(line.normalize());
        Vec3 up = side.cross(line.normalize());
        for (int strand = 0; strand < 6; strand++) {
            Vec3 previous = from;
            for (int i = 1; i <= 26; i++) {
                double t = i / 26.0;
                double bow = Math.sin(t * Math.PI);
                double angle = strand * Math.PI / 3 + t * 5 - age * 0.25;
                Vec3 point = from.add(line.scale(t)).add(side.scale(Math.cos(angle) * bow * 0.9)).add(up.scale(Math.sin(angle) * bow * 0.9));
                beam(pose, buffer, previous, point, 0.055F, 0.055F, argb(strand % 2 == 0 ? 0xFF2A3A : 0x24060A, strength), argb(strand % 2 == 0 ? 0xFF2A3A : 0x24060A, strength));
                previous = point;
            }
        }
    }

    /** Siyam na itim na bolang lumulutang sa likod ng Ascended na Empress. */
    public static void truthOrbs(PoseStack.Pose pose, VertexConsumer buffer, Vec3 back, Vec3 right, float age) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        Vec3 up = new Vec3(0, 1, 0);
        vfx.ring(back, right, up, 1.45, 0.025F, 48, age * 0.02, Math.PI * 2, argb(0xE0304A, 0.55F));
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI * 2 / 9 + age * 0.02;
            Vec3 at = back.add(right.scale(Math.cos(angle) * 1.45)).add(up.scale(Math.sin(angle) * 1.45));
            JutsuShapes.sphere(pose, buffer, at, 0.17F, argb(0x07040B, 1));
            JutsuShapes.sphere(pose, buffer, at, 0.215F, argb(0xC03058, 0.28F));
        }
    }
}
