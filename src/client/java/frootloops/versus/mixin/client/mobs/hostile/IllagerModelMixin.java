package frootloops.versus.mixin.client.mobs.hostile;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.monster.illager.IllagerModel;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import frootloops.versus.VersusMod;
import frootloops.versus.mod.mobs.VillagerEarParts;
import frootloops.versus.mod.mobs.melee.MeleeAnimation;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IllagerModel.class)
public abstract class IllagerModelMixin<S extends IllagerRenderState> extends EntityModel<S> implements ArmedModel, HeadedModel {
    @Unique private ModelPart leftEar, rightEar;

    @Shadow private final ModelPart leftArm;
    @Shadow private final ModelPart rightArm;
    @Shadow private final ModelPart arms;
    @Shadow private final ModelPart head;

    protected IllagerModelMixin(ModelPart root, ModelPart root1, ModelPart leftArm, ModelPart rightArm, ModelPart arms, ModelPart head) {
        super(root);
        this.leftArm = leftArm;
        this.rightArm = rightArm;
        this.arms = arms;
        this.head = head;
    }


    @Inject(method = "<init>", at = @At("TAIL"))
    public void constructorHead(ModelPart modelPart, CallbackInfo ci) {
        this.leftEar = modelPart.getChild(PartNames.HEAD).getChild(PartNames.LEFT_EAR);
        this.rightEar = modelPart.getChild(PartNames.HEAD).getChild(PartNames.RIGHT_EAR);
    }

    /** Illagers have ears. */
    @WrapOperation(method = "createBodyLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/builders/LayerDefinition;create(Lnet/minecraft/client/model/geom/builders/MeshDefinition;II)Lnet/minecraft/client/model/geom/builders/LayerDefinition;"))
    private static LayerDefinition playersVersus$ears(MeshDefinition mesh, int width, int height, Operation<LayerDefinition> original) {
        VillagerEarParts.addTo(mesh);
        return original.call(mesh, width, height);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/IllagerRenderState;)V", at = @At("HEAD"))
    public void setAngles(S renderState, CallbackInfo info) {
        VillagerEarParts.animate(this.leftEar, this.rightEar, renderState);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/IllagerRenderState;)V", at = @At("TAIL"))
    private void setAnglesForTool(S renderState, CallbackInfo info) {
        if(renderState.pose == Pose.CROAKING) {
            this.arms.visible = true;
            this.leftArm.visible = true;
            this.rightArm.visible = true;

            this.rightArm.xRot = Math.clamp((float)(this.head.xRot - 1.9198622f), (float)-2.4f, (float)3.3f);
            this.rightArm.yRot = this.head.yRot - 0.2617994f;

            this.leftArm.xRot = Math.clamp((float)(this.head.xRot - 1.9198622f), (float)-2.4f, (float)3.3f);
            this.leftArm.yRot = this.head.yRot + 0.2617994f;
        }
        else if(renderState.pose == Pose.CROUCHING) {
            this.arms.visible = true;
            this.leftArm.visible = true;
            this.rightArm.visible = true;
            MeleeAnimation.poseShieldArm(this.leftArm, this.head);
        }
        MeleeAnimation.poseIllager(this.head, this.rightArm, this.leftArm, renderState);
    }
}
