package frootloops.versus.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.item.crafting.TransmuteRecipe;
import net.minecraft.world.item.crafting.TransmuteResult;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Every recipe the mod adds or changes, one line each. Ids without a namespace are vanilla's ("acacia_door"), "pv:"
 * ones the mod's. An ingredient is an item, a tag ("#planks") or several items ("lapis_lazuli|lapis_block"); a shaped
 * recipe's rows are split by "," and followed by its keys. A group or category left "" is the game's default.
 */
public class VersusRecipes extends FabricRecipeProvider {

    public VersusRecipes(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    public String getName() {
        return "Players Versus recipes";
    }

    @Override
    protected RecipeProvider createRecipeProvider(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
        return new Lines(registries, recipes, advancements);
    }

    private static class Lines extends RecipeProvider {
        private final HolderLookup.Provider registries;

        Lines(HolderLookup.Provider registries, BootstrapContext<Recipe<?>> recipes, BootstrapContext<Advancement> advancements) {
            super(recipes, advancements);
            this.registries = registries;
        }

        @Override
        public void buildRecipes() {
            shaped("acacia_door", "acacia_misc", "redstone", "acacia_door", 2, "##,##,##", "#", "acacia_planks");
            shaped("acacia_trapdoor", "acacia_misc", "redstone", "acacia_trapdoor", 6, "###,###", "#", "acacia_planks");
            shaped("activator_rail", "", "", "activator_rail", 6, "XSX,X#X,XSX", "#", "redstone_torch", "S", "stick",
                    "X", "iron_nugget");
            shapeless("andesite", "stone_variants", "building", "andesite", 1, "clay_ball", "cobblestone");
            shaped("bamboo_door", "bamboo_misc", "redstone", "bamboo_door", 2, "##,##,##", "#", "bamboo_planks");
            shaped("bamboo_trapdoor", "bamboo_misc", "redstone", "bamboo_trapdoor", 6, "###,###", "#", "bamboo_planks");
            shaped("birch_door", "birch_misc", "redstone", "birch_door", 2, "##,##,##", "#", "birch_planks");
            shaped("birch_trapdoor", "birch_misc", "redstone", "birch_trapdoor", 6, "###,###", "#", "birch_planks");
            shapeless("black_terracotta", "stained_terracotta", "building", "black_terracotta", 1, "terracotta",
                    "black_dye");
            // Blaze powder isn't crafted: what it was for, soul blazes drop (living flame). Its recipe makes fire charges
            shapeless("blaze_powder", "fire_charge", "", "fire_charge", 2, "blaze_rod");
            shapeless("blue_dye", "", "", "blue_dye", 4, "lapis_lazuli");
            shapeless("blue_terracotta", "stained_terracotta", "building", "blue_terracotta", 1, "terracotta",
                    "blue_dye");
            smelting("brick", "", "", "clay_ball|pv:brown_clay_ball", "brick", 1, 0.3F, 32);
            blasting("brick_from_blasting", "", "", "clay_ball", "brick", 1, 0.3F, 50);
            shapeless("brick_from_terracotta", "brick_blocks", "", "brick", 4, "terracotta");
            shapeless("brown_terracotta", "stained_terracotta", "building", "brown_terracotta", 1, "terracotta",
                    "brown_dye");
            smelting("charcoal", "", "", "#logs_that_burn", "coal", 1, 0.15F, 200);
            shaped("cherry_door", "cherry_misc", "redstone", "cherry_door", 2, "##,##,##", "#", "cherry_planks");
            shaped("cherry_trapdoor", "cherry_misc", "redstone", "cherry_trapdoor", 6, "###,###", "#", "cherry_planks");
            stonecutting("chiseled_stone_bricks_stone_from_stonecutting", "chiseled_stone_bricks", "stone",
                    "chiseled_stone_bricks", 1);
            shaped("clay", "clay", "building", "pv:gray_clay", 1, "###,###,###", "#", "clay_ball");
            shapeless("clay_ball", "", "", "clay_ball", 9, "pv:gray_clay");
            shapeless("coarse_dirt", "dirt_blocks", "building", "coarse_dirt", 2, "gravel", "#dirt");
            shaped("copper_axe", "copper_tools", "equipment", "pv:copper_axe", 1, "XX,X#, #", "#", "stick", "X",
                    "copper_ingot");
            transmute("copper_axe_waxed", "copper_equipment_waxing", "", "pv:copper_axe", "honeycomb",
                    "pv:copper_axe_waxed");
            shaped("copper_boots", "copper_armor", "equipment", "pv:copper_boots", 1, "X X,X X", "X", "copper_ingot");
            transmute("copper_boots_waxed", "copper_equipment_waxing", "", "pv:copper_boots", "honeycomb",
                    "pv:copper_boots_waxed");
            shaped("copper_chain", "", "", "copper_chain", 1, "N,N,N", "N", "copper_nugget");
            shaped("copper_chestplate", "copper_armor", "equipment", "pv:copper_chestplate", 1, "X X,XXX,XXX", "X",
                    "copper_ingot");
            transmute("copper_chestplate_waxed", "copper_equipment_waxing", "", "pv:copper_chestplate", "honeycomb",
                    "pv:copper_chestplate_waxed");
            shaped("copper_door", "copper_misc", "redstone", "copper_door", 1, "##,##,##", "#", "copper_ingot");
            shaped("copper_door_from_cut", "copper_misc", "", "copper_door", 2, "##,##,##", "#", "cut_copper");
            shaped("copper_door_from_exposed", "copper_misc", "", "exposed_copper_door", 2, "##,##,##", "#",
                    "cut_copper");
            shaped("copper_door_from_oxidized", "copper_misc", "", "oxidized_copper_door", 2, "##,##,##", "#",
                    "cut_copper");
            shaped("copper_door_from_waxed", "copper_misc", "", "waxed_copper_door", 2, "##,##,##", "#", "cut_copper");
            shaped("copper_door_from_waxed_exposed", "copper_misc", "", "waxed_exposed_copper_door", 2, "##,##,##",
                    "#", "cut_copper");
            shaped("copper_door_from_waxed_oxidized", "copper_misc", "", "waxed_oxidized_copper_door", 2, "##,##,##",
                    "#", "cut_copper");
            shaped("copper_door_from_waxed_weathered", "copper_misc", "", "waxed_weathered_copper_door", 2, "##,##,##",
                    "#", "cut_copper");
            shaped("copper_door_from_weathered", "copper_misc", "", "waxed_weathered_copper_door", 2, "##,##,##", "#",
                    "cut_copper");
            shaped("copper_helmet", "copper_armor", "equipment", "pv:copper_helmet", 1, "XXX,X X", "X", "copper_ingot");
            transmute("copper_helmet_waxed", "copper_equipment_waxing", "", "pv:copper_helmet", "honeycomb",
                    "pv:copper_helmet_waxed");
            shaped("copper_hoe", "copper_tools", "equipment", "pv:copper_hoe", 1, "XX, #, #", "#", "stick", "X",
                    "copper_ingot");
            transmute("copper_hoe_waxed", "copper_equipment_waxing", "", "pv:copper_hoe", "honeycomb",
                    "pv:copper_hoe_waxed");
            shaped("copper_ingot_from_nuggets", "copper_ingot", "", "copper_ingot", 1, "##,##", "#", "copper_nugget");
            shaped("copper_leggings", "copper_armor", "equipment", "pv:copper_leggings", 1, "XXX,X X,X X", "X",
                    "copper_ingot");
            transmute("copper_leggings_waxed", "copper_equipment_waxing", "", "pv:copper_leggings", "honeycomb",
                    "pv:copper_leggings_waxed");
            shapeless("copper_nugget", "", "", "copper_nugget", 4, "copper_ingot");
            blasting("copper_nugget_from_blasting", "", "",
                    "copper_pickaxe|copper_shovel|copper_axe|copper_hoe|copper_sword|copper_helmet|copper_chestplate|copper_leggings|copper_boots|copper_horse_armor|copper_chain|exposed_copper_chain|oxidized_copper_chain|waxed_copper_chain|waxed_exposed_copper_chain|waxed_oxidized_copper_chain|weathered_copper_chain|waxed_weathered_copper_chain",
                    "copper_nugget", 1, 0.1F, 100);
            smelting("copper_nugget_from_smelting", "", "",
                    "copper_pickaxe|copper_shovel|copper_axe|copper_hoe|copper_sword|copper_helmet|copper_chestplate|copper_leggings|copper_boots|copper_horse_armor|copper_chain|exposed_copper_chain|oxidized_copper_chain|waxed_copper_chain|waxed_exposed_copper_chain|waxed_oxidized_copper_chain|weathered_copper_chain|waxed_weathered_copper_chain",
                    "iron_nugget", 1, 0.1F, 200);
            shaped("copper_pickaxe", "copper_tools", "equipment", "pv:copper_pickaxe", 1, "XXX, # , # ", "#", "stick",
                    "X", "copper_ingot");
            transmute("copper_pickaxe_waxed", "copper_equipment_waxing", "", "pv:copper_pickaxe", "honeycomb",
                    "pv:copper_pickaxe_waxed");
            shaped("copper_shovel", "copper_tools", "equipment", "pv:copper_shovel", 1, "X,#,#", "#", "stick", "X",
                    "copper_ingot");
            transmute("copper_shovel_waxed", "copper_equipment_waxing", "", "pv:copper_shovel", "honeycomb",
                    "pv:copper_shovel_waxed");
            shaped("copper_spear", "copper_tools", "equipment", "copper_spear", 1, "  X, # ,#  ", "#", "stick", "X",
                    "copper_ingot");
            shaped("copper_sword", "copper_tools", "equipment", "pv:copper_sword", 1, "X,X,#", "#", "stick", "X",
                    "copper_ingot");
            transmute("copper_sword_waxed", "copper_equipment_waxing", "", "pv:copper_sword", "honeycomb",
                    "pv:copper_sword_waxed");
            shaped("copper_trapdoor", "copper_misc", "redstone", "copper_trapdoor", 2, "###,###", "#", "copper_ingot");
            shaped("copper_trapdoor_from_cut", "copper_misc", "", "copper_trapdoor", 6, "###,###", "#", "cut_copper");
            shaped("copper_trapdoor_from_exposed", "copper_misc", "", "exposed_copper_trapdoor", 6, "###,###", "#",
                    "exposed_cut_copper");
            shaped("copper_trapdoor_from_oxidized", "copper_misc", "", "oxidized_copper_trapdoor", 6, "###,###", "#",
                    "oxidized_cut_copper");
            shaped("copper_trapdoor_from_waxed", "copper_misc", "", "waxed_copper_trapdoor", 6, "###,###", "#",
                    "waxed_cut_copper");
            shaped("copper_trapdoor_from_waxed_exposed", "copper_misc", "", "waxed_exposed_copper_trapdoor", 6,
                    "###,###", "#", "waxed_exposed_cut_copper");
            shaped("copper_trapdoor_from_waxed_oxidized", "copper_misc", "", "waxed_oxidized_copper_trapdoor", 6,
                    "###,###", "#", "waxed_oxidized_cut_copper");
            shaped("copper_trapdoor_from_waxed_weathered", "copper_misc", "", "waxed_weathered_copper_trapdoor", 6,
                    "###,###", "#", "waxed_weathered_cut_copper");
            shaped("copper_trapdoor_from_weathered", "copper_misc", "", "waxed_weathered_copper_trapdoor", 6,
                    "###,###", "#", "waxed_weathered_cut_copper");
            shapeless("cracked_polished_blackstone_bricks", "", "", "brick", 9, "#terracotta");
            shaped("crimson_door", "crimson_misc", "redstone", "crimson_door", 2, "##,##,##", "#", "crimson_planks");
            shaped("crimson_trapdoor", "crimson_misc", "redstone", "crimson_trapdoor", 6, "###,###", "#",
                    "crimson_planks");
            shaped("cut_copper", "copper", "building", "cut_copper", 8, "##,##", "#", "copper_block");
            shapeless("cyan_terracotta", "stained_terracotta", "building", "cyan_terracotta", 1, "terracotta",
                    "cyan_dye");
            shaped("dark_oak_door", "dark_misc", "redstone", "dark_oak_door", 2, "##,##,##", "#", "dark_oak_planks");
            shaped("dark_oak_trapdoor", "dark_misc", "redstone", "dark_oak_trapdoor", 6, "###,###", "#",
                    "dark_oak_planks");
            shaped("detector_rail", "", "", "detector_rail", 6, "X X,X#X,XRX", "#", "stone_pressure_plate", "R",
                    "redstone", "X", "iron_nugget");
            shaped("diamond_axe", "diamond_tools", "equipment", "diamond_axe", 1, "XX,X#, #", "#", "stick", "X",
                    "diamond");
            shaped("diamond_hoe", "diamond_tools", "equipment", "diamond_hoe", 1, "XX, #, #", "#", "stick", "X",
                    "diamond");
            shaped("diamond_pickaxe", "diamond_tools", "equipment", "diamond_pickaxe", 1, "XXX, # , # ", "#", "stick",
                    "X", "diamond");
            shaped("diamond_shovel", "diamond_tools", "equipment", "diamond_shovel", 1, "X,#,#", "#", "stick", "X",
                    "diamond");
            shaped("diamond_spear", "diamond_tools", "equipment", "diamond_spear", 1, "  X, # ,#  ", "#", "stick", "X",
                    "diamond");
            shaped("diamond_sword", "diamond_tools", "equipment", "diamond_sword", 1, "X,X,#", "#", "stick", "X",
                    "diamond");
            shapeless("diorite", "stone_variants", "building", "diorite", 1, "quartz", "cobblestone");
            shaped("end_crystal", "", "", "end_crystal", 1, "GGG,GEG,GTG", "E", "pv:concentrate_of_health", "G",
                    "amethyst_shard", "T", "ghast_tear");
            stonecutting("end_stone_brick_slab_from_end_stone_brick_stonecutting", "end_stone_bricks",
                    "end_stone_bricks", "end_stone_brick_slab", 2);
            stonecutting("end_stone_brick_stairs_from_end_stone_brick_stonecutting", "end_stone_bricks",
                    "end_stone_bricks", "end_stone_brick_stairs", 1);
            stonecutting("end_stone_brick_wall_from_end_stone_brick_stonecutting", "end_stone_bricks",
                    "end_stone_bricks", "end_stone_brick_wall", 1);
            shaped("ender_chest", "", "", "ender_chest", 1, "###,#E#,###", "#", "obsidian", "E", "ender_pearl");
            shapeless("ender_eye", "", "", "ender_eye", 1, "ender_pearl", "pv:living_flame");
            shaped("exposed_cut_copper", "copper", "building", "exposed_cut_copper", 8, "##,##", "#", "exposed_copper");
            shapeless("fermented_spider_eye", "", "", "pv:concentrate_of_poison", 2, "spider_eye", "brown_mushroom",
                    "sugar");
            shapeless("fire_charge", "fire_charge", "", "fire_charge", 2, "blaze_rod");
            shaped("gold_ingot_from_nuggets", "gold_ingot", "", "gold_ingot", 1, "##,##", "#", "gold_nugget");
            shapeless("gold_nugget", "", "", "gold_nugget", 4, "gold_ingot");
            blasting("gold_nugget_from_blasting", "", "",
                    "golden_pickaxe|golden_shovel|golden_axe|golden_hoe|golden_sword", "gold_nugget", 1, 0.1F, 100);
            smelting("gold_nugget_from_smelting", "", "",
                    "golden_pickaxe|golden_shovel|golden_axe|golden_hoe|golden_sword", "gold_nugget", 1, 0.1F, 200);
            shaped("golden_axe", "golden_tools", "equipment", "golden_axe", 1, "XX,X#, #", "#", "stick", "X",
                    "gold_ingot");
            shaped("golden_hoe", "golden_tools", "equipment", "golden_hoe", 1, "XX, #, #", "#", "stick", "X",
                    "gold_ingot");
            shaped("golden_pickaxe", "golden_tools", "equipment", "golden_pickaxe", 1, "XXX, # , # ", "#", "stick",
                    "X", "gold_ingot");
            shaped("golden_shovel", "golden_tools", "equipment", "golden_shovel", 1, "X,#,#", "#", "stick", "X",
                    "gold_ingot");
            shaped("golden_spear", "golden_tools", "equipment", "golden_spear", 1, "  X, # ,#  ", "#", "stick", "X",
                    "gold_ingot");
            shaped("golden_sword", "golden_tools", "equipment", "golden_sword", 1, "X,X,#", "#", "stick", "X",
                    "gold_ingot");
            shapeless("granite", "stone_variants", "building", "granite", 1, "redstone", "cobblestone");
            shapeless("gray_terracotta", "stained_terracotta", "building", "gray_terracotta", 1, "terracotta",
                    "gray_dye");
            shapeless("green_terracotta", "stained_terracotta", "building", "green_terracotta", 1, "terracotta",
                    "green_dye");
            shaped("hay_block", "", "building", "hay_block", 1, "##,##", "#", "wheat");
            shaped("iron_axe", "iron_tools", "equipment", "iron_axe", 1, "XX,X#, #", "#", "stick", "X", "iron_ingot");
            shaped("iron_chain", "", "", "iron_chain", 1, "N,N,N", "N", "iron_nugget");
            shaped("iron_door", "weighted_pressure_plates", "redstone", "iron_door", 1, "##,##,##", "#", "iron_ingot");
            shaped("iron_hoe", "iron_tools", "equipment", "iron_hoe", 1, "XX, #, #", "#", "stick", "X", "iron_ingot");
            shaped("iron_ingot_from_nuggets", "iron_ingot", "", "iron_ingot", 1, "##,##", "#", "iron_nugget");
            shapeless("iron_nugget", "", "", "iron_nugget", 4, "iron_ingot");
            blasting("iron_nugget_from_blasting", "", "",
                    "iron_pickaxe|iron_shovel|iron_axe|iron_hoe|iron_sword|chainmail_helmet|chainmail_chestplate|chainmail_leggings|chainmail_boots|shears|iron_chain",
                    "iron_nugget", 1, 0.1F, 100);
            smelting("iron_nugget_from_smelting", "", "",
                    "iron_pickaxe|iron_shovel|iron_axe|iron_hoe|iron_sword|chainmail_helmet|chainmail_chestplate|chainmail_leggings|chainmail_boots|shears|iron_chain",
                    "iron_nugget", 1, 0.1F, 200);
            shaped("iron_pickaxe", "iron_tools", "equipment", "iron_pickaxe", 1, "XXX, # , # ", "#", "stick", "X",
                    "iron_ingot");
            shaped("iron_shovel", "iron_tools", "equipment", "iron_shovel", 1, "X,#,#", "#", "stick", "X",
                    "iron_ingot");
            shaped("iron_spear", "iron_tools", "equipment", "iron_spear", 1, "  X, # ,#  ", "#", "stick", "X",
                    "iron_ingot");
            shaped("iron_sword", "iron_tools", "equipment", "iron_sword", 1, "X,X,#", "#", "stick", "X", "iron_ingot");
            shaped("iron_trapdoor", "iron_misc", "redstone", "iron_trapdoor", 2, "###,###", "#", "iron_ingot");
            shaped("item_frame", "", "", "item_frame", 1, "###,#X#,###", "#", "stick", "X", "rabbit_hide");
            shaped("jungle_door", "jungle_misc", "redstone", "jungle_door", 2, "##,##,##", "#", "jungle_planks");
            shaped("jungle_trapdoor", "jungle_misc", "redstone", "jungle_trapdoor", 6, "###,###", "#", "jungle_planks");
            shaped("ladder", "", "", "pv:ladder", 4, "# #,###,# #", "#", "stick");
            shaped("lantern", "", "", "lantern", 4, " X ,X#X,XXX", "#", "coal", "X", "iron_nugget");
            shapeless("leather", "", "", "rabbit_hide", 4, "leather");
            shaped("leather_boots", "leather_armor", "equipment", "leather_boots", 1, "X X,X X", "X", "rabbit_hide");
            shaped("leather_chestplate", "leather_armor", "equipment", "leather_chestplate", 1, "X X,XXX,XXX", "X",
                    "rabbit_hide");
            shaped("leather_helmet", "leather_armor", "equipment", "leather_helmet", 1, "XXX,X X", "X", "rabbit_hide");
            shaped("leather_leggings", "leather_armor", "equipment", "leather_leggings", 1, "XXX,X X,X X", "X",
                    "rabbit_hide");
            shapeless("light_blue_terracotta", "stained_terracotta", "building", "light_blue_terracotta", 1,
                    "terracotta", "light_blue_dye");
            shapeless("light_gray_terracotta", "stained_terracotta", "building", "light_gray_terracotta", 1,
                    "terracotta", "light_gray_dye");
            shapeless("lime_terracotta", "stained_terracotta", "building", "lime_terracotta", 1, "terracotta",
                    "lime_dye");
            shapeless("magenta_terracotta", "stained_terracotta", "building", "magenta_terracotta", 1, "terracotta",
                    "magenta_dye");
            shaped("magma_block", "", "building", "magma_block", 8, "###,#X#,###", "#", "cobbled_deepslate", "X",
                    "lava_bucket");
            shapeless("magma_cream", "", "", "cobbled_deepslate", 1, "magma_block");
            shaped("mangrove_door", "mangrove_misc", "redstone", "mangrove_door", 2, "##,##,##", "#",
                    "mangrove_planks");
            shaped("mangrove_trapdoor", "mangrove_misc", "redstone", "mangrove_trapdoor", 6, "###,###", "#",
                    "mangrove_planks");
            shaped("melon", "", "building", "melon", 1, "MM,MM", "M", "melon_slice");
            stonecutting("mossy_stone_brick_slab_from_mossy_stone_brick_stonecutting", "mossy_stone_bricks",
                    "mossy_stone_bricks", "mossy_stone_brick_slab", 2);
            stonecutting("mossy_stone_brick_stairs_from_mossy_stone_brick_stonecutting", "mossy_stone_bricks",
                    "mossy_stone_bricks", "mossy_stone_brick_stairs", 1);
            stonecutting("mossy_stone_brick_wall_from_mossy_stone_brick_stonecutting", "mossy_stone_bricks",
                    "mossy_stone_bricks", "mossy_stone_brick_wall", 1);
            shaped("mud_brick_slab", "brown", "building", "pv:brown_clay_brick_slab", 6, "###", "#",
                    "pv:brown_clay_bricks");
            shaped("mud_brick_stairs", "brown", "building", "pv:brown_clay_brick_stairs", 4, "#  ,## ,###", "#",
                    "pv:brown_clay_bricks");
            shaped("mud_brick_wall", "mud", "", "pv:brown_clay_brick_wall", 6, "###,###", "#", "pv:brown_clay_bricks");
            shaped("mud_bricks", "", "building", "pv:brown_clay_bricks", 4, "##,##", "#", "pv:brown_clay");
            shaped("oak_door", "oak_misc", "redstone", "oak_door", 2, "##,##,##", "#", "oak_planks");
            shaped("oak_trapdoor", "oak_misc", "redstone", "oak_trapdoor", 6, "###,###", "#", "oak_planks");
            shapeless("orange_terracotta", "stained_terracotta", "building", "orange_terracotta", 1, "terracotta",
                    "orange_dye");
            shaped("oxidized_cut_copper", "copper", "building", "oxidized_cut_copper", 8, "##,##", "#",
                    "oxidized_copper");
            shaped("packed_mud", "clay", "building", "pv:brown_clay", 1, "###,###,###", "#", "pv:brown_clay_ball");
            shapeless("paper", "", "", "paper", 1, "sugar_cane", "sugar_cane", "sugar_cane");
            shapeless("pink_terracotta", "stained_terracotta", "building", "pink_terracotta", 1, "terracotta",
                    "pink_dye");
            shaped("powered_rail", "", "", "powered_rail", 6, "X X,X#X,XRX", "#", "stick", "R", "redstone", "X",
                    "gold_nugget");
            stonecutting("prismarine_brick_slab_from_prismarine_stonecutting", "prismarine_bricks",
                    "prismarine_bricks", "prismarine_brick_slab", 2);
            stonecutting("prismarine_brick_stairs_from_prismarine_stonecutting", "prismarine_bricks",
                    "prismarine_bricks", "prismarine_brick_stairs", 1);
            shapeless("purple_terracotta", "stained_terracotta", "building", "purple_terracotta", 1, "terracotta",
                    "purple_dye");
            stonecutting("quartz_slab_from_stonecutting", "", "quartz_block", "quartz_slab", 2);
            shaped("rail", "", "", "rail", 16, "X X,X#X,X X", "#", "stick", "X", "iron_nugget");
            shapeless("red_terracotta", "stained_terracotta", "building", "red_terracotta", 1, "terracotta", "red_dye");
            shaped("scaffolding", "", "", "scaffolding", 6, "I~I,I I,I I", "I", "stick", "~", "string");
            shaped("soul_lantern", "", "", "soul_lantern", 1, " X ,X#X, X ", "#", "soul_torch", "X", "iron_nugget");
            shaped("spectral_arrow", "tipped_arrows", "equipment", "spectral_arrow", 8, "AAA,ACA,AAA", "C",
                    "pv:concentrate_of_glowing", "A", "arrow");
            shaped("spruce_door", "spruce_misc", "redstone", "spruce_door", 2, "##,##,##", "#", "spruce_planks");
            shaped("spruce_trapdoor", "spruce_misc", "redstone", "spruce_trapdoor", 6, "###,###", "#", "spruce_planks");
            shaped("spyglass", "", "equipment", "spyglass", 1, " G#, CG, C ", "#", "glass_pane", "G", "gold_ingot",
                    "C", "copper_ingot");
            smelting("stone", "", "blocks", "cobblestone", "stone", 1, 0F, 120);
            stonecutting("stone_brick_walls_from_stone_stonecutting", "stone_bricks", "stone", "stone_brick_wall", 1);
            shaped("stone_bricks", "stone_bricks", "building", "stone_bricks", 4, "##,##", "#", "pv:polished_stone");
            shapeless("terracotta_from_stained_terracotta", "stained_terracotta", "", "terracotta", 1,
                    "brown_terracotta|purple_terracotta|light_blue_terracotta|blue_terracotta|cyan_terracotta|green_terracotta|lime_terracotta|yellow_terracotta|orange_terracotta|red_terracotta|magenta_terracotta|pink_terracotta|white_terracotta|light_gray_terracotta|gray_terracotta|black_terracotta");
            shapeless("tuff", "stone_variants", "", "tuff", 1, "flint", "cobblestone");
            shaped("warped_door", "warped_misc", "redstone", "warped_door", 2, "##,##,##", "#", "warped_planks");
            shaped("warped_trapdoor", "warped_misc", "redstone", "warped_trapdoor", 6, "###,###", "#", "warped_planks");
            shaped("waxed_cut_copper", "copper", "building", "waxed_cut_copper", 8, "##,##", "#", "waxed_copper_block");
            shaped("waxed_exposed_cut_copper", "copper", "building", "waxed_exposed_cut_copper", 8, "##,##", "#",
                    "waxed_exposed_copper");
            shaped("waxed_oxidized_cut_copper", "copper", "building", "waxed_oxidized_cut_copper", 8, "##,##", "#",
                    "waxed_oxidized_copper");
            shaped("waxed_weathered_cut_copper", "copper", "building", "waxed_weathered_cut_copper", 8, "##,##", "#",
                    "waxed_weathered_copper");
            shaped("weathered_cut_copper", "copper", "building", "weathered_cut_copper", 8, "##,##", "#",
                    "weathered_copper");
            shapeless("wheat", "", "", "wheat", 4, "hay_block");
            shapeless("white_terracotta", "stained_terracotta", "building", "white_terracotta", 1, "terracotta",
                    "white_dye");
            shaped("wooden_axe", "wooden_tools", "equipment", "wooden_axe", 1, "XX,X#, #", "#", "stick", "X",
                    "#planks");
            shaped("wooden_hoe", "wooden_tools", "equipment", "wooden_hoe", 1, "XX, #, #", "#", "stick", "X",
                    "#planks");
            shaped("wooden_pickaxe", "wooden_tools", "equipment", "wooden_pickaxe", 1, "XXX, # , # ", "#", "stick",
                    "X", "#planks");
            shaped("wooden_shovel", "wooden_tools", "equipment", "wooden_shovel", 1, "X,#,#", "#", "stick", "X",
                    "#planks");
            shaped("wooden_spear", "wooden_tools", "equipment", "wooden_spear", 1, "  X, # ,#  ", "#", "stick", "X",
                    "#planks");
            shaped("wooden_sword", "wooden_tools", "equipment", "wooden_sword", 1, "X,X,#", "#", "stick", "X",
                    "#planks");
            shapeless("yellow_terracotta", "stained_terracotta", "building", "yellow_terracotta", 1, "terracotta",
                    "yellow_dye");
            shaped("pv:breaking_down_armor/diamond_from_boots", "diamond_from_armor", "", "diamond", 1, "#", "#",
                    "diamond_boots");
            shaped("pv:breaking_down_armor/diamond_from_chestplate", "diamond_from_armor", "", "diamond", 1, "#", "#",
                    "diamond_chestplate");
            shaped("pv:breaking_down_armor/diamond_from_helmet", "diamond_from_armor", "", "diamond", 1, "#", "#",
                    "diamond_helmet");
            shaped("pv:breaking_down_armor/diamond_from_horse_armor", "diamond_from_armor", "", "diamond", 1, "#", "#",
                    "diamond_horse_armor");
            shaped("pv:breaking_down_armor/diamond_from_leggings", "diamond_from_armor", "", "diamond", 1, "#", "#",
                    "diamond_leggings");
            shaped("pv:breaking_down_armor/leather_from_boots", "leather_from_armor", "", "rabbit_hide", 1, "#", "#",
                    "leather_boots");
            shaped("pv:breaking_down_armor/leather_from_hat", "leather_from_armor", "", "rabbit_hide", 1, "#", "#",
                    "leather_helmet");
            shaped("pv:breaking_down_armor/leather_from_horse_armor", "leather_from_armor", "", "rabbit_hide", 1, "#",
                    "#", "leather_horse_armor");
            shaped("pv:breaking_down_armor/leather_from_pants", "leather_from_armor", "", "rabbit_hide", 1, "#", "#",
                    "leather_leggings");
            shaped("pv:breaking_down_armor/leather_from_tunic", "leather_from_armor", "", "rabbit_hide", 1, "#", "#",
                    "leather_chestplate");
            shapeless("pv:brewing/concentrate_crafting/concentrate_of_health", "", "", "pv:concentrate_of_health", 1,
                    "glistering_melon_slice");
            shapeless("pv:brewing/concentrate_crafting/concentrate_of_luck", "", "", "pv:concentrate_of_luck", 1,
                    "pv:four_leaf_clover");
            shapeless("pv:brewing/concentrate_crafting/concentrate_of_vulnerability", "", "",
                    "pv:concentrate_of_vulnerability", 1, "amethyst_shard");
            smelting("pv:brewing/concentrate_smelting/concentrate_of_breath_lapis", "concentrate_of_breath", "",
                    "lapis_lazuli", "pv:concentrate_of_breath", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_breath_nautlius", "concentrate_of_breath", "",
                    "nautilus_shell", "pv:concentrate_of_breath", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_buoyancy_pickle", "concentrate_of_buoyancy", "",
                    "sea_pickle", "pv:concentrate_of_buoyancy", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_buoyancy_pufferfish", "concentrate_of_buoyancy",
                    "", "pufferfish", "pv:concentrate_of_buoyancy", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_darkness", "", "", "echo_shard",
                    "pv:concentrate_of_darkness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_glowing", "", "", "glow_berries",
                    "pv:concentrate_of_glowing", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_harm", "", "", "nether_wart",
                    "pv:concentrate_of_harm", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_health", "", "", "glistering_melon_slice",
                    "pv:concentrate_of_health", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_invisibility", "", "", "ender_pearl",
                    "pv:concentrate_of_invisibility", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_largeness", "", "", "crimson_fungus",
                    "pv:concentrate_of_largeness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_leaping", "", "",
                    "frogspawn|rabbit_hide|big_dripleaf", "pv:concentrate_of_leaping", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_luck", "", "", "pv:four_leaf_clover",
                    "pv:concentrate_of_luck", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_mining_fatigue", "", "",
                    "prismarine_crystals|prismarine_shard", "pv:concentrate_of_mining_fatigue", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_mining_fatigue_mushrooms", "", "",
                    "pv:brown_mushroom_cluster", "pv:concentrate_of_mining_fatigue", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_mining_speed", "", "", "golden_apple",
                    "pv:concentrate_of_mining_speed", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_ooze", "", "", "slime_ball",
                    "pv:concentrate_of_ooze", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_poison", "", "", "poisonous_potato|spider_eye",
                    "pv:concentrate_of_poison", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_regeneration_chorus",
                    "concentrate_of_regeneration", "", "popped_chorus_fruit", "pv:concentrate_of_regeneration", 1, 5F,
                    200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_regeneration_ghast_tear",
                    "concentrate_of_regeneration", "", "popped_chorus_fruit", "pv:concentrate_of_regeneration", 1, 5F,
                    200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_slow_fall", "", "", "phantom_membrane",
                    "pv:concentrate_of_slow_fall", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_slowness", "", "", "ink_sac",
                    "pv:concentrate_of_slowness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_smallness", "", "", "warped_fungus",
                    "pv:concentrate_of_smallness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_speed", "", "", "glow_ink_sac",
                    "pv:concentrate_of_speed", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_strength", "", "", "blaze_rod", "blaze_powder", 1,
                    5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_toughness_shulker", "concentrate_of_toughness",
                    "", "shulker_shell", "pv:concentrate_of_toughness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_toughness_turtle", "concentrate_of_toughness", "",
                    "turtle_scute", "pv:concentrate_of_toughness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_vision", "", "", "golden_carrot",
                    "pv:concentrate_of_vision", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_vulnerability", "", "", "amethyst_shard",
                    "pv:concentrate_of_vulnerability", 1, 5F, 100);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_weakness", "", "", "armadillo_scute",
                    "pv:concentrate_of_weakness", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_weaving", "", "", "cobweb",
                    "pv:concentrate_of_weaving", 1, 5F, 200);
            smelting("pv:brewing/concentrate_smelting/concentrate_of_wind", "", "", "breeze_rod",
                    "pv:concentrate_of_wind", 1, 5F, 200);
            shaped("pv:brewing/glistering_beetroot", "", "", "pv:glistering_beetroot", 1, "###,#X#,###", "#",
                    "gold_nugget", "X", "beetroot");
            shaped("pv:brewing/warped_wart_block", "", "", "warped_wart_block", 1, "###,###,###", "#",
                    "pv:corrupted_wart");
            shaped("pv:brown_clay", "clay", "", "pv:brown_clay", 1, "###,###,###", "#", "pv:brown_clay_ball");
            shapeless("pv:brown_clay_ball", "", "", "pv:brown_clay_ball", 9, "pv:brown_clay");
            shapeless("pv:brown_mushrooms_from_cluster", "", "", "brown_mushroom", 3, "pv:brown_mushroom_cluster");
            shaped("pv:building_blocks/chiseled_terracotta", "terracotta", "", "pv:chiseled_terracotta", 2, "S,S", "S",
                    "pv:terracotta_brick_slab");
            stonecutting("pv:building_blocks/chiseled_terracotta_from_stonecutting", "terracotta",
                    "terracotta|pv:terracotta_bricks", "pv:chiseled_terracotta", 1);
            shaped("pv:building_blocks/cut_lapis", "lapis", "", "pv:cut_lapis", 8, "##,##", "#", "lapis_block");
            stonecutting("pv:building_blocks/cut_lapis_from_stonecutting", "lapis", "lapis_block", "pv:cut_lapis", 2);
            shaped("pv:building_blocks/cut_lapis_slab", "lapis", "", "pv:cut_lapis_slab", 6, "###", "#",
                    "pv:cut_lapis");
            stonecutting("pv:building_blocks/cut_lapis_slab_from_block_stonecutting", "lapis", "lapis_block",
                    "pv:cut_lapis_slab", 4);
            stonecutting("pv:building_blocks/cut_lapis_slab_from_stonecutting", "lapis", "pv:cut_lapis",
                    "pv:cut_lapis_slab", 2);
            shaped("pv:building_blocks/cut_lapis_stairs", "lapis", "", "pv:cut_lapis_stairs", 4, "#  ,## ,###", "#",
                    "pv:cut_lapis");
            stonecutting("pv:building_blocks/cut_lapis_stairs_from_block_stonecutting", "lapis", "lapis_block",
                    "pv:cut_lapis_stairs", 2);
            stonecutting("pv:building_blocks/cut_lapis_stairs_from_stonecutting", "lapis", "pv:cut_lapis",
                    "pv:cut_lapis_stairs", 1);
            shaped("pv:building_blocks/dripstone_brick_slab", "dripstone", "", "pv:dripstone_brick_slab", 6, "###",
                    "#", "pv:dripstone_bricks");
            stonecutting("pv:building_blocks/dripstone_brick_slab_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone|pv:dripstone_bricks", "pv:dripstone_brick_slab", 2);
            shaped("pv:building_blocks/dripstone_brick_stairs", "dripstone", "", "pv:dripstone_brick_stairs", 4,
                    "#  ,## ,###", "#", "pv:dripstone_bricks");
            stonecutting("pv:building_blocks/dripstone_brick_stairs_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone|pv:dripstone_bricks", "pv:dripstone_brick_stairs", 1);
            shaped("pv:building_blocks/dripstone_brick_wall", "dripstone", "", "pv:dripstone_brick_wall", 6, "###,###",
                    "#", "pv:dripstone_bricks");
            stonecutting("pv:building_blocks/dripstone_brick_wall_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone|pv:dripstone_bricks", "pv:dripstone_brick_wall", 1);
            shaped("pv:building_blocks/dripstone_bricks", "dripstone", "", "pv:dripstone_bricks", 4, "SS,SS", "S",
                    "pv:polished_dripstone");
            stonecutting("pv:building_blocks/dripstone_bricks_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone", "pv:dripstone_bricks", 1);
            smelting("pv:building_blocks/dripstone_from_smelting", "dripstone", "",
                    "pv:brown_clay|pv:brown_clay_bricks", "dripstone_block", 1, 0F, 100);
            shaped("pv:building_blocks/dripstone_pillar", "dripstone", "", "pv:dripstone_pillar", 2, "S,S", "S",
                    "pv:polished_dripstone");
            stonecutting("pv:building_blocks/dripstone_pillar_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone", "pv:dripstone_pillar", 1);
            smelting("pv:building_blocks/dripstone_slab_from_smelting", "dripstone", "", "pv:brown_clay_brick_slab",
                    "pv:dripstone_slab", 1, 0F, 100);
            smelting("pv:building_blocks/dripstone_stairs_from_smelting", "dripstone", "",
                    "pv:brown_clay_brick_stairs", "pv:dripstone_stairs", 1, 0F, 100);
            smelting("pv:building_blocks/dripstone_wall_from_smelting", "dripstone", "", "pv:brown_clay_brick_wall",
                    "pv:dripstone_stairs", 1, 0F, 100);
            shaped("pv:building_blocks/polished_dripstone", "dripstone", "", "pv:polished_dripstone", 4, "SS,SS", "S",
                    "dripstone_block");
            shaped("pv:building_blocks/polished_dripstone_slab", "dripstone", "", "pv:polished_dripstone_slab", 6,
                    "###", "#", "pv:polished_dripstone");
            stonecutting("pv:building_blocks/polished_dripstone_slab_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone", "pv:polished_dripstone_slab", 2);
            shaped("pv:building_blocks/polished_dripstone_stairs", "dripstone", "", "pv:polished_dripstone_stairs", 4,
                    "#  ,## ,###", "#", "pv:polished_dripstone");
            stonecutting("pv:building_blocks/polished_dripstone_stairs_from_stonecutting", "dripstone",
                    "dripstone_block|pv:polished_dripstone", "pv:polished_dripstone_stairs", 1);
            shaped("pv:building_blocks/polished_stone", "", "", "pv:polished_stone", 4, "SS,SS", "S", "stone");
            stonecutting("pv:building_blocks/polished_stone_from_stonecutting", "",
                    "cobblestone|stone|pv:polished_stone", "pv:polished_stone", 1);
            shaped("pv:building_blocks/polished_stone_slab", "", "", "pv:polished_stone_slab", 6, "###", "#",
                    "pv:polished_stone");
            stonecutting("pv:building_blocks/polished_stone_slab_from_stonecutting", "",
                    "cobblestone|stone|pv:polished_stone", "pv:polished_stone_slab", 2);
            shaped("pv:building_blocks/polished_stone_stairs", "", "", "pv:polished_stone_stairs", 4, "#  ,## ,###",
                    "#", "pv:polished_stone");
            stonecutting("pv:building_blocks/polished_stone_stairs_from_stonecutting", "",
                    "cobblestone|stone|pv:polished_stone", "pv:polished_stone_stairs", 3);
            shaped("pv:building_blocks/terracotta_brick_slab", "terracotta", "", "pv:terracotta_brick_slab", 6, "###",
                    "#", "pv:terracotta_bricks");
            stonecutting("pv:building_blocks/terracotta_brick_slab_from_stonecutting", "terracotta",
                    "terracotta|pv:terracotta_bricks", "pv:terracotta_brick_slab", 2);
            shaped("pv:building_blocks/terracotta_brick_stairs", "terracotta", "", "pv:terracotta_brick_stairs", 4,
                    "#  ,## ,###", "#", "pv:terracotta_bricks");
            stonecutting("pv:building_blocks/terracotta_brick_stairs_from_stonecutting", "terracotta",
                    "terracotta|pv:terracotta_bricks", "pv:terracotta_brick_stairs", 1);
            shaped("pv:building_blocks/terracotta_brick_wall", "terracotta", "", "pv:terracotta_brick_wall", 6,
                    "###,###", "#", "pv:terracotta_bricks");
            stonecutting("pv:building_blocks/terracotta_brick_wall_from_stonecutting", "terracotta",
                    "terracotta|pv:terracotta_bricks", "pv:terracotta_brick_wall", 1);
            shaped("pv:building_blocks/terracotta_bricks", "terracotta", "", "pv:terracotta_bricks", 4, "SS,SS", "S",
                    "terracotta");
            stonecutting("pv:building_blocks/terracotta_bricks_from_stonecutting", "terracotta", "terracotta",
                    "pv:terracotta_bricks", 1);
            smelting("pv:coloured_blocks/black_dye_from_bone_smelting", "", "", "bone", "black_dye", 1, 0.1F, 200);
            shapeless("pv:coloured_blocks/dye_combining/black_white_to_gray_dye", "dye_util", "", "gray_dye", 2,
                    "black_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/blue_brown_to_black_dye", "dye_util", "", "black_dye", 2,
                    "blue_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/blue_cyan_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "blue_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/blue_gray_to_gray_dye", "dye_util", "", "gray_dye", 2,
                    "blue_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/blue_lightgray_to_lightblue_dye", "dye_util", "",
                    "light_blue_dye", 2, "blue_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/blue_lime_to_cyan_dye", "dye_util", "", "cyan_dye", 2,
                    "lime_dye", "blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/blue_pink_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "blue_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/brown_gray_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "gray_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/brown_lightgray_to_red_dye", "dye_util", "", "red_dye", 2,
                    "light_gray_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/brown_white_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "white_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/cyan_brown_to_black_dye", "dye_util", "", "black_dye", 2,
                    "cyan_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/cyan_gray_to_green_dye", "dye_util", "", "green_dye", 2,
                    "cyan_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/cyan_lightgray_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "cyan_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/cyan_pink_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "cyan_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/cyan_white_to_lightblue_dye", "dye_util", "", "light_blue_dye",
                    2, "cyan_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/gray_white_to_lightgray_dye", "dye_util", "", "light_gray_dye",
                    2, "gray_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/green_blue_to_cyan_dye", "dye_util", "", "cyan_dye", 1,
                    "green_dye", "blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/green_gray_to_black_dye", "dye_util", "", "black_dye", 2,
                    "green_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/green_lightblue_to_cyan_dye", "dye_util", "", "cyan_dye", 2,
                    "green_dye", "light_blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/green_lightgray_to_green_dye", "dye_util", "", "green_dye", 2,
                    "green_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/green_purple_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "green_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/green_white_to_lime_dye", "dye_util", "", "lime_dye", 2,
                    "green_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_black_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "light_blue_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_cyan_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "light_blue_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_gray_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "light_blue_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_lightgray_to_gray_dye", "dye_util", "", "gray_dye",
                    2, "light_blue_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_lime_to_cyan_dye", "dye_util", "", "cyan_dye", 2,
                    "light_blue_dye", "lime_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_magenta_to_purple_dye", "dye_util", "", "purple_dye",
                    2, "light_blue_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_orange_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "light_blue_dye", "orange_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_pink_to_magenta_dye", "dye_util", "", "magenta_dye",
                    2, "light_blue_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_red_to_magenta_dye", "dye_util", "", "magenta_dye",
                    2, "light_blue_dye", "red_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightblue_white_to_lightgray_dye", "dye_util", "",
                    "light_gray_dye", 2, "light_blue_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/lightgray_black_to_gray_dye", "dye_util", "", "gray_dye", 2,
                    "light_gray_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_black_to_green_dye", "dye_util", "", "green_dye", 2,
                    "lime_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_blue_to_cyan_dye", "dye_util", "", "cyan_dye", 2,
                    "lime_dye", "blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_brown_to_green_dye", "dye_util", "", "green_dye", 2,
                    "lime_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_cyan_to_green_dye", "dye_util", "", "green_dye", 2,
                    "lime_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_gray_to_green_dye", "dye_util", "", "green_dye", 2,
                    "lime_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_lightgray_to_green_dye", "dye_util", "", "green_dye", 2,
                    "lime_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_magenta_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "lime_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_orange_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "lime_dye", "orange_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_pink_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "lime_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_purple_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "lime_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_red_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "lime_dye", "red_dye");
            shapeless("pv:coloured_blocks/dye_combining/lime_white_to_yellow_dye", "dye_util", "", "yellow_dye", 2,
                    "lime_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_black_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "magenta_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_blue_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "blue_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_brown_to_red_dye", "dye_util", "", "red_dye", 2,
                    "brown_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_cyan_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "magenta_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_gray_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "magenta_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_green_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "magenta_dye", "green_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_lightgray_to_purple_dye", "dye_util", "", "purple_dye",
                    2, "magenta_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_orange_to_red_dye", "dye_util", "", "red_dye", 2,
                    "orange_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_red_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "magenta_dye", "red_dye");
            shapeless("pv:coloured_blocks/dye_combining/magenta_white_to_pink_dye", "dye_util", "", "pink_dye", 2,
                    "white_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_black_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "orange_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_blue_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "orange_dye", "blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_cyan_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "orange_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_gray_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "orange_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_green_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "orange_dye", "green_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_lightgray_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "orange_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_purple_to_red_dye", "dye_util", "", "red_dye", 2,
                    "orange_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/orange_white_to_yellow_dye", "dye_util", "", "yellow_dye", 2,
                    "orange_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/pink_black_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "black_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/pink_brown_to_red_dye", "dye_util", "", "red_dye", 2,
                    "pink_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/pink_gray_to_magenta_dye", "dye_util", "", "magenta_dye", 2,
                    "pink_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/pink_green_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "pink_dye", "green_dye");
            shapeless("pv:coloured_blocks/dye_combining/pink_lightgray_to_magenta_dye", "dye_util", "", "magenta_dye",
                    2, "pink_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/pink_orange_to_red_dye", "dye_util", "", "red_dye", 2,
                    "orange_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_brown_to_black_dye", "dye_util", "", "black_dye", 2,
                    "purple_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_cyan_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "cyan_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_gray_to_black_dye", "dye_util", "", "black_dye", 2,
                    "purple_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_lightblue_to_blue_dye", "dye_util", "", "blue_dye", 2,
                    "light_blue_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_lightgray_to_purple_dye", "dye_util", "", "purple_dye",
                    2, "purple_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_orange_to_red_dye", "dye_util", "", "red_dye", 2,
                    "orange_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/purple_white_to_magenta_dye", "dye_util", "", "magenta_dye", 2,
                    "purple_dye", "white_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_black_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "red_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_blue_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "red_dye", "blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_cyan_to_purple_dye", "dye_util", "", "purple_dye", 2,
                    "red_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_gray_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "red_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_green_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "red_dye", "green_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_lightgray_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "red_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_pink_to_magenta_dye", "dye_util", "", "magenta_dye", 2,
                    "red_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/red_white_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "white_dye", "red_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_black_to_brown_dye", "dye_util", "", "brown_dye", 2,
                    "yellow_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_black_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "yellow_dye", "black_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_blue_to_green_dye", "dye_util", "", "green_dye", 2,
                    "yellow_dye", "blue_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_brown_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "yellow_dye", "brown_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_cyan_to_green_dye", "dye_util", "", "green_dye", 2,
                    "yellow_dye", "cyan_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_gray_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "yellow_dye", "gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_green_to_lime_dye", "dye_util", "", "lime_dye", 2,
                    "green_dye", "yellow_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_lightblue_to_lime_dye", "dye_util", "", "lime_dye", 2,
                    "light_blue_dye", "yellow_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_lightgray_to_orange_dye", "dye_util", "", "orange_dye",
                    2, "yellow_dye", "light_gray_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_magenta_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "yellow_dye", "magenta_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_pink_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "yellow_dye", "pink_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_purple_to_red_dye", "dye_util", "", "red_dye", 2,
                    "yellow_dye", "purple_dye");
            shapeless("pv:coloured_blocks/dye_combining/yellow_red_to_orange_dye", "dye_util", "", "orange_dye", 2,
                    "yellow_dye", "red_dye");
            shapeless("pv:coloured_blocks/green_dye_from_clovers", "", "", "green_dye", 1, "pv:clovers");
            shapeless("pv:coloured_blocks/plain_terracotta_from_coloured", "stained_terracotta", "", "terracotta", 1,
                    "black_terracotta|gray_terracotta|light_gray_terracotta|white_terracotta|pink_terracotta|red_terracotta|magenta_terracotta|purple_terracotta|blue_terracotta|light_blue_terracotta|cyan_terracotta|green_terracotta|lime_terracotta|yellow_terracotta|orange_terracotta|brown_terracotta");
            shapeless("pv:farming/wheat_seeds_from_grass", "wheat", "", "wheat_seeds", 1, "pv:wheat_grass");
            shapeless("pv:farming/wheat_seeds_from_wheat", "wheat", "", "wheat_seeds", 2, "pv:wild_wheat|wheat");
            shapeless("pv:inventory_management/amethyst_back_to_shards", "", "", "amethyst_shard", 4, "amethyst_block");
            shapeless("pv:inventory_management/brick_block_to_bricks", "brick_blocks", "", "brick", 4, "bricks");
            shapeless("pv:inventory_management/cobble_from_andesite", "stone_variants", "", "cobblestone", 1,
                    "andesite");
            shapeless("pv:inventory_management/cobble_from_deepslate", "stone_variants", "", "cobbled_deepslate", 1,
                    "deepslate");
            shapeless("pv:inventory_management/cobble_from_diorite", "stone_variants", "", "cobblestone", 2, "diorite");
            shapeless("pv:inventory_management/cobble_from_dripstone", "stone_variants", "", "cobblestone", 1,
                    "dripstone_block");
            shapeless("pv:inventory_management/cobble_from_granite", "stone_variants", "", "cobblestone", 1, "granite");
            shaped("pv:inventory_management/cobble_from_gravel", "stone_from_gravel", "", "cobblestone", 2, "XX,XX",
                    "X", "gravel");
            shapeless("pv:inventory_management/cobble_from_tuff", "stone_variants", "", "cobblestone", 1, "tuff");
            shapeless("pv:inventory_management/dirt_from_brown_mud", "dirts_to_dirt", "", "dirt", 1, "pv:brown_mud");
            shapeless("pv:inventory_management/dirt_from_coarse_dirt", "dirts_to_dirt", "", "dirt", 1, "coarse_dirt");
            shapeless("pv:inventory_management/dirt_from_mud", "dirts_to_dirt", "", "dirt", 1, "pv:gray_mud");
            shapeless("pv:inventory_management/dirt_from_packed_mud", "dirts_to_dirt", "", "dirt", 1, "pv:brown_clay");
            shapeless("pv:inventory_management/dirt_from_rooted_dirt", "dirts_to_dirt", "", "dirt", 1, "rooted_dirt");
            shapeless("pv:inventory_management/quartz_back_to_shards", "quartz_block", "", "quartz", 4, "quartz_block");
            shaped("pv:inventory_management/repeater_easier", "", "", "repeater", 1, "# #,/#/,SSS", "#", "redstone",
                    "/", "stick", "S", "stone");
            shapeless("pv:inventory_management/sandstone_to_sand", "", "", "sand", 4, "sandstone");
            shapeless("pv:inventory_management/saplings_to_sticks", "sticks", "", "stick", 1, "#saplings");
            shaped("pv:inventory_management/stick_from_logs", "sticks", "", "stick", 16, "#,#", "#", "#logs");
            shapeless("pv:inventory_management/wool_to_string", "", "", "string", 4, "#wool");
            blasting("pv:smelting_additions/brick_from_blasting", "", "", "clay_ball", "brick", 1, 0.3F, 60);
            blasting("pv:smelting_additions/copper_block_from_blasting_raw_copper_block", "copper_ingot", "",
                    "raw_copper_block", "copper_block", 1, 6.3F, 900);
            smelting("pv:smelting_additions/copper_block_from_smelting_raw_copper_block", "copper_ingot", "",
                    "raw_copper_block", "copper_block", 1, 6.3F, 1800);
            blasting("pv:smelting_additions/gold_block_from_blasting_raw_gold_block", "gold_ingot", "",
                    "raw_gold_block", "gold_block", 1, 6.3F, 900);
            smelting("pv:smelting_additions/gold_block_from_smelting_raw_gold_block", "gold_ingot", "",
                    "raw_gold_block", "gold_block", 1, 6.3F, 1800);
            blasting("pv:smelting_additions/gold_ingot_from_armor_blasting", "", "",
                    "golden_helmet|golden_leggings|golden_boots|golden_chestplate|golden_horse_armor", "gold_ingot", 1,
                    0.1F, 100);
            smelting("pv:smelting_additions/gold_ingot_from_armor_smelting", "", "",
                    "golden_helmet|golden_leggings|golden_boots|golden_chestplate|golden_horse_armor", "gold_ingot", 1,
                    0.1F, 200);
            blasting("pv:smelting_additions/iron_block_from_blasting_raw_iron_block", "iron_ingot", "",
                    "raw_iron_block", "iron_block", 1, 6.3F, 900);
            smelting("pv:smelting_additions/iron_block_from_smelting_raw_iron_block", "iron_ingot", "",
                    "raw_iron_block", "iron_block", 1, 6.3F, 1800);
            blasting("pv:smelting_additions/iron_ingot_from_armor_basting", "", "",
                    "iron_helmet|iron_leggings|iron_boots|iron_chestplate|iron_horse_armor|iron_trapdoor|iron_door|compass|bucket|cauldron|damaged_anvil",
                    "iron_ingot", 1, 0.1F, 100);
            blasting("pv:smelting_additions/iron_ingot_from_armor_blasting", "", "",
                    "iron_helmet|iron_chestplate|iron_leggings|iron_boots|iron_horse_armor|bucket|cauldron|compass",
                    "iron_ingot", 1, 0.3F, 100);
            smelting("pv:smelting_additions/iron_ingot_from_armor_smelting", "", "",
                    "iron_helmet|iron_leggings|iron_boots|iron_chestplate|iron_horse_armor|iron_trapdoor|iron_door|compass|bucket|cauldron|damaged_anvil",
                    "iron_ingot", 1, 0.1F, 200);
            blasting("pv:smelting_additions/nether_brick_from_blasting", "", "", "netherrack", "nether_brick", 1, 0.1F,
                    60);
            smelting("pv:smelting_additions/smooth_quartz_slab_from_smelting", "", "", "quartz_slab",
                    "smooth_quartz_slab", 1, 0.1F, 120);
            smelting("pv:smelting_additions/smooth_quartz_stairs_from_smelting", "", "", "quartz_stairs",
                    "smooth_quartz_stairs", 1, 0.1F, 120);
            smelting("pv:smelting_additions/smooth_red_sandstone_slab_from_smelting", "", "", "red_sandstone_slab",
                    "smooth_red_sandstone_slab", 1, 0.1F, 120);
            smelting("pv:smelting_additions/smooth_red_sandstone_stairs_from_smelting", "", "", "red_sandstone_stairs",
                    "smooth_red_sandstone_stairs", 1, 0.1F, 120);
            smelting("pv:smelting_additions/smooth_sandstone_slab_from_smelting", "", "", "sandstone_slab",
                    "smooth_sandstone_slab", 1, 0.1F, 120);
            smelting("pv:smelting_additions/smooth_sandstone_stairs_from_smelting", "", "", "sandstone_stairs",
                    "smooth_sandstone_stairs", 1, 0.1F, 120);
            smelting("pv:smelting_additions/smooth_stone_slab_from_smelting", "", "", "stone_slab",
                    "smooth_stone_slab", 1, 0.1F, 120);
            smelting("pv:smelting_additions/stone_from_gravel_smelting", "", "", "gravel", "stone", 1, 0.1F, 180);
            smelting("pv:smelting_additions/stone_slab_from_smelting", "", "", "cobblestone_slab", "stone_slab", 1,
                    0.1F, 120);
            smelting("pv:smelting_additions/stone_stairs_from_smelting", "", "", "cobblestone_stairs", "stone_stairs",
                    1, 0.1F, 120);
            shaped("pv:wood_slab_combining/acacia_slab", "acacia", "", "acacia_planks", 1, "#,#", "#", "acacia_slab");
            shaped("pv:wood_slab_combining/bamboo_slab", "bamboo", "", "bamboo_planks", 1, "#,#", "#", "bamboo_slab");
            shaped("pv:wood_slab_combining/birch_slab", "birch", "", "birch_planks", 1, "#,#", "#", "birch_slab");
            shaped("pv:wood_slab_combining/cherry_slab", "cherry", "", "cherry_planks", 1, "#,#", "#", "cherry_slab");
            shaped("pv:wood_slab_combining/crimson_slab", "crimson", "", "crimson_planks", 1, "#,#", "#",
                    "crimson_slab");
            shaped("pv:wood_slab_combining/dark_oak_slab", "dark", "", "dark_oak_planks", 1, "#,#", "#",
                    "dark_oak_slab");
            shaped("pv:wood_slab_combining/jungle_slab", "jungle", "", "jungle_planks", 1, "#,#", "#", "jungle_slab");
            shaped("pv:wood_slab_combining/mangrove_slab", "mangrove", "", "mangrove_planks", 1, "#,#", "#",
                    "mangrove_slab");
            shaped("pv:wood_slab_combining/oak_slab", "oak", "", "oak_planks", 1, "#,#", "#", "oak_slab");
            shaped("pv:wood_slab_combining/spruce_slab", "spruce", "", "spruce_planks", 1, "#,#", "#", "spruce_slab");
            shaped("pv:wood_slab_combining/warped_slab", "warped", "", "warped_planks", 1, "#,#", "#", "warped_slab");
            RecipeUnlocks.write(this.advancementOutput, this.output.lookup(Registries.RECIPE), this.registries);
        }

        private void shaped(String id, String group, String category, String result, int count, String rows, String... keys) {
            Map<Character, Ingredient> key = new LinkedHashMap<>();
            for (int i = 0; i < keys.length; i += 2) key.put(keys[i].charAt(0), ingredient(keys[i + 1]));
            save(id, new ShapedRecipe(new Recipe.CommonInfo(true), crafting(category, group), ShapedRecipePattern.of(key, rows.split(",")), stack(result, count)));
        }

        private void shapeless(String id, String group, String category, String result, int count, String... ingredients) {
            save(id, new ShapelessRecipe(new Recipe.CommonInfo(true), crafting(category, group), stack(result, count),
                    Arrays.stream(ingredients).map(this::ingredient).toList()));
        }

        private void smelting(String id, String group, String category, String ingredient, String result, int count, float xp, int time) {
            save(id, new SmeltingRecipe(new Recipe.CommonInfo(true), cooking(category, group), ingredient(ingredient), stack(result, count), xp, time));
        }

        private void blasting(String id, String group, String category, String ingredient, String result, int count, float xp, int time) {
            save(id, new BlastingRecipe(new Recipe.CommonInfo(true), cooking(category, group), ingredient(ingredient), stack(result, count), xp, time));
        }

        private void stonecutting(String id, String group, String ingredient, String result, int count) {
            save(id, new StonecutterRecipe(new Recipe.CommonInfo(true), ingredient(ingredient), stack(result, count)));
        }

        private void transmute(String id, String group, String category, String input, String material, String result) {
            save(id, new TransmuteRecipe(new Recipe.CommonInfo(true), crafting(category, group), ingredient(input), ingredient(material),
                    TransmuteRecipe.DEFAULT_MATERIAL_COUNT, new TransmuteResult(item(result)), false));
        }

        private void save(String id, Recipe<?> recipe) {
            this.output.accept(ResourceKey.create(Registries.RECIPE, id(id)), recipe, null);
        }

        private static CraftingRecipe.CraftingBookInfo crafting(String category, String group) {
            return new CraftingRecipe.CraftingBookInfo(category.isEmpty() ? CraftingBookCategory.MISC : CraftingBookCategory.valueOf(category.toUpperCase(Locale.ROOT)), group);
        }

        private static AbstractCookingRecipe.CookingBookInfo cooking(String category, String group) {
            return new AbstractCookingRecipe.CookingBookInfo(category.isEmpty() ? CookingBookCategory.MISC : CookingBookCategory.valueOf(category.toUpperCase(Locale.ROOT)), group);
        }

        private Ingredient ingredient(String spec) {
            if (spec.startsWith("#")) return this.tag(TagKey.create(Registries.ITEM, id(spec.substring(1))));
            return Ingredient.of(Arrays.stream(spec.split("\\|")).map(VersusRecipes::item));
        }

        private static ItemStackTemplate stack(String id, int count) {
            return new ItemStackTemplate(item(id), count);
        }
    }

    /** An id written without a namespace is vanilla's, "pv:" the mod's. */
    static Identifier id(String id) {
        return id.startsWith("pv:") ? Identifier.fromNamespaceAndPath("players-versus", id.substring(3)) : Identifier.withDefaultNamespace(id);
    }

    /** The block, failing the build on an id nothing registers. */
    static Block block(String id) {
        return BuiltInRegistries.BLOCK.getOptional(id(id)).orElseThrow(() -> new IllegalArgumentException("No block " + id));
    }

    /** The item, failing the build on an id nothing registers. */
    static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(id(id)).orElseThrow(() -> new IllegalArgumentException("No item " + id));
    }
}
