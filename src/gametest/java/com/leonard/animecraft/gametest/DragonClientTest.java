package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

/** Itsura, lipad at mga atake ng anim na dragon. */
final class DragonClientTest {
    private static final String[] ELEMENTS = {"fire", "wind", "earth", "ice", "lightning", "water"} /* huli ang water: ginagawang dagat ang lupa */;

    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        run(world, "gamemode spectator @a");
        run(world, "time set 6000");
        for (String element : ELEMENTS) {
            boolean water = element.equals("water");
            // Tagiliran, pagkatapos ay harap; nakahinto para makita ang hugis.
            run(world, "tp @a 13 -57 6 90 8");
            run(world, "summon animecraft:" + element + "_dragon 0 " + (water ? "-58" : "-60") + " 0 {NoAI:1b,Rotation:[0f,0f]}");
            context.waitTicks(25);
            context.takeScreenshot("dragon_" + element + "_1side");
            run(world, "tp @a 6 -56 13 155 10");
            context.waitTicks(5);
            context.takeScreenshot("dragon_" + element + "_2front");
            run(world, "kill @e[type=!player]");
            context.waitTicks(25);
            if (!water) { // nakalapag at nakaupo
                run(world, "tp @a 9 -58 7 125 6");
                run(world, "summon animecraft:" + element + "_dragon 0 -60 0 {Rotation:[0f,0f],Sitting:1b,Owner:[I;1,2,3,4]}");
                context.waitTicks(40);
                context.takeScreenshot("dragon_" + element + "_3sit");
                run(world, "kill @e[type=!player]");
                context.waitTicks(25);
            }
            if (water) {
                run(world, "fill -16 -63 -10 16 -61 22 water");
                run(world, "fill 4 -63 -10 16 -60 22 sandstone");
                run(world, "tp @a -9 -57 9 -110 28");
            } else {
                run(world, "tp @a -12 -53 2 -80 8");
            }
            int shot = 0;
            Attack[] attacks = switch (element) {
                case "earth", "lightning" -> new Attack[]{Attack.RUSH, Attack.SUMMON};
                case "fire", "water" -> new Attack[]{Attack.BREATH, Attack.RUSH};
                default -> new Attack[]{Attack.BREATH, Attack.SUMMON};
            };
            for (Attack attack : attacks) {
                String height = water ? "-62" : element.equals("earth") ? "-60" : "-54";
                run(world, "summon animecraft:" + element + "_dragon " + (water ? "-6 " : "0 ") + height + " 0 {Rotation:[-30f,0f]}");
                run(world, "summon iron_golem " + (water ? attack == Attack.RUSH ? "0 -62 9" : "6 -59 9" : "5 -60 10"));
                context.waitTicks(8);
                world.getServer().runOnServer(server -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                    AABB around = AABB.ofSize(player.position(), 80, 60, 80);
                    ElementalDragonEntity dragon = player.level().getEntitiesOfClass(ElementalDragonEntity.class, around, dragonEntity -> dragonEntity.isAlive()).getFirst();
                    var golem = player.level().getEntities(EntityTypes.IRON_GOLEM, around, entity -> entity.isAlive()).getFirst();
                    golem.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                    dragon.setTarget(golem);
                    dragon.start(attack);
                });
                for (int i = 0; i < 8; i++) {
                    context.waitTicks(i == 0 ? 12 : 6);
                    context.takeScreenshot("dragon_" + element + "_atk_" + (char) ('a' + shot++));
                }
                run(world, "kill @e[type=!player]");
                context.waitTicks(25);
            }
        }
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
