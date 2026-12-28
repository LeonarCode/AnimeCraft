package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Itsura ng anim na slime na may elemento, sa araw at sa dilim, at ang paglapag nila. */
final class SlimeClientTest {
    private static final String[] ELEMENTS = {"fire", "ice", "wind", "water", "earth", "lightning"};

    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        run(world, "gamemode creative @a");
        run(world, "time set 6000");
        run(world, "tp @a 0 -60 0 0 8");
        for (int i = 0; i < ELEMENTS.length; i++) { // dalawang hanay: gitna sa harap, malaki sa likod
            double x = 4 - i * 1.6;
            run(world, "summon animecraft:" + ELEMENTS[i] + "_slime " + x + " -60 5 {NoAI:1b,Size:1,Rotation:[180f,0f]}");
            run(world, "summon animecraft:" + ELEMENTS[i] + "_slime " + x * 1.7 + " -60 9 {NoAI:1b,Size:3,Rotation:[160f,0f]}");
            run(world, "item replace entity @a hotbar." + i + " with animecraft:" + ELEMENTS[i] + "_jelly");
        }
        for (int i = 0; i < 3; i++) {
            run(world, "item replace entity @a hotbar." + (6 + i) + " with animecraft:" + ELEMENTS[i] + "_slime_spawn_egg");
        }
        context.waitTicks(30);
        context.takeScreenshot("slime_day");
        for (int i = 3; i < 6; i++) {
            run(world, "item replace entity @a hotbar." + (3 + i) + " with animecraft:" + ELEMENTS[i] + "_slime_spawn_egg");
        }
        run(world, "time set 18000");
        context.waitTicks(30);
        context.takeScreenshot("slime_night");
        clear(context, world);

        run(world, "time set 6000");
        for (int i = 0; i < ELEMENTS.length; i++) {
            run(world, "summon animecraft:" + ELEMENTS[i] + "_slime " + (4 - i * 1.6) + " -58 6 {Size:1,Rotation:[180f,0f]}");
        }
        for (int i = 0; i < 8; i++) {
            context.waitTicks(4);
            context.takeScreenshot("slime_land_" + (char) ('a' + i));
        }
        clear(context, world);
    }

    /** Pinaliliit muna: nahahati ang malalaking slime kapag pinatay. */
    private static void clear(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "execute as @e[type=!player] run data merge entity @s {Size:0}");
        run(world, "kill @e[type=!player]");
        context.waitTicks(60);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
