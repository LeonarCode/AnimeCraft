package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.MagicElement;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;

/** Totoong right-click sa bawat amulet: mabilis na bira at dakilang salamangka. */
final class AmuletClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode survival @a");
        world.getServer().runCommand("time set 12000");
        world.getServer().runCommand("gamerule spawn_mobs false");
        MagicElement[] elements = MagicElement.values();
        for (int i = 0; i < elements.length; i++) {
            world.getServer().runCommand("item replace entity @a hotbar." + i + " with animecraft:" + elements[i].name().toLowerCase() + "_amulet");
        }
        for (int i = 0; i < elements.length; i++) {
            String name = "amulet_" + elements[i].name().toLowerCase();
            int slot = i;
            world.getServer().runCommand("kill @e[type=iron_golem]");
            world.getServer().runCommand("tp @a 0 -60 0 0 0");
            world.getServer().runCommand("summon iron_golem 0 -60 9 {NoAI:1b,Rotation:[180f,0f]}");
            context.runOnClient(client -> client.player.getInventory().setSelectedSlot(slot));
            context.getInput().lookAt(0, 3);
            camera(context, CameraType.FIRST_PERSON);
            context.waitTicks(60);

            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(2);
            context.takeScreenshot(name + "_a_tap");
            context.waitTicks(20);
            float tap = lost(world);
            check(tap >= elements[i].damage, name + " tap damage " + tap);

            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(26);
            context.takeScreenshot(name + "_b_charge");
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(elements[i].strike ? 17 : 10);
            context.takeScreenshot(name + "_c_great");
            context.waitTicks(20);
            check(lost(world) - tap >= 11, name + " great damage " + (lost(world) - tap));

            context.waitTicks(45);
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(26);
            context.takeScreenshot(name + "_d_third");
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(elements[i].strike ? 18 : 4);
            context.takeScreenshot(name + "_e_third");
            context.waitTicks(15);
        }
    }

    private static float lost(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> {
            IronGolem golem = server.overworld().getEntitiesOfClass(IronGolem.class, new AABB(-20, -70, -20, 20, -40, 30)).getFirst();
            return golem.getMaxHealth() - golem.getHealth();
        });
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
        context.waitTicks(2);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
