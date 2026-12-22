package frootloops.versus.mod.mobs;

import frootloops.versus.mod.items_and_effects.blight.UndeathShaking;
import frootloops.versus.mod.mobs.hostile.end.EndermanShulkerCarrier;
import frootloops.versus.mod.mobs.hostile.end.GazeTranslucency;
import frootloops.versus.mod.mobs.hostile.overworld.crawling.SurfaceTilt;
import frootloops.versus.mod.mobs.melee.MeleeAnimation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.spider.Spider;

/**
 * What the mod notes on a mob's render state, for its model, layers and renderer to draw it by (LivingEntityRendererMixin).
 * Each frame's state is a new one, so a mob that has nothing of the kind has nothing noted.
 */
@Environment(EnvType.CLIENT)
public final class MobRenderData {
    /** Noted on an enderman that carries a shulker, for its arms' pose (EndermanModelShulkerMixin). */
    public static final RenderStateDataKey<Boolean> CARRIES_SHULKER = RenderStateDataKey.create(() -> "players-versus:carries_shulker");

    private MobRenderData() {
    }

    public static void extract(LivingEntity entity, LivingEntityRenderState state, float partialTick) {
        MeleeAnimation.extract(entity, state, partialTick);
        UndeathShaking.extract(entity, state);
        GazeTranslucency.extract(entity, state, partialTick);
        if (entity instanceof Spider spider) SurfaceTilt.extract(spider, state, partialTick);
        if (entity instanceof Enderman enderman && EndermanShulkerCarrier.carries(enderman)) state.setData(CARRIES_SHULKER, true);
    }
}
