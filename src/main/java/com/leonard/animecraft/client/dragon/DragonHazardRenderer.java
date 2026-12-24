package com.leonard.animecraft.client.dragon;

import com.leonard.animecraft.client.Quads;
import com.leonard.animecraft.entity.dragon.DragonHazardEntity;
import com.leonard.animecraft.entity.dragon.DragonHazardEntity.Kind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ipo-ipo, batong tulis, bumabagsak na yelo, kulungang yelo, at babala ng kidlat. */
public class DragonHazardRenderer extends EntityRenderer<DragonHazardEntity, DragonHazardRenderer.State> {
    private static final Vec3 X = new Vec3(1, 0, 0);
    private static final Vec3 Z = new Vec3(0, 0, 1);

    public DragonHazardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DragonHazardEntity hazard, State state, float partialTick) {
        super.extractRenderState(hazard, state, partialTick);
        state.kind = hazard.kind();
        state.age = hazard.age(partialTick);
        state.size = hazard.size();
        state.seed = hazard.getId();
        state.brightness = 0.45F + 0.55F * hazard.level().getMaxLocalRawBrightness(hazard.blockPosition().above()) / 15F;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.age > 0) {
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> draw(pose, buffer, state));
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, State state) {
        DragonVfx vfx = new DragonVfx(pose, buffer);
        RandomSource random = RandomSource.create(state.seed);
        float age = state.age;
        float left = state.kind.life - age;
        switch (state.kind) {
            case TORNADO -> tornado(vfx, pose, buffer, random, age, Math.min(1, Math.min(age / 12, left / 10)));
            case SPIKE -> {
                double rise = age < 4 ? Math.sin(age / 4 * Math.PI / 2) * 1.1 : Math.min(1, left / 8);
                int light = Quads.shade(0x9C8468, state.brightness);
                int dark = Quads.shade(0x4E3F33, state.brightness);
                for (int i = 0; i < 4; i++) {
                    double angle = i * 2.1 + random.nextDouble();
                    double out = i == 0 ? 0 : 0.45;
                    double height = (i == 0 ? 2.9 : 1.3 + random.nextDouble() * 0.6) * rise;
                    Vec3 base = new Vec3(Math.cos(angle) * out, -0.3, Math.sin(angle) * out);
                    vfx.spire(base, base.add(Math.cos(angle) * out * 0.9, height, Math.sin(angle) * out * 0.9), i == 0 ? 0.5F : 0.3F, light, dark);
                }
            }
            case ICICLE -> {
                float fall = Math.min(1, age / state.kind.impact);
                float fade = Math.min(1, left / 6);
                double height = 11 * (1 - fall * fall);
                vfx.ring(new Vec3(0, 0.06, 0), X, Z, 1.2 * fall, 0.04F, 20, 0, Math.PI * 2, Quads.argb(0xBFF0FF, age < state.kind.impact ? 0.8F : 0));
                vfx.spire(new Vec3(0, height + 2.6, 0), new Vec3(0, height - 0.5, 0), 0.5F * fade, 0xA8E6FF, 0xE9FAFF);
                for (int i = 0; i < 3; i++) {
                    double angle = i * 2.1;
                    vfx.spire(new Vec3(Math.cos(angle) * 0.4, height + 2.3, Math.sin(angle) * 0.4),
                            new Vec3(Math.cos(angle) * 0.3, height + 0.8, Math.sin(angle) * 0.3), 0.24F * fade, 0x86D4FA, 0xDDF6FF);
                }
            }
            case PRISON -> {
                double grow = Math.min(1, age / 5);
                for (int i = 0; i < 9; i++) { // kristal na sumasara sa paligid ng biktima
                    double angle = i * Math.PI * 2 / 9 + random.nextDouble() * 0.4;
                    double height = state.size * (0.65 + random.nextDouble() * 0.65) * grow;
                    Vec3 base = new Vec3(Math.cos(angle) * 0.95, -0.1, Math.sin(angle) * 0.95);
                    vfx.spire(base, new Vec3(Math.cos(angle) * 0.4, height, Math.sin(angle) * 0.4), 0.34F, i % 2 == 0 ? 0x9FE2FF : 0x6DBFF0, 0xE4F8FF);
                }
            }
            case STRIKE -> {
                float charge = Math.min(1, age / state.kind.impact);
                if (age < state.kind.impact) {
                    vfx.ring(new Vec3(0, 0.08, 0), X, Z, 2.4 - charge * 1.8, 0.05F, 24, age * 0.3, Math.PI * 2, Quads.argb(0xFFE14A, 0.9F));
                    RandomSource flicker = RandomSource.create(state.seed * 31L + (long) (age / 2));
                    for (int i = 0; i < 4; i++) {
                        double angle = flicker.nextDouble() * Math.PI * 2;
                        vfx.bolt(new Vec3(0, 0.1, 0), new Vec3(Math.cos(angle) * 1.8, 0.2 + flicker.nextDouble(), Math.sin(angle) * 1.8), 0.5, 0.025F,
                                flicker, 0xFFFFF0, 0xFFD92E);
                    }
                } else {
                    float fade = Math.max(0, left / 8);
                    vfx.ring(new Vec3(0, 0.15, 0), X, Z, 0.5 + (1 - fade) * 3, 0.14F * fade, 24, 0, Math.PI * 2, Quads.argb(0xFFF6B0, fade));
                }
            }
        }
    }

    /** Patong-patong na putol na singsing na lumalapad pataas, may mga batong lumilipad. */
    private static void tornado(DragonVfx vfx, PoseStack.Pose pose, VertexConsumer buffer, RandomSource random, float age, float strength) {
        double height = DragonHazardEntity.TORNADO_HEIGHT * strength;
        int layers = 26;
        for (int i = 0; i < layers; i++) {
            double t = (double) i / layers;
            double radius = (0.5 + Math.pow(t, 1.3) * 3.6) * (0.4 + strength * 0.6);
            Vec3 center = new Vec3(Math.sin(age * 0.12 + t * 5) * t * 0.8, t * height, Math.cos(age * 0.1 + t * 4) * t * 0.8);
            for (int band = 0; band < 3; band++) {
                int color = band == 0 ? 0xFFFFFF : band == 1 ? 0xC5F5DF : 0x7FB9A4;
                vfx.ring(center, X, Z, radius * (1 - band * 0.14), (float) (0.07 + t * 0.12), 9,
                        -age * (0.62 - t * 0.25) + i * 0.7 + band * 2.1, 1.9, Quads.argb(color, (0.62F - band * 0.12F) * strength));
            }
        }
        for (int i = 0; i < 26; i++) {
            double t = (random.nextDouble() + age * 0.015) % 1;
            double angle = random.nextDouble() * Math.PI * 2 - age * 0.4;
            double radius = 0.9 + t * 3.4;
            vfx.cube(new Vec3(Math.cos(angle) * radius, t * height, Math.sin(angle) * radius), 0.08 + random.nextDouble() * 0.1, angle * 3,
                    Quads.argb(i % 3 == 0 ? 0x5F8F4A : 0x7A6248, strength));
        }
    }

    @Override
    protected AABB getBoundingBoxForCulling(DragonHazardEntity hazard, float partialTick) {
        return super.getBoundingBoxForCulling(hazard, partialTick).inflate(5, 12, 5);
    }

    public static class State extends EntityRenderState {
        private Kind kind = Kind.TORNADO;
        private float age;
        private float size;
        private int seed;
        private float brightness;
    }
}
