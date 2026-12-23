package com.leonard.animecraft;

import com.leonard.animecraft.ability.AbilityRegistry;
import com.leonard.animecraft.ability.PowerStyle;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.leonard.animecraft.gear.GearHands;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.*;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.jutsu.JutsuServer;
import com.leonard.animecraft.sword.SwordServer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;

public class Animecraft implements ModInitializer {
    public static final String MOD_ID = "animecraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        AbilityRegistry.bootstrap();
        ModItems.initialize();
        ModEntityTypes.initialize();
        GearServer.initialize();
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                GearHands.bladesDrawn(player) ? InteractionResult.FAIL : InteractionResult.PASS);
        ShadowflameEffects.initialize();
        KamuiEffects.initialize();
        SusanooEffects.initialize();
        SwordServer.initialize();
        JutsuServer.initialize();
        MoonGodDreamEffects.initialize();

        FabricDefaultAttributeRegistry.register(ModEntityTypes.SHADOW_CLONE, ShadowCloneEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ModEntityTypes.SUSANOO, SusanooEntity.createAttributes());

        LOGGER.info("Animecraft loaded with {} abilities across {} styles.",
                AbilityRegistry.all().size(), PowerStyle.values().length);
    }
}
