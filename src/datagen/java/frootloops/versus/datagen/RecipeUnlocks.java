package frootloops.versus.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.RecipeUnlockedTrigger;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The advancements that unlock the mod's recipes and vanilla's it changes, one line each: its id (under recipes/), the
 * recipes it gives, its requirements and its criteria. Requirements are groups split by ";" (all of them), each any one
 * of its names; left "" they are any one of the criteria. A criterion is "name=" and: an item, several ("a|b") or a tag
 * ("#planks") in the inventory, any item ("*"), "recipe:" a recipe known, "enter:" a block entered, "trigger:" a trigger
 * with no conditions, or "json:" the game's own JSON. Ids as in VersusRecipes.
 */
final class RecipeUnlocks {
    private final BootstrapContext<Advancement> output;
    private final HolderGetter<Recipe<?>> recipes;
    private final HolderLookup.Provider registries;
    private final RegistryOps<JsonElement> ops;

    private RecipeUnlocks(BootstrapContext<Advancement> output, HolderGetter<Recipe<?>> recipes, HolderLookup.Provider registries) {
        this.output = output;
        this.recipes = recipes;
        this.registries = registries;
        this.ops = RegistryOps.create(JsonOps.INSTANCE, registries);
    }

    static void write(BootstrapContext<Advancement> output, HolderGetter<Recipe<?>> recipes, HolderLookup.Provider registries) {
        new RecipeUnlocks(output, recipes, registries).all();
    }

    private void all() {
            unlock("brewing/blaze_powder", "brewing_stand", "", "has_the_recipe=recipe:blaze_powder",
                    "has_blaze_rod=blaze_rod");
            unlock("brewing/cauldron", "cauldron", "", "has_bottle=glass_bottle", "has_water_bucket=water_bucket",
                    "has_the_recipe=recipe:cauldron");
            unlock("brewing/magma_cream", "magma_cream", "", "has_the_recipe=recipe:magma_cream",
                    "has_magma=magma_block");
            unlock("building_blocks/andesite", "andesite", "", "has_the_recipe=recipe:andesite",
                    "has_andesite=andesite");
            unlock("building_blocks/magma_block", "magma_block", "", "has_the_recipe=recipe:magma_block",
                    "has_magma=magma_block");
            unlock("building_blocks/packed_mud",
                    "pv:brown_clay pv:brown_clay_bricks pv:brown_clay_brick_stairs pv:brown_clay_brick_slab pv:building_blocks/packed_mud_tiles pv:building_blocks/packed_mud_tile_stairs pv:building_blocks/packed_mud_tile_slab pv:building_blocks/terracotta_white_from_mud_smelting",
                    "", "has_the_recipe=recipe:pv:brown_clay", "has_packed_mud=pv:brown_clay",
                    "has_brown_mud=pv:brown_mud");
            unlock("combat/arrow", "arrow", "", "has_feather=feather", "has_flint=flint",
                    "has_the_recipe=recipe:arrow");
            unlock("combat/saddle", "saddle", "", "has_the_recipe=recipe:saddle", "has_leather=leather");
            unlock("combat/shield", "shield", "", "has_iron_ingot=iron_ingot", "has_the_recipe=recipe:shield",
                    "was_hurt=json:{\"trigger\":\"minecraft:entity_hurt_player\",\"conditions\":{\"damage\":{\"taken\":{\"min\":3,\"max\":256},\"blocked\":false}}}");
            unlock("decorations/beehive", "beehive", "", "broke_beehive=trigger:bee_nest_destroyed",
                    "has_honeycomb=honeycomb", "has_the_recipe=recipe:beehive");
            unlock("decorations/cartography_table", "cartography_table",
                    "has_empty_map has_used_map; has_paper has_the_recipe", "has_paper=paper",
                    "has_the_recipe=recipe:cartography_table", "has_used_map=filled_map", "has_empty_map=map");
            unlock("decorations/composter", "composter", "", "has_the_recipe=recipe:composter", "has_wood_slab=*");
            unlock("decorations/ender_chest", "ender_chest", "has_diamonds; has_obsidian has_ender_eye has_the_recipe",
                    "has_ender_eye=ender_eye", "has_the_recipe=recipe:ender_chest", "has_obsidian=obsidian",
                    "has_diamonds=diamond");
            unlock("decorations/iron_bars", "iron_bars", "", "has_found_iron_bars=iron_bars",
                    "has_the_recipe=recipe:iron_bars");
            unlock("decorations/jukebox", "jukebox", "", "has_disc=*", "has_the_recipe=recipe:jukebox");
            unlock("decorations/loom", "loom", "", "has_string=*", "has_the_recipe=recipe:loom");
            unlock("decorations/scaffolding", "scaffolding", "", "has_the_recipe=recipe:scaffolding",
                    "has_string=string");
            unlock("decorations/torch", "torch", "", "has_stick=stick", "has_the_recipe=recipe:torch");
            unlock("misc/ender_eye", "ender_eye", "", "has_the_recipe=recipe:ender_eye",
                    "has_blaze_powder=pv:living_flame");
            unlock("misc/fire_charge", "fire_charge", "", "has_the_recipe=recipe:fire_charge",
                    "has_blaze_rod=blaze_rod");
            unlock("redstone/acacia_button", "acacia_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=acacia_door", "has_trapdoor=acacia_trapdoor", "has_planks=acacia_planks",
                    "has_the_recipe=recipe:acacia_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/acacia_fence_gate", "acacia_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=acacia_door", "has_trapdoor=acacia_trapdoor", "has_planks=acacia_planks",
                    "has_the_recipe=recipe:acacia_button", "knows_what_fences_are=#fences");
            unlock("redstone/acacia_pressure_plate", "acacia_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=acacia_door", "has_trapdoor=acacia_trapdoor", "has_planks=acacia_planks",
                    "has_the_recipe=recipe:acacia_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/bamboo_button", "bamboo_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=bamboo_door", "has_trapdoor=bamboo_trapdoor", "has_planks=bamboo_planks",
                    "has_the_recipe=recipe:bamboo_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/bamboo_fence_gate", "bamboo_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=bamboo_door", "has_trapdoor=bamboo_trapdoor", "has_planks=bamboo_planks",
                    "has_the_recipe=recipe:bamboo_button", "knows_what_fences_are=#fences");
            unlock("redstone/bamboo_pressure_plate", "bamboo_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=bamboo_door", "has_trapdoor=bamboo_trapdoor", "has_planks=bamboo_planks",
                    "has_the_recipe=recipe:bamboo_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/birch_button", "birch_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=birch_door", "has_trapdoor=birch_trapdoor", "has_planks=birch_planks",
                    "has_the_recipe=recipe:birch_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/birch_fence_gate", "birch_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=birch_door", "has_trapdoor=birch_trapdoor", "has_planks=birch_planks",
                    "has_the_recipe=recipe:birch_button", "knows_what_fences_are=#fences");
            unlock("redstone/birch_pressure_plate", "birch_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=birch_door", "has_trapdoor=birch_trapdoor", "has_planks=birch_planks",
                    "has_the_recipe=recipe:birch_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/cherry_button", "cherry_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=cherry_door", "has_trapdoor=cherry_trapdoor", "has_planks=cherry_planks",
                    "has_the_recipe=recipe:cherry_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/cherry_fence_gate", "cherry_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=cherry_door", "has_trapdoor=cherry_trapdoor", "has_planks=cherry_planks",
                    "has_the_recipe=recipe:cherry_button", "knows_what_fences_are=#fences");
            unlock("redstone/cherry_pressure_plate", "cherry_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=cherry_door", "has_trapdoor=cherry_trapdoor", "has_planks=cherry_planks",
                    "has_the_recipe=recipe:cherry_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/crimson_button", "crimson_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=crimson_door", "has_trapdoor=crimson_trapdoor", "has_planks=crimson_planks",
                    "has_the_recipe=recipe:crimson_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/crimson_fence_gate", "crimson_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=crimson_door", "has_trapdoor=crimson_trapdoor", "has_planks=crimson_planks",
                    "has_the_recipe=recipe:crimson_button", "knows_what_fences_are=#fences");
            unlock("redstone/crimson_pressure_plate", "crimson_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=crimson_door", "has_trapdoor=crimson_trapdoor", "has_planks=crimson_planks",
                    "has_the_recipe=recipe:crimson_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/dark_oak_button", "dark_oak_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=dark_oak_door", "has_trapdoor=dark_oak_trapdoor", "has_planks=dark_oak_planks",
                    "has_the_recipe=recipe:dark_oak_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/dark_oak_fence_gate", "dark_oak_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=dark_oak_door", "has_trapdoor=dark_oak_trapdoor", "has_planks=dark_oak_planks",
                    "has_the_recipe=recipe:dark_oak_button", "knows_what_fences_are=#fences");
            unlock("redstone/dark_oak_pressure_plate", "dark_oak_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=dark_oak_door", "has_trapdoor=dark_oak_trapdoor", "has_planks=dark_oak_planks",
                    "has_the_recipe=recipe:dark_oak_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/jungle_button", "jungle_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=jungle_door", "has_trapdoor=jungle_trapdoor", "has_planks=jungle_planks",
                    "has_the_recipe=recipe:jungle_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/jungle_fence_gate", "jungle_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=jungle_door", "has_trapdoor=jungle_trapdoor", "has_planks=jungle_planks",
                    "has_the_recipe=recipe:jungle_button", "knows_what_fences_are=#fences");
            unlock("redstone/jungle_pressure_plate", "jungle_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=jungle_door", "has_trapdoor=jungle_trapdoor", "has_planks=jungle_planks",
                    "has_the_recipe=recipe:jungle_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/lever", "lever", "has_redstone has_the_recipe; has_cobblestone has_the_recipe",
                    "has_cobblestone=cobblestone", "has_redstone=redstone", "has_the_recipe=recipe:lever");
            unlock("redstone/mangrove_button", "mangrove_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=mangrove_door", "has_trapdoor=mangrove_trapdoor", "has_planks=mangrove_planks",
                    "has_the_recipe=recipe:mangrove_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/mangrove_fence_gate", "mangrove_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=mangrove_door", "has_trapdoor=mangrove_trapdoor", "has_planks=mangrove_planks",
                    "has_the_recipe=recipe:mangrove_button", "knows_what_fences_are=#fences");
            unlock("redstone/mangrove_pressure_plate", "mangrove_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=mangrove_door", "has_trapdoor=mangrove_trapdoor", "has_planks=mangrove_planks",
                    "has_the_recipe=recipe:mangrove_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/oak_button", "oak_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=oak_door", "has_trapdoor=oak_trapdoor", "has_planks=oak_planks",
                    "has_the_recipe=recipe:oak_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/oak_fence_gate", "oak_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=oak_door", "has_trapdoor=oak_trapdoor", "has_planks=oak_planks",
                    "has_the_recipe=recipe:oak_button", "knows_what_fences_are=#fences");
            unlock("redstone/oak_pressure_plate", "oak_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=oak_door", "has_trapdoor=oak_trapdoor", "has_planks=oak_planks",
                    "has_the_recipe=recipe:oak_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/pale_oak_button", "pale_oak_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=pale_oak_door", "has_trapdoor=pale_oak_trapdoor", "has_planks=pale_oak_planks",
                    "has_the_recipe=recipe:pale_oak_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/pale_oak_fence_gate", "pale_oak_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=pale_oak_door", "has_trapdoor=pale_oak_trapdoor", "has_planks=pale_oak_planks",
                    "has_the_recipe=recipe:pale_oak_button", "knows_what_fences_are=#fences");
            unlock("redstone/pale_oak_pressure_plate", "pale_oak_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=pale_oak_door", "has_trapdoor=pale_oak_trapdoor", "has_planks=pale_oak_planks",
                    "has_the_recipe=recipe:pale_oak_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/spruce_button", "spruce_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=spruce_door", "has_trapdoor=spruce_trapdoor", "has_planks=spruce_planks",
                    "has_the_recipe=recipe:spruce_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/spruce_fence_gate", "spruce_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=spruce_door", "has_trapdoor=spruce_trapdoor", "has_planks=spruce_planks",
                    "has_the_recipe=recipe:spruce_button", "knows_what_fences_are=#fences");
            unlock("redstone/spruce_pressure_plate", "spruce_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=spruce_door", "has_trapdoor=spruce_trapdoor", "has_planks=spruce_planks",
                    "has_the_recipe=recipe:spruce_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/stone_button", "stone_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_stone", "has_door=#doors",
                    "has_trapdoor=#trapdoors", "has_stone=stone", "has_the_recipe=recipe:stone_button");
            unlock("redstone/stone_pressure_plate", "stone_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=iron_door", "has_trapdoor=iron_trapdoor", "has_planks=stone",
                    "has_the_recipe=recipe:stone_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("redstone/target", "target", "has_redstone has_the_recipe; has_hay_block has_the_recipe",
                    "has_hay_block=hay_block", "has_redstone=redstone", "has_the_recipe=recipe:target");
            unlock("redstone/tripwire_hook", "tripwire_hook", "", "has_tripwire_hook=tripwire_hook",
                    "has_the_recipe=recipe:tripwire_hook", "shot_crossbow=trigger:shot_crossbow");
            unlock("redstone/warped_button", "warped_button",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are",
                    "has_door=warped_door", "has_trapdoor=warped_trapdoor", "has_planks=warped_planks",
                    "has_the_recipe=recipe:warped_button", "knows_what_buttons_are=#buttons");
            unlock("redstone/warped_fence_gate", "warped_fence_gate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_fences_are",
                    "has_door=warped_door", "has_trapdoor=warped_trapdoor", "has_planks=warped_planks",
                    "has_the_recipe=recipe:warped_button", "knows_what_fences_are=#fences");
            unlock("redstone/warped_pressure_plate", "warped_pressure_plate",
                    "has_the_recipe has_trapdoor has_door; has_the_recipe has_planks knows_what_buttons_are knows_what_pressure_plates_are",
                    "has_door=warped_door", "has_trapdoor=warped_trapdoor", "has_planks=warped_planks",
                    "has_the_recipe=recipe:warped_button", "knows_what_buttons_are=#buttons",
                    "knows_what_pressure_plates_are=#wooden_pressure_plates");
            unlock("tools/brush", "brush", "", "has_the_recipe=recipe:brush", "has_ingredients=copper_ingot|feather");
            unlock("tools/spyglass", "spyglass", "has_the_recipe has_gold; has_the_recipe has_glass has_glass_pane",
                    "has_glass=glass", "has_glass_pane=glass_pane", "has_the_recipe=recipe:spyglass",
                    "has_gold=gold_ingot");
            unlock("tools/stone_axe", "stone_axe", "", "has_the_recipe=recipe:stone_axe", "has_ingredients=*",
                    "has_cobblestone=cobblestone");
            unlock("tools/stone_hoe", "stone_hoe", "", "has_the_recipe=recipe:stone_hoe", "has_ingredients=*",
                    "has_cobblestone=cobblestone");
            unlock("tools/stone_pickaxe", "stone_pickaxe", "", "has_the_recipe=recipe:stone_pickaxe",
                    "has_ingredients=*", "has_cobblestone=cobblestone");
            unlock("tools/stone_shovel", "stone_shovel", "", "has_the_recipe=recipe:stone_shovel", "has_ingredients=*",
                    "has_cobblestone=cobblestone");
            unlock("transportation/acacia_boat", "acacia_boat", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:acacia_boat", "in_water=enter:water", "has_planks=acacia_planks");
            unlock("transportation/acacia_chest_boat", "acacia_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:acacia_chest_boat", "has_chest=chest",
                    "has_the_boat_recipe=recipe:acacia_boat");
            unlock("transportation/bamboo_chest_raft", "bamboo_raft",
                    "has_the_recipe has_the_raft_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:bamboo_chest_raft", "has_chest=chest",
                    "has_the_raft_recipe=recipe:bamboo_raft");
            unlock("transportation/bamboo_raft", "bamboo_raft", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:bamboo_raft", "in_water=enter:water", "has_planks=bamboo_planks");
            unlock("transportation/birch_boat", "birch_boat", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:birch_boat", "in_water=enter:water", "has_planks=birch_planks");
            unlock("transportation/birch_chest_boat", "birch_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:birch_chest_boat", "has_chest=chest",
                    "has_the_boat_recipe=recipe:birch_boat");
            unlock("transportation/cherry_boat", "cherry_boat", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:cherry_boat", "in_water=enter:water", "has_planks=cherry_planks");
            unlock("transportation/cherry_chest_boat", "cherry_boat",
                    "has_the_recipe has_the_raft_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:cherry_chest_boat", "has_chest=chest",
                    "has_the_raft_recipe=recipe:cherry_boat");
            unlock("transportation/dark_oak_boat", "dark_oak_boat",
                    "has_the_recipe in_water; has_the_recipe has_planks", "has_the_recipe=recipe:dark_oak_boat",
                    "in_water=enter:water", "has_planks=dark_oak_planks");
            unlock("transportation/dark_oak_chest_boat", "dark_oak_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:dark_oak_chest_boat", "has_chest=chest",
                    "has_the_boat_recipe=recipe:dark_oak_boat");
            unlock("transportation/jungle_boat", "jungle_boat", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:jungle_boat", "in_water=enter:water", "has_planks=jungle_planks");
            unlock("transportation/jungle_chest_boat", "jungle_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:jungle_chest_boat", "has_chest=chest",
                    "has_the_boat_recipe=recipe:jungle_boat");
            unlock("transportation/mangrove_boat", "mangrove_boat",
                    "has_the_recipe in_water; has_the_recipe has_planks", "has_the_recipe=recipe:mangrove_boat",
                    "in_water=enter:water", "has_planks=mangrove_planks");
            unlock("transportation/mangrove_chest_boat", "mangrove_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:mangrove_chest_boat", "has_chest=chest",
                    "has_the_boat_recipe=recipe:mangrove_boat");
            unlock("transportation/oak_boat", "oak_boat", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:oak_boat", "in_water=enter:water", "has_planks=oak_planks");
            unlock("transportation/oak_chest_boat", "oak_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:oak_chest_boat", "has_chest=chest", "has_the_boat_recipe=recipe:oak_boat");
            unlock("transportation/pale_oak_boat", "pale_oak_boat",
                    "has_the_recipe in_water; has_the_recipe has_planks", "has_the_recipe=recipe:pale_oak_boat",
                    "in_water=enter:water", "has_planks=pale_oak_planks");
            unlock("transportation/pale_oak_chest_boat", "pale_oak_boat",
                    "has_the_recipe has_the_boat_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:pale_oak_chest_boat", "has_chest=chest",
                    "has_the_boat_recipe=recipe:pale_oak_boat");
            unlock("transportation/spruce_boat", "spruce_boat", "has_the_recipe in_water; has_the_recipe has_planks",
                    "has_the_recipe=recipe:spruce_boat", "in_water=enter:water", "has_planks=spruce_planks");
            unlock("transportation/spruce_chest_boat", "spruce_boat",
                    "has_the_recipe has_the_raft_recipe; has_the_recipe has_chest",
                    "has_the_recipe=recipe:spruce_chest_boat", "has_chest=chest",
                    "has_the_raft_recipe=recipe:spruce_boat");
            unlock("pv:brewing/concentrate_of_breath_lapis",
                    "pv:brewing/concentrate_smelting/concentrate_of_breath_lapis", "", "has_lapis=lapis_lazuli");
            unlock("pv:brewing/concentrate_of_breath_nautilus",
                    "pv:brewing/concentrate_smelting/concentrate_of_breath_nautilus", "",
                    "has_ingredient=nautilus_shell");
            unlock("pv:brewing/concentrate_of_buoyancy_pickle",
                    "pv:brewing/concentrate_smelting/concentrate_of_buoyancy_pickle", "", "has_ingredient=sea_pickle");
            unlock("pv:brewing/concentrate_of_buoyancy_pufferfish",
                    "pv:brewing/concentrate_smelting/concentrate_of_buoyancy_pufferfish", "",
                    "has_ingredient=pufferfish");
            unlock("pv:brewing/concentrate_of_darkness", "pv:brewing/concentrate_smelting/concentrate_of_darkness", "",
                    "has_ingredient=echo_shard");
            unlock("pv:brewing/concentrate_of_glowing", "pv:brewing/concentrate_smelting/concentrate_of_glowing", "",
                    "has_ingredient=glow_berries");
            unlock("pv:brewing/concentrate_of_harm", "pv:brewing/concentrate_smelting/concentrate_of_harm", "",
                    "has_ingredient=nether_wart");
            unlock("pv:brewing/concentrate_of_health",
                    "pv:brewing/concentrate_crafting/concentrate_of_health pv:brewing/concentrate_smelting/concentrate_of_health",
                    "", "has_ingredient=glistering_melon_slice");
            unlock("pv:brewing/concentrate_of_infestation",
                    "pv:brewing/concentrate_smelting/concentrate_of_infestation",
                    "has_ingredient; has_other_ingredient", "has_ingredient=flint",
                    "has_other_ingredient=nether_wart");
            unlock("pv:brewing/concentrate_of_invisibility",
                    "pv:brewing/concentrate_smelting/concentrate_of_invisibility", "", "has_ingredient=ender_pearl");
            unlock("pv:brewing/concentrate_of_largeness", "pv:brewing/concentrate_smelting/concentrate_of_largeness",
                    "", "has_ingredient=crimson_fungus");
            unlock("pv:brewing/concentrate_of_leaping", "pv:brewing/concentrate_smelting/concentrate_of_health", "",
                    "has_ingredient=frogspawn", "has_other_ingredient=big_dripleaf");
            unlock("pv:brewing/concentrate_of_luck",
                    "pv:brewing/concentrate_smelting/concentrate_of_luck pv:brewing/concentrate_crafting/concentrate_of_luck",
                    "", "has_ingredient=pv:four_leaf_clover");
            unlock("pv:brewing/concentrate_of_mining_fatigue",
                    "pv:brewing/concentrate_smelting/concentrate_of_mining_fatigue", "",
                    "has_crystals=prismarine_crystals", "has_shards=prismarine_shard");
            unlock("pv:brewing/concentrate_of_mining_speed",
                    "pv:brewing/concentrate_smelting/concentrate_of_mining_speed", "", "has_ingredient=golden_apple");
            unlock("pv:brewing/concentrate_of_ooze", "pv:brewing/concentrate_smelting/concentrate_of_ooze", "",
                    "has_ingredient=slime_ball");
            unlock("pv:brewing/concentrate_of_poison", "pv:brewing/concentrate_smelting/concentrate_of_poison", "",
                    "has_ingredient=poisonous_potato", "has_other_ingredient=spider_eye");
            unlock("pv:brewing/concentrate_of_regeneration_chorus",
                    "pv:brewing/concentrate_smelting/concentrate_of_regeneration_chorus", "",
                    "has_ingredient=popped_chorus_fruit");
            unlock("pv:brewing/concentrate_of_regeneration_ghast_tear",
                    "pv:brewing/concentrate_smelting/concentrate_of_regeneration_ghast_tear", "",
                    "has_ingredient=ghast_tear");
            unlock("pv:brewing/concentrate_of_slow_fall", "pv:brewing/concentrate_smelting/concentrate_of_slow_fall",
                    "", "has_ingredient=phantom_membrane");
            unlock("pv:brewing/concentrate_of_slowness", "pv:brewing/concentrate_smelting/concentrate_of_slowness", "",
                    "has_ingredient=ink_sac");
            unlock("pv:brewing/concentrate_of_smallness", "pv:brewing/concentrate_smelting/concentrate_of_smallness",
                    "", "has_ingredient=warped_fungus");
            unlock("pv:brewing/concentrate_of_speed", "pv:brewing/concentrate_smelting/concentrate_of_speed", "",
                    "has_ingredient=glow_ink_sac");
            unlock("pv:brewing/concentrate_of_strength", "pv:brewing/concentrate_smelting/concentrate_of_strength", "",
                    "has_ingredient=blaze_rod");
            unlock("pv:brewing/concentrate_of_toughness_shulker",
                    "pv:brewing/concentrate_smelting/concentrate_of_toughness_shulker", "",
                    "has_ingredient=shulker_shell");
            unlock("pv:brewing/concentrate_of_toughness_turtle",
                    "pv:brewing/concentrate_smelting/concentrate_of_toughness_turtle", "",
                    "has_ingredient=turtle_scute");
            unlock("pv:brewing/concentrate_of_vision", "pv:brewing/concentrate_smelting/concentrate_of_vision", "",
                    "has_ingredient=golden_carrot");
            unlock("pv:brewing/concentrate_of_vulnerability",
                    "pv:brewing/concentrate_smelting/concentrate_of_vulnerability", "",
                    "has_ingredient=amethyst_shard");
            unlock("pv:brewing/concentrate_of_vulnerability_crafting",
                    "pv:brewing/concentrate_crafting/concentrate_of_vulnerability", "",
                    "has_ingredient=amethyst_shard");
            unlock("pv:brewing/concentrate_of_weakness", "pv:brewing/concentrate_smelting/concentrate_of_weakness", "",
                    "has_ingredient=armadillo_scute");
            unlock("pv:brewing/concentrate_of_weaving", "pv:brewing/concentrate_smelting/concentrate_of_weaving", "",
                    "has_ingredient=cobweb");
            unlock("pv:brewing/concentrate_of_wind", "pv:brewing/concentrate_smelting/concentrate_of_wind", "",
                    "has_ingredient=breeze_rod");
            unlock("pv:building_blocks/brown_mud", "", "has_mud; has_used_a_bucket", "has_mud=pv:brown_mud",
                    "has_used_a_bucket=trigger:filled_bucket");
            unlock("pv:building_blocks/brown_mud_blocks",
                    "pv:building_blocks/brown_mud_brick_stairs pv:building_blocks/brown_mud_brick_slab pv:building_blocks/brown_mud_brick_wall",
                    "", "has_ingredient=pv:brown_mud");
            unlock("pv:building_blocks/cut_lapis_blocks",
                    "pv:building_blocks/cut_lapis pv:building_blocks/cut_lapis_from_stonecutting pv:building_blocks/cut_lapis_slab pv:building_blocks/cut_lapis_slab_from_block_stonecutting pv:building_blocks/cut_lapis_slab_from_stonecutting pv:building_blocks/cut_lapis_stairs pv:building_blocks/cut_lapis_stairs_from_block_stonecutting pv:building_blocks/cut_lapis_stairs_from_stonecutting",
                    "", "has_the_recipe=recipe:pv:building_blocks/cut_lapis", "has_ingredient=lapis_lazuli");
            unlock("pv:building_blocks/dripstone_blocks",
                    "pv:building_blocks/dripstone_bricks_from_stonecutting pv:building_blocks/dripstone_brick_stairs_from_stonecutting pv:building_blocks/dripstone_brick_slab_from_stonecutting pv:building_blocks/dripstone_brick_wall_from_stonecutting pv:building_blocks/polished_dripstone pv:building_blocks/polished_dripstone_stairs pv:building_blocks/polished_dripstone_slab pv:building_blocks/dripstone_bricks pv:building_blocks/dripstone_brick_stairs pv:building_blocks/dripstone_brick_slab pv:building_blocks/dripstone_brick_wall pv:building_blocks/dripstone_stairs pv:building_blocks/dripstone_slab pv:building_blocks/dripstone_wall pv:building_blocks/dripstone_pillar",
                    "", "has_the_recipe=recipe:pv:building_blocks/polished_dripstone",
                    "has_ingredient=dripstone_block");
            unlock("pv:building_blocks/mudstone_blocks",
                    "pv:building_blocks/packed_mud_brick_stairs pv:building_blocks/packed_mud_brick_slab pv:building_blocks/packed_mud_brick_wall pv:building_blocks/dripstone_from_smelting pv:building_blocks/dripstone_slab_from_smelting pv:building_blocks/dripstone_stairs_from_smelting pv:building_blocks/dripstone_wall_from_smelting",
                    "", "has_ingredient=pv:brown_clay");
            unlock("pv:building_blocks/polished_stone",
                    "pv:building_blocks/polished_stone pv:building_blocks/polished_stone_stairs pv:building_blocks/polished_stone_slab pv:building_blocks/polished_stone_from_stonecutting pv:building_blocks/polished_stone_stairs_from_stonecutting pv:building_blocks/polished_stone_slab_from_stonecutting",
                    "", "has_the_recipe=recipe:pv:building_blocks/polished_stone", "has_stone=stone",
                    "has_ingredient=pv:polished_stone");
            unlock("pv:building_blocks/terracotta_blocks",
                    "pv:building_blocks/terracotta_bricks_from_stonecutting pv:building_blocks/terracotta_brick_stairs_from_stonecutting pv:building_blocks/terracotta_brick_slab_from_stonecutting pv:building_blocks/terracotta_brick_wall_from_stonecutting pv:building_blocks/chiseled_terracotta_from_stonecutting pv:building_blocks/terracotta_bricks pv:building_blocks/terracotta_brick_stairs pv:building_blocks/terracotta_brick_slab pv:building_blocks/terracotta_brick_wall pv:building_blocks/chiseled_terracotta",
                    "", "has_the_recipe=recipe:pv:building_blocks/terracotta_bricks", "has_ingredient=terracotta");
            unlock("pv:coloured_blocks/black_dye_from_bone_smelting",
                    "pv:coloured_blocks/black_dye_from_bone_smelting", "", "has_ingredient=bone");
            unlock("pv:coloured_blocks/green_dye_from_clovers", "pv:coloured_blocks/green_dye_from_clovers", "",
                    "has_clovers=pv:clovers");
    }

    private void unlock(String id, String rewards, String requirements, String... criteria) {
        Advancement.Builder advancement = Advancement.Builder.recipeAdvancement().parent(Identifier.withDefaultNamespace("recipes/root"));
        List<String> names = new ArrayList<>();
        for (String criterion : criteria) {
            String name = criterion.substring(0, criterion.indexOf('='));
            names.add(name);
            advancement.addCriterion(name, criterion(criterion.substring(name.length() + 1)));
        }
        advancement.requirements(requirements.isEmpty() ? new AdvancementRequirements(List.of(names))
                : new AdvancementRequirements(Arrays.stream(requirements.split(";")).map(group -> List.of(group.trim().split(" "))).toList()));
        List<ResourceKey<Recipe<?>>> recipes = rewards.isEmpty() ? List.of()
                : Arrays.stream(rewards.split(" ")).map(recipe -> ResourceKey.create(Registries.RECIPE, VersusRecipes.id(recipe))).toList();
        advancement.rewards(new AdvancementRewards(0, HolderSet.empty(), recipes, Optional.empty()));
        Identifier key = VersusRecipes.id(id);
        this.output.register(ResourceKey.create(Registries.ADVANCEMENT, key.withPrefix("recipes/")), advancement.build(key).value());
    }

    private Criterion<?> criterion(String spec) {
        JsonObject criterion = new JsonObject(), conditions = new JsonObject();
        if (spec.startsWith("json:")) return parse(JsonParser.parseString(spec.substring(5)));
        if (spec.startsWith("trigger:")) {
            criterion.addProperty("trigger", spec.substring(8));
            return parse(criterion);
        }
        if (spec.startsWith("recipe:")) {
            // The mod's recipes are written alongside (the advancements' own context knows them), vanilla's are the game's
            ResourceKey<Recipe<?>> recipe = ResourceKey.create(Registries.RECIPE, VersusRecipes.id(spec.substring(7)));
            return RecipeUnlockedTrigger.unlocked(this.recipes.get(recipe)
                    .orElseGet(() -> this.registries.lookupOrThrow(Registries.RECIPE).getOrThrow(recipe)));
        }
        if (spec.startsWith("enter:")) {
            criterion.addProperty("trigger", "enter_block");
            conditions.addProperty("blocks", VersusRecipes.id(spec.substring(6)).toString());
        } else {
            criterion.addProperty("trigger", "inventory_changed");
            JsonObject predicate = new JsonObject();
            if (spec.startsWith("#")) predicate.addProperty("items", "#" + VersusRecipes.id(spec.substring(1)));
            else if (!spec.equals("*")) {
                JsonArray items = new JsonArray();
                for (String item : spec.split("\\|")) items.add(VersusRecipes.id(item).toString());
                predicate.add("items", items);
            }
            JsonArray predicates = new JsonArray();
            predicates.add(predicate);
            conditions.add("items", predicates);
        }
        criterion.add("conditions", conditions);
        return parse(criterion);
    }

    private Criterion<?> parse(JsonElement json) {
        return Criterion.CODEC.parse(this.ops, json).getOrThrow();
    }
}
