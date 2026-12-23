package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.sword.SwordServer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Twin Fang Kunai: hiwa sa left-click, hagis at teleport sa right-click. */
public class KunaiGameTest {
    /** Nakatayo sa kanlurang gilid, nakaharap sa silangan (+x) kung saan may pader. */
    private static ServerPlayer thrower(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) {
            helper.setBlock(pos, Blocks.DIRT);
        }
        for (BlockPos pos : BlockPos.betweenClosed(7, 2, 0, 7, 7, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 pos = helper.absoluteVec(new Vec3(0.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        player.setYRot(-90);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.TWIN_FANG_KUNAI));
        player.doTick(); // dito inilalapat ang attack damage ng hawak
        return player;
    }

    private static LivingEntity golem(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(x, 2, z));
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

    @GameTest(maxTicks = 40)
    public void kunaiSlashIsWide(GameTestHelper helper) {
        ServerPlayer player = thrower(helper);
        LivingEntity left = golem(helper, 2, 1);
        LivingEntity right = golem(helper, 2, 5);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(SwordServer.slash(player), "slash must start");
            helper.assertValueEqual(lost(left), 5.0F, "damage on the left mob");
            helper.assertValueEqual(lost(right), 5.0F, "damage on the right mob");
            finish(helper, player, left, right);
        });
    }

    /** 6 sa hagis at 6 sa hiwa pagdating: hindi dapat harangin ng invulnerability ang pangalawa. */
    @GameTest(maxTicks = 40)
    public void kunaiWarpsAndStrikesTwice(GameTestHelper helper) {
        ServerPlayer player = thrower(helper);
        LivingEntity target = golem(helper, 5, 3);
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(player.distanceTo(target) < 2.5, "must warp to the target, distance " + player.distanceTo(target));
            helper.assertValueEqual(lost(target), 12.0F, "damage of the throw and the arrival strike");
            finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 40)
    public void kunaiWarpsToAWall(GameTestHelper helper) {
        ServerPlayer player = thrower(helper);
        double wall = helper.absoluteVec(new Vec3(7, 2, 3.5)).x;
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(Math.abs(player.getX() - wall) < 1.5, "must warp to the wall, x off by " + (player.getX() - wall));
            finish(helper, player);
        });
    }
}
