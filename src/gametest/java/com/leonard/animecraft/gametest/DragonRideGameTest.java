package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.GuildMageEntity;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Pagsakay sa dragon: ng may-ari, at ng Guild Mage na kusang nagpapaamo. */
public class DragonRideGameTest {
    private static ServerPlayer owner(GameTestHelper helper, ElementalDragonEntity dragon) {
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        DragonGameTest.feedUntilTame(dragon, player);
        dragon.setHealth(dragon.getMaxHealth());
        return player;
    }

    private static ServerPlayer rider(GameTestHelper helper, ElementalDragonEntity dragon) {
        ServerPlayer player = owner(helper, dragon);
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getVehicle() == dragon, "must be mounted");
        return player;
    }

    private static void look(ServerPlayer player, LivingEntity target) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());
    }

    private static GuildMageEntity mage(GameTestHelper helper, int x) {
        GuildMageEntity mage = ModEntityTypes.GUILD_MAGE.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(x, 2, 3)),
                EntitySpawnReason.SPAWN_ITEM_USE);
        mage.setPersistenceRequired();
        return mage;
    }

    // --- May-ari ---

    @GameTest(maxTicks = 40, padding = 16)
    public void onlyTheOwnerCanMount(GameTestHelper helper) {
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        ServerPlayer stranger = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        for (EntityType<? extends ElementalDragonEntity> type : DragonGameTest.ALL) {
            ElementalDragonEntity dragon = type.spawn(helper.getLevel(), player.blockPosition(), EntitySpawnReason.SPAWN_ITEM_USE);
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertFalse(player.isPassenger(), type + " is wild, must refuse");
            DragonGameTest.feedUntilTame(dragon, player);
            dragon.mobInteract(stranger, InteractionHand.MAIN_HAND);
            helper.assertFalse(stranger.isPassenger(), type + " must refuse a stranger");
            dragon.setOrderedToSit(true);
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getVehicle() == dragon, type + " must carry its owner");
            helper.assertTrue(dragon.getControllingPassenger() == player, type + " must be steered by its owner");
            helper.assertFalse(dragon.isOrderedToSit(), type + " must stand up");
            player.stopRiding();
            dragon.discard();
        }
        helper.getLevel().getServer().getPlayerList().remove(stranger);
        ShinobiGameTest.finish(helper, player);
    }

    /** Tinatamaan ang tinitingnan kahit hindi halimaw, pero hindi ang nasa tabi. */
    @GameTest(maxTicks = 160, padding = 16)
    public void riderAimsTheBreath(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
        ServerPlayer player = rider(helper, dragon);
        Mob golem = DragonGameTest.golem(helper, 11, 2, 3);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(9, 2, 5)); // loob ng buga, labas ng tingin
        helper.onEachTick(() -> look(player, golem));
        helper.runAfterDelay(20, () -> helper.assertTrue(dragon.command(player, 0), "must obey"));
        helper.runAfterDelay(115, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 10, "health of the target " + golem.getHealth());
            helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "health of the bystander");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the rider");
            helper.assertTrue(player.getVehicle() == dragon, "must stay mounted");
            ShinobiGameTest.finish(helper, player, dragon, golem, cow);
        });
    }

    private static void rushWithRider(GameTestHelper helper, EntityType<? extends ElementalDragonEntity> type, int slot, Block filling) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, type, filling);
        ServerPlayer player = rider(helper, dragon);
        Mob golem = DragonGameTest.golem(helper, 11, 2, 3);
        Vec3 start = dragon.position();
        helper.onEachTick(() -> look(player, golem));
        double[] moved = {0};
        helper.onEachTick(() -> moved[0] = Math.max(moved[0], dragon.position().distanceTo(start)));
        // Sa test ay walang client na nagsasabing nakalapag na ang dragon.
        helper.runAfterDelay(19, () -> dragon.setOnGround(true));
        helper.runAfterDelay(20, () -> helper.assertTrue(dragon.command(player, slot), "must obey"));
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(moved[0] > 4, type + " must charge with its rider, moved " + moved[0]);
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), type + " must hit");
            helper.assertTrue(player.getVehicle() == dragon, type + " must keep its rider");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the rider");
            ShinobiGameTest.finish(helper, player, dragon, golem);
        });
    }

    @GameTest(maxTicks = 160, padding = 16)
    public void fireDivesWithItsRider(GameTestHelper helper) {
        rushWithRider(helper, ModEntityTypes.FIRE_DRAGON, 1, Blocks.AIR);
    }

    @GameTest(maxTicks = 160, padding = 16)
    public void lightningDashesWithItsRider(GameTestHelper helper) {
        rushWithRider(helper, ModEntityTypes.LIGHTNING_DRAGON, 0, Blocks.AIR);
    }

    @GameTest(maxTicks = 160, padding = 16)
    public void earthChargesWithItsRider(GameTestHelper helper) {
        rushWithRider(helper, ModEntityTypes.EARTH_DRAGON, 0, Blocks.AIR);
    }

    @GameTest(maxTicks = 160, padding = 16)
    public void waterBitesWithItsRider(GameTestHelper helper) {
        rushWithRider(helper, ModEntityTypes.WATER_DRAGON, 1, Blocks.WATER);
    }

    @GameTest(maxTicks = 60, padding = 16)
    public void onlyTheRiderCommands(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.ICE_DRAGON, Blocks.AIR);
        ServerPlayer player = owner(helper, dragon);
        helper.assertFalse(dragon.command(player, 0), "nobody is riding");
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(dragon.command(player, 1), "must obey its rider");
            helper.assertTrue(dragon.attack() == Attack.SUMMON, "attack " + dragon.attack());
            helper.assertFalse(dragon.command(player, 0), "one attack at a time");
            ShinobiGameTest.finish(helper, player, dragon);
        });
    }

    @GameTest(maxTicks = 100, padding = 16)
    public void jumpingOffInTheAirIsSafe(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.WIND_DRAGON, Blocks.AIR);
        ServerPlayer player = rider(helper, dragon);
        dragon.setPos(helper.absoluteVec(new Vec3(3, 9, 3.5)));
        player.stopRiding();
        helper.assertTrue(player.hasEffect(MobEffects.SLOW_FALLING), "must float down");
        ShinobiGameTest.finish(helper, player, dragon);
    }

    @GameTest(maxTicks = 100, padding = 16)
    public void seaSerpentLetsItsRiderBreathe(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        ServerPlayer player = rider(helper, dragon);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(player.hasEffect(MobEffects.WATER_BREATHING), "must breathe under water");
            helper.assertTrue(player.getVehicle() == dragon, "must stay mounted under water");
            ShinobiGameTest.finish(helper, player, dragon);
        });
    }

    /** Mas matagal sa ilalim kaysa sa kayang pigilin ang hininga (300 ticks), at paubos na ang hangin pagsakay. */
    private static void neverDrowns(GameTestHelper helper, ElementalDragonEntity dragon, LivingEntity rider, Runnable mount) {
        dragon.setPos(helper.absoluteVec(new Vec3(3, 4, 3.5)));
        rider.setAirSupply(-18);
        mount.run();
        helper.assertTrue(rider.getVehicle() == dragon, "must be mounted");
        int[] under = {0};
        helper.onEachTick(() -> {
            if (rider instanceof ServerPlayer player) {
                player.doTick(); // walang koneksiyon ang test player na magpapatakbo ng paghinga
            }
            under[0] += rider.isUnderWater() ? 1 : 0;
            helper.assertValueEqual(rider.getHealth(), rider.getMaxHealth(), "health after " + under[0] + " ticks under water");
        });
        helper.runAfterDelay(500, () -> {
            helper.assertTrue(under[0] > 330, "control: must be under water, ticks " + under[0]);
            helper.assertTrue(rider.getVehicle() == dragon, "must stay mounted");
            helper.assertTrue(rider.getAirSupply() > 0, "air " + rider.getAirSupply());
            ShinobiGameTest.finish(helper, rider instanceof ServerPlayer player ? player : null, dragon);
            if (!(rider instanceof ServerPlayer)) {
                rider.discard();
            }
        });
    }

    @GameTest(maxTicks = 540, padding = 16)
    public void playerNeverDrownsOnTheSerpent(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        ServerPlayer player = owner(helper, dragon);
        neverDrowns(helper, dragon, player, () -> dragon.mobInteract(player, InteractionHand.MAIN_HAND));
    }

    @GameTest(maxTicks = 540, padding = 16)
    public void mageNeverDrownsOnTheSerpent(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        GuildMageEntity mage = mage(helper, 3);
        neverDrowns(helper, dragon, mage, () -> dragon.bond(mage));
        dragon.setOrderedToSit(true); // mananatili sa ilalim
    }

    // --- Guild Mage ---

    private static void mageTames(GameTestHelper helper, EntityType<? extends ElementalDragonEntity> type, Block filling) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, type, filling);
        GuildMageEntity mage = mage(helper, 10);
        helper.succeedWhen(() -> {
            helper.assertTrue(mage.getVehicle() == dragon, type + " must be ridden by the mage, tame " + dragon.isTame()
                    + ", distance " + mage.distanceTo(dragon) + ", held " + mage.getMainHandItem());
            helper.assertTrue(dragon.isOwnedBy(mage), type + " must belong to the mage");
            helper.assertTrue(mage.getMainHandItem().isEmpty(), "the food must be used up");
            mage.discard();
            dragon.discard();
        });
    }

    @GameTest(maxTicks = 1200, padding = 16)
    public void mageTamesAndRidesFire(GameTestHelper helper) {
        mageTames(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
    }

    @GameTest(maxTicks = 1200, padding = 16)
    public void mageTamesAndRidesWind(GameTestHelper helper) {
        mageTames(helper, ModEntityTypes.WIND_DRAGON, Blocks.AIR);
    }

    @GameTest(maxTicks = 1200, padding = 16)
    public void mageTamesAndRidesEarth(GameTestHelper helper) {
        mageTames(helper, ModEntityTypes.EARTH_DRAGON, Blocks.AIR);
    }

    @GameTest(maxTicks = 1200, padding = 16)
    public void mageTamesAndRidesIce(GameTestHelper helper) {
        mageTames(helper, ModEntityTypes.ICE_DRAGON, Blocks.AIR);
    }

    @GameTest(maxTicks = 1200, padding = 16)
    public void mageTamesAndRidesLightning(GameTestHelper helper) {
        mageTames(helper, ModEntityTypes.LIGHTNING_DRAGON, Blocks.AIR);
    }

    @GameTest(maxTicks = 1200, padding = 16)
    public void mageTamesAndRidesWater(GameTestHelper helper) {
        mageTames(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
    }

    @GameTest(maxTicks = 420, padding = 16)
    public void mageLeavesPlayersDragonAlone(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.EARTH_DRAGON, Blocks.AIR);
        ServerPlayer player = owner(helper, dragon);
        GuildMageEntity mage = mage(helper, 10);
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(dragon.isOwnedBy(player), "must still belong to the player");
            helper.assertFalse(mage.isPassenger(), "must not steal a ride");
            ShinobiGameTest.finish(helper, player, dragon, mage);
        });
    }

    /** Iisa ang kalaban ng mage at ng dragon nito, at walang tinatamaan sa kanilang dalawa. */
    @GameTest(maxTicks = 700, padding = 16)
    public void mageAndDragonFightTogether(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
        GuildMageEntity mage = mage(helper, 3);
        dragon.bond(mage);
        helper.assertTrue(mage.getVehicle() == dragon, "must be mounted at once");
        Mob golem = DragonGameTest.golem(helper, 11, 2, 3);
        boolean[] both = {false, false};
        helper.runAfterDelay(5, () -> mage.setTarget(golem));
        helper.onEachTick(() -> {
            both[0] |= dragon.attack() != Attack.NONE && dragon.getTarget() == golem;
            both[1] |= mage.casting() != null;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(both[0], "the dragon must join, target " + dragon.getTarget());
            helper.assertTrue(both[1], "the mage must cast from its back");
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth() - 25, "health " + golem.getHealth());
            helper.assertTrue(mage.getVehicle() == dragon, "must stay mounted, health of the mage " + mage.getHealth());
            helper.assertValueEqual(mage.getHealth(), mage.getMaxHealth(), "health of the mage");
            helper.assertValueEqual(dragon.getHealth(), dragon.getMaxHealth(), "health of the dragon");
            mage.discard();
            dragon.discard();
            golem.discard();
        });
    }

    @GameTest(maxTicks = 80, padding = 16)
    public void lowCeilingDoesNotSmotherTheRider(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.EARTH_DRAGON, Blocks.AIR);
        GuildMageEntity mage = mage(helper, 3);
        dragon.bond(mage);
        dragon.setNoAi(true);
        dragon.setPos(helper.absoluteVec(new Vec3(3.5, 10, 3.5)));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(mage.isInWall(), "control: the head must be inside the ceiling");
            helper.assertValueEqual(mage.getHealth(), mage.getMaxHealth(), "health of the mage");
            ShinobiGameTest.finish(helper, null, dragon, mage);
        });
    }

    @GameTest(maxTicks = 60, padding = 16)
    public void dragonIsFreeWhenItsMageDies(GameTestHelper helper) {
        ElementalDragonEntity dragon = DragonGameTest.arena(helper, ModEntityTypes.ICE_DRAGON, Blocks.AIR);
        GuildMageEntity mage = mage(helper, 3);
        dragon.bond(mage);
        helper.runAfterDelay(5, () -> mage.kill(helper.getLevel()));
        helper.runAfterDelay(30, () -> {
            helper.assertFalse(dragon.isTame(), "must be wild again");
            helper.assertFalse(dragon.isVehicle(), "must be empty");
            ServerPlayer player = owner(helper, dragon);
            helper.assertTrue(dragon.isOwnedBy(player), "a player can tame it now");
            ShinobiGameTest.finish(helper, player, dragon);
        });
    }
}
