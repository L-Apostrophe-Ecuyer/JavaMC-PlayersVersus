package frootloops.versus.mixin.mobs.hostile.overworld;


import frootloops.versus.mod.mobs.ModEntities;
import frootloops.versus.mod.mobs.hostile.overworld.IceCubeEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Since 26.2 slimes and magma cubes are both AbstractCubeMobs (a magma cube was a slime before), which holds the
// attack. The class checks below keep each change to the mob it was for (ice cubes are slimes, but their own kind);
// sulfur cubes deal no damage.
@Mixin(AbstractCubeMob.class)
public abstract class SlimeMixin extends Mob {
    protected SlimeMixin(EntityType<? extends Monster> entityType, Level world) {
        super(entityType, world);
    }

    @Shadow
    protected abstract float getAttackDamage();

    /** Cubes hit for half their attack damage. */
    @ModifyReturnValue(method = "getAttackDamage", at = @At("RETURN"))
    private float playersVersus$halfDamage(float damage) {
        return damage / 2.0f;
    }

    /** What a landed hit adds: slimes knock back, magma cubes burn, ice cubes freeze. */
    @Inject(method = "dealDamage", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;doPostAttackEffects(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void playersVersus$hitEffects(LivingEntity target, CallbackInfo info, @Local DamageSource damageSource) {
        if (this.getClass().equals(Slime.class)) {
            target.knockback(0.2f + 0.2f * this.getAttackDamage(), this.getX() - target.getX(), this.getZ() - target.getZ(), damageSource, this.getAttackDamage());
        }
        else if (this.getClass().equals(MagmaCube.class)) target.igniteForTicks(10);
        else if ((Object) this instanceof IceCubeEntity iceCube) iceCube.freeze(target);
    }

    @Override
    public void die(DamageSource damageSource) {
        if(damageSource.is(DamageTypes.LAVA) && this.getClass().equals(Slime.class) && ((AbstractCubeMob)((LivingEntity)(this))).getSize() == 1) {
            this.convertTo(EntityTypes.MAGMA_CUBE, ConversionParams.single(this, true, true), magmaCube -> {
                this.level().levelEvent(null, LevelEvent.SOUND_EXTINGUISH_FIRE, this.blockPosition(), 0);
            });
        }
        else super.die(damageSource);
    }
}
