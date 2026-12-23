package com.leonard.animecraft.client.susanoo;

import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.entity.SusanooEntity.Action;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Mandirigmang espiritu: helmet na may sungay, patong-patong na armor, at mahabang espada. */
public class SusanooModel extends HumanoidModel<SusanooRenderState> {
    private static final float HALF_PI = (float) (Math.PI / 2);

    private final ModelPart sword;

    public SusanooModel(ModelPart root) {
        super(root);
        this.sword = rightArm.getChild("sword");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(32, 0).addBox(-5, -9, -5, 10, 3, 10)
                .texOffs(80, 0).addBox(-1, -4, -7, 2, 2, 3)
                .texOffs(90, 0).addBox(-1, -14, -4.5F, 2, 6, 1), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            PartDefinition horn = head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", CubeListBuilder.create()
                            .texOffs(72, 0).addBox(-1, -6, -1, 2, 7, 2),
                    PartPose.offsetAndRotation(side * 4.5F, -8, -2, 0, 0, side * 0.75F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create()
                            .texOffs(72, 9).addBox(-0.5F, -5, -0.5F, 1, 5, 1),
                    PartPose.offsetAndRotation(0, -5.5F, 0, 0, 0, side * -0.6F));
        }

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-5, 0, -3, 10, 7, 6)
                .texOffs(32, 16).addBox(-4, 7, -2, 8, 5, 4)
                .texOffs(56, 16).addBox(-5, 10.5F, -3.5F, 10, 6, 1)
                .texOffs(56, 16).addBox(-5, 10.5F, 2.5F, 10, 6, 1)
                .texOffs(80, 16).addBox(-5.5F, 10.5F, -3, 1, 6, 6)
                .texOffs(80, 16).addBox(4.5F, 10.5F, -3, 1, 6, 6), PartPose.ZERO);
        for (int side : new int[]{-1, 1}) {
            body.addOrReplaceChild(side < 0 ? "right_flame" : "left_flame", CubeListBuilder.create()
                            .texOffs(0, 48).addBox(side < 0 ? -9 : 0, -8, 0, 9, 14, 1),
                    PartPose.offsetAndRotation(side * 2, 3, 3, 0, side * -0.5F, side * 0.35F));
        }

        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(48, 30).addBox(-3, -2, -2, 4, 12, 4)
                .texOffs(0, 30).addBox(-5, -4, -4, 6, 5, 8)
                .texOffs(28, 30).addBox(-4.5F, 1, -3.5F, 3, 3, 7)
                .texOffs(64, 30).addBox(-3.5F, 5, -2.5F, 5, 5, 5), PartPose.offset(-6, 2, 0));
        rightArm.addOrReplaceChild("sword", CubeListBuilder.create()
                .texOffs(40, 48).addBox(-0.5F, -0.5F, -3, 1, 1, 6)
                .texOffs(56, 48).addBox(-2, -1, -4, 4, 2, 1)
                .texOffs(0, 64).addBox(-0.5F, -1.5F, -28, 1, 3, 24), PartPose.offset(-1, 10, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(48, 30).addBox(-1, -2, -2, 4, 12, 4)
                .texOffs(0, 30).addBox(-1, -4, -4, 6, 5, 8)
                .texOffs(28, 30).addBox(1.5F, 1, -3.5F, 3, 3, 7)
                .texOffs(64, 30).addBox(-1.5F, 5, -2.5F, 5, 5, 5), PartPose.offset(6, 2, 0));

        for (int side : new int[]{-1, 1}) {
            root.addOrReplaceChild(side < 0 ? "right_leg" : "left_leg", CubeListBuilder.create()
                    .texOffs(84, 34).addBox(-2, 0, -2, 4, 12, 4)
                    .texOffs(100, 30).addBox(-2.5F, 6, -2.5F, 5, 6, 5), PartPose.offset(side * 2.2F, 12, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(SusanooRenderState state) {
        super.setupAnim(state);
        float breath = Mth.sin(state.ageInTicks * 0.07F) * 0.04F;
        rightLeg.xRot = 0;
        leftLeg.xRot = 0;
        head.xRot = state.aimPitch * 0.6F;
        pose(rightArm, -0.25F + breath, 0, 0.22F);
        pose(leftArm, -0.1F - breath, 0, -0.22F);
        sword.xRot = 0.45F;
        sword.visible = state.action != Action.BOW;

        if (state.action == Action.BOW) {
            bow(state);
        } else if (state.action != Action.NONE) {
            slash(state);
        }
    }

    private void slash(SusanooRenderState state) {
        float time = state.actionTime;
        float raise = ease(time / 2);
        float sweep = ease((time - 1.5F) / 4);
        float recover = ease((time - 8) / 5);
        float direction = state.action == Action.SLASH_LEFT ? 1 : -1; // +yRot ang kanan ng higante
        float turn = direction * Mth.lerp(sweep, 1.25F, -1.25F);
        float held = raise * (1 - recover);

        rightArm.xRot = Mth.lerp(held, rightArm.xRot, -1.45F + state.aimPitch);
        rightArm.yRot = held * turn;
        rightArm.zRot = Mth.lerp(held, rightArm.zRot, 0);
        sword.xRot = Mth.lerp(held, sword.xRot, 1.4F); // kahanay ng braso, para buong haba ang abot
        body.yRot = held * turn * 0.35F;
        leftArm.xRot = Mth.lerp(held, leftArm.xRot, 0.6F);
        leftArm.zRot = Mth.lerp(held, leftArm.zRot, -0.5F);
    }

    private void bow(SusanooRenderState state) {
        float time = state.actionTime;
        float raise = ease(time / 5) * (1 - ease((time - SusanooEntity.BOW_TICKS + 4) / 4));
        boolean released = time >= SusanooEntity.DRAW_TICKS;
        float pull = released ? 1.35F : Mth.lerp(SusanooVfx.draw(time), -0.75F, 0.85F);
        float recoil = released ? Math.max(0, 1 - (time - SusanooEntity.DRAW_TICKS) / 4) * 0.18F : 0;

        leftArm.xRot = Mth.lerp(raise, leftArm.xRot, -HALF_PI + state.aimPitch - recoil);
        leftArm.yRot = raise * 0.12F;
        leftArm.zRot = Mth.lerp(raise, leftArm.zRot, 0);
        rightArm.xRot = Mth.lerp(raise, rightArm.xRot, -HALF_PI + state.aimPitch);
        rightArm.yRot = raise * pull;
        rightArm.zRot = Mth.lerp(raise, rightArm.zRot, 0);
        body.yRot = raise * 0.25F * (released ? 1 : SusanooVfx.draw(time));
        rightLeg.xRot = raise * 0.35F;
        leftLeg.xRot = raise * -0.35F;
    }

    private static void pose(ModelPart part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }

    private static float ease(float t) {
        float c = Mth.clamp(t, 0, 1);
        return c * c * (3 - 2 * c);
    }
}
