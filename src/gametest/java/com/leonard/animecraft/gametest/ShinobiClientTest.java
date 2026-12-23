package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;

/** Itsura ng Shinobi: harap, likod, takbo at laban. */
public class ShinobiClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientTestFilter.skips("shinobi")) {
            return;
        }
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON)); // naiiwan ng ibang test
            world.getServer().runCommand("gamemode creative @a");
            world.getServer().runCommand("time set 6000");
            world.getServer().runCommand("item replace entity @a hotbar.0 with animecraft:shinobi_spawn_egg");
            world.getServer().runCommand("item replace entity @a hotbar.1 with animecraft:shinobi_katana");
            world.getServer().runCommand("tp @a 0 -60 0 0 10");
            // Harap, gilid at likod nang sabay; kasama ang villager para maikumpara.
            world.getServer().runCommand("summon animecraft:shinobi 1.6 -60 3.2 {NoAI:1b,Rotation:[180f,0f],equipment:{mainhand:{id:\"animecraft:shinobi_katana\"}}}");
            world.getServer().runCommand("summon animecraft:shinobi 0 -60 3.2 {NoAI:1b,Rotation:[90f,0f],equipment:{mainhand:{id:\"animecraft:shinobi_katana\"}}}");
            world.getServer().runCommand("summon animecraft:shinobi -1.6 -60 3.2 {NoAI:1b,Rotation:[0f,0f],equipment:{mainhand:{id:\"animecraft:shinobi_katana\"}}}");
            world.getServer().runCommand("summon villager 3.2 -60 3.6 {NoAI:1b,Rotation:[180f,0f]}");
            context.waitTicks(20);
            context.takeScreenshot("shinobi_look");
            world.getServer().runCommand("kill @e[type=!player]");
            context.waitTicks(25);

            world.getServer().runCommand("tp @a 0 -59 -3 0 15");
            world.getServer().runCommand("summon animecraft:shinobi -5 -60 4");
            world.getServer().runCommand("summon husk 5 -60 4 {NoAI:1b,Rotation:[90f,0f],attributes:[{id:\"max_health\",base:200}],Health:200f}");
            for (int i = 0; i < 12; i++) {
                context.waitTicks(i < 8 ? 1 : 4); // bawat tick sa simula: hindi dapat dumulas ang teleport
                context.takeScreenshot("shinobi_fight_" + (char) ('a' + i));
            }
        }
    }
}
