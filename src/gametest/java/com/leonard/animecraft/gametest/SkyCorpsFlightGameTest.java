package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.SkyCorpsEntity;
import com.leonard.animecraft.entity.StonehideTitanEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

import java.util.HashSet;
import java.util.Set;

/** Paglipad ng Sky Corps sa mga puno at bangin kapag walang titan. */
public class SkyCorpsFlightGameTest {
    private static final int LOW = -8;
    private static final int HIGH = 16;

    /** Malaking patag na may harang sa gilid para hindi mahulog ang sundalo. */
    private static void field(GameTestHelper helper) {
        for (int x = LOW; x <= HIGH; x += 6) {
            for (int z = LOW; z <= HIGH; z += 6) {
                BlockPos pos = helper.absolutePos(new BlockPos(x, 1, z));
                helper.getLevel().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(LOW, 1, LOW, HIGH, 24, HIGH)) {
            boolean edge = pos.getX() == LOW || pos.getX() == HIGH || pos.getZ() == LOW || pos.getZ() == HIGH;
            helper.setBlock(pos, pos.getY() == 1 ? Blocks.GRASS_BLOCK : edge ? Blocks.BARRIER : Blocks.AIR);
        }
    }

    private static void tree(GameTestHelper helper, int x, int z) {
        for (BlockPos pos : BlockPos.betweenClosed(x - 1, 8, z - 1, x + 1, 11, z + 1)) {
            helper.setBlock(pos, Blocks.OAK_LEAVES);
        }
        for (int y = 2; y <= 10; y++) {
            helper.setBlock(new BlockPos(x, y, z), Blocks.OAK_LOG);
        }
    }

    private static void forest(GameTestHelper helper) {
        field(helper);
        tree(helper, -4, -4);
        tree(helper, 12, -3);
        tree(helper, -3, 12);
        tree(helper, 12, 12);
        tree(helper, 4, 9);
    }

    private static SkyCorpsEntity soldier(GameTestHelper helper) {
        return ModEntityTypes.SKY_CORPS.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 3)), EntitySpawnReason.SPAWN_ITEM_USE);
    }

    private static void finish(GameTestHelper helper, LivingEntity... mobs) {
        for (LivingEntity mob : mobs) {
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 500, padding = 26, skyAccess = true)
    public void soldierSwingsFromTreeToTree(GameTestHelper helper) {
        forest(helper);
        SkyCorpsEntity soldier = soldier(helper);
        double floor = soldier.getY();
        Set<BlockPos> anchors = new HashSet<>();
        double[] highest = {0};
        helper.onEachTick(() -> {
            BlockPos anchor = soldier.swingAnchor();
            if (anchor != null) {
                anchors.add(anchor);
                highest[0] = Math.max(highest[0], soldier.getY() - floor);
                helper.assertTrue(soldier.isGrappling(), "the cable must be visible");
                helper.assertFalse(helper.getLevel().getBlockState(anchor).isAir(), "must hook something solid");
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(anchors.size() >= 3, "must swing from anchor to anchor, anchors " + anchors.size());
            helper.assertTrue(highest[0] > 3.5, "must leave the ground, highest " + highest[0]);
            helper.assertValueEqual(soldier.getHealth(), soldier.getMaxHealth(), "health");
            finish(helper, soldier);
        });
    }

    @GameTest(maxTicks = 900, padding = 26, skyAccess = true)
    public void soldierKeepsWatchFromTheCliff(GameTestHelper helper) {
        field(helper);
        for (BlockPos pos : BlockPos.betweenClosed(LOW + 1, 2, 9, HIGH - 1, 12, HIGH - 1)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        SkyCorpsEntity soldier = soldier(helper);
        double top = helper.absolutePos(new BlockPos(4, 13, 10)).getY();
        int[] perched = {0};
        BlockPos[] last = {null};
        int[] held = {0};
        helper.onEachTick(() -> {
            BlockPos anchor = soldier.swingAnchor();
            held[0] = anchor != null && anchor.equals(last[0]) ? held[0] + 1 : 0;
            last[0] = anchor;
            helper.assertTrue(held[0] < 70, "must not hover over the landing spot");
        });
        helper.onEachTick(() -> perched[0] = soldier.onGround() && soldier.getY() >= top - 0.1 && !soldier.isGrappling() ? perched[0] + 1 : 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(perched[0] >= 40, "must rest on top of the cliff, ticks " + perched[0]);
            finish(helper, soldier);
        });
    }

    /** May puwang sa loob ng mga dahon: sa pinakatuktok pa rin dapat magbantay. */
    @GameTest(maxTicks = 900, padding = 26, skyAccess = true)
    public void soldierPerchesAboveTheLeaves(GameTestHelper helper) {
        field(helper);
        for (int[] at : new int[][]{{-3, -3}, {11, -3}, {-3, 11}, {11, 11}}) {
            for (BlockPos pos : BlockPos.betweenClosed(at[0] - 2, 6, at[1] - 2, at[0] + 2, 13, at[1] + 2)) {
                helper.setBlock(pos, pos.getY() >= 10 && pos.getY() <= 12 ? Blocks.AIR : Blocks.OAK_LEAVES);
            }
            for (int y = 2; y <= 13; y++) {
                helper.setBlock(new BlockPos(at[0], y, at[1]), Blocks.OAK_LOG);
            }
        }
        SkyCorpsEntity[] squad = new SkyCorpsEntity[5]; // random ang kinakabitan: marami para hindi makalusot sa suwerte
        java.util.Arrays.setAll(squad, i -> soldier(helper));
        double floor = squad[0].getY();
        int[] resting = new int[squad.length];
        Set<Integer> perched = new HashSet<>();
        helper.onEachTick(() -> {
            for (int i = 0; i < squad.length; i++) {
                double height = squad[i].getY() - floor;
                resting[i] = squad[i].onGround() && height > 4 ? resting[i] + 1 : 0;
                helper.assertTrue(resting[i] < 10 || height > 10, "perched inside the leaves at height " + height);
                if (resting[i] >= 30) {
                    perched.add(i);
                }
            }
        });
        helper.succeedWhen(() -> {
            helper.assertValueEqual(perched.size(), squad.length, "soldiers on the treetops");
            finish(helper, squad);
        });
    }

    /** Mas mahalaga ang titan kaysa sa paglipad-lipad. */
    @GameTest(maxTicks = 500, padding = 26, skyAccess = true)
    public void soldierLeavesTheTreesForATitan(GameTestHelper helper) {
        forest(helper);
        SkyCorpsEntity soldier = soldier(helper);
        StonehideTitanEntity[] titan = {null};
        helper.succeedWhen(() -> {
            if (titan[0] == null) {
                helper.assertTrue(soldier.swingAnchor() != null, "must fly among the trees first");
                titan[0] = helper.spawnWithNoFreeWill(ModEntityTypes.STONEHIDE_TITAN, new BlockPos(4, 2, 4));
            }
            helper.assertTrue(soldier.cableTarget() == titan[0], "must hook the titan");
            helper.assertTrue(soldier.swingAnchor() == null, "one cable target at a time");
            finish(helper, soldier, titan[0]);
        });
    }

    /** Walang lilipad habang may kaaway na dapat harapin. */
    @GameTest(maxTicks = 200, padding = 26, skyAccess = true)
    public void soldierDoesNotFleeFromAFight(GameTestHelper helper) {
        forest(helper);
        SkyCorpsEntity soldier = soldier(helper);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(5, 2, 5));
        helper.runAfterDelay(20, () -> soldier.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 1));
        int[] fled = {0};
        helper.onEachTick(() -> {
            fled[0] = soldier.getTarget() != null && soldier.swingAnchor() != null ? fled[0] + 1 : 0;
            helper.assertTrue(fled[0] < 4, "must fight, not fly");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "must hit back");
            finish(helper, soldier, husk);
        });
    }
}
