package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.dragon.DragonHazardEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity.Attack;
import com.leonard.animecraft.entity.dragon.WaterDragonEntity;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Mga elemental dragon: neutral, napapaamo, at may sariling galaw at atake bawat elemento. */
public class DragonGameTest {
    static final List<EntityType<? extends ElementalDragonEntity>> ALL = List.of(ModEntityTypes.FIRE_DRAGON,
            ModEntityTypes.WIND_DRAGON, ModEntityTypes.WATER_DRAGON, ModEntityTypes.EARTH_DRAGON, ModEntityTypes.ICE_DRAGON,
            ModEntityTypes.LIGHTNING_DRAGON);

    /** Malaking saradong kahon; 14 ang layo sa pagitan ng dragon (x=0) at ng biktima (x=10) hanggang pader. */
    static <T extends Mob> T arena(GameTestHelper helper, EntityType<T> type, Block filling) {
        // Structure lang ang pinananatiling naka-load ng laro, at mas malaki rito ang kahon.
        for (int x = -5; x <= 15; x += 5) {
            for (int z = -6; z <= 12; z += 6) {
                BlockPos pos = helper.absolutePos(new BlockPos(x, 1, z));
                helper.getLevel().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(-5, 1, -6, 15, 14, 12)) {
            boolean edge = pos.getX() == -5 || pos.getX() == 15 || pos.getZ() == -6 || pos.getZ() == 12
                    || pos.getY() == 1 || pos.getY() == 14;
            helper.setBlock(pos, edge ? Blocks.STONE : pos.getY() < 11 ? filling : Blocks.AIR);
        }
        T mob = type.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(0, 3, 3)), EntitySpawnReason.SPAWN_ITEM_USE);
        mob.setPersistenceRequired();
        mob.setYRot(-90);
        return mob;
    }

    static Mob golem(GameTestHelper helper, int x, int y, int z) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(x, y, z));
        golem.setNoAi(false); // para maitulak
        return golem;
    }

    private static void provoke(GameTestHelper helper, ElementalDragonEntity dragon, LivingEntity target, Attack attack) {
        helper.runAfterDelay(3, () -> {
            dragon.setTarget(target);
            dragon.start(attack);
        });
    }

    // --- Neutral ---

    private static void leavesPlayersAloneUntilHit(GameTestHelper helper, EntityType<? extends ElementalDragonEntity> type) {
        ElementalDragonEntity dragon = arena(helper, type, type == ModEntityTypes.WATER_DRAGON ? Blocks.WATER : Blocks.AIR);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(8.5, 2, 3.5)));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(dragon.getTarget() == null, type + " must be peaceful, target " + dragon.getTarget());
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health before the fight");
            dragon.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), type + " must fight back, target " + dragon.getTarget()
                    + ", attack " + dragon.attack() + ", distance " + dragon.distanceTo(player));
            dragon.discard();
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(maxTicks = 500, padding = 16)
    public void fireIsNeutral(GameTestHelper helper) {
        leavesPlayersAloneUntilHit(helper, ModEntityTypes.FIRE_DRAGON);
    }

    @GameTest(maxTicks = 500, padding = 16)
    public void windIsNeutral(GameTestHelper helper) {
        leavesPlayersAloneUntilHit(helper, ModEntityTypes.WIND_DRAGON);
    }

    @GameTest(maxTicks = 500, padding = 16)
    public void waterIsNeutral(GameTestHelper helper) {
        leavesPlayersAloneUntilHit(helper, ModEntityTypes.WATER_DRAGON);
    }

    @GameTest(maxTicks = 500, padding = 16)
    public void earthIsNeutral(GameTestHelper helper) {
        leavesPlayersAloneUntilHit(helper, ModEntityTypes.EARTH_DRAGON);
    }

    @GameTest(maxTicks = 500, padding = 16)
    public void iceIsNeutral(GameTestHelper helper) {
        leavesPlayersAloneUntilHit(helper, ModEntityTypes.ICE_DRAGON);
    }

    @GameTest(maxTicks = 500, padding = 16)
    public void lightningIsNeutral(GameTestHelper helper) {
        leavesPlayersAloneUntilHit(helper, ModEntityTypes.LIGHTNING_DRAGON);
    }

    // --- Pag-aamo ---

    static void feedUntilTame(ElementalDragonEntity dragon, ServerPlayer player) {
        for (int i = 0; i < 200 && !dragon.isTame(); i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(dragon.element.food, 2));
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    @GameTest(maxTicks = 40, padding = 16)
    public void everyDragonIsTamedWithItsOwnFood(GameTestHelper helper) {
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        for (EntityType<? extends ElementalDragonEntity> type : ALL) {
            ElementalDragonEntity dragon = type.create(helper.getLevel(), EntitySpawnReason.SPAWN_ITEM_USE);
            dragon.setPos(player.position());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.BONE, 64));
            for (int i = 0; i < 64; i++) {
                dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            }
            helper.assertFalse(dragon.isTame(), type + " must refuse other food");
            ItemStack food = new ItemStack(dragon.element.food, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, food);
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(food.getCount(), 1, "food left for " + type);
            feedUntilTame(dragon, player);
            helper.assertTrue(dragon.isOwnedBy(player), type + " must be tamed");
            player.setShiftKeyDown(true); // sneak para umupo; ang karaniwang right-click ay pagsakay
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(dragon.isOrderedToSit(), type + " must sit for its owner");
            dragon.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertFalse(dragon.isOrderedToSit(), type + " must stand up again");
            dragon.discard();
        }
        ShinobiGameTest.finish(helper, player);
    }

    @GameTest(maxTicks = 40, padding = 16)
    public void angryDragonRefusesFood(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
        dragon.setNoAi(true);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        dragon.setTarget(player);
        feedUntilTame(dragon, player);
        helper.assertFalse(dragon.isTame(), "must calm down first");
        ShinobiGameTest.finish(helper, player, dragon);
    }

    /** Ipinagtatanggol ang may-ari, pero hindi tinatamaan ang may-ari o ang hayop na nasa daan ng buga. */
    @GameTest(maxTicks = 500, padding = 16)
    public void tamedDragonDefendsItsOwnerSafely(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(9.5, 2, 5)));
        feedUntilTame(dragon, player);
        Mob golem = golem(helper, 10, 2, 3);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(8, 2, 3));
        helper.runAfterDelay(5, () -> player.setLastHurtMob(golem));
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth() - 8, "must attack what its owner attacks, health " + golem.getHealth());
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the owner");
            helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "health of the bystander");
            ShinobiGameTest.finish(helper, player, dragon, golem, cow);
        });
    }

    /** Kung hindi ito lalapag, hindi maaabot para pakainin. */
    @GameTest(maxTicks = 400, padding = 16)
    public void favouriteFoodBringsAFlyerDown(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.ICE_DRAGON, Blocks.AIR);
        dragon.setPos(helper.absoluteVec(new Vec3(0.5, 9, 3.5)));
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(8.5, 2, 3.5)));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(dragon.element.food));
        helper.succeedWhen(() -> {
            helper.assertTrue(dragon.onGround() && dragon.distanceTo(player) < 6.5, "must land next to the player, distance "
                    + dragon.distanceTo(player) + ", on ground " + dragon.onGround());
            dragon.discard();
            helper.getLevel().getServer().getPlayerList().remove(player);
        });
    }

    @GameTest(maxTicks = 200, padding = 16)
    public void sittingFlyerLandsAndStays(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.LIGHTNING_DRAGON, Blocks.AIR);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        feedUntilTame(dragon, player);
        dragon.setPos(helper.absoluteVec(new Vec3(0.5, 8, 3.5)));
        dragon.setOrderedToSit(true);
        Vec3[] spot = {null};
        helper.runAfterDelay(120, () -> spot[0] = dragon.position());
        helper.runAfterDelay(180, () -> {
            helper.assertTrue(dragon.onGround(), "must land");
            helper.assertTrue(dragon.position().distanceTo(spot[0]) < 0.2, "must stay, moved " + dragon.position().distanceTo(spot[0]));
            ShinobiGameTest.finish(helper, player, dragon);
        });
    }

    // --- Mga atake ---

    @GameTest(maxTicks = 120, padding = 16)
    public void fireBreathBurnsButSparesTheGround(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 10, 2, 3);
        provoke(helper, dragon, golem, Attack.BREATH);
        boolean[] burned = {false};
        helper.onEachTick(() -> burned[0] |= golem.isOnFire());
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(burned[0], "must set the target on fire");
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 10, "health " + golem.getHealth());
            for (BlockPos pos : BlockPos.betweenClosed(-4, 2, -5, 14, 5, 11)) {
                helper.assertBlockPresent(Blocks.AIR, pos.immutable());
            }
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 120, padding = 16)
    public void fireDiveHitsAndThrows(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.FIRE_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 10, 2, 3);
        provoke(helper, dragon, golem, Attack.RUSH);
        double[] height = {0};
        double floor = golem.getY();
        helper.onEachTick(() -> height[0] = Math.max(height[0], golem.getY() - floor));
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 11, "health " + golem.getHealth());
            helper.assertTrue(height[0] > 0.4, "must be thrown, height " + height[0]);
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 180, padding = 16)
    public void tornadoLiftsTheTarget(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.WIND_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 10, 2, 3);
        provoke(helper, dragon, golem, Attack.SUMMON);
        double[] height = {0};
        double floor = golem.getY();
        helper.onEachTick(() -> height[0] = Math.max(height[0], golem.getY() - floor));
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(height[0] > 4, "must be lifted high, height " + height[0]);
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "must hurt");
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 100, padding = 16)
    public void windBreathPushesAway(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.WIND_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 7, 2, 3);
        double before = golem.getX();
        provoke(helper, dragon, golem, Attack.BREATH);
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(golem.getX() > before + 2, "must be blown away, moved " + (golem.getX() - before));
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 420, padding = 16)
    public void seaSerpentStaysInWaterWithoutDrowning(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        double[] travelled = {0};
        Vec3[] last = {dragon.position()};
        helper.onEachTick(() -> {
            travelled[0] += dragon.position().distanceTo(last[0]);
            last[0] = dragon.position();
        });
        helper.runAfterDelay(380, () -> {
            helper.assertTrue(dragon.isInWater(), "must stay in the water");
            helper.assertTrue(travelled[0] > 15, "must swim around, travelled " + travelled[0]);
            helper.assertValueEqual(dragon.getHealth(), dragon.getMaxHealth(), "health");
            ShinobiGameTest.finish(helper, null, dragon);
        });
    }

    @GameTest(maxTicks = 160, padding = 16)
    public void seaSerpentDragsItsPreyDown(GameTestHelper helper) {
        WaterDragonEntity dragon = arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        dragon.setPos(helper.absoluteVec(new Vec3(0.5, 7, 3.5)));
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.PILLAGER, new BlockPos(9, 9, 3));
        husk.setNoAi(false);
        double[] sank = {0};
        double before = husk.getY();
        provoke(helper, dragon, husk, Attack.RUSH);
        helper.onEachTick(() -> {
            if (dragon.victim() == husk) {
                sank[0] = Math.max(sank[0], before - husk.getY());
            }
        });
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(sank[0] > 2, "must be dragged under, sank " + sank[0]);
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the bite must hurt");
            ShinobiGameTest.finish(helper, null, dragon, husk);
        });
    }

    @GameTest(maxTicks = 160, padding = 16)
    public void hardHitBreaksTheSerpentsBite(GameTestHelper helper) {
        WaterDragonEntity dragon = arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        Mob golem = golem(helper, 7, 3, 3);
        provoke(helper, dragon, golem, Attack.RUSH);
        boolean[] hit = {false};
        helper.succeedWhen(() -> {
            if (!hit[0]) {
                helper.assertTrue(dragon.victim() == golem, "must bite first");
                hit[0] = true;
                ((DamageCooldownAccessor) dragon).animecraft$setDamageCooldown(0);
                dragon.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 12);
            }
            helper.assertTrue(dragon.victim() == null, "must let go");
            dragon.discard();
            golem.discard();
        });
    }

    @GameTest(maxTicks = 120, padding = 16)
    public void waterBeamReachesTheShore(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        for (BlockPos pos : BlockPos.betweenClosed(8, 2, -5, 14, 10, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        dragon.setPos(helper.absoluteVec(new Vec3(0.5, 8.6, 3.5)));
        Mob golem = golem(helper, 10, 11, 3);
        provoke(helper, dragon, golem, Attack.BREATH);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 5, "health " + golem.getHealth());
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    /** Kapag natatakpan ang katawan ng target, sa ulo tumututok: ang nakikitang sinag ang siyang tumatama. */
    @GameTest(maxTicks = 120, padding = 16)
    public void waterBeamAimsOverLowCover(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.WATER_DRAGON, Blocks.WATER);
        for (BlockPos pos : BlockPos.betweenClosed(8, 2, -5, 14, 10, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        for (BlockPos pos : BlockPos.betweenClosed(11, 11, -5, 11, 11, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        dragon.setPos(helper.absoluteVec(new Vec3(0.5, 8.6, 3.5)));
        Mob golem = golem(helper, 13, 11, 3);
        provoke(helper, dragon, golem, Attack.BREATH);
        helper.runAfterDelay(14, () -> {
            Vec3 aim = dragon.aim(1);
            helper.assertTrue(aim.y > golem.getBoundingBox().getCenter().y + 0.4, "aims at the hidden body: " + (aim.y - golem.getY()));
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 120, padding = 16)
    public void earthSpikesTravelToTheTarget(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.EARTH_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 10, 2, 3); // lampas sa abot ng hampas mismo
        provoke(helper, dragon, golem, Attack.SUMMON);
        double[] height = {0};
        double top = dragon.getY();
        helper.onEachTick(() -> height[0] = Math.max(height[0], dragon.getY() - top));
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 8, "health " + golem.getHealth());
            helper.assertTrue(height[0] < 1.5, "must never leave the ground, height " + height[0]);
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 120, padding = 16)
    public void earthChargeSendsTheTargetFlying(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.EARTH_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 9, 2, 3);
        provoke(helper, dragon, golem, Attack.RUSH);
        double[] height = {0};
        double floor = golem.getY();
        helper.onEachTick(() -> height[0] = Math.max(height[0], golem.getY() - floor));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 13, "health " + golem.getHealth());
            helper.assertTrue(height[0] > 1, "must be thrown, height " + height[0]);
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 140, padding = 16)
    public void iceBreathFreezesSolid(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.ICE_DRAGON, Blocks.AIR);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(10.5, 2, 3.5)));
        provoke(helper, dragon, player, Attack.BREATH);
        boolean[] seen = {false, false};
        helper.onEachTick(() -> {
            seen[0] |= player.isFullyFrozen();
            seen[1] |= hazards(helper, dragon, DragonHazardEntity.Kind.PRISON) > 0;
        });
        helper.runAfterDelay(75, () -> {
            helper.assertTrue(seen[0], "must be frozen");
            helper.assertTrue(seen[1], "must be locked in ice");
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "must hurt");
            ShinobiGameTest.finish(helper, player, dragon);
        });
    }

    @GameTest(maxTicks = 140, padding = 16)
    public void iciclesRainOnTheTarget(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.ICE_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 10, 2, 3);
        provoke(helper, dragon, golem, Attack.SUMMON);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 12, "health " + golem.getHealth());
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 140, padding = 16)
    public void lightningDashStrikesThrough(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.LIGHTNING_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 9, 2, 3);
        provoke(helper, dragon, golem, Attack.RUSH);
        double[] fastest = {0};
        Vec3[] last = {dragon.position()};
        helper.onEachTick(() -> {
            fastest[0] = Math.max(fastest[0], dragon.position().distanceTo(last[0]));
            last[0] = dragon.position();
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 9, "health " + golem.getHealth());
            helper.assertTrue(fastest[0] > 1.8, "must be lightning fast, speed " + fastest[0]);
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    @GameTest(maxTicks = 140, padding = 16)
    public void lightningStrikesWithoutFire(GameTestHelper helper) {
        ElementalDragonEntity dragon = arena(helper, ModEntityTypes.LIGHTNING_DRAGON, Blocks.AIR);
        Mob golem = golem(helper, 10, 2, 3);
        provoke(helper, dragon, golem, Attack.SUMMON);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 9, "health " + golem.getHealth());
            for (BlockPos pos : BlockPos.betweenClosed(-4, 2, -5, 14, 5, 11)) {
                helper.assertBlockPresent(Blocks.AIR, pos.immutable());
            }
            ShinobiGameTest.finish(helper, null, dragon, golem);
        });
    }

    private static int hazards(GameTestHelper helper, ElementalDragonEntity dragon, DragonHazardEntity.Kind kind) {
        return helper.getLevel().getEntitiesOfClass(DragonHazardEntity.class, new AABB(dragon.blockPosition()).inflate(24),
                hazard -> hazard.kind() == kind).size();
    }

    // --- Tirahan ---

    @GameTest(maxTicks = 20)
    public void eachElementHasItsOwnHome(GameTestHelper helper) {
        List<ResourceKey<Biome>> homes = List.of(Biomes.BADLANDS, Biomes.WINDSWEPT_HILLS, Biomes.DEEP_OCEAN, Biomes.PLAINS,
                Biomes.ICE_SPIKES, Biomes.SAVANNA_PLATEAU);
        for (int home = 0; home < homes.size(); home++) {
            for (int i = 0; i < ALL.size(); i++) {
                helper.assertValueEqual(spawnsIn(helper, homes.get(home), ALL.get(i)), home == i, ALL.get(i) + " in " + homes.get(home));
            }
        }
        for (EntityType<?> type : ALL) {
            helper.assertFalse(spawnsIn(helper, Biomes.NETHER_WASTES, type), "no " + type + " in the Nether");
        }
        helper.succeed();
    }

    /** Dumadaan sa totoong tuntunin ng laro: puwesto, langit, liwanag at harang. */
    @GameTest(maxTicks = 20, padding = 16)
    public void naturalSpawnRulesCanPass(GameTestHelper helper) {
        for (EntityType<? extends ElementalDragonEntity> type : ALL) {
            if (type == ModEntityTypes.WATER_DRAGON) {
                continue; // nakadepende sa taas ng dagat
            }
            ElementalDragonEntity dragon = type.create(helper.getLevel(), EntitySpawnReason.NATURAL);
            dragon.setPos(helper.absoluteVec(new Vec3(3.5, 2, 3.5)));
            helper.assertTrue(dragon.checkSpawnRules(helper.getLevel(), EntitySpawnReason.NATURAL), type + " rejects the place");
            helper.assertTrue(dragon.checkSpawnObstruction(helper.getLevel()), type + " is obstructed");
        }
        helper.succeed();
    }

    private static boolean spawnsIn(GameTestHelper helper, ResourceKey<Biome> biome, EntityType<?> type) {
        MobSpawnSettings settings = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value()
                .getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
        return List.of(MobCategory.CREATURE, MobCategory.WATER_CREATURE).stream().anyMatch(category ->
                settings.definedCategories().contains(category) && settings.getMobsInCategory(category).unwrap().stream().anyMatch(entry -> entry.value().type() == type));
    }
}
