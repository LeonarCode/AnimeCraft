package com.leonard.animecraft.client.guild;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Villager na naka-amerikana ng guild, may bandana at magulong buhok. */
public class GuildMageModel extends HumanoidModel<GuildMageRenderState> {
    private final ModelPart scarfTail;

    public GuildMageModel(ModelPart root) {
        super(root);
        scarfTail = body.getChild("scarf_tail");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -10, -4, 8, 10, 8)
                .texOffs(24, 0).addBox(-1, -3, -6, 2, 4, 2), PartPose.ZERO);
        PartDefinition hair = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4, -10, -4, 8, 10, 8, new CubeDeformation(0.45F)), PartPose.ZERO);
        float[][] spikes = {{-2.5F, -10, -2, -0.5F, -0.3F}, {2, -10, -1, -0.3F, 0.4F}, {0, -10, 2, -0.9F, 0}, {-3, -8, 3, -1.4F, -0.4F}, {3, -8, 3, -1.4F, 0.4F}};
        for (int i = 0; i < spikes.length; i++) {
            float[] s = spikes[i];
            hair.addOrReplaceChild("spike" + i, CubeListBuilder.create().texOffs(34, 50).addBox(-1.5F, -3.5F, -1.5F, 3, 4, 3),
                    PartPose.offsetAndRotation(s[0], s[1], s[2], s[3], 0, s[4]));
        }
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-4, 0, -2, 8, 12, 4)
                .texOffs(24, 28).addBox(-4, 0, -2, 8, 18, 4, new CubeDeformation(0.45F))
                .texOffs(0, 50).addBox(-4, -1, -3, 8, 3, 6, new CubeDeformation(0.35F)), PartPose.ZERO);
        body.addOrReplaceChild("scarf_tail", CubeListBuilder.create()
                .texOffs(28, 50).addBox(-1, 0, 0, 2, 10, 1), PartPose.offsetAndRotation(2.5F, 1, 3.2F, 0.2F, 0, -0.1F));
        for (String name : new String[]{"right_arm", "left_arm"}) {
            boolean left = name.startsWith("left");
            root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(48, 28).mirror(left)
                    .addBox(left ? -1 : -3, -2, -2, 4, 12, 4), PartPose.offset(left ? 5 : -5, 2, 0));
        }
        for (String name : new String[]{"right_leg", "left_leg"}) {
            boolean left = name.startsWith("left");
            root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(48, 44).mirror(left)
                    .addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(left ? 1.9F : -1.9F, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(GuildMageRenderState state) {
        super.setupAnim(state);
        float cast = state.cast;
        float pulse = Mth.sin(state.ageInTicks * 0.6F) * 0.04F * cast;
        // Nakaunat ang kanang palad sa magic circle, nakaalalay ang kaliwa.
        rightArm.xRot = Mth.lerp(cast, rightArm.xRot, head.xRot - 1.55F + pulse);
        rightArm.yRot = Mth.lerp(cast, rightArm.yRot, head.yRot - 0.2F);
        rightArm.zRot = Mth.lerp(cast, rightArm.zRot, 0);
        leftArm.xRot = Mth.lerp(cast, leftArm.xRot, head.xRot - 1.35F - pulse);
        leftArm.yRot = Mth.lerp(cast, leftArm.yRot, head.yRot + 0.55F);
        float speed = Math.min(state.walkAnimationSpeed, 1);
        scarfTail.xRot = 0.2F + speed * 0.9F + cast * 0.8F + Mth.sin(state.ageInTicks * (0.12F + cast * 0.5F)) * 0.12F;
    }
}
