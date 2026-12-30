package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.PaleEmpressEntity;
import com.leonard.animecraft.entity.TenrootEntity;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;

import java.util.function.Consumer;

/** Itsura ng Tenroot, mga atake nito, at ang buong ritwal ng Pale Empress. */
final class TenrootClientTest {
    static void play(ClientGameTestContext context, TestSingleplayerContext world) {
        context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
        run(world, "gamemode spectator @a");
        run(world, "time set 6000");
        run(world, "tp @a 7 -56 15 155 3");
        run(world, "summon animecraft:tenroot 0 -60 0 {NoAI:1b,Rotation:[0f,0f]}");
        context.waitTicks(30);
        context.takeScreenshot("tenroot_look_1front");
        run(world, "tp @a 19 -54 4 105 8");
        context.waitTicks(6);
        context.takeScreenshot("tenroot_look_2side");
        run(world, "tp @a 0.5 -55 11 180 0");
        context.waitTicks(6);
        context.takeScreenshot("tenroot_look_3eye");
        clear(context, world);

        for (TenrootEntity.Attack attack : new TenrootEntity.Attack[]{TenrootEntity.Attack.SWEEP, TenrootEntity.Attack.BOMB}) {
            boolean bomb = attack == TenrootEntity.Attack.BOMB;
            run(world, bomb ? "tp @a 22 -52 12 90 12" : "tp @a 17 -52 10 120 14");
            run(world, "summon animecraft:tenroot 0 -60 0 {Rotation:[0f,0f]}");
            run(world, "summon iron_golem 0 -60 " + (bomb ? 20 : 8));
            context.waitTicks(3);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                TenrootEntity tenroot = find(player, ModEntityTypes.TENROOT);
                Mob golem = find(player, EntityTypes.IRON_GOLEM);
                golem.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                tenroot.setTarget(golem);
                tenroot.start(attack);
            });
            for (int i = 0; i < 9; i++) {
                context.waitTicks(bomb ? i == 0 ? 20 : i < 3 ? 12 : 4 : i == 0 ? 10 : 4);
                context.takeScreenshot("tenroot_atk_" + (bomb ? "2bomb_" : "1sweep_") + i);
            }
            clear(context, world);
        }

        // Ritwal: hinihintay ang bawat yugto bago kumuha ng litrato.
        run(world, "tp @a 25 -50 21 130 4");
        run(world, "summon animecraft:tenroot 0 -60 0 {Rotation:[-40f,0f]}");
        run(world, "summon animecraft:pale_empress 9 -57 14");
        int shot = 0;
        for (int i = 0; i < 28; i++) {
            context.waitTicks(12);
            context.takeScreenshot("tenroot_ritual_" + (10 + shot++));
        }
        // Malapitan: kumakain, at ang bagong anyo.
        clear(context, world);
        run(world, "summon animecraft:pale_empress 0 -58 0 {NoAI:1b,Rotation:[0f,0f]}");
        context.waitTicks(3);
        server(world, player -> find(player, ModEntityTypes.PALE_EMPRESS).ascend((ServerLevel) player.level()));
        run(world, "tp @a 0.8 -57.6 4.5 170 5");
        context.waitTicks(40);
        context.takeScreenshot("tenroot_z_1ascended");
        run(world, "tp @a 6 -57 -5 45 0");
        context.waitTicks(5);
        context.takeScreenshot("tenroot_z_2back");
        clear(context, world);

        run(world, "tp @a 20 -52 10 115 10");
        run(world, "summon animecraft:pale_empress 0 -57 -2");
        run(world, "summon warden 2 -60 9");
        context.waitTicks(3);
        server(world, player -> {
            PaleEmpressEntity empress = find(player, ModEntityTypes.PALE_EMPRESS);
            empress.ascend((ServerLevel) player.level());
            empress.setTarget(find(player, EntityTypes.WARDEN));
            empress.startOrb();
        });
        for (int i = 0; i < 12; i++) {
            context.waitTicks(i == 0 ? 25 : 7);
            context.takeScreenshot("tenroot_z_3fight_" + (char) ('a' + i));
        }
        clear(context, world);
        enderDragon(context, world);
    }

    /** Totoong lumilipad na Ender Dragon: siya ang kusang hahabol, at tatablan ito ng mga atake niya. */
    private static void enderDragon(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "tp @a 30 -45 -30 45 0");
        run(world, "summon animecraft:pale_empress 0 -50 0");
        run(world, "summon ender_dragon 20 -45 20 {DragonPhase:0}");
        context.waitTicks(3);
        server(world, player -> find(player, ModEntityTypes.PALE_EMPRESS).ascend((ServerLevel) player.level()));
        float health = 200;
        int ticks = 0;
        while (health > 1 && ticks < 3000) { // 1 = bumabagsak na (DYING); 999 = nawala, hindi natalo
            context.waitTicks(20);
            ticks += 20;
            health = world.getServer().computeOnServer(server -> {
                var dragons = server.overworld().getEntities(EntityTypes.ENDER_DRAGON, dragon -> true);
                return dragons.isEmpty() ? 999F : dragons.getFirst().getHealth();
            });
            if (ticks % 100 == 0 && ticks <= 600) {
                context.takeScreenshot("tenroot_z_4ender_" + ticks);
            }
        }
        float left = world.getServer().computeOnServer(server -> {
            var empresses = server.overworld().getEntities(ModEntityTypes.PALE_EMPRESS, Mob::isAlive);
            return empresses.isEmpty() ? 0F : empresses.getFirst().getHealth();
        });
        org.slf4j.LoggerFactory.getLogger("tenroot").info("ENDER DRAGON health {} after {} ticks, empress health {}", health, ticks, left);
        if (health > 1 || left <= 0) {
            throw new AssertionError("the empress must beat the ender dragon: dragon " + health + ", empress " + left);
        }
        clear(context, world);
    }

    private static <T extends Mob> T find(ServerPlayer player, EntityType<T> type) {
        return player.level().getEntities(type, AABB.ofSize(player.position(), 120, 80, 120), Mob::isAlive).getFirst();
    }

    private static void server(TestSingleplayerContext world, Consumer<ServerPlayer> action) {
        world.getServer().runOnServer(server -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void clear(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "kill @e[type=!player]");
        context.waitTicks(25);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
