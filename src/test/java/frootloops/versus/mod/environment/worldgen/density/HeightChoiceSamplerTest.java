package frootloops.versus.mod.environment.worldgen.density;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.MapCodec;
import frootloops.versus.mod.environment.worldgen.WorldgenTestData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.Interval;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.TilingMode;
import net.minecraft.world.level.levelgen.densityfunction.generator.GradientFunction;
import org.junit.jupiter.api.Test;

/** A choice between two functions by height samples each only at its heights, and gives what the game's own choice gives. */
class HeightChoiceSamplerTest {

    private static final RandomState STATE = WorldgenTestData.randomState(8675309L);
    private static final DensityFunction Y = WorldgenTestData.density("minecraft:y");
    private static final DensityFunction NOISE = WorldgenTestData.density("players-versus:overworld/caves/entrances");
    private static final DensityFunction OTHER = WorldgenTestData.density("minecraft:overworld/base_3d_noise");
    /** Blocks, cells, a column of cells, and a box that starts and ends inside cells. */
    private static final List<DensityVolume> VOLUMES = List.of(new DensityVolume(16, 400, 16, 1600, -64, -320), new DensityVolume(5, 51, 5, 1600, -64, -320, 4, 8, 4),
            new DensityVolume(1, 51, 1, 1600, -64, -320, 4, 8, 4), new DensityVolume(7, 83, 3, 1603, -29, -317));

    @Test
    void aBranchIsOnlySampledAtItsHeights() {
        Recorded inside = new Recorded(), outside = new Recorded();
        this.sample(DensityFunctions.rangeChoice(Y, 70, 90, inside, outside), new DensityVolume(16, 400, 16, 0, -64, 0));
        assertEquals(1, inside.volumes.size());
        DensityVolume volume = inside.volumes.getFirst();
        // From the start of the cells it begins in
        assertEquals(48, volume.minBlockY());
        assertEquals(89, volume.maxBlockY());
        assertEquals(1, outside.volumes.size());
    }

    @Test
    void aBranchThatIsNeverChosenIsNotSampled() {
        Recorded inside = new Recorded(), outside = new Recorded();
        this.sample(DensityFunctions.rangeChoice(Y, 70, 90, inside, outside), new DensityVolume(16, 40, 16, 0, -64, 0));
        assertTrue(inside.volumes.isEmpty());
        assertEquals(List.of(new DensityVolume(16, 40, 16, 0, -64, 0)), outside.volumes);
    }

    @Test
    void itGivesWhatTheGamesOwnChoiceGives() {
        // The same heights by a function that isn't of y alone, so the game's own choice samples it
        DensityFunction alsoOfX = Y.add(new GradientFunction(Direction.Axis.X, TilingMode.CLAMP_TO_EDGE, 0, 1, 0, 0));
        for (int cell : new int[]{4, 8, 12, 16}) {
            DensityFunction inside = DensityFunctions.interpolated(NOISE, 4, cell), outside = OTHER;
            for (float[] heights : new float[][]{{-60, 51}, {77, 81}, {-1000, 30.5F}, {33, 1000}, {500, 600}, {-1000, 1000}}) {
                for (DensityVolume volume : VOLUMES) {
                    String at = "cells of " + cell + ", heights " + heights[0] + " to " + heights[1] + ", " + volume;
                    assertSame(this.sample(DensityFunctions.rangeChoice(alsoOfX, heights[0], heights[1], inside, outside), volume),
                            this.sample(DensityFunctions.rangeChoice(Y, heights[0], heights[1], inside, outside), volume), at);
                    assertSame(this.sample(DensityFunctions.rangeChoice(alsoOfX, heights[0], heights[1], DensityFunctions.constant(3), inside), volume),
                            this.sample(DensityFunctions.rangeChoice(Y, heights[0], heights[1], DensityFunctions.constant(3), inside), volume), at);
                }
            }
        }
    }

    private static void assertSame(DensityBuffer expected, DensityBuffer actual, String at) {
        for (int index = 0; index < expected.size(); index++) {
            assertEquals(Float.floatToRawIntBits(expected.get(index)), Float.floatToRawIntBits(actual.get(index)), at + ", index " + index);
        }
    }

    private DensityBuffer sample(DensityFunction function, DensityVolume volume) {
        DensityBuffer values = DensityBuffer.createUnpooled(volume.size());
        STATE.samplersWithContext(SamplerContext.builder().enableCaches().build()).get(function).sampleVolume(values, volume);
        return values;
    }

    /** A function of every axis that notes the volumes it is sampled over. */
    private static final class Recorded implements DensityFunction, DensitySampler {
        final List<DensityVolume> volumes = new ArrayList<>();

        @Override
        public DensitySampler compileSampler(CompileContext context) {
            return this;
        }

        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
            this.volumes.add(volume);
            output.fill(0);
        }

        @Override
        public float sampleValue(SamplerContext context, int x, int y, int z) {
            return 0;
        }

        @Override
        public DensityFunction rewriteChildren(DfRewriteRule rule) {
            return this;
        }

        @Override
        public Interval range() {
            return Interval.of(0, 1);
        }

        @Override
        public int domainAxes() {
            return ALL_AXES;
        }

        @Override
        public MapCodec<? extends DensityFunction> codec() {
            throw new UnsupportedOperationException();
        }
    }
}
