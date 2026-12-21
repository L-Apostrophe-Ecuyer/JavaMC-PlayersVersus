package frootloops.versus.gametest.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * The inventory screens' buttons: the hotbar swap and the sort beside the recipe book's button (and following it as the
 * book opens), the sorts and the two dumps of a chest (small and large) and of a shulker box, the creative inventory's
 * swap and sort (on its inventory tab only, kept through a resize), and the middle click's hotbar swap.
 */
public class InventoryButtonsClientTest implements FabricClientGameTest {

    @Override
    public void runTest(ClientGameTestContext context) {
        context.getInput().resizeWindow(854, 480);
        try (TestSingleplayerContext world = context.worldBuilder().adjustSettings(creator -> {
            creator.setWorldType(new WorldCreationUiState.WorldTypeEntry(creator.getSettings().worldgenLoadContext()
                    .lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT)));
            creator.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
            creator.setAllowCommands(true);
        }).create()) {
            world.getServer().runCommand("gamerule send_command_feedback false");
            world.getServer().runCommand("gamerule show_advancement_messages false");
            context.runOnClient(client -> client.options.renderDistance().set(4));
            world.getConnection().waitForChunksRender();
            BlockPos player = context.computeOnClient(client -> client.player.blockPosition());

            this.survival(context, world);
            this.chest(context, world, player);
            this.shulker(context, world, player);
            this.creative(context, world);
        }
    }

    private void survival(ClientGameTestContext context, TestSingleplayerContext world) {
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitForScreen(InventoryScreen.class);
        this.expectRecipeBookButtons(context, "the survival inventory");
        // Toggling the recipe book moves the inventory: the buttons follow
        double[] book = context.computeOnClient(client -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
            return this.cursor(client, screen.leftPos + 104 + 10, screen.height / 2 - 22 + 9);
        });
        context.getInput().setCursorPos(book[0], book[1]);
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        this.expectRecipeBookButtons(context, "the survival inventory, the recipe book toggled");
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
        this.expectRecipeBookButtons(context, "the survival inventory, the recipe book toggled back");
        // The middle click swaps the hotbar's row with the next
        this.expectMiddleClickSwap(context, world, "the survival inventory");
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
    }

    private void chest(ClientGameTestContext context, TestSingleplayerContext world, BlockPos player) {
        BlockPos small = player.north(2).west(2), large = player.north(2).east(1);
        world.getServer().runCommand(this.setblock(small, "chest[facing=south]"));
        world.getServer().runCommand(this.setblock(large, "chest[facing=south,type=left]"));
        world.getServer().runCommand(this.setblock(large.west(), "chest[facing=south,type=right]"));
        for (BlockPos chest : new BlockPos[]{small, large}) {
            this.open(context, chest, ContainerScreen.class);
            context.runOnClient(client -> {
                ContainerScreen screen = (ContainerScreen) client.gui.screen();
                int rows = screen.getMenu().getRowCount();
                int bottom = screen.topPos + 21 + 17 * rows + (rows > 4 ? 3 : 0);
                this.expect(screen, "a chest of " + rows + " rows", true, 13, 11, screen.leftPos + 155, screen.topPos + 5,
                        screen.leftPos + 155, bottom, screen.leftPos + 140, bottom, screen.leftPos + 125, bottom);
            });
            context.getInput().pressKey(InputConstants.KEY_ESCAPE);
            context.waitTicks(2);
        }
    }

    private void shulker(ClientGameTestContext context, TestSingleplayerContext world, BlockPos player) {
        BlockPos box = player.south(2);
        world.getServer().runCommand(this.setblock(box, "shulker_box"));
        this.open(context, box, ShulkerBoxScreen.class);
        context.runOnClient(client -> {
            ShulkerBoxScreen screen = (ShulkerBoxScreen) client.gui.screen();
            int bottom = screen.topPos + 71;
            this.expect(screen, "a shulker box", true, 13, 11, screen.leftPos + 155, screen.topPos + 5,
                    screen.leftPos + 155, bottom, screen.leftPos + 140, bottom, screen.leftPos + 125, bottom);
        });
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
    }

    private void creative(ClientGameTestContext context, TestSingleplayerContext world) {
        world.getServer().runCommand("gamemode creative @a");
        context.waitTicks(5);
        context.getInput().pressKey(options -> options.keyInventory);
        context.waitForScreen(CreativeModeInventoryScreen.class);
        CreativeModeTab inventory = BuiltInRegistries.CREATIVE_MODE_TAB.stream()
                .filter(tab -> tab.getType() == CreativeModeTab.Type.INVENTORY).findFirst().orElseThrow();
        context.runOnClient(client -> ((FabricCreativeModeInventoryScreen) client.gui.screen()).setSelectedTab(CreativeModeTabs.getDefaultTab()));
        context.waitTicks(2);
        this.expectCreativeButtons(context, false, "the creative screen's first tab");
        context.runOnClient(client -> ((FabricCreativeModeInventoryScreen) client.gui.screen()).setSelectedTab(inventory));
        context.waitTicks(2);
        this.expectCreativeButtons(context, true, "the creative screen's inventory tab");
        // The middle click (on its release, with nothing held) swaps the hotbar's row
        context.getInput().setCursorPos(1, 1);
        this.expectMiddleClickSwap(context, world, "the creative inventory tab");
        context.runOnClient(client -> ((FabricCreativeModeInventoryScreen) client.gui.screen()).setSelectedTab(CreativeModeTabs.getDefaultTab()));
        context.waitTicks(2);
        this.expectCreativeButtons(context, false, "the creative screen, back on the first tab");
        context.runOnClient(client -> ((FabricCreativeModeInventoryScreen) client.gui.screen()).setSelectedTab(inventory));
        context.waitTicks(2);
        // A resize builds the screen anew: the buttons are there still
        context.getInput().resizeWindow(1280, 720);
        context.waitTicks(3);
        this.expectCreativeButtons(context, true, "the creative screen's inventory tab, after a resize");
        context.getInput().resizeWindow(854, 480);
        context.getInput().pressKey(InputConstants.KEY_ESCAPE);
        context.waitTicks(2);
    }

    private void expectRecipeBookButtons(ClientGameTestContext context, String where) {
        context.runOnClient(client -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
            int y = screen.height / 2 - 22;
            this.expect(screen, where, true, 20, 18, screen.leftPos + 126, y, screen.leftPos + 148, y);
        });
    }

    private void expectCreativeButtons(ClientGameTestContext context, boolean shown, String where) {
        context.runOnClient(client -> {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.gui.screen();
            int y = screen.height / 2 - 36;
            this.expect(screen, where, shown, 20, 18, screen.leftPos + 128, y, screen.leftPos + 150, y);
        });
    }

    private void expectMiddleClickSwap(ClientGameTestContext context, TestSingleplayerContext world, String where) {
        world.getServer().runCommand("clear @a");
        world.getServer().runCommand("item replace entity @a hotbar.0 with stone");
        context.waitFor(client -> client.player.getInventory().getItem(0).is(Items.STONE));
        context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_MIDDLE);
        context.waitTicks(5);
        context.runOnClient(client -> {
            var inventory = client.player.getInventory();
            if (!inventory.getItem(0).isEmpty() || !inventory.getItem(9).is(Items.STONE)) {
                throw new AssertionError(where + ": the middle click should move the hotbar's stone to the row above it, slot 0 "
                        + inventory.getItem(0) + ", slot 9 " + inventory.getItem(9));
            }
        });
    }

    /** The screen's visible image buttons of this size at these places (x, y pairs): all there, or (shown false) none. */
    private void expect(AbstractContainerScreen<?> screen, String where, boolean shown, int width, int height, int... places) {
        Set<String> buttons = new TreeSet<>();
        for (AbstractWidget widget : Screens.getWidgets(screen)) {
            if (widget instanceof ImageButton && widget.isVisible()) {
                buttons.add(String.format(Locale.ROOT, "%d,%d %dx%d", widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        for (int i = 0; i < places.length; i += 2) {
            String button = String.format(Locale.ROOT, "%d,%d %dx%d", places[i], places[i + 1], width, height);
            if (buttons.contains(button) != shown) {
                throw new AssertionError(where + ": " + (shown ? "no" : "a") + " button at " + button + "; the visible image buttons: " + buttons);
            }
        }
    }

    private void open(ClientGameTestContext context, BlockPos pos, Class<? extends AbstractContainerScreen<?>> screen) {
        context.waitTicks(2);
        context.getInput().lookAt(pos);
        context.waitTicks(2);
        context.getInput().pressKey(options -> options.keyUse);
        context.waitForScreen(screen);
    }

    private String setblock(BlockPos pos, String block) {
        return String.format(Locale.ROOT, "setblock %d %d %d %s", pos.getX(), pos.getY(), pos.getZ(), block);
    }

    private double[] cursor(Minecraft client, int x, int y) {
        double scale = (double) client.getWindow().getScreenWidth() / client.getWindow().getGuiScaledWidth();
        return new double[]{x * scale, y * scale};
    }
}
