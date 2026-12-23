package com.leonard.animecraft.client;

import com.leonard.animecraft.client.sword.FlashShapes;
import com.leonard.animecraft.entity.KunaiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 3D na kunai na nakatutok sa direksyon ng lipad, may dilaw na buntot. */
public class KunaiRenderer extends EntityRenderer<KunaiEntity, KunaiRenderer.State> {
    private static final float SCALE = 0.9F;
    private static final float TRAIL = 3.2F;

    private final ItemModelResolver items;

    public KunaiRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(KunaiEntity kunai, State state, float partialTick) {
        super.extractRenderState(kunai, state, partialTick);
        items.updateForTopItem(state.item, kunai.getItem(), ItemDisplayContext.NONE, kunai.level(), null, 0);
        state.age = kunai.tickCount + partialTick;
        Vec3 velocity = kunai.getDeltaMovement();
        if (velocity.lengthSqr() > 1.0E-6) {
            state.yaw = (float) Math.toDegrees(Math.atan2(velocity.x, velocity.z));
            state.climb = (float) Math.toDegrees(Math.atan2(velocity.y, velocity.horizontalDistance()));
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.age < 1) {
            return; // nasa tapat pa ng mata ng naghagis
        }
        poseStack.pushPose();
        poseStack.translate(0, 0.125F, 0);
        poseStack.rotate(Axis.YP.rotationDegrees(state.yaw));
        poseStack.rotate(Axis.XP.rotationDegrees(90 - state.climb)); // +Y na ang direksyon ng lipad
        poseStack.rotate(Axis.YP.rotationDegrees(40)); // nakahilig para kita ang tatlong talim kahit sa gilid
        float length = Math.min(TRAIL, (state.age - 1) * 0.8F);
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
                FlashShapes.trail(pose, buffer, new Vec3(0, -0.4, 0), new Vec3(0, -0.5 - length, 0)));
        poseStack.scale(SCALE, SCALE, SCALE);
        state.item.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    @Override
    protected AABB getBoundingBoxForCulling(KunaiEntity kunai, float partialTick) {
        return super.getBoundingBoxForCulling(kunai, partialTick).inflate(TRAIL);
    }

    public static class State extends EntityRenderState {
        private final ItemStackRenderState item = new ItemStackRenderState();
        private float age;
        private float yaw;
        private float climb;
    }
}
