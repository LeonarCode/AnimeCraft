package com.leonard.animecraft.client.dragon;

import com.leonard.animecraft.entity.dragon.DragonCommandPayload;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;

/** V at B: dalawang atake ng sinasakyang dragon. */
public final class DragonInput {
    private static final KeyMapping[] ATTACKS = {
            KeyMappingHelper.registerKeyMapping(new KeyMapping("key.animecraft.dragon_attack_1", InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY)),
            KeyMappingHelper.registerKeyMapping(new KeyMapping("key.animecraft.dragon_attack_2", InputConstants.KEY_B, KeyMapping.Category.GAMEPLAY))};

    private DragonInput() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            for (int slot = 0; slot < ATTACKS.length; slot++) {
                boolean pressed = false;
                while (ATTACKS[slot].consumeClick()) {
                    pressed = true;
                }
                if (pressed && client.player != null && client.player.getVehicle() instanceof ElementalDragonEntity) {
                    ClientPlayNetworking.send(new DragonCommandPayload(slot));
                }
            }
        });
    }
}
