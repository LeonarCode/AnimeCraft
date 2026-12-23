package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.BlackRodEntity;
import com.leonard.animecraft.entity.GuildMageEntity;
import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.PaleEmpressEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Set;

/** Guild Mage (kakampi) at Pale Empress (kalaban). */
public class GuildGameTest {
    /** Saradong kahon para hindi makita ang mga mob ng katabing test. */
    private static <T extends Mob> T arena(GameTestHelper helper, EntityType<T> type) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 7, 7)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7
                    || pos.getY() == 1 || pos.getY() == 7;
            helper.setBlock(pos, edge ? Blocks.STONE : Blocks.AIR);
        }
        T mob = type.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 3)), EntitySpawnReason.SPAWN_ITEM_USE);
        mob.setPersistenceRequired(); // malayo ang mga player ng ibang test, kaya made-despawn ang kalaban
        return mob;
    }

    @GameTest(maxTicks = 600)
    public void mageKillsMonsters(GameTestHelper helper) {
        GuildMageEntity mage = arena(helper, ModEntityTypes.GUILD_MAGE);
        Mob husk = ShinobiGameTest.still(helper, EntityTypes.HUSK);
        helper.succeedWhen(() -> {
            helper.assertFalse(husk.isAlive(), "husk must die, health " + husk.getHealth());
            mage.discard();
        });
    }

    @GameTest(maxTicks = 100)
    public void mageLeavesCreepersAndAnimalsAlone(GameTestHelper helper) {
        GuildMageEntity mage = arena(helper, ModEntityTypes.GUILD_MAGE);
        Mob creeper = ShinobiGameTest.still(helper, EntityTypes.CREEPER);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(6, 2, 5));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(mage.getTarget() == null, "must not target " + mage.getTarget());
            ShinobiGameTest.finish(helper, null, mage, creeper, cow);
        });
    }

    @GameTest(maxTicks = 260)
    public void mageFightsBackInSurvival(GameTestHelper helper) {
        GuildMageEntity mage = arena(helper, ModEntityTypes.GUILD_MAGE);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(mage.getTarget() == null, "must be peaceful until hit");
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health before the fight");
            mage.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(player.getHealth() < player.getMaxHealth(), "must fight back");
            ShinobiGameTest.finish(helper, player, mage);
        });
    }

    @GameTest(maxTicks = 100)
    public void mageIgnoresCreativePlayers(GameTestHelper helper) {
        GuildMageEntity mage = arena(helper, ModEntityTypes.GUILD_MAGE);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.CREATIVE);
        helper.runAfterDelay(5, () -> mage.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(mage.getTarget() == null, "must not target a creative player");
            ShinobiGameTest.finish(helper, player, mage);
        });
    }

    /** Isa-isang ibinabato ang bawat elemento; dapat tumama lahat, at ligtas ang bakang katabi. */
    @GameTest(maxTicks = 400)
    public void everyElementHurtsOnlyTheEnemy(GameTestHelper helper) {
        GuildMageEntity mage = arena(helper, ModEntityTypes.GUILD_MAGE);
        mage.setNoAi(true);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(5, 2, 3));
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(5, 2, 5));
        Vec3 spot = husk.position();
        MagicElement[] elements = MagicElement.values();
        for (int i = 0; i < elements.length; i++) {
            MagicElement element = elements[i];
            helper.runAfterDelay(5 + i * 50, () -> {
                husk.setPos(spot);
                husk.setDeltaMovement(Vec3.ZERO);
                husk.clearFire();
                husk.setHealth(husk.getMaxHealth());
                mage.release(helper.getLevel(), element, husk);
            });
            helper.runAfterDelay(50 + i * 50, () ->
                    helper.assertTrue(husk.getHealth() <= husk.getMaxHealth() - 3, element + " must hurt, health " + husk.getHealth()));
        }
        helper.runAfterDelay(10 + elements.length * 50, () -> {
            helper.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "health of the bystander");
            ShinobiGameTest.finish(helper, null, mage, husk, cow);
        });
    }

    @GameTest(maxTicks = 700)
    public void mageMixesElements(GameTestHelper helper) {
        GuildMageEntity mage = arena(helper, ModEntityTypes.GUILD_MAGE);
        Mob husk = ShinobiGameTest.still(helper, EntityTypes.HUSK);
        Set<MagicElement> seen = EnumSet.noneOf(MagicElement.class);
        helper.onEachTick(() -> {
            husk.setHealth(husk.getMaxHealth());
            if (mage.casting() != null) {
                seen.add(mage.casting());
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen.size() >= 4, "elements so far " + seen);
            husk.discard();
            mage.discard();
        });
    }

    @GameTest(maxTicks = 100)
    public void empressFlies(GameTestHelper helper) {
        PaleEmpressEntity empress = arena(helper, ModEntityTypes.PALE_EMPRESS);
        empress.setNoGravity(false); // ganito ang nangyayari sa /summon at sa pag-load ng walang NoGravity
        double floor = empress.getY();
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(empress.getY() > floor + 1, "must hover, height " + (empress.getY() - floor)
                    + ", ticks " + empress.tickCount + ", removed " + empress.getRemovalReason() + ", moving " + empress.getDeltaMovement()
                    + ", target " + empress.getTarget() + ", ticking " + helper.getLevel().isPositionEntityTicking(empress.blockPosition()));
            ShinobiGameTest.finish(helper, null, empress);
        });
    }

    @GameTest(maxTicks = 100)
    public void empressHuntsSurvivalPlayers(GameTestHelper helper) {
        PaleEmpressEntity empress = arena(helper, ModEntityTypes.PALE_EMPRESS);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(empress.getTarget() == player, "must hunt without being provoked, target " + empress.getTarget());
            ShinobiGameTest.finish(helper, player, empress);
        });
    }

    @GameTest(maxTicks = 120)
    public void empressFiresBlackRods(GameTestHelper helper) {
        PaleEmpressEntity empress = arena(helper, ModEntityTypes.PALE_EMPRESS);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(6, 2, 3));
        int[] rods = {0};
        helper.onEachTick(() -> rods[0] = Math.max(rods[0], helper.getLevel().getEntitiesOfClass(BlackRodEntity.class,
                empress.getBoundingBox().inflate(10)).size()));
        helper.runAfterDelay(10, () -> {
            empress.setTarget(golem);
            empress.startRods();
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(rods[0] > 0, "must fire rods");
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "rods must hurt");
            ShinobiGameTest.finish(helper, null, empress, golem);
        });
    }

    @GameTest(maxTicks = 100)
    public void empressHairGrabsAndPulls(GameTestHelper helper) {
        PaleEmpressEntity empress = arena(helper, ModEntityTypes.PALE_EMPRESS);
        Mob husk = ShinobiGameTest.still(helper, EntityTypes.HUSK);
        husk.setNoAi(false);
        double[] nearest = {Double.MAX_VALUE};
        helper.runAfterDelay(2, () -> {
            empress.setTarget(husk);
            empress.startHair(husk);
        });
        helper.onEachTick(() -> nearest[0] = empress.action() == PaleEmpressEntity.Action.HAIR
                ? Math.min(nearest[0], husk.distanceTo(empress)) : nearest[0]);
        helper.runAfterDelay(45, () -> {
            helper.assertTrue(nearest[0] < 3, "must be pulled close, nearest " + nearest[0]);
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the grip must hurt");
            ShinobiGameTest.finish(helper, null, empress, husk);
        });
    }

    /** Sariling client ng player ang nagpapagalaw sa kanya, kaya dapat ipadala ang hila bawat tick. */
    @GameTest(maxTicks = 60)
    public void empressHairPullReachesThePlayersOwnClient(GameTestHelper helper) {
        PaleEmpressEntity empress = arena(helper, ModEntityTypes.PALE_EMPRESS);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        helper.runAfterDelay(2, () -> empress.startHair(player));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(empress.action() == PaleEmpressEntity.Action.HAIR, "control: must be holding");
            for (int i = 0; i < 4; i++) {
                player.syncVelocity = false;
                empress.tick();
                helper.assertTrue(player.syncVelocity, "pull must be sent on every tick, missing on " + i);
            }
            ShinobiGameTest.finish(helper, player, empress);
        });
    }

    @GameTest(maxTicks = 60)
    public void hardHitBreaksTheHairGrip(GameTestHelper helper) {
        PaleEmpressEntity empress = arena(helper, ModEntityTypes.PALE_EMPRESS);
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(6, 2, 3));
        helper.runAfterDelay(2, () -> empress.startHair(golem));
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(empress.action() == PaleEmpressEntity.Action.HAIR, "control: must be holding");
            empress.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1);
            helper.assertTrue(empress.action() == PaleEmpressEntity.Action.HAIR, "a weak hit must not free the victim");
            ((com.leonard.animecraft.mixin.DamageCooldownAccessor) empress).animecraft$setDamageCooldown(0);
            empress.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 8);
            helper.assertTrue(empress.action() == PaleEmpressEntity.Action.NONE, "a hard hit must free the victim");
            ShinobiGameTest.finish(helper, null, empress, golem);
        });
    }

    @GameTest(maxTicks = 20)
    public void bothSpawnInTheOverworldOnly(GameTestHelper helper) {
        helper.assertTrue(spawnsIn(helper, Biomes.FOREST, MobCategory.CREATURE, ModEntityTypes.GUILD_MAGE), "mage in forests");
        helper.assertTrue(spawnsIn(helper, Biomes.PLAINS, MobCategory.MONSTER, ModEntityTypes.PALE_EMPRESS), "empress in plains");
        helper.assertFalse(spawnsIn(helper, Biomes.NETHER_WASTES, MobCategory.CREATURE, ModEntityTypes.GUILD_MAGE), "no mage in the Nether");
        helper.assertFalse(spawnsIn(helper, Biomes.NETHER_WASTES, MobCategory.MONSTER, ModEntityTypes.PALE_EMPRESS), "no empress in the Nether");
        helper.succeed();
    }

    private static boolean spawnsIn(GameTestHelper helper, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> biome,
                                    MobCategory category, EntityType<?> type) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value()
                .getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
                .getMobsInCategory(category).unwrap().stream().anyMatch(entry -> entry.value().type() == type);
    }
}
