package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.SecondMoon;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.GZIPInputStream;

/** Gravity Tomb sa Ascended Pale Empress: malaking buwan na aakyat at mananatili sa langit. */
final class SecondMoonClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "gamemode survival @a");
        run(world, "time set 17500");
        run(world, "fill -50 -60 -40 50 -40 70 stone");
        run(world, "fill -50 -40 -40 50 -40 70 grass_block");
        run(world, "tp @a 0 -39 0 0 0");
        run(world, "item replace entity @a hotbar.0 with animecraft:gravity_tomb");
        context.waitTicks(40);
        context.getInput().lookAt(0, -80);
        context.waitTicks(5);
        context.takeScreenshot("second_moon_0_control");
        check(glow(context) == 0, "control: only one moon");

        run(world, "summon animecraft:pale_empress 0 -38 20");
        context.waitTicks(3);
        world.getServer().runOnServer(server -> server.overworld().getEntities(ModEntityTypes.PALE_EMPRESS, Mob::isAlive)
                .forEach(empress -> {
                    empress.ascend((ServerLevel) empress.level());
                    empress.setNoAi(true);
                }));
        context.getInput().lookAt(0, -2);
        context.waitTicks(3);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitTicks(3);
        check(context.computeOnClient(client -> client.player.getCooldowns().isOnCooldown(client.player.getMainHandItem())), "must have been cast");
        context.getInput().lookAt(0, -30);
        run(world, "tp @a 0 -39 -30");
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        int passed = 3;
        for (int shot : new int[]{40, 60, 75, 92, 103, 130, 170, 200, 230, 260, 290, 318}) {
            context.waitTicks(shot - passed);
            passed = shot;
            if (shot > 170) {
                context.getInput().lookAt(0, shot > 230 ? -75 : -55);
            }
            context.takeScreenshot("second_moon_1_rise_%03d".formatted(shot));
        }
        context.waitTicks(120);
        context.getInput().lookAt(0, -80);
        context.waitTicks(5);
        context.takeScreenshot("second_moon_2_sky");
        check(glow(context) == 1, "the client must know about the moon, level " + glow(context));
        check(context.computeOnClient(client -> client.player.isAlive()), "the caster lives");

        world.getServer().runOnServer(server -> server.saveEverything(false, true, true));
        check(world.getServer().computeOnServer(server -> {
            try (var files = Files.walk(server.getWorldPath(LevelResource.ROOT))) {
                return files.filter(file -> file.toString().endsWith(".dat")).anyMatch(file -> {
                    try (var in = new GZIPInputStream(Files.newInputStream(file))) {
                        return new String(in.readAllBytes(), StandardCharsets.ISO_8859_1).contains("animecraft:second_moon");
                    } catch (IOException notCompressed) {
                        return false;
                    }
                });
            } catch (IOException failure) {
                throw new AssertionError(failure);
            }
        }), "the moon must be saved with the world");
        world.getServer().runOnServer(server -> server.overworld().removeAttached(SecondMoon.SINCE));
        context.waitTicks(5);
        check(glow(context) == 0, "removed for the next tests");
    }

    private static float glow(ClientGameTestContext context) {
        return context.computeOnClient(client -> SecondMoon.brightness(client.level, 0));
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
