package frootloops.versus.mod.items_and_effects.inventory;

import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.Container;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

/**
 * The inventory screens' buttons: a chest's and a shulker box's sorts (its own and the player's) and dumps (into the
 * player's inventory and into it); beside the recipe book's button (the inventory, the crafting table, the furnaces) and
 * on the creative screen's inventory tab, the hotbar swap and the sort. A middle click swaps the hotbar there too.
 */
public final class InventoryButtons {

    private static final int MIDDLE = 2;

    private InventoryButtons() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            switch (screen) {
                case ContainerScreen chest -> {
                    int rows = chest.getMenu().getRowCount();
                    storage(chest, chest.getMenu().getContainer(), InventorySorting.TEXTURE_CHEST_SORT_BUTTON, 21 + 17 * rows + (rows > 4 ? 3 : 0));
                }
                case ShulkerBoxScreen box -> storage(box, box.getMenu().container, InventorySorting.TEXTURE_SHULKER_SORT_BUTTON, 20 + 17 * 3);
                case AbstractRecipeBookScreen<?> inventory -> recipeBook(inventory);
                case CreativeModeInventoryScreen creative -> creative(creative);
                default -> {
                }
            }
        });
    }

    /** A storage's buttons: its sort at the top right, and at the right above the player's inventory its sort and the dumps. */
    private static void storage(AbstractContainerScreen<?> screen, Container storage, WidgetSprites sort, int bottom) {
        int x = screen.leftPos + 155, y = screen.topPos + bottom;
        add(screen, x, screen.topPos + 5, 13, 11, sort,
                minecraft -> InventorySorting.sortInventory(screen.getMenu(), minecraft, storage, InventorySorting.InventoryToSort.CONTAINER_INVENTORY));
        add(screen, x, y, 13, 11, InventorySorting.TEXTURE_SMALL_INVENTORY_SORT_BUTTON, minecraft -> InventorySorting.sortInventory(screen.getMenu(),
                minecraft, minecraft.player.getInventory(), InventorySorting.InventoryToSort.PLAYER_INVENTORY));
        add(screen, x - 15, y, 13, 11, ContainerDumping.TEXTURE_DUMP_TO_PLAYER_BUTTON,
                minecraft -> ContainerDumping.quickDumpIntoPlayerInventory(screen.getMenu(), minecraft, minecraft.player.getInventory(), storage));
        add(screen, x - 30, y, 13, 11, ContainerDumping.TEXTURE_DUMP_TO_STORAGE_BUTTON,
                minecraft -> ContainerDumping.quickDumpIntoContainer(screen.getMenu(), minecraft, minecraft.player.getInventory(), storage));
    }

    /** The swap and the sort right of the recipe book's button, following it as the book opens and closes. */
    private static void recipeBook(AbstractRecipeBookScreen<?> screen) {
        ImageButton swap = add(screen, 0, 0, 20, 18, InventorySorting.TEXTURE_HOTBAR_SWAP_BUTTON, InventoryButtons::swap);
        ImageButton sort = add(screen, 0, 0, 20, 18, InventorySorting.TEXTURE_INVENTORY_SORT_BUTTON, minecraft -> InventorySorting.sortInventory(
                screen.getMenu(), minecraft, minecraft.player.getInventory(), InventorySorting.InventoryToSort.PLAYER_INVENTORY));
        Runnable place = () -> {
            swap.setPosition(screen.leftPos + 126, screen.height / 2 - 22);
            sort.setPosition(screen.leftPos + 148, screen.height / 2 - 22);
        };
        place.run();
        ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> !middleSwaps(click));
        ScreenMouseEvents.afterMouseClick(screen).register((s, click, consumed) -> {
            place.run();
            swap.setFocused(false);
            sort.setFocused(false);
            return consumed;
        });
    }

    /** The swap and the sort, on the inventory tab only; the middle click's swap on its release, with nothing held. */
    private static void creative(CreativeModeInventoryScreen screen) {
        ImageButton swap = add(screen, screen.leftPos + 128, screen.height / 2 - 36, 20, 18, InventorySorting.TEXTURE_HOTBAR_SWAP_BUTTON, InventoryButtons::swap);
        ImageButton sort = add(screen, screen.leftPos + 150, screen.height / 2 - 36, 20, 18, InventorySorting.TEXTURE_INVENTORY_SORT_BUTTON,
                minecraft -> InventorySorting.sortInventory(screen.getMenu(), minecraft, minecraft.player.getInventory(),
                        InventorySorting.InventoryToSort.CREATIVE_INVENTORY));
        Runnable show = () -> {
            swap.setVisible(onInventoryTab(screen));
            sort.setVisible(onInventoryTab(screen));
        };
        show.run();
        ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> show.run());
        ScreenMouseEvents.afterMouseRelease(screen).register((s, click, consumed) -> {
            if (onInventoryTab(screen) && screen.getMenu().getCarried().isEmpty()) middleSwaps(click);
            return consumed;
        });
    }

    private static boolean onInventoryTab(CreativeModeInventoryScreen screen) {
        return ((FabricCreativeModeInventoryScreen) screen).getSelectedTab().getType() == CreativeModeTab.Type.INVENTORY;
    }

    /** A middle click swaps the hotbar (and is the swap's alone). */
    private static boolean middleSwaps(MouseButtonEvent click) {
        if (click.button() != MIDDLE) return false;
        swap(Minecraft.getInstance());
        return true;
    }

    private static void swap(Minecraft minecraft) {
        HotbarCycling.doHotbarSwap(minecraft.player.getInventory());
    }

    /** A button that does its thing (with a player) and leaves no focus behind, so a key press goes to the screen again. */
    private static ImageButton add(AbstractContainerScreen<?> screen, int x, int y, int width, int height, WidgetSprites sprites, Consumer<Minecraft> action) {
        ImageButton button = new ImageButton(x, y, width, height, sprites, pressed -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) action.accept(minecraft);
            pressed.setFocused(false);
        });
        Screens.getWidgets(screen).add(button);
        return button;
    }
}
