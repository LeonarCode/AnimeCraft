package com.leonard.animecraft.gametest;

import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Rasengan, Chidori at Rasenshuriken. Hindi gumagalaw ang mock player, kaya malapit ang mga target. */
public class JutsuGameTest {
    /** Kahong bedrock para hindi umabot ang mga pagsabog sa katabing test. */
    static ServerPlayer caster(GameTestHelper helper, Item item) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 7, 7)) {
            boolean shell = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7
                    || pos.getY() == 1 || pos.getY() == 7;
            helper.setBlock(pos, shell ? Blocks.BEDROCK : Blocks.AIR);
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        player.setYRot(-90);
        player.setXRot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    static LivingEntity golem(GameTestHelper helper, int x) {
        return helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(x, 2, 3));
    }

    static void cast(ServerPlayer player) {
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    static float lost(LivingEntity mob) {
        return mob.getMaxHealth() - mob.getHealth();
    }

    /** Ilang beses nabawasan ang buhay ng mob. */
    static int[] countHits(GameTestHelper helper, LivingEntity mob) {
        int[] hits = {0};
        float[] health = {mob.getHealth()};
        helper.onEachTick(() -> {
            if (mob.getHealth() < health[0]) {
                hits[0]++;
            }
            health[0] = mob.getHealth();
        });
        return hits;
    }

    static void finish(GameTestHelper helper, ServerPlayer player, LivingEntity... mobs) {
        for (LivingEntity mob : mobs) {
            mob.discard();
        }
        player.level().getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    @GameTest(maxTicks = 80, padding = 8)
    public void rasenganFormsGrindsThenBlasts(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.RASENGAN);
        LivingEntity target = golem(helper, 3);
        int[] hits = countHits(helper, target);
        cast(player);
        helper.runAfterDelay(10, () -> helper.assertValueEqual(lost(target), 0.0F, "damage while the sphere is forming"));
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(hits[0] >= 4, "must grind before the blast, hits " + hits[0]);
            helper.assertTrue(lost(target) >= 20, "lost " + lost(target));
            finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 80, padding = 8)
    public void switchingItemsCancelsTheRasengan(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.RASENGAN);
        LivingEntity target = golem(helper, 3);
        cast(player);
        helper.runAfterDelay(5, () -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        helper.runAfterDelay(45, () -> {
            helper.assertValueEqual(lost(target), 0.0F, "damage after letting go of the sphere");
            finish(helper, player, target);
        });
    }

    /** Gaya ng kay Minato: nabuo na ang Rasengan pagdating, kaya hindi na maghihintay ng pag-iipon. */
    @GameTest(maxTicks = 60, padding = 8)
    public void kunaiArrivesWithARasengan(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.TWIN_FANG_KUNAI);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.RASENGAN));
        LivingEntity target = golem(helper, 5);
        cast(player);
        helper.runAfterDelay(26, () -> {
            helper.assertTrue(lost(target) >= 26, "throw plus Rasengan, lost " + lost(target));
            finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 80, padding = 8)
    public void chidoriChargesThenPierces(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.CHIDORI);
        LivingEntity target = golem(helper, 3);
        cast(player);
        helper.runAfterDelay(10, () -> helper.assertValueEqual(lost(target), 0.0F, "damage while charging"));
        helper.runAfterDelay(45, () -> {
            helper.assertValueEqual(lost(target), 20.0F, "damage of the thrust and the lightning after it");
            helper.assertBlockPresent(Blocks.BEDROCK, new BlockPos(7, 3, 3));
            finish(helper, player, target);
        });
    }

    @GameTest(maxTicks = 140, padding = 16)
    public void rasenshurikenShredsInsideTheSphere(GameTestHelper helper) {
        ServerPlayer player = caster(helper, ModItems.WIND_BLADE_BOMB);
        LivingEntity target = golem(helper, 5);
        int[] hits = countHits(helper, target);
        cast(player);
        helper.runAfterDelay(18, () -> helper.assertValueEqual(lost(target), 0.0F, "damage while the blades are forming"));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(hits[0] >= 8, "must hit many times inside the sphere, hits " + hits[0]);
            helper.assertTrue(lost(target) >= 30, "lost " + lost(target));
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the caster");
            finish(helper, player, target);
        });
    }
}
