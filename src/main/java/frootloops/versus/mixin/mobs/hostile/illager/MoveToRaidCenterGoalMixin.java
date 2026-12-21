package frootloops.versus.mixin.mobs.hostile.illager;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.ai.goal.PathfindToRaidGoal;
import net.minecraft.world.entity.raid.Raider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PathfindToRaidGoal.class)
public abstract class MoveToRaidCenterGoalMixin<T extends Raider> {

    @Shadow @Final private T mob;

    /** Raiders walk to their raid until 16 blocks from its center, and only while they have no target and no rider. */
    @ModifyReturnValue(method = {"canUse", "canContinueToUse"}, at = @At("RETURN"))
    private boolean playersVersus$untilNearTheCenter(boolean original) {
        return original && this.mob.getTarget() == null && !this.mob.hasControllingPassenger()
                && !this.mob.blockPosition().closerThan(this.mob.getCurrentRaid().getCenter(), 16.0);
    }
}
