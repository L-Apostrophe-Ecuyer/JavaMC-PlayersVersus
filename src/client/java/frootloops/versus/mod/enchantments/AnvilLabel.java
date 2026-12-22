package frootloops.versus.mod.enchantments;

import net.minecraft.network.chat.Component;
import net.minecraft.util.CommonColors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** The label the anvil shows over its result: what it costs, or why it gives nothing. */
public record AnvilLabel(int color, Component text) {

    private static final Component MSG_ERROR_CONFLICTING_ENCHANTMENTS = Component.translatable("container.repair.conflicting_enchants");
    private static final Component MSG_ERROR_INCOMPATIBLE_ITEMS = Component.translatable("container.repair.items_are_incompatible");
    private static final Component MSG_ERROR_INCOMPATIBLE_BOOK = Component.translatable("container.repair.book_invalid_for_item");
    private static final Component MSG_ADD_BOOK_TO_COMBINE = Component.translatable("container.repair.book_combine_message");
    private static final String TEXT_LVL_COST = "container.repair.book_cost";
    private static final String TEXT_LVL_REQUIRED = "container.repair.cost";

    /** The label for these slots and this cost, or null for vanilla's. */
    public static @Nullable AnvilLabel of(ItemStack tool, ItemStack second, ItemStack result, int cost) {
        boolean isFirstSlotBook = tool.is(Items.ENCHANTED_BOOK);
        if(tool.isEmpty() || (!isFirstSlotBook && second.isEmpty() && result.isEmpty())) return null;

        boolean isSecondSlotBook = second.is(Items.ENCHANTED_BOOK);
        boolean hasResult = !result.isEmpty();
        boolean isError = !tool.isEmpty() && !second.isEmpty() && !hasResult && cost == 0;

        if(isError) return error(tool, second, isFirstSlotBook, isSecondSlotBook);
        else if(hasResult) {
            if(tool.isEnchanted() && !result.isEnchanted()) return new AnvilLabel(CommonColors.SOFT_YELLOW, MSG_ERROR_CONFLICTING_ENCHANTMENTS);
            else if(cost > 0) {
                return new AnvilLabel(isSecondSlotBook ? CommonColors.SOFT_YELLOW : CommonColors.GREEN,
                        Component.translatable(isSecondSlotBook ? TEXT_LVL_COST : TEXT_LVL_REQUIRED, new Object[]{cost}));
            }
            else return null;
        }
        else if(isFirstSlotBook && second.isEmpty()) return new AnvilLabel(CommonColors.LIGHT_GRAY, MSG_ADD_BOOK_TO_COMBINE);
        else return null;
    }

    /** Why two items make nothing: a book that doesn't apply, items that don't go together, or enchantments in conflict. */
    private static @Nullable AnvilLabel error(ItemStack tool, ItemStack second, boolean isFirstSlotBook, boolean isSecondSlotBook) {
        Component text;
        if(isSecondSlotBook) text = MSG_ERROR_INCOMPATIBLE_BOOK;
        else if(tool.is(second.getItem())) {
            if(!isFirstSlotBook && tool.getDamageValue() == 0 && !second.isEnchanted()) return null; // Nothing to repair
            else text = MSG_ERROR_CONFLICTING_ENCHANTMENTS;
        }
        else text = MSG_ERROR_INCOMPATIBLE_ITEMS;
        return new AnvilLabel(CommonColors.SOFT_RED, text);
    }
}
