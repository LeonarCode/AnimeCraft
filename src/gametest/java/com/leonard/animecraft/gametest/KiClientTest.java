package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;

/** Bawat yugto ng Turtle Wave sa totoong client: ipon, bitaw, sinag, pagsabog. */
public class KiClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("turtle")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            run(world, "gamemode survival @a");
            run(world, "time set 6000");
            context.getInput().lookAt(0, 0);
            for (CameraType camera : CameraType.values()) {
                String prefix = "turtle_wave_" + camera.name().toLowerCase().replace("_person", "") + "_";
                run(world, "kill @e[type=!player]");
                run(world, "fill -6 -64 -4 6 -61 60 grass_block");
                run(world, "tp @a 0 -60 0 0 0");
                run(world, "item replace entity @a hotbar.0 with air");
                run(world, "summon iron_golem 0 -60 14 {NoAI:1b,Health:100f}");
                context.runOnClient(client -> client.options.setCameraType(camera));
                context.waitTicks(20);
                run(world, "item replace entity @a hotbar.0 with animecraft:turtle_wave");
                context.waitTicks(10);
                context.takeScreenshot(prefix + "a_idle");
                context.getInput().holdKey(options -> options.keyUse);
                context.waitTicks(12);
                context.takeScreenshot(prefix + "b_charge");
                context.waitTicks(32);
                context.takeScreenshot(prefix + "c_full");
                float before = health(world);
                context.getInput().releaseKey(options -> options.keyUse);
                context.waitTicks(4);
                context.takeScreenshot(prefix + "d_fire");
                context.waitTicks(10);
                context.takeScreenshot(prefix + "e_beam");
                boolean turn = camera == CameraType.THIRD_PERSON_BACK;
                context.waitTicks(8);
                if (turn) { // nahuhuli ang mabigat na sinag sa tingin, kaya kita ito mula sa gilid
                    context.getInput().lookAt(-60, 0);
                }
                context.waitTicks(6);
                context.takeScreenshot(prefix + "e_side");
                context.waitTicks(10);
                context.takeScreenshot(prefix + "f_end");
                context.waitTicks(6);
                context.takeScreenshot(prefix + "g_blast");
                context.waitTicks(20);
                if (before != 100 || health(world) > (turn ? 70 : 55)) {
                    throw new AssertionError("the wave must hit only after release: " + before + " -> " + health(world));
                }
                context.getInput().lookAt(0, 0);
                if (camera != CameraType.THIRD_PERSON_FRONT) {
                    context.waitTicks(350); // cooldown
                }
            }
        }
    }

    /** 0 kapag patay na. */
    private static float health(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> server.overworld()
                .getEntitiesOfClass(IronGolem.class, new AABB(-60, -80, -60, 60, 60, 120)).stream()
                .map(IronGolem::getHealth).findFirst().orElse(0.0F));
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
