package com.leonard.animecraft.client.monster;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.client.ModModelLayers;
import com.leonard.animecraft.entity.MaskWraithEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

public class MaskWraithRenderer extends HumanoidMobRenderer<MaskWraithEntity, MaskWraithRenderState, MaskWraithModel> {
    private static final Identifier TEXTURE = Animecraft.id("textures/entity/mask_wraith.png");

    public MaskWraithRenderer(EntityRendererProvider.Context context) {
        super(context, new MaskWraithModel(context.bakeLayer(ModModelLayers.MASK_WRAITH)), 0.7F);
        addLayer(new GlowLayer<>(this, Animecraft.id("textures/entity/mask_wraith_glow.png")));
    }

    @Override
    public MaskWraithRenderState createRenderState() {
        return new MaskWraithRenderState();
    }

    @Override
    public void extractRenderState(MaskWraithEntity wraith, MaskWraithRenderState state, float partialTick) {
        super.extractRenderState(wraith, state, partialTick);
        state.charge = wraith.charge(partialTick);
    }

    @Override
    public Identifier getTextureLocation(MaskWraithRenderState state) {
        return TEXTURE;
    }
}
