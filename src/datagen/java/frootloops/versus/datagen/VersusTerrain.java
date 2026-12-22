package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.id;
import static frootloops.versus.mod.environment.worldgen.PvWorldgenConstants.*;

import frootloops.versus.mod.environment.worldgen.density.AquiferFloodedness;
import frootloops.versus.mod.environment.worldgen.density.AquiferSpread;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.TerrainProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.CubicSpline;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.util.valueproviders.TrapezoidFloat;
import net.minecraft.util.valueproviders.UniformFloat;
import net.minecraft.util.valueproviders.VeryBiasedToBottomInt;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseRouterData;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.OverworldFunctionSet;
import net.minecraft.world.level.levelgen.SpawnTargetPoint;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CanyonWorldCarver;
import net.minecraft.world.level.levelgen.carver.CaveWorldCarver;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.generator.NoiseFunction;
import net.minecraft.world.level.levelgen.densityfunction.op.SplineFunction.Coordinate;
import net.minecraft.world.level.levelgen.heightproviders.HeightProvider;
import net.minecraft.world.level.levelgen.heightproviders.TrapezoidHeight;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.minecraft.world.level.levelgen.heightproviders.WeightedListHeight;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

/**
 * The terrain of Improved worlds: its noises, the density functions that shape the ground, caves, rivers and veins, the carvers
 * and the noise settings that name them all. What the surface is made of is in {@link VersusMaterialRules}. The numbers shared
 * with the aquifer's Java come from PvWorldgenConstants; the aquifer's own two density functions only name its inputs.
 */
public class VersusTerrain extends FabricDynamicRegistryProvider {

    public VersusTerrain(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Terrain";
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        Stream.of(Registries.NOISE, Registries.DENSITY_FUNCTION, Registries.MATERIAL_RULE, Registries.NOISE_SETTINGS, Registries.CARVER)
                .forEach(registry -> entries.addAll(registries.lookupOrThrow(registry)));
    }

    static <T> ResourceKey<T> key(ResourceKey<? extends Registry<T>> registry, String id) {
        return ResourceKey.create(registry, id("pv:" + id));
    }

    // --- Noises: the first octave's power of two, and each octave's amplitude ------------------------------------------

    static final ResourceKey<NormalNoise> SURFACE_BANDS = key(Registries.NOISE, "surface_bands");
    static final ResourceKey<NormalNoise> CAVE_BANDS = key(Registries.NOISE, "cave_bands");
    static final ResourceKey<NormalNoise> SAND_BEACH = key(Registries.NOISE, "sand_beach");
    static final ResourceKey<NormalNoise> GRAVEL_BEACH = key(Registries.NOISE, "gravel_beach");
    private static final ResourceKey<NormalNoise> HIGH_RIVER = key(Registries.NOISE, "high_river");
    private static final ResourceKey<NormalNoise> HIGH_RIVER_BANK = key(Registries.NOISE, "high_river_bank");
    private static final ResourceKey<NormalNoise> CAVE_BASINS = key(Registries.NOISE, "cave_basins");

    static void noises(BootstrapContext<NormalNoise> context) {
        context.register(HIGH_RIVER, NormalNoise.createParity(-7, 1, 2, 1));
        context.register(CAVE_BASINS, NormalNoise.createParity(-9, 1, 1));
        double[] beach = new double[29];
        Arrays.setAll(beach, octave -> octave < 10 ? 1 : octave == 10 ? 40 : octave == 11 ? 20 : 10);
        context.register(SAND_BEACH, NormalNoise.createParity(-7, beach));
        context.register(GRAVEL_BEACH, NormalNoise.createParity(-7, beach));
        // The material rules' bands are about 32 blocks across: the surface's have a fourth octave for ragged edges, the
        // caves' are like vanilla's own cave bands
        context.register(SURFACE_BANDS, NormalNoise.createParity(-5, 1, 1, 1, 1));
        context.register(CAVE_BANDS, NormalNoise.createParity(-5, 1, 0, 1));
        // The high river's banks' ragged undersides: lumps about 8 blocks across
        context.register(HIGH_RIVER_BANK, NormalNoise.createParity(-4, 1, 1));
    }

    // --- Density functions ---------------------------------------------------------------------------------------------

    /** Vanilla's functions of the overworld that ours keep: the climate and the jaggedness. */
    private static final OverworldFunctionSet<ResourceKey<DensityFunction>> VANILLA = NoiseRouterData.OVERWORLD_FUNCTIONS;
    /** As good as infinite: beyond any density. */
    private static final double FAR = 1000000;
    /** What a cut is where it cuts nothing, vanilla's own for noodles: the final density takes the minimum with it. */
    private static final double NO_CUT = 64;
    /** The high river's banks' value where they make ground and where they don't: the final density takes the maximum with it. */
    private static final double BANK_SOLID = 1, NO_FILL = -64;

    static void functions(BootstrapContext<DensityFunction> context) {
        Functions functions = new Functions(context, context.lookup(Registries.DENSITY_FUNCTION), context.lookup(Registries.NOISE));
        functions.terrain();
        functions.caves();
        functions.highRiver();
        functions.oreVeins();
    }

    private static DensityFunction k(double value) {
        return DensityFunctions.constant((float) value);
    }

    private static DensityFunction min(DensityFunction a, DensityFunction b) {
        return DensityFunctions.min(a, b);
    }

    private static DensityFunction max(DensityFunction a, DensityFunction b) {
        return DensityFunctions.max(a, b);
    }

    private static DensityFunction sum(DensityFunction a, DensityFunction b, DensityFunction c) {
        return a.add(b.add(c));
    }

    private static DensityFunction clamp(DensityFunction x, double min, double max) {
        return x.clamp((float) min, (float) max);
    }

    private static DensityFunction lerp(DensityFunction alpha, DensityFunction first, DensityFunction second) {
        return DensityFunctions.lerp(alpha, first, second);
    }

    private static DensityFunction cache(DensityFunction x) {
        return DensityFunctions.cache(x);
    }

    /** The function on the terrain's cells, 4 by 8 by 4 blocks, interpolated between their corners. */
    private static DensityFunction interpolated(DensityFunction x) {
        return DensityFunctions.interpolated(x, 4, 8);
    }

    /** One value at a height, another at a second one, and between them in between: the first and the last beyond them. */
    private static DensityFunction gradient(int fromY, int toY, double from, double to) {
        return DensityFunctions.yClampedGradient(fromY, toY, (float) from, (float) to);
    }

    /** `then` where min <= x < max, `otherwise` elsewhere. */
    private static DensityFunction inRange(DensityFunction x, double min, double max, DensityFunction then, DensityFunction otherwise) {
        return DensityFunctions.rangeChoice(x, (float) min, (float) max, then, otherwise);
    }

    private static DensityFunction below(DensityFunction x, double max, DensityFunction then, DensityFunction otherwise) {
        return inRange(x, -FAR, max, then, otherwise);
    }

    private static DensityFunction positive(DensityFunction x, DensityFunction then, DensityFunction otherwise) {
        return inRange(x, Float.MIN_VALUE, FAR, then, otherwise);
    }

    /** 0 at `start`, 1 at `end` (either way round), t * t * (3 - 2 * t) between, t the clamped distance from `start`. */
    private static DensityFunction smoothstep(DensityFunction x, double start, double end) {
        DensityFunction t = clamp((start == 0 ? x : x.add(k(-start))).mul(k(1 / (end - start))), 0, 1);
        return t.square().mul(k(3).add(t.mul(-2)));
    }

    /**
     * One of the high river's two layers on one path (the noise's zero line). Where the ground climbs from one to the other, the
     * lower one cuts a gorge that the upper one ends at and falls into.
     *
     * @param closed the depth of its surface under the ground from which on there is no river
     * @param gorge  the share of its width it still has there, so the gorge's head is a wall; 0 narrows to nothing
     */
    private record River(int y, int bed, double halfWidth, double widening, double flare, double closed, double gorge,
                         int bankBottom, int bankTaper) {
        static final River LOWER = new River(HIGH_RIVER_Y, HIGH_RIVER_BED, HIGH_RIVER_HALF_WIDTH, HIGH_RIVER_WIDENING, HIGH_RIVER_FLARE_WIDENING,
                HIGH_RIVER_CLOSED, HIGH_RIVER_GORGE_WIDTH, HIGH_RIVER_BANK_MIN_Y, HIGH_RIVER_BANK_TAPER);
        static final River UPPER = new River(HIGH_RIVER_UPPER_Y, HIGH_RIVER_UPPER_BED, HIGH_RIVER_UPPER_HALF_WIDTH, HIGH_RIVER_UPPER_WIDENING,
                HIGH_RIVER_UPPER_FLARE_WIDENING, HIGH_RIVER_UPPER_CLOSED, 0, HIGH_RIVER_UPPER_BANK_MIN_Y, HIGH_RIVER_UPPER_BANK_TAPER);
    }

    private record Functions(BootstrapContext<DensityFunction> context, HolderGetter<DensityFunction> functions, HolderGetter<NormalNoise> noises) {

        private DensityFunction vanilla(ResourceKey<DensityFunction> key) {
            return NoiseRouterData.getFunction(functions, key);
        }

        private DensityFunction ours(String id) {
            return vanilla(key(Registries.DENSITY_FUNCTION, "overworld/" + id));
        }

        private DensityFunction register(String id, DensityFunction function) {
            return NoiseRouterData.registerAndWrap(context, key(Registries.DENSITY_FUNCTION, "overworld/" + id), function);
        }

        private DensityFunction noise(ResourceKey<NormalNoise> noise, double xzScale, double yScale) {
            return DensityFunctions.noise(noises.getOrThrow(noise), xzScale, yScale);
        }

        /** `inside` at the heights from `minY` up to below `endY`. */
        private DensityFunction heights(int minY, int endY, DensityFunction inside, DensityFunction outside) {
            return inRange(vanilla(NoiseRouterData.Y), minY - 0.5, endY - 0.5, inside, outside);
        }

        private void terrain() {
            DensityFunction ridges = vanilla(NoiseRouterData.RIDGES);
            DensityFunction noiseZone = register("noise_zone", noiseZone());
            Coordinate continents = new Coordinate(vanilla(VANILLA.continents())), erosion = new Coordinate(vanilla(VANILLA.erosion()));
            Coordinate folded = new Coordinate(vanilla(NoiseRouterData.RIDGES_FOLDED));
            DensityFunction offset = register("offset", NoiseRouterData.splineWithBlending(k(-0.50375)
                    .add(shattered(noiseZone, TerrainProvider.overworldOffset(continents, erosion, folded, false), erosion)),
                    DensityFunctions.blendOffset()));
            DensityFunction factor = register("factor", NoiseRouterData.splineWithBlending(
                    shattered(noiseZone, TerrainProvider.overworldFactor(continents, erosion, new Coordinate(ridges), folded, false), erosion),
                    NoiseRouterData.BLENDING_FACTOR));
            // The surface-level estimates the aquifer and the material rules read are vanilla's with this offset and factor
            DensityFunction surfaceLevel = register("preliminary_surface_level", NoiseRouterData.preliminarySurfaceLevel(offset, factor, false));
            register("chunk_surface_level", DensityFunctions.interpolated(surfaceLevel, 16, 1));

            // Vanilla's depth, lowered along rivers in y 54 to 127
            DensityFunction river = min(k(0), gradient(54, 74, 0, -1).add(gradient(56, 120, 0, 1)).add(ridges.mul(6.75F).square()));
            DensityFunction depth = register("depth", NoiseRouterData.offsetToDepth(offset)
                    .add(heights(54, 128, inRange(ridges, -0.2, 0.2, river, k(0)), k(0))));

            // Depth with jagged peaks, scaled by the factor, plus the 3D base noise; rivers cut in. In the 3D-noise zone the base
            // noise fades out between NOISE_CAP_FROM_Y and NOISE_CAP_TO_Y (Beta's heights): above the second the density is the
            // smooth depth's, so no ground stands there.
            DensityFunction peaks = vanilla(VANILLA.jaggedness()).mul(cache(noise(Noises.JAGGED, 1500, 0)).halfNegative());
            DensityFunction shaped = NoiseRouterData.noiseGradientDensity(factor, depth.add(peaks));
            DensityFunction capped = noiseZone.mul(gradient((int) NOISE_CAP_FROM_Y, (int) NOISE_CAP_TO_Y, 0, 1));
            DensityFunction base = vanilla(NoiseRouterData.BASE_3D_NOISE_OVERWORLD).mul(k(1).sub(capped));
            DensityFunction channel = gradient(50, 74, 0.8, -1.2).add(gradient(68, 90, 0, 0.3).add(gradient(68, 128, 0, 0.89)))
                    .add(ridges.mul(7).square());
            DensityFunction riverCarver = heights(48, 256, inRange(ridges, -0.22, 0.22, channel, k(1)), k(1));
            DensityFunction slopedCheese = register("sloped_cheese", cache(min(riverCarver, shaped.add(base))));

            register("terrain", NoiseRouterData.slideOverworld(false, caves(slopedCheese)));

            // The interpolated terrain, scaled and squeezed, cut by the noodles, filled by the high river's banks and cut by its valleys
            DensityFunction ground = min(NoiseRouterData.postProcess(ours("terrain"), 4, 8), ours("caves/corridor_noodle"));
            DensityFunction banked = max(ground, max(ours("high_river/bank"), ours("high_river/upper_bank")));
            DensityFunction valleys = min(ours("high_river/valley"), ours("high_river/upper_valley"));
            register("final_density", min(banked, valleys).add(DensityFunctions.beardifier()));
            register("aquifer_barrier", noise(Noises.AQUIFER_BARRIER, 1, 0.5));
        }

        /**
         * Where the shattered terrain is, 0 to 1: the box of humidity, erosion and continentalness in PvWorldgenConstants, rising
         * smoothly over each fade inside an edge; continentalness only from its low edge.
         */
        private DensityFunction noiseZone() {
            DensityFunction humidity = vanilla(VANILLA.vegetation()), erosion = vanilla(VANILLA.erosion());
            return cache(smoothstep(humidity, NOISE_ZONE_HUMIDITY_MIN, NOISE_ZONE_HUMIDITY_MIN + NOISE_ZONE_HUMIDITY_FADE)
                    .mul(smoothstep(humidity, NOISE_ZONE_HUMIDITY_MAX, NOISE_ZONE_HUMIDITY_MAX - NOISE_ZONE_HUMIDITY_FADE))
                    .mul(smoothstep(erosion, NOISE_ZONE_EROSION_MIN, NOISE_ZONE_EROSION_MIN + NOISE_ZONE_EROSION_FADE)
                            .mul(smoothstep(erosion, NOISE_ZONE_EROSION_MAX, NOISE_ZONE_EROSION_MAX - NOISE_ZONE_EROSION_FADE)))
                    .mul(smoothstep(vanilla(VANILLA.continents()), NOISE_ZONE_CONTINENTALNESS_MIN,
                            NOISE_ZONE_CONTINENTALNESS_MIN + NOISE_ZONE_CONTINENTALNESS_FADE)));
        }

        /**
         * The terrain under the sloped cheese, with its caves. Pillars stand in every cave: below the surface layer in the cheese
         * caves, entrances and spaghetti; in the surface layer in the entrances, scaled with them, and under the minimum with the
         * sloped cheese, so never above the ground.
         */
        private DensityFunction caves(DensityFunction slopedCheese) {
            DensityFunction entrances = ours("caves/entrances");
            DensityFunction cheese = noise(Noises.CAVE_LAYER, 1, 8).square().mul(4).add(noise(Noises.CAVE_CHEESE, 1, 2 / 3.0).add(0.27F).clamp(-1, 1)
                    .add(slopedCheese.mul(-0.64F).add(1.5F).clamp(0, 0.5F)));
            DensityFunction withSpaghetti = min(min(cheese, entrances), k(1).add(vanilla(NoiseRouterData.SPAGHETTI_ROUGHNESS_FUNCTION)));
            DensityFunction pillars = min(k(0.3), max(k(-0.02), max(k(0), noise(Noises.PILLAR, 20, 0.5).add(-0.15F)).mul(0.7F).add(-0.2F)));
            DensityFunction standing = below(pillars, 0.03, k(-FAR), pillars);
            return below(slopedCheese, 1.5625, min(slopedCheese, max(entrances, standing).mul(5)), max(withSpaghetti, standing));
        }

        /** Cave entrances and spaghetti tunnels, the noodles' inputs and what the aquifer keeps dry or floods along them. */
        private void caves() {
            DensityFunction entrances = register("caves/entrances", entrances());
            // The noodles' inputs without their interpolation, in y -60 to 320: the aquifer's basins read them at cell corners
            DensityFunction toggle = register("caves/noodle_toggle", heights(-60, 321, noise(Noises.NOODLE, 1, 1), k(-1)));
            DensityFunction thickness = register("caves/noodle_thickness",
                    heights(-60, 321, noise(Noises.NOODLE_THICKNESS, 1, 1).mul(-0.025F).add(-0.075F), k(0)));
            DensityFunction ridgeA = register("caves/noodle_ridge_a", heights(-60, 321, noise(Noises.NOODLE_RIDGE_A, 8 / 3.0, 8 / 3.0), k(0)));
            DensityFunction ridgeB = register("caves/noodle_ridge_b", heights(-60, 321, noise(Noises.NOODLE_RIDGE_B, 8 / 3.0, 8 / 3.0), k(0)));
            // Fewer noodles near the surface and in the deep layers
            DensityFunction bias = gradient(96, 56, -0.05, 0.08).add(gradient(56, 40, 0, -0.1)
                    .add(sum(gradient(32, 20, 0, 0.1), gradient(-8, -32, 0, -0.3), gradient(-52, -64, 0, 0.35))));
            register("caves/noodle", bias.add(tunnel(toggle, thickness, ridgeA, ridgeB)));

            // The entrance value the corridors' zone and the dry noodles are decided by, over the dry noodles' heights: it reaches
            // the cell corners at y -16 and 32; the corridors' layers only read the corners from y -8 to 24
            DensityFunction zone = register("caves/corridor_entrances",
                    interpolated(heights(DRY_NOODLE_MIN_Y, DRY_NOODLE_MAX_Y + 1, entrances, k(1))));
            // The bias with dry paths: at most DRY_NOODLE_BIAS in their heights, where it otherwise keeps noodles out, so some lead
            // down through those layers. It meets the bias at the band's ends, where that is lower already.
            DensityFunction pathBias = heights(DRY_NOODLE_MIN_Y, DRY_NOODLE_MAX_Y + 1, min(bias, k(DRY_NOODLE_BIAS)), bias);
            // The final density's noodle: the tunnel from interpolated inputs, with the corridors' bias in the basin layers. Where
            // the entrance value says a flooded cave is near, the bias moves to CORRIDOR_BIAS, and on to CORRIDOR_FLARE_BIAS nearer
            // the caves. In those layers the dry paths' bias only holds away from the entrance caves, over the same taper, so the
            // noodles it adds rarely meet the flooded ones; above and below them it holds everywhere, so the paths join the caves.
            DensityFunction share = clamp(k(CORRIDOR_ENTRANCES).sub(zone).mul(k(CORRIDOR_ZONE_SCALE)), 0, 1);
            DensityFunction dry = clamp(zone.sub(k(CORRIDOR_ENTRANCES)).mul(k(CORRIDOR_ZONE_SCALE)), 0, 1);
            DensityFunction flare = clamp(k(CORRIDOR_FLARE_FROM).sub(zone).mul(k(CORRIDOR_FLARE_SCALE)), 0, 1);
            DensityFunction corridorBias = lerp(share, lerp(dry, bias, pathBias), lerp(flare, k(CORRIDOR_BIAS), k(CORRIDOR_FLARE_BIAS)));
            DensityFunction noodle = register("caves/corridor_noodle", heights(BASIN_MIN_Y + 1, CORRIDOR_MAX_Y, corridorBias, pathBias)
                    .add(tunnel(interpolated(toggle), interpolated(thickness), interpolated(ridgeA), interpolated(ridgeB))));
            // What the aquifer keeps dry in the basin layers, the noodle outside the corridors' zone: within DRY_PATH_SHELL of where
            // it opens a block the basins place no water. And what it floods there: the noodle inside the zone.
            register("caves/dry_paths", inRange(zone, CORRIDOR_ENTRANCES, FAR, noodle, k(NO_CUT)));
            register("caves/flooded_corridors", below(zone, CORRIDOR_ENTRANCES, noodle, k(NO_CUT)));

            // The basins' level by column: their water, barriers and flooded corridors only reach up to it. Flat steps by the noise,
            // from the basin layers' bottom (no lakes, and dry caves), each climbing over BASIN_LEVEL_STEP_WIDTH of it
            DensityFunction level = basinStep(k(BASIN_LEVEL_DRY), BASIN_LEVEL_LOW_FROM, BASIN_LEVEL_LOW - BASIN_LEVEL_DRY);
            level = basinStep(level, BASIN_LEVEL_MID_FROM, BASIN_LEVEL_MID - BASIN_LEVEL_LOW);
            register("caves/basin_level", basinStep(level, BASIN_LEVEL_FULL_FROM, BASIN_LEVEL_FULL - BASIN_LEVEL_MID));
        }

        private DensityFunction basinStep(DensityFunction level, double from, int rise) {
            return level.add(clamp(noise(CAVE_BASINS, 1, 0).sub(k(from)).div(k(BASIN_LEVEL_STEP_WIDTH)), 0, 1).mul(rise));
        }

        /** 64 (solid) where the toggle is off, else the thickness plus the larger ridge. */
        private DensityFunction tunnel(DensityFunction toggle, DensityFunction thickness, DensityFunction ridgeA, DensityFunction ridgeB) {
            return below(toggle, -0.2, k(NO_CUT), thickness.add(max(ridgeA.abs(), ridgeB.abs()).mul(1.5F)));
        }

        /**
         * Cave entrances and spaghetti tunnels, plus the ramen caves in y 0 to 43. The height terms (lower is more caves): fewer
         * near the surface, most in y 28 to 38, few in y -16 to 18 but the basins' lakes, more again around y -40. A small rise
         * centred on y 24 thins the caves there, just over the lakes.
         */
        private DensityFunction entrances() {
            DensityFunction shape = gradient(-4, 8, 0, 1).mul(gradient(8, 16, 1.4, 1)).mul(gradient(16, 44, 1.2, 0));
            DensityFunction ramen = shape.mul(noise(Noises.NOODLE_RIDGE_A, 4, 2).mul(0.08F).add(-0.2F).add(noise(Noises.NOODLE, 3, 3).abs()));
            DensityFunction aroundY24 = gradient(30, 24, 0, 0.03).add(gradient(24, 18, 0, -0.03));
            DensityFunction heights = gradient(96, 72, 0.15, 0).add(gradient(66, 56, -0.1, 0.025))
                    .add(gradient(48, 38, 0, -0.155).add(gradient(28, 18, 0, 0.265).add(aroundY24)
                            .add(gradient(-16, -40, 0, -0.23).add(gradient(-40, -60, 0, 0.245)))));
            DensityFunction roughness = vanilla(NoiseRouterData.SPAGHETTI_ROUGHNESS_FUNCTION);
            DensityFunction entrance = noise(Noises.CAVE_ENTRANCE, 0.8, 0.75).add(0.37F).add(gradient(-10, 30, 0.3, 0));
            DensityFunction spaghetti = max(spaghetti(Noises.SPAGHETTI_3D_1), spaghetti(Noises.SPAGHETTI_3D_2))
                    .add(noise(Noises.SPAGHETTI_3D_THICKNESS, 1, 1).mul(-0.0115F).add(-0.0765F));
            return cache(heights(0, 44, min(k(0), ramen.add(0.1F).mul(2)), k(0))
                    .add(min(vanilla(VANILLA.continents()), k(0.1)).mul(-0.1F).add(heights)
                            .add(min(entrance, roughness.add(spaghetti.clamp(-1, 1))))));
        }

        /** A spaghetti noise, stretched by how rare its tunnels are there, as vanilla's. */
        private DensityFunction spaghetti(ResourceKey<NormalNoise> noise) {
            return DensityFunctions.intervalSelect(cache(noise(Noises.SPAGHETTI_3D_RARITY, 2, 1)), FloatList.of(-0.5F, 0, 0.5F),
                    Stream.of(0.75F, 1F, 1.5F, 2F).map(rarity -> noise(noise, 1.0 / rarity, 1.0 / rarity).mul(rarity)).toList()).abs();
        }

        private void highRiver() {
            register("high_river", noise(HIGH_RIVER, 0.25, 0));
            register("high_river/valley", valley(River.LOWER, register("high_river/across", across(River.LOWER)), null));
            register("high_river/upper_valley", valley(River.UPPER, register("high_river/upper_across", across(River.UPPER)), River.LOWER));
            register("high_river/bank", bank(River.LOWER, null));
            register("high_river/upper_bank", bank(River.UPPER, River.LOWER));
        }

        /** The distance from the river's middle, interpolated on the terrain's cells. */
        private DensityFunction fromMiddle() {
            return cache(interpolated(ours("high_river")).abs());
        }

        /** How deep a layer's surface is under the ground's nominal surface. */
        private DensityFunction depthAtSurface(River river) {
            return cache(interpolated(DensityFunctions.sliceY(ours("depth"), river.y)));
        }

        /**
         * How open a layer is: nothing up to HIGH_RIVER_MIN_DEPTH (where the ground isn't above its water, so it would only run on
         * the ground or over it), widening to 1 at HIGH_RIVER_WIDE_DEPTH, 1 up to HIGH_RIVER_FULL_DEPTH, then narrowing into higher
         * ground: to nothing, or to its gorge's share of its width at the depth where it ends.
         */
        private DensityFunction activity(River river) {
            DensityFunction depth = depthAtSurface(river);
            DensityFunction widening = clamp(depth.sub(k(HIGH_RIVER_MIN_DEPTH)).div(k(HIGH_RIVER_WIDE_DEPTH - HIGH_RIVER_MIN_DEPTH)), 0, 1);
            double narrows = river.closed - HIGH_RIVER_FULL_DEPTH;
            if (river.gorge == 0) return min(widening, clamp(k(river.closed).sub(depth).div(k(narrows)), 0, 1));
            DensityFunction narrowing = clamp(k(1).add(depth.sub(k(HIGH_RIVER_FULL_DEPTH)).mul(k(-(1 - river.gorge) / narrows))), river.gorge, 1);
            return below(depth, river.closed, min(widening, narrowing), k(0));
        }

        /**
         * How far a layer's walls have leaned out by a depth under the ground's nominal surface: nothing from
         * HIGH_RIVER_FLARE_DEPTH down, then more the higher they get (the square of the height into that depth, so the lean grows
         * smoothly to the layer's flare per block at the nominal surface), and by the full flare per block above it.
         */
        private static DensityFunction flare(River river, DensityFunction depth) {
            DensityFunction into = clamp(k(HIGH_RIVER_FLARE_DEPTH).sub(depth), 0, HIGH_RIVER_FLARE_DEPTH);
            return into.square().mul(k(river.flare / (2 * HIGH_RIVER_FLARE_DEPTH * DEPTH_PER_BLOCK)))
                    .add(max(k(0), depth.mul(-1)).mul(k(river.flare / DEPTH_PER_BLOCK)));
        }

        /**
         * A layer's valley's half width by height at full activity: 0 at its bed's bottom less one, its half width at its surface,
         * and wider above it by its widening per block plus its walls' flare, as far as that reaches past the flare at the water:
         * so the walls rise steeply from the water where the ground stands high and open out at the rim. From HIGH_RIVER_RIM_HEIGHT
         * over the ground's nominal surface up they rise straight, through whatever ground stands there, to the terrain's top.
         */
        private DensityFunction fullHalfWidth(River river) {
            int top = HIGH_RIVER_VALLEY_MAX_Y;
            DensityFunction depth = depthAtSurface(river);
            DensityFunction depthHere = max(depth.sub(gradient(river.y, top, 0, (top - river.y) * DEPTH_PER_BLOCK)), k(-HIGH_RIVER_RIM_HEIGHT));
            DensityFunction widening = min(gradient(river.y, top, 0, (top - river.y) * river.widening),
                    max(k(0), depth.add(k(HIGH_RIVER_RIM_HEIGHT)).mul(k(river.widening / DEPTH_PER_BLOCK))));
            return gradient(river.y - river.bed - 1, river.y, 0, river.halfWidth).add(widening)
                    .add(max(k(0), flare(river, depthHere).sub(flare(river, depth))));
        }

        /** How far a block is from a layer's valley across it: the distance from the river's middle less the half width there; negative inside. */
        private DensityFunction across(River river) {
            return cache(fromMiddle().sub(activity(river).mul(fullHalfWidth(river))));
        }

        /** Whether a block is inside the lower layer's valley at this layer's surface: `then` there. */
        private DensityFunction overLower(River river, River lower, DensityFunction then, DensityFunction otherwise) {
            if (lower == null) return otherwise;
            return below(fromMiddle().sub(activity(lower).mul(DensityFunctions.sliceY(fullHalfWidth(lower), river.y))), 0, then, otherwise);
        }

        /**
         * The ground a layer runs in where the terrain leaves it open (a dip, a cave's mouth), so its water never stands over open
         * ground on a wall: from its surface down to its bank's bottom, solid within its half width plus HIGH_RIVER_BANK_MARGIN at
         * its surface, and wider by HIGH_RIVER_BANK_SLOPE per block down; both shrink with a river under half its full width, so a
         * narrowing river's tip has no more bank than water. Only where its water runs, and not inside the lower layer's valley.
         * The valleys' cut comes after it in the final density, so the river's own channel stays open.
         *
         * <p>Where a cave or a drop leaves it hanging, the bank is rock, not a cast: its slopes are more or less wide by a noise,
         * not at all at its surface, so the water keeps its walls, and by the full HIGH_RIVER_BANK_ROUGHNESS at its bottom; and
         * under its bottom it narrows to less than nothing over its taper, so it ends in a ragged keel instead of a flat ceiling.
         */
        private DensityFunction bank(River river, River lower) {
            int bottom = river.bankBottom, tip = bottom - river.bankTaper;
            DensityFunction rough = interpolated(noise(HIGH_RIVER_BANK, 1, 1)).mul(k(HIGH_RIVER_BANK_ROUGHNESS));
            DensityFunction activity = activity(river);
            DensityFunction reach = activity.mul(2).clamp(0, 1).mul(gradient(river.y, bottom, HIGH_RIVER_BANK_MARGIN,
                    HIGH_RIVER_BANK_MARGIN + (river.y - bottom) * HIGH_RIVER_BANK_SLOPE));
            DensityFunction water = activity.mul(k(river.halfWidth));
            DensityFunction slopes = water.add(reach.mul(k(1).add(rough.mul(gradient(river.y, bottom, 0, 1)))));
            DensityFunction keel = water.add(reach).mul(gradient(tip, bottom, -HIGH_RIVER_BANK_ROUGHNESS, 1).add(rough));
            DensityFunction inside = positive(heights(tip, bottom, keel, slopes).sub(fromMiddle()), k(BANK_SOLID), k(NO_FILL));
            return heights(tip, river.y + 1, overLower(river, lower, k(NO_FILL), positive(activity, inside, k(NO_FILL))), k(NO_FILL));
        }

        /**
         * A layer's valley, negative where it opens a block, NO_CUT elsewhere: from its bed's bottom up to HIGH_RIVER_VALLEY_MAX_Y,
         * inside its width. A layer over another opens nothing at and under its surface inside the lower one's valley, so it ends at
         * the lower one's gorge and falls into it. The aquifer puts water where this is negative at or under the surface.
         */
        private DensityFunction valley(River river, DensityFunction across, River lower) {
            int bottom = river.y - river.bed;
            DensityFunction opened = below(across, 0, across, k(NO_CUT));
            return heights(bottom, HIGH_RIVER_VALLEY_MAX_Y, positive(widest(river).sub(fromMiddle()),
                    heights(bottom, river.y + 1, overLower(river, lower, k(NO_CUT), opened), opened), k(NO_CUT)), k(NO_CUT));
        }

        /**
         * The half width a layer's valley doesn't reach at any height, by column: {@link #fullHalfWidth} with each of its terms at
         * its most, and a little more. A chunk the river stays this far from never works out the valley by height.
         */
        private DensityFunction widest(River river) {
            double flare = river.flare / DEPTH_PER_BLOCK * (HIGH_RIVER_FLARE_DEPTH / 2 + HIGH_RIVER_RIM_HEIGHT);
            return activity(river).mul(max(k(0), depthAtSurface(river).add(k(HIGH_RIVER_RIM_HEIGHT)).mul(k(river.widening / DEPTH_PER_BLOCK)))
                    .add(k(river.halfWidth + flare + 0.001)));
        }

        /**
         * Copper veins in terracotta at y 32 to 96 and iron ones in tuff at y -8 to 36, where the toggle is far enough on their side:
         * easier to reach than vanilla's (0.3, not 0.4) and more solid (0.85, not 0.7).
         */
        private void oreVeins() {
            DensityFunction toggle = register("ore_vein/toggle", cache(interpolated(heights(-60, 51, noise(Noises.ORE_VEININESS, 1.5, 1.5), k(0)))));
            // Positive inside a vein's ridges
            DensityFunction mask = register("ore_vein/mask", cache(k(0.08).sub(max(veinRidge(Noises.ORE_VEIN_A), veinRidge(Noises.ORE_VEIN_B)))));
            oreVein("copper", toggle, mask, 32, 96, 0.6);
            oreVein("iron", toggle.negate(), mask, -8, 36, 0.35);
        }

        private DensityFunction veinRidge(ResourceKey<NormalNoise> noise) {
            return interpolated(heights(-60, 51, noise(noise, 4, 4), k(0))).abs();
        }

        /** The chance of a vein's blocks, fading out over 20 blocks at its heights' ends, and that of ore among them: from 0.15 up to `ore`. */
        private void oreVein(String name, DensityFunction strength, DensityFunction mask, int minY, int maxY, double ore) {
            DensityFunction y = vanilla(NoiseRouterData.Y);
            DensityFunction fade = min(k(maxY).sub(y), y.sub(minY)).clamp(0, 20).mul(0.01F).add(-0.2F);
            register("ore_vein/" + name + "_density",
                    heights(minY, maxY + 1, positive(mask, inRange(strength.add(fade), 0.3, FAR, k(0.85), k(-1)), k(-1)), k(-1)));
            double slope = (ore - 0.15) / (0.6 - 0.3);
            register("ore_vein/" + name + "_richness", strength.clamp(0.3F, 0.6F).mul(k(slope)).add(k(0.15 - 0.3 * slope)));
        }
    }

    // --- Vanilla's terrain splines with the shattered terrain moved ----------------------------------------------------

    /**
     * Vanilla's offset and factor are splines of continentalness, erosion and the ridges, with one bump at erosion 0.40 to 0.58:
     * the ground about 22 blocks higher and the factor, which sets how much the 3D base noise shows, far lower, so overhangs and
     * floating pieces ("windswept" terrain, in every humidity and temperature). Here the bump belongs to the 3D-noise zone only.
     * Outside, the splines run on from the plain terrain below the bump to the plain terrain above it; inside, the terrain is the
     * bump's plateau, whatever the erosion.
     */
    private static DensityFunction shattered(DensityFunction noiseZone, CubicSpline<Coordinate> spline, Coordinate erosion) {
        return lerp(noiseZone, DensityFunctions.spline(atErosion(spline, erosion, false)), DensityFunctions.spline(atErosion(spline, erosion, true)));
    }

    /** The spline without the bump, or only its plateau: the coast's nodes, which have none, read erosion 0.5 there. */
    private static CubicSpline<Coordinate> atErosion(CubicSpline<Coordinate> spline, Coordinate erosion, boolean plateau) {
        if (!(spline instanceof CubicSpline.Multipoint<Coordinate>(
                Coordinate by, float[] at, List<CubicSpline<Coordinate>> values, float[] slopes))) {
            return spline;
        }
        boolean isErosion = by.equals(erosion);
        FloatList keptAt = new FloatArrayList(), keptSlopes = new FloatArrayList();
        List<CubicSpline<Coordinate>> keptValues = new ArrayList<>();
        for (int i = 0; i < at.length; i++) {
            CubicSpline<Coordinate> value = atErosion(values.get(i), erosion, plateau);
            if (isErosion && (at[i] == 0.45F || at[i] == 0.55F)) {
                if (plateau) return value;
                continue;
            }
            keptAt.add(at[i]);
            keptValues.add(value);
            keptSlopes.add(slopes[i]);
        }
        return new CubicSpline.Multipoint<>(isErosion && plateau ? new Coordinate(k(0.5)) : by,
                keptAt.toFloatArray(), keptValues, keptSlopes.toFloatArray());
    }

    // --- Noise settings ------------------------------------------------------------------------------------------------

    static void noiseSettings(BootstrapContext<NoiseGeneratorSettings> context) {
        HolderGetter<DensityFunction> densities = context.lookup(Registries.DENSITY_FUNCTION);
        Functions functions = new Functions(null, densities, context.lookup(Registries.NOISE));
        DensityFunction shiftX = functions.vanilla(NoiseRouterData.SHIFT_X), shiftZ = functions.vanilla(NoiseRouterData.SHIFT_Z);
        DensityFunction depth = functions.ours("depth"), entrances = functions.ours("caves/entrances");
        DensityFunction ridges = functions.vanilla(NoiseRouterData.RIDGES);
        context.register(key(Registries.NOISE_SETTINGS, "overworld"), new NoiseGeneratorSettings(
                NoiseSettings.create(-64, 336), Blocks.WATER.defaultBlockState(),
                new NoiseRouter(DensityFunctions.shiftedNoise2d(shiftX, shiftZ, 0.25, functions.noises.getOrThrow(Noises.TEMPERATURE)),
                        DensityFunctions.shiftedNoise2d(shiftX, shiftZ, 0.25, functions.noises.getOrThrow(Noises.VEGETATION)),
                        functions.vanilla(VANILLA.continents()), functions.vanilla(VANILLA.erosion()), depth, ridges,
                        functions.ours("chunk_surface_level"), functions.ours("final_density")),
                context.lookup(Registries.MATERIAL_RULE).getOrThrow(VersusMaterialRules.OVERWORLD),
                List.of(spawnTarget(densities, -1, -0.16F), spawnTarget(densities, 0.16F, 1)), SEA_LEVEL, false,
                Optional.of(new Aquifer.Config(functions.ours("aquifer_barrier"),
                        new AquiferFloodedness(depth, new NoiseFunction(functions.noises.getOrThrow(Noises.CONTINENTALNESS), 0.25, 0.1, shiftX,
                                DensityFunctions.zero(), shiftZ), ridges, entrances, functions.noise(Noises.SURFACE, 2, 1),
                                functions.noise(Noises.NOODLE, 3, 3),
                                functions.ours("high_river/valley"), functions.ours("high_river/upper_valley")),
                        new AquiferSpread(entrances, functions.ours("caves/noodle"), functions.noise(Noises.SURFACE, 4, 2),
                                functions.ours("caves/flooded_corridors"), functions.ours("caves/dry_paths"), functions.ours("caves/basin_level")),
                        functions.noise(Noises.AQUIFER_LAVA, 1, 1), k(0), functions.ours("preliminary_surface_level"))),
                false, NoiseGeneratorSettings.DebugFunctions.EMPTY));
    }

    /** Spawning inland and away from rivers, as vanilla, but not in the coldest, hottest, driest or wettest land. */
    private static SpawnTargetPoint spawnTarget(HolderGetter<DensityFunction> functions, float minRidge, float maxRidge) {
        return new SpawnTargetPoint(Map.<Holder<DensityFunction>, Climate.Parameter>of(
                functions.getOrThrow(VANILLA.temperature()), Climate.Parameter.span(-0.8F, 0.6F),
                functions.getOrThrow(VANILLA.vegetation()), Climate.Parameter.span(-0.8F, 0.8F),
                functions.getOrThrow(VANILLA.continents()), Climate.Parameter.span(-0.11F, 0.8F),
                functions.getOrThrow(VANILLA.erosion()), Climate.Parameter.span(-1, 1),
                functions.getOrThrow(NoiseRouterData.RIDGES), Climate.Parameter.span(minRidge, maxRidge)));
    }

    // --- Carvers -------------------------------------------------------------------------------------------------------

    static void carvers(BootstrapContext<WorldCarver> context) {
        context.register(key(Registries.CARVER, "cave"), cave(0.02F, TrapezoidHeight.of(VerticalAnchor.absolute(32), VerticalAnchor.absolute(64)),
                UniformFloat.of(0.1F, 0.9F), 1.6F, 1.3F));
        context.register(key(Registries.CARVER, "cave_extra_underground"), cave(0.03F, heights(-44, -16), UniformFloat.of(0.05F, 1.2F), 2.1F, 1.6F));
        context.register(key(Registries.CARVER, "deep_caves_extra_underground"),
                cave(0.125F, heights(-64, -24), UniformFloat.of(0.1F, 1.4F), 2.1F, 1.6F));
        context.register(key(Registries.CARVER, "canyon"),
                canyon(0.0125F, either(2, heights(40, 64), 1, heights(-38, -22)), UniformFloat.of(0.5F, 0.95F), 1, 1));
        context.register(key(Registries.CARVER, "deep_caves_canyons"),
                canyon(0.025F, either(2, heights(-8, 12), 3, heights(-24, -18)), UniformFloat.of(0.5F, 0.95F), 1, 1));
        context.register(key(Registries.CARVER, "deep_dark_canyon"), canyon(0.05F, heights(-32, -24), UniformFloat.of(0.65F, 1.05F), 1.75F, 0.75F));
    }

    private static CaveWorldCarver cave(float probability, HeightProvider y, UniformFloat roomHeight, float maxWidth, float maxHeight) {
        return new CaveWorldCarver(probability, y, VeryBiasedToBottomInt.of(0, 14), TrapezoidFloat.of(0, 3, 1), true, roomHeight,
                UniformFloat.of(0.7F, maxWidth), UniformFloat.of(0.8F, maxHeight), ConstantFloat.of(1), UniformFloat.of(-1, -0.4F));
    }

    private static CanyonWorldCarver canyon(float probability, HeightProvider y, UniformFloat rotation, float maxWidth, float height) {
        return new CanyonWorldCarver(probability, y, rotation, new CanyonWorldCarver.Shape(
                UniformFloat.of(0.5F, 0.9F), TrapezoidFloat.of(0, 12, 2), 3, UniformFloat.of(0.75F, maxWidth), height, 0, ConstantFloat.of(1)));
    }

    private static HeightProvider heights(int min, int max) {
        return UniformHeight.of(VerticalAnchor.absolute(min), VerticalAnchor.absolute(max));
    }

    private static HeightProvider either(int weight, HeightProvider heights, int otherWeight, HeightProvider other) {
        return new WeightedListHeight(WeightedList.<HeightProvider>builder().add(heights, weight).add(other, otherWeight).build());
    }
}
