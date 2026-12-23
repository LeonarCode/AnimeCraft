package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Turtle Wave. Nasa SpiritBombClientTest ang Spirit Bomb: 40 blocks ang abot ng pinsala nito, aabot sa ibang test. */
public class KiGameTest {
    @GameTest(maxTicks = 130, padding = 8)
    public void turtleWaveFiresOnRelease(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.TURTLE_WAVE);
        LivingEntity target = JutsuGameTest.golem(helper, 4);
        helper.setBlock(new BlockPos(6, 3, 3), Blocks.STONE);
        int[] hits = JutsuGameTest.countHits(helper, target);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(45, () -> {
            helper.assertValueEqual(JutsuGameTest.lost(target), 0.0F, "damage while still charging");
            player.stopUsingItem();
        });
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(hits[0] >= 6, "a sustained beam hits repeatedly, hits " + hits[0]);
            helper.assertTrue(JutsuGameTest.lost(target) >= 45, "lost " + JutsuGameTest.lost(target));
            helper.assertBlockNotPresent(Blocks.STONE, new BlockPos(6, 3, 3));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(7, 3, 3));
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the caster");
            helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "cooldown after firing");
            JutsuGameTest.finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 80, padding = 8)
    public void quickTapDoesNotFireTheWave(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.TURTLE_WAVE);
        LivingEntity target = JutsuGameTest.golem(helper, 4);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(4, player::stopUsingItem);
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(JutsuGameTest.lost(target), 0.0F, "damage of a tap");
            helper.assertFalse(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "a tap must not cost the cooldown");
            JutsuGameTest.finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 100, padding = 8)
    public void switchingItemsCancelsTheWave(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.TURTLE_WAVE);
        LivingEntity target = JutsuGameTest.golem(helper, 4);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(30, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.stopUsingItem();
        });
        helper.runAfterDelay(70, () -> {
            helper.assertValueEqual(JutsuGameTest.lost(target), 0.0F, "damage after putting the item away");
            JutsuGameTest.finish(helper, player, target);
        });
    }

    /** Teleport saka bira sa malapitan: buo na ang bola pagdating. */
    @GameTest(maxTicks = 110, padding = 8)
    public void kunaiArrivesFiringTheWave(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.TWIN_FANG_KUNAI);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.TURTLE_WAVE));
        LivingEntity target = JutsuGameTest.golem(helper, 5);
        int[] hits = JutsuGameTest.countHits(helper, target);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(hits[0] >= 6, "throw plus the beam, hits " + hits[0]);
            JutsuGameTest.finish(helper, player, target);
        });
    }
}
