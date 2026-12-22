package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusPlacedFeatures.besideWater;
import static frootloops.versus.datagen.VersusPlacedFeatures.blockTag;
import static frootloops.versus.datagen.VersusPlacedFeatures.pickInt;
import static frootloops.versus.datagen.VersusPlacedFeatures.w;
import static frootloops.versus.datagen.VersusPlacedFeatures.where;
import static frootloops.versus.datagen.VersusRecipes.block;
import static frootloops.versus.datagen.VersusRecipes.id;
import static net.minecraft.data.worldgen.placement.PlacementUtils.inlinePlaced;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.allOf;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.matchesBlocks;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.matchesTag;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.not;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.replaceable;
import static net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.wouldSurvive;

import frootloops.versus.mod.environment.blocks.WheatGrassBlock;
import frootloops.versus.mod.environment.worldgen.CustomOverworldBiomes;
import frootloops.versus.mod.environment.worldgen.features.CypressFoliagePlacer;
import frootloops.versus.mod.environment.worldgen.features.MarshFeature;
import frootloops.versus.mod.environment.worldgen.features.MudPatchFeature;
import frootloops.versus.mod.environment.worldgen.features.MushroomRingFeature;
import frootloops.versus.mod.environment.worldgen.features.PoolGeysersFeature;
import frootloops.versus.mod.environment.worldgen.features.StoneStalagtiteFeature;
import frootloops.versus.mod.environment.worldgen.rocks.RockFeature;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.BiasedToBottomInt;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.HangingMossBlock;
import net.minecraft.world.level.block.LeafLitterBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PotentSulfurBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.PotentSulfurState;
import net.minecraft.world.level.levelgen.GeodeBlockSettings;
import net.minecraft.world.level.levelgen.GeodeCrackSettings;
import net.minecraft.world.level.levelgen.GeodeLayerSettings;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.blockpredicates.MatchingBlocksPredicate;
import net.minecraft.world.level.levelgen.feature.BlockColumnFeature;
import net.minecraft.world.level.levelgen.feature.BlockPileFeature;
import net.minecraft.world.level.levelgen.feature.BlockReplacement;
import net.minecraft.world.level.levelgen.feature.DiskFeature;
import net.minecraft.world.level.levelgen.feature.FallenTreeFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.GeodeFeature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.MultifaceGrowthFeature;
import net.minecraft.world.level.levelgen.feature.NoOpFeature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.RandomSelectorFeature;
import net.minecraft.world.level.levelgen.feature.ReplaceBlockFeature;
import net.minecraft.world.level.levelgen.feature.SculkPatchFeature;
import net.minecraft.world.level.levelgen.feature.SequenceFeature;
import net.minecraft.world.level.levelgen.feature.SimpleBlockFeature;
import net.minecraft.world.level.levelgen.feature.SimpleRandomSelectorFeature;
import net.minecraft.world.level.levelgen.feature.SpringFeature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.VegetationPatchFeature;
import net.minecraft.world.level.levelgen.feature.WaterloggedVegetationPatchFeature;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.WeightedRandomSelectorFeature;
import net.minecraft.world.level.levelgen.feature.featuresize.ThreeLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.DarkOakFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FancyFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.RandomSpreadFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.rootplacers.AboveRootPlacement;
import net.minecraft.world.level.levelgen.feature.rootplacers.MangroveRootPlacement;
import net.minecraft.world.level.levelgen.feature.rootplacers.MangroveRootPlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.DualNoiseProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.NoiseThresholdProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RandomizedIntStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.feature.treedecorators.AlterGroundDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.AttachedToLeavesDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.AttachedToLogsDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.CreakingHeartDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.LeaveVineDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.PaleMossDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TrunkVineDecorator;
import net.minecraft.world.level.levelgen.feature.trunkplacers.CherryTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.DarkOakTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.FancyTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.UpwardsBranchingTrunkPlacer;
import net.minecraft.world.level.levelgen.placement.CaveSurface;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.OffsetPlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.SurfaceWaterDepthFilter;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockStateMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RandomBlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.material.Fluids;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * The features the mod changes or adds: what each places, not where (VersusPlacedFeatures). Ids as in VersusRecipes ("pv:"
 * for the mod's). A feature, placed feature or block state provider named by id is vanilla's or the mod's.
 */
public class VersusFeatures extends FabricDynamicRegistryProvider {

    public VersusFeatures(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Features";
    }

    /** The mod's own features (those vanilla lacks), known to the generator so that other data can name them. */
    static void bootstrap(BootstrapContext<Feature> context) {
        new Definitions(context.lookup(Registries.FEATURE), context.lookup(Registries.PLACED_FEATURE),
                context.lookup(Registries.BLOCK_STATE_PROVIDER), context.lookup(Registries.BLOCK), context.lookup(Registries.BIOME),
                context::register).own();
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        Definitions definitions = new Definitions(entries.getLookup(Registries.FEATURE), entries.getLookup(Registries.PLACED_FEATURE),
                entries.getLookup(Registries.BLOCK_STATE_PROVIDER), entries.getLookup(Registries.BLOCK), entries.getLookup(Registries.BIOME),
                entries::add);
        definitions.vanillas();
        definitions.own();
    }

    /** Always this block (its default state). */
    private static Holder<BlockStateProvider> simple(Block block) {
        return BlockStateProvider.holderOf(block);
    }

    /** Always this state. */
    private static Holder<BlockStateProvider> simple(BlockState state) {
        return BlockStateProvider.holderOf(state);
    }

    /** One of these states, by weight. */
    @SafeVarargs
    private static Holder<BlockStateProvider> weighted(Weighted<BlockState>... states) {
        return Holder.direct(new WeightedStateProvider(WeightedList.of(states)));
    }

    /** These blocks' default states. */
    private static List<BlockState> states(Block... blocks) {
        return Stream.of(blocks).map(Block::defaultBlockState).toList();
    }

    /** A noise of one octave, the first this one. */
    private static NormalNoise noise(int octave) {
        return NormalNoise.builder().setBaseOctave(octave).build();
    }

    /** An ore vein of this size, the chance a block touching air is left out, and what replaces what. */
    private static OreFeature ore(int size, float discardChanceOnAirExposure, BlockReplacement... targets) {
        return new OreFeature(List.of(targets), size, discardChanceOnAirExposure);
    }

    private static BlockReplacement replace(RuleTest target, Block block) {
        return BlockReplacement.replace(target, block.defaultBlockState());
    }

    /** A small rock of one body of this shape. */
    private static RockFeature rock(String shape) {
        return new RockFeature(VersusStructures.rock("{\"shape\": \"" + shape + "\"}", ""));
    }

    /** Leaves standing in a pool: persistent, so they don't decay away from logs, and waterlogged, so the pool stays whole around them. */
    private static SimpleBlockFeature inWater(Block leaves) {
        return new SimpleBlockFeature(simple(leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)
                .setValue(LeavesBlock.WATERLOGGED, true)));
    }

    /** The features, written to the generator's registries or to the pack: what they name by id comes from the lookups. */
    private record Definitions(HolderGetter<Feature> features, HolderGetter<PlacedFeature> placedFeatures,
            HolderGetter<BlockStateProvider> providers, HolderGetter<Block> blockTags, HolderGetter<Biome> biomes,
            BiConsumer<ResourceKey<Feature>, Feature> output) {

        /** Vanilla's, changed. */
        void vanillas() {
            feature("amethyst_geode", new GeodeFeature(new GeodeBlockSettings(simple(Blocks.AIR), simple(Blocks.AMETHYST_BLOCK),
                    simple(Blocks.BUDDING_AMETHYST), simple(Blocks.CALCITE), simple(Blocks.TUFF),
                    states(Blocks.SMALL_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD, Blocks.LARGE_AMETHYST_BUD, Blocks.AMETHYST_CLUSTER),
                    blocks(BlockTags.FEATURES_CANNOT_REPLACE), blocks(BlockTags.GEODE_INVALID_BLOCKS)), new GeodeLayerSettings(1.7, 2.2, 3.2, 4.2),
                    new GeodeCrackSettings(0.95, 2.0, 2), 0.35, 0.083, true,
                    pickInt(w(ConstantInt.of(1), 6), w(ConstantInt.of(4), 3), w(ConstantInt.of(5), 1), w(ConstantInt.of(6), 2)), UniformInt.of(3, 4),
                    UniformInt.of(1, 2), -16, 16, 0.05, 1));
            feature("clay_pool_with_dripleaves", new WaterloggedVegetationPatchFeature(blocks(BlockTags.LUSH_GROUND_REPLACEABLE),
                    simple(block("pv:gray_mud")), inlinePlaced(feature("dripleaf")), CaveSurface.FLOOR, ConstantInt.of(3), 0.8F, 5, 0.1F,
                    UniformInt.of(4, 7), 0.7F));
            feature("clay_with_dripleaves", new VegetationPatchFeature(blocks(BlockTags.LUSH_GROUND_REPLACEABLE), simple(block("pv:gray_clay")),
                    inlinePlaced(feature("dripleaf")), CaveSurface.FLOOR, ConstantInt.of(3), 0.8F, 2, 0.05F, UniformInt.of(4, 7), 0.7F));
            feature("crimson_roots", new SimpleBlockFeature(weighted(w(Blocks.CRIMSON_ROOTS, 1), w(Blocks.NETHER_WART, 1))));
            feature("dark_forest_vegetation", selector("oak_leaf_litter", choice(inlinePlaced(feature("pv:dark_forest_moss_patch")), 0.035F),
                    choice(inlinePlaced(feature("huge_brown_mushroom")), 0.025F), choice("dark_oak_checked", 0.35F),
                    choice("pv:dark_oak_with_vines_checked", 0.05F), choice("fancy_oak_checked", 0.1F), choice("dark_oak_leaf_litter", 0.05F),
                    choice("fallen_birch_tree", 0.0025F), choice("birch_leaf_litter", 0.05F), choice("fallen_oak_tree", 0.0125F)));
            feature("disk_clay", new DiskFeature(Holder.direct(new RuleBasedStateProvider(simple(block("pv:gray_mud")), List.of())),
                    matchesBlocks(Blocks.DIRT, Blocks.CLAY), UniformInt.of(2, 3), 1));
            feature("disk_sand", new DiskFeature(Holder.direct(new RuleBasedStateProvider(weighted(w(block("pv:brown_mud"), 10),
                    w(Blocks.SUSPICIOUS_SAND, 1), w(Blocks.SAND, 120)),
                    List.of(new RuleBasedStateProvider.Rule(matchesBlocks(new Vec3i(0, -1, 0), List.of(Blocks.AIR)), simple(Blocks.SANDSTONE))))),
                    matchesBlocks(Blocks.DIRT, Blocks.GRASS_BLOCK), UniformInt.of(2, 6), 2));
            feature("fallen_birch_tree", new FallenTreeFeature(simple(Blocks.BIRCH_LOG), UniformInt.of(5, 8), List.of(),
                    List.of(new AttachedToLogsDecorator(0.1F, simple(Blocks.BROWN_MUSHROOM), List.of(Direction.UP)))));
            feature("fallen_jungle_tree", new FallenTreeFeature(simple(Blocks.JUNGLE_LOG), UniformInt.of(4, 11),
                    List.of(TrunkVineDecorator.INSTANCE),
                    List.of(new AttachedToLogsDecorator(0.1F, simple(Blocks.BROWN_MUSHROOM), List.of(Direction.UP)))));
            feature("fallen_oak_tree", new FallenTreeFeature(simple(Blocks.OAK_LOG), UniformInt.of(4, 7), List.of(TrunkVineDecorator.INSTANCE),
                    List.of(new AttachedToLogsDecorator(0.1F, simple(Blocks.BROWN_MUSHROOM), List.of(Direction.UP)))));
            feature("fallen_spruce_tree", new FallenTreeFeature(simple(Blocks.SPRUCE_LOG), UniformInt.of(6, 10), List.of(),
                    List.of(new AttachedToLogsDecorator(0.1F, simple(Blocks.BROWN_MUSHROOM), List.of(Direction.UP)))));
            feature("fallen_super_birch_tree", new FallenTreeFeature(simple(Blocks.BIRCH_LOG), UniformInt.of(5, 15), List.of(),
                    List.of(new AttachedToLogsDecorator(0.1F, simple(Blocks.BROWN_MUSHROOM), List.of(Direction.UP)))));
            feature("fancy_oak_bees", new TreeFeature(simple(Blocks.OAK_LOG), new CherryTrunkPlacer(7, 2, 0,
                    pickInt(w(ConstantInt.of(2), 1), w(ConstantInt.of(3), 1), w(ConstantInt.of(3), 1)), UniformInt.of(2, 3), UniformInt.of(-4, -3),
                    UniformInt.of(-1, 0)), simple(Blocks.OAK_LEAVES), new FancyFoliagePlacer(ConstantInt.of(3), ConstantInt.of(1), 2),
                    Optional.empty(), new TwoLayersFeatureSize(1, 0, 2, OptionalInt.empty()), List.of(new BeehiveDecorator(1F)), true,
                    simple(Blocks.DIRT)));
            feature("fancy_oak_bees_005", new TreeFeature(simple(Blocks.OAK_LOG), new CherryTrunkPlacer(7, 2, 0,
                    pickInt(w(ConstantInt.of(2), 1), w(ConstantInt.of(3), 1), w(ConstantInt.of(3), 1)), UniformInt.of(2, 3), UniformInt.of(-4, -3),
                    UniformInt.of(-1, 0)), simple(Blocks.OAK_LEAVES), new FancyFoliagePlacer(ConstantInt.of(3), ConstantInt.of(1), 2),
                    Optional.empty(), new TwoLayersFeatureSize(1, 0, 2, OptionalInt.empty()), List.of(new BeehiveDecorator(0.05F)), true,
                    simple(Blocks.DIRT)));
            feature("flower_flower_forest", new SimpleBlockFeature(Holder.direct(new NoiseThresholdProvider(2345L, noise(0), 0.020833334F, 0F,
                    0.45454545454545453F, Blocks.ORANGE_TULIP.defaultBlockState(),
                    states(Blocks.CORNFLOWER, Blocks.DANDELION, block("pv:clovers"), Blocks.AZURE_BLUET, block("pv:clovers"), Blocks.RED_TULIP),
                    states(Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY)))));
            feature("flower_meadow", new SimpleBlockFeature(Holder.direct(new DualNoiseProvider(new InclusiveRange<>(1, 1), noise(-10), 1F, 2345L,
                    noise(-3), 1F, states(Blocks.TALL_GRASS, block("pv:clovers"), Blocks.AZURE_BLUET, Blocks.DANDELION, Blocks.OXEYE_DAISY,
                            Blocks.SHORT_GRASS, block("pv:clovers"), block("pv:clovers"))))));
            feature("flower_plain", new SimpleBlockFeature(Holder.direct(new NoiseThresholdProvider(2345L, noise(0), 0.005F, -0.8F, 0.33333334F,
                    Blocks.DANDELION.defaultBlockState(), states(Blocks.DANDELION, Blocks.ORANGE_TULIP, Blocks.RED_TULIP, Blocks.DANDELION),
                    states(Blocks.AZURE_BLUET, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.DANDELION)))));
            feature("forest_flowers", new SimpleRandomSelectorFeature(HolderSet.direct(inlinePlaced(new SimpleBlockFeature(weighted(w(
                    Blocks.ROSE_BUSH, 4), w(Blocks.POPPY, 1))), CountPlacement.of(96),
                    OffsetPlacement.of(UniformInt.of(-7, 7), UniformInt.of(-3, 3)), where(matchesBlocks(Blocks.AIR))),
                    inlinePlaced(new SimpleBlockFeature(weighted(w(Blocks.SHORT_GRASS, 1), w(Blocks.DANDELION, 1), w(Blocks.OXEYE_DAISY, 2),
                            w(Blocks.AZURE_BLUET, 6))), CountPlacement.of(96), OffsetPlacement.of(UniformInt.of(-8, 8), UniformInt.of(-3, 3)),
                            where(matchesBlocks(Blocks.AIR))))));
            feature("glow_lichen", new VegetationPatchFeature(blocks(BlockTags.STONE_ORE_REPLACEABLES), simple(Blocks.STONE),
                    inlinePlaced(feature("glow_lichen_vegetation")), CaveSurface.CEILING, UniformInt.of(1, 2), 0F, 5, 0.3F, UniformInt.of(3, 5), 0F));
            feature("moss_vegetation", new SimpleBlockFeature(weighted(w(Blocks.FLOWERING_AZALEA, 4), w(Blocks.AZALEA, 7), w(Blocks.SHORT_GRASS, 50),
                    w(Blocks.TALL_GRASS, 10))));
            feature("ore_andesite", ore(48, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.2F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.08F), block("pv:gray_clay")),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.ANDESITE)));
            feature("ore_blackstone", ore(12, 0.2F, replace(new BlockMatchTest(Blocks.NETHERRACK), Blocks.BLACKSTONE)));
            feature("ore_clay", ore(33, 0F, replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), block("pv:gray_clay"))));
            feature("ore_coal", ore(12, 0.3F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.2F), Blocks.COAL_ORE),
                    replace(new RandomBlockMatchTest(Blocks.DEEPSLATE, 0.2F), Blocks.DEEPSLATE_COAL_ORE),
                    replace(new RandomBlockMatchTest(Blocks.DEEPSLATE, 0.5F), Blocks.DEEPSLATE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.2F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.2F), Blocks.DIRT),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), block("pv:brown_clay"))));
            feature("ore_copper_small", ore(14, 0.2F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.5F), block("light_gray_terracotta")),
                    replace(new BlockMatchTest(Blocks.STONE), Blocks.COPPER_ORE)));
            feature("ore_diamond_medium", ore(9, 0.5F, replace(new BlockMatchTest(Blocks.GRAVEL), Blocks.DIAMOND_ORE),
                    replace(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), Blocks.DIAMOND_ORE),
                    replace(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), Blocks.DEEPSLATE_DIAMOND_ORE)));
            feature("ore_diamond_small", ore(7, 0.8F, replace(new BlockMatchTest(Blocks.GRAVEL), Blocks.DIAMOND_ORE),
                    replace(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), Blocks.DIAMOND_ORE),
                    replace(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), Blocks.DEEPSLATE_DIAMOND_ORE)));
            feature("ore_diorite", ore(40, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.1F), Blocks.CALCITE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.DIORITE)));
            feature("ore_dirt", new MudPatchFeature(true, UniformInt.of(3, 12)));
            feature("ore_granite", ore(40, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.05F), Blocks.COPPER_ORE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), block("light_gray_terracotta"))));
            feature("ore_gravel", ore(33, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.015F), Blocks.SUSPICIOUS_GRAVEL),
                    replace(new RandomBlockMatchTest(Blocks.DEEPSLATE, 0.01F), Blocks.SUSPICIOUS_GRAVEL),
                    replace(new RandomBlockMatchTest(Blocks.GRAVEL, 0.015F), Blocks.SUSPICIOUS_GRAVEL),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.GRAVEL)));
            feature("ore_iron", ore(32, 0.4F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.05F), Blocks.IRON_ORE),
                    replace(new RandomBlockMatchTest(Blocks.DEEPSLATE, 0.1F), Blocks.DEEPSLATE_IRON_ORE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.TUFF)));
            feature("ore_iron_small", ore(24, 0.3F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.2F), Blocks.IRON_ORE),
                    replace(new RandomBlockMatchTest(Blocks.DEEPSLATE, 0.2F), Blocks.DEEPSLATE_IRON_ORE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.TUFF)));
            feature("ore_lapis", ore(5, 0.925F, replace(new TagMatchTest(BlockTags.STONE_ORE_REPLACEABLES), Blocks.LAPIS_ORE),
                    replace(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), Blocks.DEEPSLATE_LAPIS_ORE)));
            feature("ore_tuff", ore(64, 0.4F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.02F), Blocks.IRON_ORE),
                    replace(new RandomBlockMatchTest(Blocks.DEEPSLATE, 0.03F), Blocks.COBBLED_DEEPSLATE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.TUFF)));
            feature("pale_garden_vegetation",
                    selector("pale_oak_checked", choice("pale_oak_creaking_checked", 0.3F), choice("pale_oak_checked", 0.7F)));
            feature("sugar_cane", new BlockColumnFeature(List.of(new BlockColumnFeature.Layer(pickInt(w(ConstantInt.of(1), 3),
                    w(ConstantInt.of(0), 1)), simple(Blocks.SUGAR_CANE.defaultBlockState().setValue(SugarCaneBlock.AGE, 15))),
                    new BlockColumnFeature.Layer(ConstantInt.of(1), Holder.direct(new RandomizedIntStateProvider(simple(Blocks.SUGAR_CANE), "age",
                            pickInt(w(ConstantInt.of(14), 5), w(UniformInt.of(3, 10), 3), w(UniformInt.of(0, 2), 2)))))),
                    Direction.UP, matchesTag(BlockTags.AIR), false));
            feature("sulfur_pool", new SequenceFeature(HolderSet.direct(inlinePlaced(new LakeFeature(simple(Blocks.WATER), simple(Blocks.SULFUR),
                    not(matchesBlocks(Blocks.SULFUR_SPIKE)), not(matchesTag(BlockTags.FEATURES_CANNOT_REPLACE)),
                    not(matchesTag(BlockTags.LAVA_POOL_STONE_CANNOT_REPLACE)))), inlinePlaced(new PoolGeysersFeature(simple(
                            Blocks.POTENT_SULFUR.defaultBlockState().setValue(PotentSulfurBlock.STATE, PotentSulfurState.DORMANT)),
                            simple(Blocks.MAGMA_BLOCK), 0.3333F, 6, not(matchesTag(BlockTags.LAVA_POOL_STONE_CANNOT_REPLACE)))))));
            feature("trees_birch", selector("oak_bees_002", choice("spruce", 0.2F), choice("fallen_spruce_tree", 0.0125F),
                    choice("birch_bees_002", 0.35F), choice("fallen_birch_tree", 0.0125F)));
            feature("trees_savanna",
                    selector("acacia_checked", choice("jungle_bush", 0.2F), choice("oak_checked", 0.55F), choice("fallen_oak_tree", 0.0125F)));
            feature("trees_sparse_jungle",
                    selector("jungle_tree", choice("fancy_oak_checked", 0.05F), choice("jungle_bush", 0.45F), choice("oak_checked", 0.2F)));
        }

        /** The mod's own. */
        void own() {
            feature("fancy_oak_bees_0002", new TreeFeature(simple(Blocks.OAK_LOG), new CherryTrunkPlacer(7, 2, 0,
                    pickInt(w(ConstantInt.of(2), 1), w(ConstantInt.of(3), 1), w(ConstantInt.of(3), 1)), UniformInt.of(2, 3), UniformInt.of(-4, -3),
                    UniformInt.of(-1, 0)), simple(Blocks.OAK_LEAVES), new FancyFoliagePlacer(ConstantInt.of(3), ConstantInt.of(1), 2),
                    Optional.empty(), new TwoLayersFeatureSize(1, 0, 2, OptionalInt.empty()), List.of(new BeehiveDecorator(0.02F)), true,
                    simple(Blocks.DIRT)));
            feature("glow_lichen_vegetation", new MultifaceGrowthFeature(Blocks.GLOW_LICHEN, 1, false, true, false, 0F, blocks(Blocks.STONE)));
            feature("lake_lava_surface", selector("pv:stone_overhangs_no_decoration", choice("pv:stone_overhangs_short", 0.2F),
                    choice("pv:stone_overhangs_pillars", 0.1F)));
            feature("ore_diorite_lower", ore(32, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.4F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.2F), block("pv:brown_mud")),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), block("pv:brown_clay"))));
            feature("ore_granite_lower", ore(64, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.15F), Blocks.TERRACOTTA),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.05F), Blocks.COPPER_ORE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.GRANITE)));
            feature("patch_grass_forest", new SimpleBlockFeature(weighted(w(Blocks.SHORT_GRASS, 32))));
            feature("patch_grass_plain", selector(inlinePlaced(feature("grass")),
                    choice(inlinePlaced(feature("pv:patch_wheat_grass_plains")), 0.075F),
                    choice(inlinePlaced(feature("pv:patch_wheat_grass")), 0.125F)));
            feature("patch_grass_savanna", selector(inlinePlaced(feature("grass")),
                    choice(inlinePlaced(feature("pv:patch_wheat_grass_savanna")), 0.1F),
                    choice(inlinePlaced(feature("pv:patch_wheat_grass")), 0.2F)));
            feature("patch_leaf_litter", new SimpleBlockFeature(weighted(w(Blocks.LEAF_LITTER, 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState().setValue(LeafLitterBlock.FACING, Direction.EAST), 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState().setValue(LeafLitterBlock.FACING, Direction.SOUTH), 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState().setValue(LeafLitterBlock.FACING, Direction.WEST), 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState().setValue(BlockStateProperties.SEGMENT_AMOUNT, 2), 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState()
                            .setValue(LeafLitterBlock.FACING, Direction.EAST)
                            .setValue(BlockStateProperties.SEGMENT_AMOUNT, 2), 1), w(Blocks.LEAF_LITTER.defaultBlockState()
                                    .setValue(LeafLitterBlock.FACING, Direction.SOUTH)
                                    .setValue(BlockStateProperties.SEGMENT_AMOUNT, 2), 1), w(Blocks.LEAF_LITTER.defaultBlockState()
                                            .setValue(LeafLitterBlock.FACING, Direction.WEST)
                                            .setValue(BlockStateProperties.SEGMENT_AMOUNT, 2), 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState().setValue(BlockStateProperties.SEGMENT_AMOUNT, 3), 1),
                    w(Blocks.LEAF_LITTER.defaultBlockState()
                            .setValue(LeafLitterBlock.FACING, Direction.EAST)
                            .setValue(BlockStateProperties.SEGMENT_AMOUNT, 3), 1), w(Blocks.LEAF_LITTER.defaultBlockState()
                                    .setValue(LeafLitterBlock.FACING, Direction.SOUTH)
                                    .setValue(BlockStateProperties.SEGMENT_AMOUNT, 3), 1), w(Blocks.LEAF_LITTER.defaultBlockState()
                                            .setValue(LeafLitterBlock.FACING, Direction.WEST)
                                            .setValue(BlockStateProperties.SEGMENT_AMOUNT, 3), 1))));
            feature("pv:birch_taiga_vegetation", selector("spruce_checked", choice("fallen_spruce_tree", 0.0125F),
                    choice("fallen_birch_tree", 0.0025F), choice("oak_checked", 0.05F), choice("birch_checked", 0.25F),
                    choice("pine_checked", 0.2F)));
            feature("pv:caves/badlands_cave_ceiling", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-4), 1F, 0F, 0.5F, block("gray_terracotta").defaultBlockState(),
                            states(Blocks.STONE, Blocks.STONE, block("light_gray_terracotta"), Blocks.TERRACOTTA),
                            states(Blocks.TERRACOTTA, block("light_gray_terracotta"), Blocks.STONE, Blocks.STONE))),
                    inlinePlaced(feature("pv:caves/badlands_cave_ceiling_vegetation"),
                            where(new MatchingBlocksPredicate(Vec3i.ZERO, blocks(BlockTags.AIR)))), CaveSurface.CEILING, UniformInt.of(2, 6), 0F, 5,
                    0.001F, UniformInt.of(4, 7), 0.3F));
            feature("pv:caves/badlands_cave_ceiling_vegetation", new SimpleBlockFeature(simple(Blocks.COBWEB)));
            feature("pv:caves/badlands_cave_floor", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-4), 1F, 0F, 0.5F, Blocks.TERRACOTTA.defaultBlockState(),
                            states(Blocks.STONE, Blocks.STONE, block("light_gray_terracotta")),
                            states(block("light_gray_terracotta"), Blocks.STONE, Blocks.STONE))), inlinePlaced(feature(
                                    "pv:caves/badlands_cave_floor_vegetation"), CountPlacement.of(8),
                                    OffsetPlacement.of(UniformInt.of(-5, 5), UniformInt.of(-1, 1)), where(matchesBlocks(Blocks.AIR))),
                    CaveSurface.FLOOR, ConstantInt.of(4), 0F, 5, 0.005F, UniformInt.of(4, 7), 0.3F));
            feature("pv:caves/badlands_cave_floor_vegetation", new SimpleBlockFeature(simple(Blocks.DEAD_BUSH)));
            feature("pv:caves/badlands_gold_vein", ore(64, 0.1F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.65F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.32F), block("yellow_terracotta")),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.08F), Blocks.GOLD_ORE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.008F), Blocks.RAW_GOLD_BLOCK)));
            feature("pv:caves/creeper_caves_ceiling_vegetation", selector(inlinePlaced(new SimpleBlockFeature(simple(Blocks.GLOW_LICHEN))),
                    choice(inlinePlaced(new BlockColumnFeature(List.of(new BlockColumnFeature.Layer(BiasedToBottomInt.of(0, 3),
                            simple(Blocks.PALE_HANGING_MOSS.defaultBlockState().setValue(HangingMossBlock.TIP, false))),
                            new BlockColumnFeature.Layer(ConstantInt.of(1), simple(Blocks.PALE_HANGING_MOSS))),
                            Direction.DOWN, replaceable(), true)), 0.25F), choice(inlinePlaced(new SimpleBlockFeature(simple(block(
                                    "pv:creeper_spore_blossom")), true),
                                    where(matchesBlocks(new Vec3i(0, 1, 0), List.of(Blocks.MOSS_BLOCK, block("lime_terracotta"))))),
                                    0.2F), choice(inlinePlaced(new SimpleBlockFeature(simple(Blocks.SPORE_BLOSSOM))), 0.05F)));
            feature("pv:caves/creeper_desert_patch", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-4), 1F, 0F, 0.42857142857142855F,
                            block("light_gray_terracotta").defaultBlockState(), states(Blocks.STONE, Blocks.STONE, Blocks.SAND, Blocks.SAND),
                            states(Blocks.SAND, Blocks.STONE, Blocks.STONE))), inlinePlaced(feature("pv:caves/badlands_cave_floor_vegetation"),
                                    CountPlacement.of(16), OffsetPlacement.of(UniformInt.of(-5, 5), UniformInt.of(-1, 1)),
                                    where(matchesBlocks(Blocks.AIR))), CaveSurface.FLOOR, ConstantInt.of(4), 0F, 5, 0.005F, UniformInt.of(4, 7),
                    0.3F));
            feature("pv:caves/creeper_moss_patch", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-4), 1F, 0F, 0.5F, Blocks.PALE_MOSS_BLOCK.defaultBlockState(),
                            states(Blocks.STONE, Blocks.STONE, Blocks.STONE, Blocks.GRAVEL, Blocks.PALE_MOSS_BLOCK),
                            states(Blocks.MOSS_BLOCK, Blocks.MOSS_BLOCK, Blocks.PALE_MOSS_BLOCK, Blocks.STONE, Blocks.STONE))),
                    inlinePlaced(feature("moss_patch")), CaveSurface.FLOOR, ConstantInt.of(4), 0F, 5, 0.005F, UniformInt.of(4, 7), 0.2F));
            feature("pv:caves/creeper_moss_patch_ceiling", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-4), 1F, 0F, 0.46153846153846156F, Blocks.MOSS_BLOCK.defaultBlockState(),
                            states(Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.STONE, Blocks.PALE_MOSS_BLOCK, Blocks.MOSS_BLOCK,
                                    block("lime_terracotta")),
                            states(Blocks.MOSS_BLOCK, Blocks.PALE_MOSS_BLOCK, Blocks.PALE_MOSS_BLOCK, Blocks.STONE, Blocks.STONE, Blocks.STONE))),
                    placed("pv:caves/creeper_caves_ceiling_vegetation"), CaveSurface.CEILING, UniformInt.of(2, 5), 0F, 5, 0.1F, UniformInt.of(4, 7),
                    0.3F));
            feature("pv:caves/deep_rare_sculk_patch", new SculkPatchFeature(15, 48, 48, 1, 1));
            feature("pv:caves/mushroom_caves_mycelium", new VegetationPatchFeature(blocks(BlockTags.BASE_STONE_OVERWORLD), simple(Blocks.MYCELIUM),
                    inlinePlaced(feature("brown_mushroom")), CaveSurface.FLOOR, ConstantInt.of(1), 0F, 5, 0.2F, UniformInt.of(2, 5), 0.3F));
            feature("pv:caves/mushroom_rings", new MushroomRingFeature(UniformInt.of(3, 6)));
            feature("pv:caves/ore_copper_green", ore(14, 0.2F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.6F), block("green_terracotta")),
                    replace(new BlockMatchTest(Blocks.STONE), Blocks.COPPER_ORE)));
            feature("pv:caves/ore_copper_orange", ore(14, 0.2F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.6F), Blocks.TERRACOTTA),
                    replace(new BlockMatchTest(Blocks.STONE), Blocks.COPPER_ORE)));
            feature("pv:caves/ore_terracotta_and_copper_gray", ore(40, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.03F), Blocks.COPPER_ORE),
                    replace(new TagMatchTest(BlockTags.DEEPSLATE_ORE_REPLACEABLES), block("cyan_terracotta"))));
            feature("pv:caves/ore_terracotta_and_copper_green", ore(40, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.03F), Blocks.COPPER_ORE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), block("green_terracotta"))));
            feature("pv:caves/ore_terracotta_and_copper_orange", ore(40, 0F, replace(new RandomBlockMatchTest(Blocks.STONE, 0.3F), Blocks.STONE),
                    replace(new RandomBlockMatchTest(Blocks.STONE, 0.03F), Blocks.COPPER_ORE),
                    replace(new TagMatchTest(BlockTags.BASE_STONE_OVERWORLD), Blocks.TERRACOTTA)));
            feature("pv:caves/pale_grotto_ceiling_moss", new VegetationPatchFeature(blocks(BlockTags.BASE_STONE_OVERWORLD),
                    simple(Blocks.PALE_MOSS_BLOCK), inlinePlaced(feature("pv:caves/pale_grotto_ceiling_vegetation")), CaveSurface.CEILING,
                    ConstantInt.of(1), 0F, 5, 0.35F, UniformInt.of(3, 6), 0.4F));
            feature("pv:caves/pale_grotto_ceiling_vegetation", selector(inlinePlaced(new SimpleBlockFeature(simple(Blocks.PALE_MOSS_CARPET))),
                    choice(inlinePlaced(new BlockColumnFeature(List.of(new BlockColumnFeature.Layer(BiasedToBottomInt.of(0, 4),
                            simple(Blocks.PALE_HANGING_MOSS.defaultBlockState().setValue(HangingMossBlock.TIP, false))),
                            new BlockColumnFeature.Layer(ConstantInt.of(1), simple(Blocks.PALE_HANGING_MOSS))),
                            Direction.DOWN, replaceable(), true)), 0.9F)));
            feature("pv:caves/pale_grotto_floor_moss", new VegetationPatchFeature(blocks(BlockTags.BASE_STONE_OVERWORLD),
                    simple(Blocks.PALE_MOSS_BLOCK), inlinePlaced(feature("pv:pale_moss_patch_vegetation")), CaveSurface.FLOOR, ConstantInt.of(1), 0F,
                    5, 0.15F, UniformInt.of(3, 6), 0.4F));
            feature("pv:caves/pale_grotto_pillars", new StoneStalagtiteFeature(32, 0.5F, 0.8F, 0.1F));
            feature("pv:caves/pale_grotto_trees",
                    selector(inlinePlaced(feature("pv:pale_grotto_stump")), choice(inlinePlaced(feature("pv:pale_grotto_heart_tree")), 0.95F)));
            feature("pv:caves/patch_of_bile_withering", new VegetationPatchFeature(blocks(BlockTags.DEEPSLATE_ORE_REPLACEABLES),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-6), 1F, 0F, 0.5F, Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                            states(Blocks.DEEPSLATE), states(Blocks.DEEPSLATE))), inlinePlaced(feature(
                                    "pv:caves/patch_of_bile_withering_vegetation"), CountPlacement.of(8),
                                    OffsetPlacement.of(UniformInt.of(-3, 3), UniformInt.of(-1, 1)),
                                    where(allOf(matchesBlocks(Blocks.AIR), matchesBlocks(new Vec3i(0, -1, 0), List.of(Blocks.COBBLED_DEEPSLATE))))),
                    CaveSurface.FLOOR, UniformInt.of(1, 2), 0F, 3, 0.2F, UniformInt.of(4, 7), 0.3F));
            feature("pv:caves/patch_of_bile_withering_vegetation", new SimpleBlockFeature(simple(block("pv:withering_bile"))));
            feature("pv:crimson_fungus_patch", new VegetationPatchFeature(blocks(blockTag("pv:crimson_patch_replaceable")),
                    simple(Blocks.CRIMSON_NYLIUM), inlinePlaced(feature("pv:crimson_fungus_patch_vegetation")), CaveSurface.FLOOR, ConstantInt.of(1),
                    0F, 4, 0.4F, UniformInt.of(2, 4), 0.3F));
            feature("pv:crimson_fungus_patch_vegetation", new SimpleBlockFeature(weighted(w(Blocks.CRIMSON_FUNGUS, 3), w(Blocks.CRIMSON_ROOTS, 2))));
            feature("pv:cypress", new TreeFeature(simple(Blocks.SPRUCE_LOG), new StraightTrunkPlacer(12, 1, 0), simple(Blocks.SPRUCE_LEAVES),
                    new CypressFoliagePlacer(ConstantInt.of(1), ConstantInt.of(0), simple(block("pv:cypress_leaves"))), Optional.empty(),
                    new TwoLayersFeatureSize(1, 0, 1), List.of(), true, provider("soil_beneath_tree")));
            feature("pv:dappled_taiga_vegetation", selector("spruce_checked", choice("fallen_spruce_tree", 0.0125F), choice("oak_checked", 0.05F),
                    choice("pv:dappled_trees", 0.25F), choice("pine_checked", 0.2F)));
            feature("pv:dappled_trees", new WeightedRandomSelectorFeature(WeightedList.of(w(placed("red_poplar_leaf_litter"), 200),
                    w(placed("orange_poplar_leaf_litter"), 240), w(placed("yellow_poplar_leaf_litter"), 90))));
            feature("pv:dark_birch_forest_vegetation", selector("oak_checked", choice("fallen_birch_tree", 0.0125F),
                    choice(inlinePlaced(feature("pv:dark_forest_moss_patch")), 0.065F), choice(inlinePlaced(feature("huge_brown_mushroom")), 0.01F),
                    choice("dark_oak_checked", 0.3F), choice("birch_bees_0002", 0.3F), choice("fancy_oak_checked", 0.1F)));
            feature("pv:dark_forest_moss_patch", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    Holder.direct(new NoiseThresholdProvider(0L, noise(-6), 1F, 0F, 0.3333333333333333F, Blocks.MOSS_BLOCK.defaultBlockState(),
                            states(Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK), states(Blocks.GRASS_BLOCK))), inlinePlaced(feature("grass")),
                    CaveSurface.FLOOR, ConstantInt.of(1), 0F, 5, 0.075F, UniformInt.of(4, 7), 0.3F));
            feature("pv:dark_oak_with_vines_checked", new TreeFeature(simple(Blocks.DARK_OAK_LOG), new DarkOakTrunkPlacer(6, 2, 1),
                    simple(Blocks.DARK_OAK_LEAVES), new DarkOakFoliagePlacer(ConstantInt.of(0), ConstantInt.of(0)), Optional.empty(),
                    new ThreeLayersFeatureSize(1, 1, 0, 1, 2, OptionalInt.empty()),
                    List.of(TrunkVineDecorator.INSTANCE, new LeaveVineDecorator(0.05F)), true, simple(Blocks.DIRT)));
            feature("pv:dark_taiga_forest_vegetation", selector("oak_checked", choice("fallen_spruce_tree", 0.0125F),
                    choice(inlinePlaced(feature("disk_gravel"), CountPlacement.of(3)), 0.1F), choice("dark_oak_checked", 0.2F),
                    choice("pine_checked", 0.2F), choice("spruce_checked", 0.3F), choice("birch_bees_0002", 0.1F)));
            feature("pv:desert_patch_dirt", new VegetationPatchFeature(blocks(BlockTags.SAND), weighted(w(Blocks.DIRT, 40),
                    w(Blocks.ROOTED_DIRT, 20), w(block("pv:brown_clay"), 10), w(Blocks.SAND, 80), w(Blocks.SUSPICIOUS_SAND, 1)),
                    inlinePlaced(feature("grass")), CaveSurface.FLOOR, ConstantInt.of(3), 0F, 5, 0.1F, UniformInt.of(3, 5), 0.3F));
            feature("pv:desert_patch_packed_mud", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    weighted(w(Blocks.DIRT, 80), w(Blocks.ROOTED_DIRT, 20), w(block("pv:brown_clay"), 60), w(Blocks.SAND, 10),
                            w(Blocks.SUSPICIOUS_SAND, 1)), inlinePlaced(feature("grass")), CaveSurface.FLOOR, ConstantInt.of(3), 0F, 5, 0.5F,
                    UniformInt.of(3, 7), 0.3F));
            feature("pv:desert_patch_packed_mud_ceiling", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE),
                    simple(block("pv:brown_clay")), inlinePlaced(feature("dripstone_cluster")), CaveSurface.CEILING, UniformInt.of(1, 2), 0F, 5,
                    0.08F, UniformInt.of(3, 7), 0.3F));
            feature("pv:desert_patch_vegetation", selector("pv:desert_patch_dirt", choice("pv:desert_patch_oasis", 0.4F)));
            feature("pv:desert_sediment_blocks_1", ore(18, 0.1F, replace(new BlockMatchTest(Blocks.SANDSTONE), Blocks.TERRACOTTA),
                    replace(new BlockStateMatchTest(Blocks.SAND.defaultBlockState()), block("pv:brown_clay"))));
            feature("pv:desert_sediment_blocks_2", ore(10, 0.1F, replace(new BlockMatchTest(Blocks.SANDSTONE), Blocks.TERRACOTTA),
                    replace(new BlockStateMatchTest(Blocks.SAND.defaultBlockState()), block("light_gray_terracotta"))));
            feature("pv:desert_small_oasis", new WaterloggedVegetationPatchFeature(blocks(BlockTags.SAND),
                    weighted(w(Blocks.DIRT, 4), w(Blocks.ROOTED_DIRT, 2), w(block("pv:brown_clay"), 1)), inlinePlaced(feature("jungle_bush")),
                    CaveSurface.FLOOR, ConstantInt.of(3), 0.8F, 5, 0.08F, UniformInt.of(2, 5), 0.7F));
            feature("pv:flowers_mountainside_warm", new SimpleBlockFeature(Holder.direct(new DualNoiseProvider(new InclusiveRange<>(1, 1),
                    noise(-11), 1F, 2345L, noise(-3), 1F, states(Blocks.TALL_GRASS, Blocks.PINK_TULIP, Blocks.ORANGE_TULIP, Blocks.DANDELION,
                            Blocks.WHITE_TULIP, Blocks.SHORT_GRASS, Blocks.DANDELION, Blocks.OXEYE_DAISY, Blocks.SHORT_GRASS)))));
            feature("pv:flowers_savanna", new SimpleBlockFeature(Holder.direct(new DualNoiseProvider(new InclusiveRange<>(1, 1), noise(-12), 1F,
                    2345L, noise(-4), 1F, states(Blocks.DANDELION, Blocks.DANDELION, Blocks.DANDELION, Blocks.DANDELION, Blocks.CORNFLOWER,
                            Blocks.OXEYE_DAISY, Blocks.BUSH, Blocks.TALL_GRASS, block("pv:wild_wheat"), Blocks.SHORT_DRY_GRASS,
                            Blocks.TALL_DRY_GRASS, Blocks.TALL_DRY_GRASS, Blocks.TALL_DRY_GRASS, Blocks.TALL_GRASS, Blocks.TALL_GRASS,
                            Blocks.TALL_GRASS)))));
            feature("pv:great_oak", new TreeFeature(simple(Blocks.OAK_LOG), new FancyTrunkPlacer(10, 6, 0), simple(Blocks.OAK_LEAVES),
                    new FancyFoliagePlacer(ConstantInt.of(3), ConstantInt.of(4), 5), Optional.empty(),
                    new TwoLayersFeatureSize(0, 0, 0, OptionalInt.of(6)), List.of(TrunkVineDecorator.INSTANCE, new BeehiveDecorator(0.02F)), true,
                    provider("soil_beneath_tree")));
            feature("pv:marsh", marsh(Biomes.SWAMP, Blocks.ROOTED_DIRT, 0F, true));
            feature("pv:marsh_cold", marsh(CustomOverworldBiomes.COLD_SWAMP, Blocks.PODZOL, 0F, true));
            feature("pv:marsh_mangrove", marsh(CustomOverworldBiomes.MANGROVE_MARSH, Blocks.MUD, 0.1F, true));
            feature("pv:marsh_pale", marsh(CustomOverworldBiomes.PALE_SWAMP, Blocks.PALE_MOSS_BLOCK, 0F, true));
            feature("pv:marsh_rim", marsh(CustomOverworldBiomes.HUMID_OAK_FOREST, Blocks.ROOTED_DIRT, 0.25F, false));
            feature("pv:marsh_wetlands", marsh(CustomOverworldBiomes.GRASSY_WETLANDS, Blocks.ROOTED_DIRT, 0.2F, true));
            feature("pv:mud_pool_with_dirt", new WaterloggedVegetationPatchFeature(blocks(BlockTags.BASE_STONE_OVERWORLD),
                    Holder.direct(new NoiseThresholdProvider(4234L, noise(-3), 1F, 0F, 0.42857142857142855F,
                            block("pv:brown_mud").defaultBlockState(), states(Blocks.STONE, Blocks.DIRT, block("pv:brown_mud"), Blocks.WATER),
                            states(block("pv:brown_mud"), block("pv:brown_clay"), Blocks.STONE))),
                    inlinePlaced(feature("pv:mud_pool_with_dirt_vegetation")), CaveSurface.FLOOR, UniformInt.of(1, 3), 0.3F, 1, 0.8F,
                    UniformInt.of(2, 8), 0.1F));
            feature("pv:mud_pool_with_dirt_vegetation", new SimpleRandomSelectorFeature(HolderSet.direct(inlinePlaced(new SimpleBlockFeature(
                    Holder.direct(new RandomizedIntStateProvider(simple(Blocks.SUGAR_CANE), "age",
                            pickInt(w(ConstantInt.of(14), 5), w(UniformInt.of(3, 10), 3), w(UniformInt.of(0, 2), 2))))),
                    where(allOf(new MatchingBlocksPredicate(Vec3i.ZERO, blocks(BlockTags.AIR)),
                            matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud")))))), inlinePlaced(ore(32, 0F,
                                    replace(new RandomBlockMatchTest(Blocks.WATER, 0.5F), block("pv:brown_mud")),
                                    replace(new RandomBlockMatchTest(Blocks.WATER, 0.2F), block("pv:brown_clay")),
                                    replace(new RandomBlockMatchTest(Blocks.WATER, 0.2F), Blocks.STONE))),
                    inlinePlaced(new SpringFeature(Fluids.WATER.defaultFluidState(), true, 3, 1, blocks(block("pv:brown_mud")))))));
            feature("pv:mud_pool_with_wheat", new VegetationPatchFeature(blocks(BlockTags.BASE_STONE_OVERWORLD),
                    Holder.direct(new NoiseThresholdProvider(4234L, noise(-3), 1F, 0F, 0.4444444444444444F,
                            Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 15),
                            states(block("pv:brown_clay"), Blocks.DIRT, Blocks.DIRT, block("pv:brown_mud"), block("pv:brown_mud")),
                            states(block("pv:brown_mud"), block("pv:brown_mud"), Blocks.DIRT, block("pv:brown_clay")))),
                    inlinePlaced(feature("pv:mud_pool_with_wheat_vegetation")), CaveSurface.FLOOR, UniformInt.of(1, 3), 0F, 1, 0.3F,
                    UniformInt.of(1, 3), 0.3F));
            feature("pv:mud_pool_with_wheat_vegetation", new SimpleRandomSelectorFeature(HolderSet.direct(inlinePlaced(new SimpleBlockFeature(
                    weighted(w(block("pv:wheat_grass").defaultBlockState().setValue(WheatGrassBlock.IS_MUDDY, true), 32),
                            w(block("pv:wild_wheat").defaultBlockState().setValue(WheatGrassBlock.IS_MUDDY, true), 20), w(Blocks.SHORT_GRASS, 12),
                            w(Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 5), 4),
                            w(Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 4), 2),
                            w(Blocks.SUGAR_CANE.defaultBlockState().setValue(SugarCaneBlock.AGE, 14), 14),
                            w(Blocks.SUGAR_CANE.defaultBlockState().setValue(SugarCaneBlock.AGE, 8), 10),
                            w(Blocks.SUGAR_CANE.defaultBlockState().setValue(SugarCaneBlock.AGE, 2), 8))), where(allOf(new MatchingBlocksPredicate(
                                    Vec3i.ZERO, blocks(BlockTags.AIR)), matchesBlocks(new Vec3i(0, -1, 0), List.of(block("pv:brown_mud")))))),
                    inlinePlaced(new SpringFeature(Fluids.WATER.defaultFluidState(), true, 3, 1, blocks(block("pv:brown_mud")))))));
            feature("pv:nether_wart_patch", new VegetationPatchFeature(blocks(BlockTags.BASE_STONE_NETHER),
                    weighted(w(Blocks.NETHERRACK, 14), w(Blocks.SOUL_SAND, 6), w(Blocks.NETHER_WART_BLOCK, 1)),
                    inlinePlaced(feature("pv:nether_wart_patch_vegetation"), where(allOf(matchesBlocks(Blocks.AIR), BlockPredicate.alwaysTrue()))),
                    CaveSurface.FLOOR, ConstantInt.of(2), 0F, 4, 0.32F, UniformInt.of(3, 8), 0F));
            feature("pv:nether_wart_patch_vegetation",
                    new SimpleBlockFeature(simple(Blocks.NETHER_WART.defaultBlockState().setValue(NetherWartBlock.AGE, 3))));
            feature("pv:pale_grotto_heart_tree", new TreeFeature(weighted(w(Blocks.PALE_OAK_LOG, 90), w(Blocks.BASALT, 10)),
                    new DarkOakTrunkPlacer(6, 2, 1), simple(Blocks.PALE_OAK_LEAVES), new DarkOakFoliagePlacer(ConstantInt.of(0), ConstantInt.of(0)),
                    Optional.empty(), new ThreeLayersFeatureSize(1, 1, 0, 1, 2, OptionalInt.empty()),
                    List.of(new PaleMossDecorator(0.15F, 0.4F, 0.8F), new CreakingHeartDecorator(1F)), true, provider("soil_beneath_tree")));
            feature("pv:pale_grotto_stump", new BlockColumnFeature(List.of(new BlockColumnFeature.Layer(UniformInt.of(1, 3),
                    simple(Blocks.PALE_OAK_LOG))), Direction.UP, replaceable(), false));
            feature("pv:pale_moss_patch", new VegetationPatchFeature(blocks(BlockTags.MOSS_REPLACEABLE), simple(Blocks.PALE_MOSS_BLOCK),
                    inlinePlaced(feature("pv:pale_moss_patch_vegetation")), CaveSurface.FLOOR, ConstantInt.of(1), 0F, 5, 0.3F, UniformInt.of(2, 4),
                    0.75F));
            feature("pv:pale_moss_patch_vegetation",
                    new SimpleBlockFeature(weighted(w(Blocks.PALE_MOSS_CARPET, 25), w(Blocks.SHORT_GRASS, 25), w(Blocks.TALL_GRASS, 10))));
            feature("pv:patch_wheat_grass", new SimpleBlockFeature(weighted(w(Blocks.SHORT_GRASS, 12), w(block("pv:wheat_grass"), 10))));
            feature("pv:patch_wheat_grass_plains", selector(inlinePlaced(new SimpleBlockFeature(weighted(w(Blocks.SHORT_DRY_GRASS, 3),
                    w(Blocks.TALL_DRY_GRASS, 2))),
                    where(allOf(matchesBlocks(Blocks.AIR), matchesBlocks(new Vec3i(0, -1, 0), List.of(Blocks.SAND))))),
                    grassAndWheat()));
            feature("pv:patch_wheat_grass_savanna", selector(inlinePlaced(new SimpleBlockFeature(weighted(w(Blocks.SHORT_DRY_GRASS, 3),
                    w(Blocks.TALL_DRY_GRASS, 2))),
                    where(allOf(matchesBlocks(Blocks.AIR), matchesTag(new Vec3i(0, -1, 0), blockTag("dry_vegetation_may_place_on"))))),
                    grassAndWheat()));
            feature("pv:riverbank_mud", new DiskFeature(Holder.direct(new RuleBasedStateProvider(simple(block("pv:brown_mud")),
                    List.of(new RuleBasedStateProvider.Rule(besideWater(0), simple(block("pv:gray_mud")))))),
                    matchesBlocks(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT), UniformInt.of(1, 2), 0));
            feature("pv:riverbank_plants", selector(inlinePlaced(feature("tall_grass")), choice(inlinePlaced(feature("large_fern")), 0.3F),
                    choice(inlinePlaced(feature("bush")), 0.3F)));
            feature("pv:rock/boulder", rock("boulder"));
            feature("pv:rock/boulder_pile", rock("pile"));
            feature("pv:rock/crag", rock("crag"));
            feature("pv:rock/craggy", selector(inlinePlaced(feature("pv:rock/boulder")), choice(inlinePlaced(feature("pv:rock/crag")), 0.5F),
                    choice(inlinePlaced(feature("pv:rock/boulder_pile")), 0.2F)));
            feature("pv:snow_piles", new BlockPileFeature(simple(Blocks.SNOW)));
            feature("pv:sparse_dappled_vegetation", selector("pv:dappled_trees", choice("birch_checked", 0.08F), choice("spruce_checked", 0.05F),
                    choice("pine_checked", 0.03F), choice("fallen_poplar_tree", 0.0125F)));
            feature("pv:stone_overhangs_no_decoration", new VegetationPatchFeature(blocks(blockTag("pv:overhangs_to_remove")), simple(Blocks.STONE),
                    inlinePlaced(feature("pv:stone_overhangs_no_decoration_vegetation")), CaveSurface.CEILING, ConstantInt.of(3), 0F, 4, 0F,
                    ConstantInt.of(10), 0F));
            feature("pv:stone_overhangs_no_decoration_vegetation", new NoOpFeature());
            feature("pv:stone_overhangs_pillars", new VegetationPatchFeature(blocks(blockTag("pv:can_have_stone_pillars")), simple(Blocks.STONE),
                    inlinePlaced(feature("pv:stone_overhangs_pillars_vegetation")), CaveSurface.CEILING, ConstantInt.of(3), 0F, 2, 0.05F,
                    ConstantInt.of(5), 0F));
            feature("pv:stone_overhangs_pillars_vegetation", new StoneStalagtiteFeature(24, 0F, 0F, 0F));
            feature("pv:stone_overhangs_short", new VegetationPatchFeature(blocks(BlockTags.SUBSTRATE_OVERWORLD), simple(Blocks.STONE),
                    inlinePlaced(feature("pv:stone_overhangs_short_vegetation")), CaveSurface.CEILING, ConstantInt.of(3), 0F, 2, 0.1F,
                    ConstantInt.of(2), 0F));
            feature("pv:stone_overhangs_short_vegetation", new BlockColumnFeature(List.of(new BlockColumnFeature.Layer(UniformInt.of(1, 2),
                    simple(Blocks.STONE))), Direction.DOWN, replaceable(), false));
            feature("pv:stone_stalagtite", new StoneStalagtiteFeature(14, 0F, 0F, 0F));
            feature("pv:suspicious_sand", new ReplaceBlockFeature(List.of(replace(new BlockMatchTest(Blocks.SAND), Blocks.SUSPICIOUS_SAND))));
            feature("pv:swamp_small_mangrove", new TreeFeature(simple(Blocks.MANGROVE_LOG), new UpwardsBranchingTrunkPlacer(3, 1, 4,
                    UniformInt.of(1, 1), 0.5F, UniformInt.of(0, 0), blocks(BlockTags.MANGROVE_LOGS_CAN_GROW_THROUGH)),
                    simple(Blocks.MANGROVE_LEAVES), new RandomSpreadFoliagePlacer(ConstantInt.of(3), ConstantInt.of(0), ConstantInt.of(2), 70),
                    Optional.of(new MangroveRootPlacer(UniformInt.of(1, 3), simple(Blocks.MANGROVE_ROOTS),
                            Optional.of(new AboveRootPlacement(simple(Blocks.MOSS_CARPET), 0.5F)), new MangroveRootPlacement(blocks(
                                    BlockTags.MANGROVE_ROOTS_CAN_GROW_THROUGH), blocks(block("pv:gray_mud"), Blocks.MUDDY_MANGROVE_ROOTS),
                                    simple(Blocks.MUDDY_MANGROVE_ROOTS), 8, 15, 0.2F))), new TwoLayersFeatureSize(2, 0, 2),
                    List.of(new AlterGroundDecorator(Holder.direct(RuleBasedStateProvider.ifTrueThenProvide(
                            matchesTag(BlockTags.BENEATH_TREE_PODZOL_REPLACEABLE), block("pv:gray_mud")))), new LeaveVineDecorator(0.125F),
                            new AttachedToLeavesDecorator(0.14F, 1, 0, Holder.direct(new RandomizedIntStateProvider(
                                    simple(Blocks.MANGROVE_PROPAGULE.defaultBlockState().setValue(MangrovePropaguleBlock.HANGING, true)),
                                    "age", UniformInt.of(0, 0))), 2, List.of(Direction.DOWN)), new BeehiveDecorator(0.01F)),
                    true, simple(Blocks.DIRT)));
            feature("pv:trees_cold_swamp", selector("spruce_checked", choice("birch_checked", 0.25F), choice("fallen_spruce_tree", 0.05F),
                    choice("fallen_birch_tree", 0.03F)));
            feature("pv:trees_dark_jungle_forest", selector("dark_oak_checked", choice("pv:dark_oak_with_vines_checked", 0.35F),
                    choice("jungle_tree", 0.18F), choice("jungle_bush", 0.15F), choice("mega_jungle_tree_checked", 0.05F)));
            feature("pv:trees_forest_edge", selector("oak_leaf_litter", choice("birch_leaf_litter", 0.2F), choice("fancy_oak_leaf_litter", 0.12F),
                    choice("oak_bees_0002_leaf_litter", 0.04F)));
            feature("pv:trees_grassy_wetlands", selector("oak_checked",
                    choice(inlinePlaced(feature("swamp_oak"), where(wouldSurvive(Blocks.OAK_SAPLING))), 0.3F), choice("fancy_oak_checked", 0.05F)));
            feature("pv:trees_humid_oak_forest", selector("oak_checked",
                    choice(inlinePlaced(feature("swamp_oak"), where(wouldSurvive(Blocks.OAK_SAPLING))), 0.35F), choice("fancy_oak_checked", 0.08F),
                    choice("fallen_oak_tree", 0.06F)));
            feature("pv:trees_mangrove_marsh", selector(inlinePlaced(feature("jungle_bush"), SurfaceWaterDepthFilter.forMaxDepth(0),
                    where(wouldSurvive(Blocks.OAK_SAPLING))), choice("mangrove_checked", 0.45F), choice("tall_mangrove_checked", 0.1F)));
            feature("pv:trees_mixed_forest", selector("spruce_checked", choice("oak_leaf_litter", 0.3F), choice("birch_leaf_litter", 0.2F),
                    choice("pine_checked", 0.08F), choice("fancy_oak_leaf_litter", 0.05F), choice("fallen_spruce_tree", 0.04F),
                    choice("fallen_oak_tree", 0.03F)));
            feature("pv:trees_mountainside_warm", selector(inlinePlaced(feature("dead_bush"), where(wouldSurvive(Blocks.DEAD_BUSH))),
                    choice("fancy_oak_checked", 0.075F), choice("jungle_bush", 0.225F), choice("oak_checked", 0.685F)));
            feature("pv:trees_old_oak_forest", selector("pv:great_oak_checked", choice("fancy_oak_leaf_litter", 0.3F),
                    choice("oak_leaf_litter", 0.12F), choice("fallen_oak_tree", 0.06F), choice("birch_leaf_litter", 0.04F)));
            feature("pv:trees_pale_swamp",
                    selector(inlinePlaced(feature("swamp_oak")), choice("pale_oak_creaking_checked", 0.1F), choice("pale_oak_checked", 0.2F)));
            feature("pv:trees_pale_taiga", selector("spruce_checked", choice("pale_oak_checked", 0.25F), choice("pine_checked", 0.1F),
                    choice("mega_spruce_checked", 0.05F), choice("fallen_spruce_tree", 0.03F)));
            feature("pv:trees_prairie", selector("oak_checked", choice("fancy_oak_checked", 0.3F)));
            feature("pv:trees_rocky_birch_forest", selector("super_birch_bees_0002", choice("spruce_checked", 0.35F), choice("birch_checked", 0.15F),
                    choice("pine_checked", 0.08F)));
            feature("pv:trees_rocky_jungle",
                    selector("jungle_bush", choice("jungle_tree", 0.35F), choice("oak_checked", 0.1F), choice("mega_jungle_tree_checked", 0.05F)));
            feature("pv:trees_rocky_plains", selector("oak_checked", choice("acacia_checked", 0.35F), choice("fancy_oak_checked", 0.1F)));
            feature("pv:trees_rocky_snowy_plains", selector("spruce_checked", choice("pine_checked", 0.3F)));
            feature("pv:trees_savanna", selector(inlinePlaced(feature("dead_bush"), where(wouldSurvive(Blocks.DEAD_BUSH))),
                    choice("acacia_checked", 0.1F), choice("jungle_bush", 0.15F), choice("oak_checked", 0.7F)));
            feature("pv:trees_swamp", selector(inlinePlaced(feature("swamp_oak"), where(wouldSurvive(Blocks.OAK_SAPLING))),
                    choice(inlinePlaced(feature("pv:swamp_small_mangrove"), where(wouldSurvive(Blocks.MANGROVE_PROPAGULE))), 0.18F)));
            feature("pv:trees_tuscan_grove", selector("oak_checked", choice("pv:cypress_checked", 0.4F), choice("fancy_oak_checked", 0.2F)));
            feature("pv:trees_warm_dark_forest", selector("dark_oak_checked", choice(inlinePlaced(feature("huge_brown_mushroom")), 0.008F),
                    choice(inlinePlaced(feature("huge_red_mushroom")), 0.017F), choice("pv:dark_oak_with_vines_checked", 0.25F),
                    choice("fancy_oak_checked", 0.14F), choice("oak_checked", 0.12F), choice("jungle_bush", 0.1F), choice("birch_checked", 0.04F)));
            feature("pv:trees_warm_oak_forest", selector("oak_checked", choice("jungle_bush", 0.22F), choice("jungle_tree", 0.18F),
                    choice("fancy_oak_checked", 0.12F), choice("birch_checked", 0.06F)));
            feature("pv:tuscan_flowers", new SimpleBlockFeature(weighted(w(Blocks.POPPY, 4), w(Blocks.CORNFLOWER, 3), w(Blocks.OXEYE_DAISY, 3),
                    w(Blocks.DANDELION, 3), w(Blocks.ALLIUM, 1), w(Blocks.AZURE_BLUET, 1), w(Blocks.SHORT_GRASS, 4), w(Blocks.TALL_GRASS, 1))));
            feature("pv:waterlogged_birch_leaves", inWater(Blocks.BIRCH_LEAVES));
            feature("pv:waterlogged_leaves", inWater(Blocks.OAK_LEAVES));
            feature("pv:waterlogged_leaves_cold", selector("pv:waterlogged_spruce_leaves", choice("pv:waterlogged_birch_leaves", 0.25F)));
            feature("pv:waterlogged_spruce_leaves", inWater(Blocks.SPRUCE_LEAVES));
            feature("red_mushroom_taiga", new SimpleBlockFeature(weighted(w(Blocks.SHORT_GRASS, 8), w(Blocks.FERN, 6), w(block("pv:clovers"), 24))));
        }

        /** Grass, wheat grass, wild wheat or a dandelion, into air, four times in five. */
        private WeightedPlacedFeature grassAndWheat() {
            return choice(inlinePlaced(new SimpleBlockFeature(weighted(w(Blocks.SHORT_GRASS, 16), w(block("pv:wheat_grass"), 14),
                    w(block("pv:wild_wheat"), 3), w(Blocks.DANDELION, 4))), where(matchesBlocks(Blocks.AIR))), 0.8F);
        }

        /** The first of the choices, tried in turn, whose chance comes up; else the first argument. */
        private static RandomSelectorFeature selector(Holder<PlacedFeature> otherwise, WeightedPlacedFeature... choices) {
            return new RandomSelectorFeature(List.of(choices), otherwise);
        }

        private RandomSelectorFeature selector(String otherwise, WeightedPlacedFeature... choices) {
            return selector(placed(otherwise), choices);
        }

        private static WeightedPlacedFeature choice(Holder<PlacedFeature> feature, float chance) {
            return new WeightedPlacedFeature(feature, chance);
        }

        private WeightedPlacedFeature choice(String placed, float chance) {
            return choice(placed(placed), chance);
        }

        /** A biome's marsh ground (MarshFeature): its edge block, how much drier than the swamp's, and whether it digs and raises islands. */
        private MarshFeature marsh(ResourceKey<Biome> biome, Block edge, float dryness, boolean reshape) {
            return new MarshFeature(HolderSet.direct(biomes.getOrThrow(biome)), dryness, edge.defaultBlockState(), reshape);
        }

        private void feature(String id, Feature feature) {
            output.accept(ResourceKey.create(Registries.FEATURE, id(id)), feature);
        }

        /** The feature with this id: vanilla's, or the mod's. */
        private Holder<Feature> feature(String id) {
            return features.getOrThrow(ResourceKey.create(Registries.FEATURE, id(id)));
        }

        /** The placed feature with this id: vanilla's, or the mod's (VersusPlacedFeatures). */
        private Holder<PlacedFeature> placed(String id) {
            return placedFeatures.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, id(id)));
        }

        /** Vanilla's block state provider with this id. */
        private Holder<BlockStateProvider> provider(String id) {
            return providers.getOrThrow(ResourceKey.create(Registries.BLOCK_STATE_PROVIDER, id(id)));
        }

        private HolderSet<Block> blocks(TagKey<Block> tag) {
            return blockTags.getOrThrow(tag);
        }

        private static HolderSet<Block> blocks(Block... blocks) {
            return HolderSet.direct(Block::builtInRegistryHolder, blocks);
        }
    }
}
