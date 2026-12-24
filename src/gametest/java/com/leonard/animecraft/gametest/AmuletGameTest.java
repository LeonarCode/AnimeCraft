package com.leonard.animecraft.gametest;

import com.leonard.animecraft.entity.MagicElement;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.entity.ShadowCloneEntity;
import com.leonard.animecraft.item.AmuletItem;
import com.leonard.animecraft.item.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** Mga amulet: salamangka ng Guild Mage sa kamay ng player. */
public class AmuletGameTest {
    private static ServerPlayer player(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 7, 7)) {
            boolean edge = pos.getX() == 0 || pos.getX() == 7 || pos.getZ() == 0 || pos.getZ() == 7 || pos.getY() == 1 || pos.getY() == 7;
            helper.setBlock(pos, edge ? Blocks.STONE : Blocks.AIR);
        }
        ServerPlayer player = ShinobiGameTest.player(helper, GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 3.5));
        player.setPos(pos.x, pos.y, pos.z);
        helper.onEachTick(player::doTick); // walang koneksiyon ang test player na magpapatakbo nito
        return player;
    }

    private static void aim(ServerPlayer player, Vec3 at) {
        Vec3 look = at.subtract(player.getEyePosition());
        player.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        player.setXRot((float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
    }

    private static void press(GameTestHelper helper, ServerPlayer player) {
        player.gameMode.useItem(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
    }

    private static float lost(Mob mob) {
        return mob.getMaxHealth() - mob.getHealth();
    }

    private static Item amulet(MagicElement element) {
        return ModItems.AMULETS.stream().filter(item -> ((AmuletItem) item).element == element).findFirst().orElseThrow();
    }

    private static void hold(ServerPlayer player, MagicElement element) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(amulet(element)));
    }

    @GameTest(maxTicks = 330)
    public void everyAmuletHurtsWhatItIsAimedAt(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 3));
        MagicElement[] elements = MagicElement.values();
        for (int i = 0; i < elements.length; i++) {
            MagicElement element = elements[i];
            helper.runAfterDelay(5 + i * 50, () -> {
                golem.clearFire(); // tira ng naunang elemento
                golem.setTicksFrozen(0);
                golem.setHealth(golem.getMaxHealth());
                hold(player, element);
                aim(player, golem.getBoundingBox().getCenter());
                press(helper, player);
                player.releaseUsingItem();
            });
            helper.runAfterDelay(45 + i * 50, () ->
                    helper.assertTrue(lost(golem) >= element.damage && lost(golem) <= element.damage + (element == MagicElement.FIRE || element == MagicElement.ICE ? 4 : 0),
                            element + " damage " + lost(golem))); // may dagdag na sunog o lamig
        }
        helper.runAfterDelay(5 + elements.length * 50, () -> {
            helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health of the caster");
            ShinobiGameTest.finish(helper, player, golem);
        });
    }

    /** Dakilang salamangka: mas masakit at mas malawak; hindi dapat umabot doon ang mabilis na bira. */
    @GameTest(maxTicks = 160)
    public void holdingCastsAGreatSpell(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 2));
        Mob aside = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 5)); // hindi nakadikit sa pader
        helper.runAfterDelay(5, () -> {
            hold(player, MagicElement.EARTH);
            aim(player, golem.getBoundingBox().getCenter());
            press(helper, player);
            player.releaseUsingItem();
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "control: quick spell");
            helper.assertValueEqual(aside.getHealth(), aside.getMaxHealth(), "bystander after the quick spell");
            golem.setHealth(golem.getMaxHealth());
            aim(player, golem.getBoundingBox().getCenter());
            press(helper, player);
        });
        helper.runAfterDelay(40 + AmuletItem.GREAT_TICKS + 5, () -> {
            helper.assertTrue(player.isUsingItem(), "must still be charging");
            player.releaseUsingItem();
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(golem.getHealth() <= golem.getMaxHealth() - 17, "great damage, health " + golem.getHealth());
            helper.assertTrue(aside.getHealth() < aside.getMaxHealth(), "must reach further");
            ShinobiGameTest.finish(helper, player, golem, aside);
        });
    }

    @GameTest(maxTicks = 80)
    public void magicSparesPetsAndClones(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 3));
        Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(5, 2, 2));
        wolf.tame(player);
        ShadowCloneEntity clone = helper.spawnWithNoFreeWill(ModEntityTypes.SHADOW_CLONE, new BlockPos(5, 2, 4));
        clone.setOwner(player);
        helper.runAfterDelay(5, () -> {
            hold(player, MagicElement.FIRE);
            aim(player, golem.getBoundingBox().getCenter());
            press(helper, player);
            player.releaseUsingItem();
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "control: golem must be hurt");
            helper.assertValueEqual(wolf.getHealth(), wolf.getMaxHealth(), "wolf health");
            helper.assertFalse(wolf.isOnFire(), "wolf must not burn");
            helper.assertValueEqual(clone.getHealth(), clone.getMaxHealth(), "clone health");
            ShinobiGameTest.finish(helper, player, golem, wolf, clone);
        });
    }

    /** Walang tinatamaang mob ang tingin: sa lupang tinuturo pa rin lilitaw ang sibat. */
    @GameTest(maxTicks = 60)
    public void earthRisesWhereYouPoint(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, new BlockPos(5, 2, 3));
        helper.runAfterDelay(5, () -> {
            hold(player, MagicElement.EARTH);
            aim(player, helper.absoluteVec(new Vec3(4.4, 2, 2)));
            press(helper, player);
            player.releaseUsingItem();
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "must rise from the ground");
            ShinobiGameTest.finish(helper, player, golem);
        });
    }

    @GameTest(maxTicks = 60)
    public void amuletsShareOneCooldown(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        helper.runAfterDelay(5, () -> {
            hold(player, MagicElement.WIND);
            press(helper, player);
            player.releaseUsingItem();
            hold(player, MagicElement.WATER);
            press(helper, player);
            helper.assertFalse(player.isUsingItem(), "another amulet must rest too");
        });
        helper.runAfterDelay(35, () -> {
            press(helper, player);
            helper.assertTrue(player.isUsingItem(), "must be ready again");
            ShinobiGameTest.finish(helper, player);
        });
    }

    @GameTest(maxTicks = 220)
    public void heldAmuletBlessesItsOwner(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        Map<MagicElement, Holder<MobEffect>> blessings = Map.of(MagicElement.FIRE, MobEffects.FIRE_RESISTANCE,
                MagicElement.ICE, MobEffects.RESISTANCE, MagicElement.WIND, MobEffects.JUMP_BOOST,
                MagicElement.WATER, MobEffects.WATER_BREATHING, MagicElement.EARTH, MobEffects.HASTE, MagicElement.LIGHTNING, MobEffects.SPEED);
        MagicElement[] elements = MagicElement.values();
        for (int i = 0; i < elements.length; i++) {
            MagicElement element = elements[i];
            helper.runAfterDelay(5 + i * 30, () -> {
                player.removeAllEffects();
                player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(amulet(element)));
            });
            helper.runAfterDelay(30 + i * 30, () -> helper.assertTrue(player.hasEffect(blessings.get(element)), element + " blessing"));
        }
        helper.runAfterDelay(10 + elements.length * 30, () -> {
            helper.assertTrue(player.getActiveEffects().size() == 1, "one blessing at a time " + player.getActiveEffects());
            ShinobiGameTest.finish(helper, player);
        });
    }

    @GameTest(maxTicks = 20)
    public void everyAmuletHasARecipe(GameTestHelper helper) {
        helper.assertValueEqual(ModItems.AMULETS.size(), MagicElement.values().length, "amulets");
        for (Item item : ModItems.AMULETS) {
            helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                    .byKey(ResourceKey.create(Registries.RECIPE, BuiltInRegistries.ITEM.getKey(item))).isPresent(), item + " must have a recipe");
        }
        helper.succeed();
    }
}
