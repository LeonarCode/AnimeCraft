package com.leonard.animecraft.gametest;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.MaskWraithEntity;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.NightDemonEntity;
import com.leonard.animecraft.entity.ShinobiEntity;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;

/** Night Demon at Mask Wraith: mga kalabang lumalabas sa gabi. */
public class MonsterGameTest {
    /** Saradong kahon: walang araw, at walang ibang mob na makikita. */
    private static <T extends Mob> T arena(GameTestHelper helper, EntityType<T> type) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 6, 7)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7
                    || pos.getY() == 1 || pos.getY() == 6;
            helper.setBlock(pos, edge ? Blocks.STONE : Blocks.AIR);
        }
        return helper.spawn(type, new BlockPos(1, 2, 3));
    }

    private static LivingEntity golem(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 3));
    }

    private static void finish(GameTestHelper helper, LivingEntity... mobs) {
        for (LivingEntity mob : mobs) {
            mob.discard();
        }
        helper.succeed();
    }

    /** Sinaktan gamit ang espada; ibinabalik ang gumaling na HP pagkalipas ng 3 segundo. */
    private static void healedAfter(GameTestHelper helper, Item sword, boolean heals) {
        NightDemonEntity demon = arena(helper, ModEntityTypes.NIGHT_DEMON);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sword));
        float[] hurt = {0};
        helper.runAfterDelay(2, () -> {
            demon.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 15);
            hurt[0] = demon.getHealth();
            helper.assertTrue(hurt[0] < demon.getMaxHealth() - 10, "must take damage, health " + hurt[0]);
        });
        helper.runAfterDelay(62, () -> {
            float healed = demon.getHealth() - hurt[0];
            helper.assertTrue(heals ? healed >= 5 : healed == 0, "healed " + healed);
            helper.getLevel().getServer().getPlayerList().remove(player);
            finish(helper, demon);
        });
    }

    @GameTest(maxTicks = 100)
    public void demonHealsFast(GameTestHelper helper) {
        healedAfter(helper, Items.IRON_SWORD, true);
    }

    @GameTest(maxTicks = 100)
    public void hanamaiStopsDemonHealing(GameTestHelper helper) {
        healedAfter(helper, ModItems.HANAMAI_BLADE, false);
    }

    @GameTest(maxTicks = 100)
    public void flameFangStopsDemonHealing(GameTestHelper helper) {
        healedAfter(helper, ModItems.FLAME_FANG, false);
    }

    @GameTest(maxTicks = 20)
    public void onlyDemonsBurnInDaylight(GameTestHelper helper) {
        helper.assertTrue(ModEntityTypes.NIGHT_DEMON.builtInRegistryHolder().is(EntityTypeTags.BURN_IN_DAYLIGHT), "demon must burn");
        helper.assertFalse(ModEntityTypes.MASK_WRAITH.builtInRegistryHolder().is(EntityTypeTags.BURN_IN_DAYLIGHT), "wraith must not burn");
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void demonHuntsVillagers(GameTestHelper helper) {
        NightDemonEntity demon = arena(helper, ModEntityTypes.NIGHT_DEMON);
        LivingEntity villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(6, 2, 3));
        helper.succeedWhen(() -> {
            helper.assertTrue(villager.getHealth() < villager.getMaxHealth(), "villager must be attacked");
            demon.discard();
            villager.discard();
        });
    }

    /** Hindi makalakad ang wraith, kaya ungol lang ang makakaabot. */
    private static MaskWraithEntity rootedWraith(GameTestHelper helper) {
        MaskWraithEntity wraith = arena(helper, ModEntityTypes.MASK_WRAITH);
        wraith.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        return wraith;
    }

    @GameTest(maxTicks = 160)
    public void wraithHowlHitsFromAfar(GameTestHelper helper) {
        MaskWraithEntity wraith = rootedWraith(helper);
        LivingEntity golem = golem(helper);
        boolean[] charged = {false};
        helper.onEachTick(() -> charged[0] |= wraith.isCharging());
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 6, "howl must hit, health " + golem.getHealth());
            helper.assertTrue(charged[0], "must charge before the howl");
            wraith.discard();
            golem.discard();
        });
    }

    @GameTest(maxTicks = 160)
    public void wraithHowlStopsAtWalls(GameTestHelper helper) {
        MaskWraithEntity wraith = rootedWraith(helper);
        LivingEntity golem = golem(helper);
        boolean[] charged = {false};
        helper.onEachTick(() -> {
            if (wraith.isCharging() && !charged[0]) {
                charged[0] = true;
                for (BlockPos pos : BlockPos.betweenClosed(3, 2, 1, 3, 5, 6)) {
                    helper.setBlock(pos, Blocks.STONE);
                }
            }
        });
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(charged[0], "must have charged");
            helper.assertValueEqual(golem.getHealth(), golem.getMaxHealth(), "health behind the wall");
            finish(helper, wraith, golem);
        });
    }

    @GameTest(maxTicks = 100)
    public void shinobiHuntsBoth(GameTestHelper helper) {
        ShinobiEntity shinobi = arena(helper, ModEntityTypes.SHINOBI);
        LivingEntity demon = helper.spawnWithNoFreeWill(ModEntityTypes.NIGHT_DEMON, new BlockPos(5, 2, 2));
        LivingEntity wraith = helper.spawnWithNoFreeWill(ModEntityTypes.MASK_WRAITH, new BlockPos(5, 2, 5));
        helper.succeedWhen(() -> {
            helper.assertTrue(shinobi.getTarget() == demon || shinobi.getTarget() == wraith, "must target a monster");
            shinobi.discard();
            demon.discard();
            wraith.discard();
        });
    }

    @GameTest(maxTicks = 20)
    public void monstersSpawnInTheOverworldOnly(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        for (EntityType<?> type : new EntityType<?>[]{ModEntityTypes.NIGHT_DEMON, ModEntityTypes.MASK_WRAITH}) {
            helper.assertTrue(spawnsIn(biomes.getOrThrow(Biomes.PLAINS).value(), type), type + " must spawn in plains");
            helper.assertFalse(spawnsIn(biomes.getOrThrow(Biomes.MUSHROOM_FIELDS).value(), type), type + " in mushroom fields");
            helper.assertFalse(spawnsIn(biomes.getOrThrow(Biomes.NETHER_WASTES).value(), type), type + " in the Nether");
        }
        helper.succeed();
    }

    private static boolean spawnsIn(Biome biome, EntityType<?> type) {
        return biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
                .getMobsToSpawn(MobCategory.MONSTER).unwrap().stream().anyMatch(entry -> entry.value().type() == type);
    }

    @GameTest(maxTicks = 20)
    public void dropsCraftTheGear(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        for (EntityType<?> type : new EntityType<?>[]{ModEntityTypes.NIGHT_DEMON, ModEntityTypes.MASK_WRAITH,
                ModEntityTypes.STONEHIDE_TITAN}) {
            LootTable table = server.reloadableRegistries().getLootTable(type.getDefaultLootTable().orElseThrow());
            helper.assertTrue(table != LootTable.EMPTY, type + " must have drops");
        }
        for (String item : new String[]{"hanamai_blade", "flame_fang", "crescent_reaver", "vertical_gear"}) {
            helper.assertTrue(server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Animecraft.id(item)))
                    .isPresent(), item + " must have a recipe");
        }
        helper.succeed();
    }
}
