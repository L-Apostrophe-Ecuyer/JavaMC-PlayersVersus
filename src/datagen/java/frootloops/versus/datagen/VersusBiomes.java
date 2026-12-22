package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.id;

import frootloops.versus.mod.environment.CustomSpecialEffects;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.attribute.AmbientMoodSettings;
import net.minecraft.world.attribute.AmbientSounds;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeMap;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.entity.animal.wolf.WolfVariants;
import net.minecraft.world.entity.variant.BiomeCheck;
import net.minecraft.world.entity.variant.PriorityProvider;
import net.minecraft.world.entity.variant.SpawnCondition;
import net.minecraft.world.entity.variant.SpawnContext;
import net.minecraft.world.entity.variant.SpawnPrioritySelectors;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * The mod's biomes: each a copy of the game's nearest, with its own climate, colours, plants and animals. Plants are ids as in
 * VersusRecipes ("pv:" for the mod's) in the order they grow, which every biome that has them must agree on
 * (BiomeFeatureOrderTest); mobs are "kind weight", with how many come together where the kind's usual number ({@link #together}) isn't meant.
 * Variants follow the climate: the tags for warm and cold animals and frogs are in data, the wolves' coats here.
 */
public class VersusBiomes extends FabricDynamicRegistryProvider {

    private static final String FARM = "sheep 12, pig 10, chicken 10, cow 8", TAIGA = FARM + ", wolf 8, rabbit 4, fox 8";
    private static final String BY_WATER = " brown_mushroom_normal red_mushroom_normal patch_pumpkin patch_sugar_cane patch_firefly_bush_near_water";
    private static final String BY_COLD_WATER = " brown_mushroom_taiga red_mushroom_taiga patch_pumpkin patch_sugar_cane patch_firefly_bush_near_water"
            + " patch_berry_common";
    private static final String CLEARINGS = " pv:marsh_tall_grass pv:marsh_reeds pv:marsh_flowers";
    /** The game's monsters, but no witch. */
    private static final String SAVANNA_MONSTERS = "spider 100, zombie 95, zombie_villager 5, skeleton 100, creeper 100, slime 100, enderman 10";
    private static final String SWAMP_MONSTERS = "spider 100, zombie 95, zombie_villager 5, skeleton 70, creeper 100, slime 100, enderman 5, witch 10, "
            + "slime 1 1, bogged 30";
    private static final String CREEPER_CAVE_MONSTERS = ", spider 100, zombie 80, skeleton 80, creeper 100, slime 120, drowned 95";
    /** The step of the ores, and of the disks under water. */
    private static final int ORES = 6;
    private static final int WATER = 0x3f76e4, DRY_LEAVES = 0x7b5334, PALE_DRY_LEAVES = 0xa0a69c;
    private static final Music CAVE_MUSIC = Musics.createGameMusic(SoundEvents.MUSIC_BIOME_DRIPSTONE_CAVES);

    public VersusBiomes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Biomes";
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        entries.addAll(registries.lookupOrThrow(Registries.BIOME));
        // The game's wolves of these coats, in the mod's biomes too
        HolderLookup.RegistryLookup<WolfVariant> wolves = registries.lookupOrThrow(Registries.WOLF_VARIANT);
        coat(entries, wolves, WolfVariants.WOODS, "forest_edge", "old_oak_forest", "humid_oak_forest", "mixed_forest");
        coat(entries, wolves, WolfVariants.ASHEN, "cold_taiga", "cold_plains", "rocky_snowy_plains");
        coat(entries, wolves, WolfVariants.CHESTNUT, "pale_taiga", "dark_taiga_forest");
    }

    private static void coat(Entries entries, HolderLookup.RegistryLookup<WolfVariant> wolves, ResourceKey<WolfVariant> coat, String... biomes) {
        WolfVariant wolf = wolves.getOrThrow(coat).value();
        HolderGetter<Biome> lookup = entries.getLookup(Registries.BIOME);
        var here = new PriorityProvider.Selector<SpawnContext, SpawnCondition>(new BiomeCheck(HolderSet.direct(Stream.of(biomes)
                .map(biome -> lookup.getOrThrow(VersusTerrain.key(Registries.BIOME, biome))).toList())), 1);
        entries.add(coat, new WolfVariant(wolf.adultInfo(), wolf.babyInfo(),
                new SpawnPrioritySelectors(Stream.concat(wolf.spawnConditions().selectors().stream(), Stream.of(here)).toList())));
    }

    static void bootstrap(BootstrapContext<Biome> context) {
        Biomes biomes = new Biomes(context, context.lookup(Registries.PLACED_FEATURE), context.lookup(Registries.CARVER));
        biomes.transitions();
        biomes.wetlands();
        biomes.rocky();
        biomes.cold();
        biomes.mountainsides();
        biomes.caves();
    }

    private record Biomes(BootstrapContext<Biome> context, HolderGetter<PlacedFeature> features, HolderGetter<WorldCarver> carvers) {

        /** Between two of the game's forests, plains, savannas and jungles, its climate halfway so the greens fade across. */
        void transitions() {
            // A few oaks and birches in small groves, with open grass between
            make("forest_edge", 0.75F, 0.6F, plains(), colors(WATER), FARM + ", horse 5, donkey 1, wolf 4",
                    "glow_lichen patch_tall_grass_2 forest_flowers patch_bush pv:trees_forest_edge flower_plains flower_default patch_grass_forest"
                            + BY_WATER);
            make("mixed_forest", 0.5F, 0.8F, taiga(), colors(WATER), TAIGA, "glow_lichen patch_large_fern pv:trees_mixed_forest patch_bush "
                    + "flower_default patch_grass_taiga_2" + BY_COLD_WATER);
            // Great oaks over moss and azaleas, its greens deeper than the forest's
            make("old_oak_forest", 0.7F, 0.85F, new Draft(OverworldBiomes.forest(features, carvers, false, false, false)),
                    colors(WATER, 0x6aa84f, 0x53a03b, DRY_LEAVES), FARM + ", wolf 5",
                    "glow_lichen pv:old_oak_moss forest_flowers pv:trees_old_oak_forest patch_large_fern patch_bush flower_default patch_grass_forest "
                            + "brown_mushroom_normal red_mushroom_normal patch_leaf_litter patch_pumpkin patch_sugar_cane patch_firefly_bush_near_water");
            // A sea of tall grass, drier than the plains, a lone oak now and then
            make("prairie", 0.8F, 0.3F, plains(), colors(WATER), "horse 10, donkey 3, rabbit 6, sheep 12, cow 8, pig 6, chicken 6",
                    "glow_lichen patch_tall_grass_2 pv:prairie_tall_grass patch_bush pv:trees_prairie flower_plains patch_grass_plain" + BY_WATER
                            + " wildflowers_meadow");
            // The old taiga greyed toward the pale garden
            make("pale_taiga", 0.4F, 0.8F, new Draft(OverworldBiomes.oldGrowthTaiga(features, carvers, true)),
                    colors(0x5a81ce, 0x7d9479, 0x7f9076, PALE_DRY_LEAVES), "wolf 6, fox 6, rabbit 4",
                    "glow_lichen patch_large_fern pv:trees_pale_taiga pale_moss_patch flower_default patch_grass_taiga brown_mushroom_old_growth "
                            + "red_mushroom_old_growth patch_pumpkin patch_sugar_cane patch_firefly_bush_near_water patch_berry_common");
            // Cypresses among oaks, fields of flowers and of dry grass; its oaks' leaves olive-grey
            make("tuscan_grove", 0.95F, 0.25F, savanna(), colors(WATER).foliageColorOverride(0x7a874c), FARM + ", horse 5, donkey 3, armadillo 4",
                    "glow_lichen pv:trees_tuscan_grove pv:tuscan_flower_field pv:tuscan_dry_grass flower_plains patch_grass_savanna" + BY_WATER);
            make("warm_oak_forest", 0.825F, 0.85F, sparseJungle().monstersOf(jungle()), colors(WATER), FARM + ", parrot 10",
                    "glow_lichen pv:trees_warm_oak_forest patch_large_fern patch_bush flower_warm patch_grass_jungle" + BY_WATER
                            + " vines patch_melon_sparse");
            make("dark_jungle_forest", 0.825F, 0.85F, darkForest().monstersOf(jungle()),
                    colors(WATER).grassColorModifier(BiomeSpecialEffects.GrassColorModifier.DARK_FOREST), FARM + ", parrot 40, panda 1",
                    "glow_lichen pv:trees_dark_jungle_forest patch_large_fern patch_bush flower_default patch_grass_jungle brown_mushroom_normal "
                            + "red_mushroom_normal patch_leaf_litter patch_pumpkin patch_sugar_cane patch_firefly_bush_near_water vines "
                            + "patch_melon_sparse");
            // The same dark canopy in warmer greens
            make("warm_dark_forest", 0.8F, 0.8F, darkForest(), colors(WATER, 0x6a9a52, 0x7a9c4c, DRY_LEAVES), FARM,
                    "glow_lichen pv:trees_warm_dark_forest forest_flowers patch_bush flower_default patch_grass_forest brown_mushroom_normal "
                            + "red_mushroom_normal patch_leaf_litter patch_pumpkin patch_sugar_cane_dark patch_firefly_bush_near_water vines");
            make("dark_birch_forest", 0.65F, 0.8F, darkForest().ownCarvers(), colors(WATER).foliageColorOverride(0x5f9b6b), FARM,
                    "glow_lichen pv:dark_birch_forest_vegetation forest_flowers patch_bush flower_default patch_grass_forest brown_mushroom_normal "
                            + "red_mushroom_normal patch_leaf_litter patch_pumpkin");
            make("dark_taiga_forest", 0.4F, 0.8F, darkForest().ownCarvers(), colors(WATER).foliageColorOverride(0x66856c), TAIGA,
                    "glow_lichen pv:dark_taiga_forest_vegetation forest_flowers patch_large_fern flower_default patch_grass_forest "
                            + "brown_mushroom_normal red_mushroom_normal patch_leaf_litter patch_pumpkin patch_berry_common");
            make("desert_oasis", 0.95F, 0.4F, sparseJungle().older(6000, 0x051d33).ownCarvers().dry()
                            .monstersOf(OverworldBiomes.desert(features, carvers)), colors(0x4da4db), "camel 8, rabbit 6",
                    "glow_lichen trees_sparse_jungle flower_warm patch_grass_jungle brown_mushroom_normal red_mushroom_normal vines patch_melon_sparse "
                            + "pv:patch_sugar_cane_oasis pv:desert_patch_vegetation pv:desert_packed_mud pv:desert_packed_mud_ceiling "
                            + "pv:desert_sediment_layer_1 pv:desert_sediment_layer_2");
        }

        /** The swamps' neighbours: the marsh's ground (MarshFeature), wetter or drier, first of all. */
        void wetlands() {
            String nearSwamp = " patch_sugar_cane_swamp patch_pumpkin patch_firefly_bush_near_water_swamp seagrass_swamp";
            make("humid_oak_forest", 0.75F, 0.9F, swamp(0x192e21), colors(0x507a9e, 0x5f8c42, 0x5e8a3a, DRY_LEAVES), FARM + ", frog 10, wolf 4",
                    "pv:marsh_rim glow_lichen pv:trees_humid_oak_forest patch_large_fern patch_bush patch_tall_grass flower_swamp patch_grass_normal "
                            + "patch_waterlily brown_mushroom_normal red_mushroom_normal" + nearSwamp);
            // Next to taigas: spruces and birches, ferns and berries, the swamp's colours cooled
            make("cold_swamp", 0.25F, 0.8F, swamp(0x16262b), colors(0x3a7484, 0x6a8a4a, 0x4f7a46, DRY_LEAVES),
                    "frog 10, wolf 8, fox 8, rabbit 4, sheep 6", "pv:marsh_cold glow_lichen patch_large_fern pv:trees_cold_swamp "
                            + "pv:waterlogged_leaves_cold" + CLEARINGS + " patch_grass_taiga_2 patch_waterlily brown_mushroom_taiga red_mushroom_taiga"
                            + nearSwamp + " patch_berry_common");
            // An open wet meadow: clear water, bright grass, few oaks
            make("grassy_wetlands", 0.75F, 0.85F, swamp(0x274b48), colors(0x3e9ab0, 0x7db356, 0x62ad4a, DRY_LEAVES),
                    FARM + ", frog 10, horse 5, donkey 1", "pv:marsh_wetlands glow_lichen pv:trees_grassy_wetlands pv:waterlogged_leaves_wetlands "
                            + "patch_tall_grass pv:marsh_reeds pv:marsh_flowers flower_swamp patch_grass_normal patch_waterlily brown_mushroom_normal "
                            + "red_mushroom_normal" + nearSwamp);
            make("pale_swamp", 0.7F, 0.9F, swamp(0x192e21), colors(0x5c7a76, 0x7b8a6c, 0x7f8b6e, PALE_DRY_LEAVES), "frog 10",
                    "pv:marsh_pale glow_lichen pv:trees_pale_swamp pv:pale_moss_patch flower_swamp patch_grass_normal patch_waterlily "
                            + "brown_mushroom_swamp red_mushroom_swamp patch_sugar_cane_swamp patch_firefly_bush_near_water_swamp seagrass_swamp");
            // Mud flats and grass, small mangroves and jungle bushes, clear greens in place of the mangrove swamp's murky ones
            make("mangrove_marsh", 0.85F, 0.85F, new Draft(OverworldBiomes.mangroveSwamp(features, carvers)),
                    colors(0x3a8a78, 0x78a84c, 0x62a83e, DRY_LEAVES), "frog 10, parrot 8, chicken 5",
                    "pv:marsh_mangrove glow_lichen pv:trees_mangrove_marsh patch_grass_normal patch_dead_bush patch_waterlily seagrass_swamp "
                            + "patch_firefly_bush_near_water");
        }

        /** Where the rock formations stand (VersusStructures). */
        void rocky() {
            // The savanna's gold through the plains' green
            make("rocky_plains", 1.2F, 0.2F, savanna(), colors(WATER), FARM + ", horse 5, donkey 1, armadillo 10, goat 5",
                    "glow_lichen patch_tall_grass pv:trees_rocky_plains flower_plains patch_grass_savanna" + BY_WATER);
            // Small rocks after the geodes, before the trees
            make("rocky_jungle", 0.95F, 0.85F, sparseJungle().monstersOf(jungle()).also(2, "pv:rock/rocky_jungle"), colors(WATER),
                    FARM + ", parrot 40, panda 1, wolf 4",
                    "glow_lichen pv:trees_rocky_jungle flower_warm patch_grass_jungle" + BY_WATER + " vines patch_melon_sparse");
            make("rocky_birch_forest", 0.45F, 0.7F, new Draft(OverworldBiomes.forest(features, carvers, true, true, false)), colors(WATER), TAIGA,
                    "glow_lichen patch_large_fern wildflowers_birch_forest pv:trees_rocky_birch_forest flower_default patch_grass_taiga_2"
                            + BY_COLD_WATER);
            make("rocky_snowy_plains", 0, 0.5F, snowyPlains(), colors(WATER), "rabbit 10, fox 6, goat 4, wolf 3, polar_bear 1",
                    "glow_lichen pv:trees_rocky_snowy_plains flower_default patch_grass_badlands" + BY_WATER);
        }

        /** Taigas, and what lies between them and the snow. */
        void cold() {
            String taigaGround = " glow_lichen patch_large_fern patch_bush flower_default patch_grass_taiga_2 brown_mushroom_taiga red_mushroom_taiga "
                    + "patch_pumpkin patch_berry_common";
            make("birch_taiga_forest", 0.325F, 0.8F, taiga().older(6000).ownCarvers(), colors(WATER),
                    "sheep 12, pig 6, chicken 6, cow 6, wolf 8, rabbit 4, fox 8, goat 2", "pv:birch_taiga_vegetation" + taigaGround);
            make("dappled_taiga", 0.325F, 0.8F, taiga().older(6000).ownCarvers(), colors(WATER), TAIGA, "pv:dappled_taiga_vegetation" + taigaGround);
            make("sparse_dappled_forest", 0.325F, 0.8F, taiga().older(6000).ownCarvers(), colors(WATER), TAIGA,
                    "pv:sparse_dappled_vegetation" + taigaGround);
            make("cold_taiga", 0.15F, 0.4F, taiga().older(6000).ownCarvers().sky(0x839eff), colors(0x3d57d6), TAIGA,
                    "glow_lichen patch_large_fern trees_windswept_forest pv:snow_piles flower_default patch_grass_taiga_2 brown_mushroom_taiga "
                            + "red_mushroom_taiga patch_pumpkin patch_berry_rare");
            make("cold_plains", 0.25F, 0.5F, snowyPlains().older(6000).ownCarvers()
                            .monsters("spider 100, zombie 95, zombie_villager 5, skeleton 20, creeper 100, slime 100, enderman 10, stray 80"), colors(WATER),
                    "rabbit 12, sheep 8, fox 4, wolf 2, polar_bear 1",
                    "glow_lichen trees_snowy pv:snow_piles flower_default patch_grass_taiga_2 brown_mushroom_normal red_mushroom_normal patch_pumpkin");
            make("cold_beach", 0.2F, 0.3F, new Draft(OverworldBiomes.beach(features, carvers, false, false)).older(6000, 0x050d33).ownCarvers()
                    .sky(0x7fa1ff).also(ORES, "pv:suspicious_sand"), colors(0x3d6bd6), "", "glow_lichen");
        }

        void mountainsides() {
            Biome meadow = OverworldBiomes.meadowOrCherryGrove(features, carvers, false);
            make("mountainside_forest", 0.55F, 0.8F, new Draft(meadow).older(6000).ownCarvers(), colors(0x0e4ecf),
                    "goat 5, sheep 4, rabbit 2, donkey 1",
                    "glow_lichen patch_tall_grass_2 patch_bush patch_grass_plain flower_meadow pv:trees_mountainside_forest");
            make("mountainside_forest_warm", 0.65F, 0.6F, new Draft(meadow).older(6000).ownCarvers(), colors(0x0e4ecf),
                    "goat 5, llama 4, sheep 4, donkey 1",
                    "glow_lichen patch_tall_grass_2 patch_bush patch_grass_plain pv:flowers_mountainside_warm pv:trees_mountainside_warm");
            make("mountainside_jungle", 0.625F, 0.6F, sparseJungle().older(6000).ownCarvers().monstersOf(jungle()), colors(WATER),
                    "parrot 20, sheep 6, goat 4, wolf 2",
                    "glow_lichen trees_sparse_jungle pv:flowers_mountainside_warm pv:patch_grass_mountainside vines patch_melon_sparse");
        }

        /** Underground: no animals. */
        void caves() {
            make("caves/regular_cave", 0.8F, 0.4F, regularCave().cost("zombie", 0.6).monsters("spider 100, zombie 95 2, skeleton 80 2, creeper 70 2, "
                    + "slime 100, enderman 20, drowned 55, pv:pale_creeper 120, pv:pale_spider 40 1-2, pv:pale_zombie 10 2-4"), colors(0x5481c9), "",
                    "glow_lichen pv:caves/brown_mushroom_clusters pv:caves/pale_shroom_clusters");
            make("caves/mushroom_caves", 0.8F, 0.4F, regularCave().none(MobCategory.UNDERGROUND_WATER_CREATURE)
                            .monsters("pv:mushroom_creeper 100, pv:mushroom_spider 100").cost("pv:mushroom_creeper", 0.8)
                            .cost("pv:mushroom_spider", 0.8).set(EnvironmentAttributes.CAN_PILLAGER_PATROL_SPAWN, false), colors(0x5481c9), "",
                    "glow_lichen pv:caves/mushroom_rings pv:caves/mushroom_caves_mycelium pv:caves/mushroom_caves_huge_mushrooms "
                            + "pv:caves/mushroom_caves_brown_mushrooms pv:caves/mushroom_caves_pale_shrooms");
            make("caves/badlands_cave", 1.2F, 0, cave(6000, 0x77a8ff, 0xc0d8ff, 0x0b2037).music(CAVE_MUSIC).dry().noDisks().none(MobCategory.AMBIENT)
                            .monsters("cave_spider 40 1-2, spider 180, zombie 95, skeleton 100, creeper 100, slime 100, enderman 20, drowned 55, "
                                    + "zombified_piglin 1 3-7"), colors(0x459ef2), "",
                    "pv:caves/badlands_gold_veins pv:caves/badlands_cave_ceiling pv:caves/badlands_cave_floor glow_lichen "
                            + "pv:caves/brown_mushroom_clusters pv:caves/pale_shroom_clusters");
            make("caves/creeper_caves", 0.9F, 0.75F, creeperCave("green", 0x89aabd).noDisks().monsters("pv:pale_creeper 70" + CREEPER_CAVE_MONSTERS),
                    colors(0x3db2c2), "", "classic_vines_cave_feature pv:caves/creeper_caves_ceiling pv:caves/creeper_caves_floor_vegetation");
            make("caves/creeper_caves_desert", 1.2F, 0.2F, creeperCave("orange", 0xc0d8ff).dry()
                            .monsters("pv:pale_creeper 50" + CREEPER_CAVE_MONSTERS), colors(0x3d9ac2), "",
                    "classic_vines_cave_feature pv:caves/creeper_caves_desert_ceiling pv:caves/creeper_caves_desert_floor_vegetation");
            make("caves/pale_grotto", 0.45F, 0.8F, cave(6000, 0x899b91, 0x657368, 0x35493d).music(CAVE_MUSIC).noDisks()
                            .also(ORES, "ore_infested pv:caves/pale_grotto_infested_ore")
                            .monsters("spider 100, zombie 80, skeleton 80, creeper 80, pv:pale_creeper 80"),
                    colors(0x8a9b8d).grassColorOverride(0x778877), "", "glow_lichen pv:caves/pale_grotto_floor_moss pv:caves/pale_grotto_ceiling_moss "
                            + "pv:caves/pale_grotto_trees pv:caves/pale_grotto_stumps pv:caves/pale_grotto_pillars");
            Draft hollow = cave(6000, 0x92aad3, 0x868fa2, 0x476280).swapOre("ore_gravel", "").swapOre("ore_granite_upper", "ore_gravel ore_granite_upper")
                    .swapOre("underwater_magma", "ore_infested underwater_magma").swapOre("disk_sand", "").swapOre("disk_clay", "")
                    .monsters("spider 100, zombie 20, pv:pale_zombie 80 1, skeleton 20 2-4, wither_skeleton 20 2-4, creeper 100, enderman 10, witch 10, "
                            + "silverfish 10 2-4").set(EnvironmentAttributes.MUSIC_VOLUME, 0F);
            hollow.steps.remove(2); // no geodes, and so every later step one early
            hollow.mobs.dontOverride(MobCategory.UNDERGROUND_WATER_CREATURE);
            make("caves/pale_hollow", 0.7F, 0.8F, hollow, colors(0x6285ac, 0x788b6f, 0x818a6a, PALE_DRY_LEAVES), "", "glow_lichen");
            Draft deep = cave(2000, 0x3b4963, 0x232b39, 0x050533).none(MobCategory.AMBIENT).none(MobCategory.UNDERGROUND_WATER_CREATURE)
                    .music(new Music(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(CustomSpecialEffects.DEEP_CAVES_MUSIC), 8000, 16000, true))
                    .monsters("pv:pale_creeper 180, pv:pale_spider 40 1-2, wither_skeleton 20 1-4, skeleton 50 1-4, zombie 20 1-2, "
                            + "pv:pale_zombie 100 2-4, enderman 10");
            deep.carvers = "pv:deep_caves_extra_underground pv:deep_caves_canyons";
            deep.steps.set(1, HolderSet.empty()); // no lava lakes, and no springs
            deep.steps.set(8, HolderSet.empty());
            deep.steps.set(ORES, placed("pv:caves/ore_tuff_extra pv:caves/deep_withering_bile pv:caves/ore_terracotta_and_copper_gray ore_gravel "
                    + "ore_andesite_lower ore_coal_lower ore_iron_upper ore_iron_middle ore_iron_small ore_gold ore_gold_lower ore_redstone "
                    + "ore_redstone_lower ore_diamond ore_diamond_medium ore_diamond_large ore_diamond_buried ore_lapis ore_lapis_buried "
                    + "underwater_magma ore_infested"));
            make("caves/deep_caves", 0.9F, 0.4F, deep, colors(0x3762b9), "",
                    "pv:caves/deep_rare_sculk_patch glow_lichen pv:caves/brown_mushroom_clusters pv:caves/pale_shroom_clusters");
        }

        private Draft plains() {
            return new Draft(OverworldBiomes.plains(features, carvers, false, false, false));
        }

        private Draft snowyPlains() {
            return new Draft(OverworldBiomes.plains(features, carvers, false, true, false));
        }

        private Draft savanna() {
            return new Draft(OverworldBiomes.savanna(features, carvers, false, false)).older(6000).monsters(SAVANNA_MONSTERS);
        }

        private Draft taiga() {
            return new Draft(OverworldBiomes.taiga(features, carvers, false));
        }

        private Draft darkForest() {
            return new Draft(OverworldBiomes.darkForest(features, carvers, false)).older(4000).sky(0x7b97d1);
        }

        private Draft swamp(int waterFog) {
            return new Draft(OverworldBiomes.swamp(features, carvers)).older(5000, waterFog).monsters(SWAMP_MONSTERS);
        }

        private Draft sparseJungle() {
            return new Draft(OverworldBiomes.sparseJungle(features, carvers));
        }

        private Biome jungle() {
            return OverworldBiomes.jungle(features, carvers);
        }

        private Draft cave(int moodDelay, int sky, int fog, int waterFog) {
            return plains().older(moodDelay, waterFog).ownCarvers().sky(sky).set(EnvironmentAttributes.FOG_COLOR, ARGB.vector3fFromRGB24(fog));
        }

        private Draft regularCave() {
            return cave(3000, 0x6c93d5, 0x899dbd, 0x0b0e37).music(new Music(CAVE_MUSIC.sound(), 10000, 18000, false)).none(MobCategory.AMBIENT)
                    .also(ORES, "ore_infested");
        }

        /** Its copper weathered to this colour's terracotta. */
        private Draft creeperCave(String copper, int fog) {
            return cave(6000, 0x6c9bd5, fog, 0x08363f).music(CAVE_MUSIC).none(MobCategory.AMBIENT)
                    .swapOre("ore_granite_upper", "pv:caves/ore_terracotta_and_copper_" + copper).swapOre("ore_copper", "pv:caves/ore_copper_" + copper)
                    .also(ORES, "ore_emerald pv:caves/ore_emerald");
        }

        private static BiomeSpecialEffects.Builder colors(int water) {
            return new BiomeSpecialEffects.Builder().waterColor(water);
        }

        private static BiomeSpecialEffects.Builder colors(int water, int grass, int foliage, int dryFoliage) {
            return colors(water).grassColorOverride(grass).foliageColorOverride(foliage).dryFoliageColorOverride(dryFoliage);
        }

        private HolderSet<PlacedFeature> placed(String ids) {
            return HolderSet.direct(ids(ids).map(id -> features.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, id))).toList());
        }

        private static Stream<Identifier> ids(String ids) {
            return Arrays.stream(ids.split(" ")).filter(id -> !id.isEmpty()).map(VersusRecipes::id);
        }

        private void make(String id, float temperature, float downfall, Draft draft, BiomeSpecialEffects.Builder colors, String animals, String plants) {
            draft.mobs(MobCategory.CREATURE, animals);
            draft.steps.set(draft.steps.size() - 2, placed(plants));
            context.register(VersusTerrain.key(Registries.BIOME, id), new Biome.BiomeBuilder().temperature(temperature).downfall(downfall)
                    .hasPrecipitation(draft.precipitation).specialEffects(colors.build()).putAttributes(draft.attributes)
                    .mobSpawnSettings(draft.mobs.build()).generationSettings(new BiomeGenerationSettings(HolderSet.direct(ids(draft.carvers)
                            .map(carver -> carvers.getOrThrow(ResourceKey.create(Registries.CARVER, carver))).toList()), draft.steps)).build());
        }

        /** A biome as one of the game's, to change. */
        private class Draft {
            private final EnvironmentAttributeMap parent;
            private final MobSpawnSettings.Builder mobs = new MobSpawnSettings.Builder();
            private final List<HolderSet<PlacedFeature>> steps;
            private EnvironmentAttributeMap.Builder attributes = EnvironmentAttributeMap.builder();
            private String carvers = "cave cave_extra_underground canyon";
            private boolean precipitation = true;

            Draft(Biome biome) {
                parent = biome.getAttributes();
                attributes.putAll(parent);
                steps = new ArrayList<>(biome.getGenerationSettings().features());
                spawns(biome).definedCategories().forEach(category -> copy(category, biome));
            }

            private static MobSpawnSettings spawns(Biome biome) {
                return (MobSpawnSettings) biome.getAttributes().get(EnvironmentAttributes.NATURAL_MOB_SPAWNS).argument();
            }

            private Draft copy(MobCategory category, Biome from) {
                mobs.noSpawns(category).addAllSpawns(category, spawns(from).getMobsToSpawn(category));
                return this;
            }

            Draft monstersOf(Biome biome) {
                return copy(MobCategory.MONSTER, biome);
            }

            Draft monsters(String monsters) {
                return mobs(MobCategory.MONSTER, monsters);
            }

            /** These alone, in the category. */
            private Draft mobs(MobCategory category, String list) {
                mobs.noSpawns(category);
                if (list.isEmpty()) return this;
                for (String mob : list.split(", ")) {
                    String[] words = mob.split(" "), counts = (words.length > 2 ? words[2] : together(words[0])).split("-");
                    mobs.addSpawn(entity(words[0]), Integer.parseInt(words[1]), Integer.parseInt(counts[0]), Integer.parseInt(counts[counts.length - 1]));
                }
                return this;
            }

            Draft none(MobCategory category) {
                return mobs(category, "");
            }

            /** Keeps this kind apart: its charge against a budget of 0.12. */
            Draft cost(String kind, double charge) {
                mobs.addMobSpawnCost(entity(kind), charge, 0.12);
                return this;
            }

            /**
             * With the air of the game's biomes before 26: one fog and water fog everywhere, a cave mood this often, and nothing else of the
             * parent's attributes than its sky, its music and how many animals it starts with; and mobs only where listed.
             */
            Draft older(int moodDelay, int waterFog) {
                attributes = EnvironmentAttributeMap.builder();
                keep(EnvironmentAttributes.SKY_COLOR);
                keep(EnvironmentAttributes.BACKGROUND_MUSIC);
                keep(EnvironmentAttributes.CREATURE_WORLD_GEN_SPAWN_PROBABILITY);
                for (MobCategory category : MobCategory.values()) mobs.addAllSpawns(category, MobSpawnSettings.EMPTY_MOB_LIST);
                return set(EnvironmentAttributes.FOG_COLOR, ARGB.vector3fFromRGB24(0xc0d8ff))
                        .set(EnvironmentAttributes.WATER_FOG_COLOR, ARGB.vector3fFromRGB24(waterFog))
                        .set(EnvironmentAttributes.AMBIENT_SOUNDS, new AmbientSounds(Optional.empty(),
                                Optional.of(new AmbientMoodSettings(SoundEvents.AMBIENT_CAVE, moodDelay, 8, 2)), List.of()));
            }

            Draft older(int moodDelay) {
                return older(moodDelay, 0x050533);
            }

            private <T> void keep(EnvironmentAttribute<T> attribute) {
                if (parent.contains(attribute)) set(attribute, parent.applyModifier(attribute, attribute.defaultValue()));
            }

            <T> Draft set(EnvironmentAttribute<T> attribute, T value) {
                attributes.set(attribute, value);
                return this;
            }

            Draft sky(int color) {
                return set(EnvironmentAttributes.SKY_COLOR, ARGB.vector3fFromRGB24(color));
            }

            Draft music(Music music) {
                return set(EnvironmentAttributes.BACKGROUND_MUSIC, new BackgroundMusic(music));
            }

            /** Neither rain nor snow. */
            Draft dry() {
                precipitation = false;
                return this;
            }

            /** The mod's caves and canyons, in place of the game's. */
            Draft ownCarvers() {
                carvers = "pv:cave pv:cave_extra_underground pv:canyon";
                return this;
            }

            /** With these too, last in the step. */
            Draft also(int step, String ids) {
                steps.set(step, HolderSet.direct(Stream.concat(steps.get(step).stream(), placed(ids).stream()).toList()));
                return this;
            }

            /** With these ores (or none) in place of one. */
            Draft swapOre(String ore, String others) {
                steps.set(ORES, HolderSet.direct(steps.get(ORES).stream().flatMap(each -> each.is(id(ore)) ? placed(others).stream() : Stream.of(each))
                        .toList()));
                return this;
            }

            /** No sand, clay or gravel under its water. */
            Draft noDisks() {
                return swapOre("disk_sand", "").swapOre("disk_clay", "").swapOre("disk_gravel", "");
            }
        }
    }

    private static EntityType<?> entity(String kind) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(id(kind));
    }

    /** How many of a kind usually come together, as the game has them. */
    private static String together(String kind) {
        return switch (kind) {
            case "camel", "donkey", "witch", "zombie_villager", "pv:pale_creeper", "pv:mushroom_creeper", "pv:mushroom_spider" -> "1";
            case "parrot", "panda", "polar_bear" -> "1-2";
            case "goat" -> "1-3";
            case "enderman" -> "1-4";
            case "rabbit", "armadillo" -> "2-3";
            case "fox" -> "2-4";
            case "frog" -> "2-5";
            case "horse" -> "2-6";
            default -> "4";
        };
    }
}
