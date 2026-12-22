package frootloops.versus.gametest;

import frootloops.versus.mod.environment.CustomBlocks;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** A mob looking for a path asks what each block is to walk through many times over; the level is only asked once. */
public class PathfindingGameTest {

    /** Not a field: this class can be loaded before the mod has made its blocks. */
    private static List<Block> blocks() {
        return List.of(Blocks.STONE, Blocks.WATER, Blocks.OAK_FENCE, Blocks.CACTUS, Blocks.MAGMA_BLOCK, Blocks.OAK_LEAVES, CustomBlocks.BROWN_MUD);
    }

    @GameTest
    public void aSearchAsksTheLevelForABlockOnce(GameTestHelper helper) {
        for (int i = 0; i < 60; i++) helper.setBlock(new BlockPos(i * 5 % 8, 1 + i % 5, i * 3 % 8), blocks().get(i % blocks().size()));
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 6, 1));
        BlockPos from = helper.absolutePos(new BlockPos(0, 1, 0));
        AtomicInteger asked = new AtomicInteger();
        CollisionGetter counted = (CollisionGetter) Proxy.newProxyInstance(CollisionGetter.class.getClassLoader(), new Class<?>[] {CollisionGetter.class}, (proxy, method, args) -> {
            if (method.getName().equals("getBlockState")) asked.incrementAndGet();
            try {
                return method.invoke(helper.getLevel(), args);
            } catch (InvocationTargetException thrown) {
                throw thrown.getCause();
            }
        });
        PathfindingContext search = new PathfindingContext(counted, mob);
        int places = 0;
        for (int round = 0; round < 6; round++) {
            for (BlockPos at : BlockPos.betweenClosed(from, from.offset(7, 5, 7))) {
                // A search of its own has nothing to remember
                PathType expected = WalkNodeEvaluator.getPathTypeStatic(new PathfindingContext(helper.getLevel(), mob), at.mutable());
                PathType type = WalkNodeEvaluator.getPathTypeStatic(search, at.mutable());
                helper.assertTrue(type == expected, at + " is " + type + ", not " + expected);
                places++;
            }
        }
        // Each block of the box and of the ring around it, and the few before the search starts to remember
        int blocks = 10 * 8 * 10;
        helper.assertTrue(asked.get() < 2 * blocks, places + " places looked at asked the level for its " + blocks + " blocks " + asked.get() + " times");
        helper.succeed();
    }

    /** Blocks change between searches, and what a new one sees changes with them. */
    @GameTest
    public void aNewSearchSeesWhatChanged(GameTestHelper helper) {
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
        BlockPos at = helper.absolutePos(new BlockPos(3, 2, 3));
        for (Block block : blocks()) {
            helper.setBlock(new BlockPos(3, 2, 3), Blocks.AIR);
            PathType open = ask(helper, mob, at);
            helper.setBlock(new BlockPos(3, 2, 3), block);
            PathType type = ask(helper, mob, at);
            helper.assertTrue(type != open, block + " is still " + type);
        }
        helper.succeed();
    }

    private static PathType ask(GameTestHelper helper, Mob mob, BlockPos at) {
        PathfindingContext search = new PathfindingContext(helper.getLevel(), mob);
        PathType type = null;
        for (int i = 0; i < 200; i++) type = WalkNodeEvaluator.getPathTypeStatic(search, at.mutable());
        return type;
    }
}
