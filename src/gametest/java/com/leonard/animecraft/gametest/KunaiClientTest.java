package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;

/** Itsura ng Twin Fang Kunai: hawak, hiwa, lipad, at dilaw na teleport. */
public class KunaiClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("kunai")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            run(world, "gamemode survival @a");
            run(world, "time set 6000");
            context.getInput().lookAt(0, 0);
            reset(context, world, CameraType.FIRST_PERSON);
            context.waitTicks(20);
            context.takeScreenshot("kunai_held_first");
            for (int i = 1; i <= 3; i++) {
                context.getInput().pressKey(options -> options.keyAttack);
                context.waitTicks(4);
                context.takeScreenshot("kunai_slash" + i);
                context.waitTicks(9);
            }
            camera(context, CameraType.THIRD_PERSON_FRONT);
            context.takeScreenshot("kunai_held_front");

            // Sa gilid ng lipad: naka-freeze ang kunai sa ere.
            reset(context, world, CameraType.FIRST_PERSON);
            run(world, "summon animecraft:kunai 0.8 -58.4 1.6 {NoGravity:1b,Motion:[-0.02d,0d,0d]}");
            context.waitTicks(4);
            context.takeScreenshot("kunai_flight");
            run(world, "kill @e[type=!player]");

            throwAt(context, world, CameraType.THIRD_PERSON_BACK, "kunai_warp_third");
            throwAt(context, world, CameraType.FIRST_PERSON, "kunai_warp_first");
        }
    }

    private static void throwAt(ClientGameTestContext context, TestSingleplayerContext world, CameraType camera, String name) {
        reset(context, world, camera);
        run(world, "summon iron_golem 0 -60 14 {NoAI:1b}");
        context.waitTicks(15);
        context.getInput().pressKey(options -> options.keyUse);
        for (int i = 0; i < 10; i++) {
            context.waitTicks(2);
            context.takeScreenshot(name + "_" + (char) ('a' + i));
        }
        Vec3 position = context.computeOnClient(client -> client.player.position());
        if (position.z < 11) {
            throw new AssertionError("the kunai must warp the player to the golem, stopped at " + position);
        }
        run(world, "tp @e[type=iron_golem] 0 -200 0");
        run(world, "kill @e[type=!player]");
        context.waitTicks(20);
    }

    private static void reset(ClientGameTestContext context, TestSingleplayerContext world, CameraType camera) {
        run(world, "tp @a 0 -60 0 0 0");
        run(world, "item replace entity @a hotbar.0 with animecraft:twin_fang_kunai 16");
        camera(context, camera);
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
        context.waitTicks(3);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
