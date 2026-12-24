package com.leonard.animecraft.client.titan;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.client.Quads;
import com.leonard.animecraft.client.gear.GearLayer;
import com.leonard.animecraft.entity.SkyCorpsEntity;
import com.leonard.animecraft.titan.Titans;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class SkyCorpsRenderer extends HumanoidMobRenderer<SkyCorpsEntity, SkyCorpsRenderState, SkyCorpsModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/sky_corps.png");

    public SkyCorpsRenderer(EntityRendererProvider.Context context) {
        super(context, new SkyCorpsModel(context.bakeLayer(ModModelLayers.SKY_CORPS)), 0.5F);
        addLayer(new GearLayer<>(this, context.getModelSet()));
    }

    @Override
    public SkyCorpsRenderState createRenderState() {
        return new SkyCorpsRenderState();
    }

    @Override
    public void extractRenderState(SkyCorpsEntity soldier, SkyCorpsRenderState state, float partialTick) {
        super.extractRenderState(soldier, state, partialTick);
        state.flight = soldier.flight(partialTick);
        LivingEntity titan = soldier.cableTarget();
        state.cableEnd = titan == null ? null : Titans.weakPoint(titan, partialTick).subtract(soldier.getPosition(partialTick));
    }

    /** Kita pa rin ang cable kahit nasa labas ng tanaw ang sundalo. */
    @Override
    protected boolean affectedByCulling(SkyCorpsEntity soldier) {
        return !soldier.isGrappling() && super.affectedByCulling(soldier);
    }

    @Override
    protected void setupRotations(SkyCorpsRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        poseStack.translate(0, state.flight * 0.6F, 0); // sa baywang umiikot ang katawan, hindi sa paa
        poseStack.rotate(Axis.XP.rotationDegrees(-SkyCorpsModel.LEAN * state.flight));
        poseStack.translate(0, -state.flight * 0.6F, 0);
    }

    @Override
    public void submit(SkyCorpsRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.cableEnd == null) {
            return;
        }
        Vec3 end = state.cableEnd;
        Vec3 side = Vec3.directionFromRotation(0, state.bodyRot + 90).scale(0.34);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> {
            int dark = Quads.argb(0x2B2F36, 1);
            int light = Quads.argb(0x7C8794, 1);
            for (int i = -1; i <= 1; i += 2) {
                Quads.beam(pose, buffer, new Vec3(0, 0.9, 0).add(side.scale(i)), end.add(side.scale(i * 0.8)), 0.03F, 0.03F, dark, light);
            }
        });
    }

    @Override
    public Identifier getTextureLocation(SkyCorpsRenderState state) {
        return TEXTURE;
    }
}
