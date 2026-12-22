package frootloops.versus.mixin.mobs.pathfinding;

import frootloops.versus.mod.mobs.pathfinding.RemembersPathTypes;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Where the game looks up what blocks are to walk through, with the search's memory ({@link RemembersPathTypes}). Redirects, as
 * these run hundreds of thousands of times a second and wrapping them would make an object each time; not required, so that
 * another mod's faster pathfinding can take their place.
 */
@Mixin(WalkNodeEvaluator.class)
public abstract class WalkNodeEvaluatorMixin {

    @Unique
    private static final PathType[] playersVersus$TYPES = PathType.values();

    @Redirect(method = {"checkNeighbourBlocks", "getPathTypeStatic(Lnet/minecraft/world/level/pathfinder/PathfindingContext;Lnet/minecraft/core/BlockPos$MutableBlockPos;)Lnet/minecraft/world/level/pathfinder/PathType;"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/pathfinder/PathfindingContext;getPathTypeFromState(III)Lnet/minecraft/world/level/pathfinder/PathType;"), require = 0)
    private static PathType playersVersus$remember(PathfindingContext search, int x, int y, int z) {
        return ((RemembersPathTypes) search).playersVersus$pathType(x, y, z);
    }

    /** The types a block's is looked for among: one list, not a new copy for each block. */
    @Redirect(method = "getPathTypeFromState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/pathfinder/PathType;values()[Lnet/minecraft/world/level/pathfinder/PathType;"), require = 0)
    private static PathType[] playersVersus$sameTypes() {
        return playersVersus$TYPES;
    }
}
