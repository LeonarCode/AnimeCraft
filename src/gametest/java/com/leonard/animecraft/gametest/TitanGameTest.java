package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.SkyCorpsEntity;
import com.leonard.animecraft.entity.StonehideTitanEntity;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Stonehide Titan at ang mga sundalong nangangaso rito. skyAccess: lampas sa kisame ng test ang ulo ng titan. */
public class TitanGameTest {
    private static void floor(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 1, 7)) {
            helper.setBlock(pos, Blocks.STONE);
        }
    }

    /** Nakaharap sa timog (+z), walang AI. */
    private static StonehideTitanEntity stillTitan(GameTestHelper helper) {
        floor(helper);
        StonehideTitanEntity titan = helper.spawnWithNoFreeWill(ModEntityTypes.STONEHIDE_TITAN, new BlockPos(4, 2, 4));
        titan.setYRot(0);
        titan.setYBodyRot(0);
        titan.setYHeadRot(0);
        return titan;
    }

    /** Maikli ang tanaw para hindi madamay ang mga mob ng katabing test. */
    private static StonehideTitanEntity rootedTitan(GameTestHelper helper) {
        floor(helper);
        StonehideTitanEntity titan = helper.spawn(ModEntityTypes.STONEHIDE_TITAN, new BlockPos(2, 2, 4));
        titan.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(7);
        titan.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return titan;
    }

    private static SkyCorpsEntity soldier(GameTestHelper helper, int x, int z) {
        SkyCorpsEntity soldier = ModEntityTypes.SKY_CORPS.spawn(helper.getLevel(),
                helper.absolutePos(new BlockPos(x, 2, z)), EntitySpawnReason.SPAWN_ITEM_USE);
        soldier.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(9);
        return soldier;
    }

    private static void finish(GameTestHelper helper, LivingEntity... mobs) {
        for (LivingEntity mob : mobs) {
            mob.discard();
        }
        helper.succeed();
    }

    private static float hitFrom(GameTestHelper helper, StonehideTitanEntity titan, ServerPlayer player, Vec3 offset) {
        Vec3 pos = titan.position().add(offset);
        player.setPos(pos.x, pos.y, pos.z);
        float before = titan.getHealth();
        titan.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 10);
        return before - titan.getHealth();
    }

    @GameTest(maxTicks = 80, skyAccess = true)
    public void titanIsWeakAtTheCore(GameTestHelper helper) {
        StonehideTitanEntity titan = stillTitan(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        helper.runAfterDelay(2, () ->
                helper.assertValueEqual(hitFrom(helper, titan, player, new Vec3(0, 0, 3)), 5.0F, "damage from the front"));
        helper.runAfterDelay(26, () ->
                helper.assertValueEqual(hitFrom(helper, titan, player, new Vec3(0, 0, -3)), 5.0F, "damage at the heels"));
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(hitFrom(helper, titan, player, new Vec3(0, 5, -3)), 25.0F, "damage at the core");
            helper.getLevel().getServer().getPlayerList().remove(player);
            finish(helper, titan);
        });
    }

    @GameTest(maxTicks = 160, skyAccess = true)
    public void titanStompShakesTheGround(GameTestHelper helper) {
        StonehideTitanEntity titan = rootedTitan(helper);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(6, 2, 4));
        LivingEntity ground = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 2, 1));
        LivingEntity flying = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 6, 1));
        flying.setNoGravity(true);
        boolean[] stomped = {false};
        helper.onEachTick(() -> stomped[0] |= titan.isStomping());
        helper.succeedWhen(() -> {
            helper.assertTrue(stomped[0], "must raise its foot first");
            helper.assertTrue(ground.getHealth() < ground.getMaxHealth(), "grounded mob must be hurt");
            helper.assertValueEqual(flying.getHealth(), flying.getMaxHealth(), "health of the flying mob");
            finish(helper, titan, golem, ground, flying);
        });
    }

    @GameTest(maxTicks = 60, skyAccess = true)
    public void titanHuntsTheCorps(GameTestHelper helper) {
        StonehideTitanEntity titan = rootedTitan(helper);
        Mob soldier = helper.spawnWithNoFreeWill(ModEntityTypes.SKY_CORPS, new BlockPos(6, 2, 4));
        helper.succeedWhen(() -> {
            helper.assertTrue(titan.getTarget() == soldier, "must target the soldier");
            finish(helper, titan, soldier);
        });
    }

    @GameTest(maxTicks = 20, skyAccess = true)
    public void soldierWearsTheGear(GameTestHelper helper) {
        floor(helper);
        SkyCorpsEntity soldier = soldier(helper, 1, 1);
        // Hindi agad sa simula: binubura ng blade ang sarili nito sa inventory tick ng player.
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(soldier.getMainHandItem().is(ModItems.ODM_BLADE), "blade in the main hand");
            helper.assertTrue(soldier.getOffhandItem().is(ModItems.ODM_BLADE), "blade in the off hand");
            helper.assertTrue(soldier.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.VERTICAL_GEAR), "gear");
            finish(helper, soldier);
        });
    }

    /** Nagsisimula sa harap ng titan: kailangang umikot at tumama sa core sa likod. */
    @GameTest(maxTicks = 260, skyAccess = true)
    public void soldierFliesToTheCore(GameTestHelper helper) {
        StonehideTitanEntity titan = stillTitan(helper);
        SkyCorpsEntity soldier = soldier(helper, 4, 7);
        double[] highest = {0};
        boolean[] grappled = {false};
        helper.onEachTick(() -> {
            highest[0] = Math.max(highest[0], soldier.getY() - titan.getY());
            grappled[0] |= soldier.isGrappling();
        });
        helper.succeedWhen(() -> {
            float lost = titan.getMaxHealth() - titan.getHealth();
            helper.assertTrue(lost >= 40, "titan must be slashed at the core twice, lost " + lost);
            helper.assertTrue(grappled[0] && highest[0] > 3.5, "must fly on the cable, highest " + highest[0]);
            helper.assertValueEqual(soldier.getHealth(), soldier.getMaxHealth(), "soldier health after landing");
            finish(helper, titan, soldier);
        });
    }

    /** Puro dahon sa pagitan: mas mataas ang titan kaysa mga puno, kaya dapat alam pa rin ng sundalo. */
    @GameTest(maxTicks = 60, skyAccess = true)
    public void soldierSpotsTitansBehindTrees(GameTestHelper helper) {
        StonehideTitanEntity titan = stillTitan(helper);
        SkyCorpsEntity soldier = soldier(helper, 1, 7);
        for (BlockPos pos : BlockPos.betweenClosed(0, 2, 6, 7, 7, 6)) {
            helper.setBlock(pos, Blocks.OAK_LEAVES);
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(soldier.getTarget() == titan, "must target the titan behind the leaves");
            finish(helper, titan, soldier);
        });
    }

    @GameTest(maxTicks = 100, skyAccess = true)
    public void soldierOnlyHuntsTitansUntilAttacked(GameTestHelper helper) {
        floor(helper);
        SkyCorpsEntity soldier = soldier(helper, 1, 3);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(5, 2, 3));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(soldier.getTarget() == null, "must ignore other monsters");
            soldier.hurtServer(helper.getLevel(), helper.getLevel().damageSources().mobAttack(husk), 1);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(soldier.getTarget() == husk, "must fight back");
            finish(helper, soldier, husk);
        });
    }

    @GameTest(maxTicks = 20, skyAccess = true)
    public void titansAndSoldiersSpawnInPlains(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        var plains = biomes.getOrThrow(Biomes.PLAINS).value().getAttributes()
                .applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
        helper.assertTrue(contains(plains, MobCategory.MONSTER, ModEntityTypes.STONEHIDE_TITAN), "titan in plains");
        helper.assertTrue(contains(plains, MobCategory.CREATURE, ModEntityTypes.SKY_CORPS), "soldier in plains");
        for (var biome : java.util.List.of(Biomes.FOREST, Biomes.WINDSWEPT_HILLS)) { // may mga puno at bangin na malilipad
            var spawns = biomes.getOrThrow(biome).value().getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
            helper.assertTrue(contains(spawns, MobCategory.CREATURE, ModEntityTypes.SKY_CORPS), "soldier in " + biome);
        }
        helper.succeed();
    }

    private static boolean contains(MobSpawnSettings spawns, MobCategory category, EntityType<?> type) {
        return spawns.getMobsToSpawn(category).unwrap().stream().anyMatch(entry -> entry.value().type() == type);
    }
}
