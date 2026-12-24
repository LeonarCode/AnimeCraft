package com.leonard.animecraft.client.titan;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.client.sword.SwordPose;
import com.leonard.animecraft.titan.TitanForm;
import com.leonard.animecraft.titan.TitanShift;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Pagguhit ng titan sa halip na player: buong katawan sa third person, mga braso sa first person. */
public record ShiftedTitan(TitanForm.Action action, float time) {
    public static final RenderStateDataKey<ShiftedTitan> KEY = RenderStateDataKey.create(() -> "animecraft shifted titan");
    static final ShiftedTitan IDLE = new ShiftedTitan(TitanForm.Action.IDLE, 0);

    private static final Identifier TEXTURE = Animecraft.id("textures/entity/shifted_titan.png");
    private static final Identifier GLOW = Animecraft.id("textures/entity/shifted_titan_glow.png");
    private static ShiftedTitanModel model;
    // Hiwalay bawat braso: mamaya pa iguguhit ang mga ito, kaya hindi puwedeng maghati sa iisang pose.
    private static ShiftedTitanModel rightArm;
    private static ShiftedTitanModel leftArm;

    public static void bake(EntityModelSet models) {
        model = new ShiftedTitanModel(models.bakeLayer(ModModelLayers.SHIFTED_TITAN));
        rightArm = new ShiftedTitanModel(models.bakeLayer(ModModelLayers.SHIFTED_TITAN));
        leftArm = new ShiftedTitanModel(models.bakeLayer(ModModelLayers.SHIFTED_TITAN));
    }

    /** Null kapag tao (kasama ang sandaling kumakagat pa lang). */
    public static ShiftedTitan of(Player player, float partialTick) {
        TitanForm form = player.getAttached(TitanShift.FORM);
        return form == null || form.action() == TitanForm.Action.BITE ? null
                : new ShiftedTitan(form.action(), time(player, form, partialTick));
    }

    private static float time(Player player, TitanForm form, float partialTick) {
        return Math.max(0, player.level().getGameTime() - form.since() + partialTick);
    }

    /** Itinataas ang kanang kamay sa bibig bago tumama ang kidlat. */
    public static SwordPose bite(Player player, float partialTick) {
        TitanForm form = player.getAttached(TitanShift.FORM);
        if (form == null || form.action() != TitanForm.Action.BITE) {
            return SwordPose.NONE;
        }
        float t = ShiftedTitanModel.ease(time(player, form, partialTick) / 5);
        return new SwordPose(t, -2.2F, 0.75F, 0.15F, -0.2F, 6 * t, 0);
    }

    public static void submit(ShiftedTitan titan, AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector collector) {
        poseStack.pushPose();
        poseStack.scale(state.scale, state.scale, state.scale);
        poseStack.rotate(Axis.YP.rotationDegrees(180 - state.bodyRot));
        float size = 1.8F / ShiftedTitanModel.HEIGHT; // katapat ng hitbox
        poseStack.scale(-size, -size, size);
        poseStack.translate(0, -1.501F, 0);
        int overlay = LivingEntityRenderer.getOverlayCoords(state, 0);
        collector.submitModel(model, state, poseStack, RenderTypes.entityCutout(TEXTURE), state.lightCoords, overlay, state.outlineColor);
        collector.order(1).submitModel(model, state, poseStack, RenderTypes.eyes(GLOW), state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    /** Isang braso sa first person; ang poseStack ay nasa mata, -z ang harap. */
    public static void submitArm(ShiftedTitan titan, AvatarRenderState state, boolean right, PoseStack poseStack,
                                 SubmitNodeCollector collector, int light) {
        float side = right ? 1 : -1;
        float time = titan.time();
        float out = 0;
        float back = 0;
        float raise = 0;
        float drop = 0;
        switch (titan.action()) {
            case PUNCH_RIGHT, PUNCH_LEFT -> {
                if (right == (titan.action() == TitanForm.Action.PUNCH_RIGHT)) {
                    back = ShiftedTitanModel.ease(time / 3) * (1 - ShiftedTitanModel.ease((time - 3) / 2));
                    out = ShiftedTitanModel.ease((time - 3) / 2) * (1 - ShiftedTitanModel.ease((time - 7) / 6));
                }
            }
            case SMASH -> {
                if (right) {
                    float down = ShiftedTitanModel.ease((time - 12) / 3);
                    raise = ShiftedTitanModel.ease(time / 10) * (1 - down);
                    drop = down * (1 - ShiftedTitanModel.ease((time - 20) / 8));
                }
            }
            case RISE -> raise = ShiftedTitanModel.ease((time - 6) / 6) * (1 - ShiftedTitanModel.ease((time - 23) / 7)) * 0.35F;
            default -> {
            }
        }
        float bob = Mth.cos(state.walkAnimationPos * 0.33F) * Math.min(state.walkAnimationSpeed, 1) * 0.05F * side;
        poseStack.pushPose();
        poseStack.translate(side * (0.62F - out * 0.3F - drop * 0.3F), -0.62F + bob + raise * 0.34F + drop * 0.2F + out * 0.12F,
                -0.05F + back * 0.25F - out * 0.45F - raise * 0.35F - drop * 0.55F);
        poseStack.rotate(Axis.YP.rotationDegrees(side * (8 + out * 6 + drop * 10)));
        poseStack.rotate(Axis.XP.rotationDegrees(102 + raise * 24 - drop * 12 - out * 6));
        poseStack.scale(-0.42F, -0.42F, 0.42F); // y pababa sa model
        ShiftedTitanModel arms = right ? rightArm : leftArm;
        arms.setupAnim(state);
        var arm = arms.arm(right);
        arm.setPos(0, 0, 0);
        arm.setRotation(0, 0, 0);
        arm.getChild("forearm").setRotation(-0.35F * (1 - out) * (1 - drop), 0, 0);
        collector.submitModelPart(arm, poseStack, RenderTypes.entityCutout(TEXTURE), light, OverlayTexture.NO_OVERLAY, null);
        poseStack.popPose();
    }
}
