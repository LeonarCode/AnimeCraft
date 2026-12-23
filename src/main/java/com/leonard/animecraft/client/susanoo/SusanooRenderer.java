package com.leonard.animecraft.client.susanoo;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.entity.SusanooEntity.Action;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Kumikinang at bahagyang tagos na higante; ang bow ay nakakabit sa kaliwang kamay. */
public class SusanooRenderer extends LivingEntityRenderer<SusanooEntity, SusanooRenderState, SusanooModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/susanoo.png");
    private static final float GIANT_SCALE = 4.0F;
    private static final float APPEAR_TICKS = 12.0F;

    public SusanooRenderer(EntityRendererProvider.Context context) {
        super(context, new SusanooModel(context.bakeLayer(ModModelLayers.SUSANOO)), 0.0F);
        addLayer(new BowLayer(this));
    }

    @Override
    public SusanooRenderState createRenderState() {
        return new SusanooRenderState();
    }

    @Override
    public void extractRenderState(SusanooEntity entity, SusanooRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.action = entity.getAction();
        state.actionTime = entity.actionTime(partialTick);
        Player owner = entity.getOwnerPlayer();
        Minecraft client = Minecraft.getInstance();
        state.inTheWay = owner == client.player && client.options.getCameraType() == CameraType.THIRD_PERSON_BACK;
        state.aimPitch = owner == null ? 0 : (float) Math.toRadians(owner.getViewXRot(partialTick));
    }

    @Override
    protected void scale(SusanooRenderState state, PoseStack poseStack) {
        float grow = Mth.lerp(Math.min(1, state.ageInTicks / APPEAR_TICKS), 0.6F, 1.0F);
        poseStack.scale(GIANT_SCALE * grow, GIANT_SCALE * grow, GIANT_SCALE * grow);
    }

    @Override
    protected RenderType getRenderType(SusanooRenderState state, boolean visible, boolean translucent, boolean glowing) {
        return RenderTypes.entityTranslucentEmissive(TEXTURE);
    }

    @Override
    protected int getModelTint(SusanooRenderState state) {
        return (int) ((state.inTheWay ? 105 : 225) * Math.min(1, state.ageInTicks / APPEAR_TICKS)) << 24 | 0xFFFFFF;
    }

    @Override
    protected boolean shouldShowName(SusanooEntity entity, double distance) {
        return false;
    }

    @Override
    protected AABB getBoundingBoxForCulling(SusanooEntity entity, float partialTick) {
        return super.getBoundingBoxForCulling(entity, partialTick).inflate(7); // mas malaki ang itsura kaysa hitbox
    }

    @Override
    public Identifier getTextureLocation(SusanooRenderState state) {
        return TEXTURE;
    }

    private static final class BowLayer extends RenderLayer<SusanooRenderState, SusanooModel> {
        private static final float SIZE = 0.5F;

        private BowLayer(RenderLayerParent<SusanooRenderState, SusanooModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SusanooRenderState state,
                           float yRot, float xRot) {
            if (state.action != Action.BOW) {
                return;
            }
            getParentModel().setupAnim(state); // iisa ang model ng lahat ng Susanoo; siguruhing pose ito ng kasalukuyan
            poseStack.pushPose();
            getParentModel().leftArm.translateAndRotate(poseStack);
            poseStack.translate(1 / 16F, 11 / 16F, 0);
            poseStack.rotateDegrees(Axis.XP, -90); // harap ng bow = haba ng braso
            poseStack.scale(SIZE, SIZE, SIZE);
            SusanooVfx.submitBow(collector, poseStack, state.actionTime);
            poseStack.popPose();
        }
    }
}
