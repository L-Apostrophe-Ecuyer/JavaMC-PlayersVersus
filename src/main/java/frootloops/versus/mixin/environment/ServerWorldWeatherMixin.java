package frootloops.versus.mixin.environment;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.WritableLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(ServerLevel.class)
public abstract class ServerWorldWeatherMixin extends Level {

    private static final IntProvider CLEAR_WEATHER_DURATION_PROVIDER = UniformInt.of(24000, 72000);
    private static final IntProvider RAIN_WEATHER_DURATION_PROVIDER = UniformInt.of(3000, 9000);
    private static final IntProvider CLEAR_THUNDER_WEATHER_DURATION_PROVIDER = UniformInt.of(36000, 120000);
    private static final IntProvider THUNDER_WEATHER_DURATION_PROVIDER = UniformInt.of(1000, 6000);

    protected ServerWorldWeatherMixin(WritableLevelData properties, ResourceKey<Level> registryRef, RegistryAccess registryManager, Holder<DimensionType> dimensionEntry, boolean isClient, boolean debugWorld, int maxChainedNeighborUpdates, MinecraftServer server) {
        super(properties, registryRef, registryManager, dimensionEntry, isClient, debugWorld, maxChainedNeighborUpdates);
    }

    @Override
    public boolean isRainingAt(BlockPos pos) {
        if (!this.isThundering()) return false;
        else return super.isRainingAt(pos);
    }

    /** Rain and thunder fade in and out four times slower than vanilla's. */
    @ModifyConstant(method = "advanceWeatherCycle", constant = @Constant(floatValue = 0.01F))
    private float playersVersus$slowFade(float step) {
        return 0.0025F;
    }

    /** Clear spells are longer, rain and thunder shorter and rarer: the mod's lengths for vanilla's four. */
    @ModifyExpressionValue(method = "advanceWeatherCycle", at = {
            @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerLevel;RAIN_DELAY:Lnet/minecraft/util/valueproviders/IntProvider;"),
            @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerLevel;RAIN_DURATION:Lnet/minecraft/util/valueproviders/IntProvider;"),
            @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerLevel;THUNDER_DELAY:Lnet/minecraft/util/valueproviders/IntProvider;"),
            @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerLevel;THUNDER_DURATION:Lnet/minecraft/util/valueproviders/IntProvider;")})
    private IntProvider playersVersus$weatherLengths(IntProvider vanilla) {
        if (vanilla == ServerLevel.RAIN_DELAY) return CLEAR_WEATHER_DURATION_PROVIDER;
        if (vanilla == ServerLevel.RAIN_DURATION) return RAIN_WEATHER_DURATION_PROVIDER;
        if (vanilla == ServerLevel.THUNDER_DURATION) return THUNDER_WEATHER_DURATION_PROVIDER;
        return CLEAR_THUNDER_WEATHER_DURATION_PROVIDER;
    }
}
