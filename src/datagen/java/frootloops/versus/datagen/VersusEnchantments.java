package frootloops.versus.datagen;

import static frootloops.versus.datagen.VersusRecipes.id;
import static net.minecraft.world.entity.EquipmentSlotGroup.ANY;
import static net.minecraft.world.entity.EquipmentSlotGroup.ARMOR;
import static net.minecraft.world.entity.EquipmentSlotGroup.LEGS;
import static net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;
import static net.minecraft.world.item.enchantment.Enchantment.constantCost;
import static net.minecraft.world.item.enchantment.Enchantment.definition;
import static net.minecraft.world.item.enchantment.Enchantment.dynamicCost;
import static net.minecraft.world.item.enchantment.Enchantment.enchantment;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.ARMOR_EFFECTIVENESS;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.ATTRIBUTES;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.DAMAGE;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.DAMAGE_PROTECTION;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.HIT_BLOCK;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.KNOCKBACK;
import static net.minecraft.world.item.enchantment.EnchantmentEffectComponents.POST_ATTACK;
import static net.minecraft.world.item.enchantment.EnchantmentTarget.ATTACKER;
import static net.minecraft.world.item.enchantment.EnchantmentTarget.VICTIM;
import static net.minecraft.world.item.enchantment.LevelBasedValue.constant;
import static net.minecraft.world.item.enchantment.LevelBasedValue.perLevel;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricDynamicRegistryProvider;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.advancements.predicates.DamageSourcePredicate;
import net.minecraft.advancements.predicates.DataComponentMatchers;
import net.minecraft.advancements.predicates.EnchantmentPredicate;
import net.minecraft.advancements.predicates.FluidPredicate;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.LocationPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.advancements.predicates.TagPredicate;
import net.minecraft.advancements.predicates.entity.EntityEquipmentPredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.predicates.DataComponentPredicates;
import net.minecraft.core.component.predicates.EnchantmentsPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.AddValue;
import net.minecraft.world.item.enchantment.effects.AllOf;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.item.enchantment.effects.DamageEntity;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import net.minecraft.world.item.enchantment.effects.ReplaceBlock;
import net.minecraft.world.item.enchantment.effects.SetBlockProperties;
import net.minecraft.world.item.enchantment.providers.SingleEnchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.AllOfCondition;
import net.minecraft.world.level.storage.loot.predicates.DamageSourceCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProviders;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * The mod's enchantments, vanilla's it changes, and the armorers' trades' enchantments. Ids as in VersusRecipes ("pv:" for
 * the mod's). The mod's own are also put in the generator's registry set (VersusDataGenerator.buildRegistry, from
 * {@link #bootstrap}), so that loot tables and trades can name them.
 */
public class VersusEnchantments extends FabricDynamicRegistryProvider {

    public VersusEnchantments(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Enchantments";
    }

    /** The mod's own enchantments, into the generator's registry set. */
    static void bootstrap(BootstrapContext<Enchantment> context) {
        new Definitions(context.lookup(Registries.ITEM), context.lookup(Registries.ENCHANTMENT), context.lookup(Registries.DAMAGE_TYPE),
                context.lookup(Registries.BLOCK), context.lookup(Registries.ENTITY_TYPE)).own(context::register);
    }

    @Override
    protected void configure(HolderLookup.Provider registries, Entries entries) {
        Definitions definitions = new Definitions(entries.getLookup(Registries.ITEM), entries.getLookup(Registries.ENCHANTMENT),
                entries.getLookup(Registries.DAMAGE_TYPE), entries.getLookup(Registries.BLOCK), entries.getLookup(Registries.ENTITY_TYPE));
        definitions.vanillas(entries::add);
        definitions.own(entries::add);
        // What the armorers' level 4 and 5 trades enchant with (all at level 1)
        trades(entries, "thorns", "trades/desert_armorer_boots_4", "trades/desert_armorer_chestplate_4", "trades/desert_armorer_chestplate_5",
                "trades/desert_armorer_helmet_4", "trades/desert_armorer_leggings_4", "trades/desert_armorer_leggings_5");
        trades(entries, "unbreaking", "trades/jungle_armorer_boots_4", "trades/jungle_armorer_chestplate_4", "trades/jungle_armorer_helmet_4",
                "trades/jungle_armorer_leggings_4");
        trades(entries, "feather_falling", "trades/jungle_armorer_boots_5");
        trades(entries, "projectile_protection", "trades/jungle_armorer_helmet_5");
        trades(entries, "pv:piercing_protection", "trades/plains_armorer_boots_4", "trades/plains_armorer_boots_5",
                "trades/plains_armorer_leggings_4", "trades/plains_armorer_leggings_5");
        trades(entries, "pv:impact_protection", "trades/plains_armorer_chestplate_4", "trades/plains_armorer_helmet_4");
        trades(entries, "binding_curse", "trades/savanna_armorer_boots_4", "trades/savanna_armorer_chestplate_4",
                "trades/savanna_armorer_chestplate_5", "trades/savanna_armorer_helmet_4", "trades/savanna_armorer_helmet_5",
                "trades/savanna_armorer_leggings_4");
        trades(entries, "frost_walker", "trades/snow_armorer_boots_4", "trades/snow_armorer_boots_5");
        trades(entries, "aqua_affinity", "trades/snow_armorer_helmet_4", "trades/snow_armorer_helmet_5");
        trades(entries, "mending", "trades/swamp_armorer_boots_4", "trades/swamp_armorer_chestplate_4", "trades/swamp_armorer_helmet_4",
                "trades/swamp_armorer_leggings_4");
        trades(entries, "depth_strider", "trades/swamp_armorer_boots_5");
        trades(entries, "respiration", "trades/swamp_armorer_helmet_5");
        trades(entries, "blast_protection", "trades/taiga_armorer_chestplate_5", "trades/taiga_armorer_leggings_5");
    }

    /** Trade enchantment providers giving the enchantment at level 1. */
    private static void trades(Entries entries, String enchantment, String... providers) {
        Holder<Enchantment> holder = entries.getLookup(Registries.ENCHANTMENT).getOrThrow(key(enchantment));
        for (String provider : providers) {
            entries.add(ResourceKey.create(Registries.ENCHANTMENT_PROVIDER, id(provider)), new SingleEnchantment(holder, ConstantInt.of(1)));
        }
    }

    private static ResourceKey<Enchantment> key(String id) {
        return ResourceKey.create(Registries.ENCHANTMENT, id(id));
    }

    /** The enchantments, built through the lookups they name items, tags and damage types with. */
    private record Definitions(HolderGetter<Item> items, HolderGetter<Enchantment> enchantments, HolderGetter<DamageType> damageTypes,
            HolderGetter<Block> blocks, HolderGetter<EntityType<?>> entityTypes) {

        /** Vanilla's enchantments the mod changes, as it changes them. */
        void vanillas(BiConsumer<ResourceKey<Enchantment>, Enchantment> register) {
            register.accept(key("bane_of_arthropods"), criticalStrike());  // the critical strike in its place
            register.accept(key("blast_protection"), enchantment(definition(items.getOrThrow(ItemTags.ARMOR_ENCHANTABLE), 4, 4, dynamicCost(5, 8),
                    dynamicCost(13, 8), 4, ARMOR))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.ARMOR_EXCLUSIVE))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace("enchantment.blast_protection"),
                            Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, perLevel(0F, 0.1F), ADD_VALUE))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(2F)), DamageSourceCondition.hasDamageSource(
                            DamageSourcePredicate.Builder.damageType()
                                    .tag(TagPredicate.is(damageTypes, DamageTypeTags.IS_EXPLOSION))
                                    .tag(TagPredicate.isNot(damageTypes, DamageTypeTags.BYPASSES_INVULNERABILITY))))
                    .build(id("blast_protection")));
            register.accept(key("breach"), enchantment(definition(items(Items.MACE, Items.IRON_PICKAXE, Items.GOLDEN_PICKAXE, Items.DIAMOND_PICKAXE,
                    Items.NETHERITE_PICKAXE), 2, 4, dynamicCost(15, 9), dynamicCost(65, 9), 4, MAINHAND))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.DAMAGE_EXCLUSIVE))
                    .withEffect(ARMOR_EFFECTIVENESS, new AddValue(perLevel(-0.15F)))
                    .build(id("breach")));
            register.accept(key("efficiency"), enchantment(definition(items.getOrThrow(ItemTags.MINING_ENCHANTABLE), 12, 5, dynamicCost(1, 6),
                    dynamicCost(51, 10), 1, MAINHAND))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace("enchantment.efficiency"),
                            Attributes.MINING_EFFICIENCY, new LevelBasedValue.LevelsSquared(1F), ADD_VALUE))
                    .build(id("efficiency")));
            register.accept(key("knockback"), enchantment(definition(itemTag("pv:enchantable/knockback_applicable"),
                    items.getOrThrow(ItemTags.TRIDENT_ENCHANTABLE), 5, 2, dynamicCost(5, 20), dynamicCost(55, 20), 2, MAINHAND))
                    .withEffect(KNOCKBACK, new AddValue(perLevel(1F)))
                    .build(id("knockback")));
            register.accept(key("protection"), enchantment(definition(items.getOrThrow(ItemTags.ARMOR_ENCHANTABLE), 10, 4, dynamicCost(10, 8),
                    dynamicCost(18, 8), 6, ARMOR))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.ARMOR_EXCLUSIVE))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(1F)), damageIsNot(DamageTypeTags.BYPASSES_INVULNERABILITY))
                    .build(id("protection")));
            register.accept(key("sharpness"), enchantment(definition(items.getOrThrow(ItemTags.SHARP_WEAPON_ENCHANTABLE),
                    items.getOrThrow(ItemTags.MELEE_WEAPON_ENCHANTABLE), 1, 5, dynamicCost(1, 11), dynamicCost(21, 11), 12, MAINHAND))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.DAMAGE_EXCLUSIVE))
                    .withEffect(DAMAGE, new AddValue(perLevel(0.5F)))
                    .build(id("sharpness")));
            register.accept(key("sweeping_edge"), enchantment(definition(itemTag("pv:enchantable/sweeping_applicable"), 2, 3, dynamicCost(5, 9),
                    dynamicCost(20, 9), 4, MAINHAND))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace("enchantment.sweeping_edge"),
                            Attributes.SWEEPING_DAMAGE_RATIO, new LevelBasedValue.Fraction(perLevel(1F), perLevel(2F, 1F)), ADD_VALUE))
                    .build(id("sweeping_edge")));
            register.accept(key("thorns"), enchantment(definition(itemTag("pv:enchantable/thorns_applicable"),
                    itemTag("pv:enchantable/thorns_applicable"), 1, 3, dynamicCost(10, 20), dynamicCost(60, 20), 8, ANY))
                    .withEffect(POST_ATTACK, VICTIM, ATTACKER, AllOf.entityEffects(new DamageEntity(constant(1F), constant(5F),
                            damageTypes.getOrThrow(DamageTypes.THORNS)), new ChangeItemDamage(constant(2F))),
                            LootItemRandomChanceCondition.randomChance(ContextFloatProviders.forEnchantmentLevel(perLevel(0.15F))))
                    .build(id("thorns")));
        }

        /** The mod's own enchantments. */
        void own(BiConsumer<ResourceKey<Enchantment>, Enchantment> register) {
            register.accept(key("pv:bounding_strides"), enchantment(definition(items.getOrThrow(ItemTags.LEG_ARMOR_ENCHANTABLE),
                    items.getOrThrow(ItemTags.LEG_ARMOR_ENCHANTABLE), 1, 3, dynamicCost(25, 25), dynamicCost(75, 25), 8, LEGS))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace("enchantment.bounding_strides"),
                            Attributes.STEP_HEIGHT, perLevel(0.15F), ADD_VALUE))
                    .build(id("pv:bounding_strides")));
            register.accept(key("pv:cleaving"), enchantment(definition(items.getOrThrow(ItemTags.AXES), items.getOrThrow(ItemTags.AXES), 6, 1,
                    dynamicCost(12, 11), dynamicCost(21, 11), 1, MAINHAND))
                    .withSpecialEffect(DAMAGE, List.of())
                    .withSpecialEffect(ATTRIBUTES, List.of())
                    .withSpecialEffect(POST_ATTACK, List.of())
                    .build(id("pv:cleaving")));
            register.accept(key("pv:critical_strike"), criticalStrike());
            register.accept(key("pv:ender_curse"), enchantment(definition(items.getOrThrow(ItemTags.EQUIPPABLE_ENCHANTABLE), 1, 1, constantCost(25),
                    constantCost(60), 12, ARMOR))
                    .build(id("pv:ender_curse")));
            register.accept(key("pv:frost_aspect"), enchantment(definition(items.getOrThrow(ItemTags.SHARP_WEAPON_ENCHANTABLE),
                    items.getOrThrow(ItemTags.AXES), 4, 2, dynamicCost(10, 20), dynamicCost(60, 20), 4, MAINHAND))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.MINING_EXCLUSIVE))
                    .withEffect(HIT_BLOCK, AllOf.entityEffects(new SetBlockProperties(new BlockItemStateProperties(Map.of("lit", "false")),
                            Vec3i.ZERO, Optional.of(GameEvent.BLOCK_CHANGE)),
                            new DamageEntity(constant(1F), constant(1F), damageTypes.getOrThrow(DamageTypes.FREEZE))),
                            LocationCheck.checkLocation(LocationPredicate.Builder.location()
                                    .setBlock(BlockPredicate.Builder.block()
                                            .of(blocks, TagKey.create(Registries.BLOCK, id("fire_aspect_lightable")))
                                            .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(BlockStateProperties.LIT, true)))
                                    .setFluid(FluidPredicate.Builder.fluid().of(Fluids.EMPTY))))
                    .withEffect(HIT_BLOCK, new ReplaceBlock(Vec3i.ZERO,
                            Optional.of(net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate.matchesBlocks(Blocks.WATER)),
                            Holder.direct(BlockStateProvider.of(Blocks.FROSTED_ICE)), Optional.of(GameEvent.BLOCK_CHANGE)))
                    .build(id("pv:frost_aspect")));
            register.accept(key("pv:impact_protection"), enchantment(definition(items.getOrThrow(ItemTags.ARMOR_ENCHANTABLE), 8, 4,
                    dynamicCost(1, 12), dynamicCost(12, 8), 6, ARMOR))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.ARMOR_EXCLUSIVE))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace("enchantments.impact_protection"),
                            Attributes.KNOCKBACK_RESISTANCE, perLevel(0.01F), ADD_VALUE))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(2F, 1F)), DamageSourceCondition.hasDamageSource(
                            DamageSourcePredicate.Builder.damageType()
                                    .tag(TagPredicate.is(damageTypes, damageTag("pv:is_melee_attack")))
                                    .source(EntityPredicate.Builder.entity()
                                            .equipment(EntityEquipmentPredicate.Builder.equipment()
                                                    .mainhand(ItemPredicate.Builder.item().of(items, Items.MACE))))
                                    .isDirect(true)))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(1F)), damageIs(damageTag("pv:is_protected_by_impact_enchant")))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(2F, 1F)), AllOfCondition.allOf(LootItemEntityPropertyCondition.hasProperties(
                            LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity()
                                    .equipment(EntityEquipmentPredicate.Builder.equipment()
                                            .head(ItemPredicate.Builder.item()
                                                    .withComponents(enchantedWith(HolderSet.direct(enchantments.getOrThrow(key(
                                                            "pv:impact_protection")))))))), damageIs(damageTag("pv:is_head_impact"))))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(2F, 1F)), AllOfCondition.allOf(LootItemEntityPropertyCondition.hasProperties(
                            LootContext.EntityTarget.THIS, EntityPredicate.Builder.entity()
                                    .equipment(EntityEquipmentPredicate.Builder.equipment()
                                            .feet(ItemPredicate.Builder.item()
                                                    .withComponents(enchantedWith(HolderSet.direct(enchantments.getOrThrow(key(
                                                            "pv:impact_protection")))))))), damageIs(DamageTypeTags.IS_FALL)))
                    .build(id("pv:impact_protection")));
            register.accept(key("pv:magic_protection"), enchantment(definition(items.getOrThrow(ItemTags.ARMOR_ENCHANTABLE), 5, 4,
                    dynamicCost(4, 10), dynamicCost(12, 8), 6, ARMOR))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.ARMOR_EXCLUSIVE))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(3F, 2F)), damageIs(damageTag("pv:is_protected_by_magic_enchant")))
                    .build(id("pv:magic_protection")));
            register.accept(key("pv:piercing_protection"), enchantment(definition(items.getOrThrow(ItemTags.ARMOR_ENCHANTABLE), 6, 4,
                    dynamicCost(2, 10), dynamicCost(11, 8), 5, ARMOR))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.ARMOR_EXCLUSIVE))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(2F, 1F)), damageIs(damageTag("pv:is_protected_by_piercing_enchant")))
                    .withEffect(DAMAGE_PROTECTION, new AddValue(perLevel(1F)), DamageSourceCondition.hasDamageSource(
                            DamageSourcePredicate.Builder.damageType()
                                    .tag(TagPredicate.is(damageTypes, damageTag("pv:is_melee_attack")))
                                    .source(EntityPredicate.Builder.entity()
                                            .equipment(EntityEquipmentPredicate.Builder.equipment()
                                                    .mainhand(ItemPredicate.Builder.item()
                                                            .of(items, TagKey.create(Registries.ITEM, id("pv:piercing_weapons"))))))
                                    .isDirect(true)))
                    .build(id("pv:piercing_protection")));
            register.accept(key("pv:riposte"), enchantment(definition(itemTag("pv:enchantable/riposte_applicable"),
                    itemTag("pv:enchantable/riposte_applicable"), 10, 3, dynamicCost(1, 11), dynamicCost(21, 11), 1, MAINHAND))
                    .exclusiveWith(enchantmentTag("pv:exclusive_set/riposte"))
                    .build(id("pv:riposte")));
            register.accept(key("pv:sprinting_strike"), enchantment(definition(itemTag("pv:sprint_weapons"), itemTag("pv:sprint_weapons"), 10, 5,
                    dynamicCost(1, 11), dynamicCost(21, 11), 1, MAINHAND))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.DAMAGE_EXCLUSIVE))
                    .withEffect(DAMAGE, new AddValue(perLevel(1F, 0.5F)))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace(
                            "enchantment.players-versus.sprint_attack"), attribute("pv:sprint_attack_damage"), perLevel(1F), ADD_VALUE))
                    .build(id("pv:sprint_attack")));
            register.accept(key("pv:tossing"), enchantment(definition(items.getOrThrow(ItemTags.SHOVELS), items.getOrThrow(ItemTags.SHOVELS), 5, 2,
                    dynamicCost(5, 20), dynamicCost(55, 20), 2, MAINHAND))
                    .exclusiveWith(enchantmentTag("pv:exclusive_set/knockback"))
                    .withEffect(KNOCKBACK, new AddValue(perLevel(0.25F)))
                    .build(id("pv:tossing")));
        }

        /** Critical hits do more; the mod's critical strike, and vanilla's bane of arthropods with its slot. */
        Enchantment criticalStrike() {
            return enchantment(definition(itemTag("pv:critical_weapons"), itemTag("pv:critical_weapons"), 8, 5, dynamicCost(3, 11),
                    dynamicCost(21, 11), 1, MAINHAND))
                    .exclusiveWith(enchantments.getOrThrow(EnchantmentTags.DAMAGE_EXCLUSIVE))
                    .withEffect(DAMAGE, new AddValue(perLevel(1F, 0.5F)))
                    .withEffect(ATTRIBUTES, new EnchantmentAttributeEffect(Identifier.withDefaultNamespace(
                            "enchantment.players-versus.critical_attack"), attribute("pv:critical_attack_damage"), perLevel(1F, 0.5F), ADD_VALUE))
                    .build(id("pv:critical_attack"));
        }

        private HolderSet<Item> itemTag(String id) {
            return items.getOrThrow(TagKey.create(Registries.ITEM, id(id)));
        }

        private HolderSet<Item> items(Item... list) {
            return HolderSet.direct(Item::builtInRegistryHolder, list);
        }

        private HolderSet<Enchantment> enchantmentTag(String id) {
            return enchantments.getOrThrow(TagKey.create(Registries.ENCHANTMENT, id(id)));
        }

        private static TagKey<DamageType> damageTag(String id) {
            return TagKey.create(Registries.DAMAGE_TYPE, id(id));
        }

        private static Holder<Attribute> attribute(String id) {
            return BuiltInRegistries.ATTRIBUTE.get(id(id)).orElseThrow();
        }

        /** Damage of a type in the tag. */
        private LootItemCondition.Builder damageIs(TagKey<DamageType> tag) {
            return DamageSourceCondition.hasDamageSource(DamageSourcePredicate.Builder.damageType().tag(TagPredicate.is(damageTypes, tag)));
        }

        /** Damage of a type not in the tag. */
        private LootItemCondition.Builder damageIsNot(TagKey<DamageType> tag) {
            return DamageSourceCondition.hasDamageSource(DamageSourcePredicate.Builder.damageType().tag(TagPredicate.isNot(damageTypes, tag)));
        }

        /** Items carrying one of these enchantments. */
        private static DataComponentMatchers enchantedWith(HolderSet<Enchantment> set) {
            return DataComponentMatchers.Builder.components().partial(DataComponentPredicates.ENCHANTMENTS,
                    EnchantmentsPredicate.enchantments(List.of(new EnchantmentPredicate(Optional.of(set), MinMaxBounds.Ints.ANY)))).build();
        }
    }
}
