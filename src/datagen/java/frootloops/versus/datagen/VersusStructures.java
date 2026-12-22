package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusPlacedFeatures.w;
import static frootloops.versus.datagen.VersusRecipes.block;
import static frootloops.versus.datagen.VersusRecipes.id;

import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import frootloops.versus.mod.environment.worldgen.rocks.RockFormationStructure;
import frootloops.versus.mod.environment.worldgen.rocks.RockTemplate;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.Pools;
import net.minecraft.data.worldgen.ProcessorLists;
import net.minecraft.data.worldgen.Structures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.random.Weighted;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.levelgen.GenerationStep.Decoration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.Structure.StructureSettings;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureSet.StructureSelectionEntry;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride.BoundingBoxType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement.ExclusionZone;
import net.minecraft.world.level.levelgen.structure.placement.AbstractSpreadingStructurePlacement.FrequencyReductionMethod;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.EmptyPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool.Projection;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalPiece.VerticalPlacement;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalStructure;
import net.minecraft.world.level.levelgen.structure.structures.RuinedPortalStructure.Setup;
import net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockStateMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.CappedProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.PosAlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProtectedBlockProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.RandomBlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.TagMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.rule.blockentity.AppendLoot;
import org.apache.commons.lang3.ArrayUtils;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The structures the mod changes or adds: where they go (structure sets), what each is, its pieces (template pools) and what
 * changes the pieces' blocks (processor lists). Ids as in VersusRecipes ("pv:" for the mod's); one named by id is vanilla's or the
 * mod's.
 */
public class VersusStructures extends FabricDynamicRegistryProvider {

    public VersusStructures(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Structures";
    }

    /** The mod's own processor lists (those vanilla lacks), known to the generator so that pools can name them. */
    static void processorLists(BootstrapContext<StructureProcessorList> context) {
        new ProcessorLists(context.lookup(Registries.BLOCK), context::register).own();
    }

    /** The mod's own pools, known to the generator so that structures can name them. */
    static void pools(BootstrapContext<StructureTemplatePool> context) {
        new Pools(context.lookup(Registries.PROCESSOR_LIST), context.lookup(Registries.TEMPLATE_POOL), context::register).own();
    }

    /** The mod's own structures, known to the generator so that structure sets can name them. */
    static void structures(BootstrapContext<Structure> context) {
        new Structures(context.lookup(Registries.BIOME), context.lookup(Registries.TEMPLATE_POOL), context::register).own();
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        ProcessorLists processorLists = new ProcessorLists(entries.getLookup(Registries.BLOCK), entries::add);
        processorLists.vanillas();
        processorLists.own();
        Pools pools = new Pools(entries.getLookup(Registries.PROCESSOR_LIST), entries.getLookup(Registries.TEMPLATE_POOL), entries::add);
        pools.vanillas();
        pools.own();
        Structures structures = new Structures(entries.getLookup(Registries.BIOME), entries.getLookup(Registries.TEMPLATE_POOL), entries::add);
        structures.vanillas();
        structures.own();
        Sets sets = new Sets(entries.getLookup(Registries.STRUCTURE), entries.getLookup(Registries.STRUCTURE_SET), entries::add);
        sets.vanillas();
        sets.own();
    }

    /** A rock formation: its weight among the others, and its bodies, each a shape (RockShape) whose numbers the seed picks. */
    private record Formation(String name, int weight, String bodies) {
    }

    private static final List<Formation> FORMATIONS = List.of(
            // The leaning egg with its overgrown top and ramp, a stone or two fallen from it
            new Formation("monolith", 3, """
                    {"shape": "monolith"}, {"shape": "boulder", "count": [0, 2], "distance": [17, 22], "cover": 0.2}"""),
            // A great fluted spire with its needle, now and then a tower beyond, piles of fallen rock
            new Formation("spires", 2, """
                    {"shape": "spire"}, {"shape": "tower", "count": [0, 1], "distance": [30, 40]},
                    {"shape": "pile", "count": [1, 2], "distance": [23, 30]}"""),
            new Formation("towers", 2, """
                    {"shape": "tower"}, {"shape": "needle", "count": [1, 2], "distance": [15, 20]}"""),
            // A rounded boulder as tall as a house, smaller ones and piles around it
            new Formation("great_boulders", 3, """
                    {"shape": "boulder", "height": [12, 18], "radius": [7, 10], "cover": 0.1},
                    {"shape": "boulder", "count": [1, 3], "distance": [14, 19], "height": [5, 9]},
                    {"shape": "pile", "count": [0, 2], "distance": [16, 22]}"""),
            // A wide mass of fluted cliffs with several tops
            new Formation("massif", 1, """
                    {"shape": "massif"}"""));
    /** Capped for the cold: packed ice where grass and moss would grow, rock under it in place of the earth, and no plants. */
    private static final String ICY = """
            , "palette": {"grass": "minecraft:packed_ice", "moss": "minecraft:packed_ice", "soil": "minecraft:stone", "mud": "minecraft:stone", \
            "plants": []}""";

    /** A rock of these bodies, and a palette if not the gray one. */
    static RockTemplate rock(String bodies, String palette) {
        return RockTemplate.fromJson(JsonParser.parseString("{\"bodies\": [" + bodies + "]" + palette + "}").getAsJsonObject());
    }

    private static RuleProcessor rules(ProcessorRule... rules) {
        return new RuleProcessor(List.of(rules));
    }

    /** These rules, for at most this many blocks of a piece. */
    private static CappedProcessor capped(int limit, ProcessorRule... rules) {
        return new CappedProcessor(rules(rules), ConstantInt.of(limit));
    }

    /** Every such block becomes the other. */
    private static ProcessorRule rule(Block input, Block output) {
        return rule(new BlockMatchTest(input), output.defaultBlockState());
    }

    /** Such a block becomes the other, by this chance. */
    private static ProcessorRule rule(Block input, float chance, Block output) {
        return rule(new RandomBlockMatchTest(input, chance), output.defaultBlockState());
    }

    /** Every block in the tag becomes the other. */
    private static ProcessorRule rule(TagKey<Block> input, Block output) {
        return rule(new TagMatchTest(input), output.defaultBlockState());
    }

    private static ProcessorRule rule(RuleTest input, BlockState output) {
        return new ProcessorRule(input, AlwaysTrueTest.INSTANCE, output);
    }

    /** The input becomes the block, and the block gets the loot table's loot (a brushable block, a pot). */
    private static ProcessorRule withLoot(RuleTest input, Block output, String lootTable) {
        return new ProcessorRule(input, AlwaysTrueTest.INSTANCE, PosAlwaysTrueTest.INSTANCE, output.defaultBlockState(),
                new AppendLoot(ResourceKey.create(Registries.LOOT_TABLE, id(lootTable))));
    }

    /** A glass pane joined on these sides becomes a brown stained one joined alike. */
    private static ProcessorRule brownPane(BooleanProperty side, BooleanProperty otherSide) {
        return rule(new BlockStateMatchTest(Blocks.GLASS_PANE.defaultBlockState().setValue(side, true).setValue(otherSide, true)),
                block("brown_stained_glass_pane").defaultBlockState().setValue(side, true).setValue(otherSide, true));
    }

    /** A pool's elements made alike, for its projection. */
    private interface Pieces {
        Stream<Pair<StructurePoolElement, Integer>> elements(Projection projection);
    }

    /** No piece, by this weight. */
    private static Pieces empty(int weight) {
        return projection -> Stream.of(Pair.of(EmptyPoolElement.INSTANCE, weight));
    }

    /** A ruined portal set this way, with this chance of an air pocket and this weight among the others: mossy, cold where cold. */
    private static Setup portal(VerticalPlacement placement, float airPocketChance, float weight) {
        return new Setup(placement, airPocketChance, 0.2F, false, false, true, false, weight);
    }

    /** Nothing spawns in the structure's pieces: no monster, animal, ambient or water creature, or axolotl. */
    private static Map<MobCategory, StructureSpawnOverride> noSpawns() {
        Map<MobCategory, StructureSpawnOverride> none = new EnumMap<>(MobCategory.class);
        for (MobCategory category : List.of(MobCategory.MONSTER, MobCategory.AMBIENT, MobCategory.CREATURE, MobCategory.WATER_CREATURE,
                MobCategory.UNDERGROUND_WATER_CREATURE, MobCategory.AXOLOTLS)) {
            none.put(category, new StructureSpawnOverride(BoundingBoxType.PIECE, WeightedList.of()));
        }
        return none;
    }

    /** The processor lists, written to the generator's registries or to the pack. */
    private record ProcessorLists(HolderGetter<Block> blockTags, BiConsumer<ResourceKey<StructureProcessorList>, StructureProcessorList> output) {

        /** Vanilla's, changed. */
        void vanillas() {
            for (String id : List.of("trail_ruins_houses_archaeology", "trail_ruins_tower_top_archaeology")) {
                processors(id, rules(rule(block("orange_glazed_terracotta"), Blocks.STRIPPED_MANGROVE_LOG),
                        rule(block("white_terracotta"), Blocks.TERRACOTTA), rule(block("pv:brown_clay_bricks"), 0.1F, block("pv:brown_clay"))),
                        rules(withLoot(new RandomBlockMatchTest(Blocks.GRAVEL, 0.3F), Blocks.SUSPICIOUS_SAND, "archaeology/trail_ruins_common"),
                                withLoot(new RandomBlockMatchTest(Blocks.GRAVEL, 0.1F), Blocks.SUSPICIOUS_SAND, "archaeology/trail_ruins_rare"),
                                rule(Blocks.GRAVEL, Blocks.SAND)));
            }
            processors("trail_ruins_roads_archaeology",
                    rules(rule(Blocks.GRAVEL, 0.2F, Blocks.DIRT), rule(block("pv:brown_clay_bricks"), 0.1F, block("pv:brown_clay"))),
                    rules(rule(Blocks.COBBLESTONE, block("pv:brown_clay"))), rules(withLoot(new RandomBlockMatchTest(Blocks.GRAVEL, 0.3F),
                            Blocks.SUSPICIOUS_SAND, "archaeology/trail_ruins_common"),
                            withLoot(new RandomBlockMatchTest(Blocks.GRAVEL, 0.1F), Blocks.SUSPICIOUS_SAND, "archaeology/trail_ruins_rare"),
                            rule(Blocks.GRAVEL, Blocks.SAND)));
            processors("zombie_desert", rules(rule(Blocks.FARMLAND, Blocks.FARMLAND), rule(BlockTags.BEDS, Blocks.AIR),
                    rule(BlockTags.DOORS, Blocks.AIR), rule(Blocks.TORCH, Blocks.AIR), rule(Blocks.WALL_TORCH, Blocks.AIR),
                    rule(Blocks.HAY_BLOCK, Blocks.SAND), rule(Blocks.SMOOTH_SANDSTONE, 0.3F, Blocks.AIR),
                    rule(Blocks.SMOOTH_SANDSTONE, 0.2F, Blocks.SAND), rule(Blocks.CUT_SANDSTONE, 0.1F, Blocks.SAND),
                    rule(Blocks.TERRACOTTA, 0.08F, Blocks.COBWEB), rule(Blocks.SMOOTH_SANDSTONE_STAIRS, 0.08F, Blocks.AIR),
                    rule(Blocks.SMOOTH_SANDSTONE_SLAB, 0.08F, Blocks.AIR), rule(Blocks.WHEAT, 0.2F, Blocks.DEAD_BUSH),
                    rule(Blocks.WHEAT, 0.1F, Blocks.MELON_STEM), rule(Blocks.WATER, block("pv:gray_mud")), rule(Blocks.WHEAT, Blocks.AIR),
                    rule(Blocks.BOOKSHELF, Blocks.AIR)));
            processors("zombie_plains", rules(rule(Blocks.DIRT_PATH, block("pv:brown_mud")), rule(Blocks.LAVA, Blocks.OBSIDIAN),
                    rule(Blocks.GRAVEL, 0.2F, Blocks.COARSE_DIRT),
                    withLoot(new RandomBlockMatchTest(Blocks.GRAVEL, 0.3F), Blocks.SUSPICIOUS_GRAVEL, "pv:archaeology/village_plains"),
                    rule(Blocks.COBBLESTONE, 0.6F, Blocks.MOSSY_COBBLESTONE), rule(Blocks.MOSSY_COBBLESTONE, 0.2F, Blocks.MOSS_BLOCK),
                    rule(Blocks.HAY_BLOCK, 0.3F, Blocks.MOSS_BLOCK), rule(Blocks.HAY_BLOCK, Blocks.MOSSY_COBBLESTONE),
                    rule(BlockTags.WOOL, Blocks.AIR), rule(BlockTags.BEDS, Blocks.AIR), rule(Blocks.TORCH, Blocks.AIR),
                    rule(Blocks.WALL_TORCH, Blocks.AIR), rule(Blocks.COBBLESTONE, 0.1F, Blocks.STONE),
                    rule(Blocks.MOSSY_COBBLESTONE, 0.07F, Blocks.AIR), rule(block("white_terracotta"), 0.05F, Blocks.COBWEB),
                    rule(block("white_terracotta"), 0.2F, Blocks.ROOTED_DIRT), rule(Blocks.OAK_LOG, 0.15F, Blocks.STRIPPED_OAK_WOOD),
                    rule(Blocks.OAK_PLANKS, 0.025F, Blocks.COBWEB), rule(Blocks.COBWEB, 0.05F, Blocks.AIR),
                    rule(Blocks.OAK_PLANKS, 0.2F, Blocks.DIRT), rule(Blocks.GLASS_PANE, 0.3F, Blocks.COBWEB),
                    rule(Blocks.GLASS_PANE, 0.5F, Blocks.AIR), brownPane(BlockStateProperties.NORTH, BlockStateProperties.SOUTH),
                    brownPane(BlockStateProperties.EAST, BlockStateProperties.WEST), rule(Blocks.WHEAT, 0.3F, Blocks.CARROTS),
                    rule(Blocks.WHEAT, 0.2F, Blocks.POTATOES), rule(Blocks.WHEAT, 0.2F, Blocks.DEAD_BUSH),
                    rule(Blocks.WHEAT, 0.8F, Blocks.SHORT_GRASS)));
            processors("zombie_savanna", rules(rule(BlockTags.DOORS, Blocks.AIR), rule(Blocks.TORCH, Blocks.AIR),
                    rule(Blocks.WALL_TORCH, Blocks.AIR), rule(Blocks.ACACIA_PLANKS, 0.2F, Blocks.COBWEB),
                    rule(Blocks.ACACIA_STAIRS, 0.2F, Blocks.COBWEB), rule(Blocks.ACACIA_LOG, 0.05F, Blocks.COBWEB),
                    rule(Blocks.ACACIA_WOOD, 0.05F, Blocks.COBWEB), rule(block("orange_terracotta"), 0.05F, Blocks.COBWEB),
                    rule(block("yellow_terracotta"), 0.05F, Blocks.COBWEB), rule(block("red_terracotta"), 0.05F, Blocks.COBWEB),
                    rule(Blocks.GLASS_PANE, 0.5F, Blocks.COBWEB), brownPane(BlockStateProperties.NORTH, BlockStateProperties.SOUTH),
                    brownPane(BlockStateProperties.EAST, BlockStateProperties.WEST), rule(Blocks.WHEAT, 0.1F, Blocks.MELON_STEM)));
            processors("zombie_snowy", rules(rule(BlockTags.DOORS, Blocks.AIR), rule(Blocks.TORCH, Blocks.AIR), rule(Blocks.WALL_TORCH, Blocks.AIR),
                    rule(Blocks.LANTERN, Blocks.AIR), rule(Blocks.SPRUCE_PLANKS, 0.2F, Blocks.SNOW_BLOCK),
                    rule(Blocks.SPRUCE_PLANKS, 0.2F, Blocks.OAK_PLANKS), rule(Blocks.SPRUCE_SLAB, 0.3F, Blocks.AIR),
                    rule(Blocks.STRIPPED_SPRUCE_LOG, 0.08F, Blocks.SNOW_BLOCK), rule(Blocks.STRIPPED_SPRUCE_LOG, 0.15F, Blocks.STRIPPED_OAK_LOG),
                    rule(Blocks.STRIPPED_SPRUCE_WOOD, 0.15F, Blocks.STRIPPED_OAK_WOOD), rule(Blocks.GLASS_PANE, 0.4F, Blocks.SNOW_BLOCK),
                    rule(Blocks.GLASS_PANE, Blocks.AIR), rule(Blocks.WHEAT, 0F, Blocks.SNOW)));
            processors("zombie_taiga", rules(rule(Blocks.COBBLESTONE, 0.7F, Blocks.MOSSY_COBBLESTONE),
                    rule(Blocks.MOSSY_COBBLESTONE, 0.3F, Blocks.MOSS_BLOCK), rule(Blocks.MOSSY_COBBLESTONE, 0.1F, Blocks.AIR),
                    rule(Blocks.PUMPKIN, 0.7F, Blocks.MOSS_BLOCK), rule(Blocks.PUMPKIN, 1F, Blocks.MOSSY_COBBLESTONE),
                    rule(Blocks.SWEET_BERRY_BUSH, Blocks.MOSSY_COBBLESTONE), rule(Blocks.DIRT_PATH, Blocks.SHORT_GRASS),
                    rule(BlockTags.DOORS, Blocks.AIR), rule(Blocks.TORCH, Blocks.AIR), rule(Blocks.WALL_TORCH, Blocks.AIR),
                    rule(new BlockMatchTest(Blocks.CAMPFIRE), Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false)),
                    rule(Blocks.COBBLESTONE, 0.12F, Blocks.AIR), rule(Blocks.SPRUCE_LOG, 0.08F, Blocks.COBWEB),
                    rule(Blocks.GLASS_PANE, 0.5F, Blocks.COBWEB), brownPane(BlockStateProperties.NORTH, BlockStateProperties.SOUTH),
                    brownPane(BlockStateProperties.EAST, BlockStateProperties.WEST), rule(Blocks.WHEAT, 0.3F, Blocks.PUMPKIN_STEM),
                    rule(Blocks.WHEAT, 0.2F, Blocks.POTATOES), rule(Blocks.WHEAT, 0F, Blocks.AIR)));
        }

        /** The mod's own. */
        void own() {
            processors("trial_chamber_copper_bulb_degradation", rules(rule(new RandomBlockMatchTest(block("waxed_copper_bulb"), 0.1F),
                    block("waxed_oxidized_copper_bulb").defaultBlockState().setValue(BlockStateProperties.LIT, true)),
                    rule(new RandomBlockMatchTest(block("waxed_copper_bulb"), 0.33333334F),
                            block("waxed_weathered_copper_bulb").defaultBlockState().setValue(BlockStateProperties.LIT, true)),
                    rule(new RandomBlockMatchTest(block("waxed_copper_bulb"), 0.5F),
                            block("waxed_exposed_copper_bulb").defaultBlockState().setValue(BlockStateProperties.LIT, true)),
                    rule(block("waxed_copper_block"), 0.4F, block("waxed_weathered_copper")),
                    rule(block("waxed_copper_block"), 0.5F, block("waxed_exposed_copper"))),
                    new ProtectedBlockProcessor(blocks(BlockTags.FEATURES_CANNOT_REPLACE)));
            processors("zombie_plains_street", rules(new ProcessorRule(new BlockMatchTest(Blocks.DIRT_PATH), new BlockMatchTest(Blocks.WATER),
                    Blocks.WATER.defaultBlockState()), rule(Blocks.DIRT_PATH, 0.2F, Blocks.COARSE_DIRT), rule(Blocks.DIRT_PATH, Blocks.GRASS_BLOCK),
                    new ProcessorRule(new BlockMatchTest(Blocks.GRASS_BLOCK), new BlockMatchTest(Blocks.WATER), Blocks.WATER.defaultBlockState()),
                    new ProcessorRule(new BlockMatchTest(Blocks.DIRT), new BlockMatchTest(Blocks.WATER), Blocks.WATER.defaultBlockState())));
            processors("pv:desert_pyramid", rules(rule(Blocks.GOLD_BLOCK, 0.5F, Blocks.AIR),
                    rule(Blocks.TERRACOTTA, 0.9F, block("orange_terracotta")),
                    withLoot(new RandomBlockMatchTest(Blocks.SAND, 0.25F), Blocks.SUSPICIOUS_SAND, "pv:archaeology/desert_pyramid_common"),
                    withLoot(new RandomBlockMatchTest(Blocks.SAND, 0.1F), Blocks.SUSPICIOUS_SAND, "pv:archaeology/desert_pyramid_rare"),
                    withLoot(new BlockMatchTest(Blocks.DECORATED_POT), Blocks.DECORATED_POT, "archaeology/desert_pyramid")));
            processors("pv:trail_ruins_houses_archaeology", rules(rule(Blocks.GRAVEL, 0.2F, Blocks.DIRT),
                    rule(Blocks.GRAVEL, 0.1F, Blocks.COARSE_DIRT), rule(block("pv:brown_clay_bricks"), 0.1F, block("pv:brown_clay"))),
                    capped(12, withLoot(new TagMatchTest(BlockTags.TRAIL_RUINS_REPLACEABLE), Blocks.SUSPICIOUS_GRAVEL,
                            "pv:archaeology/trail_ruins_cold_common")), capped(8, withLoot(new TagMatchTest(BlockTags.TRAIL_RUINS_REPLACEABLE),
                                    Blocks.SUSPICIOUS_GRAVEL, "pv:archaeology/trail_ruins_cold_rare")));
            processors("pv:trail_ruins_roads_archaeology", rules(rule(Blocks.GRAVEL, 0.2F, Blocks.DIRT),
                    rule(Blocks.GRAVEL, 0.1F, Blocks.COARSE_DIRT), rule(block("pv:brown_clay_bricks"), 0.1F, block("pv:brown_clay"))),
                    capped(8, withLoot(new TagMatchTest(BlockTags.TRAIL_RUINS_REPLACEABLE), Blocks.SUSPICIOUS_GRAVEL,
                            "pv:archaeology/trail_ruins_cold_common")));
            processors("pv:trail_ruins_tower_top_archaeology", capped(6, withLoot(new TagMatchTest(BlockTags.TRAIL_RUINS_REPLACEABLE),
                    Blocks.SUSPICIOUS_GRAVEL, "pv:archaeology/trail_ruins_cold_common")));
            processors("pv:trial_tower", rules(rule(block("pv:extinguished_torch"), 0.75F, Blocks.AIR),
                    rule(block("pv:extinguished_wall_torch"), 0.6F, Blocks.AIR),
                    withLoot(new RandomBlockMatchTest(Blocks.GRAVEL, 0.2F), Blocks.SUSPICIOUS_GRAVEL, "pv:archaeology/trial_tower"),
                    rule(Blocks.CHEST, 0.5F, Blocks.AIR)));
        }

        private void processors(String id, StructureProcessor... processors) {
            output.accept(ResourceKey.create(Registries.PROCESSOR_LIST, id(id)), new StructureProcessorList(List.of(processors)));
        }

        private HolderSet<Block> blocks(TagKey<Block> tag) {
            return blockTags.getOrThrow(tag);
        }
    }

    /** The template pools, written to the generator's registries or to the pack. */
    private record Pools(HolderGetter<StructureProcessorList> processorLists, HolderGetter<StructureTemplatePool> pools,
            BiConsumer<ResourceKey<StructureTemplatePool>, StructureTemplatePool> output) {

        /** Vanilla's, changed. */
        void vanillas() {
            pool("village/desert/town_centers", "empty", Projection.RIGID, legacy("empty", "village/desert/town_centers/",
                    w("desert_meeting_point_1", 10), w("desert_meeting_point_2", 10), w("desert_meeting_point_3", 5)),
                    legacy("zombie_desert", "village/desert/zombie/town_centers/", w("desert_meeting_point_1", 80), w("desert_meeting_point_2", 80),
                            w("desert_meeting_point_3", 40)));
            pool("village/plains/houses", "village/plains/terminators", Projection.RIGID, legacy("zombie_plains", "village/plains/zombie/houses/",
                    w("plains_small_house_1", 3), w("plains_small_house_2", 3), w("plains_small_house_3", 3), w("plains_small_house_4", 3),
                    w("plains_small_house_5", 3), w("plains_small_house_6", 3)), legacy("mossify_10_percent", "village/plains/houses/",
                            w("plains_small_house_1", 10), w("plains_small_house_2", 10), w("plains_small_house_3", 10),
                            w("plains_small_house_4", 10), w("plains_small_house_5", 10), w("plains_small_house_6", 10),
                            w("plains_small_house_7", 10), w("plains_small_house_8", 30), w("plains_medium_house_1", 10),
                            w("plains_medium_house_2", 10), w("plains_big_house_1", 10), w("plains_butcher_shop_1", 10),
                            w("plains_butcher_shop_2", 10), w("plains_tool_smith_1", 10), w("plains_fletcher_house_1", 10)),
                    legacy("empty", "village/plains/houses/", w("plains_shepherds_house_1", 10)), legacy("mossify_10_percent",
                            "village/plains/houses/", w("plains_armorer_house_1", 10), w("plains_fisher_cottage_1", 25), w("plains_tannery_1", 10),
                            w("plains_cartographer_1", 5), w("plains_library_1", 25), w("plains_library_2", 5), w("plains_masons_house_1", 10),
                            w("plains_weaponsmith_1", 10), w("plains_temple_3", 10), w("plains_temple_4", 10), w("plains_stable_1", 10)),
                    legacy("empty", "village/plains/houses/", w("plains_stable_2", 10)),
                    legacy("farm_plains", "village/plains/houses/", w("plains_large_farm_1", 20), w("plains_small_farm_1", 20)),
                    legacy("empty", "village/plains/houses/", w("plains_animal_pen_1", 5), w("plains_animal_pen_2", 5), w("plains_animal_pen_3", 25),
                            w("plains_accessory_1", 5)), legacy("mossify_70_percent", "village/plains/houses/", w("plains_meeting_point_4", 15)),
                    legacy("empty", "village/plains/houses/", w("plains_meeting_point_5", 5)), empty(40));
            pool("village/plains/town_centers", "empty", Projection.RIGID,
                    legacy("mossify_20_percent", "village/plains/town_centers/", w("plains_fountain_01", 1), w("plains_meeting_point_1", 1)),
                    legacy("empty", "village/plains/town_centers/", w("plains_meeting_point_2", 1)),
                    legacy("mossify_70_percent", "village/plains/town_centers/", w("plains_meeting_point_3", 1)),
                    legacy("zombie_plains", "village/plains/zombie/town_centers/", w("plains_fountain_01", 12), w("plains_meeting_point_1", 12),
                            w("plains_meeting_point_2", 12), w("plains_meeting_point_3", 12)));
            pool("village/plains/zombie/houses", "village/plains/terminators", Projection.RIGID, legacy("zombie_plains", "village/plains/",
                    w("zombie/houses/plains_small_house_1", 5), w("zombie/houses/plains_small_house_2", 5),
                    w("zombie/houses/plains_small_house_3", 5), w("zombie/houses/plains_small_house_4", 5),
                    w("zombie/houses/plains_small_house_5", 5), w("zombie/houses/plains_small_house_6", 5),
                    w("zombie/houses/plains_small_house_7", 5), w("zombie/houses/plains_small_house_8", 5),
                    w("zombie/houses/plains_small_house_9", 5), w("zombie/houses/plains_small_house_10", 5),
                    w("zombie/houses/plains_small_house_11", 5), w("zombie/houses/plains_small_house_12", 5),
                    w("zombie/houses/plains_small_house_13", 5), w("zombie/houses/plains_small_house_14", 5),
                    w("zombie/houses/plains_medium_house_1", 6), w("zombie/houses/plains_medium_house_2", 6),
                    w("zombie/houses/plains_big_house_1", 5), w("zombie/houses/plains_butcher_shop_1", 6),
                    w("zombie/houses/plains_butcher_shop_2", 6), w("zombie/houses/plains_tool_smith_1", 5),
                    w("zombie/houses/plains_fletcher_house_1", 6), w("zombie/houses/plains_shepherds_house_1", 5),
                    w("zombie/houses/plains_armorer_house_1", 4), w("zombie/houses/plains_library_1", 4), w("zombie/houses/plains_library_2", 4),
                    w("zombie/houses/plains_masons_house_1", 4), w("houses/plains_weaponsmith_1", 1), w("houses/plains_temple_3", 1),
                    w("zombie/houses/plains_stable_1", 1), w("zombie/houses/plains_stable_2", 1), w("houses/plains_small_farm_1", 1),
                    w("zombie/houses/plains_meeting_point_4", 6), w("zombie/houses/plains_meeting_point_5", 1),
                    w("zombie/houses/plains_armorer_house_1", 1), w("zombie/houses/plains_library_1", 1), w("houses/plains_masons_house_1", 1),
                    w("houses/plains_masons_house_2", 1)), empty(12));
            pool("village/plains/zombie/streets", "village/plains/terminators", Projection.TERRAIN_MATCHING, legacy("zombie_plains_street",
                    "village/plains/zombie/streets/", w("corner_01", 2), w("corner_02", 2), w("corner_03", 2), w("straight_01", 4),
                    w("straight_02", 4), w("straight_03", 7), w("straight_04", 7), w("straight_05", 3), w("straight_06", 4), w("crossroad_01", 2),
                    w("crossroad_02", 1), w("crossroad_03", 2), w("crossroad_04", 2), w("crossroad_05", 2), w("crossroad_06", 2), w("turn_01", 3)));
            pool("village/savanna/town_centers", "empty", Projection.RIGID, legacy("empty", "village/savanna/town_centers/",
                    w("savanna_meeting_point_1", 6), w("savanna_meeting_point_2", 4), w("savanna_meeting_point_3", 8),
                    w("savanna_meeting_point_4", 8)), legacy("zombie_savanna", "village/savanna/zombie/town_centers/",
                            w("savanna_meeting_point_1", 26), w("savanna_meeting_point_2", 23), w("savanna_meeting_point_3", 29),
                            w("savanna_meeting_point_4", 29)));
            pool("village/snowy/town_centers", "empty", Projection.RIGID, legacy("empty", "village/snowy/",
                    w("town_centers/snowy_meeting_point_1", 8), w("town_centers/snowy_meeting_point_2", 5),
                    w("town_centers/snowy_meeting_point_3", 12), w("zombie/town_centers/snowy_meeting_point_1", 5),
                    w("zombie/town_centers/snowy_meeting_point_2", 3), w("zombie/town_centers/snowy_meeting_point_3", 5)));
            pool("village/taiga/town_centers", "empty", Projection.RIGID,
                    legacy("mossify_10_percent", "village/taiga/town_centers/", w("taiga_meeting_point_1", 3), w("taiga_meeting_point_2", 3)),
                    legacy("zombie_taiga", "village/taiga/zombie/town_centers/", w("taiga_meeting_point_1", 10), w("taiga_meeting_point_2", 10)));
        }

        /** The mod's own. */
        void own() {
            pool("pv:pyramid/basement", "empty", Projection.RIGID, single("pv:desert_pyramid", "pv:pyramid/", w("basement_1", 4), w("basement_2", 2),
                    w("basement_3", 1), w("basement_4", 1), w("basement_5", 1), w("basement_6", 1)));
            pool("pv:pyramid/main", "empty", Projection.RIGID, single("pv:desert_pyramid", "pv:pyramid/", w("main_small_1", 4), w("main_1", 2),
                    w("main_2", 2), w("main_3", 2), w("main_4", 2), w("main_5", 1)));
            pool("pv:pyramid/side_challenges", "empty", Projection.RIGID, single("pv:desert_pyramid", "pv:pyramid/side_challenges/", w("archy_a", 2),
                    w("archy_b", 2), w("archy_c", 1), w("archy_d", 1), w("archy_a_with_trap", 1), w("archy_b_with_trap", 1),
                    w("archy_c_with_trap", 1), w("archy_d_with_trap", 1), w("archy_a_with_chest", 1), w("archy_b_with_chest", 1),
                    w("archy_c_with_chest", 1), w("archy_d_with_chest", 1), w("archy_a_with_chests", 1), w("archy_b_with_chests", 1),
                    w("archy_c_with_chests", 1), w("archy_d_with_chests", 1), w("empty", 12), w("opening", 16), w("opening_and_chest", 14),
                    w("spawner_breeze", 10), w("spawner_skeleton", 12), w("trap_tnt_a", 11), w("trap_tnt_b", 11), w("trap_tnt_c", 14)));
            pool("pv:pyramid/small_pyramid_side", "empty", Projection.RIGID, single("pv:desert_pyramid", "pv:pyramid/small_pyramid_side/",
                    w("plain_wall", 5), w("decorated_wall_1", 1), w("decorated_wall_2", 1)));
            pool("pv:pyramid/support_beams_back", "empty", Projection.RIGID,
                    single("pv:desert_pyramid", "pv:pyramid/support_beams/", w("backside", 1)));
            pool("pv:pyramid/support_beams_front", "empty", Projection.RIGID,
                    single("pv:desert_pyramid", "pv:pyramid/support_beams/", w("frontside", 1)));
            pool("pv:trail_ruins_cold/buildings", "empty", Projection.RIGID, single("pv:trail_ruins_houses_archaeology",
                    "pv:trail_ruins_cold/buildings/", w("group_hall_1", 1), w("group_hall_2", 1), w("group_hall_3", 1), w("group_hall_4", 1),
                    w("group_hall_5", 1), w("large_room_1", 1), w("large_room_2", 1), w("large_room_3", 1), w("large_room_4", 1),
                    w("large_room_5", 1), w("one_room_1", 1), w("one_room_2", 1), w("one_room_3", 1), w("one_room_4", 1), w("one_room_5", 1)));
            pool("pv:trail_ruins_cold/buildings/grouped", "empty", Projection.RIGID,
                    single("trail_ruins_houses_archaeology", "pv:trail_ruins_cold/buildings/", w("group_full_1", 1)),
                    single("pv:trail_ruins_houses_archaeology", "pv:trail_ruins_cold/buildings/", w("group_full_2", 1), w("group_full_3", 1),
                            w("group_full_4", 1), w("group_full_5", 1), w("group_lower_1", 1), w("group_lower_2", 1), w("group_lower_3", 1),
                            w("group_lower_4", 1), w("group_lower_5", 1), w("group_upper_1", 1), w("group_upper_2", 1), w("group_upper_3", 1),
                            w("group_upper_4", 1), w("group_upper_5", 1), w("group_room_1", 1), w("group_room_2", 1), w("group_room_3", 1),
                            w("group_room_4", 1), w("group_room_5", 1)));
            pool("pv:trail_ruins_cold/decor", "empty", Projection.RIGID, single("pv:trail_ruins_houses_archaeology", "pv:trail_ruins_cold/decor/",
                    w("decor_1", 1), w("decor_2", 1), w("decor_3", 1), w("decor_4", 1), w("decor_5", 1), w("decor_6", 1), w("decor_7", 1)));
            pool("pv:trail_ruins_cold/roads", "empty", Projection.RIGID, single("pv:trail_ruins_roads_archaeology", "pv:trail_ruins_cold/roads/",
                    w("long_road_end", 1), w("road_end_1", 1), w("road_section_1", 1), w("road_section_2", 1), w("road_section_3", 1),
                    w("road_section_4", 1), w("road_spacer_1", 1)));
            pool("pv:trail_ruins_cold/tower", "empty", Projection.RIGID, single("pv:trail_ruins_houses_archaeology", "pv:trail_ruins_cold/tower/",
                    w("tower_1", 1), w("tower_2", 1), w("tower_3", 1), w("tower_4", 1), w("tower_5", 1)));
            pool("pv:trail_ruins_cold/tower/additions", "empty", Projection.RIGID, single("pv:trail_ruins_houses_archaeology",
                    "pv:trail_ruins_cold/tower/", w("hall_1", 1), w("hall_2", 1), w("hall_3", 1), w("hall_4", 1), w("hall_5", 1),
                    w("large_hall_1", 1), w("large_hall_2", 1), w("large_hall_3", 1), w("large_hall_4", 1), w("large_hall_5", 1), w("one_room_1", 1),
                    w("one_room_2", 1), w("one_room_3", 1), w("one_room_4", 1), w("one_room_5", 1), w("platform_1", 1), w("platform_2", 1),
                    w("platform_3", 1), w("platform_4", 1), w("platform_5", 1), w("stable_1", 1), w("stable_2", 1), w("stable_3", 1),
                    w("stable_4", 1), w("stable_5", 1)));
            pool("pv:trail_ruins_cold/tower/tower_top", "empty", Projection.RIGID, single("pv:trail_ruins_tower_top_archaeology",
                    "pv:trail_ruins_cold/tower/", w("tower_top_1", 1), w("tower_top_2", 1), w("tower_top_3", 1), w("tower_top_4", 1),
                    w("tower_top_5", 1)));
            pool("pv:trial_tower/chamber", "empty", Projection.RIGID, single("pv:trial_tower", "pv:trial_tower/", w("chamber_dripstone_1", 3),
                    w("chamber_dripstone_2", 2), w("chamber_mud_1", 2), w("chamber_slime_1", 2), w("chamber_slime_2", 2), w("chamber_slime_3", 2),
                    w("chamber_water_1", 3), w("chamber_water_2", 3), w("chamber_minotaur_1", 5)));
            pool("pv:trial_tower/chamber_cold", "empty", Projection.RIGID, single("pv:trial_tower", "pv:trial_tower/", w("chamber_frozen_1", 7),
                    w("chamber_icicles_1", 4), w("chamber_icicles_1", 4), w("chamber_slime_1", 1), w("chamber_slime_2", 2), w("chamber_slime_3", 2),
                    w("chamber_water_1", 3), w("chamber_water_2", 3), w("chamber_minotaur_1", 5)));
            pool("pv:trial_tower/chamber_warm", "empty", Projection.RIGID, single("pv:trial_tower", "pv:trial_tower/", w("chamber_dripstone_1", 3),
                    w("chamber_dripstone_2", 4), w("chamber_ring_of_fire_1", 3), w("chamber_ring_of_fire_2", 4), w("chamber_slime_1", 2),
                    w("chamber_slime_2", 2), w("chamber_slime_3", 2), w("chamber_water_1", 3), w("chamber_water_2", 3), w("chamber_minotaur_1", 5),
                    w("chamber_mud_1", 3)));
            pool("pv:trial_tower/tower", "empty", Projection.RIGID,
                    single("pv:trial_tower", "pv:trial_tower/", w("tower_1", 3), w("tower_2", 4), w("tower_3", 2), w("tower_4", 4), w("tower_5", 4)));
            pool("pv:trial_tower/tower_cold", "empty", Projection.RIGID, single("pv:trial_tower", "pv:trial_tower/", w("tower_cold_1", 9),
                    w("tower_cold_2", 7), w("tower_cold_3", 3), w("tower_1", 1), w("tower_2", 1), w("tower_3", 1)));
            pool("pv:trial_tower/tower_desert", "empty", Projection.RIGID,
                    single("pv:trial_tower", "pv:trial_tower/", w("tower_desert_1", 2), w("tower_desert_2", 1), w("tower_desert_3", 1)));
            pool("pv:trial_tower/tower_snowy", "empty", Projection.RIGID,
                    single("pv:trial_tower", "pv:trial_tower/", w("tower_snowy_1", 1), w("tower_snowy_2", 2), w("tower_snowy_3", 3)));
            pool("pv:trial_tower/tower_warm", "empty", Projection.RIGID, single("pv:trial_tower", "pv:trial_tower/", w("tower_warm_1", 5),
                    w("tower_warm_2", 2), w("tower_1", 1), w("tower_2", 1), w("tower_3", 1)));
        }

        /** A pool, the pool that ends what this one leaves open, and its pieces, all set to the terrain one way. */
        private void pool(String id, String fallback, Projection projection, Pieces... pieces) {
            Holder<StructureTemplatePool> ending = pools.getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, id(fallback)));
            output.accept(ResourceKey.create(Registries.TEMPLATE_POOL, id(id)),
                    new StructureTemplatePool(ending, Stream.of(pieces).flatMap(p -> p.elements(projection)).toList()));
        }

        /** Templates under the prefix, by weight, their blocks changed by the processor list. */
        @SafeVarargs
        private Pieces single(String processors, String prefix, Weighted<String>... templates) {
            return pieces(StructurePoolElement::single, processors, prefix, templates);
        }

        /** As single(), but where a template has air, what was there stays (vanilla's older village pieces). */
        @SafeVarargs
        private Pieces legacy(String processors, String prefix, Weighted<String>... templates) {
            return pieces(StructurePoolElement::legacy, processors, prefix, templates);
        }

        private Pieces pieces(BiFunction<String, Holder<StructureProcessorList>, Function<Projection, ? extends StructurePoolElement>> kind,
                String processors, String prefix, Weighted<String>[] templates) {
            Holder<StructureProcessorList> list = processorLists.getOrThrow(ResourceKey.create(Registries.PROCESSOR_LIST, id(processors)));
            return projection -> Stream.of(templates)
                    .map(template -> Pair.of(kind.apply(id(prefix + template.value()).toString(), list).apply(projection), template.weight()));
        }
    }

    /** The structures, written to the generator's registries or to the pack. */
    private record Structures(HolderGetter<Biome> biomes, HolderGetter<StructureTemplatePool> pools,
            BiConsumer<ResourceKey<Structure>, Structure> output) {

        /** Vanilla's, changed. */
        void vanillas() {
            structure("ruined_portal", new RuinedPortalStructure(new StructureSettings(biomes.getOrThrow(BiomeTags.HAS_RUINED_PORTAL_STANDARD)),
                    List.of(portal(VerticalPlacement.UNDERGROUND, 1, 0.7F), portal(VerticalPlacement.ON_LAND_SURFACE, 0.5F, 0.3F))));
            HolderSet<Biome> mountains = biomes.getOrThrow(BiomeTags.HAS_RUINED_PORTAL_MOUNTAIN);
            structure("ruined_portal_mountain", new RuinedPortalStructure(new StructureSettings(mountains), List.of(
                    portal(VerticalPlacement.UNDERGROUND, 1, 0.3F), portal(VerticalPlacement.IN_MOUNTAIN, 1, 0.5F),
                    portal(VerticalPlacement.ON_LAND_SURFACE, 0.5F, 0.2F))));
        }

        /** The mod's own. */
        void own() {
            structure("pv:desert_pyramid", jigsaw(Decoration.SURFACE_STRUCTURES, Map.of(), in("desert"), "pv:pyramid/basement", 7, -13, true,
                    LiquidSettings.IGNORE_WATERLOGGING));
            structure("pv:trail_ruins_cold", jigsaw(Decoration.UNDERGROUND_STRUCTURES, Map.of(), in("forest", "birch_forest",
                    "old_growth_birch_forest", "taiga", "snowy_taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "windswept_forest",
                    "windswept_gravelly_hills"), "pv:trail_ruins_cold/tower", 7, -12, false, LiquidSettings.APPLY_WATERLOGGING));
            trialTower("", "birch_forest", "old_growth_birch_forest", "forest");
            trialTower("_cold", "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "windswept_forest", "windswept_gravelly_hills",
                    "windswept_hills");
            trialTower("_desert", "desert", "badlands", "savanna_plateau");
            trialTower("_snowy", "snowy_taiga", "snowy_plains", "ice_spikes", "ice_caves", "pv:cold_taiga");
            trialTower("_warm", "jungle", "sparse_jungle", "savanna");
            // The rocky biomes' rocks, the rocky snowy plains' and the cold plains', by the biomes' tags
            for (String kind : List.of("", "icy_", "scattered_icy_")) {
                StructureSettings where = new StructureSettings(biomes.getOrThrow(TagKey.create(Registries.BIOME,
                        id("pv:has_structure/" + kind + "rock_formation"))));
                for (Formation formation : FORMATIONS) {
                    structure("pv:rock/" + kind + formation.name, new RockFormationStructure(where,
                            rock(formation.bodies, kind.isEmpty() ? "" : ICY)));
                }
            }
        }

        private void structure(String id, Structure structure) {
            output.accept(ResourceKey.create(Registries.STRUCTURE, id(id)), structure);
        }

        /** A trial tower: the pool's tower of this kind, in these biomes, with nothing spawning in its pieces. */
        private void trialTower(String kind, String... biomes) {
            structure("pv:trial_tower" + kind, jigsaw(Decoration.UNDERGROUND_STRUCTURES, noSpawns(), in(biomes), "pv:trial_tower/tower" + kind, 3,
                    -12, false, LiquidSettings.IGNORE_WATERLOGGING));
        }

        /** Pieces from the start pool, at most size deep and 80 blocks out, buried: the start this far from the surface. */
        private JigsawStructure jigsaw(Decoration step, Map<MobCategory, StructureSpawnOverride> spawns, HolderSet<Biome> biomes, String startPool,
                int size, int startHeight, boolean expansionHack, LiquidSettings liquids) {
            return new JigsawStructure(new StructureSettings(biomes, spawns, step, TerrainAdjustment.BURY),
                    pools.getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, id(startPool))), Optional.empty(), size,
                    ConstantHeight.of(VerticalAnchor.absolute(startHeight)), expansionHack, Optional.of(Heightmap.Types.WORLD_SURFACE_WG),
                    new JigsawStructure.MaxDistance(80), List.of(), DimensionPadding.ZERO, liquids);
        }

        private HolderSet<Biome> in(String... ids) {
            return HolderSet.direct(Stream.of(ids).map(id -> biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id(id)))).toList());
        }
    }

    /** The structure sets, written to the pack. */
    private record Sets(HolderGetter<Structure> structures, HolderGetter<StructureSet> sets,
            BiConsumer<ResourceKey<StructureSet>, StructureSet> output) {

        /** Vanilla's, changed. */
        void vanillas() {
            set("mineshafts", new RandomSpreadStructurePlacement(Vec3i.ZERO, FrequencyReductionMethod.LEGACY_TYPE_3, 0.002F, 0, Optional.empty(), 1,
                    0, RandomSpreadType.LINEAR), entry("mineshaft", 1), entry("mineshaft_mesa", 2));
            set("trail_ruins", new RandomSpreadStructurePlacement(64, 0, RandomSpreadType.LINEAR, 83469867), entry("trail_ruins", 1),
                    entry("pv:trail_ruins_cold", 2));
        }

        /** The mod's own. */
        void own() {
            set("pv:desert_dungeons", spread(12, 4, 39480234, 0.45F, BuiltinStructureSets.DESERT_PYRAMIDS, 3), entry("pv:desert_pyramid", 4),
                    entry("pv:trial_tower", 1));
            set("pv:trail_tower", spread(40, 12, 741493289, 0.4F, BuiltinStructureSets.VILLAGES, 6), entry("pv:trial_tower", 1),
                    entry("pv:trial_tower_cold", 1), entry("pv:trial_tower_snowy", 1), entry("pv:trial_tower_desert", 1));
            // A set tries its structures in turn until one may stand where it is; in the cold plains they are a third as many
            set("pv:rock_formations", new RandomSpreadStructurePlacement(7, 3, RandomSpreadType.LINEAR, 1734120691),
                    ArrayUtils.addAll(rocks(""), rocks("icy_")));
            set("pv:scattered_icy_rock_formations", new RandomSpreadStructurePlacement(12, 5, RandomSpreadType.LINEAR, 905181357),
                    rocks("scattered_icy_"));
        }

        private StructureSelectionEntry[] rocks(String kind) {
            return FORMATIONS.stream().map(formation -> entry("pv:rock/" + kind + formation.name, formation.weight))
                    .toArray(StructureSelectionEntry[]::new);
        }

        private void set(String id, StructurePlacement placement, StructureSelectionEntry... entries) {
            output.accept(ResourceKey.create(Registries.STRUCTURE_SET, id(id)), new StructureSet(List.of(entries), placement));
        }

        private StructureSelectionEntry entry(String structure, int weight) {
            return new StructureSelectionEntry(structures.getOrThrow(ResourceKey.create(Registries.STRUCTURE, id(structure))), weight);
        }

        /** One per square of spacing chunks, at least separation apart, kept by this chance, and this many chunks from the other set's. */
        private RandomSpreadStructurePlacement spread(int spacing, int separation, int salt, float frequency, ResourceKey<StructureSet> awayFrom,
                int chunks) {
            return new RandomSpreadStructurePlacement(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, frequency, salt,
                    Optional.of(new ExclusionZone(sets.getOrThrow(awayFrom), chunks)), spacing, separation, RandomSpreadType.LINEAR);
        }
    }
}
