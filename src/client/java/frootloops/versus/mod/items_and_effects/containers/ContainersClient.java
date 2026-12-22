package frootloops.versus.mod.items_and_effects.containers;

import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.tooltip.BundleTooltip;

/** The client's half of bundles and shulker boxes: their tooltips, the peek and the wheel. */
public final class ContainersClient {

    private ContainersClient() {
    }

    public static void register() {
        ClientTooltipComponentCallback.EVENT.register(component -> switch (component) {
            case BundleTooltip bundle -> new WideBundleTooltip(bundle.contents());
            case ShulkerTooltip shulker -> new ClientShulkerTooltip(shulker);
            default -> null;
        });
        // The wheel selects in a shulker box, as it does in a bundle
        ScreenEvents.AFTER_INIT.register((minecraft, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?> container) container.addItemSlotMouseAction(new ShulkerMouseActions());
        });
        ShulkerPeek.register();
    }
}
