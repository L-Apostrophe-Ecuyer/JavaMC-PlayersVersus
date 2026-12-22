package frootloops.versus.mixin.mobs.pathfinding;

import frootloops.versus.mod.mobs.pathfinding.RemembersPathTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * A search for a path remembers what each block is to walk through. It asks for the 27 blocks around every node, so for most
 * blocks many times over, and although the game keeps the answers per level, Fabric's hook for blocks with their own path type
 * reads the block again each time: an eighth of a busy server's tick.
 */
@Mixin(PathfindingContext.class)
public abstract class PathfindingContextMixin implements RemembersPathTypes {

    /** Lookups before it starts to remember: a mob that only asks about one place (up to 28 blocks) has nothing to gain. */
    @Unique
    private static final int FIRST_LOOKUPS = 64;
    /** One place kept for each block of 16 x 8 x 16, so blocks near each other never take each other's. */
    @Unique
    private static final int PLACES = 16 * 8 * 16;

    @Unique
    private int playersVersus$lookups;
    @Unique
    private long[] playersVersus$positions;
    @Unique
    private PathType[] playersVersus$types;

    @Shadow
    public abstract PathType getPathTypeFromState(int x, int y, int z);

    @Override
    public PathType playersVersus$pathType(int x, int y, int z) {
        PathType[] types = this.playersVersus$types;
        if (types == null) {
            if (++this.playersVersus$lookups <= FIRST_LOOKUPS) return this.getPathTypeFromState(x, y, z);
            this.playersVersus$types = types = new PathType[PLACES];
            this.playersVersus$positions = new long[PLACES];
        }
        long position = BlockPos.asLong(x, y, z);
        int place = x & 15 | (z & 15) << 4 | (y & 7) << 8;
        PathType type = types[place];
        if (type != null && this.playersVersus$positions[place] == position) return type;
        type = this.getPathTypeFromState(x, y, z);
        types[place] = type;
        this.playersVersus$positions[place] = position;
        return type;
    }
}
