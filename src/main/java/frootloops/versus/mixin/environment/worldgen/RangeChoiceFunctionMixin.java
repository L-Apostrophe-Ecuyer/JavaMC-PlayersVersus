package frootloops.versus.mixin.environment.worldgen;

import frootloops.versus.mod.environment.worldgen.density.HeightChoiceSampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.generator.ConstantFunction;
import net.minecraft.world.level.levelgen.densityfunction.op.RangeChoiceFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A choice by height only samples each branch at its heights ({@link HeightChoiceSampler}), in every world type. */
@Mixin(RangeChoiceFunction.class)
public abstract class RangeChoiceFunctionMixin {

    @Shadow
    @Final
    private DensityFunction input;
    @Shadow
    @Final
    private float minInclusive;
    @Shadow
    @Final
    private float maxExclusive;
    @Shadow
    @Final
    private DensityFunction whenInRange;
    @Shadow
    @Final
    private DensityFunction whenOutOfRange;

    @Inject(method = "compileSampler", at = @At("HEAD"), cancellable = true)
    private void playersVersus$chooseByHeight(DensityFunction.CompileContext context, CallbackInfoReturnable<DensitySampler> sampler) {
        if (this.input.domainAxes() != DensityFunction.AXIS_Y) return;
        if (this.whenInRange instanceof ConstantFunction && this.whenOutOfRange instanceof ConstantFunction) return;
        sampler.setReturnValue(new HeightChoiceSampler(this.input.compileSampler(context), this.minInclusive, this.maxExclusive,
                this.whenInRange.compileSampler(context), this.whenOutOfRange.compileSampler(context)));
    }
}
