package frootloops.versus.mod.environment.worldgen.biome;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;

/**
 * A climate parameter list, searched a column at a time. In a column of a chunk only the depth changes, and a list's rows only
 * have a few spans of depth (the surface, the caves under it, the deep ones...), so the nearest row of each span is searched
 * once a column, and each height only picks among those few, where the game searches the whole list at every height.
 *
 * <p>The result is the game's own ({@link Climate.RTree#search}), ties too: the result before stays if nothing is nearer,
 * else the first of the nearest rows in the tree's order wins. Only the first lookup of a chunk can differ in a tie: the game
 * goes on there from whatever its thread looked up before, this always takes the first row.
 */
public final class ColumnBiomes<T> {

    /** The climate's axes but depth, in the order a row's distances are added up: an early one leaves out the most rows. */
    private static final int TEMPERATURE = 0, HUMIDITY = 1, CONTINENTALNESS = 2, EROSION = 3, WEIRDNESS = 4, AXES = 5;
    /** Per row and box of rows: the least and most of each axis (a parameter's end is outside it), then the offset's distance. */
    private static final int STRIDE = 2 * AXES + 1;
    /** Rows next to each other in the tree's order lie close together: so many share a box that can leave them all out. */
    private static final int BOX = 16;

    /** The rows of one span of depth, in the tree's order: which they are, their bounds and their boxes' bounds. */
    private record Span(Climate.Parameter depth, int[] rows, int[] bounds, int[] boxes) {
    }

    private final Span[] spans;
    private final Object[] values;
    /** Which span each row belongs to, and where in it. */
    private final int[] spanOf, placeIn;

    public ColumnBiomes(Climate.ParameterList<T> parameters) {
        List<Climate.RTree.Leaf<T>> rows = new ArrayList<>();
        addRows(parameters.index.root, rows);
        this.values = rows.stream().map(row -> row.value).toArray();
        this.spanOf = new int[rows.size()];
        this.placeIn = new int[rows.size()];
        Map<Climate.Parameter, List<Integer>> byDepth = new LinkedHashMap<>();
        for (int row = 0; row < rows.size(); row++) byDepth.computeIfAbsent(rows.get(row).parameterSpace[4], depth -> new ArrayList<>()).add(row);
        List<Span> spans = new ArrayList<>();
        byDepth.forEach((depth, members) -> spans.add(this.span(spans.size(), depth, members, rows)));
        this.spans = spans.toArray(Span[]::new);
    }

    private static <T> void addRows(Climate.RTree.Node<T> node, List<Climate.RTree.Leaf<T>> rows) {
        if (node instanceof Climate.RTree.Leaf<T> leaf) rows.add(leaf);
        else for (Climate.RTree.Node<T> child : ((Climate.RTree.SubTree<T>) node).children) addRows(child, rows);
    }

    private Span span(int index, Climate.Parameter depth, List<Integer> members, List<Climate.RTree.Leaf<T>> rows) {
        int[] ids = members.stream().mapToInt(Integer::intValue).toArray();
        int[] bounds = new int[ids.length * STRIDE], boxes = new int[(ids.length + BOX - 1) / BOX * STRIDE];
        for (int at = 0; at < boxes.length; at += STRIDE) {
            for (int axis = 0; axis < AXES; axis++) {
                boxes[at + 2 * axis] = Integer.MAX_VALUE;
                boxes[at + 2 * axis + 1] = Integer.MIN_VALUE;
            }
            boxes[at + 2 * AXES] = Integer.MAX_VALUE;
        }
        for (int place = 0; place < ids.length; place++) {
            this.spanOf[ids[place]] = index;
            this.placeIn[ids[place]] = place;
            Climate.Parameter[] row = rows.get(ids[place]).parameterSpace;
            Climate.Parameter[] axes = {row[0], row[1], row[2], row[3], row[5]};
            int at = place * STRIDE, box = place / BOX * STRIDE;
            for (int axis = 0; axis < AXES; axis++) {
                bounds[at + 2 * axis] = Math.toIntExact(axes[axis].min());
                bounds[at + 2 * axis + 1] = Math.toIntExact(axes[axis].max() - 1);
                boxes[box + 2 * axis] = Math.min(boxes[box + 2 * axis], bounds[at + 2 * axis]);
                boxes[box + 2 * axis + 1] = Math.max(boxes[box + 2 * axis + 1], bounds[at + 2 * axis + 1]);
            }
            bounds[at + 2 * AXES] = Math.toIntExact(row[6].distance(0));
            boxes[box + 2 * AXES] = Math.min(boxes[box + 2 * AXES], bounds[at + 2 * AXES]);
        }
        return new Span(depth, ids, bounds, boxes);
    }

    /** The distance of a row, or of the nearest a box's rows can be, without the depth; as soon as it is more than {@code most}, any such. */
    private static long distance(int[] bounds, int at, long[] climate, long most) {
        long distance = Mth.square((long) bounds[at + 2 * AXES]);
        for (int axis = 0; axis < AXES && distance <= most; axis++) {
            long value = climate[axis], outside = Math.max(Math.max(bounds[at + 2 * axis] - value, value - bounds[at + 2 * axis + 1]), 0);
            distance += outside * outside;
        }
        return distance;
    }

    /** Which row of the span is nearest without the depth, the first of them in a tie; {@code guess} (any of them) is tried first. */
    private static int nearest(Span span, long[] climate, int guess) {
        int nearest = guess;
        long least = distance(span.bounds, guess * STRIDE, climate, Long.MAX_VALUE);
        for (int box = 0; box * STRIDE < span.boxes.length; box++) {
            if (distance(span.boxes, box * STRIDE, climate, least) > least) continue;
            for (int place = box * BOX, end = Math.min(place + BOX, span.rows.length); place < end; place++) {
                long distance = distance(span.bounds, place * STRIDE, climate, least);
                if (distance < least || distance == least && place < nearest) {
                    least = distance;
                    nearest = place;
                }
            }
        }
        return nearest;
    }

    /** The values of a chunk's climate, given as the six noises over {@code volume}; {@code elsewhere} finds one at a climate the usual way. */
    public Chunk chunk(DensityVolume volume, DensityBuffer temperature, DensityBuffer humidity, DensityBuffer continentalness, DensityBuffer erosion,
                       DensityBuffer depth, DensityBuffer weirdness, Function<TargetPoint, T> elsewhere) {
        DensityBuffer[] climate = new DensityBuffer[AXES];
        climate[TEMPERATURE] = temperature;
        climate[HUMIDITY] = humidity;
        climate[CONTINENTALNESS] = continentalness;
        climate[EROSION] = erosion;
        climate[WEIRDNESS] = weirdness;
        return new Chunk(volume, climate, depth, elsewhere);
    }

    /** One chunk's lookups; for one thread. */
    public final class Chunk {

        private final DensityVolume volume;
        private final DensityBuffer[] climate;
        private final DensityBuffer depth;
        private final Function<TargetPoint, T> elsewhere;
        /** Per column, once it was looked at: its climate, and each span's nearest row and that row's distance without the depth. */
        private final long[][] climates;
        private final int[][] nearest;
        private final long[][] distances;
        /** Where the last column's nearest row was in each span: a good guess for the next one's. */
        private final int[] guesses = new int[ColumnBiomes.this.spans.length];
        private int last = -1;

        private Chunk(DensityVolume volume, DensityBuffer[] climate, DensityBuffer depth, Function<TargetPoint, T> elsewhere) {
            this.volume = volume;
            this.climate = climate;
            this.depth = depth;
            this.elsewhere = elsewhere;
            int columns = volume.sizeX() * volume.sizeZ();
            this.climates = new long[columns][];
            this.nearest = new int[columns][];
            this.distances = new long[columns][];
        }

        /** The value at a place in the volume. */
        public T at(int x, int y, int z) {
            int column = x + z * this.volume.sizeX(), index = this.volume.indexUnchecked(x, y, z);
            long[] climate = this.climates[column];
            if (climate == null) climate = this.search(column, index);
            else if (!this.sameClimate(climate, index)) return this.elsewhere(index);

            Span[] spans = ColumnBiomes.this.spans;
            int[] nearest = this.nearest[column];
            long[] distances = this.distances[column];
            long depth = Climate.quantizeCoord(this.depth.get(index)), least = Long.MAX_VALUE;
            int row = -1;
            for (int span = 0; span < spans.length; span++) {
                long distance = distances[span] + Mth.square(spans[span].depth.distance(depth));
                if (distance < least || distance == least && nearest[span] < row) {
                    least = distance;
                    row = nearest[span];
                }
            }
            if (row != this.last && this.last >= 0 && this.distanceOfLast(climate, depth, least) == least) row = this.last;
            this.last = row;
            return value(row);
        }

        private long[] search(int column, int index) {
            long[] climate = new long[AXES];
            for (int axis = 0; axis < AXES; axis++) climate[axis] = this.quantized(axis, index);
            Span[] spans = ColumnBiomes.this.spans;
            int[] nearest = new int[spans.length];
            long[] distances = new long[spans.length];
            for (int span = 0; span < spans.length; span++) {
                int place = this.guesses[span] = ColumnBiomes.nearest(spans[span], climate, this.guesses[span]);
                nearest[span] = spans[span].rows[place];
                distances[span] = distance(spans[span].bounds, place * STRIDE, climate, Long.MAX_VALUE);
            }
            this.nearest[column] = nearest;
            this.distances[column] = distances;
            return this.climates[column] = climate;
        }

        private long quantized(int axis, int index) {
            return Climate.quantizeCoord(this.climate[axis].get(index));
        }

        /** Whether the climate but for the depth is the column's: always, unless a data pack's changes with height. */
        private boolean sameClimate(long[] climate, int index) {
            for (int axis = 0; axis < AXES; axis++) if (climate[axis] != this.quantized(axis, index)) return false;
            return true;
        }

        private long distanceOfLast(long[] climate, long depth, long most) {
            Span span = ColumnBiomes.this.spans[ColumnBiomes.this.spanOf[this.last]];
            long fromDepth = Mth.square(span.depth.distance(depth));
            return fromDepth > most ? fromDepth : fromDepth + distance(span.bounds, ColumnBiomes.this.placeIn[this.last] * STRIDE, climate, most - fromDepth);
        }

        private T elsewhere(int index) {
            return this.elsewhere.apply(new TargetPoint(this.quantized(TEMPERATURE, index), this.quantized(HUMIDITY, index), this.quantized(CONTINENTALNESS, index),
                    this.quantized(EROSION, index), Climate.quantizeCoord(this.depth.get(index)), this.quantized(WEIRDNESS, index)));
        }

        @SuppressWarnings("unchecked")
        private T value(int row) {
            return (T) ColumnBiomes.this.values[row];
        }
    }
}
