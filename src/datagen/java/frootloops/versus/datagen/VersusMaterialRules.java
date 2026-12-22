package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.block;
import static net.minecraft.world.level.levelgen.VerticalAnchor.absolute;
import static net.minecraft.world.level.levelgen.material.MaterialRules.*;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.placement.CaveSurface;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.condition.NoiseThresholdCondition;
import net.minecraft.world.level.levelgen.material.rule.OreVeinRule;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.apache.commons.lang3.ArrayUtils;

import java.util.stream.IntStream;

/**
 * What the ground of Improved worlds is made of: vanilla's surface with beaches wherever the land meets the water, brown and gray
 * mud and clay, and bands of them in the plains, the savannas and the caves.
 */
record VersusMaterialRules(BootstrapContext<MaterialRule> context, HolderGetter<Biome> biomes, HolderGetter<MaterialRule> rules,
                           HolderGetter<DensityFunction> functions) {

    static final ResourceKey<MaterialRule> OVERWORLD = VersusTerrain.key(Registries.MATERIAL_RULE, "overworld");

    private static final MaterialCondition ON_FLOOR = stoneDepthCheck(0, false, CaveSurface.FLOOR);
    private static final MaterialCondition UNDER_FLOOR = stoneDepthCheck(0, true, CaveSurface.FLOOR);
    private static final MaterialCondition DEEP_UNDER_FLOOR = stoneDepthCheck(0, true, 6, CaveSurface.FLOOR);
    private static final MaterialCondition ON_CEILING = stoneDepthCheck(0, false, CaveSurface.CEILING);
    private static final MaterialCondition NOT_UNDER_WATER = waterBlockCheck(0, 0);
    private static final MaterialCondition AT_MOST_A_BLOCK_UNDER_WATER = waterBlockCheck(-1, 0);
    private static final MaterialCondition NOT_DEEP_UNDER_WATER = waterStartCheck(-6, -1);

    private static final MaterialRule STONE = of(Blocks.STONE);
    private static final MaterialRule DIRT = of(Blocks.DIRT);
    private static final MaterialRule DEEPSLATE = of(Blocks.DEEPSLATE);
    private static final MaterialRule WATER = of(Blocks.WATER);
    private static final MaterialRule AIR = of(Blocks.AIR);
    private static final MaterialRule ORANGE_TERRACOTTA = of(Blocks.DYED_TERRACOTTA.orange());
    private static final MaterialRule WHITE_TERRACOTTA = of(Blocks.DYED_TERRACOTTA.white());
    private static final MaterialRule SNOW = ifTrue(NOT_UNDER_WATER, of(Blocks.SNOW_BLOCK));
    private static final MaterialRule SAND = overHoles(Blocks.SANDSTONE, Blocks.SAND);
    private static final MaterialRule GRAVEL = overHoles(Blocks.STONE, Blocks.GRAVEL);
    /** The heights of the beaches: near the sea level. */
    private static final MaterialCondition SHORE = yStartCheck(absolute(60), 0), LOW = not(yStartCheck(absolute(66), 0));
    private static final MaterialRule NO_GROUND = ifTrue(from(64), AIR);
    private static final Block BROWN_CLAY = block("pv:brown_clay"), BROWN_MUD = block("pv:brown_mud");
    private static final Block GRAY_CLAY = block("pv:gray_clay"), GRAY_MUD = block("pv:gray_mud");

    static void bootstrap(BootstrapContext<MaterialRule> context) {
        context.register(OVERWORLD, new VersusMaterialRules(context, context.lookup(Registries.BIOME), context.lookup(Registries.MATERIAL_RULE),
                context.lookup(Registries.DENSITY_FUNCTION)).overworld());
    }

    private static MaterialRule of(Block block) {
        return state(block.defaultBlockState());
    }

    /** A block that would fall, and a solid one where it would hang over a hole. */
    private static MaterialRule overHoles(Block solid, Block loose) {
        return sequence(ifTrue(ON_CEILING, of(solid)), of(loose));
    }

    private static MaterialCondition surfaceNoiseAbove(double value) {
        return noiseCondition2d(Noises.SURFACE, value / 8.25);
    }

    private static MaterialCondition from(int y) {
        return yBlockCheck(absolute(y), 0);
    }

    @SafeVarargs
    private MaterialCondition in(ResourceKey<Biome>... names) {
        return isBiome(biomes, names);
    }

    private MaterialRule register(String id, MaterialRule rule) {
        return registerAndWrap(context, VersusTerrain.key(Registries.MATERIAL_RULE, "overworld/" + id), rule);
    }

    private MaterialRule vanilla(String id) {
        return getRule(rules, ResourceKey.create(Registries.MATERIAL_RULE, VersusRecipes.id("overworld/" + id)));
    }

    private MaterialRule overworld() {
        return sequence(
                ifTrue(verticalGradient("bedrock_floor", VerticalAnchor.bottom(), VerticalAnchor.aboveBottom(5)), of(Blocks.BEDROCK)),
                vein("copper", Blocks.COPPER_ORE, Blocks.RAW_COPPER_BLOCK, 0.25F, Blocks.TERRACOTTA),
                vein("iron", Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK, 0.08F, Blocks.TUFF),
                ifTrue(abovePreliminarySurface(), surface()),
                ifTrue(in(Biomes.SULFUR_CAVES), vanilla("sulfur_cave_bands")),
                ifTrue(in(Biomes.ICE_CAVES), vanilla("ice_cave_bands")),
                ifTrue(in(Biomes.DEEP_DARK, VersusTerrain.key(Registries.BIOME, "caves/deep_caves")), DEEPSLATE),
                ifTrue(verticalGradient("deepslate", absolute(-8), absolute(6)), DEEPSLATE),
                // The clay stripe of the surface in the regular caves' stone too, on a 3D noise as vanilla's cave bands
                ifTrue(in(VersusTerrain.key(Registries.BIOME, "caves/regular_cave")),
                        register("regular_cave_bands", clayBands(VersusTerrain.CAVE_BANDS, true))),
                STONE);
    }

    private MaterialRule vein(String metal, Block ore, Block rawOre, float rawOreChance, Block filler) {
        return new OreVeinRule(ore.defaultBlockState(), rawOre.defaultBlockState(), filler.defaultBlockState(), rawOreChance,
                NoiseRouterData.getFunction(functions, VersusTerrain.key(Registries.DENSITY_FUNCTION, "overworld/ore_vein/" + metal + "_density")),
                NoiseRouterData.getFunction(functions, VersusTerrain.key(Registries.DENSITY_FUNCTION, "overworld/ore_vein/" + metal + "_richness")),
                NoiseRouterData.getFunction(functions, NoiseRouterData.ORE_VEIN_GAP));
    }

    private MaterialRule surface() {
        MaterialCondition badlands = in(Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS);
        MaterialCondition frozenOcean = in(Biomes.FROZEN_OCEAN, Biomes.DEEP_FROZEN_OCEAN);
        return sequence(
                ifTrue(DEEP_UNDER_FLOOR, ifTrue(not(in(Biomes.DESERT, Biomes.BEACH, Biomes.BADLANDS, Biomes.ERODED_BADLANDS, Biomes.WOODED_BADLANDS,
                        Biomes.FROZEN_PEAKS, Biomes.STONY_PEAKS)), ifTrue(not(verticalGradient("steep_stony_slopes", absolute(84), absolute(88))),
                        ifTrue(noiseCondition2d(Noises.SURFACE, -0.5, 0.5), ifTrue(steep(), STONE))))),
                ifTrue(not(in(Biomes.BADLANDS, Biomes.WOODED_BADLANDS, Biomes.ERODED_BADLANDS, Biomes.SWAMP, Biomes.BAMBOO_JUNGLE,
                        Biomes.MANGROVE_SWAMP, Biomes.STONY_SHORE)), ifTrue(LOW, sequence(ifTrue(SHORE, ifTrue(not(steep()), sequence(
                                ifTrue(noiseCondition2d(VersusTerrain.SAND_BEACH, 0.1), beach(Blocks.SANDSTONE, Blocks.SAND)),
                                ifTrue(noiseCondition2d(VersusTerrain.GRAVEL_BEACH, -Double.MAX_VALUE, -0.4),
                                        beach(Blocks.STONE, Blocks.GRAVEL, NO_GROUND)))))))),
                ifTrue(in(Biomes.STONY_SHORE), sequence(ifTrue(SHORE, ifTrue(LOW, sequence(
                        ifTrue(stoneDepthCheck(0, true, 7, CaveSurface.FLOOR), sequence(NO_GROUND, of(Blocks.SAND))),
                        ifTrue(DEEP_UNDER_FLOOR, STONE)))))),
                ifTrue(ON_FLOOR, sequence(
                        ifTrue(in(Biomes.WOODED_BADLANDS), ifTrue(yBlockCheck(absolute(97), 2),
                                sequence(ArrayUtils.add(badlandsStripes(Blocks.COARSE_DIRT), grass(AT_MOST_A_BLOCK_UNDER_WATER))))),
                        ifTrue(in(Biomes.SWAMP), puddles(62)),
                        ifTrue(in(Biomes.MANGROVE_SWAMP), puddles(60)))),
                ifTrue(badlands, badlands()),
                ifTrue(ON_FLOOR, ifTrue(AT_MOST_A_BLOCK_UNDER_WATER, sequence(
                        ifTrue(frozenOcean, ifTrue(hole(), sequence(ifTrue(NOT_UNDER_WATER, AIR), ifTrue(temperature(), of(Blocks.ICE)), WATER))),
                        floor()))),
                ifTrue(NOT_DEEP_UNDER_WATER, sequence(
                        ifTrue(ON_FLOOR, ifTrue(frozenOcean, ifTrue(hole(), WATER))),
                        ifTrue(UNDER_FLOOR, underFloor()),
                        ifTrue(in(Biomes.WARM_OCEAN), ifTrue(DEEP_UNDER_FLOOR, of(Blocks.SANDSTONE))),
                        ifTrue(in(Biomes.DESERT), ifTrue(stoneDepthCheck(0, true, 30, CaveSurface.FLOOR), of(Blocks.SANDSTONE))))),
                ifTrue(UNDER_FLOOR, ifTrue(in(Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN), of(GRAY_CLAY))),
                ifTrue(ON_FLOOR, sequence(ifTrue(in(Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS), STONE), ifTrue(in(Biomes.WARM_OCEAN), SAND), GRAVEL)));
    }

    /** Loose blocks by the water, over solid ones where they would fall. */
    private static MaterialRule beach(Block solid, Block loose, MaterialRule... first) {
        return sequence(
                ifTrue(UNDER_FLOOR, sequence(ArrayUtils.addAll(first, ifTrue(stoneDepthCheck(3, false, CaveSurface.CEILING), of(solid)), of(loose)))),
                ifTrue(NOT_DEEP_UNDER_WATER, sequence(ArrayUtils.addAll(first, ifTrue(UNDER_FLOOR, overHoles(solid, loose))))),
                ifTrue(DEEP_UNDER_FLOOR, of(solid)));
    }

    /** Grass from y 48 up, where the condition on the water holds; dirt elsewhere. */
    private static MaterialRule grass(MaterialCondition water) {
        return sequence(ifTrue(from(48), ifTrue(water, of(Blocks.GRASS_BLOCK))), DIRT);
    }

    private static MaterialRule puddles(int minY) {
        return ifTrue(from(minY), ifTrue(not(from(63)), ifTrue(noiseCondition2d(Noises.SWAMP, 0), WATER)));
    }

    private static MaterialRule[] badlandsStripes(Block block) {
        return new MaterialRule[] {ifTrue(noiseCondition2d(Noises.SURFACE, -0.909, -0.5454), of(block)),
                ifTrue(noiseCondition2d(Noises.SURFACE, -0.1818, 0.1818), of(block)),
                ifTrue(noiseCondition2d(Noises.SURFACE, 0.5454, 0.909), of(block))};
    }

    private static MaterialRule badlands() {
        MaterialCondition bandsFrom = yStartCheck(absolute(74), 1);
        return sequence(
                ifTrue(ON_FLOOR, sequence(
                        ifTrue(from(256), ORANGE_TERRACOTTA),
                        ifTrue(bandsFrom, sequence(ArrayUtils.add(badlandsStripes(Blocks.TERRACOTTA), bandlands()))),
                        ifTrue(AT_MOST_A_BLOCK_UNDER_WATER, overHoles(Blocks.RED_SANDSTONE, Blocks.RED_SAND)),
                        ifTrue(not(hole()), ORANGE_TERRACOTTA),
                        ifTrue(NOT_DEEP_UNDER_WATER, WHITE_TERRACOTTA),
                        GRAVEL)),
                ifTrue(yStartCheck(absolute(63), -1), sequence(ifTrue(from(63), ifTrue(not(bandsFrom), ORANGE_TERRACOTTA)), bandlands())),
                ifTrue(UNDER_FLOOR, ifTrue(NOT_DEEP_UNDER_WATER, WHITE_TERRACOTTA)));
    }

    /** The ground's top block by biome. */
    private MaterialRule floor() {
        MaterialRule powderSnow = powderSnow(0.35, 0.6), grass = grass(NOT_UNDER_WATER);
        MaterialRule clay = register("clay_bands", clayBands(VersusTerrain.SURFACE_BANDS, false));
        MaterialRule mud = register("mud_bands", bands(VersusTerrain.SURFACE_BANDS, false, new double[] {-0.42, -0.36, -0.32, -0.2, -0.16, -0.1},
                BROWN_CLAY, Blocks.COARSE_DIRT, BROWN_MUD, Blocks.COARSE_DIRT, BROWN_CLAY));
        return sequence(
                ifTrue(in(Biomes.FROZEN_PEAKS), frozenPeaks(0, 0)),
                ifTrue(in(Biomes.SNOWY_SLOPES), sequence(ifTrue(steep(), STONE), powderSnow, SNOW)),
                ifTrue(in(Biomes.JAGGED_PEAKS), sequence(ifTrue(steep(), STONE), SNOW)),
                ifTrue(in(Biomes.GROVE), sequence(powderSnow, SNOW)),
                topAndUnder(),
                ifTrue(in(Biomes.WINDSWEPT_SAVANNA), sequence(ifTrue(surfaceNoiseAbove(1.75), STONE),
                        ifTrue(surfaceNoiseAbove(-0.5), of(Blocks.COARSE_DIRT)))),
                ifTrue(in(Biomes.WINDSWEPT_GRAVELLY_HILLS), gravellyHills(grass)),
                ifTrue(in(Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA),
                        sequence(ifTrue(surfaceNoiseAbove(1.75), of(Blocks.COARSE_DIRT)), ifTrue(surfaceNoiseAbove(-0.95), of(Blocks.PODZOL)))),
                ifTrue(in(Biomes.ICE_SPIKES), SNOW),
                ifTrue(in(Biomes.MANGROVE_SWAMP), of(GRAY_MUD)),
                ifTrue(in(Biomes.MUSHROOM_FIELDS), of(Blocks.MYCELIUM)),
                ifTrue(in(Biomes.SNOWY_PLAINS), register("surface_bands", sequence(mud, clay))),
                ifTrue(in(Biomes.SAVANNA_PLATEAU), mud),
                ifTrue(in(Biomes.SNOWY_TAIGA), clay),
                grass);
    }

    /** What is under the ground's top block, by biome. */
    private MaterialRule underFloor() {
        MaterialRule powderSnow = powderSnow(0.45, 0.58);
        return sequence(
                ifTrue(in(Biomes.FROZEN_PEAKS), frozenPeaks(-0.5, -0.0625)),
                ifTrue(in(Biomes.SNOWY_SLOPES), sequence(ifTrue(steep(), STONE), powderSnow, SNOW)),
                ifTrue(in(Biomes.JAGGED_PEAKS), STONE),
                ifTrue(in(Biomes.GROVE), sequence(powderSnow, DIRT)),
                topAndUnder(),
                ifTrue(in(Biomes.WINDSWEPT_SAVANNA), ifTrue(surfaceNoiseAbove(1.75), STONE)),
                ifTrue(in(Biomes.WINDSWEPT_GRAVELLY_HILLS), gravellyHills(DIRT)),
                ifTrue(in(Biomes.MANGROVE_SWAMP), sequence(ifTrue(ON_FLOOR, of(GRAY_MUD)), of(GRAY_CLAY))),
                ifTrue(in(Biomes.SNOWY_PLAINS, Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU),
                        bands(VersusTerrain.SURFACE_BANDS, false, new double[] {-0.42, -0.1}, BROWN_CLAY)),
                ifTrue(in(Biomes.SNOWY_PLAINS, Biomes.SNOWY_TAIGA), bands(VersusTerrain.SURFACE_BANDS, false, new double[] {0.22, 0.52}, GRAY_CLAY)),
                ifTrue(AT_MOST_A_BLOCK_UNDER_WATER, DIRT),
                ifTrue(ON_FLOOR, ifTrue(noiseCondition2d(Noises.SURFACE, -0.1, 0.2), of(BROWN_MUD))),
                DIRT);
    }

    private static MaterialRule powderSnow(double from, double to) {
        return ifTrue(noiseCondition2d(Noises.POWDER_SNOW, from, to), ifTrue(NOT_UNDER_WATER, of(Blocks.POWDER_SNOW)));
    }

    private static MaterialRule frozenPeaks(double packedIceFrom, double iceFrom) {
        return sequence(ifTrue(steep(), of(Blocks.PACKED_ICE)),
                ifTrue(noiseCondition2d(Noises.PACKED_ICE, packedIceFrom, 0.2), of(Blocks.PACKED_ICE)),
                ifTrue(noiseCondition2d(Noises.ICE, iceFrom, 0.025), of(Blocks.ICE)), SNOW);
    }

    private static MaterialRule gravellyHills(MaterialRule soil) {
        return sequence(ifTrue(surfaceNoiseAbove(2), GRAVEL), ifTrue(surfaceNoiseAbove(1), STONE), ifTrue(surfaceNoiseAbove(-1), soil), GRAVEL);
    }

    /** The biomes whose top block is what is under it too. */
    private MaterialRule topAndUnder() {
        return sequence(
                ifTrue(in(Biomes.STONY_PEAKS), sequence(ifTrue(noiseCondition2d(Noises.CALCITE, -0.0125, 0.0125), of(Blocks.CALCITE)), STONE)),
                ifTrue(in(Biomes.STONY_SHORE), sequence(ifTrue(noiseCondition2d(Noises.GRAVEL, -0.05, 0.05), GRAVEL), STONE)),
                ifTrue(in(Biomes.WINDSWEPT_HILLS), ifTrue(surfaceNoiseAbove(1), STONE)),
                ifTrue(in(Biomes.WARM_OCEAN), SAND),
                ifTrue(in(Biomes.DESERT), SAND),
                ifTrue(in(Biomes.DRIPSTONE_CAVES), STONE),
                ifTrue(in(Biomes.SULFUR_CAVES), vanilla("biome_surface/sulfur_caves")),
                ifTrue(in(Biomes.ICE_CAVES), vanilla("biome_surface/ice_caves")));
    }

    /**
     * Bands between the edges, as a stripe in the middle of a noise with the ground's own block on both sides. On the ground a mud
     * stripe is brown mud ringed by 0 to 2 blocks of coarse dirt, then 0 to 3 of brown clay; a clay stripe goes cyan terracotta,
     * andesite, gray clay, andesite, cyan terracotta. The rings' widths come from how fast the noise changes at the edges (0.05 a
     * block on average).
     */
    private static MaterialRule bands(ResourceKey<NormalNoise> noise, boolean is3d, double[] edges, Block... blocks) {
        return sequence(IntStream.range(0, blocks.length)
                .mapToObj(i -> ifTrue(new NoiseThresholdCondition(noise, edges[i], edges[i + 1], is3d), of(blocks[i]))).toList());
    }

    private static MaterialRule clayBands(ResourceKey<NormalNoise> noise, boolean is3d) {
        return bands(noise, is3d, new double[] {0.22, 0.27, 0.32, 0.42, 0.47, 0.52},
                Blocks.DYED_TERRACOTTA.cyan(), Blocks.ANDESITE, GRAY_CLAY, Blocks.ANDESITE, Blocks.DYED_TERRACOTTA.cyan());
    }
}
