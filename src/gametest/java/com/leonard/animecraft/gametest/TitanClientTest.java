package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Itsura ng titan at ng Sky Corps, at ang laban nila. */
public class TitanClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("titan")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            run(world, "gamemode creative @a");
            run(world, "time set 6000");
            String gear = "equipment:{mainhand:{id:\"animecraft:odm_blade\"},offhand:{id:\"animecraft:odm_blade\"},"
                    + "chest:{id:\"animecraft:vertical_gear\"}}";
            run(world, "tp @a 0 -60 0 0 8");
            run(world, "summon animecraft:sky_corps 1.6 -60 3.2 {NoAI:1b,Rotation:[180f,0f]," + gear + "}");
            run(world, "summon animecraft:sky_corps 0 -60 3.2 {NoAI:1b,Rotation:[90f,0f]," + gear + "}");
            run(world, "summon animecraft:sky_corps -1.6 -60 3.2 {NoAI:1b,Rotation:[0f,0f]," + gear + "}");
            context.waitTicks(20);
            context.takeScreenshot("titan_look_corps");
            clear(context, world);

            run(world, "tp @a 0 -60 0 0 -10");
            run(world, "summon animecraft:stonehide_titan 5 -60 14 {NoAI:1b,Rotation:[160f,0f]}");
            run(world, "summon animecraft:stonehide_titan -5 -60 14 {NoAI:1b,Rotation:[20f,0f]}");
            run(world, "summon villager 1 -60 10 {NoAI:1b}");
            context.waitTicks(20);
            context.takeScreenshot("titan_look_titan");
            clear(context, world);

            run(world, "summon animecraft:stonehide_titan 0 -60 16 {Rotation:[180f,0f]}");
            run(world, "summon animecraft:sky_corps 6 -60 9");
            run(world, "summon animecraft:sky_corps -6 -60 9");
            for (int i = 0; i < 18; i++) {
                context.waitTicks(5);
                context.takeScreenshot("titan_fight_" + (char) ('a' + i));
            }
        }
    }

    private static void clear(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "kill @e[type=!player]");
        context.waitTicks(25);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
