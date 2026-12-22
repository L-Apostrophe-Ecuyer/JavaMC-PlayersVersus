package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.id;
import static frootloops.versus.datagen.VersusRecipes.item;
import static net.minecraft.world.item.enchantment.LevelBasedValue.constant;
import static net.minecraft.world.item.enchantment.LevelBasedValue.perLevel;
import static net.minecraft.world.level.storage.loot.predicates.LootItemKilledByPlayerCondition.killedByPlayer;
import static net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition.randomChance;
import static net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.between;
import static net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders.exactly;

import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableSubProvider;
import net.minecraft.advancements.predicates.DamageSourcePredicate;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.advancements.predicates.EnchantmentPredicate;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.LocationPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.predicates.entity.CubeMobPredicate;
import net.minecraft.advancements.predicates.entity.EntityEquipmentPredicate;
import net.minecraft.advancements.predicates.entity.EntityFlagsPredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.predicates.DataComponentPredicates;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Instrument;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulators;
import net.minecraft.world.level.storage.loot.IntLimit;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.entries.UniformContainerBase;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;
import net.minecraft.world.level.storage.loot.functions.LimitCount;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetContainerContents;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetInstrumentFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemDamageFunction;
import net.minecraft.world.level.storage.loot.functions.SetNameFunction;
import net.minecraft.world.level.storage.loot.functions.SetOminousBottleAmplifierFunction;
import net.minecraft.world.level.storage.loot.functions.SetPotionFunction;
import net.minecraft.world.level.storage.loot.functions.SmeltItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.DamageSourceCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The loot tables the mod writes or changes, by hand-picked entries: chests, mobs' drops, brushed blocks and shearing.
 * Ids as in VersusRecipes ("pv:" for the mod's). Each kind is its own provider, with its own loot context.
 */
public class VersusLoot extends SimpleFabricLootTableSubProvider {

    private final CompletableFuture<HolderLookup.Provider> registries;
    private final Consumer<VersusLoot> tables;
    private BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output;
    private HolderGetter<Item> items;
    private HolderGetter<Enchantment> enchantments;
    private HolderGetter<EntityType<?>> entityTypes;
    private HolderGetter<Biome> biomes;
    private HolderGetter<Structure> structures;
    private HolderGetter<Instrument> instruments;
    private HolderGetter<LootTable> lootTables;

    private VersusLoot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries, ContextKeySet type,
            Consumer<VersusLoot> tables) {
        super(output, registries, type);
        this.registries = registries;
        this.tables = tables;
    }

    /** The four providers. */
    static void addTo(FabricDataGenerator.Pack pack) {
        pack.addProvider((FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) ->
                new VersusLoot(output, registries, LootContextParamSets.CHEST, VersusLoot::chests));
        pack.addProvider((FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) ->
                new VersusLoot(output, registries, LootContextParamSets.ENTITY, VersusLoot::entities));
        pack.addProvider((FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) ->
                new VersusLoot(output, registries, LootContextParamSets.ARCHAEOLOGY, VersusLoot::archaeology));
        pack.addProvider((FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) ->
                new VersusLoot(output, registries, LootContextParamSets.SHEARING, VersusLoot::shearing));
    }

    @Override
    public void run() {
        throw new UnsupportedOperationException("Fabric's data generator calls generate");
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        HolderLookup.Provider lookup = registries.join();
        items = lookup.lookupOrThrow(Registries.ITEM);
        enchantments = lookup.lookupOrThrow(Registries.ENCHANTMENT);
        entityTypes = lookup.lookupOrThrow(Registries.ENTITY_TYPE);
        biomes = lookup.lookupOrThrow(Registries.BIOME);
        structures = lookup.lookupOrThrow(Registries.STRUCTURE);
        instruments = lookup.lookupOrThrow(Registries.INSTRUMENT);
        lootTables = lookup.lookupOrThrow(Registries.LOOT_TABLE);
        this.output = output;
        tables.accept(this);
    }

    /** Chests, barrels, pots and vaults. */
    private void chests() {
        table("chests/abandoned_mineshaft", pool(0, 4, loot(item("red_bundle"), bundle(pool(3, 8, loot(Items.COMPARATOR, 3, count(2, 4)),
                loot(Items.REPEATER, 5, count(2, 4)), loot(Items.REDSTONE, 6, count(3, 4)), loot(Items.REDSTONE_TORCH, 4, count(1, 4)),
                loot(Items.HOPPER)))), loot(item("gray_bundle"), bundle(pool(3, 8, loot(Items.DISPENSER, 3, count(2, 4)),
                        loot(Items.OBSERVER, 5, count(2, 4)), loot(Items.DROPPER, 6, count(3, 4)), loot(Items.REDSTONE, 4, count(1, 4)),
                        loot(Items.COBBLESTONE), loot(Items.STICK)))), minersBundle(), loot(Items.BUNDLE, 2, bundle(pool(3, 8,
                                loot(Items.GOLD_INGOT, 4, count(2, 4)), loot(Items.GOLDEN_APPLE), loot(Items.GLOW_BERRIES, 8, count(2, 4)),
                                loot(Items.WHEAT, 6, count(2, 4)), loot(Items.WHEAT_SEEDS, 3, count(3, 4)), loot(Items.COCOA_BEANS, count(1, 4)),
                                loot(Items.MELON_SEEDS, count(1, 4)), loot(Items.OAK_LOG, 4, count(2, 4)), loot(Items.STICK, count(1, 4)),
                                loot(Items.COAL, 2, count(1, 4)))))), pool(1, loot(Items.GOLDEN_APPLE, 15), loot(Items.ENCHANTED_GOLDEN_APPLE),
                                        loot(Items.NAME_TAG, 15),
                                        loot(Items.BOOK, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments)),
                                        loot(Items.IRON_PICKAXE, 8, EnchantRandomlyFunction.randomEnchantment()), loot(Items.IRON_PICKAXE, 10),
                                        EmptyLootItem.emptyItem().setWeight(1)), pool(2, 4, loot(Items.TNT, 10, count(1, 5)),
                                                loot(Items.GOLD_INGOT, 5, count(1, 3)), loot(Items.REDSTONE, 15, count(4, 28)),
                                                loot(Items.DIAMOND, 2), loot(Items.COAL, 15, count(3, 8)), loot(Items.BREAD, 10, count(1, 3)),
                                                loot(Items.GLOW_BERRIES, 10, count(3, 6))), pool(3, loot(Items.RAIL, 20, count(16, 48)),
                                                        loot(Items.POWERED_RAIL, 5, count(2, 12)), loot(Items.DETECTOR_RAIL, count(1, 4)),
                                                        loot(Items.ACTIVATOR_RAIL, count(1, 4)), loot(Items.STICK, 5, count(1, 16))));
        table("chests/desert_pyramid", pool(3, 6, loot(Items.GOLDEN_CARROT, 15, count(1, 5)), loot(Items.HONEY_BOTTLE, 15, count(1, 5)),
                loot(Items.HONEYCOMB, 25, count(3, 6)), loot(item("orange_terracotta"), 15, count(8, 40)), loot(Items.GOLD_INGOT, 15, count(2, 7)),
                loot(Items.EMERALD, 15, count(1, 3)), loot(Items.BONE, 25, count(4, 6)), loot(Items.ROTTEN_FLESH, 25, count(3, 7)),
                loot(Items.LEATHER, 20, count(1, 12)), loot(Items.GOLDEN_HORSE_ARMOR, 10),
                loot(Items.BOOK, 20, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments)), loot(Items.GOLDEN_APPLE, 20),
                loot(Items.ENCHANTED_GOLDEN_APPLE, 2), EmptyLootItem.emptyItem().setWeight(15)), pool(4, loot(Items.BONE, 10, count(1, 8)),
                        loot(Items.GUNPOWDER, 10, count(1, 8)), loot(Items.ROTTEN_FLESH, 10, count(1, 8)), loot(Items.STRING, 10, count(1, 8)),
                        loot(Items.SAND, 10, count(1, 8))),
                pool(1, EmptyLootItem.emptyItem().setWeight(6), loot(Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, count(2))));
        table("chests/end_city_treasure", pool(12, loot(Items.END_ROD, count(1, 8)), loot(Items.POPPED_CHORUS_FRUIT, count(1, 3)),
                loot(item("pv:concentrate_of_levitation"), count(6)), loot(Items.AMETHYST_SHARD), loot(Items.SHULKER_SHELL),
                loot(Items.PEARLESCENT_FROGLIGHT, count(12)),
                loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("pv:levitation")).orElseThrow())),
                loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("pv:levitation_strong")).orElseThrow()))),
                pool(3, 8, loot(Items.DIAMOND, 5, count(3, 1)), loot(Items.EXPERIENCE_BOTTLE, 10, count(2, 8)), loot(Items.EMERALD, 3, count(3, 12)),
                        loot(Items.DIAMOND_SWORD, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 39))),
                        loot(Items.DIAMOND_BOOTS, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 39))),
                        loot(Items.DIAMOND_CHESTPLATE, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 39))),
                        loot(Items.DIAMOND_LEGGINGS, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 39))),
                        loot(Items.DIAMOND_HELMET, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 39))),
                        loot(Items.DIAMOND_PICKAXE, 2, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 50))),
                        loot(Items.DIAMOND_SHOVEL, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(20, 39)))),
                pool(1, EmptyLootItem.emptyItem().setWeight(6), loot(Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE)));
        unsequenced("chests/jungle_temple_dispenser", pool(2, 5, loot(Items.TIPPED_ARROW, 3,
                SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strong_harming")).orElseThrow()), count(1, 3)),
                loot(Items.TIPPED_ARROW, 3, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("long_weakness")).orElseThrow()),
                        count(2, 4)),
                loot(Items.TIPPED_ARROW, 6, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("long_poison")).orElseThrow()), count(2, 4)),
                loot(Items.ARROW, 6, count(4, 16))));
        unsequenced("chests/pillager_outpost", pool(1, loot(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, count(2))).when(randomChance(0.25F)),
                pool(0, 2, loot(Items.CROSSBOW), loot(Items.CROSSBOW, EnchantRandomlyFunction.randomEnchantment()),
                        loot(Items.FILLED_MAP, ExplorationMapFunction.makeExplorationMap(HolderSet.direct(structures.getOrThrow(ResourceKey.create(
                                Registries.STRUCTURE, id("mansion")))))
                                .setZoom((byte) 4)
                                .setSearchRadius(16)
                                .setSkipKnownStructures(false))), pool(0, 1, loot(Items.DARK_OAK_LOG, count(2, 48)),
                                        loot(Items.DARK_OAK_PLANKS, count(4, 72)), loot(Items.BIRCH_PLANKS, count(4, 48))),
                pool(3, 4, loot(Items.WHEAT, 7, count(3, 5)), loot(Items.POTATO, 5, count(2, 5)), loot(Items.CARROT, 5, count(3, 5))),
                pool(1, 2, loot(Items.SADDLE, 15), loot(Items.GOLDEN_APPLE, 8), loot(Items.IRON_AXE, 15, damage(0.1F, 0.7F)),
                        loot(Items.IRON_AXE, 10, new EnchantWithLevelsFunction.Builder(exactly(15)), damage(0.3F, 0.7F)),
                        loot(Items.BOOK, 12, new EnchantWithLevelsFunction.Builder(exactly(20))),
                        loot(Items.BOOK, 5, EnchantRandomlyFunction.randomEnchantment())), pool(3, 4, loot(Items.EXPERIENCE_BOTTLE, 7, count(1, 9)),
                                loot(Items.STRING, 4), loot(Items.ARROW, 8, count(2, 7)), loot(Items.TRIPWIRE_HOOK, 3, count(1, 3)),
                                loot(Items.IRON_INGOT, 3, count(1, 3)), loot(Items.BOOK, EnchantRandomlyFunction.randomEnchantment())));
        table("chests/shipwreck_treasure", pool(4, 8, loot(Items.DARK_PRISMARINE, 90, count(4, 16)), loot(Items.GOLD_INGOT, 10, count(1, 5)),
                loot(Items.PRISMARINE, 40, count(1, 5)), loot(Items.SEA_LANTERN, 5, count(1, 8)), loot(Items.EXPERIENCE_BOTTLE, 5, count(3)),
                loot(Items.POTION, 5, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("water_breathing")).orElseThrow())),
                loot(Items.TRIDENT, 2, damage(0.3F, 1F), EnchantRandomlyFunction.randomEnchantment())), pool(2, 5,
                        loot(Items.PRISMARINE_SHARD, 50, count(1, 10)), loot(Items.PRISMARINE_CRYSTALS, 10, count(1, 10)),
                        loot(Items.LAPIS_LAZULI, 20, count(1, 10))),
                pool(1, EmptyLootItem.emptyItem().setWeight(5), loot(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, count(2))));
        table("chests/stronghold_library", pool(1, loot(Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE)), pool(0, 1, loot(Items.ENCHANTED_BOOK,
                new SetEnchantmentsFunction.Builder(true)
                        .withEnchantment(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("mending"))), exactly(1)))),
                pool(0, 1, loot(Items.MUSIC_DISC_BLOCKS, 4), loot(Items.GLOBE_BANNER_PATTERN, 8)), pool(5, 11, loot(Items.BOOK, 10, count(1, 3)),
                        loot(Items.PAPER, 12, count(2, 7)), loot(Items.GLASS_BOTTLE, 8), loot(Items.MAP, 6), loot(Items.COMPASS, 6),
                        loot(Items.WRITABLE_BOOK, 6)), pool(3, 5, loot(Items.WARPED_ROOTS), loot(Items.WARPED_FUNGUS), loot(Items.NETHER_SPROUTS),
                                loot(Items.TWISTING_VINES), loot(Items.STRING)),
                pool(0, 3, loot(Items.BOOK, new EnchantWithLevelsFunction.Builder(exactly(35)))));
        table("chests/trial_chambers/reward_common", pool(1,
                loot(Items.TIPPED_ARROW, 2, count(2, 8), SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("poison")).orElseThrow())),
                loot(Items.EXPERIENCE_BOTTLE, 3, count(1, 5)), loot(Items.WIND_CHARGE, 2, count(3, 8)), loot(Items.EMERALD, count(4, 8)),
                loot(Items.IRON_INGOT, 2, count(2, 6)),
                loot(Items.OMINOUS_BOTTLE, count(1), SetOminousBottleAmplifierFunction.setAmplifier(between(0, 3))),
                loot(Items.DIAMOND, count(1, 2)), loot(Items.DIAMOND)));
        table("chests/trial_chambers/reward_ominous_common", pool(1, loot(Items.TIPPED_ARROW, 2, count(4, 12),
                SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strong_slowness")).orElseThrow())),
                loot(Items.EXPERIENCE_BOTTLE, count(3, 7)), loot(Items.EMERALD_BLOCK, 4), loot(Items.IRON_BLOCK, 3),
                loot(Items.DIAMOND, 2, count(2, 3))));
        table("chests/trial_chambers/reward_ominous_rare", pool(1,
                loot(Items.CROSSBOW, 4, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(5, 20))), loot(Items.GOLDEN_APPLE, 3),
                loot(Items.DIAMOND_AXE, 3, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(10, 20))),
                loot(Items.DIAMOND_CHESTPLATE, 3, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(10, 20))),
                loot(Items.BOOK, EnchantRandomlyFunction.randomEnchantment()
                        .withOptions(HolderSet.direct(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("efficiency"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("punch"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("looting"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("multishot")))))),
                loot(Items.BOOK, 2, EnchantRandomlyFunction.randomEnchantment()
                        .withOptions(HolderSet.direct(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("breach"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("density")))))),
                loot(Items.BOOK, 2, new SetEnchantmentsFunction.Builder(false)
                        .withEnchantment(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("wind_burst"))), exactly(1))),
                loot(Items.DIAMOND_BLOCK)));
        table("chests/trial_chambers/reward_rare", pool(1, loot(Items.EXPERIENCE_BOTTLE, 3, count(2, 4)),
                loot(Items.BOW, 3, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(5, 15))),
                loot(Items.CROSSBOW, 2, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(5, 20))),
                loot(Items.IRON_AXE, 2, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(0, 10))),
                loot(Items.IRON_CHESTPLATE, 2, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(0, 10))),
                loot(Items.BOOK, 2, EnchantRandomlyFunction.randomEnchantment()
                        .withOptions(HolderSet.direct(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("sharpness"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("efficiency"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("fortune"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("silk_touch"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("feather_falling"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("pv:cleaving"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("pv:frost_aspect")))))),
                loot(Items.BOOK, 2, EnchantRandomlyFunction.randomEnchantment()
                        .withOptions(HolderSet.direct(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("riptide"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("loyalty"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("channeling"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("impaling"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("mending")))))),
                loot(Items.BOOK, 2, EnchantRandomlyFunction.randomEnchantment()
                        .withOptions(HolderSet.direct(enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("efficiency"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("silk_touch"))),
                                enchantments.getOrThrow(ResourceKey.create(Registries.ENCHANTMENT, id("mending")))))),
                loot(Items.DIAMOND_CHESTPLATE, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(5, 15))),
                loot(Items.DIAMOND_AXE, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(5, 15))),
                loot(Items.IRON_PICKAXE, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(15, 35)))));
        unsequenced("chests/village/village_butcher", pool(1, loot(Items.RABBIT_HIDE, count(1, 4)), loot(Items.RABBIT_HIDE, count(0, 6))),
                pool(2, 5, loot(Items.POTATO, count(1, 3)), loot(Items.EMERALD), loot(Items.PORKCHOP, 6, count(1, 3)),
                        loot(Items.WHEAT, 6, count(1, 3)), loot(Items.BEEF, 6, count(1, 3)), loot(Items.MUTTON, 6, count(1, 3)),
                        loot(Items.COAL, 3, count(1, 3))));
        table("chests/village/village_desert_house", pool(1, loot(Items.SAND, count(8, 96)), loot(Items.SANDSTONE, count(6, 72)),
                loot(Items.TERRACOTTA, count(5, 48)), loot(item("pv:brown_clay"), count(5, 24))), pool(3, 8, loot(Items.CLAY_BALL),
                        loot(item("green_dye")), loot(Items.CACTUS, 10, count(1, 4)), loot(Items.WHEAT, 10, count(1, 7)),
                        loot(Items.BREAD, 10, count(1, 4)), loot(Items.BOOK), loot(Items.DEAD_BUSH, 2, count(1, 3)),
                        loot(Items.EMERALD, count(1, 3))));
        table("chests/village/village_mason", pool(1, loot(Items.STONE, count(6, 72)), loot(Items.STONE_BRICKS, count(6, 72)),
                loot(Items.BRICKS, count(6, 72)), loot(item("pv:gray_clay"), count(3, 32)), loot(Items.TERRACOTTA, count(6, 48)),
                loot(Items.POLISHED_TUFF, count(6, 16)), loot(Items.BRICK, count(2, 16)), loot(Items.COPPER_INGOT, count(3, 8)),
                loot(item("cut_copper"), count(3, 12))), pool(1, 5, loot(Items.CLAY_BALL, count(1, 3)), loot(Items.FLOWER_POT),
                        loot(Items.BREAD, 4, count(1, 4)), loot(item("yellow_dye")), loot(Items.EMERALD)));
        table("chests/village/village_plains_house", pool(1, loot(Items.STRIPPED_OAK_LOG, count(4, 24)), loot(Items.OAK_LOG, count(4, 32)),
                loot(item("white_terracotta"), count(6, 24)), loot(Items.BOOKSHELF, count(1, 3)), loot(Items.OAK_PLANKS, 3, count(8, 48))),
                pool(3, 8, loot(Items.GOLD_NUGGET, count(1, 3)), loot(Items.DANDELION, 2), loot(Items.POPPY), loot(Items.POTATO, 10, count(1, 7)),
                        loot(Items.BREAD, 10, count(1, 4)), loot(Items.APPLE, 10, count(1, 5)), loot(Items.BOOK), loot(Items.FEATHER),
                        loot(Items.EMERALD, 2, count(1, 4)), loot(Items.OAK_SAPLING, 5, count(1, 2))));
        table("chests/village/village_taiga_house", pool(0, 1, loot(Items.COBBLESTONE, count(2, 48)), loot(Items.SPRUCE_PLANKS, count(4, 72)),
                loot(Items.SPRUCE_TRAPDOOR, count(3, 24))), pool(3, 8, loot(Items.FERN, 2), loot(Items.LARGE_FERN, 2),
                        loot(Items.POTATO, 10, count(1, 7)), loot(Items.SWEET_BERRIES, 5, count(1, 7)), loot(Items.BREAD, 10, count(1, 4)),
                        loot(Items.PUMPKIN_SEEDS, 5, count(1, 5)), loot(Items.PUMPKIN_PIE), loot(Items.EMERALD, 3, count(1, 4)),
                        loot(Items.SPRUCE_SAPLING, 5, count(1, 5)), loot(Items.SPRUCE_HANGING_SIGN, 2), loot(Items.SPRUCE_LOG, 10, count(1, 12)),
                        loot(Items.STONE_AXE, 2)));
        unsequenced("chests/village/village_tannery", pool(1, loot(Items.BUNDLE)), pool(2, 5, loot(Items.RABBIT_HIDE, count(1, 3)),
                loot(Items.RABBIT_HIDE, count(1, 3)), loot(Items.LEATHER_CHESTPLATE, 2), loot(Items.LEATHER_BOOTS, 2), loot(Items.LEATHER_HELMET, 2),
                loot(Items.BREAD, 5, count(1, 4)), loot(Items.LEATHER_LEGGINGS, 2), loot(Items.SADDLE), loot(Items.EMERALD, count(1, 4))));
        table("chests/village/village_toolsmith", "chests/village/village_weaponsmith", pool(3, 8, loot(Items.IRON_INGOT, 3, count(1, 3)),
                loot(Items.COPPER_INGOT, 10, count(1, 8)), loot(Items.IRON_INGOT, 5, count(1, 3)), loot(Items.BREAD, 15, count(1, 3)),
                loot(Items.GOLDEN_APPLE), loot(item("pv:copper_pickaxe"), 5, LimitCount.limitCount(IntLimit.range(3, 3))),
                loot(item("pv:copper_axe"), 5, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_shovel"), 2, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_hoe"), 2, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_PICKAXE, 8, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_AXE, 6, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_SHOVEL, 5, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_HOE, 4, LimitCount.limitCount(IntLimit.range(1, 1))), loot(Items.BUCKET), loot(Items.STICK, 5, count(3, 7))),
                pool(1, loot(Items.EMERALD, count(0, 6))));
        table("chests/village/village_weaponsmith", pool(3, 8, loot(Items.IRON_INGOT, 3, count(1, 3)), loot(Items.COPPER_INGOT, 10, count(1, 16)),
                loot(Items.IRON_INGOT, 5, count(1, 3)), loot(Items.BREAD, 15, count(1, 3)), loot(Items.APPLE, 15, count(1, 3)),
                loot(item("pv:copper_pickaxe"), 3, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_sword"), 4, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_chestplate"), 2, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_helmet"), 2, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_leggings"), 2, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(item("pv:copper_boots"), 2, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_PICKAXE, 3, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_SWORD, 5, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_CHESTPLATE, 5, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_HELMET, 4, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_LEGGINGS, 4, LimitCount.limitCount(IntLimit.range(1, 1))),
                loot(Items.IRON_BOOTS, 5, LimitCount.limitCount(IntLimit.range(1, 1))), loot(Items.LAVA_BUCKET, 4), loot(Items.COAL, 5, count(3, 7)),
                loot(Items.SADDLE, 3), loot(Items.IRON_HORSE_ARMOR)));
        table("pv:chests/trial_tower/vault_reward", "chests/trial_chambers/reward",
                pool(1, nested("chests/trial_chambers/reward_rare").setWeight(3), nested("chests/trial_chambers/reward_common").setWeight(2)),
                pool(1, 3, nested("chests/trial_chambers/reward_common")),
                pool(1, nested("chests/trial_chambers/reward_unique")).when(randomChance(0.05F)));
        table("pv:spawners/pyramid/big_reward", "chests/desert_pyramid", pool(2, 3,
                loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("leaping")).orElseThrow())),
                loot(Items.POTION, 2, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strong_leaping")).orElseThrow())),
                loot(Items.POTION, 5, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("fire_resistance")).orElseThrow())),
                loot(Items.GOLDEN_CARROT, 15, count(1, 3)), loot(Items.GOLDEN_APPLE, 20), loot(Items.DIAMOND, 5),
                loot(Items.GOLD_INGOT, 15, count(2, 7)), loot(Items.EMERALD, 15, count(2, 8)),
                loot(Items.BOOK, 20, EnchantRandomlyFunction.randomEnchantment()), loot(Items.GUNPOWDER, 5, count(5, 12)),
                loot(Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE)));
        table("pv:spawners/pyramid/small_reward", "chests/desert_pyramid", pool(2, 3, loot(Items.HONEY_BOTTLE, 15, count(1, 5)),
                loot(Items.GOLDEN_CARROT, 15, count(1, 3)), loot(Items.GOLDEN_APPLE, 10), loot(Items.DIAMOND, 5),
                loot(Items.EMERALD, 15, count(1, 3)), loot(Items.COPPER_INGOT, 10, count(8, 32)), loot(Items.GUNPOWDER, 5, count(2, 7))));
        table("spawners/ominous/trial_chamber/consumables", pool(0, 1, loot(Items.EXPERIENCE_BOTTLE, count(0, 3))),
                pool(1, loot(Items.HONEY_BOTTLE, count(2, 5)), loot(Items.GOLDEN_APPLE), loot(Items.GOLDEN_CARROT, count(1, 3)),
                        loot(Items.POTION, count(1), SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strong_healing")).orElseThrow())),
                        loot(Items.POTION, count(1),
                                SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strong_regeneration")).orElseThrow())),
                        loot(Items.POTION, count(1), SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strength")).orElseThrow()))));
        table("spawners/ominous/trial_chamber/key", pool(1, loot(Items.EXPERIENCE_BOTTLE, count(0, 2))), pool(1, loot(Items.OMINOUS_TRIAL_KEY)));
        table("spawners/trial_chamber/consumables", pool(0, 1, loot(Items.EXPERIENCE_BOTTLE, count(0, 1))), pool(1,
                loot(Items.HONEY_BOTTLE, count(1, 2)), loot(Items.BEETROOT, count(2, 5)), loot(Items.GOLDEN_CARROT, count(1, 2)),
                loot(Items.POTION, count(1), SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("healing")).orElseThrow())),
                loot(Items.POTION, count(1), SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("regeneration")).orElseThrow())),
                loot(Items.POTION, count(1), SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("swiftness")).orElseThrow()))));
        table("spawners/trial_chamber/key", pool(1, loot(Items.EXPERIENCE_BOTTLE, count(0, 1))), pool(1, loot(Items.TRIAL_KEY)));
    }

    /** What mobs drop. */
    private void entities() {
        table("entities/blaze", pool(1, loot(Items.BLAZE_ROD, count(0, 3), looting(0F, 1F))).when(killedByPlayer()),
                pool(1, loot(Items.BLAZE_POWDER, count(0, 1), looting(0F, 1F))).when(killedByPlayer()));
        table("entities/cave_spider", pool(1, loot(item("pv:concentrate_of_poison"), count(-1, 3)).when(randomChance(0.8F))),
                pool(1, loot(Items.SPIDER_EYE, count(-1, 2)).when(randomChance(0.8F))), spiderString());
        table("entities/chicken", pool(1, loot(Items.FEATHER, count(0, 2), looting(0F, 1F))),
                pool(1, loot(Items.CHICKEN, smelted())).when(lootingChance(0.3F, perLevel(0.4F, 0.1F))));
        table("entities/cod", "entities/chicken", pool(1, loot(Items.BONE_MEAL, count(0, 2), looting(0F, 1F))),
                pool(1, loot(Items.COD, smelted())).when(lootingChance(0.3F, perLevel(0.4F, 0.1F))));
        table("entities/cow", pool(1, loot(Items.LEATHER, count(1, 3), looting(0F, 1F))),
                pool(1, loot(Items.BEEF, smelted())).when(lootingChance(0.4F, perLevel(0.5F, 0.1F))));
        unsequenced("entities/drowned", pool(1, loot(Items.ROTTEN_FLESH, looting(0F, 1F))).when(lootingChance(0.2F, perLevel(0.1F, 0.05F))),
                pool(1, loot(Items.COPPER_INGOT, 6, count(1, 6)), loot(Items.GOLD_INGOT, 2), loot(Items.PRISMARINE_CRYSTALS, 3),
                        loot(Items.DRIED_KELP, 4), loot(item("pv:concentrate_of_mining_fatigue")), loot(item("pv:concentrate_of_mining_speed"), 3),
                        loot(Items.MAP, ExplorationMapFunction.makeExplorationMap(HolderSet.direct(structures.getOrThrow(ResourceKey.create(
                                Registries.STRUCTURE, id("buried_treasure")))))
                                .setZoom((byte) 1)
                                .setSkipKnownStructures(false),
                                SetNameFunction.setName(Component.translatable("filled_map.buried_treasure"), SetNameFunction.Target.ITEM_NAME)))
                        .when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.15F, perLevel(0.07F, 0.03F)))));
        table("entities/elder_guardian", pool(1, loot(item("pv:concentrate_of_mining_fatigue"), count(0, 1), looting(0F, 1F))),
                pool(1, loot(Items.PRISMARINE_SHARD, count(0, 4), looting(0F, 1F))), pool(2,
                        loot(item("pv:concentrate_of_mining_fatigue"), 3, count(1, 3), looting(0F, 1F)),
                        loot(item("pv:concentrate_of_breath"), 3, count(0, 2), looting(0F, 1F)),
                        loot(Items.PRISMARINE_CRYSTALS, 2, count(3, 12), looting(0F, 1F)), EmptyLootItem.emptyItem()),
                pool(1, loot(Items.WET_SPONGE)).when(killedByPlayer()), pool(1, nested("gameplay/fishing/fish").apply(smelted()))
                        .when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.025F, perLevel(0.035F, 0.01F)))),
                pool(1, EmptyLootItem.emptyItem().setWeight(4), loot(Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE)));
        unsequenced("entities/evoker", pool(1, loot(Items.TOTEM_OF_UNDYING), loot(Items.ENDER_EYE)).when(killedByPlayer()),
                pool(1, loot(Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, 99, count(0, 1))
                        .when(AllOfCondition.allOf(LocationCheck.checkLocation(LocationPredicate.Builder.location()), killedByPlayer())),
                        loot(Items.FILLED_MAP, ExplorationMapFunction.makeExplorationMap(HolderSet.direct(structures.getOrThrow(ResourceKey.create(
                                Registries.STRUCTURE, id("mansion")))))
                                .setZoom((byte) 3)
                                .setSearchRadius(50)
                                .setSkipKnownStructures(true),
                                SetNameFunction.setName(Component.literal("Forbidden Map"), SetNameFunction.Target.CUSTOM_NAME)),
                        loot(Items.ENCHANTED_BOOK, 2, EnchantRandomlyFunction.randomEnchantment())),
                pool(3, 5, loot(Items.GOLD_INGOT, 5, count(1, 2)), loot(item("pv:concentrate_of_death"), 3)));
        unsequenced("entities/ghast",
                pool(1, loot(Items.GHAST_TEAR, count(0, 2), looting(0F, 1F)), loot(Items.FIRE_CHARGE, count(0, 2), looting(0F, 1F))),
                pool(1, loot(Items.GUNPOWDER, count(8, 12), looting(0F, 1F))));
        unsequenced("entities/phantom", pool(1, 2, loot(item("pv:concentrate_of_invisibility"), count(1, 2), looting(0F, 1F)),
                loot(item("pv:concentrate_of_slow_fall"), count(0, 1), looting(0F, 1F)),
                loot(Items.PHANTOM_MEMBRANE, looting(0F, 3F)).when(randomChance(0.8F))));
        unsequenced("entities/pig", pool(1, loot(Items.PORKCHOP, count(1, 3), SmeltItemFunction.smelted()
                .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setOnFire(true)))),
                looting(0F, 1F))));
        unsequenced("entities/piglin_brute", pool(1, loot(Items.NETHERITE_SCRAP).when(randomChance(0.1F))),
                pool(1, loot(Items.GOLD_INGOT, count(0, 3))));
        unsequenced("entities/rabbit", pool(1, loot(Items.RABBIT_HIDE, count(1, 3), looting(0F, 1F))), pool(1,
                loot(Items.RABBIT, count(0, 1), SmeltItemFunction.smelted()
                        .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                                EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setOnFire(true)))),
                        looting(0F, 1F))), pool(1, loot(Items.RABBIT_FOOT, SetComponentsFunction.setComponent(DataComponents.ATTRIBUTE_MODIFIERS,
                                ItemAttributeModifiers.builder()
                                        .add(attribute("luck"),
                                                new AttributeModifier(Identifier.parse("minecraft:"), 1.0, AttributeModifier.Operation.ADD_VALUE),
                                                EquipmentSlotGroup.ANY)
                                        .build())))
                                .when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.04F, perLevel(0.05F, 0.02F)))));
        table("entities/ravager", pool(1, loot(Items.SADDLE)), pool(1, loot(Items.BEEF, count(4, 12))), pool(1, 2,
                loot(Items.GOAT_HORN,
                        SetInstrumentFunction.setInstrumentOptions(instruments.getOrThrow(TagKey.create(Registries.INSTRUMENT, id("goat_horns")))))
                        .when(lootingChance(0.25F, constant(0.6F))))
                .setBonusRolls(ContextFloatProviders.exactly(1F)));
        table("entities/salmon", "entities/chicken", pool(1, loot(Items.BONE_MEAL, count(0, 2), looting(0F, 1F))),
                pool(1, loot(Items.SALMON, smelted())).when(lootingChance(0.3F, perLevel(0.4F, 0.1F))));
        table("entities/sheep", pool(1, loot(Items.MUTTON, smelted())).when(lootingChance(0.3F, perLevel(0.4F, 0.1F))));
        unsequenced("entities/sheep/black", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/blue", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/brown", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/cyan", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/gray", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/green", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/light_blue", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/light_gray", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/lime", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/magenta", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/orange", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/pink", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/purple", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/red", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/white", pool(1, nested("entities/sheep")));
        unsequenced("entities/sheep/yellow", pool(1, nested("entities/sheep")));
        unsequenced("entities/skeleton", pool(1, loot(Items.GOLD_NUGGET, 3, count(-1, 2), looting(0F, 1F)), loot(Items.GOLDEN_APPLE),
                loot(Items.GOLDEN_CARROT), loot(Items.GOLD_INGOT))
                .when(randomChance(0.1F)), pool(1, loot(Items.BONE, count(0, 2), looting(0F, 1F))), pool(2,
                        loot(Items.ARROW, 5, count(0, 3), looting(0F, 1F)))
                        .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity()
                                .equipment(EntityEquipmentPredicate.Builder.equipment()
                                        .mainhand(ItemPredicate.Builder.item().of(items, Items.BOW))))),
                pool(1, loot(Items.SKELETON_SKULL)).when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.025F, perLevel(0.035F, 0.01F)))));
        table("entities/spider", cobwebs(), pool(1, loot(Items.SPIDER_EYE).when(randomChance(0.2F))), spiderString());
        unsequenced("entities/witch",
                pool(1, loot(Items.BLAZE_ROD).when(randomChance(0.1F)), loot(Items.BREWING_STAND).when(randomChance(0.4F))).when(killedByPlayer()),
                pool(0, 2, loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("healing")).orElseThrow())),
                        loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("strong_healing")).orElseThrow())),
                        loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("fire_resistance")).orElseThrow())),
                        loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("water_breathing")).orElseThrow())),
                        loot(Items.SPLASH_POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("weakness")).orElseThrow()))),
                pool(1, 3, loot(Items.POTION, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("healing")).orElseThrow())),
                        loot(Items.REDSTONE, count(3, 8), looting(0F, 4F)), loot(Items.GLISTERING_MELON_SLICE, count(0, 2), looting(0F, 1F)),
                        loot(item("pv:concentrate_of_harm"), count(0, 2), looting(0F, 1F)),
                        loot(item("pv:concentrate_of_poison"), count(0, 2), looting(0F, 1F)),
                        loot(item("pv:concentrate_of_weakness"), count(0, 2), looting(0F, 1F)),
                        loot(Items.GLASS_BOTTLE, count(0, 2), looting(0F, 1F)), loot(Items.GUNPOWDER, count(0, 3), looting(0F, 1F))));
        table("entities/wither", pool(1, loot(Items.NETHER_STAR)), pool(5, loot(item("pv:concentrate_of_death"), 2, count(2, 8)),
                loot(item("pv:concentrate_of_decay"), count(4, 12)), loot(Items.COAL, count(1, 4))));
        unsequenced("entities/zombie", pool(1, loot(Items.ROTTEN_FLESH, looting(0F, 1F))).when(lootingChance(0.2F, perLevel(0.1F, 0.05F))),
                pool(1, loot(Items.IRON_INGOT, 4), loot(Items.GOLD_INGOT), loot(Items.POTATO, 2, smelted()), loot(Items.CARROT, 3),
                        loot(Items.OAK_PLANKS, count(2, 5)), loot(Items.BUNDLE))
                        .when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.05F, perLevel(0.07F, 0.01F)))));
        unsequenced("entities/zombie_villager", pool(1, loot(Items.EMERALD, 4), loot(Items.CARROT, 3), loot(Items.GOLD_INGOT),
                loot(Items.WHEAT, count(2, 6)), loot(Items.GOLDEN_APPLE), loot(Items.BUNDLE))
                .when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.1F, perLevel(0.12F, 0.03F)))));
        table("entities/zombified_piglin", pool(1, loot(Items.ROTTEN_FLESH, looting(0F, 1F))).when(lootingChance(0.2F, perLevel(0.1F, 0.05F))),
                pool(1, loot(Items.GOLD_NUGGET, count(0, 1), looting(0F, 1F))),
                pool(1, loot(Items.GOLD_INGOT)).when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.025F, perLevel(0.035F, 0.01F)))));
        unsequenced("pv:entities/deeper_creeper", pool(1, loot(Items.COAL, count(0, 1), looting(0F, 1F))),
                pool(1, loot(Items.GUNPOWDER, count(3, 6), looting(0F, 1F))));
        table("pv:entities/ice_cube", pool(1, loot(item("pv:concentrate_of_freezing"), count(-2, 1), looting(0F, 1F))
                .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().put(CubeMobPredicate.CODEC, CubeMobPredicate.sized(MinMaxBounds.Ints.atLeast(2)))))));
        table("pv:entities/mushroom_creeper", pool(1, loot(Items.GUNPOWDER, count(0, 2), looting(0F, 1F))), pool(1,
                TagEntry.expandTag(items.getOrThrow(TagKey.create(Registries.ITEM, id("creeper_drop_music_discs")))))
                .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.ATTACKER,
                        EntityPredicate.Builder.entity().of(entityTypes, TagKey.create(Registries.ENTITY_TYPE, id("skeletons"))))),
                pool(1, loot(Items.BROWN_MUSHROOM, count(0, 2), looting(0F, 1F))));
        table("pv:entities/mushroom_spider", pool(1, loot(Items.STRING, count(0, 2), looting(0F, 1F))),
                pool(1, loot(Items.SPIDER_EYE, count(-1, 1), looting(0F, 1F))).when(killedByPlayer()),
                pool(1, loot(Items.BROWN_MUSHROOM, count(0, 2), looting(0F, 1F))));
        unsequenced("pv:entities/pale_creeper", pool(1, loot(Items.COAL, count(0, 1), looting(0F, 1F))),
                pool(1, loot(Items.GUNPOWDER, count(3, 6), looting(0F, 1F))));
        table("pv:entities/pale_spider", cobwebs(), pool(1, loot(Items.SPIDER_EYE).when(randomChance(0.2F))), spiderString());
        table("pv:entities/pale_villager");
        table("pv:entities/pale_wandering_trader");
        table("pv:entities/pale_wolf", pool(1, loot(Items.BONE, count(0, 2), looting(0F, 1F))));
        unsequenced("pv:entities/pale_zombie", pool(1, loot(Items.ROTTEN_FLESH, looting(0F, 1F))).when(lootingChance(0.1F, perLevel(0.1F, 0.05F))),
                zombieKeepings());
        table("pv:entities/player_zombie", pool(1, loot(Items.ROTTEN_FLESH, looting(0F, 1F))));
        table("pv:entities/watchling", pool(1, loot(Items.ENDER_PEARL, count(0, 1), looting(0F, 1F))));
        table("pv:entities/wildfire", "entities/blaze", pool(1, loot(Items.BLAZE_ROD, count(1, 3), looting(0F, 1F))).when(killedByPlayer()),
                pool(1, loot(Items.BLAZE_POWDER, count(0, 1), looting(0F, 1F))).when(killedByPlayer()),
                pool(1, loot(item("pv:living_flame"), count(0, 2), looting(0F, 1F))).when(killedByPlayer()));
        unsequenced("pv:entities/withered_zombie",
                pool(1, loot(Items.ROTTEN_FLESH, looting(0F, 1F))).when(lootingChance(0.1F, perLevel(0.1F, 0.05F))), zombieKeepings());
        table("pv:entities/zombie_chicken", pool(1, loot(Items.FEATHER, count(0, 2), looting(0F, 1F))),
                pool(1, loot(Items.ROTTEN_FLESH, count(0, 1), looting(0F, 1F))));
        table("pv:entities/zombie_wolf", pool(1, loot(Items.ROTTEN_FLESH, count(0, 2), looting(0F, 1F))));
    }

    /** What brushing suspicious sand and gravel finds. */
    private void archaeology() {
        table("archaeology/trail_ruins_common", pool(1, loot(Items.EMERALD, 16, count(1, 8)), loot(Items.GOLD_INGOT, 24, count(1, 4)),
                loot(Items.BRICK, 12, count(1, 16)), loot(Items.WHEAT, 6), loot(Items.WOODEN_SHOVEL, 4), loot(item("pv:gray_clay"), 2),
                loot(Items.LAPIS_LAZULI, 8), loot(item("yellow_dye")), loot(item("orange_dye")), loot(item("red_candle"), 6),
                loot(item("purple_candle")), loot(item("light_blue_stained_glass_pane"), 6), loot(item("blue_stained_glass_pane"), 4),
                loot(item("red_stained_glass_pane")), loot(item("yellow_stained_glass_pane"), 2), loot(item("purple_stained_glass_pane")),
                loot(Items.MANGROVE_HANGING_SIGN), loot(Items.ACACIA_HANGING_SIGN), loot(Items.COAL), loot(Items.DEAD_BUSH), loot(Items.FLOWER_POT),
                loot(Items.STRING), loot(Items.LEAD), loot(Items.SADDLE, 4), loot(Items.DIAMOND, 4), loot(Items.NETHER_WART, 4)));
        table("pv:archaeology/default_gravel_aquatic", "gameplay/fishing/junk", pool(1, loot(Items.OAK_BOAT), loot(Items.FLINT, 250),
                loot(Items.LILY_PAD, 15), loot(Items.LEATHER_BOOTS, 5, damage(0.1F, 0.9F)), loot(Items.LEATHER, 2), loot(Items.BONE_MEAL, 60),
                loot(Items.BONE, 10), loot(Items.STRING, 15), loot(Items.INK_SAC, 10, count(1, 5)),
                loot(Items.POTION, 5, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("water")).orElseThrow())),
                loot(Items.FISHING_ROD, 2, damage(0F, 0.9F)), loot(Items.BOWL, 5), loot(Items.STICK, 10), loot(Items.ROTTEN_FLESH, 8),
                jungleBamboo(), loot(Items.CLAY_BALL, 40), loot(Items.CLAY_BALL, 20, count(1, 8)), loot(Items.EMERALD, 10),
                loot(Items.EMERALD, 10, addCount(1, 5)), loot(Items.RAW_COPPER, 5), loot(Items.COPPER_INGOT, 15), loot(Items.MOSS_BLOCK, 10),
                loot(Items.PRISMARINE_CRYSTALS, count(1, 6)), loot(Items.PRISMARINE_SHARD, count(1, 6)), loot(Items.TRIDENT, damage(0.1F, 0.3F)),
                loot(item("pv:concentrate_of_mining_speed"), 10), loot(item("pv:concentrate_of_mining_fatigue"), 5),
                loot(item("pv:concentrate_of_breath"), 5)));
        table("pv:archaeology/default_gravel_deep_cave", "archaeology/gravel", pool(1, loot(Items.FLINT, 200),
                loot(Items.ECHO_SHARD, 30)
                        .when(inBiomes(HolderSet.direct(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id("deep_dark")))))),
                loot(Items.BONE, 20), loot(Items.GUNPOWDER, 20), loot(Items.STRING, 20), loot(Items.CLAY_BALL, 4),
                loot(Items.CLAY_BALL, 8, count(2, 8)), loot(Items.EMERALD, 5), loot(Items.EMERALD, 10, addCount(1, 5)), loot(Items.REDSTONE, 5),
                loot(Items.REDSTONE, 10, addCount(1, 5)), loot(Items.RAW_GOLD, 15), loot(Items.LAPIS_LAZULI, 15), loot(Items.COAL, 20),
                loot(Items.DIAMOND, 5), loot(Items.GOLDEN_PICKAXE, 5, damage(0.3F, 0.9F)),
                loot(Items.GOLDEN_PICKAXE, 4, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments), damage(0.3F, 0.8F)),
                loot(Items.IRON_PICKAXE, 5, damage(0.3F, 0.9F)), loot(Items.DIAMOND_PICKAXE, 2, damage(0.05F, 0.2F)), minersBundle(),
                loot(Items.BUNDLE, 2, bundle(pool(3, 8, loot(Items.GOLD_INGOT, 4, count(2, 4)), loot(Items.GOLDEN_APPLE),
                        loot(Items.GLOW_BERRIES, 8, count(2, 4)), loot(Items.WHEAT, 6, count(2, 4)), loot(Items.WHEAT_SEEDS, 3, count(3, 4)),
                        loot(Items.COCOA_BEANS, count(1, 4)), loot(Items.MELON_SEEDS, count(1, 4)), loot(Items.DARK_OAK_LOG, 4, count(2, 4)),
                        loot(Items.STICK, count(1, 4)), loot(Items.COAL, 2, count(1, 4))))),
                loot(Items.ENCHANTED_BOOK, 5, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments)), loot(Items.BOOK, 8),
                loot(item("pv:concentrate_of_decay"), 10), loot(item("pv:concentrate_of_darkness"), 5),
                loot(item("pv:concentrate_of_infestation"), 5), loot(Items.EXPERIENCE_BOTTLE, 5)));
        table("pv:archaeology/default_gravel_regular_cave", "archaeology/gravel", pool(1, loot(Items.FLINT, 250),
                loot(Items.RAW_GOLD, 80).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_badlands"))))),
                loot(Items.MINER_POTTERY_SHERD, 3), loot(Items.BRICK, 3), loot(Items.AMETHYST_SHARD, 2), loot(Items.BONE, 20),
                loot(Items.ROTTEN_FLESH, 10), loot(Items.GUNPOWDER, 15), loot(Items.STRING, 20), loot(Items.CLAY_BALL, 20),
                loot(Items.CLAY_BALL, 10, count(1, 8)), loot(Items.EMERALD, 10), loot(Items.EMERALD, 10, addCount(1, 5)), loot(Items.RAW_COPPER, 15),
                loot(Items.RAW_IRON, 10), loot(Items.REDSTONE, 5), loot(Items.COAL, 30), loot(item("pv:copper_pickaxe"), 3, damage(0.1F, 0.3F)),
                loot(item("pv:copper_pickaxe_waxed"), 8, damage(0.3F, 0.9F)), loot(Items.GOLDEN_PICKAXE, 5, damage(0.3F, 0.9F)),
                loot(Items.GOLDEN_PICKAXE, 3, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments), damage(0.3F, 0.8F)),
                loot(Items.IRON_PICKAXE, 2, damage(0.05F, 0.35F)), loot(Items.BUNDLE, bundle(pool(3, 8, loot(Items.TORCH, 3, count(2, 4)),
                        loot(Items.HONEYCOMB, 5, count(2, 4)), loot(Items.OAK_PLANKS, 6, count(3, 4)), loot(Items.IRON_NUGGET, 4, count(1, 4)),
                        loot(Items.IRON_INGOT), loot(Items.STICK), loot(Items.COAL)))),
                loot(Items.ENCHANTED_BOOK, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments)), loot(Items.PAPER, 3),
                loot(Items.BOOK, 2), loot(item("pv:concentrate_of_infestation"), 5), loot(item("pv:concentrate_of_weaving"), 5)));
        table("pv:archaeology/default_gravel_surface", "archaeology/gravel", pool(1, loot(Items.FLINT, 300), loot(Items.FEATHER, 20),
                loot(Items.RAW_GOLD, 40).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_badlands"))))))
                .addAll(surfaceFinds()));
        table("pv:archaeology/default_sand_aquatic", "gameplay/fishing/junk", pool(1, loot(Items.OAK_BOAT), loot(Items.LILY_PAD, 15),
                loot(Items.LEATHER_BOOTS, 5, damage(0.1F, 0.9F)), loot(Items.LEATHER, 2), loot(Items.BONE_MEAL, 80), loot(Items.BONE, 30),
                loot(Items.STRING, 15), loot(Items.INK_SAC, 15, count(1, 5)),
                loot(Items.POTION, 5, SetPotionFunction.setPotion(BuiltInRegistries.POTION.get(id("water")).orElseThrow())),
                loot(Items.FISHING_ROD, 2, damage(0F, 0.9F)), loot(Items.BOWL, 2), loot(Items.STICK, 10), loot(Items.ROTTEN_FLESH, 20),
                loot(Items.SNIFFER_EGG).when(inBiomes(HolderSet.direct(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id("warm_ocean")))))),
                jungleBamboo(), loot(item("pv:brown_clay_ball"), 15), loot(item("pv:brown_clay_ball"), 10, count(1, 8)), loot(Items.CLAY_BALL, 10),
                loot(Items.CLAY_BALL, 10, count(1, 8)), loot(Items.EMERALD, 10), loot(Items.EMERALD, 10, addCount(1, 5)), loot(Items.RAW_COPPER, 5),
                loot(Items.COPPER_INGOT, 15), loot(Items.MOSS_BLOCK, 10), loot(Items.PRISMARINE_CRYSTALS, count(1, 6)),
                loot(Items.PRISMARINE_SHARD, count(1, 6)), loot(Items.TRIDENT, damage(0.1F, 0.3F)), loot(item("pv:concentrate_of_mining_speed"), 10),
                loot(item("pv:concentrate_of_mining_fatigue"), 5), loot(item("pv:concentrate_of_breath"), 5)));
        table("pv:archaeology/default_sand_desert", "archaeology/gravel", pool(1, loot(Items.FEATHER, 6), loot(Items.ACACIA_SAPLING, 20),
                loot(item("short_dry_grass"), 30), loot(item("tall_dry_grass"), 30), loot(Items.DEAD_BUSH, 20),
                loot(Items.RAW_GOLD, 40).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_badlands"))))),
                loot(Items.ARMS_UP_POTTERY_SHERD, 3), loot(Items.EXPLORER_POTTERY_SHERD, 3), loot(Items.BREWER_POTTERY_SHERD, 3),
                loot(Items.BRICK, 15), loot(Items.JUNGLE_LOG, 10), loot(Items.CACTUS, 20), loot(Items.BONE, 20), loot(Items.ROTTEN_FLESH, 10),
                loot(Items.GUNPOWDER, 30), loot(Items.STRING, 20), loot(Items.CLAY_BALL, 20), loot(Items.EMERALD, 30),
                loot(Items.EMERALD, 20, addCount(1, 5)), loot(Items.RAW_GOLD, 15), loot(Items.LAPIS_LAZULI, 15), loot(Items.COAL, 30),
                loot(item("pv:copper_sword_waxed"), 2, damage(0.3F, 0.9F)), loot(item("pv:copper_shovel_waxed"), 4, damage(0.3F, 0.9F)),
                loot(Items.GOLDEN_SHOVEL, 3, damage(0.3F, 0.9F)),
                loot(Items.GOLDEN_PICKAXE, 3, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments), damage(0.3F, 0.8F)),
                loot(Items.GOLDEN_SWORD, 4, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments), damage(0.5F, 0.8F)),
                loot(Items.IRON_SHOVEL, 2, damage(0.05F, 0.35F)), loot(item("brown_bundle"), bundle(pool(3, 8, loot(Items.TERRACOTTA, count(1, 3)),
                        loot(Items.SAND, 2, count(1, 4)), loot(Items.WHEAT), loot(Items.HONEYCOMB, 3, count(2, 4)), loot(Items.GOLD_INGOT),
                        loot(Items.STICK), loot(Items.GOLDEN_APPLE), loot(Items.GOLDEN_CARROT), loot(Items.CARROT),
                        loot(Items.GLISTERING_MELON_SLICE)))), loot(Items.BUNDLE, 2, bundle(pool(4, 6, loot(Items.CACTUS_FLOWER, 4),
                                loot(Items.WHEAT), loot(Items.HONEYCOMB, count(1, 3)), loot(Items.JUNGLE_PLANKS, 6, count(3, 4)),
                                loot(Items.JUNGLE_LOG, 3, count(1, 3)), loot(Items.APPLE, 2), loot(Items.CARROT, 2), loot(Items.BEETROOT),
                                loot(Items.BEETROOT_SEEDS, 2)))),
                loot(Items.ENCHANTED_BOOK, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments)), loot(Items.SUGAR_CANE, 6),
                loot(Items.WHEAT_SEEDS, 3), loot(Items.BEETROOT_SEEDS, 4), loot(Items.PAPER, 3), loot(Items.BOOK, 2),
                loot(Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, 3), loot(item("pv:concentrate_of_slow_fall")),
                loot(item("pv:concentrate_of_slowness"), 2), loot(item("pv:concentrate_of_speed"), 3), loot(item("pv:concentrate_of_health"), 5),
                loot(item("pv:concentrate_of_wind"), 5)));
        table("pv:archaeology/default_sand_surface", "archaeology/gravel", pool(1, loot(Items.STRING, 50), loot(Items.FEATHER, 20),
                loot(Items.RAW_GOLD, 30).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_badlands"))))))
                .addAll(surfaceFinds()));
        table("pv:archaeology/desert_pyramid_common", "archaeology/desert_pyramid", pool(1, loot(Items.ARCHER_POTTERY_SHERD),
                loot(Items.MINER_POTTERY_SHERD), loot(Items.SKULL_POTTERY_SHERD), loot(Items.GOLD_INGOT), loot(Items.GOLD_INGOT),
                loot(Items.COPPER_INGOT), loot(Items.EMERALD), loot(Items.TNT), loot(Items.GUNPOWDER), loot(Items.GUNPOWDER), loot(Items.HONEYCOMB)));
        table("pv:archaeology/desert_pyramid_rare", "archaeology/desert_pyramid",
                pool(1, loot(Items.PRIZE_POTTERY_SHERD), loot(Items.DIAMOND), loot(Items.TNT), loot(Items.GUNPOWDER)));
        table("pv:archaeology/trail_ruins_cold_common", "archaeology/trail_ruins_common", pool(1, loot(Items.EMERALD, 2), loot(Items.WHEAT, 2),
                loot(item("pv:gray_clay"), 2), loot(Items.BRICK, 2), loot(Items.IRON_INGOT, 2), loot(Items.GOLD_INGOT, 2),
                loot(item("red_candle"), 2), loot(Items.CANDLE, 2), loot(Items.GLASS_BOTTLE), loot(Items.SPRUCE_HANGING_SIGN),
                loot(Items.SPRUCE_HANGING_SIGN), loot(Items.OAK_HANGING_SIGN), loot(Items.GOLD_NUGGET), loot(Items.COAL), loot(Items.FLOWER_POT),
                loot(Items.STRING), loot(Items.SADDLE), loot(Items.LEAD)));
        table("pv:archaeology/trail_ruins_cold_rare", "archaeology/trail_ruins_rare", pool(1, loot(Items.BURN_POTTERY_SHERD),
                loot(Items.DANGER_POTTERY_SHERD), loot(Items.FRIEND_POTTERY_SHERD), loot(Items.HEART_POTTERY_SHERD),
                loot(Items.HEARTBREAK_POTTERY_SHERD), loot(Items.HOWL_POTTERY_SHERD), loot(Items.SHEAF_POTTERY_SHERD),
                loot(Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE), loot(Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE),
                loot(Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE), loot(Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE), loot(Items.MUSIC_DISC_RELIC),
                loot(Items.DIAMOND)));
        table("pv:archaeology/trial_tower", "archaeology/trail_ruins_common", pool(1,
                loot(Items.GOLDEN_PICKAXE, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(1, 15)), damage(0.1F, 0.6F)),
                loot(Items.GOLDEN_PICKAXE, damage(0.2F, 0.8F)),
                loot(Items.GOLDEN_AXE, EnchantWithLevelsFunction.enchantWithLevels(enchantments, between(1, 15)), damage(0.1F, 0.6F)),
                loot(Items.GOLDEN_AXE, damage(0.2F, 0.8F)), loot(Items.EMERALD), loot(Items.HONEY_BOTTLE), loot(Items.HONEYCOMB, 2),
                loot(Items.COPPER_INGOT, 5), loot(Items.IRON_INGOT, 3), loot(Items.IRON_CHAIN, 2), loot(Items.GOLD_INGOT, 2),
                loot(item("red_candle"), 2), loot(Items.EXPERIENCE_BOTTLE), loot(Items.LADDER), loot(Items.GOLD_NUGGET), loot(Items.COAL),
                loot(Items.STRING), loot(Items.LEAD), loot(Items.BEETROOT_SEEDS)));
        table("pv:archaeology/village_plains", "archaeology/trail_ruins_common", pool(1, loot(Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE),
                loot(Items.FRIEND_POTTERY_SHERD), loot(Items.HEART_POTTERY_SHERD), loot(Items.HEARTBREAK_POTTERY_SHERD), loot(Items.EMERALD, 4),
                loot(Items.WHEAT, 2), loot(Items.IRON_INGOT, 2), loot(Items.SPRUCE_HANGING_SIGN), loot(Items.OAK_HANGING_SIGN), loot(Items.OAK_LOG),
                loot(item("white_carpet")), loot(item("yellow_carpet")), loot(Items.FLOWER_POT), loot(Items.STRING), loot(Items.SADDLE),
                loot(Items.LEAD)));
    }

    /** What shearing gives. */
    private void shearing() {
        table("shearing/sheep/black", pool(2, 7, loot(item("black_wool"))));
        table("shearing/sheep/blue", pool(2, 7, loot(item("blue_wool"))));
        table("shearing/sheep/brown", pool(2, 7, loot(item("brown_wool"))));
        table("shearing/sheep/cyan", pool(2, 7, loot(item("cyan_wool"))));
        table("shearing/sheep/gray", pool(2, 7, loot(item("gray_wool"))));
        table("shearing/sheep/green", pool(2, 7, loot(item("green_wool"))));
        table("shearing/sheep/light_blue", pool(2, 7, loot(item("light_blue_wool"))));
        table("shearing/sheep/light_gray", pool(2, 7, loot(item("light_gray_wool"))));
        table("shearing/sheep/lime", pool(2, 7, loot(item("lime_wool"))));
        table("shearing/sheep/magenta", pool(2, 7, loot(item("magenta_wool"))));
        table("shearing/sheep/orange", pool(2, 7, loot(item("orange_wool"))));
        table("shearing/sheep/pink", pool(2, 7, loot(item("pink_wool"))));
        table("shearing/sheep/purple", pool(2, 7, loot(item("purple_wool"))));
        table("shearing/sheep/red", pool(2, 7, loot(item("red_wool"))));
        table("shearing/sheep/white", pool(2, 7, loot(item("white_wool"))));
        table("shearing/sheep/yellow", pool(2, 7, loot(item("yellow_wool"))));
    }

    /** String; or, when a frog killed the spider, a concentrate of leaping. */
    private LootPool.Builder spiderString() {
        return pool(1, loot(Items.STRING, count(0, 2), looting(0F, 1F))
                .when(InvertedLootItemCondition.invert(DamageSourceCondition.hasDamageSource(DamageSourcePredicate.Builder.damageType()
                        .source(EntityPredicate.Builder.entity().of(entityTypes, EntityTypes.FROG))))), loot(item("pv:concentrate_of_leaping"),
                                count(1))
                                .when(DamageSourceCondition.hasDamageSource(DamageSourcePredicate.Builder.damageType()
                                        .source(EntityPredicate.Builder.entity().of(entityTypes, EntityTypes.FROG)))));
    }

    /** Cobwebs, from a grown spider. */
    private LootPool.Builder cobwebs() {
        return pool(1, loot(Items.COBWEB, count(0, 2)))
                .when(LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setIsBaby(false))));
    }

    /** What a zombie of the mod's carried, now and then, to the player who kills it. */
    private LootPool.Builder zombieKeepings() {
        return pool(0, 1, loot(Items.COAL), loot(Items.COAL), loot(Items.IRON_INGOT), loot(Items.BUNDLE), loot(Items.TUFF, count(2, 8)),
                loot(Items.OAK_LOG, count(1, 3)))
                .when(AllOfCondition.allOf(killedByPlayer(), lootingChance(0.08F, perLevel(0.12F, 0.01F))));
    }

    /** A miner's bundle: torches, planks, iron and coal. */
    private UniformContainerBase.Builder<?> minersBundle() {
        return loot(Items.BUNDLE, 2, bundle(pool(3, 8, loot(Items.TORCH, 3, count(2, 4)), loot(Items.REDSTONE_TORCH, 5, count(2, 4)),
                loot(Items.OAK_PLANKS, 6, count(3, 4)), loot(Items.IRON_NUGGET, 4, count(1, 4)), loot(Items.IRON_INGOT), loot(Items.STICK),
                loot(Items.COAL))));
    }

    /** A farmer's bundle: seeds, wheat, honeycomb, planks and copper. */
    private UniformContainerBase.Builder<?> farmersBundle() {
        return loot(item("brown_bundle"), bundle(pool(3, 8, loot(Items.WHEAT_SEEDS, count(1, 3)),
                loot(Items.LEAF_LITTER, count(1, 3).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_forest")))))),
                loot(Items.WHEAT, 4), loot(Items.HONEYCOMB, 5, count(2, 4)), loot(Items.OAK_PLANKS, 6, count(3, 4)),
                loot(Items.COPPER_NUGGET, 4, count(1, 4)), loot(Items.COPPER_INGOT), loot(Items.STICK), loot(Items.CANDLE))));
    }

    /** A forager's bundle: what the biome offers (snowballs, petals, leaf litter) and food. */
    private UniformContainerBase.Builder<?> foragersBundle() {
        return loot(Items.BUNDLE, 2, bundle(pool(4, 6,
                loot(Items.SNOWBALL, 4, count(2, 5)).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("spawns_snow_foxes"))))),
                loot(Items.PINK_PETALS, 4, count(2, 6)).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_mountain"))))),
                loot(Items.LEAF_LITTER, 3, count(1, 3).when(inBiomes(biomes.getOrThrow(TagKey.create(Registries.BIOME, id("is_forest")))))),
                loot(Items.WHEAT), loot(Items.HONEYCOMB, count(1, 3)), loot(Items.OAK_PLANKS, 6, count(3, 4)), loot(Items.OAK_LOG, 3, count(1, 3)),
                loot(Items.STICK, 2), loot(Items.APPLE, 2), loot(Items.COAL, 2), loot(Items.CARROT, 2), loot(Items.BEETROOT),
                loot(Items.BEETROOT_SEEDS, 2))));
    }

    /** Bamboo, in the jungles. */
    private UniformContainerBase.Builder<?> jungleBamboo() {
        return loot(Items.BAMBOO, 10)
                .when(inBiomes(HolderSet.direct(biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id("jungle"))),
                        biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id("sparse_jungle"))),
                        biomes.getOrThrow(ResourceKey.create(Registries.BIOME, id("bamboo_jungle"))))));
    }

    /** What brushing finds near the surface, after the few finds that set gravel and sand apart. */
    private List<UniformContainerBase.Builder<?>> surfaceFinds() {
        return List.of(loot(Items.ARMS_UP_POTTERY_SHERD, 3), loot(Items.EXPLORER_POTTERY_SHERD, 3), loot(Items.BREWER_POTTERY_SHERD, 3),
                loot(Items.BRICK, 15), loot(Items.OAK_LOG, 10), loot(Items.BROWN_MUSHROOM, 5), loot(Items.BONE, 20), loot(Items.ROTTEN_FLESH, 10),
                loot(Items.GUNPOWDER, 10), loot(Items.STRING, 20), loot(item("pv:brown_clay_ball"), 30),
                loot(item("pv:brown_clay_ball"), 10, count(1, 8)), loot(Items.CLAY_BALL, 20), loot(Items.CLAY_BALL, 10, count(1, 8)),
                loot(Items.EMERALD, 30), loot(Items.EMERALD, 20, addCount(1, 5)), loot(Items.RAW_COPPER, 15), loot(Items.IRON_NUGGET, 2),
                loot(Items.RAW_IRON, 3), loot(Items.COAL, 30), loot(Items.CROSSBOW, 3, damage(0.1F, 0.3F)),
                loot(item("pv:copper_pickaxe_waxed"), 2, damage(0.3F, 0.9F)), loot(item("pv:copper_pickaxe_waxed"), 4, damage(0.3F, 0.9F)),
                loot(Items.GOLDEN_PICKAXE, damage(0.3F, 0.9F)),
                loot(Items.GOLDEN_PICKAXE, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments), damage(0.3F, 0.8F)),
                loot(Items.GOLDEN_SHOVEL, 3, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments), damage(0.5F, 0.8F)),
                loot(Items.IRON_SHOVEL, 2, damage(0.05F, 0.35F)), farmersBundle(), foragersBundle(),
                loot(Items.ENCHANTED_BOOK, EnchantRandomlyFunction.randomApplicableEnchantment(enchantments)), loot(Items.SUGAR_CANE, 6),
                loot(Items.WHEAT_SEEDS, 4), loot(Items.BEETROOT_SEEDS, 4), loot(Items.PAPER, 3), loot(Items.BOOK, 2),
                loot(item("pv:concentrate_of_slow_fall")), loot(item("pv:concentrate_of_slowness"), 2), loot(item("pv:concentrate_of_speed"), 5));
    }

    /** A table whose random sequence is its own id. */
    private void table(String id, LootPool.Builder... pools) {
        table(id, id, pools);
    }

    /** A table drawing on another table's random sequence. */
    private void table(String id, String sequence, LootPool.Builder... pools) {
        output.accept(ResourceKey.create(Registries.LOOT_TABLE, id(id)), withPools(pools).setRandomSequence(id(sequence)));
    }

    /** A table with no random sequence: it draws on the level's random. */
    private void unsequenced(String id, LootPool.Builder... pools) {
        output.accept(ResourceKey.create(Registries.LOOT_TABLE, id(id)), withPools(pools));
    }

    private static LootTable.Builder withPools(LootPool.Builder... pools) {
        LootTable.Builder table = LootTable.lootTable();
        for (LootPool.Builder pool : pools) {
            table.withPool(pool);
        }
        return table;
    }

    /** A pool rolled this many times. */
    private static LootPool.Builder pool(int rolls, LootPoolEntryContainer.Builder<?>... entries) {
        return rolled(exactly(rolls), entries);
    }

    /** A pool rolled from min to max times. */
    private static LootPool.Builder pool(int min, int max, LootPoolEntryContainer.Builder<?>... entries) {
        return rolled(between(min, max), entries);
    }

    private static LootPool.Builder rolled(Holder<ContextIntProvider> rolls, LootPoolEntryContainer.Builder<?>... entries) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(rolls);
        for (LootPoolEntryContainer.Builder<?> entry : entries) {
            pool.add(entry);
        }
        return pool;
    }

    /** An item, weight 1, the functions applied in order. */
    private static UniformContainerBase.Builder<?> loot(ItemLike item, LootItemFunction.Builder... functions) {
        return loot(item, 1, functions);
    }

    /** An item of this weight in its pool, the functions applied in order. */
    private static UniformContainerBase.Builder<?> loot(ItemLike item, int weight, LootItemFunction.Builder... functions) {
        UniformContainerBase.Builder<?> entry = LootItem.lootTableItem(item).setWeight(weight);
        for (LootItemFunction.Builder function : functions) {
            entry.apply(function);
        }
        return entry;
    }

    private static LootItemConditionalFunction.Builder<?> count(int count) {
        return SetItemCountFunction.setCount(exactly(count));
    }

    private static LootItemConditionalFunction.Builder<?> count(int min, int max) {
        return SetItemCountFunction.setCount(between(min, max));
    }

    /** From min to max more. */
    private static LootItemConditionalFunction.Builder<?> addCount(int min, int max) {
        return SetItemCountFunction.setCount(between(min, max), true);
    }

    /** Damaged to between min and max of the item's durability left. */
    private static LootItemConditionalFunction.Builder<?> damage(float min, float max) {
        return SetItemDamageFunction.setDamage(ContextFloatProviders.between(min, max));
    }

    /** From min to max more per level of looting. */
    private LootItemConditionalFunction.Builder<?> looting(float min, float max) {
        return EnchantedCountIncreaseFunction.lootingMultiplier(enchantments, ContextFloatProviders.between(min, max));
    }

    /** Cooked when the mob burns or its killer's weapon smelts loot, as vanilla's drops are. */
    private LootItemConditionalFunction.Builder<?> smelted() {
        return SmeltItemFunction.smelted().when(AnyOfCondition.anyOf(
                LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.THIS,
                        EntityPredicate.Builder.entity().flags(EntityFlagsPredicate.Builder.flags().setOnFire(true))),
                LootItemEntityPropertyCondition.hasProperties(LootContext.EntityTarget.DIRECT_ATTACKER, EntityPredicate.Builder.entity()
                        .equipment(EntityEquipmentPredicate.Builder.equipment().mainhand(ItemPredicate.Builder.item()
                                .withComponents(enchantedWith(enchantments.getOrThrow(EnchantmentTags.SMELTS_LOOT))))))));
    }

    /** A bundle filled from these pools. */
    private static LootItemConditionalFunction.Builder<?> bundle(LootPool.Builder... pools) {
        return SetContainerContents.setContents(ContainerComponentManipulators.BUNDLE_CONTENTS)
                .withEntry(NestedLootTable.inlineLootTable(withPools(pools).build()));
    }

    /** Everything another table gives. */
    private UniformContainerBase.Builder<?> nested(String table) {
        return NestedLootTable.lootTableReference(lootTables.getOrThrow(ResourceKey.create(Registries.LOOT_TABLE, id(table))));
    }

    /** A chance that looting changes: unenchanted without it, enchanted (by level) with it. */
    private LootItemCondition.Builder lootingChance(float unenchanted, LevelBasedValue enchanted) {
        Holder<Enchantment> looting = enchantments.getOrThrow(Enchantments.LOOTING);
        return () -> new LootItemRandomChanceWithEnchantedBonusCondition(unenchanted, enchanted, looting);
    }

    /** Where the loot is made lies in one of these biomes. */
    private static LootItemCondition.Builder inBiomes(HolderSet<Biome> biomes) {
        return LocationCheck.checkLocation(LocationPredicate.Builder.location().setBiomes(biomes));
    }

    private static Holder<Attribute> attribute(String id) {
        return BuiltInRegistries.ATTRIBUTE.get(id(id)).orElseThrow();
    }

    /** Items carrying one of these enchantments. */
    private static DataComponentMatchers enchantedWith(HolderSet<Enchantment> set) {
        return DataComponentMatchers.Builder.components().partial(DataComponentPredicates.ENCHANTMENTS,
                EnchantmentsPredicate.enchantments(List.of(new EnchantmentPredicate(Optional.of(set), MinMaxBounds.Ints.ANY)))).build();
    }
}
