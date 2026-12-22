package frootloops.versus.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import frootloops.versus.mod.environment.blocks.trees.TreeBlock;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * What the mod adds to the game's tags, and its own, a line each: the tag, then what it holds, tags with a #. Ids as in
 * VersusRecipes. The game merges these with its own tags and follows the tags nested in them, so an entry is said once,
 * and never when the tag holds it already; "(replace)" drops the game's list instead. TagAuditTest checks all of it.
 */
public class VersusTags implements DataProvider {
    private final PackOutput output;
    private final Map<String, String> tags = new TreeMap<>();

    public VersusTags(FabricPackOutput output) {
        this.output = output;
    }

    @Override
    public String getName() {
        return "Players Versus tags";
    }

    private void all() {
        // Each tree block is one of its wood's logs, and so in every tag of logs
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof TreeBlock tree)) continue;
            String name = "pv:" + BuiltInRegistries.BLOCK.getKey(tree).getPath();
            this.tags.put("block " + BuiltInRegistries.BLOCK.getKey(tree.log()).getPath() + "s", name);
            this.tags.merge("block overworld_natural_logs", name, (trees, more) -> trees + " " + more);
        }
        tags("block", """
                axolotls_spawnable_on: pv:gray_clay pv:brown_clay
                azalea_root_replaceable: pv:gray_clay pv:brown_clay
                blocks_motion_no_leaves: pv:cut_lapis pv:polished_stone pv:terracotta_bricks pv:terracotta_tiles pv:chiseled_terracotta
                    pv:polished_dripstone pv:dripstone_pillar pv:dripstone_bricks pv:gray_clay pv:gray_mud pv:brown_clay pv:brown_clay_bricks
                    pv:brown_mud_bricks
                climbable: pv:brown_mud
                dirt: pv:brown_mud
                enderman_holdable: pv:gray_clay pv:brown_clay
                fall_damage_resetting: #snow pv:gray_mud
                fire_aspect_lightable: #candles #candle_cakes #campfires
                frogs_spawnable_on: pv:gray_mud pv:brown_mud
                geode_invalid_blocks: air
                inside_step_sound_blocks: pv:fallen_leaves
                leaves: pv:cypress_leaves
                lush_ground_replaceable: pv:gray_clay pv:brown_clay
                mangrove_logs_can_grow_through: pv:gray_clay pv:brown_clay pv:brown_mud pv:gray_mud pv:mangrove_tree
                mangrove_roots_can_grow_through: pv:gray_clay pv:brown_clay pv:brown_mud pv:gray_mud
                mineable/pickaxe: gravel suspicious_gravel pv:cut_lapis pv:cut_lapis_slab pv:cut_lapis_stairs pv:polished_stone pv:polished_stone_slab
                    pv:polished_stone_stairs pv:dripstone_slab pv:dripstone_stairs pv:dripstone_bricks pv:dripstone_brick_slab pv:dripstone_brick_stairs
                    pv:polished_dripstone pv:polished_dripstone_slab pv:polished_dripstone_stairs pv:terracotta_bricks pv:terracotta_brick_slab
                    pv:terracotta_brick_stairs pv:chiseled_terracotta tinted_glass glass white_stained_glass light_gray_stained_glass gray_stained_glass
                    black_stained_glass brown_stained_glass red_stained_glass orange_stained_glass yellow_stained_glass lime_stained_glass
                    green_stained_glass cyan_stained_glass light_blue_stained_glass blue_stained_glass purple_stained_glass magenta_stained_glass
                    pink_stained_glass glass_pane white_stained_glass_pane light_gray_stained_glass_pane gray_stained_glass_pane
                    black_stained_glass_pane brown_stained_glass_pane red_stained_glass_pane orange_stained_glass_pane yellow_stained_glass_pane
                    lime_stained_glass_pane green_stained_glass_pane cyan_stained_glass_pane light_blue_stained_glass_pane blue_stained_glass_pane
                    purple_stained_glass_pane magenta_stained_glass_pane pink_stained_glass_pane pv:terracotta_tiles pv:terracotta_tile_slab
                    pv:terracotta_tile_stairs pv:dripstone_pillar
                mineable/shovel: pv:gray_clay pv:gray_mud pv:brown_mud pv:brown_mud_bricks pv:brown_mud_brick_slab pv:brown_mud_brick_stairs
                    pv:brown_mud_brick_wall pv:brown_clay pv:brown_clay_bricks pv:brown_clay_brick_slab pv:brown_clay_brick_stairs
                    pv:brown_clay_brick_wall tinted_glass glass white_stained_glass light_gray_stained_glass gray_stained_glass black_stained_glass
                    brown_stained_glass red_stained_glass orange_stained_glass yellow_stained_glass lime_stained_glass green_stained_glass
                    cyan_stained_glass light_blue_stained_glass blue_stained_glass purple_stained_glass magenta_stained_glass pink_stained_glass
                    glass_pane white_stained_glass_pane light_gray_stained_glass_pane gray_stained_glass_pane black_stained_glass_pane
                    brown_stained_glass_pane red_stained_glass_pane orange_stained_glass_pane yellow_stained_glass_pane lime_stained_glass_pane
                    green_stained_glass_pane cyan_stained_glass_pane light_blue_stained_glass_pane blue_stained_glass_pane purple_stained_glass_pane
                    magenta_stained_glass_pane pink_stained_glass_pane
                mud: pv:gray_mud
                needs_stone_tool (replace): iron_block raw_iron_block iron_ore deepslate_iron_ore lapis_block lapis_ore deepslate_lapis_ore crafter
                replaceable: pv:wheat_grass pv:wild_wheat pv:clovers pv:fallen_leaves
                replaceable_by_trees: pv:wheat_grass pv:wild_wheat pv:clovers pv:fallen_leaves
                sculk_replaceable: pv:gray_clay pv:brown_clay
                slabs: pv:dripstone_slab pv:dripstone_brick_slab pv:polished_dripstone_slab pv:polished_stone_slab pv:brown_mud_brick_slab
                    pv:brown_clay_brick_slab pv:terracotta_brick_slab pv:cut_lapis_slab pv:terracotta_tile_slab
                stairs: pv:dripstone_stairs pv:dripstone_brick_stairs pv:polished_dripstone_stairs pv:polished_stone_stairs pv:brown_mud_brick_stairs
                    pv:brown_clay_brick_stairs pv:terracotta_brick_stairs pv:cut_lapis_stairs pv:terracotta_tile_stairs
                stone_ore_replaceables: gravel tuff
                supports_azalea: pv:gray_clay pv:brown_clay
                supports_mangrove_propagule: pv:gray_clay pv:brown_clay
                supports_small_dripleaf: pv:gray_clay pv:brown_clay pv:brown_mud pv:gray_mud
                walls: pv:dripstone_wall pv:dripstone_brick_wall pv:brown_mud_brick_wall pv:brown_clay_brick_wall pv:terracotta_brick_wall
                    pv:terracotta_tile_wall pv:polished_dripstone_wall
                pv:breaks_without_cooldown: leaf_litter pv:fallen_leaves
                pv:can_have_stone_pillars: grass_block dirt
                pv:creeper_spawnable_on: #pv:natural_ground
                pv:crimson_patch_replaceable: netherrack
                pv:deepslate: deepslate cobbled_deepslate polished_deepslate deepslate_bricks cracked_deepslate_bricks deepslate_tiles
                    cracked_deepslate_tiles chiseled_deepslate
                pv:mushrooms_grow_on: #base_stone_overworld #logs mycelium brown_mushroom_block red_mushroom_block mushroom_stem
                pv:natural_ground: #base_stone_overworld #substrate_overworld #sand #terracotta gravel clay snow snow_block ice packed_ice calcite
                    dripstone_block smooth_basalt sandstone red_sandstone pv:gray_clay pv:brown_clay #coal_ores #copper_ores #iron_ores #gold_ores
                    #redstone_ores #lapis_ores #diamond_ores #emerald_ores infested_stone infested_deepslate raw_iron_block raw_copper_block
                    suspicious_gravel blue_ice sulfur cinnabar
                pv:overhangs_to_remove: #substrate_overworld sand gravel short_grass tall_grass cactus dead_bush
                pv:pale_mobs_spawnable_on: #pv:natural_ground pale_moss_carpet
                pv:sheds_fallen_leaves: oak_leaves birch_leaves dark_oak_leaves jungle_leaves acacia_leaves mangrove_leaves azalea_leaves
                    flowering_azalea_leaves
                pv:sheds_leaf_litter: red_poplar_leaves orange_poplar_leaves yellow_poplar_leaves
                pv:sheds_pink_petals: cherry_leaves
                pv:undead_overworld_spawnable_on: #pv:natural_ground #base_stone_nether
                """);
        tags("item", """
                axes: pv:copper_axe pv:copper_axe_waxed
                chest_armor: pv:copper_chestplate pv:copper_chestplate_exposed pv:copper_chestplate_waxed
                cluster_max_harvestables: #pickaxes
                dirt: pv:brown_mud
                foot_armor: pv:copper_boots pv:copper_boots_exposed pv:copper_boots_waxed
                head_armor: pv:copper_helmet pv:copper_helmet_exposed pv:copper_helmet_waxed
                hoes: pv:copper_hoe pv:copper_hoe_waxed
                horse_tempt_items: #horse_food
                leaves: pv:cypress_leaves
                leg_armor: pv:copper_leggings pv:copper_leggings_exposed pv:copper_leggings_waxed
                pickaxes: pv:copper_pickaxe pv:copper_pickaxe_waxed
                shovels: pv:copper_shovel pv:copper_shovel_waxed
                slabs: pv:dripstone_slab pv:dripstone_brick_slab pv:polished_dripstone_slab pv:polished_stone_slab pv:brown_mud_brick_slab
                    pv:brown_clay_brick_slab pv:terracotta_brick_slab
                stairs: pv:dripstone_stairs pv:dripstone_brick_stairs pv:polished_dripstone_stairs pv:polished_stone_stairs pv:brown_mud_brick_stairs
                    pv:brown_clay_brick_stairs pv:terracotta_brick_stairs
                swords: pv:copper_sword pv:copper_sword_waxed
                turtle_food: kelp
                pv:copper_tool_materials: copper_ingot
                pv:critical_weapons: #swords #axes mace
                pv:enchantable/knockback_applicable: #shovels #swords #hoes #enchantable/trident
                pv:enchantable/riposte_applicable: #swords shield
                pv:enchantable/sweeping_applicable: #swords #hoes
                pv:enchantable/thorns_applicable: #enchantable/chest_armor shield
                pv:piercing_weapons: #swords #pickaxes
                pv:sprint_weapons: #swords #shovels
                pv:sweep_weapons: #swords #hoes
                """);
        tags("entity_type", """
                arthropod: pv:pale_spider pv:mushroom_spider
                burn_in_daylight: pv:zombie_chicken pv:zombie_wolf
                freeze_immune_entity_types: pv:ice_cube
                frog_food: spider cave_spider pv:pale_spider silverfish endermite
                redirectable_projectile: pv:slimeball dragon_fireball small_fireball
                undead: pv:pale_creeper pv:pale_spider pv:pale_wolf
                zombies: pv:pale_zombie pv:zombie_chicken pv:player_zombie pv:zombie_wolf
                pv:blight_immune: #skeletons wither phantom zombified_piglin zoglin zombie_horse camel_husk zombie_nautilus pv:zombie_chicken
                    pv:pale_zombie pv:pale_creeper pv:pale_spider pv:pale_villager pv:pale_wandering_trader pv:pale_wolf pillager vindicator witch
                    creaking mooshroom pv:mushroom_creeper pv:mushroom_spider enderman endermite silverfish pv:watchling iron_golem snow_golem
                    copper_golem ender_dragon warden pv:player_zombie
                pv:rise_as_zombies: evoker illusioner wandering_trader
                pv:zombie_kin: player villager wandering_trader evoker illusioner
                """);
        tags("damage_type", """
                bypasses_armor: pv:turned_undead pv:watched
                bypasses_effects: pv:turned_undead pv:watched
                bypasses_enchantments: pv:turned_undead pv:watched
                bypasses_invulnerability: pv:turned_undead
                bypasses_resistance: pv:turned_undead pv:watched
                no_knockback: pv:turned_undead pv:watched
                pv:is_head_impact: falling_anvil falling_block fly_into_wall
                pv:is_melee_attack: player_attack mob_attack
                pv:is_protected_by_impact_enchant: #is_explosion in_wall cramming
                pv:is_protected_by_magic_enchant: #is_lightning magic indirect_magic sonic_boom thorns wither dragon_breath
                pv:is_protected_by_piercing_enchant: #is_projectile cactus falling_stalactite sting
                """);
        tags("enchantment", """
                curse: pv:ender_curse
                exclusive_set/armor: feather_falling pv:impact_protection pv:piercing_protection pv:magic_protection
                exclusive_set/damage: pv:critical_strike
                exclusive_set/mining: fire_aspect pv:frost_aspect
                non_treasure (replace): pv:critical_strike pv:sprinting_strike pv:tossing pv:riposte pv:cleaving pv:impact_protection
                    pv:piercing_protection pv:magic_protection projectile_protection blast_protection fire_protection respiration aqua_affinity thorns
                    depth_strider smite knockback fire_aspect looting sweeping_edge efficiency silk_touch unbreaking fortune power punch flame infinity
                    luck_of_the_sea lure loyalty impaling riptide channeling multishot quick_charge piercing density breach
                on_random_loot: protection sharpness
                prevents_ice_melting: pv:frost_aspect
                tradeable (replace): #non_treasure binding_curse vanishing_curse frost_walker
                trades/desert_common (replace): fire_protection fire_aspect thorns flame sweeping_edge pv:piercing_protection
                trades/desert_special (replace): efficiency infinity vanishing_curse
                trades/jungle_common (replace): multishot quick_charge piercing power fortune unbreaking
                trades/jungle_special (replace): density infinity mending
                trades/plains_common (replace): sweeping_edge smite blast_protection projectile_protection pv:impact_protection pv:riposte
                trades/plains_special (replace): breach pv:cleaving silk_touch
                trades/savanna_common (replace): feather_falling punch knockback sweeping_edge projectile_protection pv:tossing pv:impact_protection
                trades/savanna_special (replace): sharpness pv:bounding_strides
                trades/snow_common (replace): aqua_affinity looting channeling frost_walker pv:frost_aspect pv:piercing_protection
                trades/snow_special (replace): silk_touch unbreaking density
                trades/swamp_common (replace): aqua_affinity respiration depth_strider riptide lure mending
                trades/swamp_special (replace): vanishing_curse binding_curse fortune infinity pv:magic_protection
                trades/taiga_common (replace): binding_curse sweeping_edge knockback thorns pv:piercing_protection pv:tossing
                trades/taiga_special (replace): wind_burst thorns silk_touch pv:cleaving
                treasure: protection sharpness
                pv:exclusive_set/knockback: knockback pv:tossing
                pv:exclusive_set/riposte: sweeping_edge pv:riposte
                """);
        tags("worldgen/biome", """
                allows_surface_slime_spawns: pv:cold_swamp pv:grassy_wetlands pv:mangrove_marsh pv:pale_swamp
                has_structure/abandoned_camp_forest: pv:old_oak_forest
                has_structure/abandoned_camp_old_growth_spruce_taiga: pv:pale_taiga
                has_structure/abandoned_camp_swamp: pv:grassy_wetlands pv:pale_swamp
                has_structure/abandoned_camp_taiga: pv:mixed_forest
                has_structure/igloo: pv:rocky_snowy_plains
                has_structure/mineshaft: pv:cold_plains pv:desert_oasis pv:caves/creeper_caves_desert pv:caves/badlands_cave pv:caves/creeper_caves
                    pv:caves/regular_cave pv:caves/pale_grotto pv:tuscan_grove pv:cold_swamp pv:rocky_plains pv:grassy_wetlands pv:mangrove_marsh
                    pv:prairie pv:pale_swamp pv:rocky_snowy_plains
                has_structure/pillager_outpost: pv:forest_edge pv:mixed_forest pv:prairie
                has_structure/ruined_portal_standard: pv:prairie pv:rocky_snowy_plains
                has_structure/ruined_portal_swamp: pv:grassy_wetlands pv:mangrove_marsh pv:pale_swamp
                has_structure/swamp_hut: pv:cold_swamp pv:grassy_wetlands pv:pale_swamp
                has_structure/trail_ruins: pv:mixed_forest pv:pale_taiga
                has_structure/trial_chambers: #is_overworld
                has_structure/village_plains: pv:tuscan_grove pv:forest_edge pv:prairie
                has_structure/village_taiga: pv:mixed_forest
                has_structure/woodland_mansion: pv:warm_dark_forest
                is_badlands: pv:caves/badlands_cave
                is_beach: pv:cold_beach
                is_forest: pv:birch_taiga_forest pv:dappled_taiga pv:sparse_dappled_forest pv:dark_taiga_forest pv:dark_birch_forest pv:cold_taiga
                    pv:mountainside_jungle pv:mountainside_forest pv:mountainside_forest_warm pv:warm_oak_forest pv:dark_jungle_forest
                    pv:humid_oak_forest pv:rocky_birch_forest pv:warm_dark_forest pv:old_oak_forest pv:forest_edge pv:mixed_forest
                is_hill: pv:mountainside_jungle pv:mountainside_forest pv:mountainside_forest_warm
                is_jungle: pv:mountainside_jungle pv:rocky_jungle
                is_mountain: pv:mountainside_jungle pv:mountainside_forest pv:mountainside_forest_warm
                is_overworld: pv:birch_taiga_forest pv:dappled_taiga pv:sparse_dappled_forest pv:dark_taiga_forest pv:dark_birch_forest pv:cold_beach
                    pv:cold_plains pv:cold_taiga pv:mountainside_jungle pv:mountainside_forest pv:mountainside_forest_warm pv:desert_oasis
                    pv:caves/creeper_caves_desert pv:caves/badlands_cave pv:caves/creeper_caves pv:caves/regular_cave pv:caves/deep_caves
                    pv:caves/pale_grotto pv:tuscan_grove pv:warm_oak_forest pv:dark_jungle_forest pv:humid_oak_forest pv:cold_swamp pv:rocky_plains
                    pv:rocky_jungle pv:rocky_birch_forest pv:warm_dark_forest pv:grassy_wetlands pv:mangrove_marsh pv:forest_edge pv:mixed_forest
                    pv:old_oak_forest pv:prairie pv:pale_taiga pv:pale_swamp pv:rocky_snowy_plains
                is_taiga: pv:birch_taiga_forest pv:dappled_taiga pv:sparse_dappled_forest pv:cold_taiga pv:mountainside_forest pv:mixed_forest
                    pv:pale_taiga
                more_frequent_drowned_spawns: pv:caves/regular_cave
                spawns_cold_variant_farm_animals: pv:cold_plains pv:cold_taiga pv:cold_beach pv:rocky_snowy_plains pv:birch_taiga_forest
                    pv:dappled_taiga pv:sparse_dappled_forest pv:dark_taiga_forest pv:pale_taiga pv:mixed_forest pv:rocky_birch_forest pv:cold_swamp
                spawns_cold_variant_frogs: pv:cold_swamp pv:cold_plains pv:cold_taiga pv:cold_beach pv:rocky_snowy_plains
                spawns_snow_foxes: pv:rocky_snowy_plains
                spawns_warm_variant_farm_animals: pv:desert_oasis pv:tuscan_grove pv:rocky_plains pv:warm_oak_forest pv:dark_jungle_forest
                    pv:mangrove_marsh pv:mountainside_forest_warm
                spawns_warm_variant_frogs: pv:desert_oasis pv:tuscan_grove pv:rocky_plains pv:warm_oak_forest pv:dark_jungle_forest pv:mangrove_marsh
                    pv:mountainside_forest_warm
                spawns_white_rabbits: pv:rocky_snowy_plains
                stronghold_biased_to: pv:caves/regular_cave pv:caves/pale_grotto pv:warm_dark_forest pv:forest_edge pv:mixed_forest pv:old_oak_forest
                    pv:prairie pv:pale_taiga pv:rocky_snowy_plains
                water_on_map_outlines: pv:grassy_wetlands pv:mangrove_marsh pv:pale_swamp
                pv:has_riverbank_willows: plains sunflower_plains forest flower_forest birch_forest old_growth_birch_forest dark_forest dappled_forest
                    pv:forest_edge pv:old_oak_forest pv:prairie pv:warm_oak_forest pv:dark_birch_forest pv:warm_dark_forest
                pv:has_riverbanks: river plains sunflower_plains forest flower_forest birch_forest old_growth_birch_forest dark_forest dappled_forest
                    meadow taiga old_growth_pine_taiga old_growth_spruce_taiga pv:forest_edge pv:mixed_forest pv:old_oak_forest pv:prairie
                    pv:warm_oak_forest pv:dark_birch_forest pv:warm_dark_forest pv:dark_taiga_forest pv:birch_taiga_forest pv:dappled_taiga
                    pv:sparse_dappled_forest pv:tuscan_grove pv:rocky_birch_forest
                pv:has_structure/icy_rock_formation: pv:rocky_snowy_plains
                pv:has_structure/rock_formation: pv:rocky_plains pv:rocky_jungle pv:rocky_birch_forest
                pv:has_structure/scattered_icy_rock_formation: pv:cold_plains
                pv:pale: pale_garden pv:caves/pale_grotto pv:caves/pale_hollow pv:caves/deep_caves pv:pale_taiga pv:pale_swamp
                """);
        tags("worldgen/structure", """
                pv:dangerous_locations_map_decoration: pillager_outpost pv:trial_tower
                pv:on_forbidden_city_maps: ancient_city
                pv:on_ruins_explorer_maps: ruined_portal_desert ruined_portal_jungle ruined_portal_mountain ruined_portal_swamp mineshaft_mesa
                    trail_ruins desert_pyramid jungle_pyramid pv:desert_pyramid pv:trail_ruins_cold pv:trial_tower_cold pv:trial_tower_warm
                    pv:trial_tower_desert
                """);
        tags("worldgen/world_preset", """
                normal: pv:better_world
                """);
    }

    /** These tags of a registry; an indented line goes on with the one before. */
    private void tags(String registry, String lines) {
        for (String line : lines.replaceAll("\\n +", " ").strip().split("\n")) {
            String[] tag = line.split(": ", 2);
            this.tags.put(registry + " " + tag[0], tag[1]);
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        all();
        return CompletableFuture.allOf(this.tags.entrySet().stream().map(tag -> {
            String[] name = tag.getKey().split(" ");
            JsonArray values = new JsonArray();
            for (String value : tag.getValue().split(" ")) {
                values.add(value.startsWith("#") ? "#" + VersusRecipes.id(value.substring(1)) : VersusRecipes.id(value).toString());
            }
            JsonObject json = new JsonObject();
            json.addProperty("replace", name.length > 2);
            json.add("values", values);
            return DataProvider.saveStable(cache, json,
                    this.output.createPathProvider(PackOutput.Target.DATA_PACK, "tags/" + name[0]).json(VersusRecipes.id(name[1])));
        }).toArray(CompletableFuture[]::new));
    }
}
