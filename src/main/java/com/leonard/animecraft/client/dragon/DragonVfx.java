package com.leonard.animecraft.client.dragon;

import com.leonard.animecraft.client.Quads;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import static com.leonard.animecraft.client.Quads.argb;
import static com.leonard.animecraft.client.Quads.beam;

/** Mga hugis ng elemento: apoy, yelo, hangin, tubig at kidlat. */
public final class DragonVfx {
    private static final int[] FLAME = {0xFFF6C8, 0xFFC53A, 0xFF7A1C, 0xD9330F, 0x4A1A16};
    private static final int[] FROST = {0xFFFFFF, 0xD8F6FF, 0x9FE4FF, 0x6CC4F5, 0xBFEFFF};

    private final PoseStack.Pose pose;
    private final VertexConsumer buffer;

    public DragonVfx(PoseStack.Pose pose, VertexConsumer buffer) {
        this.pose = pose;
        this.buffer = buffer;
    }

    public static Vec3 side(Vec3 line) {
        return line.cross(Math.abs(line.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
    }

    /** Kubong nakatagilid nang random. */
    public void cube(Vec3 center, double size, double angle, int color) {
        Vec3 a = new Vec3(Math.cos(angle), Math.sin(angle * 1.7) * 0.6, Math.sin(angle)).normalize().scale(size);
        Vec3 b = a.cross(new Vec3(0.3, 1, 0.2)).normalize().scale(size);
        Vec3 c = a.cross(b).normalize().scale(size);
        face(center.add(a), b, c, color);
        face(center.subtract(a), c, b, color);
        face(center.add(b), c, a, color);
        face(center.subtract(b), a, c, color);
        face(center.add(c), a, b, color);
        face(center.subtract(c), b, a, color);
    }

    private void face(Vec3 center, Vec3 u, Vec3 v, int color) {
        Quads.quad(pose, buffer, center.add(u).add(v), center.subtract(u).add(v), center.subtract(u).subtract(v), center.add(u).subtract(v),
                color, color, color, color);
    }

    public void ring(Vec3 center, Vec3 u, Vec3 v, double radius, float width, int parts, double from, double sweep, int color) {
        Vec3 previous = null;
        for (int i = 0; i <= parts; i++) {
            double angle = from + sweep * i / parts;
            Vec3 point = center.add(u.scale(Math.cos(angle) * radius)).add(v.scale(Math.sin(angle) * radius));
            if (previous != null) {
                beam(pose, buffer, previous, point, width, width, color, color);
            }
            previous = point;
        }
    }

    public void bolt(Vec3 from, Vec3 to, double jag, float width, RandomSource random, int core, int glow) {
        int parts = Math.max(3, (int) (from.distanceTo(to) / 0.7));
        Vec3 previous = from;
        for (int i = 1; i <= parts; i++) {
            Vec3 point = from.lerp(to, (double) i / parts);
            if (i < parts) {
                point = point.add((random.nextDouble() - 0.5) * jag, (random.nextDouble() - 0.5) * jag, (random.nextDouble() - 0.5) * jag);
            }
            beam(pose, buffer, previous, point, width * 2.6F, width * 2.6F, argb(glow, 0.35F), argb(glow, 0.35F));
            beam(pose, buffer, previous, point, width, width, argb(core, 1), argb(core, 1));
            previous = point;
        }
    }

    /** Naiipong bola sa bibig na may mga hiblang hinihigop papasok. */
    void gather(Vec3 mouth, float charge, float age, int core, int glow) {
        for (int i = 0; i < 3; i++) {
            cube(mouth, (0.12 + charge * 0.34) * (1 + i * 0.4), age * (0.3 - i * 0.12) + i, argb(i == 0 ? core : glow, 0.9F - i * 0.33F));
        }
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < 16; i++) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            double t = 1 - (random.nextDouble() + age * 0.08) % 1;
            beam(pose, buffer, mouth.add(direction.scale(0.4 + t * 2.2)), mouth.add(direction.scale(0.3 + t * 1.6)), 0.03F, 0.01F,
                    argb(glow, (float) (1 - t)), argb(core, (float) (1 - t)));
        }
    }

    /** Buga ng apoy o yelo: mga kubong lumalaki at nagbabago ang kulay habang lumalayo. */
    void plume(Vec3 mouth, Vec3 line, double range, double front, float spread, float age, boolean frost) {
        Vec3 side = side(line);
        Vec3 up = side.cross(line);
        RandomSource random = RandomSource.create(11);
        int[] colors = frost ? FROST : FLAME;
        int count = frost ? 150 : 190;
        for (int i = 0; i < count; i++) {
            double t = (random.nextDouble() + age * (0.035 + random.nextDouble() * 0.02)) % 1;
            double angle = random.nextDouble() * Math.PI * 2 + age * 0.05;
            double off = Math.sqrt(random.nextDouble()) * (0.12 + t * range * spread);
            double size = (frost ? 0.07 + t * 0.4 : 0.1 + t * 0.75) * (0.6 + random.nextDouble() * 0.7);
            double distance = t * range;
            if (distance > front) {
                continue;
            }
            Vec3 at = mouth.add(line.scale(distance)).add(side.scale(Math.cos(angle) * off)).add(up.scale(Math.sin(angle) * off))
                    .add(0, frost ? 0 : t * t * 1.3, 0);
            double tone = t * (colors.length - 1);
            int color = blend(colors[(int) tone], colors[(int) tone + 1], tone - (int) tone);
            float alpha = (float) ((frost ? 0.55 : 0.85) * Math.pow(1 - t, 0.6));
            if (frost && i % 4 == 0) { // matatalim na piraso
                Vec3 shard = line.add(side.scale(random.nextGaussian() * 0.3)).normalize().scale(0.3 + t * 0.5);
                beam(pose, buffer, at.subtract(shard), at.add(shard), 0.09F, 0, argb(0xE8FBFF, 0.95F), argb(0x8AD8FF, 0.9F));
            } else {
                cube(at, size, angle + age * 0.1, argb(color, alpha));
            }
        }
        beam(pose, buffer, mouth, mouth.add(line.scale(Math.min(front, range * 0.45))), 0.16F, 0.5F,
                argb(colors[0], 0.95F), argb(colors[1], 0));
    }

    static int blend(int a, int b, double t) {
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8
                | (int) Mth.lerp(t, a & 255, b & 255);
    }

    /** Mga umiikot na singsing at guhit ng hangin. */
    void gale(Vec3 mouth, Vec3 line, double range, double front, float spread, float age) {
        Vec3 side = side(line);
        Vec3 up = side.cross(line);
        for (int i = 0; i < 12; i++) {
            double t = (i / 12.0 + age * 0.05) % 1;
            double distance = t * range;
            if (distance < front) {
                float alpha = (float) (Math.min(1, t * 5) * (1 - t));
                double radius = 0.25 + distance * spread * 0.8;
                ring(mouth.add(line.scale(distance)), side, up, radius, (float) (0.05 + t * 0.09), 12, age * 0.45 + i, 4.2,
                        argb(i % 2 == 0 ? 0xF2FFF9 : 0x8CF0C4, alpha));
            }
        }
        RandomSource random = RandomSource.create(5);
        for (int i = 0; i < 40; i++) {
            double t = (random.nextDouble() + age * 0.07) % 1;
            double angle = random.nextDouble() * Math.PI * 2 + t * 4;
            double off = random.nextDouble() * (0.2 + t * range * spread);
            Vec3 at = mouth.add(line.scale(t * range)).add(side.scale(Math.cos(angle) * off)).add(up.scale(Math.sin(angle) * off));
            if (t * range < front) {
                beam(pose, buffer, at, at.add(line.scale(1.4)), 0.035F, 0, argb(0xFFFFFF, (float) (1 - t) * 0.9F), argb(0xB8FFE0, 0));
            }
        }
    }

    /** Sinag ng tubig na may puting gitna, dalawang ikid at talsik sa dulo. */
    void torrent(Vec3 mouth, Vec3 line, double length, float age) {
        Vec3 side = side(line);
        Vec3 up = side.cross(line);
        int parts = 22;
        Vec3 previous = mouth;
        for (int i = 1; i <= parts; i++) {
            double t = (double) i / parts;
            double wobble = Math.sin(t * 14 - age * 1.3) * 0.08;
            Vec3 point = mouth.add(line.scale(length * t)).add(side.scale(wobble));
            float width = (float) (0.3 + t * 0.25 + Math.sin(t * 20 - age * 1.8) * 0.05);
            beam(pose, buffer, previous, point, width * 0.45F, width * 0.45F, argb(0xF4FDFF, 0.95F), argb(0xF4FDFF, 0.95F));
            beam(pose, buffer, previous, point, width * 0.8F, width * 0.8F, argb(0x5CC8FF, 0.55F), argb(0x5CC8FF, 0.55F));
            beam(pose, buffer, previous, point, width * 1.2F, width * 1.2F, argb(0x1E7FE0, 0.35F), argb(0x1E7FE0, 0.35F));
            previous = point;
        }
        for (int strand = 0; strand < 2; strand++) {
            Vec3 last = null;
            for (int i = 0; i <= 44; i++) {
                double t = i / 44.0;
                double angle = t * length * 1.1 - age * 0.9 + strand * Math.PI;
                double radius = 0.45 + t * 0.5;
                Vec3 point = mouth.add(line.scale(length * t)).add(side.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius));
                if (last != null) {
                    beam(pose, buffer, last, point, 0.06F, 0.06F, argb(0xBFEFFF, 0.8F), argb(0xBFEFFF, 0.8F));
                }
                last = point;
            }
        }
        RandomSource random = RandomSource.create(9);
        for (int i = 0; i < 36; i++) {
            double t = (random.nextDouble() + age * 0.09) % 1;
            Vec3 out = side.scale(random.nextGaussian()).add(up.scale(random.nextGaussian())).add(line.scale(-0.5)).normalize();
            cube(previous.add(out.scale(t * 2)).subtract(0, t * t * 1.4, 0), 0.16 * (1 - t) + 0.04, i, argb(i % 3 == 0 ? 0xFFFFFF : 0x6CCBFF, (float) (1 - t)));
        }
    }

    /** Matulis na kristal o bato: malapad ang ibaba at hugis-karayom ang dulo. */
    void spire(Vec3 base, Vec3 tip, float width, int light, int dark) {
        Vec3 middle = base.lerp(tip, 0.35);
        beam(pose, buffer, base, middle, width, width * 0.72F, argb(dark, 1), argb(light, 1));
        beam(pose, buffer, middle, tip, width * 0.72F, 0, argb(light, 1), argb(blend(light, 0xFFFFFF, 0.35), 1));
        Vec3 edge = side(tip.subtract(base).normalize()).scale(width * 0.72);
        beam(pose, buffer, middle.add(edge), tip, width * 0.12F, 0, argb(blend(light, 0xFFFFFF, 0.5), 1), argb(0xFFFFFF, 1));
    }
}
