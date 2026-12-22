package frootloops.versus.mixin.environment;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NewMinecartBehavior.class)
public abstract class MinecartExperimentalMixin {

    /** The max speed game rule's default (8) counts as 64; without the experiment, which has the rule, it is 64. */
    @WrapOperation(method = "getMaxSpeed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
    private Object playersVersus$maxSpeedRule(GameRules rules, GameRule<?> rule, Operation<Object> original, @Local(argsOnly = true) ServerLevel level) {
        if (!level.enabledFeatures().contains(FeatureFlags.MINECART_IMPROVEMENTS)) return 64;
        int speed = (Integer) original.call(rules, rule);
        return speed == 8 ? 64 : speed;
    }
}
