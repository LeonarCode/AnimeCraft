package com.leonard.animecraft.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.world.level.gamerules.GameRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Lahat ng client test, sunod-sunod sa iisang mundo. Bago ang bawat isa, bagong buhay ang player at patag ulit ang lupa.
 * Tuloy pa rin ang iba kapag may bumagsak, at sabay-sabay iuulat sa dulo.
 * ANIMECRAFT_CLIENT_TEST=moon,sword para sa ilan lang.
 */
public class ClientSequenceTest implements FabricClientGameTest {
    /** Ticks bawat segundo; 20 ang karaniwan. */
    public static final float TICK_RATE = 80;
    private static final Logger LOGGER = LoggerFactory.getLogger("sequence");
    private static final int REACH = 112; // abot ng pinakamalayong lipad at pagsabog sa mga test
    private static final int ROOF = 40;

    private record Part(String name, BiConsumer<ClientGameTestContext, TestSingleplayerContext> play) {
    }

    private static final List<Part> PARTS = List.of(
            new Part("moon", MoonGodDreamClientTest::play),
            new Part("susanoo", SusanooClientTest::play),
            new Part("sword", SwordClientTest::play),
            new Part("kunai", KunaiClientTest::play),
            new Part("clone", ShadowCloneClientTest::play),
            new Part("jutsu", JutsuClientTest::play),
            new Part("turtle", KiClientTest::play),
            new Part("lance", DuskLanceClientTest::play),
            new Part("shinobi", ShinobiClientTest::play),
            new Part("monster", MonsterClientTest::play),
            new Part("slime", SlimeClientTest::play),
            new Part("titan", TitanClientTest::play),
            new Part("corps", SkyCorpsFlightClientTest::play),
            new Part("shift", TitanShiftClientTest::play),
            new Part("guild", GuildClientTest::play),
            new Part("amulet", AmuletClientTest::play),
            new Part("repulsion", RepulsionClientTest::play),
            new Part("eye", EyeClientTest::play),
            new Part("moon2", SecondMoonClientTest::play),
            new Part("tenroot", TenrootClientTest::play),
            new Part("dragon", DragonClientTest::play),
            new Part("ride", DragonRideClientTest::play),
            new Part("spirit", SpiritBombClientTest::play),
            new Part("nova", SupernovaClientTest::play),
            new Part("gear", GearFlightClientTest::play)
    );

    @Override
    public void runTest(ClientGameTestContext context) {
        String only = System.getenv("ANIMECRAFT_CLIENT_TEST");
        Set<String> chosen = only == null || only.isBlank() ? Set.of() : Set.of(only.split(","));
        List<Part> parts = PARTS.stream().filter(part -> chosen.isEmpty() || chosen.contains(part.name)).toList();
        if (parts.isEmpty()) {
            throw new AssertionError("no client test is named " + only);
        }
        List<Throwable> failures = new ArrayList<>();
        context.runOnClient(client -> { // ang monitor at layo ng tanaw ang pumipigil sa bilis ng ticks
            client.options.enableVsync().set(false);
            client.options.framerateLimit().set(260);
            client.options.renderDistance().set(8);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            run(world, "tick rate " + (int) TICK_RATE);
            run(world, "gamerule spawn_mobs false");
            run(world, "gamerule immediate_respawn true");
            run(world, "gamerule max_block_modifications 100000000");
            run(world, "forceload add " + -REACH + " " + -REACH + " " + REACH + " " + REACH);
            for (Part part : parts) {
                long start = System.nanoTime();
                try {
                    reset(context, world, part != parts.getFirst()); // bago pa ang player sa una
                    long ready = System.nanoTime();
                    long tick = context.computeOnClient(client -> client.level.getGameTime());
                    part.play.accept(context, world);
                    long ticks = context.computeOnClient(client -> client.level.getGameTime()) - tick;
                    LOGGER.info("SEQUENCE {} passed in {} s ({} ticks) after {} s of reset", part.name, (System.nanoTime() - ready) / 1_000_000_000,
                            ticks, (ready - start) / 1_000_000_000);
                } catch (AssertionError | RuntimeException failure) {
                    LOGGER.error("SEQUENCE {} FAILED", part.name, failure);
                    failures.add(new AssertionError(part.name + ": " + failure.getMessage(), failure));
                }
            }
        }
        if (!failures.isEmpty()) {
            AssertionError all = new AssertionError(failures.size() + " client tests failed: " + failures.stream().map(Throwable::getMessage).toList());
            failures.forEach(all::addSuppressed);
            throw all;
        }
    }

    /** Bagong player (walang cooldown, epekto o hawak), walang ibang entity, at orihinal na lupa. */
    private static void reset(ClientGameTestContext context, TestSingleplayerContext world, boolean respawn) {
        run(world, "gamemode survival @a");
        if (respawn) {
            run(world, "clear @a");
            int old = context.computeOnClient(client -> System.identityHashCode(client.player));
            run(world, "kill @a");
            context.waitFor(client -> client.player != null && client.player.isAlive() && System.identityHashCode(client.player) != old, 200);
        }
        run(world, "kill @e[type=!player]");
        run(world, "weather clear");
        String area = " " + -REACH + " %d " + -REACH + " " + REACH + " %d " + REACH + " ";
        run(world, "fill" + area.formatted(-60, ROOF) + "air");
        run(world, "fill" + area.formatted(-61, -61) + "grass_block");
        run(world, "fill" + area.formatted(-63, -62) + "dirt");
        run(world, "tp @a 0 -60 0 0 0");
        context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.setCameraEntity(client.player);
            client.player.getInventory().setSelectedSlot(0);
            client.particleEngine.clearParticles();
        });
        context.getInput().lookAt(0, 0);
        context.waitTicks(20);
        run(world, "kill @e[type=!player]"); // mga nalaglag na item
    }

    private static void run(TestSingleplayerContext world, String command) {
        world.getServer().runCommand(command);
    }
}
