package frootloops.versus.mixin.client.mobs.passive;


import net.minecraft.client.model.*;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import frootloops.versus.mod.mobs.VillagerEarParts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

@Mixin(VillagerModel.class)
public abstract class VillagerRessemblingModelMixin extends EntityModel<VillagerRenderState> implements HeadedModel, VillagerLikeModel {

    @Unique private ModelPart leftEar, rightEar;

    protected VillagerRessemblingModelMixin(ModelPart modelPart, Function<Identifier, RenderType> function) {
        super(modelPart, function);
    }


    @Inject(method = "<init>", at = @At("TAIL"))
    public void constructorHead(ModelPart root, CallbackInfo ci) {
        this.leftEar = root.getChild(PartNames.HEAD).getChild(PartNames.LEFT_EAR);
        this.rightEar = root.getChild(PartNames.HEAD).getChild(PartNames.RIGHT_EAR);
    }


    @Inject(method = "createBodyModel", at = @At("RETURN"), cancellable = true)
    private static void constructorHead(CallbackInfoReturnable<MeshDefinition> cir) {
        MeshDefinition modelData = cir.getReturnValue();
        VillagerEarParts.addTo(modelData);
        cir.setReturnValue(modelData);
    }


    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)V", at = @At("HEAD"))
    public void setAngles(VillagerRenderState renderState, CallbackInfo info) {
        VillagerEarParts.animate(this.leftEar, this.rightEar, renderState);
    }

}
