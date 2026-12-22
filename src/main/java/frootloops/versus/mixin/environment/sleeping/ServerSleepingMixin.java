package frootloops.versus.mixin.environment.sleeping;

import frootloops.versus.VersusSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

import static frootloops.versus.VersusSettings.Gameplay.isFastForwardingTime;

/** With everyone asleep, time goes by quickly instead of skipping to the morning (VersusSettings.Gameplay.DO_SLEEP_OVERHAUL). */
@Mixin(ServerLevel.class)
public abstract class ServerSleepingMixin {
    @Shadow @Final private MinecraftServer server;
    @Shadow @Final private SleepStatus sleepStatus;

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"))
    private boolean playersVersus$fastForward(SleepStatus sleepStatus, int percentage) {
        if (!VersusSettings.Gameplay.DO_SLEEP_OVERHAUL) return sleepStatus.areEnoughSleeping(percentage);
        List<ServerPlayer> players = ((ServerLevel) (Object) this).players();
        if (!players.isEmpty()) {
            boolean asleep = sleepStatus.areEnoughSleeping(100) && sleepStatus.areEnoughDeepSleeping(100, players);
            if (asleep && !isFastForwardingTime) playersVersus$start(players);
            else if (!asleep && isFastForwardingTime) playersVersus$stop(players);
        }
        // Never vanilla's skip
        return false;
    }

    @Unique
    private void playersVersus$stop(List<ServerPlayer> players) {
        isFastForwardingTime = false;
        ((ServerLevel) (Object) this).resetWeatherCycle();
        players.stream().filter(LivingEntity::isSleeping).toList().forEach(player -> player.stopSleepInBed(false, false));
        this.sleepStatus.removeAllSleepers();

        TickRateManager ticks = this.server.tickRateManager();
        if (ticks.tickrate() == VersusSettings.Gameplay.SLEEP_TICK_SPEED) ticks.setTickRate(20.0f);
    }

    /** Hostiles nearby come for the sleepers, to test their shelters. */
    @Unique
    private void playersVersus$start(List<ServerPlayer> players) {
        isFastForwardingTime = true;
        TickRateManager ticks = this.server.tickRateManager();
        if (ticks.tickrate() != 20.0f) return;
        ticks.setTickRate(VersusSettings.Gameplay.SLEEP_TICK_SPEED);

        ServerLevel level = (ServerLevel) (Object) this;
        for (ServerPlayer player : players) {
            Vec3 pos = player.position();
            AABB nearby = new AABB(pos, pos).inflate(24.0, 12.0, 24.0);
            for (Monster hostile : level.getEntitiesOfClass(Monster.class, nearby, EntitySelector.LIVING_ENTITY_STILL_ALIVE)) {
                if (!level.getRandom().nextBoolean() || !hostile.getNavigation().isDone()) continue;
                if (hostile.getTarget() == null && hostile.hasLineOfSight(player)) hostile.setTarget(player);
                else hostile.getNavigation().moveTo(pos.x, pos.y, pos.z, 1.5);
            }
        }
    }
}
