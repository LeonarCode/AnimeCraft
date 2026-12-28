package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.ElementalSlimeEntity;
import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.item.AmuletItem;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/** Mga slime na may elemento. */
public class SlimeGameTest {
    private static void box(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 7, 7)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7 || pos.getY() == 1 || pos.getY() == 7;
            helper.setBlock(pos, edge ? Blocks.STONE : Blocks.AIR);
        }
    }

    private static ElementalSlimeEntity slime(GameTestHelper helper, MagicElement element, int size, BlockPos pos) {
        ElementalSlimeEntity slime = helper.spawn(ModEntityTypes.SLIMES.get(element), pos);
        slime.setSize(size, true);
        return slime;
    }

    private static ServerPlayer player(GameTestHelper helper, Vec3 at) {
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(at);
        player.setPos(pos.x, pos.y, pos.z);
        return player;
    }

    /** Isang dikit ng slime sa player; ibinabalik ang nabawas na buhay. */
    private static float touch(ElementalSlimeEntity slime, ServerPlayer player) {
        float before = player.getHealth();
        slime.playerTouch(player);
        return before - player.getHealth();
    }

    private static void touched(GameTestHelper helper, MagicElement element, java.util.function.BiConsumer<ElementalSlimeEntity, ServerPlayer> check) {
        box(helper);
        ServerPlayer player = player(helper, new Vec3(3.5, 2, 3.5));
        ElementalSlimeEntity slime = slime(helper, element, 2, new BlockPos(2, 2, 3));
        slime.setPos(player.position().subtract(0.7, 0, 0));
        player.setDeltaMovement(Vec3.ZERO);
        helper.assertTrue(touch(slime, player) > 0, element + " must hurt");
        check.accept(slime, player);
        ShinobiGameTest.finish(helper, player, slime);
    }

    @GameTest(maxTicks = 20)
    public void fireSlimeIgnites(GameTestHelper helper) {
        touched(helper, MagicElement.FIRE, (slime, player) -> helper.assertTrue(player.getRemainingFireTicks() > 0, "must burn"));
    }

    @GameTest(maxTicks = 20)
    public void iceSlimeFreezes(GameTestHelper helper) {
        touched(helper, MagicElement.ICE, (slime, player) -> {
            helper.assertTrue(player.hasEffect(MobEffects.SLOWNESS), "must be slowed");
            helper.assertTrue(player.isFullyFrozen(), "must be frozen");
        });
    }

    @GameTest(maxTicks = 20)
    public void windSlimeLaunches(GameTestHelper helper) {
        touched(helper, MagicElement.WIND, (slime, player) ->
                helper.assertTrue(player.getDeltaMovement().y > 0.45, "must fly up, " + player.getDeltaMovement()));
    }

    @GameTest(maxTicks = 20)
    public void waterSlimePushesAway(GameTestHelper helper) {
        touched(helper, MagicElement.WATER, (slime, player) ->
                helper.assertTrue(player.getDeltaMovement().x > 0.6, "must be pushed away, " + player.getDeltaMovement()));
    }

    @GameTest(maxTicks = 20)
    public void earthSlimeIsToughHeavyAndSlow(GameTestHelper helper) {
        box(helper);
        ElementalSlimeEntity earth = slime(helper, MagicElement.EARTH, 4, new BlockPos(3, 2, 3));
        Slime plain = helper.spawn(EntityTypes.SLIME, new BlockPos(3, 2, 3));
        plain.setSize(4, true);
        helper.assertValueEqual(earth.getHealth(), plain.getMaxHealth() * 1.5F, "health");
        helper.assertTrue(earth.getAttributeValue(Attributes.ATTACK_DAMAGE) > plain.getAttributeValue(Attributes.ATTACK_DAMAGE), "damage");
        helper.assertTrue(earth.getAttributeValue(Attributes.MOVEMENT_SPEED) < plain.getAttributeValue(Attributes.MOVEMENT_SPEED), "speed");
        ShinobiGameTest.finish(helper, null, earth, plain);
    }

    /** Tatalon ang kidlat sa katabi, pero hindi sa ibang halimaw. */
    @GameTest(maxTicks = 20)
    public void lightningArcsPastMonsters(GameTestHelper helper) {
        box(helper);
        ServerPlayer player = player(helper, new Vec3(3.5, 2, 3.5));
        ElementalSlimeEntity slime = slime(helper, MagicElement.LIGHTNING, 2, new BlockPos(2, 2, 3));
        slime.setPos(player.position().subtract(0.7, 0, 0));
        LivingEntity zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(4, 2, 3));
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 5));
        helper.assertTrue(touch(slime, player) > 0, "must hurt the player");
        helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "must arc to the golem");
        helper.assertValueEqual(zombie.getHealth(), zombie.getMaxHealth(), "zombie health");
        ShinobiGameTest.finish(helper, player, slime, zombie, golem);
    }

    /** Walang elemento kapag walang tama: kaka-tama lang, o maliit na slime. */
    @GameTest(maxTicks = 20)
    public void noEffectWithoutDamage(GameTestHelper helper) {
        box(helper);
        ServerPlayer player = player(helper, new Vec3(3.5, 2, 3.5));
        ElementalSlimeEntity fire = slime(helper, MagicElement.FIRE, 1, new BlockPos(2, 2, 3));
        fire.setPos(player.position().subtract(0.5, 0, 0));
        helper.assertValueEqual(touch(fire, player), 0F, "damage of a tiny slime");
        helper.assertFalse(player.getRemainingFireTicks() > 0, "tiny slime must not ignite");
        fire.setSize(2, true);
        helper.assertTrue(touch(fire, player) > 0, "control: must hurt");
        player.clearFire();
        helper.assertValueEqual(touch(fire, player), 0F, "damage while invulnerable");
        helper.assertFalse(player.getRemainingFireTicks() > 0, "must not ignite without damage");
        ShinobiGameTest.finish(helper, player, fire);
    }

    @GameTest(maxTicks = 80)
    public void slimesSplitIntoTheSameElement(GameTestHelper helper) {
        box(helper);
        ElementalSlimeEntity slime = slime(helper, MagicElement.ICE, 2, new BlockPos(3, 2, 3));
        slime.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
        AABB area = AABB.ofSize(helper.absoluteVec(new Vec3(4, 4, 4)), 7, 7, 7);
        helper.succeedWhen(() -> {
            List<Slime> pieces = helper.getLevel().getEntitiesOfClass(Slime.class, area, Slime::isAlive);
            helper.assertTrue(pieces.size() >= 2, "must split, found " + pieces.size());
            for (Slime piece : pieces) {
                helper.assertTrue(piece instanceof ElementalSlimeEntity ice && ice.element() == MagicElement.ICE, "must stay ice");
                helper.assertValueEqual(piece.getSize(), 1, "size");
            }
            pieces.forEach(Slime::discard);
        });
    }

    @GameTest(maxTicks = 20)
    public void elementsAreImmuneToThemselves(GameTestHelper helper) {
        box(helper);
        var level = helper.getLevel();
        ElementalSlimeEntity fire = slime(helper, MagicElement.FIRE, 2, new BlockPos(2, 2, 2));
        ElementalSlimeEntity ice = slime(helper, MagicElement.ICE, 2, new BlockPos(5, 2, 2));
        ElementalSlimeEntity wind = slime(helper, MagicElement.WIND, 2, new BlockPos(2, 2, 5));
        ElementalSlimeEntity water = slime(helper, MagicElement.WATER, 2, new BlockPos(5, 2, 5));
        helper.assertFalse(fire.hurtServer(level, level.damageSources().lava(), 4), "fire slime in lava");
        helper.assertFalse(ice.canFreeze(), "ice slime must not freeze");
        wind.causeFallDamage(20, 1, level.damageSources().fall());
        helper.assertValueEqual(wind.getHealth(), wind.getMaxHealth(), "wind slime after a fall");
        helper.assertTrue(water.canBreatheUnderwater(), "water slime must breathe underwater");
        ShinobiGameTest.finish(helper, null, fire, ice, wind, water);
    }

    @GameTest(maxTicks = 20)
    public void windSlimeJumpsHigher(GameTestHelper helper) {
        box(helper);
        ElementalSlimeEntity wind = slime(helper, MagicElement.WIND, 1, new BlockPos(2, 2, 2));
        ElementalSlimeEntity fire = slime(helper, MagicElement.FIRE, 1, new BlockPos(5, 2, 5));
        wind.jumpFromGround();
        fire.jumpFromGround();
        helper.assertTrue(wind.getDeltaMovement().y > fire.getDeltaMovement().y * 1.3, "must jump higher");
        ShinobiGameTest.finish(helper, null, wind, fire);
    }

    @GameTest(maxTicks = 40)
    public void waterSlimeIsFastInWater(GameTestHelper helper) {
        box(helper);
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 6, 4, 6)) {
            helper.setBlock(pos, Blocks.WATER);
        }
        ElementalSlimeEntity water = helper.spawnWithNoFreeWill(ModEntityTypes.SLIMES.get(MagicElement.WATER), new BlockPos(2, 3, 1));
        ElementalSlimeEntity wind = helper.spawnWithNoFreeWill(ModEntityTypes.SLIMES.get(MagicElement.WIND), new BlockPos(5, 3, 1));
        water.setSize(1, true);
        wind.setSize(1, true);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(water.isInWater() && wind.isInWater(), "must both be in water");
            double fast = swim(water);
            double slow = swim(wind);
            helper.assertTrue(slow > 0.05 && fast > slow * 1.5, "swam " + fast + " against " + slow);
            ShinobiGameTest.finish(helper, null, water, wind);
        });
    }

    private static double swim(ElementalSlimeEntity slime) {
        Vec3 from = slime.position();
        slime.setNoAi(false);
        slime.setYRot(0);
        slime.setSpeed((float) slime.getAttributeValue(Attributes.MOVEMENT_SPEED));
        for (int i = 0; i < 10; i++) {
            slime.travel(new Vec3(0, 0, 1));
        }
        return slime.position().subtract(from).horizontalDistance();
    }

    @GameTest(maxTicks = 20)
    public void eachElementHasItsOwnBiomes(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        Map<MagicElement, ResourceKey<Biome>> homes = Map.of(MagicElement.FIRE, Biomes.DESERT, MagicElement.ICE, Biomes.SNOWY_PLAINS,
                MagicElement.WIND, Biomes.MEADOW, MagicElement.WATER, Biomes.SWAMP, MagicElement.EARTH, Biomes.PLAINS,
                MagicElement.LIGHTNING, Biomes.STONY_PEAKS);
        for (MagicElement element : MagicElement.values()) {
            homes.forEach((other, biome) -> helper.assertValueEqual(spawnsIn(biomes.getOrThrow(biome).value(),
                    ModEntityTypes.SLIMES.get(element)), element == other, element + " in " + biome.identifier()));
            helper.assertFalse(spawnsIn(biomes.getOrThrow(Biomes.NETHER_WASTES).value(), ModEntityTypes.SLIMES.get(element)), "Nether");
        }
        helper.succeed();
    }

    private static boolean spawnsIn(Biome biome, EntityType<?> type) {
        return biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
                .getMobsToSpawn(MobCategory.MONSTER).unwrap().stream().anyMatch(entry -> entry.value().type() == type);
    }

    /** Maliliit lang ang may hulog; sapat na dami para lumabas ang bihirang jelly. */
    @GameTest(maxTicks = 60)
    public void onlyTinySlimesDropJelly(GameTestHelper helper) {
        box(helper);
        ServerPlayer player = player(helper, new Vec3(1.5, 2, 1.5));
        var level = helper.getLevel();
        for (MagicElement element : MagicElement.values()) {
            for (int i = 0; i < 120; i++) {
                slime(helper, element, 1, new BlockPos(4, 3, 4)).hurtServer(level, level.damageSources().playerAttack(player), 1000);
            }
        }
        AABB area = AABB.ofSize(helper.absoluteVec(new Vec3(4, 4, 4)), 8, 8, 8);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, area);
        for (MagicElement element : MagicElement.values()) {
            int jellies = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(ModItems.JELLIES.get(element))).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(jellies > 0 && jellies < 60, element + " jellies from 120 slimes: " + jellies);
        }
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.SLIME_BALL)), "must drop slimeballs");
        drops.forEach(ItemEntity::discard);
        ElementalSlimeEntity big = slime(helper, MagicElement.FIRE, 2, new BlockPos(4, 3, 4));
        big.hurtServer(level, level.damageSources().playerAttack(player), 1000);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "bigger slimes must not drop");
        level.getEntitiesOfClass(Slime.class, area).forEach(Slime::discard);
        ShinobiGameTest.finish(helper, player);
    }

    @GameTest(maxTicks = 20)
    public void jellyAndOldIngredientBothMakeAmulets(GameTestHelper helper) {
        Map<MagicElement, Item> old = Map.of(MagicElement.FIRE, Items.BLAZE_ROD, MagicElement.ICE, Items.BLUE_ICE, MagicElement.WIND, Items.BREEZE_ROD,
                MagicElement.WATER, Items.NAUTILUS_SHELL, MagicElement.EARTH, Items.EMERALD, MagicElement.LIGHTNING, Items.AMETHYST_SHARD);
        for (Item amulet : ModItems.AMULETS) {
            MagicElement element = ((AmuletItem) amulet).element;
            CraftingRecipe recipe = (CraftingRecipe) helper.getLevel().getServer().getRecipeManager()
                    .byKey(ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(amulet))).orElseThrow().value();
            for (MagicElement other : MagicElement.values()) {
                helper.assertValueEqual(recipe.matches(grid(ModItems.JELLIES.get(other)), helper.getLevel()), other == element,
                        other + " jelly for the " + element + " amulet");
            }
            helper.assertTrue(recipe.matches(grid(old.get(element)), helper.getLevel()), element + " old ingredient");
        }
        helper.succeed();
    }

    private static CraftingInput grid(Item center) {
        ItemStack string = new ItemStack(Items.STRING);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        return CraftingInput.of(3, 3, List.of(string, gold, string, gold, new ItemStack(center), gold,
                ItemStack.EMPTY, new ItemStack(Items.LAPIS_LAZULI), ItemStack.EMPTY));
    }
}
