package frootloops.versus.gametest;

import frootloops.versus.VersusSettings;
import frootloops.versus.mod.Combat;
import frootloops.versus.mod.environment.CustomBlocks;
import frootloops.versus.mod.items_and_effects.brewing.CustomStatusEffects;
import frootloops.versus.mod.items_and_effects.throwing.SlimeballEntity;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

/**
 * Behaviour that moved from the mod's mixins to Fabric API's events and registries, pinned as it was before the move:
 * each test was written against the mixin and passes the same against the event.
 */
public class FabricHooksGameTest {

    @GameTest
    public void mobsKeepOffTheModsMud(GameTestHelper helper) {
        // A floor of stone with a mud block in it; a zombie beside it
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        BlockPos mud = new BlockPos(2, 0, 2), beside = new BlockPos(1, 1, 2), onMud = mud.above(), away = new BlockPos(0, 1, 0);
        helper.setBlock(mud, CustomBlocks.GRAY_MUD);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, away);
        // The mud's own place, the place on top of it, the place beside it, and one well away
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(mud)), PathType.DAMAGING, "the mud's own path type");
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(onMud)), PathType.DAMAGING, "the path type on the mud");
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(beside)), PathType.DAMAGING_IN_NEIGHBOR, "the path type beside the mud");
        helper.assertValueEqual(WalkNodeEvaluator.getPathTypeStatic(zombie, helper.absolutePos(away)), PathType.WALKABLE, "the path type away from it");
        helper.succeed();
    }

    /**
     * The swamp (vanilla's, changed in every world type) grows its marsh before anything else, and floats its clumps of
     * waterlogged leaves after its trees (placed by their noise: BiomeDataTest), with the marsh's clearings after them.
     */
    @GameTest
    public void theSwampFloatsWaterloggedLeavesAfterItsTrees(GameTestHelper helper) {
        List<String> plants = biome(helper, Biomes.SWAMP).getGenerationSettings().features().get(GenerationStep.Decoration.VEGETAL_DECORATION.ordinal())
                .stream().map(feature -> feature.unwrapKey().orElseThrow().identifier().toString()).toList();
        helper.assertValueEqual(plants.getFirst(), "players-versus:marsh", "the swamp's first plant step");
        helper.assertTrue(plants.indexOf("players-versus:waterlogged_leaves") > plants.indexOf("players-versus:trees_swamp")
                && plants.indexOf("players-versus:trees_swamp") >= 0, "the swamp's leaves should come after its trees: " + plants);
        helper.assertTrue(plants.indexOf("players-versus:marsh_tall_grass") > plants.indexOf("players-versus:waterlogged_leaves"),
                "the marsh's clearings should come after the leaves: " + plants);
        helper.succeed();
    }

    /** The mangrove swamp's foliage is a clear green (green leads red by 50) in place of vanilla's yellow-brown #8db127. */
    @GameTest
    public void theMangroveSwampsFoliageIsAClearGreen(GameTestHelper helper) {
        int rgb = biome(helper, Biomes.MANGROVE_SWAMP).getSpecialEffects().foliageColorOverride().orElseThrow();
        helper.assertTrue((rgb & 0xFFFFFF) != 0x8db127, "the mangrove swamp's foliage is vanilla's");
        helper.assertTrue((rgb >> 8 & 255) - (rgb >> 16 & 255) >= 50, Integer.toHexString(rgb) + " isn't a clear green: green must lead red by 50");
        helper.succeed();
    }

    /** A haunting mob, unseen and afloat, is seen and falls again once its Haunting ends, blighted and slowed for a while. */
    @GameTest
    public void hauntingEndsInBlightAndSlowness(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(1, 1, 1));
        cow.addEffect(new MobEffectInstance(CustomStatusEffects.HAUNTING, 200));
        helper.assertTrue(cow.isInvisible() && cow.isNoGravity(), "a haunting cow should be unseen and afloat");
        helper.assertTrue(!cow.hasEffect(CustomStatusEffects.BLIGHT) && !cow.hasEffect(MobEffects.SLOWNESS), "its Haunting hasn't ended yet");
        double speed = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        cow.removeEffect(CustomStatusEffects.HAUNTING);
        helper.assertTrue(!cow.isInvisible() && !cow.isNoGravity(), "the cow should be seen and fall again");
        helper.assertTrue(cow.hasEffect(CustomStatusEffects.BLIGHT) && cow.hasEffect(MobEffects.SLOWNESS), "the end of Haunting should blight and slow it");
        helper.assertTrue(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "the cow isn't slower");
        helper.succeed();
    }

    /** With everyone deep asleep the ticks speed up and the hostiles near a sleeper come for them; once one is up, all is as before. */
    @GameTest
    public void theNightGoesByQuicklyWhileEveryoneSleeps(GameTestHelper helper) throws ReflectiveOperationException {
        ServerLevel level = helper.getLevel();
        TickRateManager ticks = level.getServer().tickRateManager();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // Well above the other tests' mobs
        Vec3 bed = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 90, 2)));
        player.snapTo(bed);
        // They note whom they're sent after: the mock player is always creative, whom vanilla's mobs drop as a target
        Set<LivingEntity> sentAfter = new HashSet<>();
        List<Zombie> zombies = IntStream.range(0, 24).mapToObj(i -> (Zombie) new Zombie(EntityTypes.ZOMBIE, level) {
            @Override
            public void setTarget(@Nullable LivingEntity target) {
                if (target != null) sentAfter.add(target);
            }
        }).toList();
        zombies.forEach(zombie -> {
            zombie.setNoAi(true);
            zombie.snapTo(bed.add(1.0, 0.0, 1.0));
            level.addFreshEntity(zombie);
        });
        boolean[] asleep = {true};
        SleepStatus sleepers = new SleepStatus() {
            @Override
            public boolean areEnoughSleeping(int percentage) {
                return asleep[0];
            }

            @Override
            public boolean areEnoughDeepSleeping(int percentage, List<ServerPlayer> players) {
                return asleep[0];
            }
        };
        Method check = Arrays.stream(ServerLevel.class.getDeclaredMethods()).filter(method -> method.getName().endsWith("$fastForward")).findFirst().orElseThrow();
        check.setAccessible(true);
        try {
            helper.assertTrue(!(boolean) check.invoke(level, sleepers, 100), "vanilla's skip to the morning should never happen");
            helper.assertTrue(VersusSettings.Gameplay.isFastForwardingTime && ticks.tickrate() == VersusSettings.Gameplay.SLEEP_TICK_SPEED, "time doesn't go by quickly");
            helper.assertTrue(sentAfter.contains(player), "no zombie comes for the sleeper");
            asleep[0] = false;
            helper.assertTrue(!(boolean) check.invoke(level, sleepers, 100), "vanilla's skip to the morning should never happen");
            helper.assertTrue(!VersusSettings.Gameplay.isFastForwardingTime && ticks.tickrate() == 20.0F, "time still goes by quickly with someone up");
        } finally {
            VersusSettings.Gameplay.isFastForwardingTime = false;
            ticks.setTickRate(20.0F);
            zombies.forEach(Entity::discard);
            level.getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    /** Slime balls and fire charges are thrown, as snowballs are; each then waits a while, and costs one. */
    @GameTest
    public void slimeBallsFireChargesAndSnowballsAreThrown(GameTestHelper helper) {
        thrown(helper, Items.SLIME_BALL, SlimeballEntity.class);
        thrown(helper, Items.FIRE_CHARGE, LargeFireball.class);
        thrown(helper, Items.SNOWBALL, Snowball.class);
        helper.succeed();
    }

    private static void thrown(GameTestHelper helper, Item item, Class<? extends Entity> as) {
        Player player = holding(helper, new ItemStack(item, 3));
        helper.assertTrue(player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND) instanceof InteractionResult.Success, item + " wasn't used");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2, item + " left of 3");
        helper.assertTrue(player.getCooldowns().isOnCooldown(new ItemStack(item)), item + " can be thrown again at once");
        List<? extends Entity> thrown = helper.getLevel().getEntitiesOfClass(as, player.getBoundingBox().inflate(2.0));
        thrown.forEach(Entity::discard);
        helper.assertValueEqual(thrown.size(), 1, as.getSimpleName() + "s thrown");
    }

    /** A rocket used while gliding wears the elytra by 8, but never to its end. */
    @GameTest
    public void rocketsWearTheElytra(GameTestHelper helper) {
        for (int wornBefore : new int[]{0, 427}) {
            Player player = holding(helper, new ItemStack(Items.FIREWORK_ROCKET, 3));
            ItemStack elytra = new ItemStack(Items.ELYTRA);
            elytra.setDamageValue(wornBefore);
            player.setItemSlot(EquipmentSlot.CHEST, elytra);
            player.startFallFlying();
            player.getMainHandItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.getLevel().getEntitiesOfClass(FireworkRocketEntity.class, player.getBoundingBox().inflate(2.0)).forEach(Entity::discard);
            helper.assertValueEqual(elytra.getDamageValue(), Math.min(wornBefore + 8, elytra.getMaxDamage() - 1), "the elytra's wear, from " + wornBefore);
        }
        helper.succeed();
    }

    /** A water bottle (or a splash one) wets earth to the mod's mud and clay to vanilla's, but not from below; other potions wet nothing. */
    @GameTest
    public void waterBottlesWetEarthAndClay(GameTestHelper helper) {
        ItemStack water = PotionContents.createItemStack(Items.POTION, Potions.WATER);
        usedOn(helper, water, Blocks.DIRT, Direction.UP, CustomBlocks.BROWN_MUD, true);
        usedOn(helper, water, Blocks.CLAY, Direction.NORTH, Blocks.MUD, true);
        usedOn(helper, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.WATER), Blocks.CLAY, Direction.UP, Blocks.MUD, true);
        usedOn(helper, water, Blocks.DIRT, Direction.DOWN, Blocks.DIRT, false);
        usedOn(helper, water, Blocks.STONE, Direction.UP, Blocks.STONE, false);
        usedOn(helper, PotionContents.createItemStack(Items.POTION, Potions.HEALING), Blocks.DIRT, Direction.UP, Blocks.DIRT, false);
        helper.succeed();
    }

    /** Flint and steel relights a torch that is out, standing or on a wall, and still lights a fire elsewhere. */
    @GameTest
    public void flintAndSteelRelightsTorches(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        for (Block out : new Block[]{CustomBlocks.EXTINGUISHED_TORCH, CustomBlocks.SMOLDERING_TORCH}) {
            helper.assertValueEqual(usedOn(helper, new ItemStack(Items.FLINT_AND_STEEL), out, Direction.UP, Blocks.TORCH, true).getDamageValue(), 1, "the flint and steel's wear");
        }
        usedOn(helper, new ItemStack(Items.FLINT_AND_STEEL), CustomBlocks.EXTINGUISHED_WALL_TORCH, Direction.UP, Blocks.WALL_TORCH, true);
        usedOn(helper, new ItemStack(Items.FLINT_AND_STEEL), Blocks.STONE, Direction.UP, Blocks.STONE, true);
        helper.assertBlockPresent(Blocks.FIRE, new BlockPos(2, 3, 2));
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.AIR);
        helper.succeed();
    }

    /** The stack used by a player on a block set two up in the middle of the room: what it is after, and whether that counts as a use. */
    private static ItemStack usedOn(GameTestHelper helper, ItemStack stack, Block block, Direction face, Block after, boolean used) {
        BlockPos at = new BlockPos(2, 2, 2);
        helper.setBlock(at, block);
        Player player = holding(helper, stack.copy());
        ItemStack held = player.getMainHandItem();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(at)), face, helper.absolutePos(at), false);
        InteractionResult result = held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result instanceof InteractionResult.Success == used, stack + " used on " + block + ": " + result);
        helper.assertBlockPresent(after, at);
        if (used && stack.has(DataComponents.POTION_CONTENTS)) helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle isn't empty");
        return held;
    }

    /** No one starts to glide just as something hits them. */
    @GameTest
    public void aBlowStopsAGlide(GameTestHelper helper) {
        Player player = holding(helper, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        player.setOnGround(false);
        player.tickCount = 100;
        helper.assertTrue(player.tryToStartFallFlying(), "the player can't glide");
        player.stopFallFlying();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        player.setLastHurtByMob(zombie);
        helper.assertTrue(!player.tryToStartFallFlying(), "the player glides on, just hit");
        player.tickCount += 2;
        helper.assertTrue(player.tryToStartFallFlying(), "the player can't glide again two ticks later");
        helper.succeed();
    }

    /** A block mined by hand is brushed on the face it's mined from. */
    @GameTest
    public void suspiciousSandIsBrushedByHandOnTheFaceItIsMinedFrom(GameTestHelper helper) {
        BlockPos sand = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SUSPICIOUS_SAND);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.snapTo(Vec3.atBottomCenterOf(sand.west(2)));
            player.gameMode.handleBlockBreakAction(sand, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.WEST, 400, 0);
            for (int i = 0; i < 9; i++) {
                player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
                player.gameMode.tick();
            }
            BrushableBlockEntity brushed = helper.getBlockEntity(new BlockPos(2, 1, 2), BrushableBlockEntity.class);
            helper.assertValueEqual(brushed.getHitDirection(), Direction.WEST, "the face brushed");
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        helper.succeed();
    }

    /** The attributes the mod gives vanilla's mobs and the player, and what each has at all. */
    @GameTest
    public void mobsHaveTheModsAttributes(GameTestHelper helper) {
        attributes(helper, EntityTypes.POLAR_BEAR, Map.of(Attributes.MAX_HEALTH, 60.0, Attributes.FOLLOW_RANGE, 30.0, Attributes.MOVEMENT_SPEED, (double) 0.36F, Attributes.ATTACK_DAMAGE, 12.0));
        attributes(helper, EntityTypes.PIG, Map.of(Attributes.MAX_HEALTH, 16.0, Attributes.FOLLOW_RANGE, 9.0, Attributes.MOVEMENT_SPEED, 0.28, Attributes.ATTACK_DAMAGE, 1.0, Attributes.TEMPT_RANGE, 10.0));
        attributes(helper, EntityTypes.SILVERFISH, Map.of(Attributes.MAX_HEALTH, 3.0, Attributes.MOVEMENT_SPEED, 0.25, Attributes.ATTACK_DAMAGE, 1.0));
        attributes(helper, EntityTypes.CREAKING, Map.of(Attributes.MAX_HEALTH, 1.0, Attributes.MOVEMENT_SPEED, (double) 0.4F, Attributes.ATTACK_DAMAGE, 6.0, Attributes.FOLLOW_RANGE, 32.0, Attributes.STEP_HEIGHT, 1.0625));
        attributes(helper, EntityTypes.PLAYER, Map.of(Attributes.ATTACK_DAMAGE, (double) Combat.PLAYER_BASE_ATTACK_DAMAGE, Attributes.ATTACK_SPEED, (double) Combat.PLAYER_BASE_ATTACK_SPEED,
                Attributes.ENTITY_INTERACTION_RANGE, (double) Combat.PLAYER_BASE_ATTACK_REACH, Attributes.BLOCK_INTERACTION_RANGE, 5.0, Attributes.MOVEMENT_SPEED, (double) 0.1F, Attributes.WAYPOINT_TRANSMIT_RANGE, 6.0E7,
                BuiltInRegistries.ATTRIBUTE.wrapAsHolder(Combat.CRITICAL_ATTACK_DAMAGE_ATTRIBUTE), Combat.CRITICAL_ATTACK_DAMAGE_ATTRIBUTE.getDefaultValue(),
                BuiltInRegistries.ATTRIBUTE.wrapAsHolder(Combat.SPRINT_ATTACK_DAMAGE_ATTRIBUTE), Combat.SPRINT_ATTACK_DAMAGE_ATTRIBUTE.getDefaultValue()));
        helper.succeed();
    }

    private static void attributes(GameTestHelper helper, EntityType<? extends LivingEntity> type, Map<Holder<Attribute>, Double> expected) {
        AttributeSupplier supplier = DefaultAttributes.getSupplier(type);
        expected.forEach((attribute, value) -> {
            helper.assertTrue(supplier.hasAttribute(attribute), type + " has no " + attribute.getRegisteredName());
            helper.assertValueEqual(supplier.getBaseValue(attribute), value, type + "'s " + attribute.getRegisteredName());
        });
    }

    /** A player in survival, in the middle of the room, with the stack in hand. */
    private static Player holding(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 4, 2))));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static Biome biome(GameTestHelper helper, net.minecraft.resources.ResourceKey<Biome> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(key);
    }
}
