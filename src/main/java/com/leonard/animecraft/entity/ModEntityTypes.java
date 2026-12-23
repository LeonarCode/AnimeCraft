package com.leonard.animecraft.entity;

import com.leonard.animecraft.Animecraft;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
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

    public static final ResourceKey<EntityType<?>> SPIRIT_BOMB_ID = create("spirit_bomb");

    public static final EntityType<SpiritBombEntity> SPIRIT_BOMB = register(
            SPIRIT_BOMB_ID,
            EntityType.Builder.<SpiritBombEntity>of(SpiritBombEntity::new, MobCategory.MISC)
                    .sized(0.8f, 0.8f) // mas malaki kaysa WindBladeBomb — malaking bola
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

    private ModEntityTypes() {
    }

    private static ResourceKey<EntityType<?>> create(String name) {
        return ResourceKey.create(Registries.ENTITY_TYPE, Animecraft.id(name));
    }

    private static <T extends Entity> EntityType<T> register(ResourceKey<EntityType<?>> key, EntityType.Builder<T> builder) {
        EntityType<T> type = builder.build(key);
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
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
        BiomeModifications.addSpawn(BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.SAVANNA),
                MobCategory.CREATURE, SKY_CORPS, 3, 2, 3);
        // Pag-reference lang sa class na ito, nagre-run na ang static fields sa itaas.
    }
}