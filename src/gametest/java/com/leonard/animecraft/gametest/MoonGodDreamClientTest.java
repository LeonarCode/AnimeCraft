package com.leonard.animecraft.gametest;

import com.leonard.animecraft.client.MoonDreamSky;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Pulang gabi sa parehong mundo, na hindi ginagalaw ang totoong oras. */
public class MoonGodDreamClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("moon")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("time set noon");
            world.getServer().runCommand("tp @a 0 -60 0 0 0");
            world.getServer().runCommand("summon minecraft:husk 0 -60 7");
            world.getServer().runCommand("item replace entity @a hotbar.0 with animecraft:moon_god_dream");
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.getInput().lookAt(0, 0);
            context.waitTicks(5);
            check(sky(context) == 0, "control: normal sky before casting");
            context.getInput().pressKey(options -> options.keyUse);
            context.waitTicks(40);
            context.takeScreenshot("moon_dream_first_person");
            check(sky(context) > 0.95F, "sky must become a red night, level " + sky(context));
            check(context.computeOnClient(client -> client.level.dimension() == net.minecraft.world.level.Level.OVERWORLD),
                    "caster must stay in the same world");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.getInput().lookAt(0, -8);
            context.waitTicks(5);
            context.takeScreenshot("moon_dream_third_person");
            context.waitTicks(105);
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(20);
            context.takeScreenshot("moon_dream_stunned");
            context.waitTicks(30);
            check(sky(context) == 0, "sky must return to normal, level " + sky(context));
        }
    }

    private static float sky(ClientGameTestContext context) {
        return context.computeOnClient(client -> MoonDreamSky.level(1.0F));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
