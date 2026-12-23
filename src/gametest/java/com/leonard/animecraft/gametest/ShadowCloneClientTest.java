package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.AABB;

/** Itsura ng mga clone: paglitaw, pagsunod, at pag-atake. */
public class ShadowCloneClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("clone")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            world.getServer().runCommand("time set 6000");
            world.getServer().runCommand("tp @a 0 -60 0 0 10");
            world.getServer().runCommand("item replace entity @a weapon.mainhand with animecraft:shadow_clone_seal");
            context.waitTicks(20);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                for (int i = 0; i < 5; i++) {
                    player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
                }
                if (player.getCooldowns().isOnCooldown(ModItems.SHADOW_CLONE_SEAL.getDefaultInstance())) {
                    throw new AssertionError("Shadow Clone must have no cooldown");
                }
            });
            context.waitTicks(4);
            context.takeScreenshot("clone_a_summon");
            context.waitTicks(25);
            context.takeScreenshot("clone_b_idle");
            context.getInput().holdKeyFor(options -> options.keyUp, 40);
            context.takeScreenshot("clone_c_follow");
            context.waitTicks(30);
            context.takeScreenshot("clone_d_arrived");
            world.getServer().runCommand("execute at @p run summon iron_golem ~ ~ ~7 {NoAI:1b}");
            context.waitTicks(2);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                player.setLastHurtMob(player.level().getEntities(EntityTypes.IRON_GOLEM,
                        AABB.ofSize(player.position(), 30, 30, 30), golem -> true).getFirst());
            });
            for (char shot = 'e'; shot <= 'h'; shot++) {
                context.waitTicks(14);
                context.takeScreenshot("clone_" + shot + "_attack");
            }
            for (String jutsu : new String[]{"rasengan", "chidori", "wind_blade_bomb"}) {
                world.getServer().runCommand("kill @e[type=!player]");
                world.getServer().runCommand("item replace entity @a weapon.offhand with animecraft:" + jutsu);
                world.getServer().runCommand("tp @a 0 -60 0 0 10");
                context.waitTicks(20);
                world.getServer().runCommand("summon iron_golem 0 -60 9 {NoAI:1b}");
                context.waitTicks(2);
                world.getServer().runOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                    for (int i = 0; i < 4; i++) {
                        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
                    }
                    player.setLastHurtMob(player.level().getEntities(EntityTypes.IRON_GOLEM,
                            AABB.ofSize(player.position(), 30, 30, 30), golem -> golem.isAlive()).getFirst());
                });
                for (char shot = 'a'; shot <= 'n'; shot++) {
                    context.waitTicks(5);
                    context.takeScreenshot("clonejutsu_" + jutsu + "_" + shot);
                }
            }
        }
    }
}
