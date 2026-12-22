package frootloops.versus.mixin.client.players.attacking;

import frootloops.versus.VersusMod;
import frootloops.versus.VersusSettings;
import frootloops.versus.mod.Combat;
import frootloops.versus.mod.environment.blocks.leaves.LeafLitter;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.util.thread.ReentrantBlockableEventLoop;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static frootloops.versus.VersusMod.DEBUG_MODE;
import static net.minecraft.world.phys.HitResult.Type.BLOCK;
import static net.minecraft.world.phys.HitResult.Type.ENTITY;

import com.mojang.blaze3d.platform.WindowEventHandler;

@Environment(EnvType.CLIENT)
@Mixin(value = Minecraft.class, priority = 100000)
public abstract class MinecraftClientMixin extends ReentrantBlockableEventLoop<Runnable> implements WindowEventHandler {
    @Shadow public LocalPlayer player;
    @Shadow private Options options;
    @Shadow public ClientLevel level;
    @Shadow protected int missTime;

    @Shadow @Nullable public HitResult hitResult;
    @Shadow @Nullable public MultiPlayerGameMode gameMode;

    @Shadow protected abstract boolean startAttack();

    private int ticksAttackKeyPressed = 0;
    private Entity prevTargettedEntity = null;
    /** Whether the last attack only broke ground cover that costs it nothing (leaf litter): the charge stays. */
    @Unique private boolean playersVersus$keptAttack = false;

    public MinecraftClientMixin(String string) { super(string, true); }

    @Inject(method = "continueAttack",at = @At("HEAD"), cancellable = true)
    private void holdToAttack(boolean bl, CallbackInfo ci) {
        if(VersusSettings.Combat.CAN_HOLD_TO_ATTACK == false) return;

        // Vanilla neither attacks nor mines while an item is in use (handleKeybinds drops the attack key's clicks and
        // continueAttack does nothing): an attack would cut the use short, a raised shield first (PlayerEntityMixin),
        // and the use key held would raise it again. The attack key held through a use counts from the use's end.
        if(player.isUsingItem()) {
            ticksAttackKeyPressed = 0;
            return;
        }

        boolean tryAttacking = false;
        float attackChargeProgress = player.getAttackStrengthScale(0.0f);
        if(attackChargeProgress > Combat.MIN_COOLDOWN_TO_SWING) {
            if (options.keyAttack.isDown()) {
                ticksAttackKeyPressed++;

                // If the cooldown is complete, swing:
                if (ticksAttackKeyPressed > 1 && ticksAttackKeyPressed >= Combat.getTicksPerAttackOf(player))
                    tryAttacking = true;

                // Otherwise, if at some point we can attack something, we do:
                else if (attackChargeProgress > 0.85d) {
                    double attackRange = Combat.getAttackRange(player, attackChargeProgress);
                    tryAttacking = (attackRange * attackRange) > player.distanceToSqr(hitResult.getLocation());
                }
            }
            else ticksAttackKeyPressed = 0;
        }

        if(tryAttacking) {
            // If the player is breaking a block, return;
            if (hitResult != null && hitResult.getType() == BLOCK) {
                BlockPos pos = ((BlockHitResult)hitResult).getBlockPos();
                if(isMineableBlock(pos, level.getBlockState(pos))) return;
            }
            ticksAttackKeyPressed = 0;
            this.startAttack();
            if (!this.playersVersus$keptAttack) this.player.resetAttackStrengthTicker();
            ci.cancel();
        }
    }

    private boolean isMineableBlock(BlockPos pos, BlockState block) {
        return !block.getCollisionShape(level, pos).isEmpty() || block.getDestroySpeed(level, pos) != 0.0F;
    }


    @Inject(method = "startAttack",at = @At("HEAD"), cancellable = true)
    private void doAttackOverhaul(CallbackInfoReturnable<Boolean> cir) {
        // Spears attack through 26.3's own piercing attack, which this overhaul of the melee attack doesn't know
        if (this.player.getMainHandItem().has(DataComponents.PIERCING_WEAPON)) return;

        long timeStart = DEBUG_MODE ? System.nanoTime() : 0L;
        if(DEBUG_MODE) {
            VersusMod.MOD_LOGGER.warn("");
            VersusMod.MOD_LOGGER.warn("PLAYERS - ATTACKING - MinecraftClientMixin - Started Clientside (doAttack)");
        }

        this.ticksAttackKeyPressed = 0;
        float attackProgress =  player.getAttackStrengthScale(0.0f);
        double attackRange = Combat.getAttackRange(player, attackProgress);
        boolean canAttackEntities = attackProgress > Combat.MIN_COOLDOWN_TO_SWING;
        boolean canSoonAttackEntities = !canAttackEntities && attackProgress > 0.2f;

        if(VersusSettings.Combat.CAN_AIM_ASSIST && (canAttackEntities || canSoonAttackEntities)) this.playersVersus$aimAssist(attackProgress, attackRange); // Enables some help & coyote time
        playersVersus$warnIfSlow(timeStart, 200000, "Aim assist was incredibly slow: ");

        boolean breakingBlock = false;
        boolean missedSwing = true;
        boolean brokeLitter = false;
        switch (this.hitResult.getType()) {
            case ENTITY: {
                missedSwing = !this.playersVersus$attackEntity(canAttackEntities, attackRange);
                playersVersus$warnIfSlow(timeStart, 200000, "Attacking an entity took: ");
                break;
            }
            case BLOCK: {
                BlockHitResult blockHitResult = (BlockHitResult)this.hitResult;
                BlockPos pos = blockHitResult.getBlockPos();
                // Leaf litter breaks at a touch and costs nothing: no miss, no recharge, the next pile at once
                boolean litter = this.level.getBlockState(pos).is(LeafLitter.BREAKS_WITHOUT_COOLDOWN);
                gameMode.startDestroyBlock(pos, blockHitResult.getDirection());
                if(isMineableBlock(pos, this.level.getBlockState(pos))) {
                    missedSwing = false;
                    breakingBlock = true;
                    break;
                }
                else if (litter) {
                    missedSwing = false;
                    brokeLitter = true;
                }
                else ticksAttackKeyPressed++;
                playersVersus$warnIfSlow(timeStart, 200000, "Attacking a block took: ");
                break;
            }
        }
        if(missedSwing && canAttackEntities) {
            if (!gameMode.hasMissTime()) this.missTime = 1;
            else this.missTime = 5;
            this.player.resetAttackStrengthTicker();
        }

        if(DEBUG_MODE) {
            VersusMod.MOD_LOGGER.warn("PLAYERS - ATTACKING - MinecraftClientMixin - Ended, lasted " + ((double)(System.nanoTime() - timeStart)/1000000.0) + " ms");
            if(System.nanoTime() - timeStart > 1000000) VersusMod.MOD_LOGGER.warn("  *************** WARNING: EXCESSIVELY SLOW FUNCTION  *************** \n");
        }

        this.playersVersus$keptAttack = brokeLitter;
        if(canAttackEntities || breakingBlock || brokeLitter) {
            this.player.swing(InteractionHand.MAIN_HAND, this.player.getMainHandItem().getAttackAnimation(), false);
            // 26.3's swing no longer tells the server by itself: the punch packet does (1.21.10's swing packet)
            this.player.connection.send(ServerboundPunchPacket.INSTANCE);
        }
        cir.setReturnValue(breakingBlock);
        cir.cancel();
    }

    /** Some help aiming, and coyote time: the entity last targeted, if the crosshair just slipped off it. */
    @Unique
    private void playersVersus$aimAssist(float attackProgress, double attackRange) {
        if(attackProgress == 1.0f) prevTargettedEntity = null;
        else if(this.hitResult.getType() != ENTITY) attemptToAimAssistTarget(prevTargettedEntity, attackRange);
        else if(this.hitResult.getType() != ENTITY) attemptToAimAssistTarget(player.getLastHurtByMob(), attackRange);
    }

    /** Attacks the entity under the crosshair if charged and in range, else counts the press; whether it attacked. */
    @Unique
    private boolean playersVersus$attackEntity(boolean canAttackEntities, double attackRange) {
        if(canAttackEntities && (attackRange * attackRange) > player.distanceToSqr(hitResult.getLocation())) {
            prevTargettedEntity = ((EntityHitResult) this.hitResult).getEntity();
            gameMode.attack(this.player, prevTargettedEntity);
            return true;
        }
        ticksAttackKeyPressed++;
        return false;
    }

    /** In debug mode, warns when a step since timeStart took longer than so many nanoseconds. */
    @Unique
    private static void playersVersus$warnIfSlow(long timeStart, long nanos, String step) {
        if(DEBUG_MODE && System.nanoTime() - timeStart > nanos) VersusMod.MOD_LOGGER.warn("PLAYERS - ATTACKING - " + step + ((double)(System.nanoTime() - timeStart)/1000000.0) + " ms");
    }

    private void attemptToAimAssistTarget(Entity entity, double range) {
        if(entity == null || !(entity instanceof Monster)) return;
        if(entity.distanceToSqr(player) > range * range) return;
        if(!Combat.isLookingTowards(player, entity.getEyePosition(),-0.9)) return;
        if(!player.hasLineOfSight(entity)) return;
        this.hitResult = new EntityHitResult(entity);
    }
}
