package com.leonard.animecraft.client.empress;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Puting babae: maliliit na sungay, mahabang kimono, at buhok na lampas-paa na umaalon sa limang bahagi. */
public class PaleEmpressModel extends HumanoidModel<PaleEmpressRenderState> {
    private static final int SEGMENTS = 5;
    private static final int LOCKS = 3;
    private final ModelPart[] back = new ModelPart[SEGMENTS];
    private final ModelPart[] rightLock = new ModelPart[LOCKS];
    private final ModelPart[] leftLock = new ModelPart[LOCKS];
    private final ModelPart skirt;
    private final ModelPart thirdEye;

    public PaleEmpressModel(ModelPart root) {
        super(root);
        chain(head, "back", back);
        chain(head, "right_lock", rightLock);
        chain(head, "left_lock", leftLock);
        skirt = body.getChild("skirt");
        thirdEye = head.getChild("third_eye");
    }

    private static void chain(ModelPart parent, String name, ModelPart[] parts) {
        for (int i = 0; i < parts.length; i++) {
            parent = parts[i] = parent.getChild(name + i);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.ZERO);
        head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.4F)), PartPose.ZERO);
        // Pulang mata sa noo; lumalabas lang kapag nakakain na ng bunga.
        head.addOrReplaceChild("third_eye", CubeListBuilder.create()
                .texOffs(56, 16).addBox(-1.5F, -1.5F, -0.5F, 3, 3, 1, new CubeDeformation(-0.15F)), PartPose.offset(0, -6.3F, -4.35F));
        for (int side = -1; side <= 1; side += 2) {
            PartDefinition horn = head.addOrReplaceChild(side < 0 ? "right_horn" : "left_horn", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-1, -3, -1, 2, 3, 2, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(side * 2.4F, -7.8F, -2, -0.25F, 0, side * 0.35F));
            horn.addOrReplaceChild("tip", CubeListBuilder.create()
                    .texOffs(0, 0).addBox(-1, -3, -1, 2, 3, 2, new CubeDeformation(-0.5F)),
                    PartPose.offsetAndRotation(0, -2.2F, 0, 0.35F, 0, side * -0.3F));
            PartDefinition lock = head;
            for (int i = 0; i < LOCKS; i++) {
                lock = lock.addOrReplaceChild((side < 0 ? "right_lock" : "left_lock") + i, CubeListBuilder.create()
                        .texOffs(24, 52).addBox(-1, 0, -0.5F, 2, 7, 1),
                        i == 0 ? PartPose.offset(side * 3.6F, -3, -4.1F) : PartPose.offset(0, 6.8F, 0));
            }
        }
        PartDefinition hair = head;
        for (int i = 0; i < SEGMENTS; i++) {
            hair = hair.addOrReplaceChild("back" + i, CubeListBuilder.create()
                    .texOffs(0, 52).addBox(-5, 0, -1, 10, 8, 2, new CubeDeformation(i == 0 ? 0 : i * 0.22F, 0.1F, i * 0.12F)),
                    i == 0 ? PartPose.offset(0, -5, 4.2F) : PartPose.offset(0, 7.8F, 0));
        }
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(16, 16).addBox(-4, 0, -2, 8, 12, 4), PartPose.ZERO);
        body.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-5, 0, -3, 10, 14, 6), PartPose.offset(0, 9.5F, 0));
        for (String name : new String[]{"right_arm", "left_arm"}) {
            boolean left = name.startsWith("left");
            PartDefinition arm = root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(40, 16).mirror(left)
                    .addBox(left ? -1 : -2, -2, -2, 3, 12, 4), PartPose.offset(left ? 5 : -5, 2, 0));
            arm.addOrReplaceChild("sleeve", CubeListBuilder.create().texOffs(32, 32).mirror(left)
                    .addBox(-2.5F, 0, -2, 5, 7, 6), PartPose.offset(left ? 0.5F : -0.5F, 2.5F, 0));
        }
        for (String name : new String[]{"right_leg", "left_leg"}) {
            boolean left = name.startsWith("left");
            root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 16).mirror(left)
                    .addBox(-2, 0, -2, 4, 12, 4, new CubeDeformation(-0.1F)), PartPose.offset(left ? 1.9F : -1.9F, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(PaleEmpressRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float drift = Mth.clamp(state.speed * 3, 0, 1);
        // Lumulutang: magkadikit ang paa at nakaturo pababa.
        rightLeg.xRot = 0.12F + drift * 0.4F;
        leftLeg.xRot = 0.22F + drift * 0.4F;
        rightLeg.yRot = leftLeg.yRot = 0;
        rightLeg.zRot = leftLeg.zRot = 0;
        skirt.xRot = drift * 0.45F + Mth.sin(age * 0.08F) * 0.04F;

        float sway = Mth.sin(age * 0.07F) * 0.05F;
        rightArm.xRot = Mth.lerp(state.aim, -0.25F + sway, head.xRot - 1.6F);
        rightArm.yRot = Mth.lerp(state.aim, 0, head.yRot - 0.1F);
        rightArm.zRot = Mth.lerp(state.aim, 0.35F + sway, 0);
        leftArm.xRot = -0.25F - sway;
        leftArm.yRot = 0;
        leftArm.zRot = -0.35F - sway;
        // Nakabuka ang dalawang braso habang sumusugod ang buhok.
        rightArm.zRot = Mth.lerp(state.hair, rightArm.zRot, 1.0F);
        leftArm.zRot = Mth.lerp(state.hair, leftArm.zRot, -1.0F);

        // Nakataas ang dalawang kamay sa ilalim ng itim na bola.
        float lift = Math.min(1, state.orb * 4);
        rightArm.xRot = Mth.lerp(lift, rightArm.xRot, -2.9F);
        leftArm.xRot = Mth.lerp(lift, leftArm.xRot, -2.9F);
        rightArm.zRot = Mth.lerp(lift, rightArm.zRot, 0.25F);
        leftArm.zRot = Mth.lerp(lift, leftArm.zRot, -0.25F);
        thirdEye.visible = state.ascended;
        float flare = state.ascended ? 0.2F : 0; // umaangat ang buhok sa lakas

        for (int i = 0; i < SEGMENTS; i++) {
            float wave = Mth.sin(age * 0.09F - i * 0.8F);
            back[i].xRot = (i == 0 ? 0.12F - head.xRot : 0.03F) + wave * (0.03F + i * 0.02F) + drift * 0.14F + state.hair * 0.22F + flare;
            back[i].zRot = Mth.sin(age * 0.06F - i * 0.7F) * 0.03F * (i + 1);
        }
        for (int i = 0; i < LOCKS; i++) {
            float wave = Mth.sin(age * 0.09F - i * 0.9F) * 0.05F * (i + 1);
            rightLock[i].xRot = leftLock[i].xRot = (i == 0 ? -head.xRot : 0) + wave - state.hair * 0.15F;
            rightLock[i].zRot = 0.03F + wave * 0.5F;
            leftLock[i].zRot = -0.03F - wave * 0.5F;
        }
    }
}
