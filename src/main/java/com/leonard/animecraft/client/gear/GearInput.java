package com.leonard.animecraft.client.gear;

import com.leonard.animecraft.client.titan.TitanInput;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.gear.GearHands;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.gear.ReleaseCablePayload;
import com.leonard.animecraft.gear.ToggleBladesPayload;
import com.leonard.animecraft.item.SusanooDismissPayload;
import com.leonard.animecraft.titan.TitanCommandPayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** R: bitawan ang naunang cable. Sneak: bitawan lahat. G: tapusin ang titan o ang Susanoo; kung wala, itago o ilabas ang mga espada. Ang right-click ay nasa MinecraftUseMixin. */
public final class GearInput {
    private static final KeyMapping RELEASE = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.animecraft.release_cable", InputConstants.KEY_R, KeyMapping.Category.GAMEPLAY));

    private static final KeyMapping TOGGLE_BLADES = KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key.animecraft.toggle_blades", InputConstants.KEY_G, KeyMapping.Category.GAMEPLAY));

    private static boolean wasSneaking;

    private GearInput() {
    }

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(GearInput::tick);
    }

    private static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null) {
            GearFlight.reset();
            wasSneaking = false;
            return;
        }
        boolean pressed = false;
        while (RELEASE.consumeClick()) {
            pressed = true;
        }
        boolean toggled = false;
        while (TOGGLE_BLADES.consumeClick()) {
            toggled = true;
        }
        if (toggled && TitanInput.command(player, TitanCommandPayload.REVERT)) {
            toggled = false; // titan muna bago ang iba
        } else if (toggled && SusanooEntity.of(player) != null) {
            ClientPlayNetworking.send(SusanooDismissPayload.INSTANCE);
        } else if (toggled && GearHands.isWearing(player)) {
            ClientPlayNetworking.send(ToggleBladesPayload.INSTANCE);
        }
        boolean sneaking = player.input.keyPresses.shift();
        boolean newSneak = sneaking && !wasSneaking;
        wasSneaking = sneaking;
        if (!GearHands.bladesDrawn(player) || !GearServer.state(player).attached()) {
            return;
        }
        if (newSneak) {
            ClientPlayNetworking.send(new ReleaseCablePayload(true));
        } else if (pressed) {
            ClientPlayNetworking.send(new ReleaseCablePayload(false));
        }
    }
}
