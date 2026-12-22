package frootloops.versus.gametest;

import frootloops.versus.VersusSettings;
import frootloops.versus.mod.environment.CustomBlocks;
import frootloops.versus.mod.items_and_effects.brewing.CustomStatusEffects;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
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

    private static Biome biome(GameTestHelper helper, net.minecraft.resources.ResourceKey<Biome> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getValueOrThrow(key);
    }
}
