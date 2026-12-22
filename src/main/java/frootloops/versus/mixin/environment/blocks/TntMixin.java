package frootloops.versus.mixin.environment.blocks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.item.PrimedTnt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PrimedTnt.class)
public abstract class TntMixin {

    /** TNT explodes with a power of 6 (vanilla's 4). */
    @ModifyExpressionValue(method = "explode", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/item/PrimedTnt;explosionPower:F"))
    private float playersVersus$strongerTnt(float power) {
        return 6.0F;
    }
}
