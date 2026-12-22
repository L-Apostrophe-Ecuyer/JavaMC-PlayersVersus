package frootloops.versus.mod.environment.worldgen.density;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.ScopedDensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.generator.ConstantFunction;

/**
 * A {@code range_choice} whose input only depends on y: each branch is sampled over the heights that choose it, where the
 * game's own samples both over the whole volume (a chunk's full height, for a river's few layers). The values are the same to
 * the last bit: a branch's heights start with whole {@link #CELLS}, as {@code interpolated} adds its way up a cell, and
 * everything else gives a block the same value in any volume.
 *
 * @param input the function of y the choice is made by
 */
public record HeightChoiceSampler(DensitySampler input, float minInclusive, float maxExclusive, DensitySampler whenInRange,
                                  DensitySampler whenOutOfRange) implements DensitySampler {

    /** A multiple of the height of every cell noise settings can have (4, 8, 12 or 16 blocks). */
    private static final int CELLS = 48;

    private DensitySampler chosen(float input) {
        return input >= this.minInclusive && input < this.maxExclusive ? this.whenInRange : this.whenOutOfRange;
    }

    @Override
    public float sampleValue(SamplerContext context, int x, int y, int z) {
        return this.chosen(this.input.sampleValue(context, x, y, z)).sampleValue(context, x, y, z);
    }

    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer output, DensityVolume volume) {
        DensitySampler[] chosen = new DensitySampler[volume.sizeY()];
        DensityVolume column = part(volume, 1, 0, volume.sizeY(), 1);
        try (ScopedDensityBuffer inputs = context.acquireBuffer(column)) {
            this.input.sampleVolume(context, inputs, column);
            for (int y = 0; y < chosen.length; y++) chosen[y] = this.chosen(inputs.get(y));
        }
        sampleWhereChosen(this.whenInRange, chosen, context, output, volume);
        if (this.whenOutOfRange != this.whenInRange) sampleWhereChosen(this.whenOutOfRange, chosen, context, output, volume);
    }

    private static void sampleWhereChosen(DensitySampler branch, DensitySampler[] chosen, SamplerContext context, DensityBuffer output, DensityVolume volume) {
        int first = 0, end = chosen.length;
        while (first < end && chosen[first] != branch) first++;
        while (first < end && chosen[end - 1] != branch) end--;
        if (first == end) return;
        if (branch instanceof ConstantFunction.Sampler(float value)) {
            for (int from = first, to; from < end; from = next(branch, chosen, to, end)) {
                to = runEnd(branch, chosen, from, end);
                for (int start = 0; start < output.size(); start += chosen.length) output.setRange(start + from, to - from, value);
            }
            return;
        }
        while (first > 0 && Math.floorMod(volume.blockY(first), CELLS) != 0) first--;
        if (first == 0 && runEnd(branch, chosen, 0, end) == chosen.length) {
            branch.sampleVolume(context, output, volume);
            return;
        }
        DensityVolume part = part(volume, volume.sizeX(), first, end - first, volume.sizeZ());
        try (ScopedDensityBuffer values = context.acquireBuffer(part)) {
            branch.sampleVolume(context, values, part);
            for (int from = next(branch, chosen, first, end), to; from < end; from = next(branch, chosen, to, end)) {
                to = runEnd(branch, chosen, from, end);
                for (int start = 0, partStart = 0; start < output.size(); start += chosen.length, partStart += part.sizeY()) {
                    output.copyFrom(values, partStart + from - first, start + from, to - from);
                }
            }
        }
    }

    /** The first level from {@code from} on that chooses the branch; {@code end} if there is none. */
    private static int next(DensitySampler branch, DensitySampler[] chosen, int from, int end) {
        while (from < end && chosen[from] != branch) from++;
        return from;
    }

    /** The end of the levels from {@code from} on that all choose the branch. */
    private static int runEnd(DensitySampler branch, DensitySampler[] chosen, int from, int end) {
        while (from < end && chosen[from] == branch) from++;
        return from;
    }

    private static DensityVolume part(DensityVolume volume, int sizeX, int firstY, int sizeY, int sizeZ) {
        return new DensityVolume(sizeX, sizeY, sizeZ, volume.minBlockX(), volume.blockY(firstY), volume.minBlockZ(),
                volume.stepBlockX(), volume.stepBlockY(), volume.stepBlockZ());
    }
}
