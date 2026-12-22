package frootloops.versus.mod.mobs.hostile.end;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Endermite;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.phys.Vec3;

/**
 * The warped (endermen, endermites, watchlings) and phantoms show only to a stare: their bodies always see-through, a
 * shimmer at the edge of sight, filling in smoothly as the middle of the view turns onto them, whole when stared at
 * (Gaze); their shadows fade with them (LivingEntityRendererMixin). Their glowing eyes, and what an enderman carries
 * (a block, a shulker), are always drawn whole: a pair of eyes in the dark, a block floating by a shimmer.
 */
@Environment(EnvType.CLIENT)
public final class GazeTranslucency {

    /** How well the camera sees a mob, noted on its render state when it isn't whole. */
    private static final RenderStateDataKey<Float> SEEN = RenderStateDataKey.create(() -> "players-versus:seen");

    private GazeTranslucency() {}

    /** Fills a render state with how well the camera sees the mob this frame; its shadow fades with it. */
    public static void extract(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        float seen = faded(entity) ? opacity(entity, partialTick) : 1.0F;
        if (seen >= 1.0F) return;
        state.setData(SEEN, seen);
        state.shadowRadius *= seen;
        if (seen < 0.5F) state.shadowPieces.clear();
    }

    /** How well the camera sees the mob this frame: 1 for all but the faded. */
    public static float seen(LivingEntityRenderState state) {
        Float seen = state.getData(SEEN);
        return seen == null ? 1.0F : seen;
    }

    public static boolean faded(LivingEntity entity) {
        return entity instanceof Enderman || entity instanceof Endermite || entity instanceof Phantom;
    }

    /** How opaque to draw the entity now, as the camera's view sees it. */
    public static float opacity(LivingEntity entity, float partialTick) {
        Entity camera = Minecraft.getInstance().getCameraEntity();
        if (camera == null || camera == entity) return 1.0F;
        Vec3 middle = entity.getPosition(partialTick).add(0.0, entity.getBbHeight() / 2.0, 0.0);
        double radius = Math.max(entity.getBbWidth(), entity.getBbHeight()) / 2.0;
        return Gaze.opacity(Gaze.visibility(camera.getViewVector(partialTick), middle.subtract(camera.getEyePosition(partialTick)), radius));
    }
}
