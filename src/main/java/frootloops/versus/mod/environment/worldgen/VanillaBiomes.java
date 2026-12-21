package frootloops.versus.mod.environment.worldgen;

import frootloops.versus.VersusMod;
import net.fabricmc.fabric.api.biome.v1.BiomeModification;
import net.fabricmc.fabric.api.biome.v1.BiomeModificationContext;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.attribute.AmbientMoodSettings;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.modifier.FloatModifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * What the mod changes in eight of vanilla's biomes, in every world type: their colours, climate, spawns and plants.
 * They are the biomes' base, under the mod's other modifications (spawns, river banks), which add to them: Fabric
 * applies a phase's modifications in the order of their ids' paths, and this one's path sorts first.
 *
 * <p>Kept as the biome copies they replace had it (those copies came from an older vanilla): desert, savanna and
 * windswept savanna snow golems don't melt, and the swamp's fires burn out no faster and its water's fog reaches as far
 * as anywhere's.
 */
public final class VanillaBiomes {

    private static final GenerationStep.Decoration VEGETATION = GenerationStep.Decoration.VEGETAL_DECORATION;
    private static final BiomeModification CHANGES = BiomeModifications.create(Identifier.fromNamespaceAndPath(VersusMod.MOD_ID, "0_vanilla_biomes"));

    private VanillaBiomes() {
    }

    public static void register() {
        biome(Biomes.DARK_FOREST, biome -> {
            mood(biome, 4000);
            biome.getEffects().setSkyColor(0x7b97d1);
            biome.getEffects().clearDryFoliageColorOverride();
            biome.getEffects().setFoliageColorOverride(0x6b946e);
            biome.getEffects().setGrassColorOverride(0x61985d);
            biome.getEffects().setGrassColorModifier(BiomeSpecialEffects.GrassColorModifier.NONE);
            features(biome, VEGETATION, "glow_lichen", "dark_forest_vegetation", "forest_flowers", "flower_default", "patch_grass_forest",
                    "brown_mushroom_normal", "red_mushroom_normal", "patch_leaf_litter", "patch_pumpkin", "patch_sugar_cane_dark", "patch_firefly_bush_near_water");
        });
        biome(Biomes.DEEP_DARK, biome -> {
            biome.getEffects().setFogColor(0x232b39);
            biome.getEffects().setSkyColor(0x3b4963);
            biome.getEffects().setWaterColor(0x3762b9);
            climate(biome, 0.9F, 0.3F);
            remove(biome, "ore_dirt", "disk_sand", "disk_clay", "disk_gravel",
                    "patch_tall_grass_2", "trees_plains", "flower_plains", "patch_grass_plain", "patch_pumpkin");
        });
        biome(Biomes.DESERT, biome -> {
            biome.getEffects().setSkyColor(0x79a6ff);
            biome.getAttributes().set(EnvironmentAttributes.SNOW_GOLEM_MELTS, false);
            climate(biome, 1.1F, 0.0F);
            remove(biome, "desert_well", "ore_diamond_medium", "brown_mushroom_normal", "red_mushroom_normal", "patch_pumpkin");
            add(biome, VEGETATION, "players-versus:suspicious_sand", "players-versus:desert_patch_vegetation", "players-versus:desert_packed_mud",
                    "players-versus:desert_packed_mud_ceiling", "players-versus:desert_sediment_layer_1", "players-versus:desert_sediment_layer_2");
            spawns(biome, MobCategory.CREATURE, spawn(EntityTypes.SHEEP, 12, 4), spawn(EntityTypes.PIG, 10, 4), spawn(EntityTypes.CHICKEN, 10, 4),
                    spawn(EntityTypes.COW, 8, 4), spawn(EntityTypes.RABBIT, 4, 2, 3));
            spawns(biome, MobCategory.MONSTER, spawn(EntityTypes.ZOMBIE, 95, 4), spawn(EntityTypes.HUSK, 95, 4), spawn(EntityTypes.ZOMBIE, 95, 4),
                    spawn(EntityTypes.CREEPER, 100, 4), spawn(EntityTypes.SLIME, 100, 4), spawn(EntityTypes.CAVE_SPIDER, 10, 1, 2),
                    spawn(EntityTypes.ENDERMAN, 10, 1, 4), spawn(EntityTypes.WITCH, 5, 1));
        });
        biome(Biomes.MANGROVE_SWAMP, biome -> biome.getEffects().setFoliageColorOverride(0x62a83e));
        biome(Biomes.MUSHROOM_FIELDS, biome -> {
            remove(biome, "brown_mushroom_taiga", "red_mushroom_taiga", "patch_sugar_cane", "patch_firefly_bush_near_water");
            add(biome, VEGETATION, "players-versus:mushroom_fields_brown_mushrooms", "players-versus:mushroom_fields_red_mushrooms");
        });
        biome(Biomes.SAVANNA, biome -> {
            biome.getAttributes().set(EnvironmentAttributes.SNOW_GOLEM_MELTS, false);
            climate(biome, 1.5F, 0.3F);
            features(biome, VEGETATION, "glow_lichen", "players-versus:trees_savanna", "players-versus:flowers_savanna", "patch_grass_savanna",
                    "patch_sugar_cane_savanna", "patch_pumpkin");
            spawns(biome, MobCategory.MONSTER, spawn(EntityTypes.SPIDER, 100, 4), spawn(EntityTypes.ZOMBIE, 95, 4), spawn(EntityTypes.ZOMBIE_VILLAGER, 5, 1),
                    spawn(EntityTypes.SKELETON, 100, 4), spawn(EntityTypes.CREEPER, 100, 4), spawn(EntityTypes.SLIME, 100, 4), spawn(EntityTypes.ENDERMAN, 10, 1, 4));
        });
        biome(Biomes.SWAMP, biome -> {
            mood(biome, 5000);
            biome.getAttributes().set(EnvironmentAttributes.INCREASED_FIRE_BURNOUT, false);
            biome.getEffects().setWaterFogColor(0x192e21);
            biome.getAttributes().setModifier(EnvironmentAttributes.WATER_FOG_END_DISTANCE, FloatModifier.MULTIPLY, 1.0F);
            biome.getEffects().setFoliageColorOverride(0x61af4b);
            biome.getEffects().setGrassColorOverride(0x76923a);
            biome.getEffects().setGrassColorModifier(BiomeSpecialEffects.GrassColorModifier.NONE);
            biome.getEffects().setWaterColor(0x3c908e);
            features(biome, VEGETATION, "players-versus:marsh", "glow_lichen", "players-versus:trees_swamp", "players-versus:waterlogged_leaves",
                    "players-versus:marsh_tall_grass", "players-versus:marsh_reeds", "players-versus:marsh_flowers", "flower_swamp", "patch_grass_normal",
                    "patch_dead_bush", "patch_waterlily", "brown_mushroom_swamp", "red_mushroom_swamp", "brown_mushroom_normal", "red_mushroom_normal",
                    "patch_sugar_cane_swamp", "patch_pumpkin", "patch_firefly_bush_swamp", "patch_firefly_bush_near_water_swamp", "seagrass_swamp");
            spawns(biome, MobCategory.CREATURE, spawn(EntityTypes.PIG, 10, 4), spawn(EntityTypes.CHICKEN, 10, 4), spawn(EntityTypes.FROG, 10, 2, 5));
            spawns(biome, MobCategory.MONSTER, spawn(EntityTypes.SPIDER, 100, 4), spawn(EntityTypes.ZOMBIE, 95, 4), spawn(EntityTypes.ZOMBIE_VILLAGER, 5, 1),
                    spawn(EntityTypes.SKELETON, 70, 4), spawn(EntityTypes.CREEPER, 100, 4), spawn(EntityTypes.SLIME, 100, 4), spawn(EntityTypes.ENDERMAN, 5, 1, 4),
                    spawn(EntityTypes.WITCH, 10, 1), spawn(EntityTypes.SLIME, 1, 1), spawn(EntityTypes.BOGGED, 30, 4));
        });
        biome(Biomes.WINDSWEPT_SAVANNA, biome -> {
            biome.getAttributes().set(EnvironmentAttributes.SNOW_GOLEM_MELTS, false);
            climate(biome, 0.4F, 0.3F);
            features(biome, VEGETATION, "glow_lichen", "trees_windswept_savanna", "players-versus:flowers_savanna", "patch_grass_normal",
                    "patch_sugar_cane_savanna", "patch_pumpkin");
            spawns(biome, MobCategory.CREATURE, spawn(EntityTypes.PIG, 10, 4), spawn(EntityTypes.COW, 8, 4), spawn(EntityTypes.HORSE, 1, 2, 6),
                    spawn(EntityTypes.DONKEY, 1, 1), spawn(EntityTypes.ARMADILLO, 10, 2, 3));
            spawns(biome, MobCategory.MONSTER, spawn(EntityTypes.SPIDER, 100, 4), spawn(EntityTypes.ZOMBIE, 95, 4), spawn(EntityTypes.SKELETON, 100, 4),
                    spawn(EntityTypes.CREEPER, 100, 4), spawn(EntityTypes.SLIME, 100, 4), spawn(EntityTypes.ENDERMAN, 10, 1, 4));
        });
    }

    private static void biome(ResourceKey<Biome> key, Consumer<BiomeModificationContext> change) {
        CHANGES.add(ModificationPhase.ADDITIONS, BiomeSelectors.includeByKey(key), change);
    }

    /** The cave's mood sound, this often (the overworld's comes every 6000 ticks). */
    private static void mood(BiomeModificationContext biome, int ticks) {
        biome.getAttributes().set(EnvironmentAttributes.AMBIENT_SOUNDS,
                new AmbientSounds(Optional.empty(), Optional.of(new AmbientMoodSettings(SoundEvents.AMBIENT_CAVE, ticks, 8, 2.0)), List.of()));
    }

    private static void climate(BiomeModificationContext biome, float temperature, float downfall) {
        biome.getWeather().setTemperature(temperature);
        biome.getWeather().setDownfall(downfall);
    }

    /** A generation step's features, exactly these in this order (Fabric adds only at the end: all go, and come back in order). */
    private static void features(BiomeModificationContext biome, GenerationStep.Decoration step, String... features) {
        for (Holder<PlacedFeature> feature : List.copyOf(biome.getGenerationSettings().getFeatures(step))) {
            biome.getGenerationSettings().removeFeature(step, feature.unwrapKey().orElseThrow());
        }
        add(biome, step, features);
    }

    private static void add(BiomeModificationContext biome, GenerationStep.Decoration step, String... features) {
        for (String feature : features) biome.getGenerationSettings().addFeature(step, placed(feature));
    }

    private static void remove(BiomeModificationContext biome, String... features) {
        for (String feature : features) biome.getGenerationSettings().removeFeature(placed(feature));
    }

    private static ResourceKey<PlacedFeature> placed(String id) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Identifier.parse(id));
    }

    /** A category's spawns, exactly these in this order. */
    private static void spawns(BiomeModificationContext biome, MobCategory category, Spawn... spawns) {
        biome.getMobSpawnSettings().clearSpawns(category);
        for (Spawn spawn : spawns) {
            biome.getMobSpawnSettings().addSpawn(category, new MobSpawnSettings.SpawnerData(spawn.type(),
                    spawn.min() == spawn.max() ? ConstantInt.of(spawn.min()) : UniformInt.of(spawn.min(), spawn.max())), spawn.weight());
        }
    }

    private static Spawn spawn(EntityType<?> type, int weight, int count) {
        return new Spawn(type, weight, count, count);
    }

    private static Spawn spawn(EntityType<?> type, int weight, int min, int max) {
        return new Spawn(type, weight, min, max);
    }

    private record Spawn(EntityType<?> type, int weight, int min, int max) {
    }
}
