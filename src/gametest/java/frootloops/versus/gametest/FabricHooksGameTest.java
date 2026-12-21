package frootloops.versus.gametest;

import frootloops.versus.mod.environment.CustomBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/**
 * Behaviour that moved from the mod's mixins to Fabric API's events and registries, pinned as it was before the move:
 * each test was written against the mixin and passes the same against the event.
 */
public class FabricHooksGameTest {

    @GameTest
    public void mobsKeepOffTheModsMud(GameTestHelper helper) {
        // A floor of stone with a mud block in it; a zombie beside it
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos mud = new BlockPos(2, 0, 2), beside = new BlockPos(1, 1, 2), onMud = mud.above(), away = new BlockPos(0, 1, 0);
        helper.setBlock(mud, CustomBlocks.GRAY_MUD);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, away);
        // The mud's own place, the place on top of it, the place beside it, and one well away
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(mud)), PathType.DAMAGING, "the mud's own path type");
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(onMud)), PathType.DAMAGING, "the path type on the mud");
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(beside)), PathType.DAMAGING_IN_NEIGHBOR, "the path type beside the mud");
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(away)), PathType.WALKABLE, "the path type away from it");
        helper.succeed();
    }
}
