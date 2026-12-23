package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Itsura at galaw ng Night Demon at Mask Wraith. */
public class MonsterClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("monster")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            run(world, "gamemode creative @a");
            run(world, "time set 14000");
            run(world, "effect give @a night_vision infinite 0 true");
            look(context, world, "night_demon");
            look(context, world, "mask_wraith");

            // Mula sa gilid: ungol at talon papunta sa golem.
            run(world, "tp @a 0 -59 -4 0 12");
            run(world, "summon animecraft:mask_wraith -4.5 -60 4 {Rotation:[-90f,0f]}");
            run(world, "summon iron_golem 5 -60 4 {NoAI:1b,Rotation:[90f,0f]}");
            for (int i = 0; i < 12; i++) {
                context.waitTicks(4);
                context.takeScreenshot("monster_howl_" + (char) ('a' + i));
            }
            clear(context, world);
            run(world, "summon animecraft:night_demon -4.5 -60 4 {Rotation:[-90f,0f]}");
            run(world, "summon iron_golem 4 -60 4 {NoAI:1b,Rotation:[90f,0f]}");
            for (int i = 0; i < 20; i++) {
                context.waitTicks(4);
                context.takeScreenshot("monster_leap_" + (char) ('a' + i));
            }
            clear(context, world);
            run(world, "item replace entity @a hotbar.0 with animecraft:demon_horn");
            run(world, "item replace entity @a hotbar.1 with animecraft:mask_shard");
            run(world, "item replace entity @a hotbar.2 with animecraft:night_demon_spawn_egg");
            run(world, "item replace entity @a hotbar.3 with animecraft:mask_wraith_spawn_egg");
            run(world, "summon animecraft:night_demon 0 -60 1");
            run(world, "time set 6000");
            context.waitTicks(100);
            context.takeScreenshot("monster_sunlight_and_items");
        }
    }

    private static void look(ClientGameTestContext context, TestSingleplayerContext world, String name) {
        run(world, "tp @a 0 -60 0 0 8");
        int[] yaw = {180, 90, 0};
        for (int i = 0; i < 3; i++) {
            run(world, "summon animecraft:" + name + " " + (2.2 - i * 2.2) + " -60 3.6 {NoAI:1b,Rotation:[" + yaw[i] + "f,0f]}");
        }
        context.waitTicks(20);
        context.takeScreenshot("monster_look_" + name);
        clear(context, world);
    }

    private static void clear(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "kill @e[type=!player]");
        context.waitTicks(25);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
