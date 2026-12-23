package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.SusanooArrowEntity;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.item.SusanooEffects;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class SusanooGameTest {
    /** Nakatayo sa kanlurang gilid, nakaharap sa silangan (+x), may Susanoo na. */
    private static ServerPlayer summoner(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(x, 1, z, Blocks.DIRT);
            }
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 pos = helper.absoluteVec(new Vec3(0.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        player.setYRot(-90);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUSANOO_WARD));
        useWard(player);
        return player;
    }

    private static void useWard(ServerPlayer player) {
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    private static SusanooEntity guardian(ServerPlayer player) {
        return player.level().getEntitiesOfClass(SusanooEntity.class, player.getBoundingBox().inflate(6)).getFirst();
    }

    private static List<SusanooArrowEntity> arrows(ServerPlayer player) {
        return player.level().getEntitiesOfClass(SusanooArrowEntity.class,
                AABB.ofSize(player.position(), 6, 120, 6));
    }

    private static int stones(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(4, 2, 1, 4, 4, 6)) {
            if (helper.getBlockState(pos).is(Blocks.STONE)) {
                count++;
            }
        }
        return count;
    }

    private static void finish(GameTestHelper helper, ServerPlayer player) {
        guardian(player).discard();
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(maxTicks = 40)
    public void slashCutsAWideWallButNotTheFloor(GameTestHelper helper) {
        ServerPlayer player = summoner(helper);
        for (BlockPos pos : BlockPos.betweenClosed(4, 2, 1, 4, 4, 6)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.setBlock(5, 2, 3, Blocks.BEDROCK);
        helper.assertTrue(SusanooEffects.slash(player), "slash must start");
        helper.assertFalse(SusanooEffects.slash(player), "slash must have a cooldown");
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(stones(helper) <= 3, "slash must cut the wall, stones left: " + stones(helper));
            helper.assertBlockPresent(Blocks.DIRT, new BlockPos(4, 1, 3));
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(5, 2, 3));
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 40)
    public void slashHurtsEveryMobInFrontOnly(GameTestHelper helper) {
        ServerPlayer player = summoner(helper);
        LivingEntity left = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 1));
        LivingEntity right = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 6));
        float full = left.getMaxHealth();
        float guard = guardian(player).getHealth();
        SusanooEffects.slash(player);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(left.getHealth() <= full - 10, "left mob must be slashed");
            helper.assertTrue(right.getHealth() <= full - 10, "right mob must be slashed");
            helper.assertValueEqual(guardian(player).getHealth(), guard, "own Susanoo health");
            left.discard();
            right.discard();
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 60)
    public void arrowFliesOnlyAfterTheBowIsDrawn(GameTestHelper helper) {
        ServerPlayer player = summoner(helper);
        player.setXRot(-90);
        int[] fired = {0};
        helper.runAfterDelay(2, () -> useWard(player));
        helper.runAfterDelay(12, () -> helper.assertValueEqual(fired[0], 0, "arrow must wait for the draw"));
        // Kinukuha agad: may kisame ang arena, kaya sasabog ang palaso sa loob ng ilang tick.
        helper.onEachTick(() -> arrows(player).forEach(arrow -> {
            fired[0]++;
            arrow.discard();
        }));
        helper.runAfterDelay(30, () -> {
            helper.assertValueEqual(fired[0], 1, "arrows after the draw");
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 20)
    public void noSlashWithoutSusanoo(GameTestHelper helper) {
        ServerPlayer player = summoner(helper);
        guardian(player).discard();
        helper.assertFalse(SusanooEffects.slash(player), "slash needs an active Susanoo");
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void staysUntilDismissed(GameTestHelper helper) {
        ServerPlayer player = summoner(helper);
        SusanooEntity guardian = guardian(player);
        for (int i = 0; i < 2500; i++) { // lampas sa dating 2 minutong limit
            guardian.tick();
        }
        helper.assertFalse(guardian.isRemoved(), "Susanoo must not expire on its own");
        helper.assertTrue(SusanooEffects.dismiss(player), "dismiss must work");
        helper.assertTrue(guardian.isRemoved(), "Susanoo must disappear");
        helper.assertFalse(SusanooEffects.dismiss(player), "nothing left to dismiss");
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }
}
