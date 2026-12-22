package frootloops.versus.mixin.environment.chunks;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.ZeroBitStorage;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.chunk.Strategy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A chunk section of a single block or biome (the sky's, most of a chunk's) is saved as just that. The game unpacks its 4096
 * places first and counts what is in them, to find the same: a third of what it allocates while it generates a world.
 */
@Mixin(PalettedContainer.class)
public abstract class PalettedContainerMixin<T> {

    @Shadow
    private volatile PalettedContainer.Data<T> data;

    @Inject(method = "pack", at = @At("HEAD"), cancellable = true)
    private void playersVersus$packUniform(Strategy<T> strategy, CallbackInfoReturnable<PalettedContainerRO.PackedData<T>> result) {
        PalettedContainer.Data<T> data = this.data;
        if (data.storage() instanceof ZeroBitStorage) {
            result.setReturnValue(new PalettedContainerRO.PackedData<>(List.of(data.palette().valueFor(0)), Optional.empty(), 0));
        }
    }
}
