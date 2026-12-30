package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/** Dusk Lance: isang tagos na tama pagbitaw. */
public class DuskLanceGameTest {
    @GameTest(maxTicks = 100, padding = 8)
    public void lancePiercesEveryoneOnceOnRelease(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.DUSK_LANCE);
        LivingEntity near = JutsuGameTest.golem(helper, 3);
        LivingEntity far = JutsuGameTest.golem(helper, 5);
        helper.setBlock(new BlockPos(6, 3, 3), Blocks.STONE);
        int[] nearHits = JutsuGameTest.countHits(helper, near);
        int[] farHits = JutsuGameTest.countHits(helper, far);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(35, () -> {
            helper.assertValueEqual(JutsuGameTest.lost(near), 0.0F, "damage while still charging");
            player.stopUsingItem();
        });
        helper.runAfterDelay(80, () -> {
            helper.assertValueEqual(JutsuGameTest.lost(near), 45.0F, "damage to the first golem");
            helper.assertValueEqual(JutsuGameTest.lost(far), 45.0F, "damage to the golem behind it");
            helper.assertValueEqual(nearHits[0] + farHits[0], 2, "one hit each");
            helper.assertBlockNotPresent(Blocks.STONE, new BlockPos(6, 3, 3));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(7, 3, 3));
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the caster");
            helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "cooldown after firing");
            JutsuGameTest.finish(helper, player, near, far);
        });
    }

    @GameTest(maxTicks = 80, padding = 8)
    public void earlyLanceIsWeaker(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.DUSK_LANCE);
        LivingEntity target = JutsuGameTest.golem(helper, 4);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(16, player::stopUsingItem);
        helper.runAfterDelay(50, () -> {
            float lost = JutsuGameTest.lost(target);
            helper.assertTrue(lost > 15 && lost < 40, "half charged damage was " + lost);
            JutsuGameTest.finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 80, padding = 8)
    public void quickTapDoesNotFireTheLance(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.DUSK_LANCE);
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
    public void switchingItemsCancelsTheLance(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.DUSK_LANCE);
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

    @GameTest(maxTicks = 80, padding = 8)
    public void lanceSparesOwnPets(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.DUSK_LANCE);
        Wolf pet = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(3, 2, 3));
        pet.tame(player);
        LivingEntity target = JutsuGameTest.golem(helper, 5);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(35, player::stopUsingItem);
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(JutsuGameTest.lost(pet), 0.0F, "damage to the pet");
            helper.assertValueEqual(JutsuGameTest.lost(target), 45.0F, "damage behind the pet");
            JutsuGameTest.finish(helper, player, pet, target);
        });
    }

    @GameTest(maxTicks = 110, padding = 8)
    public void kunaiArrivesFiringTheLance(GameTestHelper helper) {
        ServerPlayer player = JutsuGameTest.caster(helper, ModItems.TWIN_FANG_KUNAI);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DUSK_LANCE));
        LivingEntity target = JutsuGameTest.golem(helper, 5);
        JutsuGameTest.cast(player);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(JutsuGameTest.lost(target) >= 45, "throw plus the lance, lost " + JutsuGameTest.lost(target));
            JutsuGameTest.finish(helper, player, target);
        });
    }
}
