package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public class GearServerGameTest {
    /** Nasa ere, suot ang gear, at nakatingala. */
    private static ServerPlayer flyer(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        moveTo(helper, player, 1.5, 3, 3.5);
        player.setXRot(-90);
        player.setOnGround(false);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.VERTICAL_GEAR));
        return player;
    }

    private static void moveTo(GameTestHelper helper, ServerPlayer player, double x, double y, double z) {
        Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
        player.setPos(pos.x, pos.y, pos.z);
    }

    private static BlockPos ceiling(GameTestHelper helper, int y) {
        BlockPos pos = new BlockPos(1, y, 3);
        // May barrier na kisame ang test arena; alisin ang nasa daanan ng cable.
        for (int clear = 6; clear < 50; clear++) {
            helper.setBlock(new BlockPos(1, clear, 3), Blocks.AIR);
        }
        helper.setBlock(pos, Blocks.STONE);
        return pos;
    }

    private static int cables(ServerPlayer player) {
        return GearServer.state(player).cables().size();
    }

    private static void finish(GameTestHelper helper, ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    /** Isang daan mula sa isang gilid papunta sa kabila, sa bilis na 2 blocks bawat tick. */
    private static void pass(GameTestHelper helper, ServerPlayer player, boolean forward) {
        for (int i = 0; i <= 3; i++) {
            moveTo(helper, player, forward ? 0.5 + i * 2 : 6.5 - i * 2, 3, 3.5);
            GearServer.tickPlayer(player);
        }
    }

    @GameTest
    public void fireAttachesWithinRange(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        BlockPos far = ceiling(helper, 46); // 41.4 blocks mula sa mata
        helper.assertFalse(GearServer.fire(player), "41 blocks is out of range");
        helper.setBlock(far, Blocks.AIR);
        ceiling(helper, 43); // 38.4 blocks
        helper.assertTrue(GearServer.fire(player), "38 blocks is in range");
        helper.assertValueEqual(cables(player), 1, "cables");
        finish(helper, player);
    }

    @GameTest
    public void usingBladeFiresCable(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        helper.assertValueEqual(cables(player), 1, "cables");
        finish(helper, player);
    }

    @GameTest
    public void cannotFireWithoutGear(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.assertFalse(GearServer.fire(player), "no gear, no cable");
        finish(helper, player);
    }

    @GameTest
    public void cableBreaksWithBlock(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        BlockPos block = ceiling(helper, 12);
        GearServer.fire(player);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(cables(player), 1, "cables while block exists");
        helper.setBlock(block, Blocks.AIR);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(cables(player), 0, "cables after block is gone");
        finish(helper, player);
    }

    @GameTest
    public void removingGearClearsCables(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(cables(player), 0, "cables");
        finish(helper, player);
    }

    @GameTest
    public void deathClearsCables(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        player.setHealth(0);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(cables(player), 0, "cables");
        finish(helper, player);
    }

    @GameTest
    public void dimensionChangeClearsCables(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        GearServer.tickPlayer(player);
        player.setServerLevel(player.level().getServer().getLevel(net.minecraft.world.level.Level.NETHER));
        GearServer.tickPlayer(player);
        helper.assertValueEqual(cables(player), 0, "cables");
        player.setServerLevel(helper.getLevel());
        finish(helper, player);
    }

    @GameTest
    public void passDamagesOnce(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 3));
        float full = golem.getHealth();
        pass(helper, player, true);
        float afterFirst = golem.getHealth();
        helper.assertTrue(full - afterFirst > 6 && full - afterFirst <= 20, "one hit of 6-20, took " + (full - afterFirst));
        golem.damageCooldownTime = 0;
        pass(helper, player, false);
        float second = afterFirst - golem.getHealth();
        helper.assertTrue(second > 6 && second <= 20, "second pass hits once, took " + second);
        golem.discard();
        finish(helper, player);
    }

    @GameTest
    public void stayingInsideDoesNotHitAgain(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 3));
        float full = golem.getHealth();
        GearServer.tickPlayer(player);
        for (int i = 0; i < 6; i++) {
            moveTo(helper, player, i % 2 == 0 ? 3.0 : 4.0, 3, 3.5);
            golem.damageCooldownTime = 0;
            GearServer.tickPlayer(player);
        }
        helper.assertTrue(full - golem.getHealth() <= 20, "must be a single hit, took " + (full - golem.getHealth()));
        helper.assertTrue(golem.getHealth() < full, "must hit once");
        golem.discard();
        finish(helper, player);
    }

    @GameTest
    public void teleportDealsNoDamage(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 3));
        float full = golem.getHealth();
        moveTo(helper, player, -15, 3, 3.5);
        GearServer.tickPlayer(player);
        moveTo(helper, player, 6.5, 3, 3.5);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(golem.getHealth(), full, "golem health");
        golem.discard();
        finish(helper, player);
    }

    @GameTest
    public void ownCloneAndSusanooAreSafe(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        ShadowCloneEntity clone = helper.spawnWithNoFreeWill(ModEntityTypes.SHADOW_CLONE, new BlockPos(3, 2, 3));
        clone.setOwner(player);
        SusanooEntity susanoo = helper.spawnWithNoFreeWill(ModEntityTypes.SUSANOO, new BlockPos(4, 2, 3));
        susanoo.setOwner(player);
        pass(helper, player, true);
        helper.assertValueEqual(clone.getHealth(), clone.getMaxHealth(), "clone health");
        helper.assertValueEqual(susanoo.getHealth(), susanoo.getMaxHealth(), "susanoo health");
        clone.discard();
        susanoo.discard();
        finish(helper, player);
    }

    @GameTest
    public void fallDamageIsPreventedThenReturns(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        player.fallDistance = 50;
        GearServer.tickPlayer(player);
        helper.assertValueEqual(player.fallDistance, 0.0, "fall distance while attached");
        GearServer.release(player, true);
        for (int i = 0; i < 40; i++) {
            player.fallDistance = 50;
            GearServer.tickPlayer(player);
        }
        helper.assertValueEqual(player.fallDistance, 0.0, "fall distance 40 ticks after release");
        player.fallDistance = 50;
        GearServer.tickPlayer(player);
        helper.assertValueEqual(player.fallDistance, 50.0, "fall distance after protection ends");
        finish(helper, player);
    }

    private static int floatingTicks(ServerPlayer player) {
        try {
            var field = net.minecraft.server.network.ServerGamePacketListenerImpl.class.getDeclaredField("aboveGroundTickCount");
            field.setAccessible(true);
            return field.getInt(player.connection);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void setFloatingTicks(ServerPlayer player, int ticks) {
        ((com.leonard.animecraft.mixin.FloatingCountAccessor) player.connection).animecraft$setAboveGroundTickCount(ticks);
    }

    @GameTest
    public void boostingAfterReleaseIsNotKicked(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        GearServer.tickPlayer(player);
        GearServer.release(player, true);
        for (int i = 0; i < 60; i++) {
            GearServer.tickPlayer(player);
        }
        setFloatingTicks(player, 70);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(floatingTicks(player), 0, "floating ticks while still in gear flight");

        player.setOnGround(true);
        GearServer.tickPlayer(player);
        player.setOnGround(false);
        setFloatingTicks(player, 70);
        GearServer.tickPlayer(player);
        helper.assertValueEqual(floatingTicks(player), 70, "protection must end after landing");
        finish(helper, player);
    }

    @GameTest
    public void ownHorseIsSafe(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        var horse = helper.spawnWithNoFreeWill(EntityTypes.HORSE, new BlockPos(3, 2, 3));
        horse.setOwner(player);
        float full = horse.getHealth();
        pass(helper, player, true);
        helper.assertValueEqual(horse.getHealth(), full, "horse health");
        horse.discard();
        finish(helper, player);
    }

    @GameTest
    public void ridingEndsGearFlight(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        GearServer.tickPlayer(player);
        var mount = helper.spawnWithNoFreeWill(EntityTypes.HORSE, new BlockPos(3, 2, 3));
        helper.assertTrue(player.startRiding(mount, true, true), "control: player must be riding");
        GearServer.tickPlayer(player);
        helper.assertValueEqual(cables(player), 0, "cables while riding");
        helper.assertFalse(GearServer.fire(player), "must not fire while riding");
        player.stopRiding();
        mount.discard();
        finish(helper, player);
    }

    @GameTest
    public void cannotSheatheMidFlight(GameTestHelper helper) {
        ServerPlayer player = flyer(helper);
        ceiling(helper, 12);
        GearServer.fire(player);
        GearServer.tickPlayer(player);
        helper.assertFalse(GearServer.toggleBlades(player), "must not sheathe while flying");
        helper.assertValueEqual(cables(player), 1, "cables after a refused toggle");

        player.setOnGround(true);
        helper.assertTrue(GearServer.toggleBlades(player), "must sheathe after landing");
        helper.assertValueEqual(cables(player), 0, "cables after sheathing");
        finish(helper, player);
    }
}
