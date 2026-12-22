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

import frootloops.versus.mod.environment.worldgen.features.PvWorldFilter;
import frootloops.versus.mod.environment.worldgen.rocks.RockGroundFilter;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.TrapezoidInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.util.valueproviders.WeightedListInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.SolidPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.WouldSurvivePredicate;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;
import net.minecraft.world.level.levelgen.feature.Feature;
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
import org.apache.commons.lang3.ArrayUtils;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;

/**
 * Where and how often the features are placed: vanilla's the mod changes, and the mod's own. Ids as in VersusRecipes
 * ("pv:" for the mod's). A feature is named by id (vanilla's, or the mod's in VersusFeatures) or, for a feature only one
 * placement uses, written in place.
 */
public class VersusPlacedFeatures extends FabricDynamicRegistryProvider {

    public VersusPlacedFeatures(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Placed features";
    }

    /** The mod's own placements (those vanilla lacks), known to the generator so that features can name them. */
    static void bootstrap(BootstrapContext<PlacedFeature> context) {
        new Placements(context.lookup(Registries.FEATURE), context::register).own();
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        Placements placements = new Placements(entries.getLookup(Registries.FEATURE), entries::add);
        placements.vanillas();
        placements.own();
    }

    /** The placements, written to the generator's registries or to the pack: features named by id come from features. */
    private record Placements(HolderGetter<Feature> features, BiConsumer<ResourceKey<PlacedFeature>, PlacedFeature> output) {

        /** Vanilla's, changed. */
        void vanillas() {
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
                    HeightRangePlacement.uniform(absolute(-48), absolute(16)), EnvironmentScanPlacement.scanningFor(Direction.DOWN,
                            allOf(not(matchesBlocks(Blocks.AIR)), insideWorld(new Vec3i(0, -5, 0))), 16),
                    SurfaceRelativeThresholdFilter.of(Heightmap.Types.WORLD_SURFACE_WG, -64, Integer.MAX_VALUE), biome());
            place("monster_room", CountPlacement.of(12), spread(), HeightRangePlacement.uniform(absolute(16), absolute(104)), biome());
            place("ore_andesite_lower", "ore_andesite", NoiseBasedCountPlacement.of(10, 16.0, -0.1), spread(),
                    HeightRangePlacement.triangle(absolute(16), absolute(24)), biome());
            place("ore_andesite_upper", "ore_andesite", NoiseBasedCountPlacement.of(4, 16.0, -0.1), spread(),
                    HeightRangePlacement.triangle(absolute(40), absolute(48)), biome());
            place("ore_coal_lower", "ore_coal_buried", CountPlacement.of(10), spread(), HeightRangePlacement.triangle(absolute(32), absolute(128)),
                    biome());
            place("ore_copper", "ore_copper_small", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(), HeightRangePlacement.of(pickHeight(w(
                    UniformHeight.of(absolute(72), absolute(84)), 2), w(UniformHeight.of(absolute(32), absolute(56)), 1),
                    w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
            place("ore_copper_large", "ore_copper_small", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(),
                    HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                            w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))),
                    biome());
            place("ore_diamond", "ore_diamond_small", CountPlacement.of(6), spread(),
                    HeightRangePlacement.triangle(aboveBottom(-56), aboveBottom(68)), biome());
            place("ore_diamond_medium", spread(), RarityFilter.onAverageOnceEvery(2), HeightRangePlacement.uniform(absolute(-56), absolute(-16)),
                    biome());
            place("ore_diorite_lower", spread(), HeightRangePlacement.uniform(absolute(64), absolute(72)), biome());
            place("ore_diorite_upper", "ore_diorite", NoiseBasedCountPlacement.of(32, 14.0, -0.35), spread(),
                    HeightRangePlacement.uniform(absolute(96), absolute(108)), biome());
            place("ore_dirt", spread(), HEIGHTMAP_NO_LEAVES, RarityFilter.onAverageOnceEvery(24));
            place("ore_gold", "ore_gold_buried", CountPlacement.of(4), spread(), HeightRangePlacement.triangle(absolute(-48), absolute(32)), biome());
            place("ore_granite_lower", CountPlacement.of(pickInt(w(ConstantInt.of(0), 48), w(ConstantInt.of(24), 1))), spread(),
                    HeightRangePlacement.of(ConstantHeight.of(absolute(78))), biome());
            place("ore_granite_upper", "ore_granite", NoiseBasedCountPlacement.of(8, 16.0, 0.0), spread(), HeightRangePlacement.of(pickHeight(w(
                    UniformHeight.of(absolute(72), absolute(80)), 3), w(UniformHeight.of(absolute(32), absolute(56)), 1),
                    w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
            place("ore_iron_middle", "ore_iron", CountPlacement.of(8), spread(), HeightRangePlacement.triangle(absolute(-24), absolute(40)), biome());
            place("ore_iron_small", CountPlacement.of(8), spread(), HeightRangePlacement.triangle(absolute(-32), absolute(48)), biome());
            place("ore_iron_upper", new OreFeature(List.of(BlockReplacement.replace(new RandomBlockMatchTest(Blocks.STONE, 0.08F),
                    Blocks.IRON_ORE.defaultBlockState()),
                    BlockReplacement.replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.TUFF.defaultBlockState())),
                    24, 0.4F), CountPlacement.of(96), spread(), HeightRangePlacement.triangle(absolute(80), absolute(352)), biome());
            place("ore_lapis_buried", "ore_lapis", CountPlacement.of(30), spread(), HeightRangePlacement.uniform(absolute(-56), absolute(8)),
                    biome());
            place("ore_redstone", CountPlacement.of(6), spread(), HeightRangePlacement.uniform(absolute(-32), absolute(16)), biome());
            place("patch_grass_forest", CountPlacement.of(5), spread(), HEIGHTMAP_WORLD_SURFACE, biome(), CountPlacement.of(32),
                    OffsetPlacement.of(UniformInt.of(-7, 7), UniformInt.of(-3, 3)), where(matchesBlocks(Blocks.AIR)));
            place("patch_grass_plain", CountPlacement.of(12), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
            place("patch_grass_savanna", CountPlacement.of(12), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
            place("patch_leaf_litter", CountPlacement.of(pickInt(w(ConstantInt.of(3), 1), w(ConstantInt.of(0), 8))), spread(),
                    HEIGHTMAP_WORLD_SURFACE, biome(), CountPlacement.of(16), OffsetPlacement.of(UniformInt.of(-3, 3), UniformInt.of(-1, 1)),
                    where(allOf(matchesBlocks(Blocks.AIR), matchesBlocks(new Vec3i(0, -1, 0), List.of(Blocks.GRASS_BLOCK)))));
            place("patch_sugar_cane", "sugar_cane", RarityFilter.onAverageOnceEvery(8), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                    OffsetPlacement.ofTriangle(4, 0), sugarCaneSpot());
            place("red_mushroom_nether", "pv:crimson_fungus_patch", RarityFilter.onAverageOnceEvery(2), spread(), FULL_RANGE,
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0),
                    biome());
            place("red_mushroom_normal", "red_mushroom", CountPlacement.of(0));
            place("red_mushroom_old_growth", "red_mushroom", CountPlacement.of(0));
            place("red_mushroom_swamp", "red_mushroom", CountPlacement.of(0));
            place("red_mushroom_taiga", CountPlacement.of(2), spread(), HEIGHTMAP_WORLD_SURFACE, biome(), CountPlacement.of(32),
                    OffsetPlacement.of(UniformInt.of(-7, 7), UniformInt.of(-3, 3)), where(allOf(matchesBlocks(Blocks.AIR),
                            anyOf(belowHeightmap(Heightmap.Types.MOTION_BLOCKING),
                                    matchesTag(new Vec3i(0, -1, 0), BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT)))));
            place("spring_lava", "spring_lava_overworld", CountPlacement.of(10), spread(),
                    HeightRangePlacement.uniform(aboveBottom(8), absolute(-8)), biome());
            place("trees_birch", NoiseBasedCountPlacement.of(25, 1.0, 0.4), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                    biome(),
                    where(new WouldSurvivePredicate(Vec3i.ZERO, Blocks.BIRCH_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
            place("trees_savanna", NoiseBasedCountPlacement.of(20, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                    HEIGHTMAP_OCEAN_FLOOR,
                    where(new WouldSurvivePredicate(Vec3i.ZERO, Blocks.ACACIA_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
            place("trees_sparse_jungle", NoiseBasedCountPlacement.of(12, 32.0, 0.15), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                    HEIGHTMAP_OCEAN_FLOOR, biome());
        }

        /** The mod's own. */
        void own() {
            place("ore_gold_buried", spread(), HeightRangePlacement.uniform(absolute(-52), absolute(8)), biome());
            place("patch_sugar_cane_dark", "sugar_cane", RarityFilter.onAverageOnceEvery(3), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                    OffsetPlacement.ofTriangle(4, 0), sugarCaneSpot());
            place("patch_sugar_cane_savanna", "sugar_cane", RarityFilter.onAverageOnceEvery(3), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                    OffsetPlacement.ofTriangle(4, 0), sugarCaneSpot());
            place("pv:birch_taiga_vegetation", CountPlacement.of(14), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                    biome());
            place("pv:caves/badlands_cave_ceiling", CountPlacement.of(32), spread(), HeightRangePlacement.uniform(absolute(32), absolute(256)),
                    EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
            place("pv:caves/badlands_cave_floor", CountPlacement.of(32), spread(), HeightRangePlacement.uniform(absolute(16), absolute(256)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
            place("pv:caves/badlands_gold_veins", "pv:caves/badlands_gold_vein", NoiseBasedCountPlacement.of(8, 17.0, 0.1), spread(),
                    HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(64), absolute(72)), 3),
                            w(UniformHeight.of(absolute(32), absolute(40)), 2), w(UniformHeight.of(absolute(90), absolute(98)), 1))),
                    biome());
            place("pv:caves/brown_mushroom_clusters", "brown_mushroom", CountPlacement.of(4), spread(),
                    HeightRangePlacement.uniform(absolute(0), absolute(48)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0),
                    biome(), CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), where(matchesBlocks(Blocks.AIR)),
                    where(not(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate")))));
            place("pv:caves/creeper_caves_ceiling", "pv:caves/creeper_moss_patch_ceiling", CountPlacement.of(64), spread(),
                    RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT, EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
            place("pv:caves/creeper_caves_ceiling_vegetation", where(replaceable()));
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
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0),
                    biome(), CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), where(matchesBlocks(Blocks.AIR)),
                    where(not(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate")))));
            place("pv:caves/mushroom_caves_huge_mushrooms", "huge_brown_mushroom", CountPlacement.of(12), spread(),
                    RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT, EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(0, 1, 0), biome());
            place("pv:caves/mushroom_caves_mycelium", CountPlacement.of(24), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0),
                    biome());
            place("pv:caves/mushroom_caves_pale_shrooms", new SimpleBlockFeature(BlockStateProvider.of(block("pv:pale_shroom"))),
                    CountPlacement.of(12), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT,
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0),
                    biome(), CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), where(matchesBlocks(Blocks.AIR)),
                    where(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate"))));
            place("pv:caves/mushroom_rings", CountPlacement.of(40), spread(), RANGE_BOTTOM_TO_MAX_TERRAIN_HEIGHT, biome());
            place("pv:caves/ore_copper_green", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(), HeightRangePlacement.of(pickHeight(w(
                    UniformHeight.of(absolute(72), absolute(80)), 3), w(UniformHeight.of(absolute(32), absolute(56)), 1),
                    w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
            place("pv:caves/ore_copper_orange", NoiseBasedCountPlacement.of(14, 16.0, 0.1), spread(), HeightRangePlacement.of(pickHeight(w(
                    UniformHeight.of(absolute(72), absolute(80)), 3), w(UniformHeight.of(absolute(32), absolute(56)), 1),
                    w(UniformHeight.of(absolute(90), absolute(98)), 1))), biome());
            place("pv:caves/ore_emerald", "ore_emerald", CountPlacement.of(4), spread(), HeightRangePlacement.uniform(absolute(32), absolute(128)),
                    biome());
            place("pv:caves/ore_terracotta_and_copper_gray", CountPlacement.of(2), spread(),
                    HeightRangePlacement.triangle(absolute(16), absolute(64)), biome());
            place("pv:caves/ore_terracotta_and_copper_green", NoiseBasedCountPlacement.of(12, 16.0, 0.0), spread(),
                    HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                            w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))),
                    biome());
            place("pv:caves/ore_terracotta_and_copper_orange", NoiseBasedCountPlacement.of(12, 16.0, 0.0), spread(),
                    HeightRangePlacement.of(pickHeight(w(UniformHeight.of(absolute(72), absolute(80)), 3),
                            w(UniformHeight.of(absolute(32), absolute(56)), 1), w(UniformHeight.of(absolute(90), absolute(98)), 1))),
                    biome());
            place("pv:caves/ore_tuff_extra", "ore_tuff", CountPlacement.of(7), spread(), HeightRangePlacement.uniform(bottom(), absolute(64)),
                    biome());
            place("pv:caves/pale_grotto_ceiling_moss", CountPlacement.of(48), spread(), HeightRangePlacement.uniform(bottom(), absolute(192)),
                    EnvironmentScanPlacement.scanningFor(Direction.UP, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(-1)), biome());
            place("pv:caves/pale_grotto_floor_moss", CountPlacement.of(56), spread(), HeightRangePlacement.uniform(bottom(), absolute(192)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(1)), biome());
            place("pv:caves/pale_grotto_infested_ore", "ore_infested", CountPlacement.of(48), spread(),
                    HeightRangePlacement.uniform(absolute(-64), absolute(48)), biome());
            place("pv:caves/pale_grotto_pillars", CountPlacement.of(12), spread(), HeightRangePlacement.uniform(absolute(-32), absolute(160)),
                    biome());
            place("pv:caves/pale_grotto_stumps", "pv:pale_grotto_stump", CountPlacement.of(8), spread(),
                    HeightRangePlacement.uniform(absolute(-48), absolute(112)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(1)), biome());
            place("pv:caves/pale_grotto_trees", CountPlacement.of(4), spread(), HeightRangePlacement.uniform(absolute(-48), absolute(112)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), ConstantInt.of(1)), biome());
            place("pv:caves/pale_shroom_clusters", new SimpleBlockFeature(BlockStateProvider.of(block("pv:pale_shroom"))), CountPlacement.of(2),
                    spread(), HeightRangePlacement.uniform(bottom(), absolute(48)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12), OffsetPlacement.of(0, 1, 0),
                    biome(), CountPlacement.of(20), OffsetPlacement.ofTriangle(3, 1), where(matchesBlocks(Blocks.AIR)),
                    where(matchesTag(new Vec3i(0, -1, 0), blockTag("pv:deepslate"))));
            place("pv:cypress_checked", "pv:cypress", where(wouldSurvive(Blocks.SPRUCE_SAPLING)));
            place("pv:dappled_taiga_vegetation", CountPlacement.of(14), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                    biome());
            place("pv:dappled_trees");
            place("pv:dark_birch_forest_vegetation", CountPlacement.of(14), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                    biome());
            place("pv:dark_oak_with_vines_checked", where(new WouldSurvivePredicate(Vec3i.ZERO,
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
            place("pv:desert_patch_vegetation",
                    CountPlacement.of(pickInt(w(ConstantInt.of(0), 7), w(ConstantInt.of(6), 2), w(ConstantInt.of(10), 1))), spread(),
                    HeightRangePlacement.uniform(absolute(63), absolute(66)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, solid(), matchesBlocks(Blocks.AIR), 12),
                    OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
            place("pv:desert_sediment_layer_1", "pv:desert_sediment_blocks_1", CountPlacement.of(96), spread(),
                    HeightRangePlacement.uniform(absolute(86), absolute(88)), OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-1, 1)), biome());
            place("pv:desert_sediment_layer_2", "pv:desert_sediment_blocks_2", CountPlacement.of(96), spread(),
                    HeightRangePlacement.uniform(absolute(95), absolute(98)), OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-2, 2)), biome());
            place("pv:flowers_mountainside_warm", spread(), HEIGHTMAP, biome(), CountPlacement.of(96),
                    OffsetPlacement.of(UniformInt.of(-6, 6), UniformInt.of(-2, 2)), where(matchesBlocks(Blocks.AIR)));
            place("pv:flowers_savanna", spread(), HEIGHTMAP, biome(), CountPlacement.of(72),
                    OffsetPlacement.of(UniformInt.of(-8, 8), UniformInt.of(-2, 2)), where(matchesBlocks(Blocks.AIR)));
            place("pv:great_oak_checked", "pv:great_oak", where(wouldSurvive(Blocks.OAK_SAPLING)));
            place("pv:marsh");
            place("pv:marsh_cold");
            place("pv:marsh_flowers", "flower_swamp", patches(NoiseBasedCountPlacement.of(-1, 8.0, 0.05), 64, 6, 2));
            place("pv:marsh_mangrove");
            place("pv:marsh_pale");
            place("pv:marsh_reeds", "sugar_cane", NoiseBasedCountPlacement.of(-3, 8.0, 0.05), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                    OffsetPlacement.ofTriangle(4, 0), where(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE), besideWater(-1))));
            place("pv:marsh_rim");
            place("pv:marsh_tall_grass", "tall_grass", patches(NoiseBasedCountPlacement.of(-3, 8.0, 0.05), 96, 7, 3));
            place("pv:marsh_wetlands");
            place("pv:mud_pool", "pv:mud_pool_with_dirt", spread(), HeightRangePlacement.uniform(absolute(32), absolute(64)),
                    EnvironmentScanPlacement.scanningFor(Direction.DOWN, allOf(not(matchesBlocks(Blocks.AIR)), insideWorld(new Vec3i(0, -12, 0))),
                            16));
            place("pv:mud_pool_with_wheat", NoiseThresholdCountPlacement.of(-0.8, 5, 10), spread(), HEIGHTMAP_WORLD_SURFACE);
            place("pv:mushroom_fields_brown_mushrooms", "brown_mushroom", RarityFilter.onAverageOnceEvery(2), spread(), HEIGHTMAP, biome(),
                    CountPlacement.of(48), OffsetPlacement.ofTriangle(7, 3), mushroomSpot());
            place("pv:mushroom_fields_red_mushrooms", "red_mushroom", RarityFilter.onAverageOnceEvery(2), spread(), HEIGHTMAP, biome(),
                    CountPlacement.of(48), OffsetPlacement.ofTriangle(7, 3), mushroomSpot());
            place("pv:old_oak_moss", "pv:dark_forest_moss_patch", CountPlacement.of(2), spread(), HEIGHTMAP_NO_LEAVES, biome());
            place("pv:pale_moss_patch", CountPlacement.of(1), spread(), HEIGHTMAP_NO_LEAVES, biome());
            place("pv:patch_grass_mountainside", "grass", CountPlacement.of(25), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
            place("pv:patch_sugar_cane_oasis", "sugar_cane", CountPlacement.of(2), spread(), HEIGHTMAP, biome(), CountPlacement.of(20),
                    OffsetPlacement.ofTriangle(4, 0), sugarCaneSpot());
            place("pv:prairie_tall_grass", "tall_grass", patches(CountPlacement.of(2), 96, 7, 3));
            place("pv:riverbank_mud", ArrayUtils.addAll(waterEdge(8, HEIGHTMAP_OCEAN_FLOOR), OffsetPlacement.of(0, -1, 0)));
            place("pv:riverbank_plants", ArrayUtils.addAll(waterEdge(10, HEIGHTMAP_NO_LEAVES), CountPlacement.of(10),
                    OffsetPlacement.ofTriangle(3, 1), where(allOf(matchesTag(BlockTags.AIR), nearWater()))));
            place("pv:riverbank_reeds", "sugar_cane", ArrayUtils.addAll(waterEdge(10, HEIGHTMAP_NO_LEAVES), CountPlacement.of(8),
                    OffsetPlacement.ofTriangle(2, 1), where(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE)))));
            place("pv:riverbank_willows", "swamp_oak", CountPlacement.of(4), spread(), SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR,
                    PvWorldFilter.INSTANCE, biome(), where(allOf(nearWater(), wouldSurvive(Blocks.OAK_SAPLING))));
            place("pv:rock/rocky_jungle", "pv:rock/craggy", CountPlacement.of(UniformInt.of(6, 9)), spread(), HEIGHTMAP_OCEAN_FLOOR,
                    new RockGroundFilter(false, 6), biome());
            place("pv:snow_piles", NoiseBasedCountPlacement.of(64, 48.0, -0.2), spread(), HEIGHTMAP_WORLD_SURFACE, biome());
            place("pv:sparse_dappled_vegetation", NoiseBasedCountPlacement.of(20, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                    HEIGHTMAP_OCEAN_FLOOR, where(wouldSurvive(Blocks.POPLAR_SAPLING)), biome());
            place("pv:stone_overhangs_no_decoration");
            place("pv:stone_overhangs_pillars");
            place("pv:stone_overhangs_short");
            place("pv:stone_stalagtite", CountPlacement.of(UniformInt.of(32, 48)), spread(),
                    HeightRangePlacement.uniform(absolute(64), absolute(128)));
            place("pv:suspicious_sand", RarityFilter.onAverageOnceEvery(4), spread(), HEIGHTMAP, biome(),
                    OffsetPlacement.of(UniformInt.of(0, 0), UniformInt.of(-2, 0)));
            groves("pv:trees_cold_swamp", 9, 0.05, 2);
            groves("pv:trees_dark_jungle_forest", 34, 0.7, 0);
            groves("pv:trees_forest_edge", 6, 0.1, 0);
            groves("pv:trees_grassy_wetlands", 4, -0.2, 2);
            groves("pv:trees_humid_oak_forest", 20, 0.55, 2);
            groves("pv:trees_mangrove_marsh", 8, 0.1, 3);
            groves("pv:trees_mixed_forest", 11, 0.45, 0);
            place("pv:trees_mountainside_forest", "trees_windswept_hills", NoiseBasedCountPlacement.of(18, 8.0, 0.1), spread(),
                    SurfaceWaterDepthFilter.forMaxDepth(0), HEIGHTMAP_OCEAN_FLOOR, biome());
            place("pv:trees_mountainside_warm", NoiseBasedCountPlacement.of(16, 32.0, 0.15), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                    HEIGHTMAP_OCEAN_FLOOR, biome());
            groves("pv:trees_old_oak_forest", 12, 0.45, 0);
            groves("pv:trees_pale_swamp", 6, 0.1, 2, where(wouldSurvive(Blocks.OAK_SAPLING)));
            groves("pv:trees_pale_taiga", 10, 0.4, 0);
            groves("pv:trees_prairie", 1, -0.25, 0);
            groves("pv:trees_rocky_birch_forest", 10, 0.4, 0);
            groves("pv:trees_rocky_jungle", 8, 0.3, 0);
            groves("pv:trees_rocky_plains", 2, -0.2, 0);
            groves("pv:trees_rocky_snowy_plains", 1, -0.3, 0);
            place("pv:trees_savanna", NoiseBasedCountPlacement.of(20, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(0),
                    HEIGHTMAP_OCEAN_FLOOR,
                    where(new WouldSurvivePredicate(Vec3i.ZERO, Blocks.ACACIA_SAPLING.defaultBlockState().setValue(BlockStateProperties.STAGE, 0))));
            place("pv:trees_swamp", NoiseBasedCountPlacement.of(9, 8.0, 0.05), spread(), SurfaceWaterDepthFilter.forMaxDepth(2),
                    HEIGHTMAP_OCEAN_FLOOR, biome());
            groves("pv:trees_tuscan_grove", 8, 0.1, 0);
            groves("pv:trees_warm_dark_forest", 22, 0.55, 0);
            groves("pv:trees_warm_oak_forest", 22, 0.55, 0);
            place("pv:tuscan_dry_grass", "dry_grass", patches(NoiseThresholdCountPlacement.of(-0.05, 2, 0), 64, 7, 3));
            place("pv:tuscan_flower_field", "pv:tuscan_flowers", patches(NoiseThresholdCountPlacement.of(0.1, 0, 3), 96, 6, 2));
            place("pv:waterlogged_birch_leaves");
            place("pv:waterlogged_leaves", leavesAmongTrees(0.05));
            place("pv:waterlogged_leaves_cold", leavesAmongTrees(0.05));
            place("pv:waterlogged_leaves_wetlands", "pv:waterlogged_leaves", leavesAmongTrees(-0.2));
            place("pv:waterlogged_spruce_leaves");
        }

        /** Places the feature of the same id. */
        private void place(String id, PlacementModifier... placement) {
            place(id, id, placement);
        }

        /** Places the feature with this id: vanilla's, or the mod's (VersusFeatures). */
        private void place(String id, String feature, PlacementModifier... placement) {
            place(id, features.getOrThrow(ResourceKey.create(Registries.FEATURE, id(feature))), placement);
        }

        /** Places a feature of its own, written here. */
        private void place(String id, Feature feature, PlacementModifier... placement) {
            place(id, Holder.direct(feature), placement);
        }

        /**
         * Trees by noise, as the savanna's are: a patch of ground gets up to ratio tries a chunk, another none, so they gather in groves
         * and leave clearings; in water up to this deep.
         */
        private void groves(String id, int ratio, double offset, int maxWater, PlacementModifier... more) {
            place(id, ArrayUtils.addAll(new PlacementModifier[] {NoiseBasedCountPlacement.of(ratio, 8.0, offset), spread(),
                    SurfaceWaterDepthFilter.forMaxDepth(maxWater), HEIGHTMAP_OCEAN_FLOOR, biome()}, more));
        }

        private void place(String id, Holder<Feature> feature, PlacementModifier... placement) {
            output.accept(ResourceKey.create(Registries.PLACED_FEATURE, id(id)), new PlacedFeature(feature, List.of(placement)));
        }
    }

    static PlacementModifier where(BlockPredicate predicate) {
        return BlockPredicateFilter.forPredicate(predicate);
    }

    /** Patches, so many tries each up to this far out and up or down, in open air. */
    private static PlacementModifier[] patches(PlacementModifier count, int tries, int out, int up) {
        return new PlacementModifier[] {count, spread(), HEIGHTMAP, biome(), CountPlacement.of(tries), OffsetPlacement.ofTriangle(out, up),
                where(matchesTag(BlockTags.AIR))};
    }

    /** So many places a chunk, in the Players Versus world, kept on the ground where it meets water. */
    private static PlacementModifier[] waterEdge(int tries, PlacementModifier heightmap) {
        return new PlacementModifier[] {CountPlacement.of(tries), spread(), heightmap, PvWorldFilter.INSTANCE, biome(),
                where(allOf(matchesTag(BlockTags.AIR), new SolidPredicate(new Vec3i(0, -1, 0)), besideWater(-1)))};
    }

    /**
     * Clumps in the top layer of pools two deep at least (over one deep they would sit on the bottom), by the noise of the biome's
     * trees, of this offset: where they have none, neither do the pools. Kept to the biome where they land.
     */
    private static PlacementModifier[] leavesAmongTrees(double offset) {
        return new PlacementModifier[] {NoiseBasedCountPlacement.of(20, 8.0, offset), spread(), HEIGHTMAP, biome(), CountPlacement.of(12),
                OffsetPlacement.of(TrapezoidInt.triangle(4), ConstantInt.of(-1)), where(allOf(matchesBlocks(Blocks.WATER),
                        matchesTag(new Vec3i(0, 1, 0), BlockTags.AIR), matchesBlocks(new Vec3i(0, -1, 0), List.of(Blocks.WATER)))), biome()};
    }

    private static BlockPredicate water(int x, int y, int z) {
        return matchesFluids(new Vec3i(x, y, z), List.of(Fluids.WATER), StatePropertiesPredicate.EMPTY);
    }

    /** Water on one of the four sides of the block this far above the position (below, if negative); or one of these. */
    static BlockPredicate besideWater(int y, BlockPredicate... or) {
        return anyOf(ArrayUtils.addAll(new BlockPredicate[] {water(1, y, 0), water(-1, y, 0), water(0, y, 1), water(0, y, -1)}, or));
    }

    /** Water within two blocks along x and z, level with the ground under the position or a block lower. */
    private static BlockPredicate nearWater() {
        return anyOf(IntStream.range(0, 50).filter(i -> i % 25 != 12).mapToObj(i -> water(i / 5 % 5 - 2, -1 - i / 25, i % 5 - 2)).toList());
    }

    /** Where sugar cane grows: open air on a block beside water, or on mud or clay. */
    private static PlacementModifier sugarCaneSpot() {
        return where(allOf(matchesTag(BlockTags.AIR), wouldSurvive(Blocks.SUGAR_CANE),
                besideWater(-1, matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud"), Blocks.MUD, Blocks.CLAY)))));
    }

    /** Where a mushroom grows in the mushroom fields: open air under cover, or on a block that lets it ignore the light. */
    private static PlacementModifier mushroomSpot() {
        return where(allOf(matchesTag(BlockTags.AIR), anyOf(belowHeightmap(Heightmap.Types.MOTION_BLOCKING),
                matchesTag(new Vec3i(0, -1, 0), BlockTags.OVERRIDES_MUSHROOM_LIGHT_REQUIREMENT))));
    }

    /** One of the mod's block tags ("pv:..."). */
    static TagKey<Block> blockTag(String id) {
        return TagKey.create(Registries.BLOCK, id(id));
    }

    /** One of these counts, by weight. */
    @SafeVarargs
    static WeightedListInt pickInt(Weighted<IntProvider>... choices) {
        return new WeightedListInt(WeightedList.of(choices));
    }

    /** One of these heights, by weight. */
    @SafeVarargs
    private static WeightedListHeight pickHeight(Weighted<HeightProvider>... choices) {
        return new WeightedListHeight(WeightedList.of(choices));
    }

    /** A choice and its weight. */
    static <T> Weighted<T> w(T value, int weight) {
        return new Weighted<>(value, weight);
    }

    /** A block (its default state) and its weight. */
    static Weighted<BlockState> w(Block block, int weight) {
        return w(block.defaultBlockState(), weight);
    }
}
