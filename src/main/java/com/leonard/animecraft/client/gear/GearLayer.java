package com.leonard.animecraft.client.gear;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;

/** 3D na bahagi ng gear: kahon ng talim at tangke ng gas sa magkabilang balakang, makina sa likod. */
public final class GearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/vertical_gear.png");

    private final Model.Simple model;

    public GearLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
        super(parent);
        this.model = new Model.Simple(models.bakeLayer(ModModelLayers.VERTICAL_GEAR), RenderTypes::entityCutout);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int side : new int[]{-1, 1}) {
            String name = side < 0 ? "right" : "left";
            PartDefinition box = root.addOrReplaceChild(name + "_sheath", CubeListBuilder.create()
                            .texOffs(0, 0).addBox(-1, 0, -3, 2, 4, 12),
                    PartPose.offsetAndRotation(side * 5.4F, 11.0F, 0.0F, -0.32F, side * 0.08F, 0.0F));
            box.addOrReplaceChild(name + "_tank", CubeListBuilder.create()
                    .texOffs(0, 16).addBox(-1, -2, -2, 2, 2, 9), PartPose.ZERO);
            box.addOrReplaceChild(name + "_launcher", CubeListBuilder.create()
                    .texOffs(24, 22).addBox(-0.5F, 0.5F, -6, 1, 1, 3), PartPose.ZERO);
        }
        root.addOrReplaceChild("engine", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-3, 9, 2, 6, 3, 3), PartPose.ZERO);
        root.addOrReplaceChild("fan", CubeListBuilder.create()
                .texOffs(24, 16).addBox(-1.5F, -1.5F, 0, 3, 3, 1), PartPose.offset(0, 10.5F, 5));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                       float yRot, float xRot) {
        if (state.isInvisible || !state.chestEquipment.is(ModItems.VERTICAL_GEAR)) {
            return;
        }
        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        collector.submitModel(model, Unit.INSTANCE, poseStack, RenderTypes.entityCutout(TEXTURE), light,
                OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
