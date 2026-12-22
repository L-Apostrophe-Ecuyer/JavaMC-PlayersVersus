package frootloops.versus.mixin.client.mobs;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import frootloops.versus.mod.mobs.MobRenderData;
import frootloops.versus.mod.mobs.hostile.end.GazeTranslucency;
import frootloops.versus.mod.mobs.hostile.overworld.PlayerZombieRenderState;
import frootloops.versus.mod.mobs.hostile.overworld.PlayerZombieRenderer;
import frootloops.versus.mod.mobs.hostile.overworld.crawling.SurfaceTilt;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Notes on each mob's render state how the mod draws it (MobRenderData), and draws it so: a crawling spider tilted onto
 * its wall or ceiling in place of the usual turn to its yaw; the warped and phantoms as opaque as the camera sees them
 * (GazeTranslucency), a see-through body from a shimmer to whole. (Their eyes and what they carry are drawn whole.)
 */
@Environment(EnvType.CLIENT)
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Shadow
    public abstract Identifier getTextureLocation(LivingEntityRenderState state);

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void playersVersus$extract(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo info) {
        MobRenderData.extract(entity, state, partialTick);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"), cancellable = true)
    private void playersVersus$turnToTheSurface(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo info) {
        if (SurfaceTilt.rotate(state, poseStack)) info.cancel();
    }

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void playersVersus$seeThrough(LivingEntityRenderState state, boolean bodyVisible, boolean translucent, boolean glowing, CallbackInfoReturnable<RenderType> info) {
        if (GazeTranslucency.seen(state) >= 0.999F || glowing) return;
        info.setReturnValue(RenderTypes.entityTranslucent(this.getTextureLocation(state)));
    }

    @ModifyReturnValue(method = "getModelTint", at = @At("RETURN"))
    private int playersVersus$fade(int tint, LivingEntityRenderState state) {
        // A player zombie's skin, gone grey-green
        if (state instanceof PlayerZombieRenderState) tint = ARGB.multiply(tint, PlayerZombieRenderer.TINT);
        float seen = GazeTranslucency.seen(state);
        if (seen >= 0.999F) return tint;
        int alpha = Math.round(((tint >>> 24) & 0xFF) * seen);
        return (alpha << 24) | (tint & 0xFFFFFF);
    }
}
