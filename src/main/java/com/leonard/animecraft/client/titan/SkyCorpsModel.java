package com.leonard.animecraft.client.titan;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Sundalong naka-coat na krema, asul-berdeng kapa, scarf na kahel at goggles na tanso. */
public class SkyCorpsModel extends HumanoidModel<SkyCorpsRenderState> {
    static final float LEAN = 60;
    private final ModelPart cape;

    public SkyCorpsModel(ModelPart root) {
        super(root);
        cape = body.getChild("cape");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(0, 32).addBox(-4, -7, -5, 8, 2, 1, new CubeDeformation(0.1F)), PartPose.ZERO); // goggles sa noo
        head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.4F)), PartPose.ZERO);
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4)
                .texOffs(16, 32).addBox(-4, 6, -2, 8, 9, 4, new CubeDeformation(0.4F))
                .texOffs(24, 48).addBox(-4, -1, -3, 8, 2, 6, new CubeDeformation(0.3F)), PartPose.ZERO);
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-5, 0, 0, 10, 10, 1), PartPose.offset(0, 0.5F, 2.4F));
        for (int side = -1; side <= 1; side += 2) {
            root.addOrReplaceChild(side < 0 ? "right_arm" : "left_arm", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(40, 16).addBox(side < 0 ? -3 : -1, -2, -2, 4, 12, 4), PartPose.offset(side * 5, 2, 0));
            root.addOrReplaceChild(side < 0 ? "right_leg" : "left_leg", CubeListBuilder.create().mirror(side > 0)
                    .texOffs(0, 16).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(side * 1.9F, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(SkyCorpsRenderState state) {
        super.setupAnim(state);
        float flight = state.flight;
        float flutter = Mth.sin(state.ageInTicks * 0.8F) * 0.12F * flight;
        cape.xRot = 0.08F + Math.min(state.walkAnimationSpeed, 1) * 0.5F * (1 - flight) + flight * 0.5F + flutter;
        if (flight > 0) {
            float arms = flight * (1 - Mth.clamp(state.swingAnimation * 6, 0, 1)); // magkasabay na hiwa ang dalawang blade
            head.xRot -= flight * LEAN * 0.8F * Mth.DEG_TO_RAD;
            rightArm.xRot = Mth.lerp(arms, rightArm.xRot, 0.9F);
            leftArm.xRot = Mth.lerp(arms, state.swingAnimation > 0 ? rightArm.xRot : leftArm.xRot, 0.9F);
            rightArm.zRot = Mth.lerp(arms, rightArm.zRot, 0.7F);
            leftArm.zRot = Mth.lerp(arms, leftArm.zRot, -0.7F);
            rightLeg.xRot = Mth.lerp(flight, rightLeg.xRot, 0.5F + flutter);
            leftLeg.xRot = Mth.lerp(flight, leftLeg.xRot, 0.15F - flutter);
        }
    }
}
