package com.leonard.animecraft.client.titan;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Malapad na higanteng bato: malaking panga, tulis sa balikat, at umiilaw na core sa likod. 47 pixels ang taas. */
public class StonehideTitanModel extends EntityModel<StonehideTitanRenderState> {
    static final float HEIGHT = 47 / 16F; // sa blocks, bago palakihin
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public StonehideTitanModel(ModelPart root) {
        super(root);
        torso = root.getChild("torso");
        head = torso.getChild("head");
        jaw = head.getChild("jaw");
        rightArm = torso.getChild("right_arm");
        leftArm = torso.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition torso = root.addOrReplaceChild("torso", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-8, -10, -5, 16, 10, 10)
                .texOffs(0, 26).addBox(-12, -23, -7, 24, 13, 13)
                .texOffs(0, 80).addBox(-3.5F, -19.5F, 5, 7, 7, 3) // core
                .texOffs(36, 100).addBox(-8, -4, -5, 16, 9, 10, new CubeDeformation(0.6F)), PartPose.offset(0, 8, 0)); // lumot sa baywang
        PartDefinition head = torso.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(76, 22).addBox(-6, -9, -6, 12, 10, 11), PartPose.offset(0, -22, -5));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(74, 44).addBox(-7, -1, -8, 14, 5, 12), PartPose.offset(0, 0, 0));
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition arm = torso.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(0, 54).addBox(-4, -2, -4, 8, 16, 8)
                    .texOffs(76, 62).addBox(-5.5F, -5, -6, 11, 5, 12), PartPose.offset(side * 16, -19, 0));
            arm.addOrReplaceChild("fist", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(34, 62).addBox(-5, 0, -5, 10, 14, 10), PartPose.offsetAndRotation(0, 13, 0, -0.25F, 0, 0));
            for (int i = 0; i < 2; i++) {
                arm.addOrReplaceChild("spike" + i, CubeListBuilder.create().texOffs(22, 88).addBox(-1.5F, -7, -1.5F, 3, 8, 3),
                        PartPose.offsetAndRotation(side * (i * 4 - 1), -4, 3 - i * 5, i == 0 ? -0.35F : 0.2F, 0, side * (0.2F + i * 0.4F)));
            }
            root.addOrReplaceChild(side < 0 ? "right_leg" : "left_leg", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(0, 0).addBox(-4, 0, -4.5F, 8, 16, 9), PartPose.offset(side * 5.5F, 8, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(StonehideTitanRenderState state) {
        super.setupAnim(state);
        float speed = Math.min(state.walkAnimationSpeed, 1);
        float step = Mth.cos(state.walkAnimationPos * 0.35F) * speed;
        float breath = Mth.sin(state.ageInTicks * 0.05F);
        head.yRot = Mth.clamp(state.yRot, -50, 50) * Mth.DEG_TO_RAD;
        head.xRot = state.xRot * Mth.DEG_TO_RAD * 0.7F + 0.1F;
        jaw.xRot = 0.12F + breath * 0.06F + state.stomp * 0.5F + (state.swing > 0 ? 0.3F : 0);
        torso.zRot = step * 0.05F;
        torso.xRot = 0.08F + breath * 0.015F - state.stomp * 0.2F;
        rightLeg.xRot = step * 0.6F - state.stomp * 1.2F;
        leftLeg.xRot = -step * 0.6F;
        rightArm.xRot = -step * 0.4F - state.stomp * 0.7F;
        leftArm.xRot = step * 0.4F - state.stomp * 0.7F;
        rightArm.zRot = 0.12F + breath * 0.02F + state.stomp * 0.5F;
        leftArm.zRot = -0.12F - breath * 0.02F - state.stomp * 0.5F;
        if (state.swing > 0) { // itataas ang dalawang kamao saka ihahampas
            float slam = state.swing < 0.4F ? state.swing / 0.4F : 1 - (state.swing - 0.4F) / 0.6F;
            rightArm.xRot -= slam * 2.4F;
            leftArm.xRot -= slam * 2.4F;
            torso.xRot += (state.swing > 0.4F ? slam : 0) * 0.35F;
        }
    }
}
