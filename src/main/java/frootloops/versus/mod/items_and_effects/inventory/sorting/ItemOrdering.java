package frootloops.versus.mod.items_and_effects.inventory.sorting;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Map;

/**
 * Which of two stacks to sort first.
 */
public final class ItemOrdering {

    private ItemOrdering() {
    }


    public static boolean shouldGoBefore(ItemSlot slot, ItemSlot slotToCompareTo) {
        return shouldGoBefore(slot, slotToCompareTo, false, false, false);
    }

    public static boolean shouldGoBefore(ItemSlot slot, ItemSlot slotToCompareTo, boolean skipNonTools) {
        return shouldGoBefore(slot, slotToCompareTo, skipNonTools, skipNonTools, false);
    }

    public static boolean shouldGoBefore(ItemSlot slot, ItemSlot slotToCompareTo, boolean skipNonTools, boolean skipBlocks, boolean compareNames) {
        if(slotToCompareTo == null) return true;
        if(slot == null) return false;
        // Trash goes after any other type:
        if(slot.itemType() != slotToCompareTo.itemType() && (slot.itemType() == ItemType.TRASH || slotToCompareTo.itemType() == ItemType.TRASH)) return slotToCompareTo.itemType() == ItemType.TRASH;
        if(ItemStack.isSameItemSameComponents(slot.stack(), slotToCompareTo.stack())) return slot.stack().getCount() > slotToCompareTo.stack().getCount();
        if(skipNonTools && slot.isToolOrWeapon() != slotToCompareTo.isToolOrWeapon()) return slot.isToolOrWeapon();
        int itemComparaison = compareItemType(slot.itemType(), slotToCompareTo.itemType());
        if(skipBlocks && slot.isBlock() && slotToCompareTo.isBlock()) itemComparaison = 0;
        if(itemComparaison != 0) return itemComparaison < 0;

        // Everything below is for stacks having the same type:
        if(slot.stack().getRarity().ordinal() > slotToCompareTo.stack().getRarity().ordinal()) return true;

        // Armor and weapon comparaison:
        if(slot.isToolOrWeapon()) return getToolPreferenceValue(slot.stack()) > getToolPreferenceValue(slotToCompareTo.stack());
        if(slot.isArmor()) {
            EquipmentSlot equipmentSlot = getPreferredEquipmentSlotOf(slot.itemType());
            return getArmorPreferenceValue(slot.stack(), equipmentSlot) > getArmorPreferenceValue(slotToCompareTo.stack(), equipmentSlot);
        }
        if(skipNonTools) return false;
        if(slot.isFood()) return isBetterFood(slot, slotToCompareTo);
        if(slot.itemType() == ItemType.POTIONS) return isBetterPotion(slot.stack(), slotToCompareTo.stack());
        if(slot.isBlock() && slot.stack().getItem() instanceof BlockItem blockItem && slotToCompareTo.stack().getItem() instanceof BlockItem otherBlockItem) {
            return !skipBlocks && blockGoesBefore(slot, slotToCompareTo, blockItem, otherBlockItem);
        }

        if(isFavouredClutchItem(slot)) return true;

        if(!compareNames) return false;
        return slot.toString().compareTo(slotToCompareTo.toString()) < 1;
    }

    /** Ender pearls, wind charges and water buckets go before other clutch items. */
    private static boolean isFavouredClutchItem(ItemSlot slot) {
        return slot.itemType() == ItemType.CLUTCH_TOOL && (slot.stack().is(Items.ENDER_PEARL) || slot.stack().is(Items.WIND_CHARGE) || slot.stack().is(Items.WATER_BUCKET));
    }

    /** Shiny food first, food that leaves something behind last, then the most filling, then the biggest stack. */
    private static boolean isBetterFood(ItemSlot slot, ItemSlot slotToCompareTo) {
        if(slot.stack().hasFoil() && !slotToCompareTo.stack().hasFoil()) return true;
        if(slot.stack().has(DataComponents.USE_REMAINDER)  && !slotToCompareTo.stack().has(DataComponents.USE_REMAINDER) ) return false;

        FoodProperties food = slot.stack().getComponents().getOrDefault(DataComponents.FOOD, null);
        FoodProperties otherFood = slotToCompareTo.stack().getComponents().getOrDefault(DataComponents.FOOD, null);
        boolean isNewerFoodBetter = (food.nutrition() + 3F * food.saturation()) >= (otherFood.nutrition() + 3F * otherFood.saturation());
        if(isNewerFoodBetter) return true;
        return food.saturation() == otherFood.saturation() && food.nutrition() == otherFood.nutrition() && slot.stack().getCount() > slotToCompareTo.stack().getCount();
    }

    /** Stackable potions first, then drinkable ones, then potions with effects, by colour. */
    private static boolean isBetterPotion(ItemStack stack, ItemStack other) {
        if(stack.getMaxStackSize() > other.getMaxStackSize()) return true;
        if(stack.is(Items.POTION) && !other.is(Items.POTION)) return true;

        PotionContents potion = stack.getComponents().getOrDefault(DataComponents.POTION_CONTENTS, null);
        if(potion == null || !potion.hasEffects()) return false;
        PotionContents otherPotion = other.getComponents().getOrDefault(DataComponents.POTION_CONTENTS, null);
        if(otherPotion == null || !otherPotion.hasEffects()) return true;
        return (potion.getColor() <= otherPotion.getColor());
    }

    /** How pickaxe blocks rank among themselves, before their colour. */
    private static final List<Map<Item, Integer>> PICKAXE_BLOCK_RANKINGS = List.of(ItemSortingMaps.ITEMS_HOE_NETHER_BLOCKS, ItemSortingMaps.ITEMS_PICKAXE_CORAL,
            ItemSortingMaps.ITEMS_PICKAXE_PALE_STONES, ItemSortingMaps.ITEMS_PICKAXE_WARM_BLOCKS, ItemSortingMaps.ITEMS_PICKAXE_TERRACOTTA_BLOCKS);

    /** Hard wooden blocks first (by name), then stone-like blocks (by their rankings, then colour), then the rest by colour. */
    private static boolean blockGoesBefore(ItemSlot slot, ItemSlot slotToCompareTo, BlockItem blockItem, BlockItem otherBlockItem) {
        BlockState block = blockItem.getBlock().defaultBlockState(), other = otherBlockItem.getBlock().defaultBlockState();
        if(block.is(BlockTags.MINEABLE_WITH_AXE) && blockItem.getBlock().defaultDestroyTime() >= 1.0f) {
            if(other.is(BlockTags.MINEABLE_WITH_AXE) && otherBlockItem.getBlock().defaultDestroyTime() >= 1.0f) return slot.toString().compareTo(slotToCompareTo.toString()) < 1;
            return true;
        }
        if(other.is(BlockTags.MINEABLE_WITH_AXE)) return false;
        if(block.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            if(!other.is(BlockTags.MINEABLE_WITH_PICKAXE)) return true;
            for(Map<Item, Integer> ranking : PICKAXE_BLOCK_RANKINGS) if(ranking.getOrDefault(blockItem, Integer.MAX_VALUE) < ranking.getOrDefault(otherBlockItem, Integer.MAX_VALUE)) return true;
            return block.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col < other.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
        }
        if(other.is(BlockTags.MINEABLE_WITH_PICKAXE)) return false;
        return block.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col < other.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
    }

    /**
     * Compares two items' types.
     * @return -1 if stack's type is placed lower (better), 0 if the same, 1 if higher (should go further down)
     */
    public static int compareItemType(ItemType one, ItemType two) {
        return one.compareTo(two);
    }

    public static EquipmentSlot getPreferredEquipmentSlotOf(ItemType type) {
        return switch (type) {
            case SHIELD, TOTEMS -> EquipmentSlot.OFFHAND;
            case CHESTPLATE -> EquipmentSlot.CHEST;
            case LEGGINGS -> EquipmentSlot.LEGS;
            case BOOTS -> EquipmentSlot.FEET;
            case HELMET -> EquipmentSlot.HEAD;
            default -> EquipmentSlot.MAINHAND;
        };
    }

    private static double getArmorPreferenceValue(ItemStack stack, EquipmentSlot slot) {
        double attributeValue = ItemClassifier.attributeTotal(stack, slot);
        double durabilityPoints = (double)(stack.getMaxDamage() * 2 - stack.getDamageValue())/64.0;
        return attributeValue + durabilityPoints;
    }

    private static double getToolPreferenceValue(ItemStack stack) {
        double attributeValue = ItemClassifier.attributeTotal(stack, EquipmentSlot.MAINHAND);
        double durabilityPoints = (double)(stack.getMaxDamage() * 2 - stack.getDamageValue())/32.0;
        return attributeValue + durabilityPoints;
    }
}
