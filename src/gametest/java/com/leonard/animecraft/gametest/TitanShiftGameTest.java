package com.leonard.animecraft.gametest;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.SkyCorpsEntity;
import com.leonard.animecraft.entity.SusanooEntity;
import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.titan.TitanShift;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Ang player na nagiging titan, at ang Sky Corps na tumutugis sa kanya. */
public class TitanShiftGameTest {
    static ServerPlayer player(GameTestHelper helper, GameType mode) {
        // Mas malaki sa structure ang galaw ng titan: alisin ang barrier sa paligid at panatilihing naka-load ang lugar.
        for (int x = -6; x <= 14; x += 5) {
            for (int z = -6; z <= 14; z += 5) {
                BlockPos pos = helper.absolutePos(new BlockPos(x, 1, z));
                helper.getLevel().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(-6, 1, -6, 14, 18, 14)) {
            helper.setBlock(pos, pos.getY() == 1 ? Blocks.STONE : Blocks.AIR);
        }
        ServerPlayer player = ShinobiGameTest.player(helper, mode);
        Vec3 pos = helper.absoluteVec(new Vec3(4, 2, 4));
        player.setPos(pos.x, pos.y, pos.z);
        face(player, 0, 0);
        helper.onEachTick(player::doTick); // walang koneksiyon ang test player na magpapatakbo nito
        return player;
    }

    private static void face(ServerPlayer player, float yaw, float pitch) {
        player.setYRot(yaw);
        player.setYBodyRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(pitch);
    }

    private static SkyCorpsEntity soldier(GameTestHelper helper, int x, int z) {
        SkyCorpsEntity soldier = ModEntityTypes.SKY_CORPS.spawn(helper.getLevel(),
                helper.absolutePos(new BlockPos(x, 2, z)), EntitySpawnReason.SPAWN_ITEM_USE);
        soldier.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(12);
        return soldier;
    }

    /** Tama mula sa mob na nakatayo sa ibinigay na layo sa player; ibinabalik ang nabawas sa titan. */
    private static float hitFrom(GameTestHelper helper, ServerPlayer player, Mob attacker, Vec3 offset, float amount) {
        attacker.setPos(player.position().add(offset));
        float before = TitanShift.health(player);
        player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(attacker), amount);
        return before - TitanShift.health(player);
    }

    @GameTest(maxTicks = 80, padding = 16, skyAccess = true)
    public void ringTurnsThePlayerIntoATitan(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SHIFTER_RING));
        helper.runAfterDelay(5, () -> {
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertFalse(TitanShift.isShifted(player), "must bite first");
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(TitanShift.isShifted(player), "must be a titan");
            helper.assertTrue(player.getBbHeight() > 8.5 && player.getBbHeight() < 9.5, "height " + player.getBbHeight());
            helper.assertValueEqual(TitanShift.health(player), TitanShift.MAX_HEALTH, "titan health");
            helper.assertTrue(TitanShift.revert(player), "must go back");
        });
        helper.runAfterDelay(55, () -> {
            helper.assertFalse(TitanShift.isShifted(player), "must be human");
            helper.assertTrue(player.getBbHeight() < 2, "human height " + player.getBbHeight());
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
            ShinobiGameTest.finish(helper, player);
        });
    }

    @GameTest(maxTicks = 40, padding = 16)
    public void noTitanUnderALowRoof(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        for (BlockPos pos : BlockPos.betweenClosed(-3, 6, -3, 11, 6, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.runAfterDelay(5, () -> {
            helper.assertFalse(TitanShift.transform(player), "must not fit");
            for (BlockPos pos : BlockPos.betweenClosed(-3, 6, -3, 11, 6, 11)) {
                helper.setBlock(pos, Blocks.OAK_LEAVES);
            }
            helper.assertTrue(TitanShift.transform(player), "leaves must not stop a titan");
            TitanShift.revert(player);
            ShinobiGameTest.finish(helper, player);
        });
    }

    @GameTest(maxTicks = 90, padding = 16, skyAccess = true)
    public void napeIsTheWeakPoint(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(1, 2, 1));
        float[] front = {0};
        helper.runAfterDelay(5, () -> TitanShift.transform(player));
        helper.runAfterDelay(40, () -> {
            front[0] = hitFrom(helper, player, husk, new Vec3(0, 0, 3), 10);
            helper.assertTrue(front[0] > 0, "the titan must take the hit");
            helper.assertValueEqual(hitFrom(helper, player, husk, new Vec3(0, 0, 3), 10), 0F, "repeated hit in the same moment");
        });
        helper.runAfterDelay(60, () -> {
            float nape = hitFrom(helper, player, husk, new Vec3(0, 7, -3), 10);
            helper.assertTrue(Math.abs(nape - front[0] * 5) < 0.01, "nape " + nape + ", front " + front[0]);
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the human inside");
            ShinobiGameTest.finish(helper, player, husk);
        });
    }

    @GameTest(maxTicks = 90, padding = 16, skyAccess = true)
    public void beatenTitanLetsThePlayerOut(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(1, 2, 1));
        helper.runAfterDelay(5, () -> TitanShift.transform(player));
        helper.runAfterDelay(40, () -> hitFrom(helper, player, husk, new Vec3(0, 0, 3), 900));
        helper.runAfterDelay(45, () -> {
            helper.assertFalse(TitanShift.isShifted(player), "must be out of the titan");
            helper.assertTrue(player.isAlive() && player.getHealth() == player.getMaxHealth(), "must live, health " + player.getHealth());
            helper.assertTrue(player.getBbHeight() < 2, "human height " + player.getBbHeight());
            helper.assertTrue(player.getCooldowns().isOnCooldown(new ItemStack(ModItems.SHIFTER_RING)), "ring must rest");
            ShinobiGameTest.finish(helper, player, husk);
        });
    }

    @GameTest(maxTicks = 40, padding = 16, skyAccess = true)
    public void killCommandStillKillsATitan(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(TitanShift.transform(player), "control: titan");
            player.kill(helper.getLevel());
            helper.assertFalse(player.isAlive(), "must die");
        });
        helper.runAfterDelay(8, () -> {
            helper.assertFalse(TitanShift.isShifted(player), "a dead player is no titan");
            ShinobiGameTest.finish(helper, player);
        });
    }

    @GameTest(maxTicks = 100, padding = 16, skyAccess = true)
    public void punchHitsFarAndBreaksWalls(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(4, 2, 9));
        Mob behind = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(4, 2, 0));
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 11, 7, 6, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.runAfterDelay(5, () -> TitanShift.transform(player));
        helper.runAfterDelay(45, () -> {
            Vec3 aim = golem.getBoundingBox().getCenter().subtract(player.getEyePosition());
            face(player, 0, (float) Math.toDegrees(Math.atan2(-aim.y, aim.z)));
            helper.assertTrue(TitanShift.attack(player, false), "must punch");
            helper.assertFalse(TitanShift.attack(player, false), "one punch at a time");
            helper.assertValueEqual(golem.getHealth(), golem.getMaxHealth(), "nothing before the fist lands");
        });
        helper.runAfterDelay(65, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 15, "golem health " + golem.getHealth());
            helper.assertValueEqual(behind.getHealth(), behind.getMaxHealth(), "cow behind the titan");
            Vec3 wall = helper.absoluteVec(new Vec3(4.5, 4.5, 11.5)).subtract(player.getEyePosition());
            face(player, 0, (float) Math.toDegrees(Math.atan2(-wall.y, wall.z)));
            helper.assertTrue(TitanShift.attack(player, false), "must punch the wall");
        });
        helper.runAfterDelay(80, () -> {
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 4, 11));
            helper.assertBlockPresent(Blocks.STONE, new BlockPos(1, 2, 11));
            ShinobiGameTest.finish(helper, player, golem, behind);
        });
    }

    @GameTest(maxTicks = 100, padding = 16, skyAccess = true)
    public void smashHurtsEveryoneAround(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        Mob[] golems = new Mob[2]; // pagkatapos na ng pagbabago, para hindi maitulak ng pagsabog
        helper.runAfterDelay(5, () -> TitanShift.transform(player));
        helper.runAfterDelay(45, () -> {
            golems[0] = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 9));
            golems[1] = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(7, 2, 9));
            face(player, 0, 56);
            helper.assertTrue(TitanShift.attack(player, true), "must smash");
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(golems[0].getHealth() <= 70 && golems[1].getHealth() <= 70, "health " + golems[0].getHealth() + ", " + golems[1].getHealth());
            helper.assertFalse(TitanShift.attack(player, true), "the big smash must rest");
            ShinobiGameTest.finish(helper, player, golems);
        });
    }

    /** Ang catch: ligtas ang tao, hinahabol ang titan, at titigil sila kapag tao na ulit. */
    @GameTest(maxTicks = 420, padding = 24, skyAccess = true)
    public void skyCorpsHuntTheShiftedPlayer(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        for (BlockPos pos : BlockPos.betweenClosed(-6, 2, -6, 14, 9, 14)) { // harang sa gilid: nahuhulog ang sundalo sa platform
            if (pos.getX() == -6 || pos.getX() == 14 || pos.getZ() == -6 || pos.getZ() == 14) {
                helper.setBlock(pos, Blocks.BARRIER);
            }
        }
        SkyCorpsEntity soldier = soldier(helper, 4, 10);
        boolean[] shifted = {false};
        boolean[] cable = {false};
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(soldier.getTarget() == null, "must leave a human alone");
            shifted[0] = TitanShift.transform(player);
            helper.assertTrue(shifted[0], "control: titan");
        });
        helper.onEachTick(() -> cable[0] |= soldier.isGrappling() && soldier.cableTarget() == player);
        int[] free = {-1};
        helper.succeedWhen(() -> {
            helper.assertTrue(shifted[0], "waiting for the titan");
            if (free[0] < 0) {
                helper.assertTrue(cable[0], "must hook the titan");
                helper.assertTrue(TitanShift.health(player) <= 180, "nape must be cut, titan health " + TitanShift.health(player));
                TitanShift.revert(player);
                free[0] = 0;
            }
            helper.assertTrue(++free[0] > 20, "waiting after the change");
            helper.assertTrue(soldier.getTarget() == null, "must stop hunting the human");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health");
            soldier.discard();
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(maxTicks = 90, padding = 24, skyAccess = true)
    public void skyCorpsIgnoreCreativeTitans(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.CREATIVE);
        SkyCorpsEntity soldier = soldier(helper, 4, 10);
        helper.runAfterDelay(5, () -> helper.assertTrue(TitanShift.transform(player), "control: titan"));
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(soldier.getTarget() == null, "creative players cannot be hunted");
            ShinobiGameTest.finish(helper, player, soldier);
        });
    }

    @GameTest(maxTicks = 60, padding = 24, skyAccess = true)
    public void squadComesForTheTitan(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        AABB near = player.getBoundingBox().inflate(14);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(TitanShift.transform(player), "control: titan");
            helper.assertValueEqual(TitanShift.callSquad(player, 5, 6), 3, "soldiers");
        });
        helper.succeedWhen(() -> {
            List<SkyCorpsEntity> squad = helper.getLevel().getEntitiesOfClass(SkyCorpsEntity.class, near);
            helper.assertValueEqual(squad.size(), 3, "squad size");
            for (SkyCorpsEntity soldier : squad) {
                helper.assertTrue(soldier.getTarget() == player, "must come for the titan");
                helper.assertTrue(soldier.getMainHandItem().is(ModItems.ODM_BLADE), "must be armed");
            }
            squad.forEach(LivingEntity::discard);
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    /** Ang tinawag na squad ay hindi naiipon sa mundo; ang ligaw na sundalo ay nananatili. */
    @GameTest(maxTicks = 500, padding = 24, skyAccess = true)
    public void squadLeavesWhenTheHuntIsOver(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        SkyCorpsEntity wild = soldier(helper, 1, 1);
        SkyCorpsEntity recruit = soldier(helper, 7, 1);
        recruit.enlist();
        helper.runAfterDelay(SkyCorpsEntity.LEAVE_TICKS - 40, () -> helper.assertTrue(recruit.isAlive(), "must wait a while"));
        helper.runAfterDelay(SkyCorpsEntity.LEAVE_TICKS + 40, () -> {
            helper.assertTrue(recruit.isRemoved(), "recruit must leave");
            helper.assertTrue(wild.isAlive(), "wild soldier must stay");
            ShinobiGameTest.finish(helper, player, wild);
        });
    }

    @GameTest(maxTicks = 20)
    public void ringIsCraftedFromATitanCore(GameTestHelper helper) {
        var recipe = helper.getLevel().getServer().getRecipeManager()
                .byKey(ResourceKey.create(Registries.RECIPE, Animecraft.id("shifter_ring")));
        helper.assertTrue(recipe.isPresent(), "recipe must load");
        helper.succeed();
    }

    @GameTest(maxTicks = 40, padding = 16, skyAccess = true)
    public void titanHandsCannotUseItems(GameTestHelper helper) {
        ServerPlayer player = player(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SUSANOO_WARD));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(TitanShift.transform(player), "control: titan");
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            helper.assertTrue(SusanooEntity.of(player) == null, "no Susanoo on a titan");
            TitanShift.revert(player);
            player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
            SusanooEntity susanoo = SusanooEntity.of(player);
            helper.assertTrue(susanoo != null, "control: humans can");
            helper.assertFalse(TitanShift.transform(player), "no titan inside a Susanoo");
            ShinobiGameTest.finish(helper, player, susanoo);
        });
    }
}
