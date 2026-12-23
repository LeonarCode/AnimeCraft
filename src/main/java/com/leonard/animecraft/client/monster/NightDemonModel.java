package com.leonard.animecraft.client.monster;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

/** Oni na may sungay, mahabang buhok, sirang hakama at mahahabang kuko. */
public class NightDemonModel extends HumanoidModel<HumanoidRenderState> {
    public NightDemonModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.5F)), PartPose.ZERO);
        head.addOrReplaceChild("mane", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-5, 0, 0, 10, 12, 3), PartPose.offsetAndRotation(0, -7, 2.5F, 0.2F, 0, 0));
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", CubeListBuilder.create()
                    .texOffs(24, 0).addBox(-1, -5, -1, 2, 5, 2), PartPose.offsetAndRotation(side * 2.6F, -7.5F, -2.5F, 0.35F, 0, side * 0.35F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-0.5F, -3, -0.5F, 1, 3, 1), PartPose.offsetAndRotation(0, -4.6F, 0, -0.5F, 0, 0));
        }
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4)
                .texOffs(16, 34).addBox(-4, 9, -2, 8, 7, 4, new CubeDeformation(0.5F)), PartPose.ZERO);
        arm(root, "right_arm", -3, -5, false);
        arm(root, "left_arm", -1, 5, true);
        leg(root, "right_leg", -1.9F, false);
        leg(root, "left_leg", 1.9F, true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void arm(PartDefinition root, String name, float x, float px, boolean mirror) {
        root.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror)
                .texOffs(40, 16).addBox(x, -2, -2, 4, 14, 4)
                .texOffs(0, 34).addBox(x, 12, -2, 4, 4, 1), PartPose.offset(px, 2, 0));
    }

    private static void leg(PartDefinition root, String name, float px, boolean mirror) {
        root.addOrReplaceChild(name, CubeListBuilder.create().mirror(mirror)
                .texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(px, 12, 0));
    }

    @Override
    public void setupAnim(HumanoidRenderState state) {
        super.setupAnim(state);
        // Nakabukas ang mga kamay sa harap, handang mangalmot.
        float reach = 0.35F + 0.5F * Math.min(state.walkAnimationSpeed, 1);
        float breath = Mth.sin(state.ageInTicks * 0.1F) * 0.05F;
        rightArm.xRot -= reach + breath;
        leftArm.xRot -= reach - breath;
        rightArm.zRot += 0.25F;
        leftArm.zRot -= 0.25F;
    }
}
