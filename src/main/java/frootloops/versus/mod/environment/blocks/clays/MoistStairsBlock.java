package frootloops.versus.mod.environment.blocks.clays;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

public class MoistStairsBlock extends StairBlock implements MoistureConvertableBlock {

    private final Versions versions;

    public MoistStairsBlock(Properties settings, BlockState state, Block dryVersion) {
        this(settings, state, dryVersion, dryVersion);
    }

    public MoistStairsBlock(Properties settings, BlockState state, Block dryVersion, Block cookedVersion) {
        super(state, settings.randomTicks());
        this.versions = new Versions(dryVersion, cookedVersion);
    }

    @Override
    public Versions versions() {
        return this.versions;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        MoistureConvertableBlock.scheduledTick(state, world, pos, this.versions);
    }

    @Override
    public void fallOn(Level world, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        MoistureConvertableBlock.onLandedUpon(world, state, pos, entity, fallDistance, this.versions.dry);
        super.fallOn(world, state, pos, entity, fallDistance * 0.5F);
    }
}
