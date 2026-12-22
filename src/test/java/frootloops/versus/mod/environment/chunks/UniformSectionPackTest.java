package frootloops.versus.mod.environment.chunks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.management.ThreadMXBean;
import frootloops.versus.mod.environment.worldgen.TestGame;
import java.lang.management.ManagementFactory;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO.PackedData;
import net.minecraft.world.level.chunk.Strategy;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A chunk section of a single block is saved as that block, without going through its 4096 places. */
class UniformSectionPackTest {

    private static Strategy<BlockState> strategy;

    @BeforeAll
    static void bootstrap() {
        TestGame.start();
        strategy = Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY);
    }

    @Test
    void aSectionOfOneBlockIsSavedAsThatBlock() {
        PackedData<BlockState> packed = new PalettedContainer<>(Blocks.STONE.defaultBlockState(), strategy).pack(strategy);
        assertEquals(List.of(Blocks.STONE.defaultBlockState()), packed.paletteEntries());
        assertTrue(packed.storage().isEmpty());
        assertEquals(0, packed.bitsPerEntry());
    }

    @Test
    void itDoesNotUnpackItsPlaces() {
        PalettedContainer<BlockState> air = new PalettedContainer<>(Blocks.AIR.defaultBlockState(), strategy);
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        air.pack(strategy);
        long before = threads.getCurrentThreadAllocatedBytes();
        for (int i = 0; i < 100; i++) air.pack(strategy);
        long each = (threads.getCurrentThreadAllocatedBytes() - before) / 100;
        assertTrue(each < 4096, "saving a section of air allocates " + each + " bytes");
    }

    @Test
    void aSectionOfMoreBlocksKeepsThem() {
        PalettedContainer<BlockState> section = new PalettedContainer<>(Blocks.STONE.defaultBlockState(), strategy);
        section.set(3, 4, 5, Blocks.DIRT.defaultBlockState());
        PalettedContainer<BlockState> read = PalettedContainer.unpack(strategy, section.pack(strategy)).getOrThrow();
        assertEquals(Blocks.DIRT.defaultBlockState(), read.get(3, 4, 5));
        assertEquals(Blocks.STONE.defaultBlockState(), read.get(3, 5, 5));
        // Back to one block, with room for more: the ordinary way, down to the one block
        section.set(3, 4, 5, Blocks.STONE.defaultBlockState());
        PackedData<BlockState> packed = section.pack(strategy);
        assertEquals(List.of(Blocks.STONE.defaultBlockState()), packed.paletteEntries());
        assertTrue(packed.storage().isEmpty());
    }
}
