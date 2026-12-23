package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Totoong left-click at right-click gamit ang bawat espada, may screenshots ng bawat galaw. */
public class SwordClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("sword")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set 6000");
            context.getInput().lookAt(0, 0);
            sword(context, world, "hagoromo_blade", 5, 10);
            sword(context, world, "crescent_reaver", 7, 14);
            sword(context, world, "hanamai_blade", 11, 20);
            sword(context, world, "flame_fang", 7, 14);
            sword(context, world, "kusanagi_blade", 5, 10);
        }
    }

    private static void sword(ClientGameTestContext context, TestSingleplayerContext world, String name,
                              int early, int late) {
        world.getServer().runCommand("tp @a 0 -60 0 0 0");
        world.getServer().runCommand("item replace entity @a hotbar.0 with animecraft:" + name);
        // Wala sa crosshair ang golem: ang lapad ng hiwa ang dapat makatama.
        world.getServer().runCommand("summon iron_golem 2.2 -60 2.2 {NoAI:1b}");
        context.waitTicks(15);
        camera(context, CameraType.FIRST_PERSON);
        for (int i = 1; i <= 3; i++) {
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(4);
            context.takeScreenshot("sword_" + name + "_slash" + i);
            context.waitTicks(9);
        }
        float lost = context.computeOnClient(client -> {
            for (var entity : client.level.entitiesForRendering()) {
                if (entity.getType() == EntityTypes.IRON_GOLEM) {
                    return ((LivingEntity) entity).getMaxHealth() - ((LivingEntity) entity).getHealth();
                }
            }
            return 0.0F;
        });
        if (lost < 20) {
            throw new AssertionError(name + ": three clicks must slash the mob beside the crosshair, lost " + lost);
        }
        world.getServer().runCommand("tp @e[type=iron_golem] 0 -200 0");
        world.getServer().runCommand("kill @e[type=!player]");
        context.waitTicks(20);

        camera(context, CameraType.THIRD_PERSON_BACK);
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(4);
        context.takeScreenshot("sword_" + name + "_slash_third");
        context.waitTicks(20);

        Vec3 before = context.computeOnClient(client -> client.player.position());
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(early);
        context.takeScreenshot("sword_" + name + "_move_a");
        context.waitTicks(late - early);
        context.takeScreenshot("sword_" + name + "_move_b");
        context.waitTicks(100);
        double moved = context.computeOnClient(client -> client.player.position()).subtract(before).length();
        boolean dashes = name.equals("kusanagi_blade") || name.equals("hanamai_blade")
                || name.equals("hagoromo_blade");
        if (dashes ? moved < 5 : moved > 1) {
            throw new AssertionError(name + ": unexpected distance travelled " + moved);
        }

        world.getServer().runCommand("tp @a 0 -60 0 0 0");
        camera(context, CameraType.FIRST_PERSON);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(early);
        context.takeScreenshot("sword_" + name + "_move_first_a");
        context.waitTicks(late - early);
        context.takeScreenshot("sword_" + name + "_move_first_b");
        context.waitTicks(100);

        // Mula sa harap, habang papalapit ang move sa camera.
        world.getServer().runCommand("tp @a 0 -60 0 0 0");
        camera(context, CameraType.THIRD_PERSON_FRONT);
        context.getInput().pressKey(options -> options.keyUse);
        if (name.equals("flame_fang")) {
            context.waitTicks(10);
            camera(context, CameraType.FIRST_PERSON);
            world.getServer().runCommand("tp @a 4 -60 14 153 5"); // sa tabi ng dinaraanan ng tigre
            context.waitTicks(2);
        } else if (name.equals("hagoromo_blade")) {
            context.waitTicks(8);
            camera(context, CameraType.FIRST_PERSON);
            world.getServer().runCommand("tp @a 6 -60 12 90 0"); // sa gilid ng nililiparan ng espada
            context.waitTicks(1);
            context.takeScreenshot("sword_hagoromo_blade_flight");
            camera(context, CameraType.THIRD_PERSON_FRONT);
            context.waitTicks(4); // paglapag
        } else {
            context.waitTicks(late - 3);
        }
        context.takeScreenshot("sword_" + name + "_move_front");
        context.waitTicks(60);
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
        context.waitTicks(2);
    }
}
