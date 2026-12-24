package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.SkyCorpsEntity;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.phys.Vec3;

import java.util.stream.StreamSupport;

/** Sky Corps na naglalaro sa gubat at bangin; sinusundan ng tingin ang isa sa kanila. */
final class SkyCorpsFlightClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "gamemode spectator @a");
        run(world, "time set 4000");
        run(world, "fill -26 -60 34 26 -46 42 stone");
        run(world, "fill -26 -45 36 26 -45 42 grass_block");
        run(world, "fill 20 -60 6 27 -50 34 stone");
        String[] trees = {"-12 -60 8", "-4 -60 15", "6 -60 9", "13 -60 20", "-15 -60 24", "2 -60 26", "-7 -60 4", "14 -60 6"};
        for (String at : trees) {
            run(world, "place feature minecraft:" + (at.startsWith("-") ? "spruce " : "fancy_oak ") + at);
        }
        run(world, "tp @a 0 -52 -8 0 5");
        for (int i = 0; i < 3; i++) {
            run(world, "summon animecraft:sky_corps " + (i * 3 - 3) + " -60 11 {equipment:{mainhand:{id:\"animecraft:odm_blade\"},"
                    + "offhand:{id:\"animecraft:odm_blade\"},chest:{id:\"animecraft:vertical_gear\"}}}");
        }
        boolean flew = false;
        for (int i = 0; i < 24; i++) {
            context.waitTicks(9);
            flew |= context.computeOnClient(client -> {
                SkyCorpsEntity seen = StreamSupport.stream(client.level.entitiesForRendering().spliterator(), false)
                        .filter(SkyCorpsEntity.class::isInstance).map(SkyCorpsEntity.class::cast)
                        .max(java.util.Comparator.comparing(SkyCorpsEntity::isGrappling)).orElseThrow();
                Vec3 at = seen.position().add(0, 1, 0);
                Vec3 eye = at.add(new Vec3(client.player.getX() - at.x, 0, client.player.getZ() - at.z).normalize().scale(9)).add(0, 2, 0);
                client.player.setPos(eye.x, eye.y - client.player.getEyeHeight(), eye.z);
                Vec3 look = at.subtract(eye);
                client.player.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
                client.player.setXRot((float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
                return seen.swingAnchor() != null;
            });
            context.waitTick();
            context.takeScreenshot("corps_" + (char) ('a' + i));
        }
        if (!flew) {
            throw new AssertionError("the corps must fly among the trees");
        }
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
