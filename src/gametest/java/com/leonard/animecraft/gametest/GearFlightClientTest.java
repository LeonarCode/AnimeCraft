package com.leonard.animecraft.gametest;

import com.leonard.animecraft.gear.GearServer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import com.leonard.animecraft.item.ModItems;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.phys.Vec3;

/** Totoong client: pinipindot ang mga totoong key at sinusukat ang galaw. */
public class GearFlightClientTest implements FabricClientGameTest {
    private static final String RELEASE_KEY = "key.animecraft.release_cable";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("gear")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode survival @a");
            world.getServer().runCommand("time set day");
            // Malaking pader sa harap (timog) at sa kaliwa (silangan).
            world.getServer().runCommand("fill -30 -60 34 34 -25 35 minecraft:stone_bricks");
            world.getServer().runCommand("fill 24 -60 0 25 -25 35 minecraft:deepslate_bricks");
            world.getServer().runCommand("item replace entity @a armor.chest with animecraft:vertical_gear");
            reset(context, world);

            cablePullsPlayerUp(context, world);
            holdingFiresOnce(context, world);
            repositionCancelAndRelease(context, world);
            boostPushesForward(context, world);
            slackCableAllowsWalking(context, world);
            spectatorEndsFlight(context, world);
            sheatheKeyFreesHands(context, world);
        }
    }

    private static void reset(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runOnServer(server -> server.getPlayerList().getPlayers()
                .forEach(player -> GearServer.release(player, true)));
        world.getServer().runCommand("tp @a 0 -60 0 0 -30");
        context.waitTicks(10);
    }

    private static int cables(ClientGameTestContext context) {
        return context.computeOnClient(client -> GearServer.state(client.player).cables().size());
    }

    private static Vec3 pos(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player.position());
    }

    private static double speed(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player.getDeltaMovement().length());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void press(ClientGameTestContext context, String key) {
        KeyMapping mapping = KeyMapping.get(key);
        check(mapping != null, "missing key " + key);
        context.getInput().pressKey(mapping);
    }

    private static void cablePullsPlayerUp(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(4);
        check(cables(context) == 1, "right-click must attach a cable");
        context.takeScreenshot("gear_first_person");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.waitTicks(8);
        context.takeScreenshot("gear_one_cable");
        Vec3 pos = pos(context);
        check(pos.y > -58 && pos.z > 3, "cable must pull the player up and forward, at " + pos);
        reset(context, world);
    }

    private static void holdingFiresOnce(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyJump);
        context.waitTicks(2);
        context.getInput().holdKeyFor(options -> options.keyUse, 14);
        context.waitTicks(3);
        check(cables(context) == 1, "holding right-click must fire one cable, got " + cables(context));
        reset(context, world);
    }

    private static void repositionCancelAndRelease(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(8);
        context.getInput().lookAt(-60, -25);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(4);
        check(cables(context) == 2, "second shot must add a cable, got " + cables(context));
        context.takeScreenshot("gear_two_cables");
        context.getInput().pressKey(options -> options.keyAttack);
        context.waitTicks(2);
        context.takeScreenshot("gear_slash_spin");
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        context.waitTicks(3);
        context.takeScreenshot("gear_first_person_fast");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        Vec3 newest = context.computeOnClient(client -> GearServer.state(client.player).cables().get(1).anchor());

        press(context, RELEASE_KEY);
        context.waitTicks(3);
        check(cables(context) == 1, "R must cancel one cable");
        check(newest.equals(context.computeOnClient(client -> GearServer.state(client.player).cables().getFirst().anchor())),
                "R must cancel the older cable");

        double before = speed(context);
        context.getInput().holdKeyFor(options -> options.keyShift, 2);
        context.waitTicks(2);
        check(cables(context) == 0, "sneak must release every cable");
        check(before > 0.5 && speed(context) > before * 0.8, "momentum must stay: " + before + " -> " + speed(context));
        context.takeScreenshot("gear_after_release");
        reset(context, world);
    }

    private static void boostPushesForward(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(6);
        context.getInput().holdKeyFor(options -> options.keyShift, 2);
        context.getInput().lookAt(90, -20);
        context.waitTicks(1);
        double before = context.computeOnClient(client -> client.player.getDeltaMovement().x);
        context.getInput().holdKey(options -> options.keyJump);
        context.waitTicks(8);
        context.takeScreenshot("gear_boost");
        double after = context.computeOnClient(client -> client.player.getDeltaMovement().x);
        context.getInput().releaseKey(options -> options.keyJump);
        check(after < before - 0.3, "boost must push toward the look direction: " + before + " -> " + after);
        reset(context, world);
    }

    /** Nakatayo sa tabi ng kinapitan: dapat huminto agad pagbitaw ng W, hindi dumudulas. */
    private static void slackCableAllowsWalking(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("tp @a 0 -60 32.5 0 20");
        context.waitTicks(10);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(20);
        check(cables(context) == 1, "control: cable must be attached");
        context.getInput().lookAt(90, 0);
        context.getInput().holdKeyFor(options -> options.keyUp, 8);
        context.waitTicks(8);
        double speed = context.computeOnClient(client -> client.player.getDeltaMovement().horizontalDistance());
        check(speed < 0.02, "player must stop when walking stops, still moving at " + speed);
        reset(context, world);
    }

    private static void spectatorEndsFlight(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        check(cables(context) == 1, "control: cable must be attached");
        world.getServer().runCommand("gamemode spectator @a");
        context.waitTicks(5);
        check(cables(context) == 0, "spectator must not keep a cable");
        world.getServer().runCommand("gamemode survival @a");
        reset(context, world);
    }

    private static boolean holdsBlade(ClientGameTestContext context) {
        return context.computeOnClient(client -> client.player.getMainHandItem().is(ModItems.ODM_BLADE));
    }

    private static void sheatheKeyFreesHands(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("item replace entity @a weapon.mainhand with minecraft:stone 5");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.waitTicks(5);
        check(holdsBlade(context), "control: blades must be drawn");
        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(5);
        check(!holdsBlade(context), "G must sheathe the blades");
        context.takeScreenshot("gear_sheathed");

        // Totoong gamit: makapaglagay ng block habang suot ang gear.
        context.getInput().lookAt(0, 60);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(5);
        int left = context.computeOnClient(client -> client.player.getMainHandItem().getCount());
        check(left == 4, "a block must be placed while sheathed, stones left: " + left);

        context.getInput().pressKey(InputConstants.KEY_G);
        context.waitTicks(5);
        check(holdsBlade(context), "G must draw the blades again");
        reset(context, world);
    }
}
