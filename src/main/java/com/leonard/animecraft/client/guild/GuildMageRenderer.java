package com.leonard.animecraft.client.guild;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.entity.GuildMageEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

public class GuildMageRenderer extends HumanoidMobRenderer<GuildMageEntity, GuildMageRenderState, GuildMageModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/guild_mage.png");

    public GuildMageRenderer(EntityRendererProvider.Context context) {
        super(context, new GuildMageModel(context.bakeLayer(ModModelLayers.GUILD_MAGE)), 0.5F);
    }

    @Override
    public GuildMageRenderState createRenderState() {
        return new GuildMageRenderState();
    }

    @Override
    public void extractRenderState(GuildMageEntity mage, GuildMageRenderState state, float partialTick) {
        super.extractRenderState(mage, state, partialTick);
        state.cast = mage.cast(partialTick);
        if (mage.casting() != null) {
            state.element = mage.casting(); // nananatili ang kulay habang lumiliit ang circle
        }
        state.look = mage.getViewVector(partialTick);
        state.circle = GuildMageEntity.circle(mage.getEyePosition(partialTick), state.look).subtract(state.x, state.y, state.z);
    }

    @Override
    public void submit(GuildMageRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
        if (state.cast > 0.02F) {
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) -> MagicShapes.circle(pose, buffer,
                    state.circle, state.look, 0.95F * state.cast, state.ageInTicks * 2, state.cast, state.element.color));
        }
    }

    @Override
    public Identifier getTextureLocation(GuildMageRenderState state) {
        return TEXTURE;
    }
}
