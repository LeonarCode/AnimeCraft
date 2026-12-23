package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.gear.GearHands;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** Totoong left-click at right-click habang may Susanoo. */
public class SusanooClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("susanoo")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set 13500");
            world.getServer().runCommand("tp @a 0 -60 0 0 0");
            world.getServer().runCommand("fill -5 -60 5 5 -56 5 minecraft:stone");
            world.getServer().runCommand("item replace entity @a hotbar.0 with animecraft:susanoo_ward");
            context.getInput().lookAt(0, 0);
            context.waitTicks(5);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(30);
            camera(context, CameraType.THIRD_PERSON_FRONT);
            context.takeScreenshot("susanoo_front");
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.takeScreenshot("susanoo_back");

            // Walang mob sa harap: block lang ang tinatamaan ng click.
            int before = stones(context);
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(5);
            context.takeScreenshot("susanoo_slash_third");
            context.waitTicks(15);
            int cut = before - stones(context);
            check(cut >= 10, "one left click must slash many blocks, cut " + cut);

            world.getServer().runCommand("fill -5 -60 5 5 -56 5 minecraft:air");
            camera(context, CameraType.FIRST_PERSON);
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(5);
            context.takeScreenshot("susanoo_slash_first");
            context.waitTicks(20);

            camera(context, CameraType.THIRD_PERSON_FRONT);
            context.getInput().pressKey(options -> options.keyAttack);
            context.waitTicks(4);
            context.takeScreenshot("susanoo_slash_front");
            context.waitTicks(20);
            camera(context, CameraType.FIRST_PERSON);

            context.getInput().lookAt(0, -8);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(16);
            context.takeScreenshot("susanoo_bow_first");
            context.waitTicks(6);
            context.takeScreenshot("susanoo_arrow_first");
            context.waitTicks(60);
            camera(context, CameraType.THIRD_PERSON_FRONT);
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(16);
            context.takeScreenshot("susanoo_bow_front");
            camera(context, CameraType.THIRD_PERSON_BACK);
            context.waitTicks(4);
            context.takeScreenshot("susanoo_arrow_third");

            // Isang G bawat isa: Susanoo muna, saka ang mga espada ng gear.
            world.getServer().runCommand("item replace entity @a armor.chest with animecraft:vertical_gear");
            context.waitTicks(20);
            check(hasSusanoo(context) && bladesDrawn(context), "control: Susanoo and blades must both be active");
            context.getInput().pressKey(InputConstants.KEY_G);
            context.waitTicks(5);
            check(!hasSusanoo(context), "G must end Susanoo");
            check(bladesDrawn(context), "the first G must not touch the gear");
            context.getInput().pressKey(InputConstants.KEY_G);
            context.waitTicks(5);
            check(!bladesDrawn(context), "the next G must sheathe the blades");
        }
    }

    private static boolean hasSusanoo(ClientGameTestContext context) {
        return context.computeOnClient(client -> SusanooEntity.of(client.player) != null);
    }

    private static boolean bladesDrawn(ClientGameTestContext context) {
        return context.computeOnClient(client -> GearHands.bladesDrawn(client.player));
    }

    private static void camera(ClientGameTestContext context, CameraType type) {
        context.runOnClient(client -> client.options.setCameraType(type));
        context.waitTicks(2);
    }

    private static int stones(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            int count = 0;
            for (BlockPos pos : BlockPos.betweenClosed(-5, -60, 5, 5, -56, 5)) {
                if (client.level.getBlockState(pos).is(Blocks.STONE)) {
                    count++;
                }
            }
            return count;
        });
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
