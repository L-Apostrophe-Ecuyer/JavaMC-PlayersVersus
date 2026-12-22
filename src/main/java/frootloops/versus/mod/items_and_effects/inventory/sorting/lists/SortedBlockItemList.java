package frootloops.versus.mod.items_and_effects.inventory.sorting.lists;

import frootloops.versus.mod.items_and_effects.inventory.sorting.ItemSlot;
import frootloops.versus.mod.items_and_effects.inventory.sorting.ItemType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import frootloops.versus.mod.environment.blocks.BlockSounds;



public class SortedBlockItemList extends SortedItemList {

    protected final TagKey<Block> blockTagKey;
    protected final ResourceKey<BlockSoundSet> blockSoundGroup;
    protected final Map<Item, Integer> blockIndexMap;

    private final float minHardness, maxHardness;

    public SortedBlockItemList(TagKey<Block> blockTagKey) {
        this(blockTagKey, null, null, -1.0f, 128.0f, ItemType.BLOCK_FULL);
    }

    public SortedBlockItemList(Map<Item, Integer> blockIndexMap, ItemType type) {
        this(null, null, blockIndexMap, -1.0f, 128.0f, type);
    }

    public SortedBlockItemList(Map<Item, Integer> blockIndexMap) {
        this(null, null, blockIndexMap, -1.0f, 128.0f, ItemType.BLOCK_FULL);
    }

    public SortedBlockItemList(TagKey<Block> blockTagKey, Map<Item, Integer> blockIndexMap) {
        this(blockTagKey, null, blockIndexMap, -1.0f, 128.0f, ItemType.BLOCK_FULL);
    }

    public SortedBlockItemList(TagKey<Block> blockTagKey, ResourceKey<BlockSoundSet> blockSoundGroup, Map<Item, Integer> blockIndexMap) {
        this(blockTagKey, blockSoundGroup, blockIndexMap, -1.0f, 128.0f, ItemType.BLOCK_FULL);
    }

    public SortedBlockItemList(ResourceKey<BlockSoundSet> blockSoundGroup, Map<Item, Integer> blockIndexMap) {
        this(null, blockSoundGroup, blockIndexMap, -1.0f, 128.0f, ItemType.BLOCK_FULL);
    }

    public SortedBlockItemList(TagKey<Block> blockTagKey, float minHardness, float maxHardness) {
        this(blockTagKey, null, null, minHardness, maxHardness, ItemType.BLOCK_FULL);
    }

    public SortedBlockItemList(TagKey<Block> blockTagKey, ResourceKey<BlockSoundSet> blockSoundGroup, Map<Item, Integer> blockIndexMap, float minHardness, float maxHardness, ItemType type) {
        this.blockTagKey = blockTagKey;
        this.blockSoundGroup = blockSoundGroup;
        this.blockIndexMap = blockIndexMap;
        this.minHardness = minHardness;
        this.maxHardness = maxHardness;
        this.itemType = type;
    }

    @Override
    public int trySortedInsert(ItemSlot newSlot) {
        // First try, if the item is ranked in the map:
        int indexInMap = this.blockIndexMap != null ? this.blockIndexMap.getOrDefault(newSlot.stack().getItem(), -1) : -1;
        if(indexInMap != -1) return this.insertRanked(newSlot, indexInMap);

        // Second try, if block and matches the required BlockTag or BlockSound
        if(!(newSlot.stack().getItem() instanceof BlockItem blockItem)) return -1;
        Block block = blockItem.getBlock();

        // Check if block meets hardness requirements, and is valid for this group:
        if(block.defaultDestroyTime() < minHardness || block.defaultDestroyTime() > maxHardness) return -1;
        if(!this.belongs(block)) return -1;

        // Special case: Gravel is both pickaxe mineable and shovel mineable. Privilege should go to shovels:
        if(block == Blocks.GRAVEL && this.size() == 0 && this.blockTagKey == BlockTags.MINEABLE_WITH_PICKAXE) return -1;

        // Insert after the ranked blocks, before any that doesn't belong:
        int indexMapEnd = 0;
        for(int i = 0; i < this.size(); i++) {
            // Increment indexMapEnd if the other block is in the map:
            if(this.rankOf(slots.get(i)) != Integer.MAX_VALUE) {
                indexMapEnd = i;
                continue;
            }
            // If the item currently in the list somehow isn't in the block tag, then insert before:
            if(!(slots.get(i).stack().getItem() instanceof BlockItem otherBlockItem && this.belongs(otherBlockItem.getBlock()))) {
                this.addBetween(newSlot, indexMapEnd, i);
                return i;
            }
        }
        return this.addBetween(newSlot, indexMapEnd, this.size());
    }

    /** A ranked block goes before the first block ranked no better. */
    private int insertRanked(ItemSlot newSlot, int indexInMap) {
        for(int i = 0; i < this.size(); i++) {
            // If the item currently in the list isn't ranked as well in the map, then insert before:
            if(indexInMap <= this.rankOf(slots.get(i))) {
                slots.add(i, newSlot);
                return i;
            }
        }
        slots.add(newSlot);
        return this.size() - 1;
    }

    private int rankOf(ItemSlot slot) {
        return this.blockIndexMap == null ? Integer.MAX_VALUE : this.blockIndexMap.getOrDefault(slot.stack().getItem(), Integer.MAX_VALUE);
    }

    /** In this list's block tag or sound group. */
    private boolean belongs(Block block) {
        return (this.blockTagKey != null && block.defaultBlockState().is(this.blockTagKey)) || (this.blockSoundGroup != null && BlockSounds.is(block.defaultBlockState(), this.blockSoundGroup));
    }

    @Override
    public List<ItemSlot> take(int count) {
        if(this.size() == 0 || count == 0) return new ArrayList<>();
        if(count == this.size()) return this.takeAll();

        List<ItemSlot> slotsToReturn = new ArrayList<>();
        for(int i = 0; i < this.size(); i++) {
            if(slots.get(i).stack().is(Items.GRAVEL)) {
                slotsToReturn.add(this.slots.remove(i));
                count--;
                if(count == 0) return slotsToReturn;
            }
        }
        slotsToReturn.addAll(this.takeLast(count));
        return slotsToReturn;
    }
}
