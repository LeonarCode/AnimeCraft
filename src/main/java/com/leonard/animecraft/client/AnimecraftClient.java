package com.leonard.animecraft.client;

import com.leonard.animecraft.client.gear.CableRenderer;
import com.leonard.animecraft.client.gear.GearInput;
import com.leonard.animecraft.client.gear.GearLayer;
import com.leonard.animecraft.client.gear.GearVisuals;
import com.leonard.animecraft.client.gear.SpeedLines;
import com.leonard.animecraft.client.jutsu.JutsuHandLayer;
import com.leonard.animecraft.client.jutsu.JutsuVfx;
import com.leonard.animecraft.client.jutsu.RasenshurikenRenderer;
import com.leonard.animecraft.client.eye.EyeVfx;
import com.leonard.animecraft.client.eye.GravityTombRenderer;
import com.leonard.animecraft.client.eye.KamuiRenderer;
import com.leonard.animecraft.client.eye.ShadowflameBurstRenderer;
import com.leonard.animecraft.client.ki.DivineRepulsionRenderer;
import com.leonard.animecraft.client.ki.KiVfx;
import com.leonard.animecraft.client.ki.SpiritBombRenderer;
import com.leonard.animecraft.client.ki.SupernovaRenderer;
import com.leonard.animecraft.client.ki.DuskLanceRenderer;
import com.leonard.animecraft.client.ki.TurtleWaveRenderer;
import com.leonard.animecraft.client.susanoo.SusanooArrowRenderer;
import com.leonard.animecraft.client.susanoo.SusanooModel;
import com.leonard.animecraft.client.susanoo.SusanooRenderer;
import com.leonard.animecraft.client.susanoo.SusanooVfx;
import com.leonard.animecraft.client.dragon.DragonInput;
import com.leonard.animecraft.client.dragon.DragonRenderer;
import com.leonard.animecraft.client.empress.BlackRodRenderer;
import com.leonard.animecraft.client.empress.PaleEmpressModel;
import com.leonard.animecraft.client.empress.PaleEmpressRenderer;
import com.leonard.animecraft.client.guild.GuildMageModel;
import com.leonard.animecraft.client.guild.GuildMageRenderer;
import com.leonard.animecraft.client.guild.MagicSpellRenderer;
import com.leonard.animecraft.client.guild.MagicVfx;
import com.leonard.animecraft.client.monster.ElementalSlimeRenderer;
import com.leonard.animecraft.client.monster.MaskWraithModel;
import com.leonard.animecraft.client.monster.MaskWraithRenderer;
import com.leonard.animecraft.client.monster.NightDemonModel;
import com.leonard.animecraft.client.monster.NightDemonRenderer;
import com.leonard.animecraft.client.shinobi.ShinobiModel;
import com.leonard.animecraft.client.shinobi.ShinobiRenderer;
import com.leonard.animecraft.client.sword.SwordVfx;
import com.leonard.animecraft.client.tenroot.TenrootRenderer;
import com.leonard.animecraft.client.titan.ShiftedTitan;
import com.leonard.animecraft.client.titan.ShiftedTitanModel;
import com.leonard.animecraft.client.titan.StonehideTitanModel;
import com.leonard.animecraft.client.titan.StonehideTitanRenderer;
import com.leonard.animecraft.client.titan.SkyCorpsModel;
import com.leonard.animecraft.client.titan.SkyCorpsRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import com.leonard.animecraft.entity.ModEntityTypes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class AnimecraftClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        SpiritBombDarkness.initialize();
        SupernovaGlow.initialize();
        MoonDreamSky.initialize();
        GearInput.initialize();
        GearVisuals.initialize();
        CableRenderer.initialize();
        SpeedLines.initialize();
        SusanooVfx.initialize();
        SwordVfx.initialize();
        JutsuVfx.initialize();
        KiVfx.initialize();
        MagicVfx.initialize();
        EyeVfx.initialize();
        ModelLayerRegistry.registerModelLayer(ModModelLayers.SHIFTED_TITAN, ShiftedTitanModel::createLayer);
        ModelLayerRegistry.registerModelLayer(ModModelLayers.VERTICAL_GEAR, GearLayer::createLayer);
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatarRenderer) {
                helper.register(new GearLayer<>(avatarRenderer, context.getModelSet()));
                helper.register(new JutsuHandLayer<>(avatarRenderer));
                ShiftedTitan.bake(context.getModelSet());
            }
        });
        EntityRenderers.register(ModEntityTypes.KUNAI, KunaiRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SHADOW_CLONE, ModModelLayers::createShadowCloneLayer);
        EntityRenderers.register(ModEntityTypes.SHADOW_CLONE, ShadowCloneRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SHINOBI, ShinobiModel::createLayer);
        EntityRenderers.register(ModEntityTypes.SHINOBI, ShinobiRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.NIGHT_DEMON, NightDemonModel::createLayer);
        EntityRenderers.register(ModEntityTypes.NIGHT_DEMON, NightDemonRenderer::new);
        ModelLayerRegistry.registerModelLayer(ModModelLayers.MASK_WRAITH, MaskWraithModel::createLayer);
        EntityRenderers.register(ModEntityTypes.MASK_WRAITH, MaskWraithRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.STONEHIDE_TITAN, StonehideTitanModel::createLayer);
        EntityRenderers.register(ModEntityTypes.STONEHIDE_TITAN, StonehideTitanRenderer::new);
        ModelLayerRegistry.registerModelLayer(ModModelLayers.SKY_CORPS, SkyCorpsModel::createLayer);
        EntityRenderers.register(ModEntityTypes.SKY_CORPS, SkyCorpsRenderer::new);

        ModelLayerRegistry.registerModelLayer(ModModelLayers.GUILD_MAGE, GuildMageModel::createLayer);
        EntityRenderers.register(ModEntityTypes.GUILD_MAGE, GuildMageRenderer::new);
        EntityRenderers.register(ModEntityTypes.MAGIC_SPELL, MagicSpellRenderer::new);
        ModelLayerRegistry.registerModelLayer(ModModelLayers.PALE_EMPRESS, PaleEmpressModel::createLayer);
        EntityRenderers.register(ModEntityTypes.PALE_EMPRESS, PaleEmpressRenderer::new);
        EntityRenderers.register(ModEntityTypes.BLACK_ROD, BlackRodRenderer::new);

        ElementalSlimeRenderer.initialize();
        DragonRenderer.initialize();
        DragonInput.initialize();
        TenrootRenderer.initialize();

        ModelLayerRegistry.registerModelLayer(ModModelLayers.SUSANOO, SusanooModel::createLayer);
        EntityRenderers.register(ModEntityTypes.SUSANOO, SusanooRenderer::new);

        EntityRenderers.register(ModEntityTypes.SUSANOO_ARROW, SusanooArrowRenderer::new);

        EntityRenderers.register(ModEntityTypes.WIND_BLADE_BOMB, RasenshurikenRenderer::new);

        EntityRenderers.register(ModEntityTypes.DIVINE_REPULSION, DivineRepulsionRenderer::new);
        EntityRenderers.register(ModEntityTypes.GRAVITY_TOMB, GravityTombRenderer::new);
        EntityRenderers.register(ModEntityTypes.KAMUI, KamuiRenderer::new);
        EntityRenderers.register(ModEntityTypes.SHADOWFLAME_BURST, ShadowflameBurstRenderer::new);
        EntityRenderers.register(ModEntityTypes.SPIRIT_BOMB, SpiritBombRenderer::new);
        EntityRenderers.register(ModEntityTypes.SUPERNOVA, SupernovaRenderer::new);
        EntityRenderers.register(ModEntityTypes.TURTLE_WAVE, TurtleWaveRenderer::new);
        EntityRenderers.register(ModEntityTypes.DUSK_LANCE, DuskLanceRenderer::new);
    }
}