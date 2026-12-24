package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Bawat yugto ng Divine Repulsion sa totoong client; may mga bahay at mob na matatangay. */
final class RepulsionClientTest {
    private static final int[] SHOTS = {5, 11, 14, 17, 21, 26, 34, 60}; // ticks mula sa pindot

    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "gamemode survival @a");
        run(world, "time set 6000");
        run(world, "gamerule spawn_mobs false");
        for (CameraType camera : CameraType.values()) {
            run(world, "kill @e[type=!player]");
            run(world, "fill -18 -64 -18 18 -61 0 grass_block");
            run(world, "fill -18 -64 1 18 -61 18 grass_block");
            run(world, "tp @a 0 -60 0 0 5");
            run(world, "fill -7 -60 7 -4 -57 10 oak_planks");
            run(world, "fill 5 -60 8 8 -57 11 stone_bricks");
            run(world, "fill 6 -60 -6 6 -56 -6 oak_log");
            run(world, "summon husk 1 -60 6");
            run(world, "summon husk -2 -60 8");
            run(world, "summon iron_golem 2 -60 11");
            run(world, "item replace entity @a hotbar.0 with air");
            context.waitTicks(3);
            run(world, "item replace entity @a hotbar.0 with animecraft:divine_repulsion"); // walang tirang cooldown
            context.runOnClient(client -> client.options.setCameraType(camera));
            context.waitTicks(20);
            context.getInput().pressKey(options -> options.keyUse);
            int passed = 0;
            for (int i = 0; i < SHOTS.length; i++) {
                context.waitTicks(SHOTS[i] - passed);
                passed = SHOTS[i];
                context.takeScreenshot("repulsion_" + camera.ordinal() + "_" + i);
            }
            int left = world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(
                    net.minecraft.world.entity.monster.zombie.Husk.class, new net.minecraft.world.phys.AABB(-60, -80, -60, 60, 60, 60)).size());
            if (left > 0) {
                throw new AssertionError("husks must not survive: " + left);
            }
            run(world, "kill @e[type=!player]"); // gumaganti ang golem habang naghihintay
            context.waitTicks(110); // cooldown
        }
        // Mula sa malayo: buong bilog ng alon.
        run(world, "kill @e[type=!player]");
        run(world, "fill -18 -64 -18 18 -61 0 grass_block");
        run(world, "fill -18 -64 1 18 -61 18 grass_block");
        run(world, "tp @a 0 -60 0 0 5");
        run(world, "fill -7 -60 7 -4 -57 10 oak_planks");
        run(world, "summon armor_stand 0 -52 -30 {NoGravity:1b,Rotation:[0f,16f]}");
        context.waitTicks(60);
        context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            for (net.minecraft.world.entity.Entity entity : client.level.entitiesForRendering()) {
                if (entity instanceof net.minecraft.world.entity.decoration.ArmorStand) {
                    client.setCameraEntity(entity);
                }
            }
        });
        context.getInput().pressKey(options -> options.keyUse);
        int passed = 0;
        for (int i = 0; i < SHOTS.length; i++) {
            context.waitTicks(SHOTS[i] - passed);
            passed = SHOTS[i];
            context.takeScreenshot("repulsion_3_" + i);
        }
        if (!context.computeOnClient(client -> client.player.isAlive() && client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()))) {
            throw new AssertionError("the distant cast must happen");
        }
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
