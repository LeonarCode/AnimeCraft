package com.leonard.animecraft.entity;

import com.leonard.animecraft.Animecraft;
import com.leonard.animecraft.entity.dragon.DragonHazardEntity;
import com.leonard.animecraft.entity.dragon.EarthDragonEntity;
import com.leonard.animecraft.entity.dragon.ElementalDragonEntity;
import com.leonard.animecraft.entity.dragon.FireDragonEntity;
import com.leonard.animecraft.entity.dragon.IceDragonEntity;
import com.leonard.animecraft.entity.dragon.LightningDragonEntity;
import com.leonard.animecraft.entity.dragon.WaterDragonEntity;
import com.leonard.animecraft.entity.dragon.WindDragonEntity;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

public final class ModEntityTypes {
    public static final ResourceKey<EntityType<?>> KUNAI_ID = create("kunai");

    public static final EntityType<KunaiEntity> KUNAI = register(
            KUNAI_ID,
            EntityType.Builder.<KunaiEntity>of(KunaiEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(4)
                    .updateInterval(10)
    );

    public static final ResourceKey<EntityType<?>> SHADOW_CLONE_ID = create("shadow_clone");

    public static final EntityType<ShadowCloneEntity> SHADOW_CLONE = register(
            SHADOW_CLONE_ID,
            EntityType.Builder.<ShadowCloneEntity>of(ShadowCloneEntity::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f) // kasing-laki ng manlalaro
                    .clientTrackingRange(10)
                    .noSave() // pansamantala lang, hindi dapat maiwan sa save
                    .updateInterval(3)
    );

    public static final ResourceKey<EntityType<?>> SUSANOO_ID = create("susanoo");

    public static final EntityType<SusanooEntity> SUSANOO = register(
            SUSANOO_ID,
            EntityType.Builder.<SusanooEntity>of(SusanooEntity::new, MobCategory.MISC)
                    .sized(0.8f, 2.5f) // hitbox lang ito — yung VISUAL na kalakihan ay sa renderer (scale)
                    .clientTrackingRange(16)
                    .updateInterval(3)
                    .fireImmune()
    );

    public static final ResourceKey<EntityType<?>> SUSANOO_ARROW_ID = create("susanoo_arrow");

    public static final EntityType<SusanooArrowEntity> SUSANOO_ARROW = register(
            SUSANOO_ARROW_ID,
            EntityType.Builder.<SusanooArrowEntity>of(SusanooArrowEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(8)
                    .updateInterval(1)
    );

    public static final ResourceKey<EntityType<?>> WIND_BLADE_BOMB_ID = create("wind_blade_bomb");

    public static final EntityType<WindBladeBombEntity> WIND_BLADE_BOMB = register(
            WIND_BLADE_BOMB_ID,
            EntityType.Builder.<WindBladeBombEntity>of(WindBladeBombEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(8)
                    .updateInterval(5)
    );

    public static final ResourceKey<EntityType<?>> TURTLE_WAVE_ID = create("turtle_wave");

    /** Nakadikit sa caster; bawat tick ang sync para makinis ang paggalaw ng sinag. */
    public static final EntityType<TurtleWaveEntity> TURTLE_WAVE = register(
            TURTLE_WAVE_ID,
            EntityType.Builder.<TurtleWaveEntity>of(TurtleWaveEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(16)
                    .updateInterval(1)
    );

    public static final ResourceKey<EntityType<?>> DUSK_LANCE_ID = create("dusk_lance");

    public static final EntityType<DuskLanceEntity> DUSK_LANCE = register(
            DUSK_LANCE_ID,
            EntityType.Builder.<DuskLanceEntity>of(DuskLanceEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .noSave()
                    .noSummon()
                    .clientTrackingRange(16)
                    .updateInterval(1)
    );

    public static final ResourceKey<EntityType<?>> SPIRIT_BOMB_ID = create("spirit_bomb");

    public static final EntityType<SpiritBombEntity> SPIRIT_BOMB = register(
            SPIRIT_BOMB_ID,
            EntityType.Builder.<SpiritBombEntity>of(SpiritBombEntity::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f) // mas malaki kaysa WindBladeBomb — malaking bola
                    .clientTrackingRange(16)
                    .updateInterval(5)
    );

    public static final ResourceKey<EntityType<?>> SUPERNOVA_ID = create("supernova");

    public static final EntityType<SupernovaEntity> SUPERNOVA = register(
            SUPERNOVA_ID,
            EntityType.Builder.<SupernovaEntity>of(SupernovaEntity::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f)
                    .noSave() // hindi maipagpapatuloy ang kalahating pagsabog
                    .noSummon()
                    .clientTrackingRange(16)
                    .updateInterval(5)
    );

    public static final ResourceKey<EntityType<?>> SHINOBI_ID = create("shinobi");

    public static final EntityType<ShinobiEntity> SHINOBI = register(
            SHINOBI_ID,
            FabricEntityType.Builder.<ShinobiEntity>createMob(ShinobiEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(ShinobiEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ShinobiEntity::canSpawn))
                    .sized(0.6f, 1.95f) // kasing-laki ng villager
                    .clientTrackingRange(10)
    );

    public static final ResourceKey<EntityType<?>> NIGHT_DEMON_ID = create("night_demon");

    public static final EntityType<NightDemonEntity> NIGHT_DEMON = register(
            NIGHT_DEMON_ID,
            FabricEntityType.Builder.<NightDemonEntity>createMob(NightDemonEntity::new, MobCategory.MONSTER,
                            mob -> mob.defaultAttributes(NightDemonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkSurfaceMonstersSpawnRules))
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(8)
    );

    public static final ResourceKey<EntityType<?>> MASK_WRAITH_ID = create("mask_wraith");

    public static final EntityType<MaskWraithEntity> MASK_WRAITH = register(
            MASK_WRAITH_ID,
            FabricEntityType.Builder.<MaskWraithEntity>createMob(MaskWraithEntity::new, MobCategory.MONSTER,
                            mob -> mob.defaultAttributes(MaskWraithEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkSurfaceMonstersSpawnRules))
                    .sized(0.9f, 2.2f)
                    .clientTrackingRange(8)
    );

    public static final ResourceKey<EntityType<?>> STONEHIDE_TITAN_ID = create("stonehide_titan");

    public static final EntityType<StonehideTitanEntity> STONEHIDE_TITAN = register(
            STONEHIDE_TITAN_ID,
            FabricEntityType.Builder.<StonehideTitanEntity>createMob(StonehideTitanEntity::new, MobCategory.MONSTER,
                            mob -> mob.defaultAttributes(StonehideTitanEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StonehideTitanEntity::canSpawn))
                    .sized(2.8f, 8.5f)
                    .clientTrackingRange(16)
    );

    public static final ResourceKey<EntityType<?>> SKY_CORPS_ID = create("sky_corps");

    public static final EntityType<SkyCorpsEntity> SKY_CORPS = register(
            SKY_CORPS_ID,
            FabricEntityType.Builder.<SkyCorpsEntity>createMob(SkyCorpsEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(SkyCorpsEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ShinobiEntity::canSpawn))
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(12)
    );

    public static final ResourceKey<EntityType<?>> GUILD_MAGE_ID = create("guild_mage");

    public static final EntityType<GuildMageEntity> GUILD_MAGE = register(
            GUILD_MAGE_ID,
            FabricEntityType.Builder.<GuildMageEntity>createMob(GuildMageEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(GuildMageEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ShinobiEntity::canSpawn))
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
    );

    public static final ResourceKey<EntityType<?>> PALE_EMPRESS_ID = create("pale_empress");

    public static final EntityType<PaleEmpressEntity> PALE_EMPRESS = register(
            PALE_EMPRESS_ID,
            FabricEntityType.Builder.<PaleEmpressEntity>createMob(PaleEmpressEntity::new, MobCategory.MONSTER,
                            mob -> mob.defaultAttributes(PaleEmpressEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PaleEmpressEntity::canSpawn))
                    .sized(0.7f, 2.2f)
                    .clientTrackingRange(12)
    );

    public static final ResourceKey<EntityType<?>> KAMUI_ID = create("kamui");

    public static final EntityType<KamuiEntity> KAMUI = register(
            KAMUI_ID,
            EntityType.Builder.<KamuiEntity>of(KamuiEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
    );

    public static final ResourceKey<EntityType<?>> SHADOWFLAME_BURST_ID = create("shadowflame_burst");

    public static final EntityType<ShadowflameBurstEntity> SHADOWFLAME_BURST = register(
            SHADOWFLAME_BURST_ID,
            EntityType.Builder.<ShadowflameBurstEntity>of(ShadowflameBurstEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
    );

    public static final ResourceKey<EntityType<?>> GRAVITY_TOMB_ID = create("gravity_tomb");

    public static final EntityType<GravityTombEntity> GRAVITY_TOMB = register(
            GRAVITY_TOMB_ID,
            EntityType.Builder.<GravityTombEntity>of(GravityTombEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
    );

    public static final ResourceKey<EntityType<?>> DIVINE_REPULSION_ID = create("divine_repulsion");

    public static final EntityType<DivineRepulsionEntity> DIVINE_REPULSION = register(
            DIVINE_REPULSION_ID,
            EntityType.Builder.<DivineRepulsionEntity>of(DivineRepulsionEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
    );

    public static final ResourceKey<EntityType<?>> MAGIC_SPELL_ID = create("magic_spell");

    public static final EntityType<MagicSpellEntity> MAGIC_SPELL = register(
            MAGIC_SPELL_ID,
            EntityType.Builder.<MagicSpellEntity>of(MagicSpellEntity::new, MobCategory.MISC)
                    .sized(0.4f, 0.4f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
                    .noSave()
                    .noSummon()
    );

    public static final ResourceKey<EntityType<?>> BLACK_ROD_ID = create("black_rod");

    public static final EntityType<BlackRodEntity> BLACK_ROD = register(
            BLACK_ROD_ID,
            EntityType.Builder.<BlackRodEntity>of(BlackRodEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(8)
                    .updateInterval(2)
    );

    public static final EntityType<TenrootEntity> TENROOT = register(
            create("tenroot"),
            FabricEntityType.Builder.<TenrootEntity>createMob(TenrootEntity::new, MobCategory.MONSTER,
                            mob -> mob.defaultAttributes(TenrootEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, TenrootEntity::canSpawn))
                    .sized(5f, 7f)
                    .fireImmune()
                    .clientTrackingRange(16)
    );

    /** Itim na bomba ng Tenroot at ng Ascended na Pale Empress. */
    public static final EntityType<RootBombEntity> ROOT_BOMB = register(
            create("root_bomb"),
            EntityType.Builder.<RootBombEntity>of(RootBombEntity::new, MobCategory.MISC)
                    .sized(1f, 1f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
    );

    public static final EntityType<FireDragonEntity> FIRE_DRAGON = register(
            create("fire_dragon"),
            FabricEntityType.Builder.<FireDragonEntity>createMob(FireDragonEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(FireDragonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElementalDragonEntity::canSpawn))
                    .sized(3.6f, 3.4f)
                    .fireImmune()
                    .clientTrackingRange(16)
                    .updateInterval(2)
    );

    public static final EntityType<WindDragonEntity> WIND_DRAGON = register(
            create("wind_dragon"),
            FabricEntityType.Builder.<WindDragonEntity>createMob(WindDragonEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(WindDragonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElementalDragonEntity::canSpawn))
                    .sized(3f, 2.6f)
                    .clientTrackingRange(16)
                    .updateInterval(2)
    );

    public static final EntityType<WaterDragonEntity> WATER_DRAGON = register(
            create("water_dragon"),
            FabricEntityType.Builder.<WaterDragonEntity>createMob(WaterDragonEntity::new, MobCategory.WATER_CREATURE,
                            mob -> mob.defaultAttributes(WaterDragonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.IN_WATER,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WaterDragonEntity::canSpawnInOcean))
                    .sized(2.8f, 2f)
                    .clientTrackingRange(16)
                    .updateInterval(2)
    );

    public static final EntityType<EarthDragonEntity> EARTH_DRAGON = register(
            create("earth_dragon"),
            FabricEntityType.Builder.<EarthDragonEntity>createMob(EarthDragonEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(EarthDragonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElementalDragonEntity::canSpawn))
                    .sized(4f, 3.2f)
                    .clientTrackingRange(16)
                    .updateInterval(2)
    );

    public static final EntityType<IceDragonEntity> ICE_DRAGON = register(
            create("ice_dragon"),
            FabricEntityType.Builder.<IceDragonEntity>createMob(IceDragonEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(IceDragonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElementalDragonEntity::canSpawn))
                    .sized(3.6f, 3.4f)
                    .clientTrackingRange(16)
                    .updateInterval(2)
    );

    public static final EntityType<LightningDragonEntity> LIGHTNING_DRAGON = register(
            create("lightning_dragon"),
            FabricEntityType.Builder.<LightningDragonEntity>createMob(LightningDragonEntity::new, MobCategory.CREATURE,
                            mob -> mob.defaultAttributes(LightningDragonEntity::createAttributes)
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ElementalDragonEntity::canSpawn))
                    .sized(3f, 2.8f)
                    .clientTrackingRange(16)
                    .updateInterval(1)
    );

    /** Ipo-ipo, batong tulis, yelo at kidlat ng mga dragon. */
    public static final EntityType<DragonHazardEntity> DRAGON_HAZARD = register(
            create("dragon_hazard"),
            EntityType.Builder.<DragonHazardEntity>of(DragonHazardEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f)
                    .clientTrackingRange(12)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
    );

    /** Slime ng bawat elemento; kasukat ng vanilla slime. */
    public static final Map<MagicElement, EntityType<ElementalSlimeEntity>> SLIMES = new EnumMap<>(MagicElement.class);

    static {
        for (MagicElement element : MagicElement.values()) {
            EntityType.Builder<ElementalSlimeEntity> builder = FabricEntityType.Builder.<ElementalSlimeEntity>createMob(
                            (type, level) -> new ElementalSlimeEntity(type, level, element), MobCategory.MONSTER,
                            mob -> mob.defaultAttributes(() -> ElementalSlimeEntity.createAttributes(element))
                                    .spawnPlacement(SpawnPlacementTypes.ON_GROUND,
                                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkSurfaceMonstersSpawnRules))
                    .sized(0.52f, 0.52f)
                    .eyeHeight(0.325f)
                    .spawnDimensionsScale(4)
                    .clientTrackingRange(10);
            SLIMES.put(element, register(create(element.name().toLowerCase(Locale.ROOT) + "_slime"),
                    element == MagicElement.FIRE ? builder.fireImmune() : builder));
        }
    }

    private ModEntityTypes() {
    }

    private static ResourceKey<EntityType<?>> create(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Animecraft.id(name));
    }

    private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> builder) {
        EntityType<T> type = builder.build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
    }

    private static void addSlime(MagicElement element, Predicate<BiomeSelectionContext> biomes) {
        BiomeModifications.addSpawn(biomes, MobCategory.MONSTER, SLIMES.get(element), 20, 1, 2);
    }

    public static void initialize() {
        // Bihira at mag-isa o dalawa lang, kahit araw o gabi.
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_TAIGA))
                        .or(BiomeSelectors.tag(BiomeTags.IS_JUNGLE))
                        .or(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.CHERRY_GROVE)),
                MobCategory.CREATURE, SHINOBI, 3, 1, 2);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_TAIGA))
                        .or(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.CHERRY_GROVE)),
                MobCategory.CREATURE, GUILD_MAGE, 3, 1, 2);
        // Sa mga biome lang na may zombie, sa ibabaw at sa dilim; mas bihira kaysa zombie (95).
        var zombieBiomes = BiomeSelectors.tag(BiomeTags.IS_OVERWORLD).and(BiomeSelectors.spawnsOneOf(EntityTypes.ZOMBIE));
        BiomeModifications.addSpawn(zombieBiomes, MobCategory.MONSTER, NIGHT_DEMON, 30, 1, 2);
        BiomeModifications.addSpawn(zombieBiomes, MobCategory.MONSTER, MASK_WRAITH, 20, 1, 1);
        BiomeModifications.addSpawn(zombieBiomes, MobCategory.MONSTER, STONEHIDE_TITAN, 5, 1, 1);
        BiomeModifications.addSpawn(zombieBiomes, MobCategory.MONSTER, PALE_EMPRESS, 4, 1, 1);
        BiomeModifications.addSpawn(zombieBiomes.and(BiomeSelectors.tag(BiomeTags.IS_FOREST)), MobCategory.MONSTER, TENROOT, 2, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.SAVANNA,
                        Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.TAIGA, Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_FOREST),
                MobCategory.CREATURE, SKY_CORPS, 3, 2, 3);
        // Mga dragon: tig-iisa, at nakasalalay sa elemento ang tirahan.
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_BADLANDS).or(BiomeSelectors.includeByKey(Biomes.SAVANNA, Biomes.DESERT)),
                MobCategory.CREATURE, FIRE_DRAGON, 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST,
                Biomes.MEADOW, Biomes.CHERRY_GROVE), MobCategory.CREATURE, WIND_DRAGON, 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTags.IS_OCEAN), MobCategory.WATER_CREATURE, WATER_DRAGON, 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST, Biomes.TAIGA),
                MobCategory.CREATURE, EARTH_DRAGON, 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.SNOWY_SLOPES, Biomes.FROZEN_PEAKS),
                MobCategory.CREATURE, ICE_DRAGON, 1, 1, 1);
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.WINDSWEPT_SAVANNA, Biomes.SAVANNA_PLATEAU, Biomes.STONY_PEAKS, Biomes.JAGGED_PEAKS),
                MobCategory.CREATURE, LIGHTNING_DRAGON, 1, 1, 1);
        // Mga elemental slime: sa dilim, at mas bihira kaysa zombie (95).
        addSlime(MagicElement.FIRE, BiomeSelectors.tag(BiomeTags.IS_BADLANDS)
                .or(BiomeSelectors.includeByKey(Biomes.DESERT, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU)));
        addSlime(MagicElement.ICE, BiomeSelectors.includeByKey(Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.SNOWY_TAIGA,
                Biomes.SNOWY_SLOPES, Biomes.FROZEN_PEAKS, Biomes.GROVE));
        addSlime(MagicElement.WIND, BiomeSelectors.includeByKey(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS,
                Biomes.WINDSWEPT_FOREST, Biomes.MEADOW));
        addSlime(MagicElement.WATER, BiomeSelectors.includeByKey(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.BEACH, Biomes.RIVER));
        addSlime(MagicElement.EARTH, BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.FOREST,
                Biomes.FLOWER_FOREST, Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.DARK_FOREST));
        addSlime(MagicElement.LIGHTNING, BiomeSelectors.includeByKey(Biomes.STONY_PEAKS, Biomes.JAGGED_PEAKS));
        // Pag-reference lang sa class na ito, nagre-run na ang static fields sa itaas.
    }
}