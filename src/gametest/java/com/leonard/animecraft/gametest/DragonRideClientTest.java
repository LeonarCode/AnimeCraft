package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Totoong mga key: lipad, atake at baba ng nakasakay; saka ang mage na nagpapaamo. */
final class DragonRideClientTest {
    private static final String[] ELEMENTS = {"fire", "wind", "earth", "ice", "lightning", "water"};

    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> {
            for (KeyMapping key : client.options.keyMappings) {
                boolean ours = key.getName().startsWith("key.animecraft.dragon") || key.getName().startsWith("key.debug"); // F3 muna ang debug
                if (!ours && (key.getDefaultKey().getValue() == InputConstants.KEY_V || key.getDefaultKey().getValue() == InputConstants.KEY_B)) {
                    throw new AssertionError("V/B already used by " + key.getName());
                }
            }
        });
        run(world, "gamemode survival @a");
        run(world, "time set 6000");
        for (String element : ELEMENTS) {
            boolean water = element.equals("water");
            boolean flies = !water && !element.equals("earth");
            if (water) {
                run(world, "fill -14 -63 -10 14 -61 30 water");
            }
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            run(world, "tp @a 3 " + (water ? "-61" : "-60") + " 0 0 0");
            run(world, "summon animecraft:" + element + "_dragon 0 " + (water ? "-62" : "-60") + " 0 {Rotation:[0f,0f]}");
            context.waitTicks(5);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                ElementalDragonEntity dragon = dragon(player);
                dragon.tame(player);
                dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            });
            context.waitTicks(25);
            context.takeScreenshot("ride_" + element + "_1back");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            context.waitTicks(3);
            context.takeScreenshot("ride_" + element + "_2front");
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            context.waitTicks(3);
            context.takeScreenshot("ride_" + element + "_3eyes");
            context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
            Vec3 before = context.computeOnClient(client -> client.player.position());
            if (flies) { // pataas, saka pasulong
                context.getInput().holdKey(options -> options.keyJump);
                context.waitTicks(25);
                context.getInput().releaseKey(options -> options.keyJump);
            }
            context.getInput().holdKey(options -> options.keyUp);
            context.waitTicks(20);
            context.takeScreenshot("ride_" + element + "_4move");
            context.getInput().releaseKey(options -> options.keyUp);
            Vec3 after = context.computeOnClient(client -> client.player.position());
            Vec3 server = world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().position());
            org.slf4j.LoggerFactory.getLogger("ride").info("RIDE {} moved {} server gap {}", element, after.subtract(before), server.distanceTo(after));
            if (after.z - before.z < 3 || flies && after.y - before.y < 5 || server.distanceTo(after) > 3) {
                throw new AssertionError(element + " did not obey: moved " + after.subtract(before) + ", server gap " + server.distanceTo(after));
            }
            context.waitTicks(25);
            // Kalaban sa harap at ibaba; sabay na tinitingnan at inaatake gamit ang totoong key.
            world.getServer().runOnServer(s -> {
                ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
                var husk = EntityTypes.IRON_GOLEM.spawn(player.level(), net.minecraft.core.BlockPos.containing(player.getX(),
                        water ? -61 : -60, player.getZ() + 12), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                husk.setNoAi(true);
            });
            for (int slot = 0; slot < 2; slot++) {
                int number = slot;
                context.waitTicks(20);
                context.runOnClient(client -> client.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                        client.level.getEntities(EntityTypes.IRON_GOLEM, client.player.getBoundingBox().inflate(60), e -> true).getFirst().getBoundingBox().getCenter()));
                context.waitTicks(40);
                context.getInput().pressKey(number == 0 ? InputConstants.KEY_V : InputConstants.KEY_B);
                context.waitTicks(3);
                Attack attack = world.getServer().computeOnServer(s -> dragon(s.getPlayerList().getPlayers().getFirst()).attack());
                if (attack == Attack.NONE) {
                    throw new AssertionError(element + " ignored key " + number);
                }
                context.waitTicks(20);
                context.takeScreenshot("ride_" + element + "_5atk" + number + "a");
                context.waitTicks(9);
                context.takeScreenshot("ride_" + element + "_5atk" + number + "b");
                context.waitTicks(80);
            }
            context.getInput().holdKeyFor(options -> options.keyShift, 3);
            context.waitTicks(4);
            if (context.computeOnClient(client -> client.player.isPassenger())) {
                throw new AssertionError("Shift must dismount " + element);
            }
            run(world, "kill @e[type=!player]");
            context.waitTicks(25);
            run(world, "effect clear @a");
            run(world, "kill @e[type=item]");
            run(world, "clear @a"); // walang hawak dapat para makasakay
        }

        // Mage: tawag, alok, sakay, laban.
        run(world, "fill -14 -63 -10 14 -61 30 grass_block");
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        run(world, "gamemode spectator @a");
        run(world, "tp @a 13 -56 8 110 12");
        run(world, "summon animecraft:fire_dragon 0 -54 0");
        run(world, "summon animecraft:guild_mage 8 -60 2");
        int shot = 0;
        for (int i = 0; i < 80 && shot < 4; i++) {
            context.waitTicks(15);
            boolean riding = world.getServer().computeOnServer(s -> dragon(s.getPlayerList().getPlayers().getFirst()).isVehicle());
            if (i == 3 || i == 7 || riding) {
                context.takeScreenshot("ride_mage_1tame_" + (char) ('a' + i / 26) + (char) ('a' + i % 26));
                shot += riding ? 1 : 0;
            }
        }
        if (shot == 0) {
            throw new AssertionError("the mage never tamed the dragon");
        }
        run(world, "summon husk 10 -60 14 {NoAI:1b}");
        run(world, "summon ravager 6 -60 16 {NoAI:1b}");
        for (int i = 0; i < 8; i++) {
            context.waitTicks(18);
            run(world, "execute as @a at @s facing entity @n[type=animecraft:guild_mage] eyes run tp @s ~ ~ ~ ~ ~");
            context.waitTicks(3);
            context.takeScreenshot("ride_mage_2fight_" + i);
        }
    }

    private static ElementalDragonEntity dragon(ServerPlayer player) {
        return player.level().getEntitiesOfClass(ElementalDragonEntity.class, AABB.ofSize(player.position(), 160, 120, 160),
                ElementalDragonEntity::isAlive).getFirst();
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
