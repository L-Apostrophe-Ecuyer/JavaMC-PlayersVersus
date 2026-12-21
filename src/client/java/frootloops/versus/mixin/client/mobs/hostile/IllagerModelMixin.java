package frootloops.versus.mixin.client.mobs.hostile;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.model.monster.illager.IllagerModel;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import frootloops.versus.VersusMod;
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
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IllagerModel.class)
public abstract class IllagerModelMixin<S extends IllagerRenderState> extends EntityModel<S> implements ArmedModel, HeadedModel {
    private ModelPart rightEar;
    private ModelPart leftEar;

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
        this.rightEar = modelPart.getChild(PartNames.HEAD).getChild(PartNames.LEFT_EAR);
        this.leftEar = modelPart.getChild(PartNames.HEAD).getChild(PartNames.RIGHT_EAR);
    }

    /** Illagers have ears. */
    @WrapOperation(method = "createBodyLayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/builders/LayerDefinition;create(Lnet/minecraft/client/model/geom/builders/MeshDefinition;II)Lnet/minecraft/client/model/geom/builders/LayerDefinition;"))
    private static LayerDefinition playersVersus$ears(MeshDefinition mesh, int width, int height, Operation<LayerDefinition> original) {
        PartDefinition head = mesh.getRoot().getChild(PartNames.HEAD);
        head.addOrReplaceChild(PartNames.LEFT_EAR, CubeListBuilder.create().texOffs(56, 0).addBox(0.0f, 0.0f, -2.0f, 1.0f, 4.0f, 3.0f, CubeDeformation.NONE), PartPose.offsetAndRotation(3.9f, -6.0f, 0.0f, 0.0f, 0.0f, -0.5235988f));
        head.addOrReplaceChild(PartNames.RIGHT_EAR, CubeListBuilder.create().texOffs(56, 0).addBox(-1.0f, 0.0f, -2.0f, 1.0f, 4.0f, 3.0f, CubeDeformation.NONE), PartPose.offsetAndRotation(-3.9f, -6.0f, 0.0f, 0.0f, 0.0f, 0.5235988f));
        return original.call(mesh, width, height);
    }

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/IllagerRenderState;)V", at = @At("HEAD"))
    public void setAngles(S renderState, CallbackInfo info) {
        float f = renderState.walkAnimationPos;
        float g = renderState.walkAnimationSpeed;
        float h = (float) (Math.PI / 6);
        float i = renderState.ageInTicks * 0.1F + f * 0.5F;
        float j = 0.08F + g * 0.4F;
        this.leftEar.zRot = (float) (-h ) - Mth.cos(i * 1.2F) * j;
        this.rightEar.zRot = (float) (h) + Mth.cos(i) * j;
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
            this.positionBlockingArm(leftArm, false);
        }
        MeleeAnimation.poseIllager(this.head, this.rightArm, this.leftArm, renderState);
    }

    private void positionBlockingArm(ModelPart arm, boolean rightArm) {
        arm.xRot = arm.xRot * 0.5F - 0.9424779F + Math.clamp(this.head.xRot, (float) (-Math.PI * 4.0 / 9.0), 0.43633232F);
        arm.yRot = (rightArm ? -30.0F : 30.0F) * (float) (Math.PI / 180.0) + Math.clamp(this.head.yRot, (float) (-Math.PI / 6), (float) (Math.PI / 6));
    }
}
