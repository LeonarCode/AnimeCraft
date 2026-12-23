package com.leonard.animecraft.gametest;

import com.leonard.animecraft.client.SpiritBombDarkness;
import com.leonard.animecraft.entity.SpiritBombEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;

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
            context.waitTicks(25);
            context.takeScreenshot("spirit_bomb_gathering");
            context.waitTicks(45);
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

            // Sa mata ng caster, at mula sa harap: ang pose at ang bola.
            for (CameraType camera : new CameraType[]{CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_FRONT}) {
                context.runOnClient(client -> client.options.setCameraType(camera));
                context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
                context.getInput().lookAt(0, 0);
                context.getInput().holdKey(options -> options.keyUse);
                context.waitTicks(90);
                context.takeScreenshot("spirit_bomb_" + camera.name().toLowerCase());
                context.getInput().pressKey(options -> options.keyHotbarSlots[1]);
                context.getInput().releaseKey(options -> options.keyUse);
                context.waitTicks(30);
            }
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            context.getInput().lookAt(0, 4);

            // Totoong ulan: hindi dapat patigilin ng pagsabog.
            world.getServer().runCommand("weather rain");
            context.waitTicks(120);
            check(rain(world) == 1, "control: it must be raining");
            context.getInput().pressKey(options -> options.keyHotbarSlots[0]);
            world.getServer().runCommand("summon iron_golem 0 -60 24 {NoAI:1b,Health:100f}");
            context.getInput().holdKeyFor(options -> options.keyUse, 103);
            double height = context.computeOnClient(client -> {
                for (Entity entity : client.level.entitiesForRendering()) {
                    if (entity instanceof SpiritBombEntity) {
                        return entity.getY() - client.player.getY();
                    }
                }
                return -1.0;
            });
            check(height > 4, "the bomb must fall from high above the caster, height " + height);
            context.takeScreenshot("spirit_bomb_thrown_a");
            float darknessDuringFlight = darkness(context);
            for (char shot = 'b'; shot <= 'h'; shot++) {
                context.waitTicks(shot < 'f' ? 6 : 12);
                context.takeScreenshot("spirit_bomb_thrown_" + shot);
            }
            check(world.getServer().computeOnServer(server -> server.overworld()
                    .getEntitiesOfClass(IronGolem.class, new AABB(-60, -80, -60, 60, 60, 90)).isEmpty()), "the golem must die");
            check(darknessDuringFlight > 0.9F, "it must stay dark while the bomb flies, level " + darknessDuringFlight);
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
