package frootloops.versus.mixin.mobs;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MobCategory.class)
public abstract class MobSpawnGroupsMixin {

    /** No category spawns more than 48 at once. */
    @ModifyReturnValue(method = "getMaxInstancesPerChunk", at = @At("RETURN"))
    private int playersVersus$atMost48(int max) {
        return Math.min(max, 48);
    }
}
