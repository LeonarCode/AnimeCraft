package com.leonard.animecraft.gametest;

import com.leonard.animecraft.gear.GearServer;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class GearHandsGameTest {
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 pos = helper.absoluteVec(new Vec3(3.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.DIAMOND, 5));
        player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.SHIELD));
        return player;
    }

    private static void wear(ServerPlayer player) {
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.VERTICAL_GEAR));
    }

    private static void leave(ServerPlayer player) {
        player.level().getServer().getPlayerList().remove(player);
    }

    private static void assertHands(GameTestHelper helper, ServerPlayer player, Item main, Item off) {
        helper.assertValueEqual(player.getMainHandItem().getItem(), main, "main hand");
        helper.assertValueEqual(player.getOffhandItem().getItem(), off, "offhand");
    }

    private static void assertInventoryIntact(GameTestHelper helper, ServerPlayer player) {
        Inventory inventory = player.getInventory();
        ItemStack selected = inventory.getItem(inventory.getSelectedSlot());
        helper.assertTrue(selected.is(Items.DIAMOND) && selected.getCount() == 5, "5 diamonds must stay, got " + selected);
        helper.assertTrue(inventory.getItem(Inventory.SLOT_OFFHAND).is(Items.SHIELD), "shield must stay in offhand slot");
    }

    private static void swapHands(ServerPlayer player) {
        player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
    }

    private static List<ItemEntity> itemsNear(ServerPlayer player) {
        return player.level().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6));
    }

    @GameTest
    public void wearingShowsBlades(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        assertHands(helper, player, ModItems.ODM_BLADE, ModItems.ODM_BLADE);
        assertInventoryIntact(helper, player);
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void removingRestoresHands(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        assertHands(helper, player, Items.DIAMOND, Items.SHIELD);
        assertInventoryIntact(helper, player);
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void dropAndSwapAreBlocked(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        // Kontrol: patunay na gumagana talaga ang swap kapag walang gear.
        swapHands(player);
        assertHands(helper, player, Items.SHIELD, Items.DIAMOND);
        swapHands(player);

        wear(player);
        player.drop(false);
        player.drop(true);
        swapHands(player);
        assertInventoryIntact(helper, player);
        helper.assertTrue(itemsNear(player).isEmpty(), "nothing may be dropped");
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void blocksCannotStoreBlade(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        BlockPos pos = new BlockPos(3, 2, 5);
        for (var block : List.of(Blocks.DECORATED_POT, Blocks.OAK_SHELF, Blocks.CHISELED_BOOKSHELF)) {
            helper.setBlock(pos, block);
            BlockPos absolute = helper.absolutePos(pos);
            for (Direction side : Direction.values()) {
                Vec3 face = Vec3.atCenterOf(absolute).relative(side, 0.5);
                player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                        new BlockHitResult(face, side, absolute, false));
            }
            Container container = (Container) player.level().getBlockEntity(absolute);
            helper.assertTrue(container.isEmpty(), block + " stored a blade");
        }
        assertInventoryIntact(helper, player);
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void entitiesCannotTakeBlade(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        ArmorStand stand = helper.spawn(EntityTypes.ARMOR_STAND, new BlockPos(3, 2, 5));
        stand.setShowArms(true);
        var click = new ServerboundInteractPacket(stand.getId(), InteractionHand.MAIN_HAND, new Vec3(0, 1.4, 0), false);
        // Kontrol: tumatanggap talaga ng item ang stand kapag walang gear.
        player.connection.handleInteract(click);
        helper.assertFalse(stand.getMainHandItem().isEmpty(), "control: stand should take the diamonds");
        stand.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);

        wear(player);
        player.connection.handleInteract(click);
        helper.assertTrue(stand.getMainHandItem().isEmpty(), "armor stand took a blade");
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void doorsStillOpen(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        BlockPos pos = new BlockPos(3, 2, 5);
        helper.setBlock(pos, Blocks.LEVER);
        BlockPos absolute = helper.absolutePos(pos);
        var before = player.level().getBlockState(absolute);
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        helper.assertTrue(player.level().getBlockState(absolute) != before, "lever must still toggle");
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void deathDropsNoBlade(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        AABB area = player.getBoundingBox().inflate(6);
        player.die(player.level().damageSources().generic());
        List<Item> drops = player.level().getEntitiesOfClass(ItemEntity.class, area).stream()
                .map(entity -> entity.getItem().getItem()).toList();
        helper.assertTrue(drops.containsAll(List.of(Items.DIAMOND, Items.SHIELD, ModItems.VERTICAL_GEAR)),
                "real items must drop, got " + drops);
        helper.assertFalse(drops.contains(ModItems.ODM_BLADE), "blade must not drop");
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void hiddenToolCannotMine(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.getInventory().setItem(player.getInventory().getSelectedSlot(), new ItemStack(Items.DIAMOND_PICKAXE));
        var obsidian = Blocks.OBSIDIAN.defaultBlockState();
        float withPickaxe = player.getDestroySpeed(obsidian);
        helper.assertTrue(player.hasCorrectToolForDrops(obsidian), "control: the pickaxe harvests obsidian");
        wear(player);
        helper.assertFalse(player.hasCorrectToolForDrops(obsidian), "hidden pickaxe must not harvest");
        helper.assertTrue(player.getDestroySpeed(obsidian) < withPickaxe, "hidden pickaxe must not speed up mining");
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void sheathingFreesHands(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        player.setOnGround(true);
        helper.assertTrue(GearServer.toggleBlades(player), "toggle must work on the ground");
        assertHands(helper, player, Items.DIAMOND, Items.SHIELD);
        assertInventoryIntact(helper, player);
        swapHands(player);
        assertHands(helper, player, Items.SHIELD, Items.DIAMOND);
        swapHands(player);
        GearServer.fire(player);
        helper.assertFalse(GearServer.state(player).attached(), "sheathed gear must not fire");

        helper.assertTrue(GearServer.toggleBlades(player), "toggle must draw again");
        assertHands(helper, player, ModItems.ODM_BLADE, ModItems.ODM_BLADE);
        assertInventoryIntact(helper, player);
        leave(player);
        helper.succeed();
    }

    @GameTest
    public void rewearingDrawsBladesAgain(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        wear(player);
        player.setOnGround(true);
        helper.assertTrue(GearServer.toggleBlades(player), "toggle must work on the ground");
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        GearServer.tickPlayer(player);
        helper.assertFalse(GearServer.toggleBlades(player), "nothing to toggle without the gear");
        wear(player);
        assertHands(helper, player, ModItems.ODM_BLADE, ModItems.ODM_BLADE);
        leave(player);
        helper.succeed();
    }
}
