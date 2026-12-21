package frootloops.versus.gametest;

import frootloops.versus.mod.environment.CustomBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

import java.util.List;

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

    /**
     * The swamp (vanilla's, changed in every world type) grows its marsh before anything else, and floats its clumps of
     * waterlogged leaves after its trees (placed by their noise: BiomeDataTest), with the marsh's clearings after them.
     */
    @GameTest
    public void theSwampFloatsWaterloggedLeavesAfterItsTrees(GameTestHelper helper) {
        List<String> plants = biome(helper, Biomes.SWAMP).getGenerationSettings().features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal())
                .stream().map(feature -> feature.unwrapKey().orElseThrow().identifier().toString()).toList();
        helper.assertValueEqual(plants.getFirst(), "players-versus:marsh", "the swamp's first plant step");
        helper.assertTrue(plants.indexOf("players-versus:waterlogged_leaves") > plants.indexOf("players-versus:trees_swamp")
                && plants.indexOf("players-versus:trees_swamp") >= 0, "the swamp's leaves should come after its trees: " + plants);
        helper.assertTrue(plants.indexOf("players-versus:marsh_tall_grass") > plants.indexOf("players-versus:waterlogged_leaves"),
                "the marsh's clearings should come after the leaves: " + plants);
        helper.succeed();
    }

    /** The mangrove swamp's foliage is a clear green (green leads red by 50) in place of vanilla's yellow-brown #8db127. */
    @GameTest
    public void theMangroveSwampsFoliageIsAClearGreen(GameTestHelper helper) {
        int rgb = biome(helper, Biomes.MANGROVE_SWAMP).getSpecialEffects().foliageColorOverride().orElseThrow();
        helper.assertTrue((rgb & 0xFFFFFF) != 0x8db127, "the mangrove swamp's foliage is vanilla's");
        helper.assertTrue((rgb >> 8 & 255) - (rgb >> 16 & 255) >= 50, Integer.toHexString(rgb) + " isn't a clear green: green must lead red by 50");
        helper.succeed();
    }

    private static Biome biome(GameTestHelper helper, net.minecraft.resources.ResourceKey<Biome> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(key);
    }
}
