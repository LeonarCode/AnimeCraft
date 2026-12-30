package com.leonard.animecraft.gametest;

import com.leonard.animecraft.client.SupernovaGlow;
import com.leonard.animecraft.entity.SupernovaEntity;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.slf4j.LoggerFactory;

/** Supernova sa totoong client: 100 blocks ang hukay, kaya hindi ito kasya sa mga server test. */
final class SupernovaClientTest {
    private static final int GROUND = -28; // makapal na lupa para makita ang lalim ng hukay
    private static final BlockPos LAKE = new BlockPos(-101, GROUND - 1, 24);

    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "gamemode survival @a");
        run(world, "time set noon");
        run(world, "fill -112 -60 -112 112 " + (GROUND - 1) + " 112 stone");
        run(world, "fill -112 " + (GROUND - 1) + " -112 112 " + (GROUND - 1) + " 112 grass_block");
        run(world, "fill -110 " + (GROUND - 4) + " 0 -90 " + (GROUND - 1) + " 40 water");
        run(world, "tp @a 0 " + GROUND + " 0 0 0");
        run(world, "item replace entity @a hotbar.0 with animecraft:supernova");
        run(world, "summon item 6 " + GROUND + " 6 {Item:{id:\"minecraft:stone\",count:1}}");
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.getInput().lookAt(0, -10);
        context.waitTicks(20);
        check(glow(context) == 0, "control: no glow before casting");

        // Binitawan nang maaga: walang sabog at walang cooldown.
        for (CameraType camera : CameraType.values()) {
            context.runOnClient(client -> client.options.setCameraType(camera));
            context.getInput().holdKey(options -> options.keyUse);
            context.waitTicks(40);
            context.takeScreenshot("supernova_" + camera.name().toLowerCase() + "_a");
            context.waitTicks(50);
            context.takeScreenshot("supernova_" + camera.name().toLowerCase() + "_b");
            check(glow(context) > 0.8F, "surroundings must glow while charging, level " + glow(context));
            context.getInput().releaseKey(options -> options.keyUse);
            context.waitTicks(45);
            check(glow(context) == 0, "the glow must end with a cancelled charge, level " + glow(context));
        }
        check(world.getServer().computeOnServer(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            return !player.getCooldowns().isOnCooldown(player.getMainHandItem());
        }), "a cancelled charge must be free");

        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            golem(level, 0, 30);
            golem(level, 60, 24);
            golem(level, 0, -85); // lampas sa abot: 109 blocks mula sa gitna
            Wolf wolf = EntityTypes.WOLF.create(level, EntitySpawnReason.COMMAND);
            wolf.setPos(4, GROUND, 2);
            wolf.tame(server.getPlayerList().getPlayers().getFirst());
            level.addFreshEntity(wolf);
        });
        context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        context.getInput().lookAt(0, 3);
        context.getInput().holdKeyFor(options -> options.keyUse, 103);
        context.takeScreenshot("supernova_thrown");
        int waited = 0;
        while (phase(context) != SupernovaEntity.Phase.BURST && waited++ < 200) {
            context.waitTick();
            if (waited % 12 == 0) {
                context.takeScreenshot("supernova_fall_" + (char) ('a' + waited / 12));
            }
        }
        check(waited < 200, "the sun must reach the ground");
        BlockPos center = world.getServer().computeOnServer(server -> server.overworld()
                .getEntitiesOfClass(SupernovaEntity.class, new AABB(-200, -100, -200, 200, 100, 200)).getFirst().blockPosition());
        LoggerFactory.getLogger("sequence").info("SUPERNOVA center {}", center);
        check(center.getY() > GROUND - 6, "the sun must burst at the surface, not tunnel down, y " + center.getY());
        long start = System.nanoTime();
        int ticks = 0;
        while (phase(context) == SupernovaEntity.Phase.BURST && ticks < 1200) {
            if (ticks < 12 && ticks % 4 == 0 || ticks % 25 == 20) {
                context.takeScreenshot("supernova_burst_%03d".formatted(ticks));
            }
            context.waitTick();
            ticks++;
        }
        LoggerFactory.getLogger("sequence").info("SUPERNOVA burst {} ticks, {} ms", ticks, (System.nanoTime() - start) / 1_000_000);
        check(ticks < 400, "the burst took " + ticks + " ticks");
        context.waitTicks(60);
        context.takeScreenshot("supernova_crater");
        check(glow(context) == 0, "colours must return to normal, level " + glow(context));

        world.getServer().runOnServer(server -> {
            ServerLevel level = server.overworld();
            for (int[] at : new int[][]{{0, 0}, {50, 0}, {0, -50}, {97, 0}, {0, 80}}) {
                BlockPos pos = new BlockPos(center.getX() + at[0], GROUND - 1, center.getZ() + at[1]);
                if (Math.abs(pos.getX()) <= 112 && Math.abs(pos.getZ()) <= 112) {
                    check(level.getBlockState(pos).isAir(), "must be destroyed: " + pos + " " + level.getBlockState(pos));
                }
            }
            check(level.getBlockState(new BlockPos(center.getX(), center.getY() - SupernovaEntity.CRATER_DEPTH + 1, center.getZ())).isAir(), "30 deep");
            check(!level.getBlockState(new BlockPos(center.getX() + 104, GROUND - 1, center.getZ())).isAir(), "ground outside must stay");
            check(level.getBlockState(new BlockPos(0, -64, center.getZ())).is(Blocks.BEDROCK), "bedrock must stay");
            check(level.getBlockState(LAKE).is(Blocks.BASALT) || !level.getBlockState(LAKE).getFluidState().isEmpty(), "lake edge " + level.getBlockState(LAKE));
            int water = 0;
            for (BlockPos pos : BlockPos.betweenClosed(-95, -60, 0, 0, GROUND + 5, 60)) {
                BlockState state = level.getBlockState(pos);
                double x = pos.getX() - center.getX();
                double z = pos.getZ() - center.getZ();
                water += !state.getFluidState().isEmpty() && x * x + z * z < 97 * 97 ? 1 : 0;
            }
            check(water == 0, "water left in the crater: " + water);
            var golems = level.getEntitiesOfClass(IronGolem.class, new AABB(-200, -100, -200, 200, 100, 200));
            golems.sort(java.util.Comparator.comparingDouble(LivingEntity::getHealth));
            LoggerFactory.getLogger("sequence").info("SUPERNOVA golems {}", golems.stream().map(g -> g.position() + " " + g.getHealth()).toList());
            check(golems.size() == 2, "only the golem at the centre dies, left " + golems.size());
            float lost = 100 - golems.getFirst().getHealth();
            check(lost > 60 && lost < 100, "damage about 60 blocks away was " + lost);
            check(golems.getLast().getHealth() == 100, "the golem out of reach must be unharmed");
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            check(player.isAlive() && player.getHealth() == player.getMaxHealth(), "health of the caster " + player.getHealth());
            check(player.getY() < GROUND - 5, "the caster must have fallen into the crater, y " + player.getY());
            check(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "cooldown after casting");
            var wolves = level.getEntitiesOfClass(Wolf.class, new AABB(-200, -100, -200, 200, 100, 200));
            check(wolves.size() == 1 && wolves.getFirst().getHealth() == wolves.getFirst().getMaxHealth(), "the pet must be unharmed");
        });
        run(world, "gamemode spectator @a");
        run(world, "tp @a 0 40 -60");
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        context.getInput().lookAt(0, 40);
        context.waitTicks(40);
        context.getInput().lookAt(0, 41); // bagong tingin para makuha ang mga chunk na kararating lang
        context.waitTicks(200);
        context.takeScreenshot("supernova_crater_above");
    }

    private static void golem(ServerLevel level, int x, int z) {
        IronGolem golem = EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND);
        golem.setPos(x + 0.5, GROUND, z + 0.5);
        golem.setNoAi(true);
        level.addFreshEntity(golem);
    }

    /** Null kapag wala nang araw. */
    private static SupernovaEntity.Phase phase(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            for (var entity : client.level.entitiesForRendering()) {
                if (entity instanceof SupernovaEntity nova) {
                    return nova.phase();
                }
            }
            return null;
        });
    }

    private static float glow(ClientGameTestContext context) {
        return context.computeOnClient(client -> SupernovaGlow.level(1));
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
