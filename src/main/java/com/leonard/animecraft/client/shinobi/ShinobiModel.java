package com.leonard.animecraft.client.shinobi;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Ulo at ilong ng villager, pero hiwalay ang mga braso para makahawak ng espada. */
public class ShinobiModel extends HumanoidModel<ShinobiRenderState> {
    static final float LEAN = 22; // degrees na yuko habang tumatakbo
    private final ModelPart leftTail;
    private final ModelPart rightTail;

    public ShinobiModel(ModelPart root) {
        super(root);
        leftTail = head.getChild("left_tail");
        rightTail = head.getChild("right_tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -10, -4, 8, 10, 8)
                .texOffs(24, 0).addBox(-1, -3, -6, 2, 4, 2, new CubeDeformation(0.3F)) // ilong sa ilalim ng maskara
                .texOffs(0, 18).addBox(-4, -9, -4, 8, 2, 8, new CubeDeformation(0.65F)) // headband
                .texOffs(32, 18).addBox(-2.5F, -9.5F, -5.2F, 5, 3, 1), PartPose.ZERO); // bakal na plaka
        head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4, -10, -4, 8, 10, 8, new CubeDeformation(0.4F)), PartPose.ZERO);
        head.addOrReplaceChild("left_tail", CubeListBuilder.create()
                .texOffs(46, 18).addBox(-1, 0, 0, 2, 8, 0), PartPose.offsetAndRotation(1, -8, 4.7F, 0.3F, 0, -0.25F));
        head.addOrReplaceChild("right_tail", CubeListBuilder.create()
                .texOffs(46, 18).addBox(-1, 0, 0, 2, 8, 0), PartPose.offsetAndRotation(-1, -8, 4.7F, 0.3F, 0, 0.25F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-4, 0, -2, 8, 12, 4)
                .texOffs(24, 28).addBox(-4, 0, -2, 8, 16, 4, new CubeDeformation(0.4F)) // damit na may laylayan
                .texOffs(16, 48).addBox(-4, -1, -3, 8, 3, 6, new CubeDeformation(0.3F)), PartPose.ZERO); // bandana sa leeg
        body.addOrReplaceChild("sheath", CubeListBuilder.create()
                .texOffs(48, 44).addBox(-1, -8, -1, 2, 16, 2), PartPose.offsetAndRotation(0, 6, 3.6F, 0, 0, 0.75F));

        limb(root, "right_arm", 48, 28, -3, -2, -5, 2, false);
        limb(root, "left_arm", 48, 28, -1, -2, 5, 2, true);
        limb(root, "right_leg", 0, 44, -2, 0, -1.9F, 12, false);
        limb(root, "left_leg", 0, 44, -2, 0, 1.9F, 12, true);
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void limb(PartDefinition root, String name, int u, int v, float x, float y, float px, float py,
                             boolean mirror) {
        root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(u, v).mirror(mirror)
                .addBox(x, y, -2, 4, 12, 4), PartPose.offset(px, py, 0));
    }

    @Override
    public void setupAnim(ShinobiRenderState state) {
        super.setupAnim(state);
        float dash = state.dash * (1 - Mth.clamp(state.swingAnimation * 6, 0, 1)); // babalik ang braso kapag hihiwa
        rightArm.xRot = Mth.lerp(dash, rightArm.xRot, 1.25F);
        leftArm.xRot = Mth.lerp(dash, leftArm.xRot, 1.25F);
        rightArm.zRot = Mth.lerp(dash, rightArm.zRot, 0.2F);
        leftArm.zRot = Mth.lerp(dash, leftArm.zRot, -0.2F);
        head.xRot -= state.dash * LEAN * Mth.DEG_TO_RAD; // nakatingin pa rin sa kalaban

        float speed = Math.min(state.walkAnimationSpeed, 1);
        float flutter = Mth.sin(state.ageInTicks * 0.12F) * 0.08F + Mth.sin(state.ageInTicks * 0.9F) * 0.15F * speed;
        leftTail.xRot = 0.3F + speed * 0.9F + flutter;
        rightTail.xRot = 0.3F + speed * 0.9F - flutter;
    }
}
