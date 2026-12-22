package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.block;
import static frootloops.versus.datagen.VersusRecipes.item;

import frootloops.versus.mod.environment.blocks.trees.TreeBlock;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricBlockLootSubProvider;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.advancements.predicates.EnchantmentPredicate;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.predicates.DataComponentPredicates;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.IntLimit;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.AlternativesEntry;
import net.minecraft.world.level.storage.loot.entries.EntryGroup;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay;
import net.minecraft.world.level.storage.loot.functions.LimitCount;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * What the mod's blocks drop, and vanilla's it changes. Ids as in VersusRecipes; a tool is an item, several items or a
 * tag ("#hoes"). Every table draws from its own random sequence, as vanilla's do.
 */
public class VersusBlockLoot extends FabricBlockLootSubProvider {

    public VersusBlockLoot(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Players Versus block loot";
    }

    @Override
    public void generate() {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block instanceof TreeBlock tree) table("pv:" + BuiltInRegistries.BLOCK.getKey(tree).getPath(), createSingleItemTable(tree.log()));
        }
        table("pv:cypress_leaves", createLeavesDrops(block("pv:cypress_leaves"), Blocks.SPRUCE_SAPLING, NORMAL_LEAVES_SAPLING_CHANCES));
        // Itself (or another block) if it survives the explosion
        for (String id : List.of("pv:brown_clay_brick_stairs", "pv:brown_mud_brick_stairs", "pv:creeper_spore_blossom", "pv:cut_lapis",
                "pv:cut_lapis_stairs", "pv:dripstone_brick_stairs", "pv:dripstone_brick_wall", "pv:dripstone_bricks", "pv:dripstone_pillar",
                "pv:dripstone_stairs", "pv:dripstone_wall", "pv:polished_dripstone", "pv:polished_stone", "pv:polished_stone_stairs",
                "pv:terracotta_brick_stairs")) {
            table(id, createSingleItemTable(block(id)));
        }
        table("cracked_polished_blackstone_bricks", createSingleItemTable(item("polished_blackstone_bricks")));
        table("mud_brick_stairs", createSingleItemTable(item("pv:brown_clay_brick_stairs")));
        // The same, the condition on the entry rather than the pool
        for (String id : List.of("pv:brown_clay_brick_wall", "pv:brown_clay_bricks", "pv:brown_mud_bricks", "pv:chiseled_terracotta",
                "pv:terracotta_brick_wall", "pv:terracotta_bricks")) {
            table(id, one(LootItem.lootTableItem(item(id)).when(ExplosionCondition.survivesExplosion())));
        }
        table("mud_brick_wall", one(LootItem.lootTableItem(item("pv:brown_clay_brick_wall")).when(ExplosionCondition.survivesExplosion())));
        table("mud_bricks", one(LootItem.lootTableItem(item("pv:brown_clay_bricks")).when(ExplosionCondition.survivesExplosion())));

        // Slabs: two from a double one
        for (String id : List.of("pv:brown_clay_brick_slab", "pv:brown_mud_brick_slab", "pv:cut_lapis_slab", "pv:dripstone_brick_slab",
                "pv:dripstone_slab", "pv:terracotta_brick_slab")) {
            table(id, createSlabItemTable(block(id)));
        }
        table("pv:polished_stone_slab", slab("pv:polished_stone", "pv:polished_stone_slab"));
        table("mud_brick_slab", slab("pv:brown_clay_brick_slab", "pv:brown_clay_brick_slab"));

        // Silk touch, or something else
        table("pv:extinguished_torch", silkOr("pv:extinguished_torch", survives("stick")));
        table("pv:extinguished_wall_torch", silkOr("pv:extinguished_torch", survives("stick")));
        table("pv:smoldering_torch", silkOr("pv:smoldering_torch", survives("torch")));
        table("pv:smoldering_wall_torch", silkOr("pv:smoldering_torch", survives("torch")));
        table("campfire", silkOr("campfire", survives("coal").apply(count(2))));
        table("lapis_ore", silkOr("lapis_ore", ore("lapis_lazuli", 1, 3)));
        table("deepslate_lapis_ore", silkOr("deepslate_lapis_ore", ore("lapis_lazuli", 1, 3)));
        table("nether_gold_ore", silkOr("nether_gold_ore", ore("gold_nugget", 2, 1)));
        table("ender_chest", one(alternatives(LootItem.lootTableItem(item("ender_chest")).when(tool("#pickaxes")),
                LootItem.lootTableItem(item("obsidian")).apply(count(8)).apply(ApplyExplosionDecay.explosionDecay()))));
        table("melon", one(alternatives(LootItem.lootTableItem(item("melon")).when(anyEnchantment()),
                LootItem.lootTableItem(item("melon_slice")).apply(count(2, 4)).apply(ApplyBonusCount.addUniformBonusCount(fortune()))
                        .apply(LimitCount.limitCount(IntLimit.upperBound(4))).apply(ApplyExplosionDecay.explosionDecay()))));
        table("sculk_catalyst", one(alternatives(LootItem.lootTableItem(item("sculk_catalyst")).when(anyEnchantment()),
                LootItem.lootTableItem(item("echo_shard")).apply(ApplyExplosionDecay.explosionDecay())).apply(count(0, 1))));

        // Clay and mud: themselves with a shovel better than wood or silk touch, otherwise nine balls
        soil("clay", "pv:gray_clay", "clay_ball");
        soil("mud", "pv:gray_mud", "clay_ball");
        soil("packed_mud", "pv:brown_clay", "pv:brown_clay_ball");
        soil("pv:gray_clay", "pv:gray_clay", "clay_ball");
        soil("pv:gray_mud", "pv:gray_mud", "clay_ball");
        soil("pv:brown_clay", "pv:brown_clay", "pv:brown_clay_ball");
        soil("pv:brown_mud", "pv:brown_mud", "pv:brown_clay_ball");

        // Stone: itself with silk touch or a pickaxe better than wood and without fortune, otherwise cobblestone, and with
        // fortune or no pickaxe a mineral too
        stone("andesite", "clay_ball");
        stone("diorite", "quartz");
        stone("dripstone_block", "pointed_dripstone");

        // Plants
        for (String id : List.of("crimson_roots", "nether_sprouts", "warped_roots")) {
            table(id, LootTable.lootTable().withPool(pool().when(tool("pv:copper_hoe", "shears", "wooden_hoe", "golden_hoe", "iron_hoe",
                    "stone_hoe", "diamond_hoe", "netherite_hoe")).add(LootItem.lootTableItem(item(id)))));
        }
        table("seagrass", LootTable.lootTable().withPool(pool().when(tool("shears")).add(LootItem.lootTableItem(item("seagrass"))))
                .withPool(pool().when(tool("#hoes")).add(LootItem.lootTableItem(item("seagrass")))));
        table("tall_seagrass", LootTable.lootTable()
                .withPool(pool().when(tool("shears")).add(LootItem.lootTableItem(item("seagrass")).apply(count(2))))
                .withPool(pool().when(tool("#hoes")).add(LootItem.lootTableItem(item("seagrass")).apply(count(2)))));
        grass("short_grass", "short_grass", 1, 0.08F, 0.03F);
        grass("tall_grass", "short_grass", 2, 0.12F, 0.05F);
        grass("pv:wheat_grass", "pv:wheat_grass", 1, 1.0F, 0.6F);
        table("pv:wild_wheat", one(alternatives(LootItem.lootTableItem(item("pv:wild_wheat")).when(tool("shears")),
                LootItem.lootTableItem(item("pv:wild_wheat")).when(AllOfCondition.allOf(tool("#hoes"), silkTouch(MinMaxBounds.Ints.atLeast(1)))),
                EntryGroup.list(LootItem.lootTableItem(item("wheat")),
                        LootItem.lootTableItem(item("wheat_seeds")).setWeight(2).apply(count(2, 3)),
                        LootItem.lootTableItem(item("wheat_seeds")).setWeight(4).apply(count(1, 2))))));
        table("pv:clovers", LootTable.lootTable()
                .withPool(pool().when(AnyOfCondition.anyOf(tool("shears"), silkTouch(MinMaxBounds.Ints.atLeast(1))))
                        .add(LootItem.lootTableItem(item("pv:clovers"))))
                .withPool(pool().setBonusRolls(ContextFloatProviders.exactly(1))
                        .when(InvertedLootItemCondition.invert(AnyOfCondition.anyOf(tool("shears"), silkTouch(MinMaxBounds.Ints.atLeast(1)))))
                        .add(LootItem.lootTableItem(item("pv:four_leaf_clover")).when(LootItemRandomChanceCondition.randomChance(0.004F)))));
        table("leaf_litter", LootTable.lootTable().withPool(pool()
                .when(AnyOfCondition.anyOf(tool("#hoes"), tool("shears"), silkTouch(MinMaxBounds.Ints.atLeast(1))))
                .add(byState(LootItem.lootTableItem(item("leaf_litter")), "leaf_litter", "segment_amount", 1, 4))));
        table("pv:fallen_leaves", one(byState(LootItem.lootTableItem(item("pv:fallen_leaves")), "pv:fallen_leaves", "segment_amount", 1, 4)));
        table("pv:pale_shroom", one(byState(LootItem.lootTableItem(item("pv:pale_shroom")), "pv:pale_shroom", "mushrooms", 2, 3)));
        table("pv:red_mushrooms", one(byState(LootItem.lootTableItem(item("red_mushroom")), "pv:red_mushrooms", "mushrooms", 2, 3)));
        table("pv:brown_mushrooms", one(alternatives(
                LootItem.lootTableItem(item("pv:brown_mushroom_cluster")).when(state("pv:brown_mushrooms", "mushrooms", "3"))
                        .apply(ApplyExplosionDecay.explosionDecay()),
                byState(LootItem.lootTableItem(item("brown_mushroom")), "pv:brown_mushrooms", "mushrooms", 2, 2))));
        table("snow", LootTable.lootTable().withPool(pool()
                .when(AnyOfCondition.anyOf(tool("#shovels"), tool("snowball"), silkTouch(MinMaxBounds.Ints.exactly(1))))
                .add(AlternativesEntry.alternatives(List.of(1, 2, 3, 4, 5, 6, 7, 8), layers -> {
                    LootPoolEntryContainer.Builder<?> snowballs = LootItem.lootTableItem(item("snowball"));
                    if (layers < 8) snowballs = snowballs.when(state("snow", "layers", String.valueOf(layers)));
                    return layers > 1 ? snowballs.apply(count(layers)) : snowballs;
                }))));
        table("snow_block", one(alternatives(LootItem.lootTableItem(item("snow_block")).when(anyEnchantment()),
                LootItem.lootTableItem(item("snow_block")).when(tool("pv:copper_shovel")),
                LootItem.lootTableItem(item("snow_block")).when(MatchTool.toolMatches(ItemPredicate.Builder.item())),
                LootItem.lootTableItem(item("snowball")).apply(count(4)).apply(ApplyExplosionDecay.explosionDecay()))));

        // Crops
        table("wheat", LootTable.lootTable()
                .withPool(pool().add(LootItem.lootTableItem(item("wheat_seeds")).when(AllOfCondition.allOf(
                        LootItemRandomChanceCondition.randomChance(0.33F), InvertedLootItemCondition.invert(state("wheat", "age", "0"))))))
                .withPool(pool().add(LootItem.lootTableItem(item("wheat_seeds"))
                        .when(AnyOfCondition.anyOf(state("wheat", "age", "5"), state("wheat", "age", "6")))
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(fortune(), 0.5714286F, 2))))
                .withPool(pool().when(state("wheat", "age", "7"))
                        .add(LootItem.lootTableItem(item("wheat")).apply(ApplyBonusCount.addBonusBinomialDistributionCount(fortune(), 0.5714286F, 2))))
                .apply(ApplyExplosionDecay.explosionDecay()));
        LootTable.Builder netherWart = wart("nether_wart", "nether_wart", "nether_wart", 1);
        table("nether_wart", netherWart.withPool(pool().when(LootItemRandomChanceCondition.randomChance(0.2F))
                .add(LootItem.lootTableItem(item("nether_wart")).when(state("nether_wart", "age", "3")))
                .apply(ApplyExplosionDecay.explosionDecay())));
        table("pv:corrupted_wart", wart("pv:corrupted_wart", "fermented_spider_eye", "pv:corrupted_wart", 0));
        table("pv:withered_wart", wart("pv:withered_wart", "pv:concentrate_of_decay", "pv:corrupted_wart", 0));
    }

    /** The table for the block with this id, drawing from its own random sequence. */
    private void table(String id, LootTable.Builder table) {
        Block block = block(id);
        ResourceKey<LootTable> key = block.getLootTable().orElseThrow();
        add(block, table.setRandomSequence(key.identifier()));
    }

    private void soil(String id, String itself, String ball) {
        table(id, one(alternatives(LootItem.lootTableItem(item(itself)).when(AnyOfCondition.anyOf(
                        AllOfCondition.allOf(tool("#shovels"), InvertedLootItemCondition.invert(tool("wooden_shovel"))),
                        silkTouch(MinMaxBounds.Ints.exactly(1)))),
                LootItem.lootTableItem(item(ball)).apply(count(9)).apply(ApplyExplosionDecay.explosionDecay()))));
    }

    private void stone(String id, String mineral) {
        // Without silk touch, and with a wooden pickaxe, fortune or no pickaxe at all
        LootItemCondition.Builder broken = AllOfCondition.allOf(InvertedLootItemCondition.invert(enchanted(Enchantments.SILK_TOUCH, MinMaxBounds.Ints.ANY)),
                AnyOfCondition.anyOf(tool("wooden_pickaxe"), enchanted(Enchantments.FORTUNE, MinMaxBounds.Ints.ANY),
                        InvertedLootItemCondition.invert(tool("#pickaxes"))));
        LootItemCondition.Builder mined = AllOfCondition.allOf(InvertedLootItemCondition.invert(enchanted(Enchantments.SILK_TOUCH, MinMaxBounds.Ints.ANY)),
                AnyOfCondition.anyOf(enchanted(Enchantments.FORTUNE, MinMaxBounds.Ints.ANY), InvertedLootItemCondition.invert(tool("#pickaxes"))));
        table(id, LootTable.lootTable()
                .withPool(pool().add(LootItem.lootTableItem(item(id)).when(InvertedLootItemCondition.invert(broken))))
                .withPool(pool().when(broken).add(LootItem.lootTableItem(item("cobblestone"))))
                .withPool(pool().when(mined).add(LootItem.lootTableItem(item(mineral)).apply(ApplyBonusCount.addOreBonusCount(fortune())))));
    }

    /** Itself with shears, or with a hoe and silk touch; seeds with a hoe and some luck, or with more luck. */
    private void grass(String id, String drop, int count, float withHoe, float otherwise) {
        LootPoolEntryContainer.Builder<?> sheared = LootItem.lootTableItem(item(drop)).when(tool("shears"));
        LootPoolEntryContainer.Builder<?> hoed = LootItem.lootTableItem(item(drop))
                .when(AllOfCondition.allOf(tool("#hoes"), silkTouch(MinMaxBounds.Ints.atLeast(1))));
        if (count > 1) {
            sheared = sheared.apply(count(count));
            hoed = hoed.apply(count(count));
        }
        table(id, one(alternatives(sheared, hoed,
                LootItem.lootTableItem(item("wheat_seeds")).when(AllOfCondition.allOf(tool("#hoes"), LootItemRandomChanceCondition.randomChance(withHoe)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune(), 2)),
                LootItem.lootTableItem(item("wheat_seeds")).when(LootItemRandomChanceCondition.randomChance(otherwise)))));
    }

    /** One to two (or none to two) when ripe, more with fortune, gone in an explosion. */
    private LootTable.Builder wart(String id, String drop, String fortuneBlock, int least) {
        return LootTable.lootTable().withPool(pool().add(LootItem.lootTableItem(item(drop)).when(state(id, "age", "3")).apply(count(least, 2))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune()).when(state(fortuneBlock, "age", "3"))))
                .apply(ApplyExplosionDecay.explosionDecay()));
    }

    private LootTable.Builder slab(String drop, String doubleSlab) {
        return one(LootItem.lootTableItem(item(drop)).apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(2))
                .when(state(doubleSlab, "type", "double"))).apply(ApplyExplosionDecay.explosionDecay()));
    }

    private LootTable.Builder silkOr(String itself, LootPoolEntryContainer.Builder<?> otherwise) {
        return one(alternatives(LootItem.lootTableItem(item(itself)).when(silkTouch(MinMaxBounds.Ints.atLeast(1))), otherwise));
    }

    private LootPoolEntryContainer.Builder<?> survives(String drop) {
        return LootItem.lootTableItem(item(drop)).when(ExplosionCondition.survivesExplosion());
    }

    private LootPoolEntryContainer.Builder<?> ore(String drop, int least, int most) {
        return LootItem.lootTableItem(item(drop)).apply(count(least, most)).apply(ApplyBonusCount.addOreBonusCount(fortune()))
                .apply(ApplyExplosionDecay.explosionDecay());
    }

    /** As many as the block's property says, from first to last; one otherwise. */
    private LootPoolEntryContainer.Builder<?> byState(LootPoolEntryContainer.Builder<?> entry, String block, String property, int first, int last) {
        for (int n = first; n <= last; n++) entry = entry.apply(SetItemCountFunction.setCount(ContextIntProviders.exactly(n)).when(state(block, property, String.valueOf(n))));
        return entry.apply(ApplyExplosionDecay.explosionDecay());
    }

    private static LootTable.Builder one(LootPoolEntryContainer.Builder<?> entry) {
        return LootTable.lootTable().withPool(pool().add(entry));
    }

    private static LootPool.Builder pool() {
        return LootPool.lootPool().setRolls(ContextIntProviders.exactly(1));
    }

    private static AlternativesEntry.Builder alternatives(LootPoolEntryContainer.Builder<?>... children) {
        return AlternativesEntry.alternatives(children);
    }

    private static LootItemFunction.Builder count(int count) {
        return SetItemCountFunction.setCount(ContextIntProviders.exactly(count));
    }

    private static LootItemFunction.Builder count(int least, int most) {
        return SetItemCountFunction.setCount(ContextIntProviders.between(least, most));
    }

    private LootItemCondition.Builder tool(String... items) {
        if (items.length == 1 && items[0].startsWith("#")) {
            return MatchTool.toolMatches(ItemPredicate.Builder.item().of(this.items, TagKey.create(Registries.ITEM, VersusRecipes.id(items[0].substring(1)))));
        }
        Item[] tools = new Item[items.length];
        for (int i = 0; i < items.length; i++) tools[i] = item(items[i]);
        return MatchTool.toolMatches(ItemPredicate.Builder.item().of(this.items, tools));
    }

    private LootItemCondition.Builder silkTouch(MinMaxBounds.Ints levels) {
        return enchanted(Enchantments.SILK_TOUCH, levels);
    }

    private LootItemCondition.Builder enchanted(ResourceKey<Enchantment> enchantment, MinMaxBounds.Ints levels) {
        return enchanted(new EnchantmentPredicate(this.enchantments.getOrThrow(enchantment), levels));
    }

    /** Any enchantment at all. */
    private LootItemCondition.Builder anyEnchantment() {
        return enchanted(new EnchantmentPredicate(Optional.empty(), MinMaxBounds.Ints.atLeast(1)));
    }

    private static LootItemCondition.Builder enchanted(EnchantmentPredicate enchantment) {
        return MatchTool.toolMatches(ItemPredicate.Builder.item().withComponents(DataComponentMatchers.Builder.components()
                .partial(DataComponentPredicates.ENCHANTMENTS, EnchantmentsPredicate.enchantments(List.of(enchantment))).build()));
    }

    private LootItemCondition.Builder state(String block, String property, String value) {
        Block state = block(block);
        return MatchBlock.blockMatches(this.blocks, state,
                StatePropertiesPredicate.Builder.properties().hasProperty(state.getStateDefinition().getProperty(property), value));
    }

    private Holder<Enchantment> fortune() {
        return this.enchantments.getOrThrow(Enchantments.FORTUNE);
    }
}
