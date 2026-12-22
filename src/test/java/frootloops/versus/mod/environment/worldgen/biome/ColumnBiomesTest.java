package frootloops.versus.mod.environment.worldgen.biome;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Pair;
import frootloops.versus.mod.environment.worldgen.TestGame;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.Climate.ParameterPoint;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Searching a chunk's biomes a column at a time gives the biomes the game's search gives, in the game's order of lookups. */
class ColumnBiomesTest {

    private static final int COLUMNS = 24, HEIGHTS = 96;

    @BeforeAll
    static void bootstrap() {
        TestGame.start();
    }

    @Test
    void theModsLayoutAsTheGameSearchesIt() {
        this.compare(PvBiomeLayout.build().stream().map(entry -> Pair.of(entry.parameters(), entry.biome())).toList(), false);
    }

    @Test
    void theGamesOwnLayoutsAsTheGameSearchesThem() {
        MultiNoiseBiomeSourceParameterList.knownPresets().values().forEach(preset -> this.compare(preset.values(), false));
    }

    /** Coarse boxes that overlap and touch: at most places several rows of different biomes are the nearest. */
    @Test
    void rowsThatTie() {
        Random random = new Random(3);
        List<ResourceKey<Biome>> biomes = List.of(Biomes.PLAINS, Biomes.DESERT, Biomes.FOREST, Biomes.TAIGA, Biomes.JUNGLE, Biomes.BEACH, Biomes.RIVER);
        List<Pair<ParameterPoint, ResourceKey<Biome>>> rows = new ArrayList<>();
        for (int row = 0; row < 400; row++) {
            Climate.Parameter[] axes = new Climate.Parameter[6];
            for (int axis = 0; axis < axes.length; axis++) {
                float from = random.nextInt(-4, 2) / 4F;
                axes[axis] = Climate.Parameter.span(from, axis == 4 ? from : from + random.nextInt(1, 7) / 4F);
            }
            rows.add(Pair.of(Climate.parameters(axes[0], axes[1], axes[2], axes[3], axes[4], axes[5], random.nextInt(2) / 4F), biomes.get(random.nextInt(biomes.size()))));
        }
        int ties = this.compare(rows, false);
        assertTrue(ties > 2000, "only " + ties + " ties between biomes");
    }

    /** A data pack's climate can change with height; such columns are searched the game's way. */
    @Test
    void aClimateThatChangesWithHeight() {
        this.compare(PvBiomeLayout.build().stream().map(entry -> Pair.of(entry.parameters(), entry.biome())).toList(), true);
    }

    /** How many of the lookups were ties between biomes, counted in short lists only. */
    private int compare(List<Pair<ParameterPoint, ResourceKey<Biome>>> rows, boolean byHeight) {
        ColumnBiomes<ResourceKey<Biome>> columns = new ColumnBiomes<>(new Climate.ParameterList<>(rows));
        // Its own list: a list remembers what was looked up last
        Climate.ParameterList<ResourceKey<Biome>> game = new Climate.ParameterList<>(rows), forElsewhere = new Climate.ParameterList<>(rows);
        Random random = new Random(7);
        DensityVolume volume = new DensityVolume(COLUMNS, HEIGHTS, COLUMNS, 0, -64, 0, 4, 4, 4);
        DensityBuffer[] climate = new DensityBuffer[6];
        for (int axis = 0; axis < climate.length; axis++) climate[axis] = DensityBuffer.createUnpooled(volume.size());
        List<Float> edges = new ArrayList<>();
        for (ParameterPoint row : rows.stream().map(Pair::getFirst).toList()) {
            edges.add(Climate.unquantizeCoord(row.temperature().min()));
            edges.add(Climate.unquantizeCoord(row.humidity().max()));
            edges.add(Climate.unquantizeCoord(row.erosion().min()));
        }
        for (int x = 0; x < COLUMNS; x++) {
            for (int z = 0; z < COLUMNS; z++) {
                float[] at = new float[5];
                // Every third column's climate lies on edges of rows, where the nearest ones tie
                for (int axis = 0; axis < at.length; axis++) at[axis] = x % 3 == 0 ? edges.get(random.nextInt(edges.size())) : (float) (random.nextGaussian() * 0.5);
                for (int y = 0; y < HEIGHTS; y++) {
                    int index = volume.indexUnchecked(x, y, z);
                    for (int axis = 0; axis < at.length; axis++) climate[axis].set(index, byHeight && y % 5 == 4 ? at[axis] + 0.3F : at[axis]);
                    climate[5].set(index, Math.round((1.2F - y / 60F) * 80) / 80F);
                }
            }
        }
        AtomicInteger elsewhere = new AtomicInteger();
        ColumnBiomes<ResourceKey<Biome>>.Chunk chunk = columns.chunk(volume, climate[0], climate[1], climate[2], climate[3], climate[5], climate[4], target -> {
            elsewhere.incrementAndGet();
            return forElsewhere.findValue(target);
        });
        // The first lookup of all has none before it, in both
        int ties = 0;
        for (int section = 0; section < HEIGHTS; section += 4) {
            for (int x = 0; x < COLUMNS; x++) {
                for (int y = section; y < section + 4; y++) {
                    for (int z = 0; z < COLUMNS; z++) {
                        int index = volume.indexUnchecked(x, y, z);
                        Climate.TargetPoint target = Climate.target(climate[0].get(index), climate[1].get(index), climate[2].get(index), climate[3].get(index),
                                climate[5].get(index), climate[4].get(index));
                        ResourceKey<Biome> expected = game.findValue(target), actual = chunk.at(x, y, z);
                        if (byHeight && expected != actual) {
                            // The search before isn't the same one: the row need only be as near
                            assertEquals(distance(rows, expected, target), distance(rows, actual, target), "at " + target);
                        } else if (!byHeight) {
                            assertEquals(expected, actual, "at " + target);
                            if (rows.size() < 1000 && ties(rows, target)) ties++;
                        }
                    }
                }
            }
        }
        if (byHeight) assertTrue(elsewhere.get() > 0);
        else assertEquals(0, elsewhere.get());
        return ties;
    }

    private static long distance(List<Pair<ParameterPoint, ResourceKey<Biome>>> rows, ResourceKey<Biome> biome, Climate.TargetPoint target) {
        return rows.stream().filter(row -> row.getSecond() == biome).mapToLong(row -> fitness(row.getFirst(), target)).min().orElseThrow();
    }

    private static boolean ties(List<Pair<ParameterPoint, ResourceKey<Biome>>> rows, Climate.TargetPoint target) {
        long least = rows.stream().mapToLong(row -> fitness(row.getFirst(), target)).min().orElseThrow();
        return rows.stream().filter(row -> fitness(row.getFirst(), target) == least).map(Pair::getSecond).distinct().count() > 1;
    }

    /** As the game's tree measures it, where an offset is a distance like the others. */
    private static long fitness(ParameterPoint row, Climate.TargetPoint target) {
        long[] outside = {row.temperature().distance(target.temperature()), row.humidity().distance(target.humidity()), row.continentalness().distance(target.continentalness()),
                row.erosion().distance(target.erosion()), row.depth().distance(target.depth()), row.weirdness().distance(target.weirdness()),
                new Climate.Parameter(row.offset(), row.offset()).distance(0)};
        long distance = 0;
        for (long axis : outside) distance += axis * axis;
        return distance;
    }
}
