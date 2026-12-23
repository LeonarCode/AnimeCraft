package com.leonard.animecraft.client;

import com.leonard.animecraft.client.jutsu.JutsuHandLayer;
import com.leonard.animecraft.client.jutsu.JutsuVfx;
import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;

/**
 * Nire-render ang Shadow Clone gamit ang humanoid model, pero yung TEXTURE na ginagamit ay
 * kinukuha mula sa aktuwal na skin ng may-ari niya (kung online/malapit ito sa client).
 *
 * PINAKA-MADALAS MAGKA-ERROR DITO: yung getSkin()/texture lookup sa extractRenderState(), dahil
 * madalas nagbabago ang bahaging ito ng Minecraft sa mga bagong bersyon. Kung may error dito,
 * i-Ctrl+click yung getSkin() sa IDE para makita kung ano talaga ang tamang method/field name
 * ng PlayerSkin sa bersyon na ito.
 */
public class ShadowCloneRenderer
        extends HumanoidMobRenderer<ShadowCloneEntity, ShadowCloneRenderState, HumanoidModel<ShadowCloneRenderState>> {

    private static final Identifier FALLBACK_SKIN =
            Identifier.fromNamespaceAndPath("minecraft", "textures/entity/player/wide/steve.png");

    public ShadowCloneRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModModelLayers.SHADOW_CLONE)), 0.5F);
        addLayer(new JutsuHandLayer<>(this));
    }

    @Override
    public ShadowCloneRenderState createRenderState() {
        return new ShadowCloneRenderState();
    }

    @Override
    public void extractRenderState(ShadowCloneEntity clone, ShadowCloneRenderState state, float partialTick) {
        super.extractRenderState(clone, state, partialTick);

        state.setData(SwordPose.KEY, JutsuVfx.pose(clone, partialTick));
        state.setData(JutsuVfx.RIGHT, JutsuVfx.castingHand(clone, HumanoidArm.RIGHT, partialTick));
        state.setData(JutsuVfx.LEFT, JutsuVfx.castingHand(clone, HumanoidArm.LEFT, partialTick));
        state.skinTexture = FALLBACK_SKIN;

        if (clone.getOwnerUUID() != null
                && clone.level().getPlayerByUUID(clone.getOwnerUUID()) instanceof AbstractClientPlayer ownerPlayer) {
            state.skinTexture = ownerPlayer.getSkin().body().texturePath();
        }
    }

    /** Kaparehong hilig ng katawan ng player habang nagju-jutsu (AvatarRendererMixin). */
    @Override
    protected void setupRotations(ShadowCloneRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        poseStack.rotate(Axis.XP.rotationDegrees(-state.getDataOrDefault(SwordPose.KEY, SwordPose.NONE).lean()));
    }

    @Override
    public Identifier getTextureLocation(ShadowCloneRenderState state) {
        return state.skinTexture;
    }
}