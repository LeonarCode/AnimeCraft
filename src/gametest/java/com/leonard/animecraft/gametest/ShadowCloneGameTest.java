package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.leonard.animecraft.item.ModItems;
import com.leonard.animecraft.jutsu.JutsuServer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Shadow Clone: parang alagang wolf na sumusunod at lumalaban para sa may-ari. */
public class ShadowCloneGameTest {
    private static final int DURATION = 600;

    /** Mahabang sahig na may pader, para may paglalakaran. */
    private static ServerPlayer owner(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 5, 7)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7;
            helper.setBlock(pos, pos.getY() == 1 || pos.getY() == 5 || edge ? Blocks.STONE : Blocks.AIR);
        }
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SHADOW_CLONE_SEAL));
        move(helper, player, 1.5, 1.5);
        return player;
    }

    private static void move(GameTestHelper helper, LivingEntity entity, double x, double z) {
        Vec3 pos = helper.absoluteVec(new Vec3(x, 2, z));
        entity.setPos(pos.x, pos.y, pos.z);
    }

    private static void summon(ServerPlayer player) {
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    private static List<ShadowCloneEntity> clones(ServerPlayer player) {
        return player.level().getEntitiesOfClass(ShadowCloneEntity.class, player.getBoundingBox().inflate(40),
                clone -> player.getUUID().equals(clone.getOwnerUUID()));
    }

    private static void finish(GameTestHelper helper, ServerPlayer player, LivingEntity... mobs) {
        clones(player).forEach(ShadowCloneEntity::discard);
        ShinobiGameTest.finish(helper, player, mobs);
    }

    @GameTest(maxTicks = 20)
    public void noCooldownBetweenClones(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        for (int i = 0; i < 3; i++) {
            summon(player);
        }
        helper.assertValueEqual(clones(player).size(), 3, "clones");
        helper.assertFalse(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "must have no cooldown");
        finish(helper, player);
    }

    /** Proteksyon sa lag: ang pinakaluma ang nawawala. */
    @GameTest(maxTicks = 20)
    public void clonesAreCapped(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        ShadowCloneEntity oldest = clones(player).getFirst();
        helper.runAfterDelay(5, () -> {
            for (int i = 0; i < 20; i++) {
                summon(player);
            }
            helper.assertValueEqual(clones(player).size(), 20, "clones");
            helper.assertTrue(oldest.isRemoved(), "the oldest must give way");
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 700)
    public void cloneVanishesAfterItsDuration(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        helper.runAfterDelay(DURATION - 20, () -> helper.assertValueEqual(clones(player).size(), 1, "clones before the end"));
        helper.runAfterDelay(DURATION + 10, () -> {
            helper.assertValueEqual(clones(player).size(), 0, "clones after the end");
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 160)
    public void cloneFollowsItsOwner(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        ShadowCloneEntity clone = clones(player).getFirst();
        move(helper, clone, 1.5, 1.5);
        move(helper, player, 6.5, 6.5);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(clone.distanceTo(player) < 4, "must walk to the owner, distance " + clone.distanceTo(player));
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 100)
    public void cloneTeleportsToAFarOwner(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        ShadowCloneEntity clone = clones(player).getFirst();
        clone.setPos(clone.getX(), clone.getY() + 20, clone.getZ());
        clone.setNoGravity(true);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(clone.distanceTo(player) < 7, "must teleport to the owner, distance " + clone.distanceTo(player));
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 200)
    public void cloneAttacksWhatTheOwnerAttacks(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 2, 5));
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "health before the owner attacks");
            player.setLastHurtMob(cow);
        });
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "must help the owner");
            finish(helper, player, cow);
        });
    }

    @GameTest(maxTicks = 200)
    public void cloneDefendsItsOwner(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(5, 2, 5));
        helper.runAfterDelay(10, () -> player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 1));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "must defend the owner");
            finish(helper, player, husk);
        });
    }

    @GameTest(maxTicks = 100)
    public void clonesNeverFightEachOtherOrTheOwner(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        summon(player);
        List<ShadowCloneEntity> clones = clones(player);
        helper.runAfterDelay(5, () -> {
            clones.getFirst().hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
            player.setLastHurtMob(clones.getFirst());
        });
        helper.runAfterDelay(60, () -> {
            for (ShadowCloneEntity clone : clones) {
                helper.assertTrue(clone.getTarget() == null, "must not target " + clone.getTarget());
            }
            finish(helper, player);
        });
    }

    @GameTest(maxTicks = 100)
    public void cloneLeavesTheFightWhenTheOwnerIsFar(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        ShadowCloneEntity clone = clones(player).getFirst();
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 5));
        helper.runAfterDelay(5, () -> player.setLastHurtMob(golem));
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(clone.getTarget() == golem, "control: must be fighting");
            player.setPos(player.getX(), player.getY() + 30, player.getZ());
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(clone.getTarget() == null, "must give up the fight");
            finish(helper, player, golem);
        });
    }

    @GameTest(maxTicks = 40)
    public void deadCloneVanishesAtOnce(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        ShadowCloneEntity clone = clones(player).getFirst();
        helper.runAfterDelay(2, () -> {
            clone.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
            helper.assertTrue(clone.isRemoved(), "must turn into smoke");
            finish(helper, player);
        });
    }

    /**
     * Hawak ng may-ari ang jutsu sa kabilang kamay: gagamitin ito ng clone, may halong suntok, at
     * walang masasaktang kakampi o masisirang block.
     */
    private static void fightsWith(GameTestHelper helper, Item jutsu, float bigHit) {
        ServerPlayer player = owner(helper);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(jutsu));
        summon(player);
        summon(player);
        List<ShadowCloneEntity> clones = clones(player);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 5));
        float[] health = {golem.getHealth()};
        float[] biggest = {0};
        boolean[] seen = new boolean[2]; // jutsu, suntok
        helper.runAfterDelay(5, () -> player.setLastHurtMob(golem));
        helper.onEachTick(() -> {
            float hit = health[0] - golem.getHealth();
            biggest[0] = Math.max(biggest[0], hit);
            seen[1] |= hit == 4; // damage ng suntok ng clone
            golem.setHealth(golem.getMaxHealth());
            health[0] = golem.getHealth();
            for (ShadowCloneEntity clone : clones) {
                seen[0] |= JutsuServer.isCasting(clone);
            }
        });
        helper.runAfterDelay(340, () -> {
            helper.assertTrue(seen[0], "must use the owner's jutsu");
            helper.assertTrue(seen[1], "must still punch in between");
            helper.assertTrue(biggest[0] >= bigHit, "jutsu must hurt, biggest hit " + biggest[0]);
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the owner");
            for (ShadowCloneEntity clone : clones) {
                helper.assertValueEqual(clone.getHealth(), clone.getMaxHealth(), "health of a clone");
            }
            for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 5, 7)) {
                if (pos.getY() == 1 || pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7) {
                    helper.assertBlockPresent(Blocks.STONE, pos);
                }
            }
            finish(helper, player, golem);
        });
    }

    @GameTest(maxTicks = 360, padding = 8)
    public void cloneUsesTheOwnersRasengan(GameTestHelper helper) {
        fightsWith(helper, ModItems.RASENGAN, 14);
    }

    @GameTest(maxTicks = 360, padding = 8)
    public void cloneUsesTheOwnersChidori(GameTestHelper helper) {
        fightsWith(helper, ModItems.CHIDORI, 12);
    }

    @GameTest(maxTicks = 360, padding = 8)
    public void cloneUsesTheOwnersRasenshuriken(GameTestHelper helper) {
        fightsWith(helper, ModItems.WIND_BLADE_BOMB, 10);
    }

    @GameTest(maxTicks = 220)
    public void cloneOnlyPunchesWithoutAJutsu(GameTestHelper helper) {
        ServerPlayer player = owner(helper);
        summon(player);
        ShadowCloneEntity clone = clones(player).getFirst();
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 5));
        boolean[] cast = {false};
        helper.runAfterDelay(5, () -> player.setLastHurtMob(golem));
        helper.onEachTick(() -> cast[0] |= JutsuServer.isCasting(clone));
        helper.runAfterDelay(200, () -> {
            helper.assertFalse(cast[0], "must not cast anything");
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "must punch");
            finish(helper, player, golem);
        });
    }
}
