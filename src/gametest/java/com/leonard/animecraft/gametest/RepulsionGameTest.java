package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.DivineRepulsionEntity;
import com.leonard.animecraft.entity.MagicSpellEntity;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Divine Repulsion: ipon, saka alon ng pwersa mula sa caster. Nasa (4, 2, 4) ang player. */
public class RepulsionGameTest {
    private static ServerPlayer caster(GameTestHelper helper) {
        ServerPlayer player = TitanShiftGameTest.player(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DIVINE_REPULSION));
        return player;
    }

    private static void cast(GameTestHelper helper, ServerPlayer player) {
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static boolean hurt(Mob mob) {
        return mob.getHealth() < mob.getMaxHealth();
    }

    @GameTest(maxTicks = 60, padding = 24, skyAccess = true)
    public void waveReachesTheNearOnesFirst(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        Mob near = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 7));
        Mob far = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 13));
        int[] hit = {-1, -1};
        int[] tick = {0};
        helper.onEachTick(() -> {
            tick[0]++;
            hit[0] = hit[0] < 0 && hurt(near) ? tick[0] : hit[0];
            hit[1] = hit[1] < 0 && hurt(far) ? tick[0] : hit[1];
        });
        helper.runAfterDelay(5, () -> cast(helper, player));
        helper.runAfterDelay(12, () -> helper.assertFalse(hurt(near), "must gather first"));
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(hit[0] > 0 && hit[1] > hit[0], "near at " + hit[0] + ", far at " + hit[1]);
            helper.assertTrue(near.getMaxHealth() - near.getHealth() >= 40 && far.getMaxHealth() - far.getHealth() >= 40,
                    "health " + near.getHealth() + " and " + far.getHealth());
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the caster");
            helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "cooldown");
            ShinobiGameTest.finish(helper, player, near, far);
        });
    }

    @GameTest(maxTicks = 60, padding = 24, skyAccess = true)
    public void enemiesFlyButPetsStay(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        Mob ravager = EntityTypes.RAVAGER.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(4, 2, 8)),
                net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(7, 2, 4));
        wolf.tame(player);
        double[] start = {0};
        helper.runAfterDelay(5, () -> {
            cast(helper, player);
            start[0] = ravager.getZ();
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(ravager.getZ() - start[0] > 5, "must be thrown away, moved " + (ravager.getZ() - start[0]));
            helper.assertValueEqual(wolf.getHealth(), wolf.getMaxHealth(), "health of the pet");
            ShinobiGameTest.finish(helper, player, ravager, wolf);
        });
    }

    @GameTest(maxTicks = 60, padding = 24, skyAccess = true)
    public void incomingArrowsAreThrownBack(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        Arrow arrow = new Arrow(EntityTypes.ARROW, helper.getLevel());
        arrow.setNoGravity(true);
        Vec3 at = helper.absoluteVec(new Vec3(4, 3, 14));
        arrow.setPos(at.x, at.y, at.z);
        arrow.setDeltaMovement(0, 0, -0.45);
        helper.runAfterDelay(2, () -> {
            helper.getLevel().addFreshEntity(arrow);
            cast(helper, player);
        });
        helper.runAfterDelay(26, () -> {
            helper.assertTrue(arrow.getDeltaMovement().z > 0.5, "must fly back, moving " + arrow.getDeltaMovement());
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
            arrow.discard();
            ShinobiGameTest.finish(helper, player);
        });
    }

    /** Malinis na hukay: bilog at mababaw, walang nagkalat na item, at hindi natitinag ang obsidian. */
    @GameTest(maxTicks = 60, padding = 24, skyAccess = true)
    public void leavesACleanCrater(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        helper.setBlock(new BlockPos(6, 2, 4), Blocks.OAK_PLANKS);
        helper.setBlock(new BlockPos(4, 6, 8), Blocks.STONE_BRICKS);
        helper.setBlock(new BlockPos(2, 2, 4), Blocks.OBSIDIAN);
        helper.runAfterDelay(5, () -> cast(helper, player));
        helper.runAfterDelay(35, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(6, 2, 4));
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 6, 8));
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 6));
            helper.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(2, 2, 4));
            int drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(20)).size();
            helper.assertValueEqual(drops, 0, "dropped items");
            ShinobiGameTest.finish(helper, player);
        });
    }

    /** Maliit ang entity, kaya 25 blocks lang ang default na abot ng pagguhit nito. */
    @GameTest(maxTicks = 20)
    public void effectsAreVisibleFromAfar(GameTestHelper helper) {
        helper.assertTrue(new DivineRepulsionEntity(ModEntityTypes.DIVINE_REPULSION, helper.getLevel()).shouldRenderAtSqrDistance(90 * 90), "wave");
        helper.assertTrue(new MagicSpellEntity(ModEntityTypes.MAGIC_SPELL, helper.getLevel()).shouldRenderAtSqrDistance(60 * 60), "spell");
        helper.succeed();
    }
}
