package frootloops.versus.mod.items_and_effects;

import frootloops.versus.mod.environment.CustomBlocks;
import frootloops.versus.mod.items_and_effects.throwing.SlimeballEntity;
import net.fabricmc.fabric.api.entity.event.v1.EntityElytraEvents;
import net.fabricmc.fabric.api.event.player.ItemEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ThrowablePotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/** What the mod makes of using vanilla's items, in the air or on a block. A null leaves the use to vanilla. */
public final class ItemUses {

    private ItemUses() {
    }

    static void register() {
        ItemEvents.USE.register(ItemUses::use);
        ItemEvents.USE_ON.register(ItemUses::useOn);
        // A mob's blow stops a glide
        EntityElytraEvents.ALLOW.register(glider -> glider.tickCount - glider.getLastHurtByMobTimestamp() >= 2);
    }

    private static @Nullable InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.SLIME_BALL)) return throwSlimeBall(level, player, stack);
        if (stack.is(Items.FIRE_CHARGE)) return throwFireCharge(level, player, stack);
        if (stack.getItem() instanceof ThrowablePotionItem) {
            // Drawn back like a bow, and thrown when let go (ThrowablePotionItemMixin)
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (stack.is(Items.SNOWBALL)) player.getCooldowns().addCooldown(stack, 8);
        else if (stack.is(Items.FIREWORK_ROCKET)) wearElytra(level, player);
        return null;
    }

    private static InteractionResult throwSlimeBall(Level level, Player player, ItemStack stack) {
        if (!level.isClientSide()) {
            SlimeballEntity slimeBall = new SlimeballEntity(level, player, stack);
            slimeBall.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, 1.5f, 1.0f);
            level.addFreshEntity(slimeBall);
        }
        return thrown(level, player, stack, SoundEvents.EGG_THROW, 8);
    }

    private static InteractionResult throwFireCharge(Level level, Player player, ItemStack stack) {
        if (!level.isClientSide()) {
            LargeFireball fireball = new LargeFireball(level, player, player.getLookAngle(), 1);
            fireball.setPos(player.getEyePosition().add(0.0, -0.05, 0.0));
            level.addFreshEntity(fireball);
        }
        return thrown(level, player, stack, SoundEvents.FIRECHARGE_USE, 20);
    }

    private static InteractionResult thrown(Level level, Player player, ItemStack stack, SoundEvent sound, int cooldown) {
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.NEUTRAL, 0.5f, 0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            player.getCooldowns().addCooldown(stack, cooldown);
        }
        return InteractionResult.SUCCESS;
    }

    /** Durability of elytra is now mainly affected by fireworks, to incentivize gliding. */
    private static void wearElytra(Level level, Player player) {
        ItemStack elytra = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!level.isClientSide() && player.isFallFlying() && !player.getAbilities().instabuild && elytra.is(Items.ELYTRA)) {
            int durabilityLeft = elytra.getMaxDamage() - elytra.getDamageValue();
            elytra.hurtAndBreak(Math.min(durabilityLeft - 1, 8), player, EquipmentSlot.CHEST);
        }
    }

    private static @Nullable InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (stack.getItem() instanceof FlintAndSteelItem) return relightTorch(context, stack, state);
        if (stack.getItem() instanceof PotionItem) return wet(context, stack, state);
        return null;
    }

    private static @Nullable InteractionResult relightTorch(UseOnContext context, ItemStack stack, BlockState state) {
        if (!state.is(CustomBlocks.SMOLDERING_TORCH) && !state.is(CustomBlocks.SMOLDERING_WALL_TORCH)
                && !state.is(CustomBlocks.EXTINGUISHED_TORCH) && !state.is(CustomBlocks.EXTINGUISHED_WALL_TORCH)) return null;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        Block lit = state.getBlock() instanceof WallTorchBlock ? Blocks.WALL_TORCH : Blocks.TORCH;
        level.setBlock(pos, lit.withPropertiesOf(state), Block.UPDATE_ALL | Block.UPDATE_IMMEDIATE);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        level.playSound(player, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0f, level.getRandom().nextFloat() * 0.4f + 0.8f);
        if (player != null) stack.hurtAndBreak(1, player, context.getHand().asEquipmentSlot());
        return InteractionResult.SUCCESS;
    }

    /** As vanilla's, but earth becomes the mod's mud, and clay vanilla's. */
    private static @Nullable InteractionResult wet(UseOnContext context, ItemStack bottle, BlockState state) {
        Block wet = state.is(BlockTags.CONVERTIBLE_TO_MUD) ? CustomBlocks.BROWN_MUD : state.is(Blocks.CLAY) ? Blocks.MUD : null;
        if (wet == null || context.getClickedFace() == Direction.DOWN
                || !bottle.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) return null;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 1.0F, 1.0F);
        player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(bottle, player, new ItemStack(Items.GLASS_BOTTLE)));
        player.awardStat(Stats.ITEM_USED.get(bottle.getItem()));
        if (level instanceof ServerLevel server) {
            for (int i = 0; i < 5; i++) {
                server.sendParticles(ParticleTypes.SPLASH, pos.getX() + level.getRandom().nextDouble(), pos.getY() + 1, pos.getZ() + level.getRandom().nextDouble(), 1, 0.0, 0.0, 0.0, 1.0);
            }
        }
        level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent((Entity) null, GameEvent.FLUID_PLACE, pos);
        level.setBlockAndUpdate(pos, wet.defaultBlockState());
        return InteractionResult.SUCCESS;
    }
}
