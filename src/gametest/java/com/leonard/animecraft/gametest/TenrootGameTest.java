package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.PaleEmpressEntity;
import com.leonard.animecraft.entity.RootBombEntity;
import com.leonard.animecraft.entity.TenrootEntity;
import com.leonard.animecraft.entity.TenrootEntity.Attack;
import com.leonard.animecraft.entity.TenrootEntity.Phase;
import com.leonard.animecraft.mixin.DamageCooldownAccessor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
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
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;

/** Tenroot, at ang ritwal ng Pale Empress: gapos, puno, bunga, lakas. */
public class TenrootGameTest {
    private static final int FAR = 24;

    /** Mahabang saradong kahon na may taas para sa puno. */
    private static void arena(GameTestHelper helper) {
        arena(helper, Blocks.STONE);
    }

    private static void arena(GameTestHelper helper, net.minecraft.world.level.block.Block shell) {
        for (int x = -8; x <= FAR + 4; x += 4) {
            for (int z = -8; z <= 12; z += 4) {
                BlockPos pos = helper.absolutePos(new BlockPos(x, 1, z));
                helper.getLevel().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(-8, 1, -8, FAR, 28, 12)) {
            boolean edge = pos.getX() == -8 || pos.getX() == FAR || pos.getZ() == -8 || pos.getZ() == 12
                    || pos.getY() == 1 || pos.getY() == 28;
            helper.setBlock(pos, edge ? shell : Blocks.AIR);
        }
    }

    private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, int x) {
        T mob = type.spawn(helper.getLevel(), helper.absolutePos(new BlockPos(x, 2, 2)), EntitySpawnReason.SPAWN_ITEM_USE);
        mob.setPersistenceRequired();
        return mob;
    }

    private static Mob golem(GameTestHelper helper, int x) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(x, 2, 2));
        golem.setNoAi(false);
        return golem;
    }

    @GameTest(maxTicks = 90, padding = 24)
    public void tailsSmashEverythingAround(GameTestHelper helper) {
        arena(helper);
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        Mob golem = golem(helper, 6);
        Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(0, 2, 8));
        helper.runAfterDelay(3, () -> {
            tenroot.setTarget(golem);
            tenroot.start(Attack.SWEEP);
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 12, "health " + golem.getHealth());
            helper.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "fellow monster");
            ShinobiGameTest.finish(helper, null, tenroot, golem, husk);
        });
    }

    @GameTest(maxTicks = 150, padding = 24)
    public void bombHurtsFromAfarButKeepsTheBlocks(GameTestHelper helper) {
        arena(helper);
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        Mob golem = golem(helper, 18);
        helper.runAfterDelay(3, () -> {
            tenroot.setTarget(golem);
            tenroot.start(Attack.BOMB);
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 10, "health " + golem.getHealth());
            for (int x = 12; x < FAR; x++) {
                helper.assertBlockPresent(Blocks.STONE, new BlockPos(x, 1, 2));
            }
            ShinobiGameTest.finish(helper, null, tenroot, golem);
        });
    }

    @GameTest(maxTicks = 200, padding = 24)
    public void tenrootHuntsPlayers(GameTestHelper helper) {
        arena(helper);
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(9.5, 2, 2.5)));
        helper.runAfterDelay(170, () -> {
            boolean hurt = player.getHealth() < player.getMaxHealth();
            helper.assertTrue(hurt, "a survival player must be attacked");
            ShinobiGameTest.finish(helper, player, tenroot);
        });
    }

    /** Buong ritwal: gapos, puno, bunga, at paglakas. */
    @GameTest(maxTicks = 700, padding = 24)
    public void empressTurnsItIntoATreeAndEatsTheFruit(GameTestHelper helper) {
        arena(helper);
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 18);
        float before = empress.getMaxHealth();
        boolean[] tree = {false};
        helper.onEachTick(() -> tree[0] |= tenroot.isTree() && tenroot.getBbHeight() > 15);
        helper.succeedWhen(() -> {
            helper.assertTrue(empress.isAscended(), "must eat the fruit, phase " + tenroot.phase() + " action " + empress.action()
                    + " distance to fruit " + empress.position().distanceTo(tenroot.fruit(1)));
            helper.assertTrue(tree[0], "must have been a tall tree");
            helper.assertTrue(tenroot.phase() == Phase.EATEN, "the fruit must be gone");
            helper.assertTrue(empress.getMaxHealth() >= before * 2 && empress.getHealth() >= before * 2, "health " + empress.getHealth());
            empress.discard();
            tenroot.discard();
        });
    }

    @GameTest(maxTicks = 160, padding = 24)
    public void empressIgnoresWhatSheCannotSee(GameTestHelper helper) {
        arena(helper);
        for (BlockPos pos : BlockPos.betweenClosed(10, 2, -7, 10, 27, 11)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 18);
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(tenroot.phase() == Phase.BEAST, "hidden behind a wall, phase " + tenroot.phase());
            ShinobiGameTest.finish(helper, null, tenroot, empress);
        });
    }

    @GameTest(maxTicks = 300, padding = 24)
    public void killingTheEmpressFreesTheBeast(GameTestHelper helper) {
        arena(helper);
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 14);
        boolean[] bound = {false};
        helper.succeedWhen(() -> {
            if (!bound[0] && tenroot.phase() == Phase.SEALED) {
                bound[0] = true;
                empress.discard();
            }
            helper.assertTrue(bound[0], "control: must be bound first");
            helper.assertTrue(tenroot.phase() == Phase.BEAST, "must break free");
            tenroot.discard();
        });
    }

    @GameTest(maxTicks = 400, padding = 24)
    public void fellingTheTreeDeniesTheFruit(GameTestHelper helper) {
        arena(helper);
        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 0);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 14);
        int[] felled = {-1};
        helper.onEachTick(() -> {
            if (felled[0] < 0 && tenroot.isTree()) {
                helper.assertTrue(tenroot.getHealth() <= 150, "a tree is easier to fell, health " + tenroot.getHealth());
                ((DamageCooldownAccessor) tenroot).animecraft$setDamageCooldown(0);
                tenroot.hurtServer(helper.getLevel(), helper.getLevel().damageSources().genericKill(), 1000);
                felled[0] = 0;
            } else if (felled[0] >= 0 && ++felled[0] == 120) {
                helper.assertFalse(tenroot.isAlive(), "must be felled");
                helper.assertFalse(empress.isAscended(), "no fruit, no power");
                ShinobiGameTest.finish(helper, null, empress);
            }
        });
    }

    /** Mas maraming tungkod at may itim na bola ang Ascended. Random ang atake, kaya mahabang laban ang sinusukat; hindi ito abot ng karaniwang Empress. */
    @GameTest(maxTicks = 620, padding = 24)
    public void ascendedEmpressHitsMuchHarder(GameTestHelper helper) {
        arena(helper);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 4);
        Mob golem = golem(helper, 14);
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        golem.setHealth(1000);
        boolean[] orb = {false};
        helper.runAfterDelay(2, () -> {
            empress.ascend(helper.getLevel());
            empress.setTarget(golem);
            empress.startOrb();
        });
        helper.onEachTick(() -> orb[0] |= !helper.getLevel().getEntitiesOfClass(RootBombEntity.class, new AABB(golem.position(), empress.position()).inflate(12)).isEmpty());
        helper.succeedWhen(() -> {
            helper.assertTrue(orb[0], "must hurl the orb");
            helper.assertTrue(golem.getHealth() < 800, "health " + golem.getHealth());
            empress.discard();
            golem.discard();
        });
    }

    /** Kusang hinahanap at natatalo ng Ascended ang warden. */
    @GameTest(maxTicks = 1500, padding = 24)
    public void ascendedEmpressBeatsAWarden(GameTestHelper helper) {
        arena(helper);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 2);
        Mob warden = spawn(helper, EntityTypes.WARDEN, 14);
        empress.ascend(helper.getLevel());
        int[] time = {0};
        helper.onEachTick(() -> time[0]++);
        helper.succeedWhen(() -> {
            helper.assertTrue(empress.isAlive(), "the empress lost; warden health " + warden.getHealth());
            helper.assertFalse(warden.isAlive(), "warden health " + warden.getHealth() + ", empress health " + empress.getHealth());
            org.slf4j.LoggerFactory.getLogger("tenroot").info("WARDEN down after {} ticks, empress health {}", time[0], empress.getHealth());
            empress.discard();
        });
    }

    @GameTest(maxTicks = 3000, padding = 24)
    public void ascendedEmpressBeatsAWither(GameTestHelper helper) {
        duel(helper, EntityTypes.WITHER);
    }

    @GameTest(maxTicks = 3000, padding = 24)
    public void ascendedEmpressBeatsAFireDragon(GameTestHelper helper) {
        duel(helper, ModEntityTypes.FIRE_DRAGON);
    }

    @GameTest(maxTicks = 3000, padding = 24)
    public void ascendedEmpressBeatsAnEarthDragon(GameTestHelper helper) {
        duel(helper, ModEntityTypes.EARTH_DRAGON);
    }

    /** Siya ang kusang naghahanap; bedrock ang kahon dahil naninira ng blocks ang Wither. */
    private static void duel(GameTestHelper helper, EntityType<? extends Mob> type) {
        arena(helper, Blocks.BEDROCK);
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 2);
        Mob rival = spawn(helper, type, 14);
        empress.ascend(helper.getLevel());
        int[] time = {0};
        boolean[] chosen = {false};
        helper.onEachTick(() -> {
            time[0]++;
            chosen[0] |= empress.getTarget() == rival && (rival.getTarget() == null || time[0] < 40);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(empress.isAlive(), "the empress lost; rival health " + rival.getHealth());
            helper.assertFalse(rival.isAlive(), "rival health " + rival.getHealth() + ", empress health " + empress.getHealth());
            helper.assertTrue(chosen[0], "she must pick the fight herself");
            org.slf4j.LoggerFactory.getLogger("tenroot").info("{} down after {} ticks, empress health {}", type, time[0], empress.getHealth());
            empress.discard();
        });
    }

    @GameTest(maxTicks = 20)
    public void powerAndTreeSurviveSaving(GameTestHelper helper) {
        PaleEmpressEntity empress = spawn(helper, ModEntityTypes.PALE_EMPRESS, 1);
        empress.ascend(helper.getLevel());
        PaleEmpressEntity loaded = copy(helper, empress, ModEntityTypes.PALE_EMPRESS);
        helper.assertTrue(loaded.isAscended() && loaded.getHealth() > 400, "ascended " + loaded.isAscended() + " health " + loaded.getHealth());

        TenrootEntity tenroot = spawn(helper, ModEntityTypes.TENROOT, 4);
        tenroot.seal();
        TenrootEntity sealed = copy(helper, tenroot, ModEntityTypes.TENROOT);
        helper.assertTrue(sealed.phase() == Phase.SEALED, "phase " + sealed.phase());
        ShinobiGameTest.finish(helper, null, empress, tenroot);
    }

    private static <T extends LivingEntity> T copy(GameTestHelper helper, T entity, EntityType<T> type) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        entity.saveWithoutId(output);
        T loaded = type.create(helper.getLevel(), EntitySpawnReason.LOAD);
        loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        return loaded;
    }

    @GameTest(maxTicks = 20)
    public void tenrootSpawnsInOverworldForestsOnly(GameTestHelper helper) {
        helper.assertTrue(spawnsIn(helper, Biomes.DARK_FOREST), "dark forest");
        helper.assertFalse(spawnsIn(helper, Biomes.NETHER_WASTES), "not in the Nether");
        helper.succeed();
    }

    private static boolean spawnsIn(GameTestHelper helper, net.minecraft.resources.ResourceKey<net.minecraft.world.level.biome.Biome> biome) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value()
                .getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
                .getMobsInCategory(MobCategory.MONSTER).unwrap().stream().anyMatch(entry -> entry.value().type() == ModEntityTypes.TENROOT);
    }
}
