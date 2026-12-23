package com.leonard.animecraft.client.shinobi;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.entity.ShinobiEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public class ShinobiRenderer extends HumanoidMobRenderer<ShinobiEntity, ShinobiRenderState, ShinobiModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/shinobi.png");

    public ShinobiRenderer(EntityRendererProvider.Context context) {
        super(context, new ShinobiModel(context.bakeLayer(ModModelLayers.SHINOBI)), 0.5F);
    }

    @Override
    public ShinobiRenderState createRenderState() {
        return new ShinobiRenderState();
    }

    @Override
    public void extractRenderState(ShinobiEntity shinobi, ShinobiRenderState state, float partialTick) {
        super.extractRenderState(shinobi, state, partialTick);
        state.dash = shinobi.isAggressive() ? Mth.clamp((state.walkAnimationSpeed - 0.3F) * 2.5F, 0, 1) : 0;
    }

    @Override
    protected void setupRotations(ShinobiRenderState state, PoseStack poseStack, float bodyRot, float scale) {
        super.setupRotations(state, poseStack, bodyRot, scale);
        poseStack.rotate(Axis.XP.rotationDegrees(-ShinobiModel.LEAN * state.dash)); // nakayukong takbo
    }

    @Override
    public Identifier getTextureLocation(ShinobiRenderState state) {
        return TEXTURE;
    }
}
