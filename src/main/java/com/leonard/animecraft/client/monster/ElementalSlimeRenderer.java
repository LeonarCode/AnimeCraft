package com.leonard.animecraft.client.monster;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.ElementalSlimeEntity;
import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractCubeMobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/** Katawan ng vanilla slime na may sariling balat bawat elemento at umiilaw na core sa loob. */
public class ElementalSlimeRenderer extends AbstractCubeMobRenderer<ElementalSlimeEntity, SlimeRenderState, SlimeModel> {
    private final Identifier texture;

    public ElementalSlimeRenderer(EntityRendererProvider.Context context, MagicElement element) {
        super(context, new SlimeModel(context.bakeLayer(ModelLayers.SLIME)));
        String path = "textures/entity/" + element.name().toLowerCase(Locale.ROOT) + "_slime";
        texture = Animecraft.id(path + ".png");
        addLayer(new Shell(this, new SlimeModel(context.bakeLayer(ModelLayers.SLIME_OUTER)), texture, Animecraft.id(path + "_glow.png")));
    }

    public static void initialize() {
        ModEntityTypes.SLIMES.forEach((element, type) ->
                EntityRenderers.register(type, context -> new ElementalSlimeRenderer(context, element)));
    }

    @Override
    protected void scale(SlimeRenderState state, PoseStack pose) {
        downscaleSlightly(pose);
        super.scale(state, pose);
    }

    @Override
    public Identifier getTextureLocation(SlimeRenderState state) {
        return texture;
    }

    @Override
    public SlimeRenderState createRenderState() {
        return new SlimeRenderState();
    }

    /** Ilaw ng core at balat; gaya ng SlimeOuterLayer, na nakapirmi sa berdeng texture ng vanilla. */
    private static final class Shell extends RenderLayer<SlimeRenderState, SlimeModel> {
        private final SlimeModel model;
        private final Identifier texture;
        private final RenderType glow;

        private Shell(RenderLayerParent<SlimeRenderState, SlimeModel> parent, SlimeModel model, Identifier texture, Identifier glow) {
            super(parent);
            this.model = model;
            this.texture = texture;
            this.glow = RenderTypes.eyes(glow);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, SlimeRenderState state, float yaw, float pitch) {
            boolean outline = state.appearsGlowing() && state.isInvisible;
            if (state.isInvisible && !outline) {
                return;
            }
            if (!outline) { // nauuna sa balat, para makita sa loob nito
                collector.order(1).submitModel(getParentModel(), state, pose, glow, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            }
            collector.order(2).submitModel(model, state, pose,
                    outline ? RenderTypes.outline(texture) : RenderTypes.entityTranslucent(texture),
                    light, LivingEntityRenderer.getOverlayCoords(state, 0), state.outlineColor);
        }
    }
}
