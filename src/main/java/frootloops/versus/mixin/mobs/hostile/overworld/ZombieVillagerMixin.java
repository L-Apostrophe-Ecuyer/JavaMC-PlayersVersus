package frootloops.versus.mixin.mobs.hostile.overworld;

import net.minecraft.core.BlockPos;
import frootloops.versus.mod.mobs.hostile.overworld.PaleWanderingTraderEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.UUID;

@Mixin(ZombieVillager.class)
public abstract class ZombieVillagerMixin extends Zombie {

    public ZombieVillagerMixin(EntityType<? extends Zombie> entityType, Level world) {
        super(entityType, world);
    }

    @Shadow private int villagerConversionTime;
    @Shadow private MerchantOffers tradeOffers;

    @Shadow
    private void startConverting(@Nullable UUID uuid, int delay) {}

    @Override
    public boolean checkSpawnRules(LevelAccessor world, EntitySpawnReason spawnReason) {
        if(spawnReason != EntitySpawnReason.NATURAL) return super.checkSpawnRules(world, spawnReason);
        BlockPos pos = this.blockPosition();
        if(pos.getY() < 56) return false;
        if(this.getWalkTargetValue(pos, world) >= 0.0F) {
            BlockState downState = world.getBlockState(pos.below());
            return downState.is(BlockTags.WOLVES_SPAWNABLE_ON) || downState.is(BlockTags.SAND);
        }
        return false;
    }

    // Overwrite, not an injection: the cure is a golden apple alone, and more apples hasten it; vanilla's needs weakness and starts once.
    @Overwrite
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (itemStack.is(Items.GOLDEN_APPLE)) {
            // A first apple starts the cure (1 to 3 minutes); more hasten it, down to a minute left
            if(villagerConversionTime < 1200 && ((ZombieVillager)((Object)this)).isConverting()) return InteractionResult.FAIL;

            itemStack.consume(1, player);
            if (!this.level().isClientSide()) {
                int conversionTime = (villagerConversionTime > 0) ? (villagerConversionTime - 600 - this.random.nextInt(200)) : this.random.nextInt(2400) + 1200;
                this.startConverting(player.getUUID(), conversionTime);
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    /**
     * A pale wandering trader cured turns back into a wandering trader (not a villager), with the trades it carried and a
     * fresh while to wander before it leaves.
     */
    @Inject(method = "finishConversion", at = @At("HEAD"), cancellable = true)
    private void playersVersus$traderCured(ServerLevel level, CallbackInfo info) {
        if (!((Object) this instanceof PaleWanderingTraderEntity)) return;
        info.cancel();
        MerchantOffers offers = this.tradeOffers;
        this.convertTo(EntityTypes.WANDERING_TRADER, ConversionParams.single(this, false, false), trader -> {
            if (offers != null) trader.offers = offers.copy();
            trader.setDespawnDelay(48000);
            trader.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            if (!this.isSilent()) level.playSound(null, this.getX(), this.getEyeY(), this.getZ(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, this.getSoundSource(), 1.0F, 1.0F);
        });
    }

    @Override
    public void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance localDifficulty) {
        return;
    }
}