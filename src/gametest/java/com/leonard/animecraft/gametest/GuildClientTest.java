package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.GuildMageEntity;
import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.PaleEmpressEntity;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.phys.AABB;

import java.util.function.BiConsumer;

/** Itsura at mga atake ng Guild Mage at Pale Empress. */
public class GuildClientTest implements FabricClientGameTest {
    private static final AABB AREA = new AABB(-40, -70, -40, 40, 0, 40);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("guild")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
            run(world, "gamemode creative @a");
            run(world, "time set 6000");
            look(context, world, "guild_mage");
            look(context, world, "pale_empress");

            // Mula sa gilid: bawat elemento ng mage.
            run(world, "tp @a 0 -59 -2.5 0 8");
            run(world, "summon animecraft:guild_mage -4 -60 3 {NoAI:1b,Rotation:[-90f,0f]}");
            run(world, "summon iron_golem 4 -60 3 {NoAI:1b,Rotation:[90f,0f]}");
            context.waitTicks(20);
            for (MagicElement element : MagicElement.values()) {
                with(world, GuildMageEntity.class, (mage, golem) -> mage.startCast(element));
                context.waitTicks(12);
                context.takeScreenshot("guild_" + element.name().toLowerCase() + "_a_circle");
                with(world, GuildMageEntity.class, (mage, golem) -> {
                    mage.startCast(null);
                    mage.release(mage.level().getServer().overworld(), element, golem);
                });
                context.waitTicks(5);
                context.takeScreenshot("guild_" + element.name().toLowerCase() + "_b_flight");
                context.waitTicks(4);
                context.takeScreenshot("guild_" + element.name().toLowerCase() + "_c_hit");
                context.waitTicks(6);
                context.takeScreenshot("guild_" + element.name().toLowerCase() + "_d_hit");
                context.waitTicks(25);
            }
            clear(context, world);

            run(world, "time set 18000");
            run(world, "effect give @a night_vision infinite 0 true");
            run(world, "tp @a 0 -58 -4 0 -5");
            run(world, "summon animecraft:pale_empress -4 -58 3 {Rotation:[-90f,0f]}");
            run(world, "summon iron_golem 5 -60 3 {NoAI:1b,Rotation:[90f,0f]}");
            context.waitTicks(5);
            with(world, PaleEmpressEntity.class, (empress, golem) -> {
                empress.setTarget(golem);
                empress.startRods();
            });
            for (char shot = 'a'; shot <= 'f'; shot++) {
                context.waitTicks(shot == 'a' ? 16 : 3);
                context.takeScreenshot("guild_rods_" + shot);
            }
            with(world, PaleEmpressEntity.class, (empress, golem) -> {
                golem.setNoAi(false);
                empress.startHair(golem);
            });
            for (char shot = 'a'; shot <= 'f'; shot++) {
                context.waitTicks(5);
                context.takeScreenshot("guild_hair_" + shot);
            }
            clear(context, world);
            run(world, "item replace entity @a hotbar.0 with animecraft:guild_mage_spawn_egg");
            run(world, "item replace entity @a hotbar.1 with animecraft:pale_empress_spawn_egg");
            context.waitTicks(10);
            context.takeScreenshot("guild_items");
        }
    }

    private static <T extends LivingEntity> void with(TestSingleplayerContext world, Class<T> type, BiConsumer<T, IronGolem> action) {
        world.getServer().runOnServer(server -> action.accept(
                server.overworld().getEntitiesOfClass(type, AREA).getFirst(),
                server.overworld().getEntitiesOfClass(IronGolem.class, AREA).getFirst()));
    }

    private static void look(ClientGameTestContext context, TestSingleplayerContext world, String name) {
        run(world, "tp @a 0 -60 0 0 8");
        int[] yaw = {180, 90, 0};
        for (int i = 0; i < 3; i++) {
            run(world, "summon animecraft:" + name + " " + (1.8 - i * 1.8) + " -60 2.8 {NoAI:1b,Rotation:[" + yaw[i] + "f,0f]}");
        }
        context.waitTicks(20);
        context.takeScreenshot("guild_look_" + name);
        clear(context, world);
    }

    private static void clear(ClientGameTestContext context, TestSingleplayerContext world) {
        run(world, "kill @e[type=!player]");
        context.waitTicks(25);
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
