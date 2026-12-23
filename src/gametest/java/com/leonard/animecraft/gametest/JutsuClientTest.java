package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;

/** Bawat yugto ng Rasengan, Chidori at Rasenshuriken sa totoong client. */
public class JutsuClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("jutsu")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            run(world, "gamemode survival @a");
            run(world, "time set 6000");
            context.getInput().lookAt(0, 0);
            for (CameraType camera : new CameraType[]{CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_BACK}) {
                cast(context, world, camera, "rasengan", 8, new int[]{0, 10, 6, 5, 4, 4, 3, 4});
                cast(context, world, camera, "chidori", 12, new int[]{0, 12, 7, 3, 3, 3, 4});
                cast(context, world, camera, "wind_blade_bomb", 18, new int[]{0, 14, 9, 5, 5, 8, 14, 10});
            }
            // Mula sa harap: ang pose habang nag-iipon.
            for (String name : new String[]{"rasengan", "chidori", "wind_blade_bomb"}) {
                cast(context, world, CameraType.THIRD_PERSON_FRONT, name, 40, new int[]{12});
            }
        }
    }

    /** @param steps ticks bago ang bawat screenshot; ang una ay bago ang right-click kapag 0 */
    private static void cast(ClientGameTestContext context, TestSingleplayerContext world, CameraType camera, String name,
                             int distance, int[] steps) {
        run(world, "kill @e[type=!player]");
        run(world, "fill -12 -64 -4 12 -61 40 grass_block"); // inaayos ang hukay ng nakaraang pagsabog
        run(world, "fill -12 -60 -4 12 -48 40 air");
        run(world, "tp @a 0 -60 0 0 0");
        run(world, "item replace entity @a hotbar.0 with animecraft:" + name);
        run(world, "summon iron_golem 0 -60 " + distance + " {NoAI:1b,Health:100f}");
        context.runOnClient(client -> client.options.setCameraType(camera));
        context.waitTicks(105); // lampas sa cooldown ng nakaraan
        String prefix = "jutsu_" + name + "_" + camera.name().toLowerCase().replace("_person", "") + "_";
        int shot = 0;
        if (steps[0] == 0) {
            context.takeScreenshot(prefix + "a");
            shot = 1;
        }
        Vec3 before = context.computeOnClient(client -> client.player.position());
        context.getInput().pressKey(options -> options.keyUse);
        double moved = 0; // pinakamalayong naabot: umuurong ang player pagkatapos sumabog ng Rasengan
        for (int i = shot; i < steps.length; i++) {
            context.waitTicks(steps[i]);
            context.takeScreenshot(prefix + (char) ('a' + i));
            moved = Math.max(moved, context.computeOnClient(client -> client.player.position()).subtract(before).length());
        }
        if (steps.length > 1 && (name.equals("wind_blade_bomb") ? moved > 1 : moved < 4)) {
            throw new AssertionError(name + ": unexpected distance travelled " + moved);
        }
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
