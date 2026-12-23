package com.leonard.animecraft.client.monster;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Nakakubang espiritu: basag na maskarang kahoy, sungay ng usa, at mga brasong halos sumayad sa lupa. */
public class MaskWraithModel extends HumanoidModel<MaskWraithRenderState> {
    private static final float HUNCH = 0.45F;

    public MaskWraithModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -5, 8, 9, 8)
                .texOffs(32, 0).addBox(-5, -9, -7, 10, 11, 2), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition antler = head.addOrReplaceChild(side < 0 ? "right_antler" : "left_antler",
                    CubeListBuilder.create().texOffs(56, 0).addBox(-1, -8, -1, 2, 8, 2),
                    PartPose.offsetAndRotation(side * 3, -8, -3, 0.15F, 0, side * 0.6F));
            antler.addOrReplaceChild("branch", CubeListBuilder.create()
                    .texOffs(32, 13).addBox(side < 0 ? -5 : 0, -0.5F, -0.5F, 5, 1, 1),
                    PartPose.offsetAndRotation(0, -4, 0, 0, 0, side * -0.5F));
            antler.addOrReplaceChild("tip", CubeListBuilder.create()
                    .texOffs(56, 0).addBox(-1, -5, -1, 2, 5, 2, new CubeDeformation(-0.4F)),
                    PartPose.offsetAndRotation(0, -7.5F, 0, 0, 0, side * -0.8F));
        }
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-6, 0, -3, 12, 12, 7), PartPose.ZERO);
        body.addOrReplaceChild("tatters", CubeListBuilder.create()
                .texOffs(16, 39).addBox(-6, 0, 0, 12, 10, 1), PartPose.offsetAndRotation(0, 10, 3.2F, -0.3F, 0, 0));
        for (String name : new String[]{"right_arm", "left_arm"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create().mirror(name.startsWith("left"))
                    .texOffs(40, 17).addBox(-2, -2, -2, 4, 18, 4)
                    .texOffs(0, 50).addBox(-2, 16, -2, 4, 4, 1), PartPose.ZERO);
        }
        for (String name : new String[]{"right_leg", "left_leg"}) {
            root.addOrReplaceChild(name, CubeListBuilder.create().mirror(name.startsWith("left"))
                    .texOffs(0, 36).addBox(-2, 0, -2, 4, 9, 4), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(MaskWraithRenderState state) {
        super.setupAnim(state);
        float charge = state.charge;
        float sway = Mth.sin(state.ageInTicks * 0.07F);
        float hunch = HUNCH - 0.4F * charge; // tumitindig habang nag-iipon ng ungol
        body.setPos(0, 3.5F, -4 * (1 - charge) + 0.5F);
        body.xRot = hunch;
        head.setPos(0, 3.5F + sway * 0.3F, body.z - 1.5F);
        head.xRot -= 0.25F * charge;
        head.zRot = sway * 0.06F;
        rightArm.setPos(-7.8F, 5.5F, body.z);
        leftArm.setPos(7.8F, 5.5F, body.z);
        rightArm.xRot = rightArm.xRot * 0.6F - 0.15F + 0.9F * charge;
        leftArm.xRot = leftArm.xRot * 0.6F - 0.15F + 0.9F * charge;
        rightArm.zRot += 0.1F + 0.6F * charge;
        leftArm.zRot -= 0.1F + 0.6F * charge;
        rightLeg.setPos(-3, 15, 1);
        leftLeg.setPos(3, 15, 1);
    }
}
