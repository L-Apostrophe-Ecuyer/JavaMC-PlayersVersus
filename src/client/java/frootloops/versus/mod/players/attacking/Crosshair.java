package frootloops.versus.mod.players.attacking;

import frootloops.versus.mod.Combat;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;

/** The crosshair, in place of vanilla's: its size follows the attack's charge, and the full indicator the mod's reach. */
public final class Crosshair {

    private static final Identifier SPRITE = Identifier.withDefaultNamespace("hud/crosshair");
    private static final Identifier FULL = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_full");
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_background");
    private static final Identifier PROGRESS = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_progress");

    private Crosshair() {
    }

    public static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> Crosshair::draw);
    }

    private static void draw(GuiGraphicsExtractor graphics, DeltaTracker time) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.options.getCameraType().isFirstPerson() || minecraft.debugEntries.isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)
                || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR && !minecraft.gui.hud.canRenderCrosshairForSpectator(minecraft.hitResult)) return;
        graphics.nextStratum();
        float charge = minecraft.player.getAttackStrengthScale(0.0F);
        int size = 1 + 2 * (int) (7f * charge);
        graphics.blitSprite(RenderPipelines.CROSSHAIR, SPRITE, (graphics.guiWidth() - size) / 2, (graphics.guiHeight() - size) / 2, size, size);
        if (minecraft.options.attackIndicator().get() != AttackIndicatorStatus.CROSSHAIR) return;

        int x = graphics.guiWidth() / 2 - 8, y = graphics.guiHeight() / 2 - 7 + 16;
        if (minecraft.crosshairPickEntity != null && Combat.isInAttackRangeOf(minecraft.player, minecraft.crosshairPickEntity, charge)
                && minecraft.player.getCurrentItemAttackStrengthDelay() > 5.0F && minecraft.crosshairPickEntity.isAlive()) {
            graphics.blitSprite(RenderPipelines.CROSSHAIR, FULL, x, y, 16, 16);
        } else if (charge < 1.0F) {
            graphics.blitSprite(RenderPipelines.CROSSHAIR, BACKGROUND, x, y, 16, 4);
            graphics.blitSprite(RenderPipelines.CROSSHAIR, PROGRESS, 16, 4, 0, 0, x, y, (int) (charge * 17.0F), 4);
        }
    }
}
