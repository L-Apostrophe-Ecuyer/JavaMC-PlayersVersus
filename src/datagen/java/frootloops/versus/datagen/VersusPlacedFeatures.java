package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.block;
import static frootloops.versus.datagen.VersusRecipes.id;
import static net.minecraft.data.worldgen.placement.PlacementUtils.FULL_RANGE;
import static net.minecraft.data.worldgen.placement.PlacementUtils.HEIGHTMAP;
import static net.minecraft.data.worldgen.placement.PlacementUtils.HEIGHTMAP_NO_LEAVES;
import static net.minecraft.data.worldgen.placement.PlacementUtils.HEIGHTMAP_OCEAN_FLOOR;
import static net.minecraft.data.worldgen.placement.PlacementUtils.HEIGHTMAP_WORLD_SURFACE;
import static net.minecraft.data.worldgen.placement.PlacementUtils.RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT;
import static net.minecraft.world.level.levelgen.VerticalAnchor.aboveBottom;
import static net.minecraft.world.level.levelgen.VerticalAnchor.absolute;
import static net.minecraft.world.level.levelgen.VerticalAnchor.bottom;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.allOf;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.anyOf;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.belowHeightmap;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.insideWorld;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.matchesBlocks;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.matchesFluids;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.matchesTag;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.not;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.replaceable;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.solid;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.wouldSurvive;
import static net.minecraft.world.level.levelgen.placement.BiomeFilter.biome;
import static net.minecraft.world.level.levelgen.placement.InSquarePlacement.spread;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.util.valueproviders.WeightedListInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.WouldSurvivePredicate;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.NoOpFeature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.minecraft.world.level.levelgen.heightproviders.WeightedListHeight;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.EnvironmentScanPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.NoiseBasedCountPlacement;
import net.minecraft.world.level.levelgen.placement.NoiseThresholdCountPlacement;
import net.minecraft.world.level.levelgen.placement.OffsetPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.level.levelgen.placement.SurfaceRelativeThresholdFilter;
import net.minecraft.world.level.levelgen.placement.SurfaceWaterDepthFilter;
import net.minecraft.world.level.levelgen.structure.templatesystem.RandomBlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraft.world.level.material.Fluids;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * Where and how often the features are placed: vanilla's the mod changes, and the mod's own. Ids as in VersusRecipes
 * ("pv:" for the mod's). A feature is named by id (vanilla's, or the mod's in data/players-versus/worldgen/feature) or,
 * for a feature only one placement uses, written in place.
 */
public class VersusPlacedFeatures extends FabricDynamicRegistryProvider {

    private Entries entries;

    /**
     * The features the mod adds still written in JSON (in either namespace's worldgen/feature, the ones vanilla lacks), known
     * to the generator by id so that placements can name them. Their stand-in values are never written.
     */
    static void modFeatures(BootstrapContext<Feature> context) {
        HolderLookup.RegistryLookup<Feature> vanilla = VanillaRegistries.createWorldLookup().lookupOrThrow(Registries.FEATURE);
        ModContainer mod = FabricLoader.getInstance().getModContainer("players-versus").orElseThrow();
        for (String namespace : List.of("minecraft", "players-versus")) {
            Path folder = mod.findPath("data/" + namespace + "/worldgen/feature").orElseThrow();
            try (Stream<Path> files = Files.walk(folder)) {
                files.map(file -> folder.relativize(file).toString().replace(folder.getFileSystem().getSeparator(), "/"))
                        .filter(name -> name.endsWith(".json")).map(name -> name.substring(0, name.length() - ".json".length()))
                        .map(path -> ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(namespace, path)))
                        .filter(key -> vanilla.get(key).isEmpty())
                        .forEach(key -> context.register(key, new NoOpFeature()));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    public VersusPlacedFeatures(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Placed features";
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        this.entries = entries;
        // Vanilla's, changed
        place("amethyst_geode", RarityFilter.onAverageOnceEvery(64), spread(), HeightRangePlacement.uniform(absolute(-8), absolute(32)), biome());
        place("brown_mushroom_dappled_forest", "brown_mushroom", CountPlacement.of(0));
        place("brown_mushroom_nether", "pv:nether_wart_patch", RarityFilter.onAverageOnceEvery(4), spread(), FULL_RANGE);
        place("brown_mushroom_normal", "brown_mushroom", CountPlacement.of(0));
        place("brown_mushroom_old_growth", "brown_mushroom", CountPlacement.of(0));
        place("brown_mushroom_swamp", "brown_mushroom", CountPlacement.of(0));
        place("brown_mushroom_taiga", "brown_mushroom", CountPlacement.of(0));
        place("glow_lichen", CountPlacement.of(8), spread(), HeightRangePlacement.uniform(absolute(24), absolute(56)),
                EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 6),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("lake_lava_surface", CountPlacement.of(4), spread(), HeightRangePlacement.uniform(absolute(72), absolute(96)),
                EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 8),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("lake_lava_underground", "lake_lava", RarityFilter.onAverageOnceEvery(3), spread(),
                HeightRangePlacement.uniform(absolute(-48), absolute(16)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, allOf(not(matchesBlocks(Blocks.AIR)), insideWorld(new Vec3i(0, -5, 0))), 16),
                SurfaceRelativeThresholdFilter.of(Heightmap.Types.WORLD_SURFACE_WG, -64, Integer.MAX_VALUE), biome());
        place("monster_room", CountPlacement.of(12), spread(), HeightRangePlacement.uniform(absolute(16), absolute(104)), biome());
        place("ore_andesite_lower", "ore_andesite", NoiseBasedCountPlacement.of(10, 16.0, -0.1), spread(),
                HeightRangePlacement.triangle(absolute(16), absolute(24)), biome());
        place("ore_andesite_upper", "ore_andesite", NoiseBasedCountPlacement.of(4, 16.0, -0.1), spread(),
                HeightRangePlacement.triangle(absolute(40), absolute(48)), biome());
        place("ore_coal_lower", "ore_coal_buried", CountPlacement.of(10), spread(), HeightRangePlacement.triangle(absolute(32), absolute(128)),
                biome());
        place("ore_copper", "ore_copper_small", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(84)), 2),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("ore_copper_large", "ore_copper_small", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("ore_diamond", "ore_diamond_small", CountPlacement.of(6), spread(), HeightRangePlacement.triangle(aboveBottom(-56), aboveBottom(68)),
                biome());
        place("ore_diamond_medium", spread(), RarityFilter.onAverageOnceEvery(2), HeightRangePlacement.uniform(absolute(-56), absolute(-16)),
                biome());
        place("ore_diorite_lower", spread(), HeightRangePlacement.uniform(absolute(64), absolute(72)), biome());
        place("ore_diorite_upper", "ore_diorite", NoiseBasedCountPlacement.of(32, 14.0, -0.35), spread(),
                HeightRangePlacement.uniform(absolute(96), absolute(108)), biome());
        place("ore_dirt", spread(), HEIGHTMAP_NO_LEAVES, RarityFilter.onAverageOnceEvery(24));
        place("ore_gold", "ore_gold_buried", CountPlacement.of(4), spread(), HeightRangePlacement.triangle(absolute(-48), absolute(32)), biome());
        place("ore_gold_buried", spread(), HeightRangePlacement.uniform(absolute(-52), absolute(8)), biome());
        place("ore_granite_lower", CountPlacement.of(pickInt(w(ConstantInt.of(0), 48), w(ConstantInt.of(24), 1))), spread(),
                HeightRangePlacement.of(ConstantHeight.of(absolute(78))), biome());
        place("ore_granite_upper", "ore_granite", NoiseBasedCountPlacement.of(8, 16.0, 0.0), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("ore_iron_middle", "ore_iron", CountPlacement.of(8), spread(), HeightRangePlacement.triangle(absolute(-24), absolute(40)), biome());
        place("ore_iron_small", CountPlacement.of(8), spread(), HeightRangePlacement.triangle(absolute(-32), absolute(48)), biome());
        place("ore_iron_upper",
                new OreFeature(List.of(BlockReplacement.replace(new RandomBlockMatchTest(Blocks.STONE, 0.08F), Blocks.IRON_ORE.defaultBlockState()),
                        BlockReplacement.replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.TUFF.defaultBlockState())), 24, 0.4F),
                CountPlacement.of(96), spread(), HeightRangePlacement.triangle(absolute(80), absolute(352)), biome());
        place("ore_lapis_buried", "ore_lapis", CountPlacement.of(30), spread(), HeightRangePlacement.uniform(absolute(-56), absolute(8)), biome());
        place("ore_redstone", CountPlacement.of(6), spread(), HeightRangePlacement.uniform(absolute(-32), absolute(16)), biome());
        place("patch_grass_forest", CountPlacement.of(5), spread(), HEIGHTMAP_WORLD_SURFACE, biome(), CountPlacement.of(32),
                OffsetPlacement.of(UniformInt.of(-7, 7), UniformInt.of(-3, 3)), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)));
        place("patch_grass_plain", CountPlacement.of(12), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
        place("patch_grass_savanna", CountPlacement.of(12), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
        place("patch_leaf_litter", CountPlacement.of(pickInt(w(ConstantInt.of(3), 1), w(ConstantInt.of(0), 8))), spread(), HEIGHTMAP_WORLD_SURFACE,
                biome(), CountPlacement.of(16), OffsetPlacement.of(UniformInt.of(-3, 3), UniformInt.of(-1, 1)),
                BlockPredicateFilter.forPredicate(allOf(matchesBlocks(Blocks.AIR), matchesBlocks(new Vec3i(0, -1, 0), List.of(Blocks.GRASS_BLOCK)))));
        place("patch_sugar_cane", "sugar_cane", RarityFilter.onAverageOnceEvery(8), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                OffsetPlacement.ofTriangle(4, 0),
                BlockPredicateFilter.forPredicate(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE),
                        anyOf(matchesFluids(new Vec3i(1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(-1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, 1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, -1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud"), Blocks.MUD, Blocks.CLAY))))));
        place("patch_sugar_cane_dark", "sugar_cane", RarityFilter.onAverageOnceEvery(3), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                OffsetPlacement.ofTriangle(4, 0),
                BlockPredicateFilter.forPredicate(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE),
                        anyOf(matchesFluids(new Vec3i(1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(-1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, 1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, -1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud"), Blocks.MUD, Blocks.CLAY))))));
        place("patch_sugar_cane_savanna", "sugar_cane", RarityFilter.onAverageOnceEvery(3), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                OffsetPlacement.ofTriangle(4, 0),
                BlockPredicateFilter.forPredicate(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE),
                        anyOf(matchesFluids(new Vec3i(1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(-1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, 1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, -1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud"), Blocks.MUD, Blocks.CLAY))))));
        place("red_mushroom_nether", "pv:crimson_fungus_patch", RarityFilter.onAverageOnceEvery(2), spread(), FULL_RANGE,
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome());
        place("red_mushroom_normal", "red_mushroom", CountPlacement.of(0));
        place("red_mushroom_old_growth", "red_mushroom", CountPlacement.of(0));
        place("red_mushroom_swamp", "red_mushroom", CountPlacement.of(0));
        place("red_mushroom_taiga", CountPlacement.of(2), spread(), HEIGHTMAP_WORLD_SURFACE, biome(), CountPlacement.of(32),
                OffsetPlacement.of(UniformInt.of(-7, 7), UniformInt.of(-3, 3)),
                BlockPredicateFilter.forPredicate(allOf(matchesBlocks(Blocks.AIR),
                        anyOf(belowHeightmap(Heightmap.Types.MOTION_BLOCKING),
                                matchesTag(new Vec3i(0, -1, 0), BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT)))));
        place("spring_lava", "spring_lava_overworld", CountPlacement.of(10), spread(), HeightRangePlacement.uniform(aboveBottom(8), absolute(-8)),
                biome());
        place("trees_birch", NoiseBasedCountPlacement.of(25, 1.0, 0.4), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                biome(),
                BlockPredicateFilter.forPredicate(new WouldSurvivePredicate(Vec3i.ZERO,
                        Blocks.BIRCH_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
        place("trees_savanna", NoiseBasedCountPlacement.of(20, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                BlockPredicateFilter.forPredicate(new WouldSurvivePredicate(Vec3i.ZERO,
                        Blocks.ACACIA_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
        place("trees_sparse_jungle", NoiseBasedCountPlacement.of(12, 32.0, 0.15), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                HEIGHTMAP_OCEAN_FLOOR, biome());

        // The mod's own
        place("pv:birch_taiga_vegetation", CountPlacement.of(14), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR, biome());
        place("pv:caves/badlands_cave_ceiling", CountPlacement.of(32), spread(), HeightRangePlacement.uniform(absolute(32), absolute(256)),
                EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("pv:caves/badlands_cave_floor", CountPlacement.of(32), spread(), HeightRangePlacement.uniform(absolute(16), absolute(256)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
        place("pv:caves/badlands_gold_veins", "pv:caves/badlands_gold_vein", NoiseBasedCountPlacement.of(8, 17.0, 0.1), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(64), absolute(72)), 3),
                        w(UniformHeight.of(absolute(32), absolute(40)), 2), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("pv:caves/brown_mushroom_clusters", "brown_mushroom", CountPlacement.of(4), spread(),
                HeightRangePlacement.uniform(absolute(0), absolute(48)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome(),
                CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)),
                BlockPredicateFilter.forPredicate(not(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate")))));
        place("pv:caves/creeper_caves_ceiling", "pv:caves/creeper_moss_patch_ceiling", CountPlacement.of(64), spread(),
                RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT, EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("pv:caves/creeper_caves_ceiling_vegetation", BlockPredicateFilter.forPredicate(replaceable()));
        place("pv:caves/creeper_caves_desert_ceiling", "pv:caves/creeper_moss_patch_ceiling", CountPlacement.of(64), spread(),
                HeightRangePlacement.uniform(absolute(16), absolute(256)),
                EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("pv:caves/creeper_caves_desert_floor_vegetation", "pv:caves/creeper_desert_patch", CountPlacement.of(96), spread(),
                HeightRangePlacement.uniform(absolute(16), absolute(256)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
        place("pv:caves/creeper_caves_floor_vegetation", "pv:caves/creeper_moss_patch", CountPlacement.of(96), spread(),
                RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT, EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
        place("pv:caves/deep_rare_sculk_patch", CountPlacement.of(pickInt(w(ConstantInt.of(0), 32), w(ConstantInt.of(48), 1))), spread(),
                HeightRangePlacement.uniform(aboveBottom(16), aboveBottom(32)));
        place("pv:caves/deep_withering_bile", "pv:caves/patch_of_bile_withering",
                CountPlacement.of(pickInt(w(ConstantInt.of(0), 8), w(ConstantInt.of(2), 1))), spread(),
                HeightRangePlacement.uniform(absolute(-18), absolute(-8)), biome());
        place("pv:caves/mushroom_caves_brown_mushrooms", "brown_mushroom", CountPlacement.of(12), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome(),
                CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)),
                BlockPredicateFilter.forPredicate(not(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate")))));
        place("pv:caves/mushroom_caves_huge_mushrooms", "huge_brown_mushroom", CountPlacement.of(12), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome());
        place("pv:caves/mushroom_caves_mycelium", CountPlacement.of(24), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome());
        place("pv:caves/mushroom_caves_pale_shrooms", new SimpleBlockFeature(BlockStateProvider.of(block("pv:pale_shroom"))),
                CountPlacement.of(12), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome(),
                CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)),
                BlockPredicateFilter.forPredicate(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate"))));
        place("pv:caves/mushroom_rings", CountPlacement.of(40), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT, biome());
        place("pv:caves/ore_copper_green", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("pv:caves/ore_copper_orange", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("pv:caves/ore_emerald", "ore_emerald", CountPlacement.of(4), spread(), HeightRangePlacement.uniform(absolute(32), absolute(128)),
                biome());
        place("pv:caves/ore_terracotta_and_copper_gray", CountPlacement.of(2), spread(), HeightRangePlacement.triangle(absolute(16), absolute(64)),
                biome());
        place("pv:caves/ore_terracotta_and_copper_green", NoiseBasedCountPlacement.of(12, 16.0, 0.0), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("pv:caves/ore_terracotta_and_copper_orange", NoiseBasedCountPlacement.of(12, 16.0, 0.0), spread(),
                HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                        w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
        place("pv:caves/ore_tuff_extra", "ore_tuff", CountPlacement.of(7), spread(), HeightRangePlacement.uniform(bottom(), absolute(64)), biome());
        place("pv:caves/pale_grotto_ceiling_moss", CountPlacement.of(48), spread(), HeightRangePlacement.uniform(bottom(), absolute(192)),
                EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("pv:caves/pale_grotto_floor_moss", CountPlacement.of(56), spread(), HeightRangePlacement.uniform(bottom(), absolute(192)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(1)), biome());
        place("pv:caves/pale_grotto_infested_ore", "ore_infested", CountPlacement.of(48), spread(),
                HeightRangePlacement.uniform(absolute(-64), absolute(48)), biome());
        place("pv:caves/pale_grotto_pillars", CountPlacement.of(12), spread(), HeightRangePlacement.uniform(absolute(-32), absolute(160)), biome());
        place("pv:caves/pale_grotto_stumps", "pv:pale_grotto_stump", CountPlacement.of(8), spread(),
                HeightRangePlacement.uniform(absolute(-48), absolute(112)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(1)), biome());
        place("pv:caves/pale_grotto_trees", CountPlacement.of(4), spread(), HeightRangePlacement.uniform(absolute(-48), absolute(112)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(1)), biome());
        place("pv:caves/pale_shroom_clusters", new SimpleBlockFeature(BlockStateProvider.of(block("pv:pale_shroom"))),
                CountPlacement.of(2), spread(), HeightRangePlacement.uniform(bottom(), absolute(48)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0), biome(),
                CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)),
                BlockPredicateFilter.forPredicate(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate"))));
        place("pv:dappled_taiga_vegetation", CountPlacement.of(14), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR, biome());
        place("pv:dappled_trees");
        place("pv:dark_birch_forest_vegetation", CountPlacement.of(14), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                biome());
        place("pv:dark_oak_with_vines_checked",
                BlockPredicateFilter.forPredicate(new WouldSurvivePredicate(Vec3i.ZERO,
                        Blocks.DARK_OAK_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
        place("pv:dark_taiga_forest_vegetation", CountPlacement.of(10), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                biome());
        place("pv:desert_packed_mud", "pv:desert_patch_packed_mud", CountPlacement.of(96), spread(),
                HeightRangePlacement.uniform(aboveBottom(100), absolute(256)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
        place("pv:desert_packed_mud_ceiling", "pv:desert_patch_packed_mud_ceiling", CountPlacement.of(64), spread(),
                HeightRangePlacement.uniform(aboveBottom(52), absolute(256)),
                EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
        place("pv:desert_patch_dirt");
        place("pv:desert_patch_oasis", "pv:desert_small_oasis");
        place("pv:desert_patch_vegetation", CountPlacement.of(pickInt(w(ConstantInt.of(0), 7), w(ConstantInt.of(6), 2), w(ConstantInt.of(10), 1))),
                spread(), HeightRangePlacement.uniform(absolute(63), absolute(66)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
        place("pv:desert_sediment_layer_1", "pv:desert_sediment_blocks_1", CountPlacement.of(96), spread(),
                HeightRangePlacement.uniform(absolute(86), absolute(88)), OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
        place("pv:desert_sediment_layer_2", "pv:desert_sediment_blocks_2", CountPlacement.of(96), spread(),
                HeightRangePlacement.uniform(absolute(95), absolute(98)), OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-2, 2)), biome());
        place("pv:flowers_mountainside_warm", spread(), HEIGHTMAP, biome(), CountPlacement.of(96),
                OffsetPlacement.of(UniformInt.of(-6, 6), UniformInt.of(-2, 2)), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)));
        place("pv:flowers_savanna", spread(), HEIGHTMAP, biome(), CountPlacement.of(72),
                OffsetPlacement.of(UniformInt.of(-8, 8), UniformInt.of(-2, 2)), BlockPredicateFilter.forPredicate(matchesBlocks(Blocks.AIR)));
        place("pv:mud_pool", "pv:mud_pool_with_dirt", spread(), HeightRangePlacement.uniform(absolute(32), absolute(64)),
                EnvironmentScanPlacement.scanningFor(Direction.DOWN, allOf(not(matchesBlocks(Blocks.AIR)), insideWorld(new Vec3i(0, -12, 0))), 16));
        place("pv:mud_pool_with_wheat", NoiseThresholdCountPlacement.of(-0.8, 5, 10), spread(), HEIGHTMAP_WORLD_SURFACE);
        place("pv:mushroom_fields_brown_mushrooms", "brown_mushroom", RarityFilter.onAverageOnceEvery(2), spread(), HEIGHTMAP, biome(),
                CountPlacement.of(48), OffsetPlacement.ofTriangle(7, 3),
                BlockPredicateFilter.forPredicate(allOf(matchesTag(BlockTags.AIR),
                        anyOf(belowHeightmap(Heightmap.Types.MOTION_BLOCKING),
                                matchesTag(new Vec3i(0, -1, 0), BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT)))));
        place("pv:mushroom_fields_red_mushrooms", "red_mushroom", RarityFilter.onAverageOnceEvery(2), spread(), HEIGHTMAP, biome(),
                CountPlacement.of(48), OffsetPlacement.ofTriangle(7, 3),
                BlockPredicateFilter.forPredicate(allOf(matchesTag(BlockTags.AIR),
                        anyOf(belowHeightmap(Heightmap.Types.MOTION_BLOCKING),
                                matchesTag(new Vec3i(0, -1, 0), BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT)))));
        place("pv:pale_moss_patch", CountPlacement.of(1), spread(), HEIGHTMAP_NO_LEAVES, biome());
        place("pv:patch_grass_mountainside", "grass", CountPlacement.of(25), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
        place("pv:patch_sugar_cane_oasis", "sugar_cane", CountPlacement.of(2), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                OffsetPlacement.ofTriangle(4, 0),
                BlockPredicateFilter.forPredicate(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE),
                        anyOf(matchesFluids(new Vec3i(1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(-1, -1, 0), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, 1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesFluids(new Vec3i(0, -1, -1), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY),
                                matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud"), Blocks.MUD, Blocks.CLAY))))));
        place("pv:snow_piles", NoiseBasedCountPlacement.of(64, 48.0, -0.2), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
        place("pv:sparse_dappled_vegetation", NoiseBasedCountPlacement.of(20, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                HEIGHTMAP_OCEAN_FLOOR, BlockPredicateFilter.forPredicate(wouldSurvive(Blocks.POPLAR_SAPLING)), biome());
        place("pv:stone_overhangs_no_decoration");
        place("pv:stone_overhangs_pillars");
        place("pv:stone_overhangs_short");
        place("pv:stone_stalagtite", CountPlacement.of(UniformInt.of(32, 48)), spread(), HeightRangePlacement.uniform(absolute(64), absolute(128)));
        place("pv:suspicious_sand", RarityFilter.onAverageOnceEvery(4), spread(), HEIGHTMAP, biome(),
                OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-2, 0)));
        place("pv:trees_mountainside_forest", "trees_windswept_hills", NoiseBasedCountPlacement.of(18, 8.0, 0.1), spread(),
                SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR, biome());
        place("pv:trees_mountainside_warm", NoiseBasedCountPlacement.of(16, 32.0, 0.15), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                HEIGHTMAP_OCEAN_FLOOR, biome());
        place("pv:trees_savanna", NoiseBasedCountPlacement.of(20, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                HEIGHTMAP_OCEAN_FLOOR,
                BlockPredicateFilter.forPredicate(new WouldSurvivePredicate(Vec3i.ZERO,
                        Blocks.ACACIA_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
        place("pv:trees_swamp", NoiseBasedCountPlacement.of(9, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(2), HEIGHTMAP_OCEAN_FLOOR,
                biome());
    }

    /** Places the feature of the same id. */
    private void place(String id, PlacementModifier... placement) {
        place(id, id, placement);
    }

    /** Places the feature with this id: vanilla's, or the mod's (see {@link #modFeatures}). */
    private void place(String id, String feature, PlacementModifier... placement) {
        place(id, entries.getLookup(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, id(feature))), placement);
    }

    /** Places a feature of its own, written here. */
    private void place(String id, Feature feature, PlacementModifier... placement) {
        place(id, Holder.direct(feature), placement);
    }

    private void place(String id, Holder<Feature> feature, PlacementModifier... placement) {
        entries.add(ResourceKey.create(Registries.PLACED_FEATURE, id(id)), new PlacedFeature(feature, List.of(placement)));
    }

    /** One of the mod's block tags ("pv:..."). */
    private static TagKey<Block> blockTag(String id) {
        return TagKey.create(Registries.BLOCK, id(id));
    }

    /** One of these counts, by weight. */
    @SafeVarargs
    private static WeightedListInt pickInt(Weighted<IntProvider>... choices) {
        return new WeightedListInt(WeightedList.of(choices));
    }

    /** One of these heights, by weight. */
    @SafeVarargs
    private static WeightedListHeight pickHeight(Weighted<HeightProvider>... choices) {
        return new WeightedListHeight(WeightedList.of(choices));
    }

    /** A choice and its weight. */
    private static <T> Weighted<T> w(T value, int weight) {
        return new Weighted<>(value, weight);
    }
}
