package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.MoonGodDreamEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class MoonGodDreamGameTest {
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);
    private static final int DREAM = 140;
    private static final int STUN = 60;

    private static ServerPlayer caster(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                helper.setBlock(x, 1, z, Blocks.GRASS_BLOCK);
            }
        }
        helper.setBlock(1, 2, 3, Blocks.SHORT_GRASS); // nasa daraanan ng fence
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 pos = helper.absoluteVec(new Vec3(7.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    private static int count(GameTestHelper helper, Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 6, 7)) {
            if (helper.getBlockState(pos).is(block)) {
                count++;
            }
        }
        return count;
    }

    private static void finish(GameTestHelper helper, ServerPlayer player, LivingEntity target) {
        target.discard();
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(maxTicks = 260)
    public void cagesBurnsAndStunsInTheSameWorld(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        LivingEntity target = helper.spawn(EntityTypes.HUSK, CENTER);
        Vec3 start = target.position();
        MoonGodDreamEffects.begin(player, target);
        helper.assertTrue(target.level() == helper.getLevel() && player.level() == helper.getLevel(),
                "both must stay in the same world");
        helper.assertTrue(target.position().distanceTo(start) < 1.0, "target must stay where it was cast on");
        helper.assertTrue(count(helper, Blocks.NETHER_BRICK_FENCE) >= 32, "target must be fenced in, fences: "
                + count(helper, Blocks.NETHER_BRICK_FENCE));
        helper.assertTrue(count(helper, Blocks.SOUL_FIRE) > 0, "shadow flame must burn inside the cage");

        helper.runAfterDelay(30, () -> {
            helper.assertTrue(target.getHealth() < target.getMaxHealth(), "target must take burn damage");
            target.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
            helper.assertTrue(target.isAlive(), "target must not die inside the dream");
            helper.assertTrue(target.position().distanceTo(start) < 1.0, "target must stay in the cage");
        });
        helper.runAfterDelay(DREAM + 10, () -> {
            helper.assertTrue(target.isAlive(), "target must survive the dream");
            helper.assertValueEqual(count(helper, Blocks.NETHER_BRICK_FENCE), 0, "fences after the dream");
            helper.assertValueEqual(count(helper, Blocks.SOUL_FIRE), 0, "fire after the dream");
            helper.assertValueEqual(count(helper, Blocks.SOUL_SAND), 0, "soul sand after the dream");
            helper.assertBlockPresent(Blocks.SHORT_GRASS, new BlockPos(1, 2, 3));
            helper.assertFalse(target.isOnFire(), "target must stop burning");
            helper.assertTrue(MoonGodDreamEffects.isBound(target), "target must be stunned after the dream");
            float before = player.getHealth();
            player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(target), 5.0F);
            helper.assertValueEqual(player.getHealth(), before, "a stunned target must not deal damage");
        });
        helper.runAfterDelay(DREAM + STUN + 10, () -> {
            helper.assertFalse(MoonGodDreamEffects.isBound(target), "stun must end");
            finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 220)
    public void stunnedTargetCanBeKilled(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        LivingEntity target = helper.spawn(EntityTypes.HUSK, CENTER);
        MoonGodDreamEffects.begin(player, target);
        helper.runAfterDelay(DREAM + 20, () -> {
            helper.assertTrue(MoonGodDreamEffects.isBound(target), "control: target must be stunned");
            target.damageCooldownTime = 0;
            target.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1000.0F);
            helper.assertFalse(target.isAlive(), "the dream protection must end with the dream");
            finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 40)
    public void cageIsRemovedWhenTargetDisappears(GameTestHelper helper) {
        ServerPlayer player = caster(helper);
        LivingEntity target = helper.spawn(EntityTypes.HUSK, CENTER);
        MoonGodDreamEffects.begin(player, target);
        helper.assertTrue(count(helper, Blocks.NETHER_BRICK_FENCE) > 0, "control: cage must exist");
        target.discard();
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(count(helper, Blocks.NETHER_BRICK_FENCE), 0, "fences left behind");
            helper.assertValueEqual(count(helper, Blocks.SOUL_FIRE), 0, "fire left behind");
            finish(helper, player, target);
        });
    }
}
