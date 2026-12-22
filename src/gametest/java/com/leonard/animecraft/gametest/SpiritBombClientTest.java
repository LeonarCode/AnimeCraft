package com.leonard.animecraft.gametest;

import com.leonard.animecraft.client.SpiritBombDarkness;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Dilim habang nagcha-charge ng Spirit Bomb, na hindi ginagalaw ang totoong panahon. */
public class SpiritBombClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("spirit")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("item replace entity @a hotbar.0 with animecraft:spirit_bomb");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.getInput().lookAt(0, 10);
            context.waitTicks(10);
            context.takeScreenshot("spirit_bomb_before");
            check(darkness(context) == 0, "control: no darkness before casting");

            // Naputol sa paglipat ng slot: dating naiiwan ang ulan dito.
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(70);
            float charging = darkness(context);
            float rain = rain(world);
            context.takeScreenshot("spirit_bomb_charging");
            context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(40);
            check(rain == 0, "charging must not start rain, level " + rain);
            check(rain(world) == 0, "a cancelled charge must not leave rain, level " + rain(world));
            check(charging > 0.9F, "surroundings must be dark while charging, level " + charging);
            check(darkness(context) == 0, "darkness must end when the charge is cancelled, level " + darkness(context));

            // Totoong ulan: hindi dapat patigilin ng pagsabog.
            world.getServer().runCommand("weather rain");
            context.waitTicks(120);
            check(rain(world) == 1, "control: it must be raining");
            context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
            context.getInput().holdKeyFor(options -> options.keyUse, 105);
            context.waitTicks(10);
            context.takeScreenshot("spirit_bomb_thrown");
            check(darkness(context) > 0.9F, "it must stay dark while the bomb flies, level " + darkness(context));
            context.waitTicks(200);
            context.takeScreenshot("spirit_bomb_after");
            check(rain(world) == 1, "the explosion must not stop real rain, level " + rain(world));
            check(darkness(context) == 0, "light must return after the explosion, level " + darkness(context));
        }
    }

    private static float darkness(ClientGameTestContext context) {
        return context.computeOnClient(client -> SpiritBombDarkness.level(1.0F));
    }

    private static float rain(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> server.overworld().getRainLevel(1.0F));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
