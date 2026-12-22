package frootloops.versus.mixin.items_and_effects.equipment;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;


import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;


@Mixin(LivingEntity.class)
public abstract class ElytraGlidingMixin extends Entity {
    public ElytraGlidingMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    @ModifyConstant(method = "updateFallFlying", constant = @Constant(intValue = 10))
    private int lessDurabilityLossWhileGliding(int numTicksToUntilDurabilityLoss) {
        if(this.getDeltaMovement().lengthSqr() < 2.0) return 360;
        return 80;
    }
}
