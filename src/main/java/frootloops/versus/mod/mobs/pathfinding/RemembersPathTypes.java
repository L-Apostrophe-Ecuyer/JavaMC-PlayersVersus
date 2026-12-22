package frootloops.versus.mod.mobs.pathfinding;

import net.minecraft.world.level.pathfinder.PathType;

/** A search for a path that remembers what each block it asked about is to walk through ({@code PathfindingContextMixin}). */
public interface RemembersPathTypes {

    /** What {@code getPathTypeFromState} says about a block, asked once per block while the search lasts. */
    PathType playersVersus$pathType(int x, int y, int z);
}
