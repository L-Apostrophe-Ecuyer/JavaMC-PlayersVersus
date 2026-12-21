package frootloops.versus.mixin.client.mobs.hostile;

import frootloops.versus.mod.mobs.melee.MeleeAnimation;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.monster.piglin.AbstractPiglinModel;
import net.minecraft.client.model.monster.piglin.PiglinModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.PiglinRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Environment(EnvType.CLIENT)
@Mixin(PiglinModel.class)
public abstract class PiglinModelMixin extends AbstractPiglinModel<PiglinRenderState> {

    public PiglinModelMixin(ModelPart modelPart) {
        super(modelPart);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/PiglinRenderState;)V", at = @At("TAIL"))
    private void setAnglesForShield(PiglinRenderState renderState, CallbackInfo info) {
        if(renderState.pose == Pose.CROUCHING) {
            MeleeAnimation.poseShieldArm(this.leftArm, this.head);
        }
        MeleeAnimation.poseHumanoid(this, renderState);
    }
}
