package frootloops.versus.mixin.environment.worldgen;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import frootloops.versus.mod.environment.worldgen.biome.ColumnBiomes;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** A chunk's biomes are searched a column at a time ({@link ColumnBiomes}), in every world type. */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin {

    /** Made by the first chunk; the source's parameters never change. */
    @Unique
    private volatile ColumnBiomes<Holder<Biome>> playersVersus$columns;

    @Shadow
    protected abstract Climate.ParameterList<Holder<Biome>> parameters();

    @Shadow
    public abstract Holder<Biome> getNoiseBiome(Climate.TargetPoint target);

    @WrapMethod(method = "createResolverForChunk")
    private NoiseBiomeResolver playersVersus$searchColumns(Climate.Sampler climate, int minX, int minY, int minZ, int sizeX, int sizeY, int sizeZ,
                                                           Operation<NoiseBiomeResolver> original) {
        ColumnBiomes<Holder<Biome>> columns = this.playersVersus$columns;
        if (columns == null) this.playersVersus$columns = columns = new ColumnBiomes<>(this.parameters());
        DensityVolume volume = new DensityVolume(sizeX, sizeY, sizeZ, QuartPos.toBlock(minX), QuartPos.toBlock(minY), QuartPos.toBlock(minZ), 4, 4, 4);
        ColumnBiomes<Holder<Biome>>.Chunk chunk = columns.chunk(volume, playersVersus$sample(climate.temperature(), volume),
                playersVersus$sample(climate.humidity(), volume), playersVersus$sample(climate.continentalness(), volume),
                playersVersus$sample(climate.erosion(), volume), playersVersus$sample(climate.depth(), volume),
                playersVersus$sample(climate.weirdness(), volume), this::getNoiseBiome);
        return (x, y, z) -> chunk.at(x - minX, y - minY, z - minZ);
    }

    @Unique
    private static DensityBuffer playersVersus$sample(DensitySampler.Bound function, DensityVolume volume) {
        DensityBuffer values = DensityBuffer.createUnpooled(volume.size());
        function.sampleVolume(values, volume);
        return values;
    }
}
