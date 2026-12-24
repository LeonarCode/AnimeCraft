package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Kamui, Shadowflame Brand at Gravity Tomb sa totoong client, mula sa mata, likod at harap. */
final class EyeClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "gamemode survival @a");
        run(world, "time set 6000");
        run(world, "gamerule spawn_mobs false");
        for (CameraType camera : CameraType.values()) {
            technique(context, world, camera, "kamui_shard", 6, "iron_golem", new int[]{3, 12, 22, 28, 32, 36});
            technique(context, world, camera, "shadowflame_brand", 6, "iron_golem", new int[]{2, 5, 10, 16, 35, 60});
        }
        context.getInput().lookAt(0, -14);
        technique(context, world, CameraType.FIRST_PERSON, "gravity_tomb", 18, "iron_golem", new int[]{6, 14, 30, 48, 65, 85, 102, 130});
        technique(context, world, CameraType.THIRD_PERSON_FRONT, "gravity_tomb", 18, "iron_golem", new int[]{30, 48, 65, 85, 102, 130});
        technique(context, world, CameraType.THIRD_PERSON_BACK, "gravity_tomb", 18, "iron_golem", new int[]{6, 14, 30, 48, 65, 85, 102, 130});
    }

    private static void technique(ClientGameTestContext context, TestSingleplayerContext world, CameraType camera, String item, int distance,
                                  String mob, int[] shots) {
        run(world, "kill @e[type=!player]");
        run(world, "fill -30 -60 -12 30 -58 0 air");
        for (int y = -59; y < -20; y += 4) { // lilinisin ang dating buwan
            run(world, "fill -14 " + y + " 4 14 " + (y + 3) + " 34 air");
        }
        run(world, "fill -14 -60 4 14 -60 34 air");
        run(world, "fill -14 -63 0 14 -62 32 dirt");
        run(world, "fill -14 -61 0 14 -61 32 grass_block");
        run(world, "tp @a 0 -60 0 0 " + (item.equals("gravity_tomb") ? "2" : "0"));
        run(world, "summon " + mob + " 0 -60 " + distance);
        if (item.equals("gravity_tomb")) {
            run(world, "fill 5 -60 16 8 -57 19 oak_planks");
            run(world, "fill -7 -60 20 -7 -55 20 oak_log");
        }
        run(world, "item replace entity @a hotbar.0 with air");
        context.waitTicks(3);
        run(world, "item replace entity @a hotbar.0 with animecraft:" + item);
        context.runOnClient(client -> client.options.setCameraType(camera));
        context.waitTicks(20);
        context.waitFor(client -> !client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()), 400);
        context.getInput().pressKey(options -> options.keyUse);
        if (item.equals("gravity_tomb") && camera == CameraType.THIRD_PERSON_FRONT) { // buong eksena mula sa malayo
            run(world, "summon armor_stand -46 -44 18 {NoGravity:1b,Rotation:[-90f,12f]}");
            context.waitTicks(3);
            context.runOnClient(client -> {
                client.options.setCameraType(CameraType.FIRST_PERSON);
                client.setCameraEntity(client.level.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class,
                        client.player.getBoundingBox().inflate(80)).getFirst());
            });
        }
        int passed = 0;
        for (int i = 0; i < shots.length; i++) {
            context.waitTicks(shots[i] - passed);
            passed = shots[i];
            if (item.equals("gravity_tomb") && passed > 20) {
                context.getInput().lookAt(0, -38);
            }
            context.waitTick();
            passed++;
            context.takeScreenshot("eye_" + item + "_" + camera.ordinal() + "_" + i);
            if (i == 0) {
                if (!context.computeOnClient(client -> client.player.isAlive() && client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem()))) {
                    throw new AssertionError(item + " must have been cast");
                }
            }
        }
        context.runOnClient(client -> client.setCameraEntity(client.player));
        context.getInput().lookAt(0, 0);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
