package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Bawat yugto ng Dusk Lance sa totoong client: dalawang talim, salpukan, putok, at bubog. */
final class DuskLanceClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "gamemode survival @a");
        run(world, "time set 6000");
        for (CameraType camera : CameraType.values()) {
            String prefix = "dusk_lance_" + camera.name().toLowerCase().replace("_person", "") + "_";
            run(world, "kill @e[type=!player]");
            run(world, "tp @a 0 -60 0 0 0");
            run(world, "item replace entity @a hotbar.0 with air");
            run(world, "summon iron_golem 0 -60 14 {NoAI:1b,Health:100f}");
            run(world, "summon iron_golem 0 -60 24 {NoAI:1b,Health:100f}");
            run(world, "fill -3 -60 30 3 -55 32 stone");
            context.getInput().lookAt(0, 0);
            context.runOnClient(client -> client.options.setCameraType(camera));
            context.waitTicks(20);
            run(world, "item replace entity @a hotbar.0 with animecraft:dusk_lance");
            context.waitTicks(10);
            context.takeScreenshot(prefix + "a_idle");
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(12);
            context.takeScreenshot(prefix + "b_blades");
            context.waitTicks(10);
            context.takeScreenshot(prefix + "c_orbit");
            context.waitTicks(11);
            context.takeScreenshot(prefix + "d_slam");
            context.waitTicks(12);
            context.takeScreenshot(prefix + "e_prism");
            float before = health(world);
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(3);
            context.takeScreenshot(prefix + "f_fire");
            context.waitTicks(3);
            if (camera == CameraType.THIRD_PERSON_BACK) { // nakapirmi ang sinag, kaya kita ito mula sa gilid
                context.getInput().lookAt(-50, 0);
            }
            context.waitTicks(2);
            context.takeScreenshot(prefix + "g_beam");
            context.waitTicks(10);
            context.takeScreenshot(prefix + "h_shards");
            context.waitTicks(20);
            if (before != 200 || health(world) != 110) {
                throw new AssertionError("the lance must hit both golems once, only after release: " + before + " -> " + health(world));
            }
            if (camera != CameraType.THIRD_PERSON_FRONT) {
                context.waitTicks(390); // cooldown
            }
        }
    }

    private static float health(TestSingleplayerContext world) {
        List<IronGolem> golems = world.getServer().computeOnServer(server -> server.overworld()
                .getEntitiesOfClass(IronGolem.class, new AABB(-60, -80, -60, 60, 60, 120)));
        return (float) golems.stream().mapToDouble(IronGolem::getHealth).sum();
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
