package com.leonard.animecraft.item;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.ModEntityTypes;
import com.leonard.animecraft.jutsu.Jutsu;
import com.leonard.animecraft.jutsu.JutsuItem;
import com.leonard.animecraft.sword.AnimeSwordItem;
import com.leonard.animecraft.sword.SwordStyle;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

import java.util.function.Function;

public final class ModItems {
    public static final Item TWIN_FANG_KUNAI =
            register("twin_fang_kunai", KunaiItem::new, new Item.Properties().attributes(ItemAttributeModifiers.builder()
                    .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 4,
                            AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                    .build()));
    public static final Item VERTICAL_GEAR =
            register("vertical_gear", Item::new, new Item.Properties().stacksTo(1)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST)
                            .setEquipSound(SoundEvents.ARMOR_EQUIP_CHAIN)
                            .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Animecraft.id("vertical_gear")))
                            .setDamageOnHurt(false)
                            .build()));
    public static final Item ODM_BLADE = register("odm_blade", OdmBladeItem::new,
            new Item.Properties().sword(ToolMaterial.IRON, 3.0F, -2.0F).component(DataComponents.UNBREAKABLE, Unit.INSTANCE));

    public static final Item KUSANAGI_BLADE =
            registerSword("kusanagi_blade", SwordStyle.LIGHTNING);
    public static final Item HAGOROMO_BLADE =
            registerSword("hagoromo_blade", SwordStyle.HAGOROMO);
    public static final Item HANAMAI_BLADE =
            registerSword("hanamai_blade", SwordStyle.WATER);
    public static final Item CRESCENT_REAVER =
            registerSword("crescent_reaver", SwordStyle.GETSUGA);
    public static final Item FLAME_FANG =
            registerSword("flame_fang", SwordStyle.FLAME);
    /** Hawak ng Shinobi; kasing-lakas ng iron sword. */
    public static final Item SHINOBI_KATANA =
            register("shinobi_katana", Item::new, new Item.Properties().sword(ToolMaterial.IRON, 3.0F, -2.4F));
    public static final Item SHINOBI_SPAWN_EGG =
            register("shinobi_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.SHINOBI));
    public static final Item NIGHT_DEMON_SPAWN_EGG =
            register("night_demon_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.NIGHT_DEMON));
    public static final Item MASK_WRAITH_SPAWN_EGG =
            register("mask_wraith_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.MASK_WRAITH));
    public static final Item STONEHIDE_TITAN_SPAWN_EGG =
            register("stonehide_titan_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.STONEHIDE_TITAN));
    public static final Item SKY_CORPS_SPAWN_EGG =
            register("sky_corps_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.SKY_CORPS));
    public static final Item GUILD_MAGE_SPAWN_EGG =
            register("guild_mage_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.GUILD_MAGE));
    public static final Item PALE_EMPRESS_SPAWN_EGG =
            register("pale_empress_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntityTypes.PALE_EMPRESS));
    public static final Item DEMON_HORN = register("demon_horn", Item::new, new Item.Properties());
    public static final Item TITAN_CORE = register("titan_core", Item::new, new Item.Properties());
    public static final Item MASK_SHARD = register("mask_shard", Item::new, new Item.Properties());
    public static final Item RASENGAN =
            register("rasengan", properties -> new JutsuItem(Jutsu.RASENGAN, properties), new Item.Properties().stacksTo(1));
    public static final Item CHIDORI =
            register("chidori", properties -> new JutsuItem(Jutsu.CHIDORI, properties), new Item.Properties().stacksTo(1));
    public static final Item CINDERCLAW_GAUNTLETS =
            register("cinderclaw_gauntlets", CinderclawGauntletsItem::new, new Item.Properties().stacksTo(1));
    public static final Item FROSTBIND_GAUNTLETS =
            register("frostbind_gauntlets", FrostbindGauntletsItem::new, new Item.Properties().stacksTo(1));
    public static final Item SHADOWFLAME_BRAND =
            register("shadowflame_brand", ShadowflameBrandItem::new, new Item.Properties().stacksTo(1));
    public static final Item KAMUI_SHARD =
            register("kamui_shard", KamuiItem::new, new Item.Properties().stacksTo(1));
    public static final Item SHADOW_CLONE_SEAL =
            register("shadow_clone_seal", ShadowCloneItem::new, new Item.Properties().stacksTo(1));
    public static final Item SUSANOO_WARD =
            register("susanoo_ward", SusanooItem::new, new Item.Properties().stacksTo(1));
    public static final Item SUSANOO_ARROW_HEAD = register("susanoo_arrow_head", Item::new, new Item.Properties());
    public static final Item MOON_GOD_DREAM =
            register("moon_god_dream", MoonGodDreamItem::new, new Item.Properties().stacksTo(1));
    public static final Item DIVINE_REPULSION =
            register("divine_repulsion", DivineRepulsionItem::new, new Item.Properties().stacksTo(1));
    public static final Item GRAVITY_TOMB =
            register("gravity_tomb", GravityTombItem::new, new Item.Properties().stacksTo(1));
    public static final Item WIND_BLADE_BOMB =
            register("wind_blade_bomb", properties -> new JutsuItem(Jutsu.RASENSHURIKEN, properties), new Item.Properties().stacksTo(16));
    public static final Item TURTLE_WAVE =
            register("turtle_wave", TurtleWaveItem::new, new Item.Properties().stacksTo(1));
    public static final Item SPIRIT_BOMB =
            register("spirit_bomb", SpiritBombItem::new, new Item.Properties().stacksTo(1));

    private ModItems() { }
    /** Kasing-lakas ng netherite sword at hindi nasisira. */
    private static Item registerSword(String name, SwordStyle style) {
        return register(name, properties -> new AnimeSwordItem(style, properties),
                new Item.Properties().sword(ToolMaterial.NETHERITE, 3.0F, -2.4F)
                        .component(DataComponents.UNBREAKABLE, Unit.INSTANCE));
    }
    private static ResourceKey<Item> keyOf(String name) {
        return ResourceKey.create(Registries.ITEM, Animecraft.id(name));
    }
    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties settings) {
        ResourceKey<Item> key = keyOf(name);
        Item item = factory.apply(settings.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }
    public static void initialize() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS).register(tab -> {
            tab.accept(SHINOBI_SPAWN_EGG);
            tab.accept(NIGHT_DEMON_SPAWN_EGG);
            tab.accept(MASK_WRAITH_SPAWN_EGG);
            tab.accept(STONEHIDE_TITAN_SPAWN_EGG);
            tab.accept(SKY_CORPS_SPAWN_EGG);
            tab.accept(GUILD_MAGE_SPAWN_EGG);
            tab.accept(PALE_EMPRESS_SPAWN_EGG);
        });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS)
                .register(tab -> {
                    tab.accept(TWIN_FANG_KUNAI);
                    tab.accept(VERTICAL_GEAR);
                    tab.accept(KUSANAGI_BLADE);
                    tab.accept(HAGOROMO_BLADE);
                    tab.accept(HANAMAI_BLADE);
                    tab.accept(CRESCENT_REAVER);
                    tab.accept(FLAME_FANG);
                    tab.accept(SHINOBI_KATANA);
                    tab.accept(SHINOBI_SPAWN_EGG);
                    tab.accept(NIGHT_DEMON_SPAWN_EGG);
                    tab.accept(MASK_WRAITH_SPAWN_EGG);
                    tab.accept(STONEHIDE_TITAN_SPAWN_EGG);
                    tab.accept(SKY_CORPS_SPAWN_EGG);
                    tab.accept(GUILD_MAGE_SPAWN_EGG);
                    tab.accept(PALE_EMPRESS_SPAWN_EGG);
                    tab.accept(DEMON_HORN);
                    tab.accept(MASK_SHARD);
                    tab.accept(TITAN_CORE);
                    tab.accept(RASENGAN);
                    tab.accept(CHIDORI);
                    tab.accept(CINDERCLAW_GAUNTLETS);
                    tab.accept(FROSTBIND_GAUNTLETS);
                    tab.accept(SHADOWFLAME_BRAND);
                    tab.accept(KAMUI_SHARD);
                    tab.accept(SHADOW_CLONE_SEAL);
                    tab.accept(SUSANOO_WARD);
                    tab.accept(MOON_GOD_DREAM);
                    tab.accept(DIVINE_REPULSION);
                    tab.accept(GRAVITY_TOMB);
                    tab.accept(WIND_BLADE_BOMB);
                    tab.accept(TURTLE_WAVE);
                    tab.accept(SPIRIT_BOMB);
                });
    }
}