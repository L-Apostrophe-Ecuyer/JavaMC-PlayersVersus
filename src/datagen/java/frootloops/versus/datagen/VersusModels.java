package frootloops.versus.datagen;

import com.google.gson.JsonParser;
import com.mojang.math.OctahedralGroup;
import frootloops.versus.mod.environment.blocks.CreeperSporeBlock;
import frootloops.versus.mod.environment.blocks.WheatGrassBlock;
import frootloops.versus.mod.environment.blocks.mushrooms.StagedMushroomBlock;
import frootloops.versus.mod.environment.blocks.trees.TreeBlock;
import net.fabricmc.fabric.api.client.datagen.v1.provider.FabricModelProvider;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ItemModelOutput;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.BlockModelDefinitionGenerator;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.RangeSelectItemModel;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngle;
import net.minecraft.client.renderer.item.properties.numeric.CompassAngleState;
import net.minecraft.client.renderer.item.properties.numeric.Damage;
import net.minecraft.client.renderer.item.properties.select.TrimMaterialProperty;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * The models, blockstates and item definitions that only fill in a template, one line each, or one loop for a set.
 * Ids as in VersusRecipes; a model's textures are "slot=texture". The mod's other models are in assets/, by hand or
 * written by tools/.
 */
public class VersusModels extends FabricModelProvider {
    private BiConsumer<Identifier, ModelInstance> models;
    private Consumer<BlockModelDefinitionGenerator> states;
    private ItemModelOutput items;

    public VersusModels(FabricPackOutput output) {
        super(output);
    }

    @Override
    public String getName() {
        return "Players Versus models";
    }

    @Override
    public void generateBlockStateModels(BlockModelGenerators generators) {
        this.models = generators.modelOutput;
        this.states = generators.blockStateOutput;
        // Biles: a flat layer of their own texture
        for (Identifier bile : BuiltInRegistries.BLOCK.keySet()) {
            if (!bile.getNamespace().equals("players-versus") || !bile.getPath().endsWith("_bile")) continue;
            String model = "pv:block/bile/" + bile.getPath();
            model(model, "pv:block/template_bile", "particle=" + model, "texture=" + model);
            block("pv:" + bile.getPath(), model);
        }
        // Cobblestone's five looks, in each shape
        for (int look = 0; look < 5; look++) {
            String texture = look == 0 ? "block/cobblestone" : "block/cobblestone" + look; // the first look is cobblestone's own texture
            model("block/cobblestone/block/" + look, "block/cube_all", "all=" + texture);
            for (String[] shape : new String[][]{{"slab", "slab"}, {"slab_top", "slab_top"}, {"stairs", "stairs"}, {"stairs_inner", "inner_stairs"},
                    {"stairs_outer", "outer_stairs"}}) {
                model("block/cobblestone/" + shape[0] + "/" + look, "block/" + shape[1], "bottom=" + texture, "side=" + texture, "top=" + texture);
            }
        }
        this.states.accept(BlockModelGenerators.createSimpleBlock(Blocks.COBBLESTONE, cobblestone("block")));
        this.states.accept(BlockModelGenerators.createSlab(Blocks.COBBLESTONE_SLAB,
                cobblestone("slab"), cobblestone("slab_top"), cobblestone("block")));
        this.states.accept(BlockModelGenerators.createStairs(Blocks.COBBLESTONE_STAIRS,
                cobblestone("stairs_inner"), cobblestone("stairs"), cobblestone("stairs_outer")));
        // Stone that hides silverfish: vanilla's stone or one of three of its own, either way round
        List<Variant> infested = new ArrayList<>();
        for (List<String> looks : List.of(List.of("stone", "stone_mirrored"), List.of("infested_stone_1", "infested_stone_2"), List.of("infested_stone_3"))) {
            for (VariantMutator turn : List.of(BlockModelGenerators.NOP, BlockModelGenerators.Y_ROT_180)) {
                for (String look : looks) infested.add(plain("block/" + look).with(turn));
            }
        }
        this.states.accept(BlockModelGenerators.createSimpleBlock(Blocks.INFESTED_STONE, BlockModelGenerators.variants(infested.toArray(Variant[]::new))));
        // Terracotta with cobbled ends
        List<String> terracottas = new ArrayList<>(List.of("terracotta"));
        for (DyeColor colour : DyeColor.values()) terracottas.add(colour.getSerializedName() + "_terracotta");
        for (String terracotta : terracottas) {
            model("block/" + terracotta, "block/cube_column", "end=block/terracottas/" + terracotta + "_cobble", "side=block/terracottas/" + terracotta);
        }
        // Vanilla's polished slabs, with a side of their own
        for (String stone : List.of("andesite", "blackstone", "deepslate", "diorite", "granite", "tuff")) {
            String slab = "block/polished_" + stone + "_slab", full = "block/polished_" + stone;
            model(slab, "block/slab", "bottom=" + full, "side=" + slab + "_side", "top=" + full);
            model(slab + "_top", "block/slab_top", "bottom=" + full, "side=" + slab + "_side", "top=" + full);
            model(slab + "_double", "block/cube_column", "end=" + full, "side=" + slab + "_side");
            slabState("polished_" + stone + "_slab", slab, slab + "_top", slab + "_double");
        }
        // The one-face parents of the tree blocks' models; a lying log's up face is turned half round, as vanilla's is
        for (Direction face : Direction.values()) treeFace(face.getSerializedName(), face, "");
        treeFace("up_horizontal", Direction.UP, ", \"rotation\": 180");
        for (Block block : BuiltInRegistries.BLOCK) if (block instanceof TreeBlock tree) tree(tree);
        varied(generators);
        block("moss_carpet", "block/moss_carpet_with_sides");
        block("pv:cypress_leaves", "block/cube_all", "all=pv:block/cypress_leaves");
        block("pv:brown_clay", "block/packed_mud");
        slabState("pv:brown_clay_brick_slab", "block/mud_brick_slab", "block/mud_brick_slab_top", "block/mud_bricks");
        stairsState("pv:brown_clay_brick_stairs", "block/mud_brick_stairs");
        wall("pv:brown_clay_brick_wall", "block/mud_bricks");
        block("pv:brown_clay_bricks", "block/mud_bricks");
        block("pv:brown_mud", "block/cube_all", "all=pv:block/brown_mud");
        slab("pv:brown_mud_brick_slab", "pv:block/brown_mud_bricks", "pv:block/brown_mud_bricks");
        stairs("pv:brown_mud_brick_stairs", "pv:block/brown_mud_bricks");
        wall("pv:brown_mud_brick_wall", "pv:block/brown_mud_bricks");
        block("pv:brown_mud_bricks", "block/cube_all", "all=pv:block/brown_mud_bricks");
        block("pv:chiseled_terracotta", "pv:block/terracotta_chiseled");
        block("pv:clovers", "pv:block/clovers_cross", "cross=pv:block/clovers", "flowerbed=pv:block/clover_leaves");
        block("pv:cut_lapis", "block/cube_all", "all=pv:block/cut_lapis");
        slab("pv:cut_lapis_slab", "pv:block/cut_lapis", "pv:block/cut_lapis");
        stairs("pv:cut_lapis_stairs", "pv:block/cut_lapis");
        slab("pv:dripstone_brick_slab", "pv:block/dripstone_bricks", "pv:block/dripstone_bricks");
        stairs("pv:dripstone_brick_stairs", "pv:block/dripstone_bricks");
        wall("pv:dripstone_brick_wall", "pv:block/dripstone_bricks");
        block("pv:dripstone_bricks", "block/cube_all", "all=pv:block/dripstone_bricks");
        slab("pv:dripstone_slab", "block/dripstone_block", "block/dripstone_block");
        stairs("pv:dripstone_stairs", "block/dripstone_block");
        wall("pv:dripstone_wall", "block/dripstone_block");
        block("pv:extinguished_torch", "block/template_torch", "torch=pv:block/extinguished_torch");
        block("pv:gray_clay", "block/clay");
        block("pv:gray_mud", "block/mud");
        block("pv:polished_dripstone", "block/cube_all", "all=pv:block/polished_dripstone");
        slab("pv:polished_dripstone_slab", "pv:block/polished_dripstone", "pv:block/polished_dripstone_slab_double");
        stairs("pv:polished_dripstone_stairs", "pv:block/polished_dripstone");
        wall("pv:polished_dripstone_wall", "pv:block/polished_dripstone");
        block("pv:polished_stone", "block/cube_all", "all=pv:block/polished_stone");
        slabState("pv:polished_stone_slab", "pv:block/polished_stone_slab", "pv:block/polished_stone_slab_top",
                "pv:block/polished_stone");
        stairs("pv:polished_stone_stairs", "pv:block/polished_stone");
        slab("pv:terracotta_brick_slab", "pv:block/terracotta_bricks", "pv:block/terracotta_bricks");
        stairs("pv:terracotta_brick_stairs", "pv:block/terracotta_bricks");
        wall("pv:terracotta_brick_wall", "pv:block/terracotta_bricks");
        block("pv:terracotta_bricks", "block/cube_all", "all=pv:block/terracotta_bricks");
        block("pv:terracotta_tile_slab", "block/slab", "bottom=pv:block/terracotta_tiles",
                "side=pv:block/terracotta_tiles", "top=pv:block/terracotta_tiles");
        stairs("pv:terracotta_tile_stairs", "pv:block/terracotta_tiles");
        wall("pv:terracotta_tile_wall", "pv:block/terracotta_tiles");
        block("pv:terracotta_tiles", "block/cube_all", "all=pv:block/terracotta_tiles");
        model("block/birch_wood", "block/cube_column", "end=block/birch_wood", "side=block/birch_wood");
        model("block/deepslate_diamond_ore", "block/cube_column", "end=block/deepslate_diamond_ore_top",
                "side=block/deepslate_diamond_ore");
        model("block/deepslate_gold_ore", "block/cube_column", "end=block/deepslate_gold_ore_top",
                "side=block/deepslate_gold_ore");
        model("block/deepslate_iron_ore", "block/cube_column", "end=block/deepslate_iron_ore_top",
                "side=block/deepslate_iron_ore");
        model("block/deepslate_lapis_ore", "block/cube_column", "end=block/deepslate_lapis_ore_top",
                "side=block/deepslate_lapis_ore");
        model("block/deepslate_redstone_ore", "block/cube_column", "end=block/deepslate_redstone_ore_top",
                "side=block/deepslate_redstone_ore");
        model("block/deepslate_redstone_ore_on", "block/cube_column", "end=block/deepslate_redstone_ore_on_top",
                "side=block/deepslate_redstone_ore_on");
        model("block/dripstone_block", "block/cube_column", "end=block/dripstone_block_top",
                "side=block/dripstone_block");
        model("block/firefly_bush", "block/cross", "cross=block/firefly_bush");
        model("block/firefly_bush_emissive", "block/cross_emissive", "cross=block/firefly_bush",
                "cross_emissive=block/firefly_bush_emissive");
        model("block/firefly_bush_emissive1", "block/cross_emissive", "cross=block/firefly_bush",
                "cross_emissive=block/firefly_bush_emissive1");
        model("block/firefly_bush_emissive2", "block/cross_emissive", "cross=block/firefly_bush",
                "cross_emissive=block/firefly_bush_emissive2");
        model("block/infested_stone_1", "block/cube_all", "all=block/infested/stone_1");
        model("block/infested_stone_2", "block/cube_all", "all=block/infested/stone_2");
        model("block/infested_stone_3", "block/cube_all", "all=block/infested/stone_3");
        model("block/netherrack", "block/cube_column", "end=block/netherrack_top", "side=block/netherrack");
        model("block/redstone_ore_on", "block/cube_all", "all=block/redstone_ore_on");
        model("block/sugar_cane", "block/cross", "cross=block/sugar_cane");
        model("block/tuff", "block/cube_column", "end=block/tuff_top", "side=block/tuff");
        model("item/blaze_powder", "item/generated", "layer0=pv:item/concentrate_of_strength");
        model("item/breeze_rod", "item/generated", "layer0=item/breeze_rod");
        model("item/charcoal", "item/generated", "layer0=item/coal");
        model("item/fermented_spider_eye", "item/generated", "layer0=pv:item/corrupted_wart_powder");
        model("item/lingering_potion", "item/generated", "layer0=item/potion_overlay_with_effects",
                "layer1=item/lingering_potion");
        model("item/mace", "item/handheld_mace", "layer0=item/mace");
        model("item/magma_cream", "item/generated", "layer0=pv:item/concentrate_of_fire");
        model("item/potion", "item/generated", "layer0=item/potion_overlay_with_effects", "layer1=item/potion");
        model("item/splash_potion", "item/generated", "layer0=item/potion_overlay_with_effects",
                "layer1=item/splash_potion");
        model("item/water_bottle", "item/generated", "layer0=item/potion_overlay", "layer1=item/potion");
        model("item/water_bottle_lingering", "item/generated", "layer0=item/potion_overlay",
                "layer1=item/lingering_potion");
        model("item/water_bottle_splash", "item/generated", "layer0=item/potion_overlay", "layer1=item/splash_potion");
        model("item/wind_charge", "item/generated", "layer0=item/wind_charge");
        model("pv:block/brown_mud_brick_wall_inventory", "block/wall_inventory", "wall=pv:block/brown_mud_bricks");
        model("pv:block/corrupted_wart_stage0", "block/crop", "crop=pv:block/corrupted_wart_stage0");
        model("pv:block/corrupted_wart_stage1", "block/crop", "crop=pv:block/corrupted_wart_stage1");
        model("pv:block/corrupted_wart_stage2", "block/crop", "crop=pv:block/corrupted_wart_stage2");
        model("pv:block/dripstone_brick_wall_inventory", "block/wall_inventory", "wall=pv:block/dripstone_bricks");
        model("pv:block/dripstone_pillar", "block/cube_column", "end=pv:block/dripstone_pillar_top",
                "side=pv:block/dripstone_pillar");
        model("pv:block/dripstone_pillar_horizontal", "block/cube_column_horizontal",
                "end=pv:block/dripstone_pillar_top", "side=pv:block/dripstone_pillar");
        model("pv:block/dripstone_wall_inventory", "block/wall_inventory", "wall=block/dripstone_block");
        model("pv:block/extinguished_wall_torch", "block/template_torch_wall", "torch=pv:block/extinguished_torch");
        model("pv:block/pale_shroom_1", "block/cross", "cross=pv:block/pale_shroom");
        model("pv:block/polished_dripstone_slab_double", "block/cube_column", "end=pv:block/polished_dripstone",
                "side=pv:block/polished_dripstone_slab_side");
        model("pv:block/polished_stone_slab", "block/slab", "bottom=pv:block/polished_stone",
                "side=pv:block/polished_stone_slab_side", "top=pv:block/polished_stone");
        model("pv:block/polished_stone_slab_top", "block/slab_top", "bottom=pv:block/polished_stone",
                "side=pv:block/polished_stone_slab_side", "top=pv:block/polished_stone");
        model("pv:block/smoldering_torch_0", "block/template_torch", "torch=pv:block/smoldering_torch_0");
        model("pv:block/smoldering_torch_1", "block/template_torch", "torch=pv:block/smoldering_torch_1");
        model("pv:block/smoldering_torch_2", "block/template_torch", "torch=pv:block/smoldering_torch_2");
        model("pv:block/smoldering_wall_torch_0", "block/template_torch_wall", "torch=pv:block/smoldering_torch_0");
        model("pv:block/smoldering_wall_torch_1", "block/template_torch_wall", "torch=pv:block/smoldering_torch_1");
        model("pv:block/smoldering_wall_torch_2", "block/template_torch_wall", "torch=pv:block/smoldering_torch_2");
        model("pv:block/sugar_cane_growing", "block/cross", "cross=pv:block/sugar_cane_growing");
        model("pv:block/sugar_cane_grown", "block/cross", "cross=pv:block/sugar_cane_grown");
        model("pv:block/sugar_cane_young", "block/cross", "cross=pv:block/sugar_cane_young");
        model("pv:block/terracotta_brick_wall_inventory", "block/wall_inventory", "wall=pv:block/terracotta_bricks");
        model("pv:block/terracotta_chiseled", "block/cube_column", "end=pv:block/terracotta_chiseled_top",
                "side=pv:block/terracotta_chiseled");
        model("pv:block/wheat_grass", "block/tinted_cross", "cross=pv:block/wheat_grass");
        model("pv:block/wheat_grass_muddy", "block/tinted_cross", "cross=pv:block/wheat_grass_muddy");
        model("pv:block/wild_wheat", "block/tinted_cross", "cross=pv:block/wild_wheat");
        model("pv:block/wild_wheat_muddy", "block/tinted_cross", "cross=pv:block/wild_wheat_muddy");
        model("pv:block/withered_wart_stage0", "block/crop", "crop=pv:block/withered_wart_stage0");
        model("pv:block/withered_wart_stage1", "block/crop", "crop=pv:block/withered_wart_stage1");
        model("pv:block/withered_wart_stage2", "block/crop", "crop=pv:block/withered_wart_stage2");
        model("pv:item/bottle_of_ender", "item/generated", "layer0=pv:item/ender_bottle");
        model("pv:item/bottle_of_ender_lingering", "item/generated", "layer0=pv:item/lingering_bottle_of_ender");
        model("pv:item/bottle_of_ender_splash", "item/generated", "layer0=pv:item/splash_bottle_of_ender");
        model("pv:item/brown_mushroom_cluster", "item/generated", "layer0=pv:block/brown_mushroom_tall");
        model("pv:item/fallen_leaves", "item/generated", "layer0=block/leaf_litter");
        model("pv:item/pale_shroom", "item/generated", "layer0=pv:block/pale_shroom");
    }

    @Override
    public void generateItemModels(ItemModelGenerators generators) {
        this.models = generators.modelOutput;
        this.items = generators.itemModelOutput;
        for (Block block : BuiltInRegistries.BLOCK) {
            if (!(block instanceof TreeBlock tree)) continue;
            this.items.accept(tree.asItem(), ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(tree.log())));
        }
        for (Identifier concentrate : BuiltInRegistries.ITEM.keySet()) {
            if (!concentrate.getNamespace().equals("players-versus") || !concentrate.getPath().startsWith("concentrate_of_")) continue;
            String model = "pv:item/concentrates/" + concentrate.getPath();
            model(model, "item/generated", "layer0=pv:item/" + concentrate.getPath());
            item("pv:" + concentrate.getPath(), model);
        }
        for (String tool : List.of("axe", "hoe", "pickaxe", "shovel", "sword")) {
            model("pv:item/copper_equipment/copper_" + tool, "item/handheld", "layer0=pv:item/copper_" + tool);
            model("pv:item/copper_equipment_exposed/copper_" + tool, "item/handheld", "layer0=pv:item/copper_" + tool + "_exposed");
            // It greens as it wears
            this.items.accept(VersusRecipes.item("pv:copper_" + tool), ItemModelUtils.rangeSelect(new Damage(true), List.of(
                    ItemModelUtils.override(plainModel("item/copper_" + tool), 0),
                    ItemModelUtils.override(plainModel("pv:item/copper_equipment/copper_" + tool), 0.6f),
                    ItemModelUtils.override(plainModel("pv:item/copper_equipment_exposed/copper_" + tool), 0.85f))));
        }
        // Exposed copper armour with each trim; copper's own trim is a darker one
        List<String> trims = List.of("quartz", "iron", "netherite", "redstone", "copper", "gold", "emerald", "diamond", "lapis", "amethyst", "resin");
        for (String piece : List.of("helmet", "chestplate", "leggings", "boots")) {
            armour("pv:copper_" + piece, "item/copper_" + piece, trims);
            armour("pv:copper_" + piece + "_waxed", "item/copper_" + piece, trims);
            armour("pv:copper_" + piece + "_exposed", "pv:item/copper_equipment_exposed/copper_" + piece, trims);
            model("pv:item/copper_equipment_exposed/copper_" + piece, "item/generated", "layer0=pv:item/copper_" + piece + "_exposed");
            for (String trim : trims) {
                model("pv:item/copper_equipment_exposed/copper_" + piece + "_" + trim + "_trim", "item/generated", "layer0=pv:item/copper_" + piece + "_exposed",
                        "layer1=" + (trim.equals("copper") ? "pv:item/trims/" + piece + "_trim_copper_darker" : "trims/items/" + piece + "_trim_" + trim));
            }
        }
        // Vanilla's needle, half a step at its first and last looks
        List<RangeSelectItemModel.Entry> needle = new ArrayList<>();
        for (int look = 0; look <= 32; look++) {
            needle.add(ItemModelUtils.override(plainModel("item/recovery_compass_%02d".formatted((look + 16) % 32)), Math.max(0, look - 0.5f)));
        }
        this.items.accept(VersusRecipes.item("pv:recovery_compass"),
                ItemModelUtils.rangeSelect(new CompassAngle(true, CompassAngleState.CompassTarget.RECOVERY), 32, needle));
        this.items.accept(VersusRecipes.item("pv:fallen_leaves"),
                ItemModelUtils.tintedModel(VersusRecipes.id("pv:item/fallen_leaves"), ItemModelUtils.constantTint(-12012264)));
        item("pv:cypress_leaves", "pv:block/cypress_leaves");
        flat("pv:lemon");
        item("pv:brown_clay", "block/packed_mud");
        flat("pv:brown_clay_ball");
        item("pv:brown_clay_brick_slab", "block/mud_brick_slab");
        item("pv:brown_clay_brick_stairs", "block/mud_brick_stairs");
        item("pv:brown_clay_brick_wall", "block/mud_brick_wall_inventory");
        item("pv:brown_clay_bricks", "block/mud_bricks");
        item("pv:brown_mud", "pv:block/brown_mud");
        item("pv:brown_mud_brick_slab", "pv:block/brown_mud_brick_slab");
        item("pv:brown_mud_brick_stairs", "pv:block/brown_mud_brick_stairs");
        item("pv:brown_mud_brick_wall", "pv:block/brown_mud_brick_wall_inventory");
        item("pv:brown_mud_bricks", "pv:block/brown_mud_bricks");
        item("pv:brown_mushroom_cluster", "pv:item/brown_mushroom_cluster");
        item("pv:chiseled_terracotta", "pv:block/terracotta_chiseled");
        flat("pv:clovers");
        item("pv:copper_axe_waxed", "item/copper_axe");
        item("pv:copper_hoe_waxed", "item/copper_hoe");
        item("pv:copper_pickaxe_waxed", "item/copper_pickaxe");
        item("pv:copper_shovel_waxed", "item/copper_shovel");
        item("pv:copper_sword_waxed", "item/copper_sword");
        handheld("pv:corrupted_wart");
        handheld("pv:corrupted_wart_powder");
        item("pv:creeper_spore_blossom", "pv:block/creeper_spore_blossom0");
        item("pv:cut_lapis", "pv:block/cut_lapis");
        item("pv:cut_lapis_slab", "pv:block/cut_lapis_slab");
        item("pv:cut_lapis_stairs", "pv:block/cut_lapis_stairs");
        item("pv:dripstone_brick_slab", "pv:block/dripstone_brick_slab");
        item("pv:dripstone_brick_stairs", "pv:block/dripstone_brick_stairs");
        item("pv:dripstone_brick_wall", "pv:block/dripstone_brick_wall_inventory");
        item("pv:dripstone_bricks", "pv:block/dripstone_bricks");
        item("pv:dripstone_pillar", "pv:block/dripstone_pillar");
        item("pv:dripstone_slab", "pv:block/dripstone_slab");
        item("pv:dripstone_stairs", "pv:block/dripstone_stairs");
        item("pv:dripstone_wall", "pv:block/dripstone_wall_inventory");
        handheld("pv:extinguished_torch");
        flat("pv:four_leaf_clover");
        handheld("pv:glistering_beetroot");
        item("pv:gray_clay", "block/clay");
        item("pv:gray_mud", "block/mud");
        flat("pv:ice_cube_spawn_egg");
        item("pv:ladder", "item/ladder");
        flat("pv:living_flame");
        flat("pv:mushroom_creeper_spawn_egg");
        flat("pv:mushroom_spider_spawn_egg");
        flat("pv:pale_creeper_spawn_egg");
        item("pv:pale_shroom", "pv:item/pale_shroom");
        flat("pv:pale_spider_spawn_egg");
        flat("pv:pale_villager_spawn_egg");
        flat("pv:pale_wandering_trader_spawn_egg");
        flat("pv:pale_wolf_spawn_egg");
        flat("pv:pale_zombie_spawn_egg");
        flat("pv:player_zombie_spawn_egg");
        item("pv:polished_dripstone", "pv:block/polished_dripstone");
        item("pv:polished_dripstone_slab", "pv:block/polished_dripstone_slab");
        item("pv:polished_dripstone_stairs", "pv:block/polished_dripstone_stairs");
        item("pv:polished_stone", "pv:block/polished_stone");
        item("pv:polished_stone_slab", "pv:block/polished_stone_slab");
        item("pv:polished_stone_stairs", "pv:block/polished_stone_stairs");
        handheld("pv:smoldering_torch");
        item("pv:terracotta_brick_slab", "pv:block/terracotta_brick_slab");
        item("pv:terracotta_brick_stairs", "pv:block/terracotta_brick_stairs");
        item("pv:terracotta_brick_wall", "pv:block/terracotta_brick_wall_inventory");
        item("pv:terracotta_bricks", "pv:block/terracotta_bricks");
        item("pv:terracotta_tile_slab", "pv:block/terracotta_tile_slab");
        item("pv:terracotta_tile_stairs", "pv:block/terracotta_tile_stairs");
        item("pv:terracotta_tiles", "pv:block/terracotta_tiles");
        flat("pv:watchling_spawn_egg");
        item("pv:wheat_grass", "pv:block/wheat_grass");
        item("pv:wild_wheat", "pv:block/wild_wheat");
        flat("pv:wildfire_spawn_egg");
        flat("pv:withered_wart");
        flat("pv:zombie_chicken_spawn_egg");
        flat("pv:zombie_wolf_spawn_egg");
    }

    /** Blocks that look different by a property, or by where they stand. */
    private void varied(BlockModelGenerators generators) {
        byProperty("redstone_ore", BlockStateProperties.LIT, lit -> "block/redstone_ore" + (lit ? "_on" : ""));
        byProperty("deepslate_redstone_ore", BlockStateProperties.LIT, lit -> "block/deepslate_redstone_ore" + (lit ? "_on" : ""));
        byProperty("sugar_cane", BlockStateProperties.AGE_15, age -> age < 3 ? "pv:block/sugar_cane_young" : age < 11 ? "pv:block/sugar_cane_growing"
                : age < 15 ? "pv:block/sugar_cane_grown" : "block/sugar_cane");
        for (String wart : List.of("corrupted_wart", "withered_wart")) {
            byProperty("pv:" + wart, BlockStateProperties.AGE_3, age -> "pv:block/" + wart + "_stage" + (age + 1) / 2);
        }
        for (String plant : List.of("wheat_grass", "wild_wheat")) {
            byProperty("pv:" + plant, WheatGrassBlock.IS_MUDDY, muddy -> "pv:block/" + plant + (muddy ? "_muddy" : ""));
        }
        for (String colour : List.of("brown", "red")) {
            byProperty("pv:" + colour + "_mushrooms", StagedMushroomBlock.MUSHROOMS,
                    many -> many == 1 ? "block/" + colour + "_mushroom" : "pv:block/" + colour + "_mushrooms_" + many);
        }
        byProperty("pv:pale_shroom", StagedMushroomBlock.MUSHROOMS, many -> "pv:block/pale_shroom_" + many);
        for (int many = 2; many <= 3; many++) {
            model("pv:block/pale_shroom_" + many, "pv:block/brown_mushrooms_" + many, "short=pv:block/pale_shroom", "tall=pv:block/pale_shroom_tall");
        }
        byProperty("pv:creeper_spore_blossom", CreeperSporeBlock.AGE, age -> "pv:block/creeper_spore_blossom" + age);
        model("pv:block/creeper_spore_blossom1", "pv:block/creeper_spore_blossom0", "flower=pv:block/creeper_spore1", "particle=pv:block/creeper_spore1");
        generators.createSegmentedBlock(VersusRecipes.block("pv:fallen_leaves"),
                variant("block/leaf_litter_1"), when -> when.term(BlockStateProperties.SEGMENT_AMOUNT, 1),
                variant("block/leaf_litter_2"), when -> when.term(BlockStateProperties.SEGMENT_AMOUNT, 2, 3),
                variant("block/leaf_litter_3"), when -> when.term(BlockStateProperties.SEGMENT_AMOUNT, 3),
                variant("block/leaf_litter_4"), when -> when.term(BlockStateProperties.SEGMENT_AMOUNT, 4));
        this.states.accept(BlockModelGenerators.createSimpleBlock(Blocks.FIREFLY_BUSH, looks("block/firefly_bush", "block/firefly_bush",
                "block/firefly_bush_emissive", "block/firefly_bush_emissive1", "block/firefly_bush_emissive2")));
        this.states.accept(BlockModelGenerators.createSimpleBlock(VersusRecipes.block("pv:smoldering_torch"),
                looks("pv:block/smoldering_torch_0", "pv:block/smoldering_torch_1", "pv:block/smoldering_torch_2")));
        wallTorch("pv:smoldering_wall_torch", looks("pv:block/smoldering_wall_torch_0", "pv:block/smoldering_wall_torch_1",
                "pv:block/smoldering_wall_torch_2"));
        wallTorch("pv:extinguished_wall_torch", variant("pv:block/extinguished_wall_torch"));
        this.states.accept(BlockModelGenerators.createRotatedPillarWithHorizontalVariant(VersusRecipes.block("pv:dripstone_pillar"),
                variant("pv:block/dripstone_pillar"), variant("pv:block/dripstone_pillar_horizontal")));
    }

    /** A model filling in its parent's textures. */
    private void model(String id, String parent, String... textures) {
        TextureSlot[] slots = new TextureSlot[textures.length];
        TextureMapping mapping = new TextureMapping();
        for (int i = 0; i < textures.length; i++) {
            String[] slot = textures[i].split("=", 2);
            slots[i] = TextureSlot.create(slot[0]);
            mapping.put(slots[i], new Material(VersusRecipes.id(slot[1])));
        }
        new ModelTemplate(Optional.of(VersusRecipes.id(parent)), Optional.empty(), slots).create(VersusRecipes.id(id), mapping, this.models);
    }

    /** A block with one model. */
    private void block(String block, String model) {
        this.states.accept(BlockModelGenerators.createSimpleBlock(VersusRecipes.block(block), variant(model)));
    }

    /** A block with one model of its own, block/its name. */
    private void block(String block, String parent, String... textures) {
        String model = blockModel(block);
        model(model, parent, textures);
        block(block, model);
    }

    private void stairs(String block, String texture) {
        String model = blockModel(block);
        model(model, "block/stairs", "bottom=" + texture, "side=" + texture, "top=" + texture);
        model(model + "_inner", "block/inner_stairs", "bottom=" + texture, "side=" + texture, "top=" + texture);
        model(model + "_outer", "block/outer_stairs", "bottom=" + texture, "side=" + texture, "top=" + texture);
        stairsState(block, model);
    }

    private void stairsState(String block, String model) {
        this.states.accept(BlockModelGenerators.createStairs(VersusRecipes.block(block), variant(model + "_inner"), variant(model), variant(model + "_outer")));
    }

    /** A slab of one texture; a double slab is the given model. */
    private void slab(String block, String texture, String doubleSlab) {
        String model = blockModel(block);
        model(model, "block/slab", "bottom=" + texture, "side=" + texture, "top=" + texture);
        model(model + "_top", "block/slab_top", "bottom=" + texture, "side=" + texture, "top=" + texture);
        slabState(block, model, model + "_top", doubleSlab);
    }

    private void slabState(String block, String bottom, String top, String doubleSlab) {
        this.states.accept(BlockModelGenerators.createSlab(VersusRecipes.block(block), variant(bottom), variant(top), variant(doubleSlab)));
    }

    private void wall(String block, String texture) {
        String model = blockModel(block);
        model(model + "_post", "block/template_wall_post", "wall=" + texture);
        model(model + "_side", "block/template_wall_side", "wall=" + texture);
        model(model + "_side_tall", "block/template_wall_side_tall", "wall=" + texture);
        this.states.accept(BlockModelGenerators.createWall(VersusRecipes.block(block), variant(model + "_post"), variant(model + "_side"), variant(model + "_side_tall")));
    }

    /** An item drawn flat, or held like a tool, from item/its name. */
    private void flat(String item) {
        String model = itemModel(item);
        model(model, "item/generated", "layer0=" + model);
        item(item, model);
    }

    private void handheld(String item) {
        String model = itemModel(item);
        model(model, "item/handheld", "layer0=" + model);
        item(item, model);
    }

    private void item(String item, String model) {
        this.items.accept(VersusRecipes.item(item), ItemModelUtils.plainModel(VersusRecipes.id(model)));
    }

    /** Armour that shows its trim: the model for each material is the plain one's name and the material's. */
    private void armour(String item, String model, List<String> trims) {
        this.items.accept(VersusRecipes.item(item), ItemModelUtils.select(new TrimMaterialProperty(), plainModel(model), trims.stream()
                .map(trim -> ItemModelUtils.when(ResourceKey.create(Registries.TRIM_MATERIAL, VersusRecipes.id(trim)),
                        plainModel(model + "_" + trim + "_trim"))).toList()));
    }

    private static ItemModel.Unbaked plainModel(String model) {
        return ItemModelUtils.plainModel(VersusRecipes.id(model));
    }

    /** A block with one model for each value of a property. */
    private <T extends Comparable<T>> void byProperty(String block, Property<T> property, Function<T, String> model) {
        this.states.accept(MultiVariantGenerator.dispatch(VersusRecipes.block(block))
                .with(PropertyDispatch.initial(property).generate(value -> variant(model.apply(value)))));
    }

    private void wallTorch(String block, MultiVariant looks) {
        this.states.accept(MultiVariantGenerator.dispatch(VersusRecipes.block(block), looks).with(BlockModelGenerators.ROTATION_TORCH));
    }

    private void treeFace(String name, Direction face, String turn) {
        this.models.accept(VersusRecipes.id("pv:block/tree_face/" + name), () -> JsonParser.parseString("""
                {"parent": "minecraft:block/block", "elements": [{"from": [0, 0, 0], "to": [16, 16, 16],
                "faces": {"%1$s": {"texture": "#texture", "cullface": "%1$s"%2$s}}}]}"""
                .formatted(face.getSerializedName(), turn)));
    }

    /** A tree block: on each side its log's bark, or the cut wood under it, turned with the log. */
    private void tree(TreeBlock tree) {
        String name = "pv:block/" + BuiltInRegistries.BLOCK.getKey(tree).getPath() + "/", log = BuiltInRegistries.BLOCK.getKey(tree.log()).getPath();
        MultiPartGenerator parts = MultiPartGenerator.multiPart(tree);
        for (boolean bark : new boolean[]{true, false}) {
            String look = bark ? "_bark" : "_cut", texture = "texture=block/" + (bark ? "" : "stripped_") + log, particle = "particle=block/" + log;
            model(name + "up_horizontal" + look, "pv:block/tree_face/up_horizontal", texture + "_top", particle);
            for (Direction face : Direction.values()) {
                String model = name + face.getSerializedName() + look;
                model(model, "pv:block/tree_face/" + face.getSerializedName(), texture + (face.getAxis().isVertical() ? "_top" : ""), particle);
                MultiVariant upright = variant(model), lying = face == Direction.UP ? variant(name + "up_horizontal" + look) : upright;
                Direction north = OctahedralGroup.BLOCK_ROT_X_90.rotate(face), east = OctahedralGroup.BLOCK_ROT_Y_90.rotate(north);
                parts.with(side(Direction.Axis.Y, face, bark), upright)
                        .with(side(Direction.Axis.Z, north, bark), lying.with(BlockModelGenerators.X_ROT_90))
                        .with(side(Direction.Axis.X, east, bark), lying.with(BlockModelGenerators.X_ROT_90.then(BlockModelGenerators.Y_ROT_90)));
            }
        }
        this.states.accept(parts);
    }

    private static ConditionBuilder side(Direction.Axis axis, Direction side, boolean bark) {
        return BlockModelGenerators.condition().term(RotatedPillarBlock.AXIS, axis).term(TreeBlock.FACES.get(side), bark);
    }

    private static MultiVariant cobblestone(String shape) {
        return looks(IntStream.range(0, 5).mapToObj(look -> "block/cobblestone/" + shape + "/" + look).toArray(String[]::new));
    }

    /** One of these models at each place, as likely as each other. */
    private static MultiVariant looks(String... models) {
        return BlockModelGenerators.variants(Arrays.stream(models).map(VersusModels::plain).toArray(Variant[]::new));
    }

    private static Variant plain(String model) {
        return BlockModelGenerators.plainModel(VersusRecipes.id(model));
    }

    private static MultiVariant variant(String model) {
        return BlockModelGenerators.plainVariant(VersusRecipes.id(model));
    }

    private static String blockModel(String block) {
        return block.startsWith("pv:") ? "pv:block/" + block.substring(3) : "block/" + block;
    }

    private static String itemModel(String item) {
        return item.startsWith("pv:") ? "pv:item/" + item.substring(3) : "item/" + item;
    }
}
