package frootloops.versus.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;

/** The mod's data written by code, at build time (into build/generated/datagen, part of the jar). */
public class VersusDataGenerator implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {
        FabricDataGenerator.Pack pack = generator.createPack();
        pack.addProvider(VersusRecipes::new);
        pack.addProvider(VersusBlockLoot::new);
        pack.addProvider(VersusModels::new);
        pack.addProvider(VersusFeatures::new);
        pack.addProvider(VersusPlacedFeatures::new);
        pack.addProvider(VersusEnchantments::new);
        pack.addProvider(VersusStructures::new);
        VersusLoot.addTo(pack);
    }

    @Override
    public void buildRegistry(RegistrySetBuilder registries) {
        registries.add(Registries.FEATURE, VersusFeatures::bootstrap);
        registries.add(Registries.PLACED_FEATURE, VersusPlacedFeatures::bootstrap);
        registries.add(Registries.ENCHANTMENT, VersusEnchantments::bootstrap);
        registries.add(Registries.PROCESSOR_LIST, VersusStructures::processorLists);
        registries.add(Registries.TEMPLATE_POOL, VersusStructures::pools);
        registries.add(Registries.STRUCTURE, VersusStructures::structures);
        registries.add(Registries.BIOME, VersusStructures::biomes);
    }
}
