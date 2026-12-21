package frootloops.versus.mod.mobs;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public final class VillagerEarParts {

    private VillagerEarParts() {
    }

    public static void addTo(MeshDefinition modelData) {
        PartDefinition head = modelData.getRoot().getChild(PartNames.HEAD);
        head.addOrReplaceChild(PartNames.LEFT_EAR, CubeListBuilder.create().texOffs(56, 0)
                .addBox(0.0f, 0.0f, -2.0f, 1.0f, 4.0f, 3.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(3.9f, -6.0f, 0.0f, 0.0f, 0.0f, -0.5235988f));
        head.addOrReplaceChild(PartNames.RIGHT_EAR, CubeListBuilder.create().texOffs(56, 0)
                .addBox(-1.0f, 0.0f, -2.0f, 1.0f, 4.0f, 3.0f, CubeDeformation.NONE),
                PartPose.offsetAndRotation(-3.9f, -6.0f, 0.0f, 0.0f, 0.0f, 0.5235988f));
    }

    /** The ears, held 30° out from the head, sway with the walk and twitch over time. */
    public static void animate(ModelPart leftEar, ModelPart rightEar, LivingEntityRenderState state) {
        float out = (float) (Math.PI / 6);
        float time = state.ageInTicks * 0.1F + state.walkAnimationPos * 0.5F;
        float sway = 0.08F + state.walkAnimationSpeed * 0.4F;
        rightEar.zRot = -out - Mth.cos(time * 1.2F) * sway;
        leftEar.zRot = out + Mth.cos(time) * sway;
    }
}
