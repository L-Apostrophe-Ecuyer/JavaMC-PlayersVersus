package frootloops.versus.mixin.client.environment.visuals;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import frootloops.versus.VersusSettings;
import frootloops.versus.mod.environment.LunarDarkness;
import frootloops.versus.mod.environment.WorldTime;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
// 26.x computes the lightmap on the GPU from a LightmapRenderState that LightmapRenderStateExtractor fills once a tick:
// the sky's share of it is skyFactor, vanilla's visual/sky_light_factor (the minecraft:day timeline: 1 by day, 0.24 by
// night). Nights darken with the moon on it (LunarDarkness), as 1.21.10's darkened getSkyDarken.
// Not ported (no one-to-one place in 26.x): 1.21.10's night-vision sky tints, weaker night vision, lower ambient light
// and "always some darkness". They belong on LightmapRenderState's other fields (nightVisionEffectIntensity,
// nightVisionColor, ambientColor, brightness), to be tuned in game.
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapMixin {

    @Shadow @Final private Minecraft minecraft;

    /** The moon darkens the night: the sky factor vanilla just took from the timeline, less the moon's darkening. */
    @Inject(method = "extract", at = @At("TAIL"))
    private void playersVersus$moonlessNights(LightmapRenderState state, float partialTick, CallbackInfo info) {
        ClientLevel level = this.minecraft.level;
        // Only when the lightmap is redone this tick: the state is kept between, and would darken again and again
        if (!state.needsUpdate || level == null || !VersusSettings.Moon.DARKER_MOONLESS_NIGHTS) return;
        if (!level.dimensionType().hasSkyLight()) return;
        state.skyFactor = LunarDarkness.skyFactor(state.skyFactor, WorldTime.dayTime(level));
    }

    /** The Darkness effect pulses at its full strength (vanilla's is 0.45 of it). */
    @ModifyConstant(method = "calculateDarknessScale", constant = @Constant(floatValue = 0.45F))
    private float playersVersus$fullDarkness(float scale) {
        return 1.0F;
    }

    /** Without the Darkness effect, the deep dark: from y 0 down, to a most of 48/512 below y -48. */
    @ModifyReturnValue(method = "calculateDarknessScale", at = @At("RETURN"))
    private float playersVersus$depthDarkness(float darkness, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true, ordinal = 0) float factor) {
        if (factor > 0f) return darkness;
        // Night vision lifts the depth darkness (1.21.10 learnt of it from the night vision factor it had just modified).
        if (entity.hasEffect(MobEffects.NIGHT_VISION)) return 0f;
        if (entity.getY() < -48d) return 48f / 512f;
        return entity.getY() < 0d ? -((float) entity.getY()) / 512f : 0f;
    }
}
