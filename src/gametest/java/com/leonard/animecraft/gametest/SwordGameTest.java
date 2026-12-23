package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.sword.SwordServer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Apat na espadang anime: hiwa sa bawat left-click at signature move sa right-click. */
public class SwordGameTest {
    /** Nakatayo sa kanlurang gilid, nakaharap sa silangan (+x). */
    private static ServerPlayer wielder(GameTestHelper helper, Item sword) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        for (BlockPos pos : BlockPos.betweenClosed(8, 1, 0, 8, 7, 7)) {
            helper.setBlock(pos, Blocks.STONE); // para hindi umabot ang mga move sa katabing test
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 pos = helper.absoluteVec(new Vec3(0.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        player.setYRot(-90);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sword));
        player.doTick(); // dito inilalapat ang attack damage ng hawak na espada
        return player;
    }

    private static LivingEntity golem(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(x, 2, z));
    }

    private static void cast(ServerPlayer player) {
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    private static float lost(LivingEntity mob) {
        return mob.getMaxHealth() - mob.getHealth();
    }

    private static void finish(GameTestHelper helper, ServerPlayer player, LivingEntity... mobs) {
        for (LivingEntity mob : mobs) {
            mob.discard();
        }
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static void slashHitsBothSides(GameTestHelper helper, Item sword) {
        ServerPlayer player = wielder(helper, sword);
        LivingEntity left = golem(helper, 2, 1);
        LivingEntity right = golem(helper, 2, 5);
        LivingEntity far = golem(helper, 6, 3);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(SwordServer.slash(player), "slash must start");
            helper.assertFalse(SwordServer.slash(player), "slash must have a cooldown");
            helper.assertTrue(lost(left) >= 7, "left mob must be slashed, lost " + lost(left));
            helper.assertTrue(lost(right) >= 7, "right mob must be slashed, lost " + lost(right));
            helper.assertValueEqual(lost(far), 0.0F, "damage on a mob out of reach");
            finish(helper, player, left, right, far);
        });
    }

    @GameTest(maxTicks = 40)
    public void crescentReaverSlashIsWide(GameTestHelper helper) {
        slashHitsBothSides(helper, ModItems.CRESCENT_REAVER);
    }

    @GameTest(maxTicks = 40)
    public void hanamaiSlashIsWide(GameTestHelper helper) {
        slashHitsBothSides(helper, ModItems.HANAMAI_BLADE);
    }

    @GameTest(maxTicks = 40)
    public void flameFangSlashIsWide(GameTestHelper helper) {
        slashHitsBothSides(helper, ModItems.FLAME_FANG);
    }

    @GameTest(maxTicks = 40)
    public void kusanagiSlashIsWide(GameTestHelper helper) {
        slashHitsBothSides(helper, ModItems.KUSANAGI_BLADE);
    }

    @GameTest(maxTicks = 40)
    public void slashDoesNotPassThroughWalls(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.FLAME_FANG);
        for (BlockPos pos : BlockPos.betweenClosed(2, 2, 0, 2, 6, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        LivingEntity hidden = golem(helper, 4, 3);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(SwordServer.slash(player), "slash must start");
            helper.assertValueEqual(lost(hidden), 0.0F, "damage behind a wall");
            finish(helper, player, hidden);
        });
    }

    @GameTest(maxTicks = 40)
    public void flameSlashBurns(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.FLAME_FANG);
        LivingEntity mob = golem(helper, 2, 3);
        helper.runAfterDelay(2, () -> {
            SwordServer.slash(player);
            helper.assertTrue(mob.getRemainingFireTicks() > 0, "flame slash must ignite");
            finish(helper, player, mob);
        });
    }

    /** Pangatlong hiwa ni Ichigo: may kasamang wave na umaabot sa malayo. */
    @GameTest(maxTicks = 80)
    public void thirdCrescentSlashSendsAWave(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.CRESCENT_REAVER);
        LivingEntity far = golem(helper, 6, 3);
        helper.runAfterDelay(2, () -> SwordServer.slash(player));
        helper.runAfterDelay(14, () -> SwordServer.slash(player));
        helper.runAfterDelay(25, () -> {
            helper.assertValueEqual(lost(far), 0.0F, "damage before the finisher");
            SwordServer.slash(player);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(lost(far) > 0, "the finisher wave must reach the far mob");
            finish(helper, player, far);
        });
    }

    @GameTest(maxTicks = 60)
    public void getsugaChargesThenPiercesEveryMob(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.CRESCENT_REAVER);
        LivingEntity near = golem(helper, 3, 3);
        LivingEntity far = golem(helper, 6, 3);
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(6, () -> helper.assertValueEqual(lost(near), 0.0F, "damage while still charging"));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(lost(near) >= 14, "near mob, lost " + lost(near));
            helper.assertTrue(lost(far) >= 14, "far mob, lost " + lost(far));
            finish(helper, player, near, far);
        });
    }

    @GameTest(maxTicks = 60)
    public void getsugaStopsAtWalls(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.CRESCENT_REAVER);
        for (BlockPos pos : BlockPos.betweenClosed(4, 2, 0, 4, 7, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        LivingEntity near = golem(helper, 2, 3);
        LivingEntity hidden = golem(helper, 6, 3);
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(lost(near) >= 14, "near mob, lost " + lost(near));
            helper.assertValueEqual(lost(hidden), 0.0F, "damage behind a wall");
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 3, 3));
            finish(helper, player, near, hidden);
        });
    }

    @GameTest(maxTicks = 60)
    public void flameTigerRunsForwardAndBurns(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.FLAME_FANG);
        LivingEntity far = golem(helper, 6, 3);
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(6, () -> helper.assertValueEqual(lost(far), 0.0F, "damage while still charging"));
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(lost(far) >= 11, "far mob, lost " + lost(far));
            helper.assertTrue(far.getRemainingFireTicks() > 0, "tiger must ignite");
            finish(helper, player, far);
        });
    }

    @GameTest(maxTicks = 60)
    public void waterDragonHitsAgainAndAgain(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.HANAMAI_BLADE);
        LivingEntity mob = golem(helper, 2, 3);
        int[] hits = {0};
        float[] last = {0, 0}; // [buhay na nawala, huling damage]
        helper.runAfterDelay(2, () -> cast(player));
        helper.onEachTick(() -> {
            float now = lost(mob);
            if (now > last[0]) {
                helper.assertTrue(now - last[0] > last[1], "each hit must be stronger than the last: " + last[1] + " then " + (now - last[0]));
                last[1] = now - last[0];
                last[0] = now;
                hits[0]++;
            }
        });
        helper.runAfterDelay(45, () -> {
            helper.assertValueEqual(hits[0], 5, "dragon hits");
            finish(helper, player, mob);
        });
    }

    @GameTest(maxTicks = 60)
    public void chidoriBladePiercesThenBursts(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.KUSANAGI_BLADE);
        LivingEntity mob = golem(helper, 2, 3);
        float[] pierced = {0};
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(14, () -> {
            pierced[0] = lost(mob);
            helper.assertTrue(pierced[0] >= 7, "the thrust must hit, lost " + pierced[0]);
            helper.assertTrue(mob.hasEffect(MobEffects.SLOWNESS), "the thrust must paralyze");
        });
        helper.runAfterDelay(32, () -> {
            helper.assertTrue(lost(mob) > pierced[0], "the lightning must burst afterwards");
            finish(helper, player, mob);
        });
    }

    @GameTest(maxTicks = 40)
    public void hagoromoSlashIsWide(GameTestHelper helper) {
        slashHitsBothSides(helper, ModItems.HAGOROMO_BLADE);
    }

    /** Tumama sa pader: sa tabi ng pader ang labas ng player, hindi sa loob nito. */
    @GameTest(maxTicks = 80)
    public void thrownHagoromoTeleportsToTheWall(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.HAGOROMO_BLADE);
        Vec3 start = player.position();
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(6, () -> helper.assertValueEqual(player.position(), start, "position while still aiming"));
        helper.runAfterDelay(30, () -> {
            Vec3 now = helper.relativeVec(player.position());
            helper.assertTrue(now.x > 6.5 && now.x < 7.8, "must land beside the wall, at " + now);
            helper.assertTrue(player.level().noCollision(player), "must not be stuck in blocks, at " + now);
            finish(helper, player);
        });
    }

    /** Tumama sa mob: masasaktan ito at sa harap nito lalabas ang player, hindi sa likod. */
    @GameTest(maxTicks = 80)
    public void thrownHagoromoStopsAtTheFirstMob(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.HAGOROMO_BLADE);
        LivingEntity mob = golem(helper, 5, 3);
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(30, () -> {
            Vec3 now = helper.relativeVec(player.position());
            helper.assertTrue(now.x > 2.5 && now.x < 5, "must appear in front of the mob, at " + now);
            helper.assertTrue(lost(mob) >= 11, "the thrown blade must hurt, lost " + lost(mob));
            finish(helper, player, mob);
        });
    }

    /** Itinapon pataas: babagsak din ito, at doon lilipat ang player. Dito, sa ilalim ng kisame. */
    @GameTest(maxTicks = 80)
    public void thrownHagoromoFitsUnderACeiling(GameTestHelper helper) {
        ServerPlayer player = wielder(helper, ModItems.HAGOROMO_BLADE);
        for (BlockPos pos : BlockPos.betweenClosed(0, 7, 0, 7, 7, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        player.setXRot(-60);
        helper.runAfterDelay(2, () -> cast(player));
        helper.runAfterDelay(30, () -> {
            Vec3 now = helper.relativeVec(player.position());
            helper.assertTrue(now.y > 4 && now.y < 5.3, "must hang just below the ceiling, at " + now);
            helper.assertTrue(player.level().noCollision(player), "must not be stuck in blocks, at " + now);
            finish(helper, player);
        });
    }
}
