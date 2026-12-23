package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.ShinobiEntity;
import com.leonard.animecraft.item.ModItems;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** Shinobi: ugaling iron golem, teleport na parang Enderman. */
public class ShinobiGameTest {
    /** May pader at bubong para hindi makita ang mga mob ng katabing test. */
    private static ShinobiEntity shinobi(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 5, 7)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7;
            helper.setBlock(pos, pos.getY() == 1 || pos.getY() == 5 || edge ? Blocks.STONE : Blocks.AIR);
        }
        return ModEntityTypes.SHINOBI.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 3)),
                EntitySpawnReason.SPAWN_ITEM_USE);
    }

    static Mob still(GameTestHelper helper, EntityType<? extends Mob> type) {
        return helper.spawnWithNoFreeWill(type, new BlockPos(6, 2, 3));
    }

    static ServerPlayer player(GameTestHelper helper, GameType mode) {
        // Laging creative ang mock player ng GameTestHelper, kaya totoong ServerPlayer ang ginagamit dito.
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "shinobi-test"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.setGameMode(mode);
        Vec3 pos = helper.absoluteVec(new Vec3(5.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    private static void hit(GameTestHelper helper, ShinobiEntity shinobi, ServerPlayer player) {
        shinobi.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
    }

    static void finish(GameTestHelper helper, ServerPlayer player, LivingEntity... mobs) {
        for (LivingEntity mob : mobs) {
            mob.discard();
        }
        if (player != null) {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void shinobiSpawnsWithAKatana(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        helper.assertTrue(shinobi.getMainHandItem().is(ModItems.SHINOBI_KATANA), "must hold a katana");
        finish(helper, null, shinobi);
    }

    @GameTest(maxTicks = 300)
    public void shinobiKillsMonsters(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        Mob husk = still(helper, EntityTypes.HUSK);
        helper.succeedWhen(() -> {
            helper.assertFalse(husk.isAlive(), "husk must die, health " + husk.getHealth());
            shinobi.discard();
        });
    }

    @GameTest(maxTicks = 100)
    public void shinobiLeavesCreepersAndAnimalsAlone(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        Mob creeper = still(helper, EntityTypes.CREEPER);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(6, 2, 5));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(shinobi.getTarget() == null, "must not target " + shinobi.getTarget());
            finish(helper, null, shinobi, creeper, cow);
        });
    }

    @GameTest(maxTicks = 200)
    public void shinobiFightsBackInSurvival(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(shinobi.getTarget() == null, "must be peaceful until hit");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health before the fight");
            hit(helper, shinobi, player);
        });
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "must fight back");
            finish(helper, player, shinobi);
        });
    }

    @GameTest(maxTicks = 100)
    public void shinobiIgnoresCreativePlayers(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        ServerPlayer player = player(helper, GameType.CREATIVE);
        helper.runAfterDelay(5, () -> hit(helper, shinobi, player));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(shinobi.getTarget() == null, "must not target a creative player");
            finish(helper, player, shinobi);
        });
    }

    /** Lalampas lang siya sa husk kung nag-teleport sa likod nito; hihinto sa harap ang naglalakad. */
    @GameTest(maxTicks = 60)
    public void shinobiTeleportsBehindAFarTarget(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(4, 2, 5));
        husk.setYRot(90); // nakatingin sa Shinobi (-x)
        helper.runAfterDelay(20, () -> {
            Vec3 start = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
            shinobi.setPos(start.x, start.y, start.z);
            husk.setHealth(husk.getMaxHealth());
            shinobi.setTarget(husk);
        });
        boolean[] behind = {false};
        helper.onEachTick(() -> behind[0] |= shinobi.getX() > husk.getX());
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(behind[0], "must appear behind the target");
            finish(helper, null, shinobi, husk);
        });
    }

    @GameTest(maxTicks = 40)
    public void shinobiDodgesArrows(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        helper.runAfterDelay(5, () -> {
            Vec3 before = shinobi.position();
            Arrow arrow = new Arrow(helper.getLevel(), before.x, before.y, before.z, new ItemStack(Items.ARROW), null);
            boolean hurt = shinobi.hurtServer(helper.getLevel(), helper.getLevel().damageSources().arrow(arrow, null), 6);
            helper.assertFalse(hurt, "arrow must miss");
            helper.assertValueEqual(shinobi.getHealth(), shinobi.getMaxHealth(), "health after the arrow");
            helper.assertTrue(shinobi.position().distanceTo(before) > 1, "must teleport away");
            finish(helper, null, shinobi);
        });
    }

    @GameTest(maxTicks = 700)
    public void shinobiTeleportsWhileWandering(GameTestHelper helper) {
        ShinobiEntity shinobi = shinobi(helper);
        Vec3[] last = {shinobi.position()};
        boolean[] jumped = {false};
        helper.onEachTick(() -> {
            jumped[0] |= shinobi.position().distanceTo(last[0]) > 3;
            last[0] = shinobi.position();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(jumped[0], "must teleport by itself");
            shinobi.discard();
        });
    }

    @GameTest(maxTicks = 20)
    public void shinobiSpawnsNaturallyInForests(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        helper.assertTrue(spawnsIn(biomes.getOrThrow(Biomes.FOREST).value()), "must spawn in forests");
        helper.assertFalse(spawnsIn(biomes.getOrThrow(Biomes.NETHER_WASTES).value()), "must not spawn in the Nether");
        BlockPos ground = new BlockPos(3, 1, 3);
        helper.setBlock(ground, Blocks.GRASS_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(SpawnPlacements.checkSpawnRules(ModEntityTypes.SHINOBI, helper.getLevel(),
                    EntitySpawnReason.NATURAL, helper.absolutePos(ground.above()), helper.getLevel().getRandom()),
                    "must be allowed on lit grass");
            helper.succeed();
        });
    }

    private static boolean spawnsIn(Biome biome) {
        return biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
                .getMobsInCategory(MobCategory.CREATURE).unwrap().stream()
                .anyMatch(entry -> entry.value().type() == ModEntityTypes.SHINOBI);
    }
}
