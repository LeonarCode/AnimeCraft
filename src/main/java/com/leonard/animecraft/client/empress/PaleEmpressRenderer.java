package com.leonard.animecraft.client.empress;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.client.Quads;
import com.leonard.animecraft.client.monster.GlowLayer;
import com.leonard.animecraft.client.tenroot.RootShapes;
import com.leonard.animecraft.entity.PaleEmpressEntity;
import com.leonard.animecraft.entity.TenrootEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class PaleEmpressRenderer extends HumanoidMobRenderer<PaleEmpressEntity, PaleEmpressRenderState, PaleEmpressModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/pale_empress.png");
    private static final float SCALE = 1.12F;
    private static final int STRANDS = 44;

    public PaleEmpressRenderer(EntityRendererProvider.Context context) {
        super(context, new PaleEmpressModel(context.bakeLayer(ModModelLayers.PALE_EMPRESS)), 0.5F);
        addLayer(new GlowLayer<>(this, Animecraft.id("textures/entity/pale_empress_glow.png")));
    }

    @Override
    public PaleEmpressRenderState createRenderState() {
        return new PaleEmpressRenderState();
    }

    @Override
    public void extractRenderState(PaleEmpressEntity empress, PaleEmpressRenderState state, float partialTick) {
        super.extractRenderState(empress, state, partialTick);
        state.hair = empress.hair(partialTick);
        state.aim = empress.aim(partialTick);
        state.ascended = empress.isAscended();
        state.orb = empress.orbCharge(partialTick);
        state.speed = (float) empress.getDeltaMovement().horizontalDistance();
        state.brightness = 0.55F + 0.45F * empress.level().getMaxLocalRawBrightness(empress.blockPosition()) / 15.0F;
        Vec3 origin = new Vec3(state.x, state.y, state.z);
        TenrootEntity captive = empress.captive();
        state.captive = captive == null ? null : captive.eye(partialTick).subtract(origin);
        state.hairRoot = empress.getEyePosition(partialTick).subtract(origin)
                .subtract(Vec3.directionFromRotation(0, state.bodyRot).scale(0.3)).add(0, 0.1, 0);
        LivingEntity victim = state.hair > 0.01F ? empress.hairVictim() : null;
        state.victim = victim == null ? null : victim.getPosition(partialTick).add(0, victim.getBbHeight() * 0.5, 0).subtract(origin);
        if (victim != null) {
            state.victimWidth = victim.getBbWidth();
            state.victimHeight = victim.getBbHeight();
        }
    }

    @Override
    protected void scale(PaleEmpressRenderState state, PoseStack poseStack) {
        super.scale(state, poseStack);
        float scale = state.ascended ? SCALE * 1.2F : SCALE;
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public void submit(PaleEmpressRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.ascended || state.captive != null) {
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> power(pose, buffer, state));
        }
        if (state.victim != null) {
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> hair(pose, buffer, state));
        }
    }

    private static void power(PoseStack.Pose pose, VertexConsumer buffer, PaleEmpressRenderState state) {
        Vec3 front = Vec3.directionFromRotation(0, state.bodyRot);
        Vec3 right = new Vec3(-front.z, 0, front.x);
        if (state.captive != null) {
            Vec3 hand = front.scale(0.8).add(right.scale(0.35)).add(0, 1.6, 0);
            RootShapes.tethers(pose, buffer, hand, state.captive, 0.95F, state.ageInTicks);
        }
        if (state.ascended) {
            RootShapes.truthOrbs(pose, buffer, front.scale(-0.9).add(0, 1.7, 0), right, state.ageInTicks);
        }
        if (state.orb > 0) {
            RootShapes.gather(pose, buffer, new Vec3(0, 5, 0), state.orb, state.ageInTicks);
        }
    }

    /** Mga hibla mula sa likod ng ulo: aarko pataas, susugod, saka pupulupot sa biktima. */
    private static void hair(PoseStack.Pose pose, VertexConsumer buffer, PaleEmpressRenderState state) {
        Vec3 root = state.hairRoot;
        Vec3 path = state.victim.subtract(root);
        Vec3 side = path.cross(new Vec3(0, 1, 0)).normalize();
        double reach = Math.min(1, path.length() / 7); // lumiliit ang arko habang nahihila palapit
        RandomSource random = RandomSource.create(3);
        int light = Quads.shade(0xF4F1FA, state.brightness);
        int dark = Quads.shade(0xCBC4DE, state.brightness);
        for (int i = 0; i < STRANDS; i++) {
            double spread = random.nextGaussian() * 1.1 * reach;
            double lift = (0.5 + random.nextDouble() * 1.4) * reach;
            double phase = random.nextDouble() * Math.PI * 2;
            double level = (random.nextDouble() - 0.5) * state.victimHeight * 0.75;
            double turns = 2.5 + random.nextDouble() * 2;
            Vec3 start = root.add(side.scale(random.nextGaussian() * 0.18)).add(0, random.nextGaussian() * 0.12, 0);
            Vec3 previous = start;
            int segments = 26;
            for (int s = 1; s <= segments; s++) {
                double t = (double) s / segments;
                if (t > state.hair) {
                    break;
                }
                Vec3 point;
                if (t < 0.72) { // papunta sa biktima
                    double k = t / 0.72;
                    double bow = Math.sin(Math.PI * k);
                    double wave = Math.sin(k * 9 - state.ageInTicks * 0.5 + phase) * 0.12 * bow;
                    point = start.lerp(wrap(state, level, phase, 0), k)
                            .add(side.scale(spread * bow * 0.7 + wave)).add(0, lift * bow + wave, 0);
                } else { // pulupot
                    point = wrap(state, level, phase, (t - 0.72) / 0.28 * turns);
                }
                float width = (float) Mth.lerp(t, 0.085, 0.035);
                int color = Quads.argb(i % 3 == 0 ? dark : light, 1);
                Quads.beam(pose, buffer, previous, point, width, width, color, color);
                previous = point;
            }
        }
    }

    private static Vec3 wrap(PaleEmpressRenderState state, double level, double phase, double angle) {
        double radius = state.victimWidth * 0.62 + 0.08;
        return state.victim.add(Math.cos(phase + angle) * radius, level + angle * 0.05, Math.sin(phase + angle) * radius);
    }

    @Override
    protected AABB getBoundingBoxForCulling(PaleEmpressEntity empress, float partialTick) {
        return super.getBoundingBoxForCulling(empress, partialTick).inflate(empress.hair(partialTick) > 0 || empress.captive() != null ? 20 : 7);
    }

    @Override
    public Identifier getTextureLocation(PaleEmpressRenderState state) {
        return TEXTURE;
    }
}
