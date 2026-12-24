package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.GravityTombEntity;
import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.ShadowflameEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Kamui, Shadowflame Brand at Gravity Tomb. Nasa (4, 2, 4) ang player at nakaharap sa +z. */
public class EyeGameTest {
    private static ServerPlayer caster(GameTestHelper helper, Item item) {
        ServerPlayer player = TitanShiftGameTest.player(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    private static void cast(GameTestHelper helper, ServerPlayer player, Vec3 at) {
        Vec3 look = at.subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        player.setXRot((float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static Vec3 center(Entity entity) {
        return entity.getBoundingBox().getCenter();
    }

    private static boolean resting(ServerPlayer player) {
        return player.getCooldowns().isOnCooldown(player.getMainHandItem());
    }

    @GameTest(maxTicks = 80, padding = 16, skyAccess = true)
    public void kamuiSwallowsOnlyItsTarget(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.KAMUI_SHARD);
        Mob husk = ShinobiGameTest.still(helper, EntityTypes.HUSK);
        husk.setNoAi(false);
        Vec3 spot = helper.absoluteVec(new Vec3(4, 2, 13));
        husk.setPos(spot);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(8, 2, 10));
        helper.runAfterDelay(5, () -> cast(helper, player, center(husk)));
        helper.runAfterDelay(28, () -> {
            helper.assertTrue(husk.isAlive() && husk.position().distanceTo(spot) < 0.5, "must still be held");
            helper.assertTrue(husk.getTarget() == null, "must be helpless");
            helper.assertFalse(husk.isNoAi(), "nothing may be left on the mob if the world closes now");
        });
        helper.runAfterDelay(55, () -> {
            helper.assertTrue(husk.isRemoved(), "must be gone");
            helper.assertValueEqual(golem.getHealth(), golem.getMaxHealth(), "health of the bystander");
            helper.assertTrue(resting(player), "cooldown");
            ShinobiGameTest.finish(helper, player, golem);
        });
    }

    @GameTest(maxTicks = 80, padding = 16, skyAccess = true)
    public void eyeTechniquesSparePets(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.KAMUI_SHARD);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(4, 2, 8));
        wolf.tame(player);
        helper.runAfterDelay(5, () -> {
            cast(helper, player, center(wolf));
            helper.assertFalse(resting(player), "no target, no cooldown");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.GRAVITY_TOMB));
            cast(helper, player, center(wolf));
            helper.assertFalse(resting(player), "no tomb for a pet");
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(wolf.isAlive() && wolf.getHealth() == wolf.getMaxHealth(), "wolf must be safe");
            ShinobiGameTest.finish(helper, player, wolf);
        });
    }

    @GameTest(maxTicks = 300, padding = 16, skyAccess = true)
    public void shadowflameWrapsTheTarget(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.SHADOWFLAME_BRAND);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 13));
        helper.runAfterDelay(5, () -> cast(helper, player, center(golem)));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(ShadowflameEffects.isBurning(golem), "must be wrapped in flames");
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "must burn");
        });
        helper.runAfterDelay(225, () -> {
            helper.assertFalse(ShadowflameEffects.isBurning(golem), "flames must end");
            ShinobiGameTest.finish(helper, player, golem);
        });
    }

    /** Lupa ang tinitigan: doon sumisiklab, at bumabalik sa dati ang lupa. */
    @GameTest(maxTicks = 300, padding = 16, skyAccess = true)
    public void shadowflameIgnitesTheGround(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.SHADOWFLAME_BRAND);
        helper.runAfterDelay(5, () -> cast(helper, player, helper.absoluteVec(new Vec3(4.5, 2, 9.5))));
        helper.runAfterDelay(20, () -> helper.assertBlockPresent(Blocks.SOUL_FIRE, new BlockPos(4, 2, 9)));
        helper.runAfterDelay(240, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 2, 9));
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 9));
            ShinobiGameTest.finish(helper, player);
        });
    }

    @GameTest(maxTicks = 160, padding = 28, skyAccess = true)
    public void tombIsBuiltFromTheTornGround(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.GRAVITY_TOMB);
        for (BlockPos pos : BlockPos.betweenClosed(-6, 1, -6, 14, 1, 14)) {
            helper.setBlock(pos, Blocks.DEEPSLATE);
        }
        BlockPos chest = new BlockPos(6, 2, 12);
        helper.setBlock(chest, Blocks.CHEST);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 11));
        double floor = golem.getY();
        BlockPos core = new BlockPos(4, 1 + GravityTombEntity.HEIGHT, 11);
        helper.runAfterDelay(5, () -> cast(helper, player, center(golem)));
        helper.runAfterDelay(18, () -> helper.assertBlockPresent(Blocks.DEEPSLATE, new BlockPos(4, 1, 11)));
        helper.runAfterDelay(65, () -> helper.assertTrue(golem.getY() > floor + 15, "must be lifted, height " + (golem.getY() - floor)));
        helper.runAfterDelay(115, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 11));
            helper.assertBlockPresent(Blocks.CHEST, chest);
            for (BlockPos pos : new BlockPos[]{core, core.above(9), core.east(9), core.south(9)}) {
                helper.assertBlockPresent(Blocks.DEEPSLATE, pos);
            }
            helper.assertTrue(golem.getMaxHealth() - golem.getHealth() >= 30, "must be crushed, health " + golem.getHealth());
            helper.assertTrue(center(golem).distanceTo(helper.absoluteVec(Vec3.atCenterOf(core))) < 3, "must be sealed inside");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the caster");
            for (BlockPos pos : BlockPos.betweenClosed(core.offset(-10, -10, -10), core.offset(10, 10, 10))) {
                helper.setBlock(pos, Blocks.AIR);
            }
            ShinobiGameTest.finish(helper, player, golem);
        });
    }
}
