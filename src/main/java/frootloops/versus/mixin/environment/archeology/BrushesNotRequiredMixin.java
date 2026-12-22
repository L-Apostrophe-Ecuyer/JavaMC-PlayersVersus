package frootloops.versus.mixin.environment.archeology;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Suspicious sand and gravel are brushed by hand, by mining them for a little. */
@Mixin(ServerPlayerGameMode.class)
public abstract class BrushesNotRequiredMixin {

    @Unique private static final int TICKS_TILL_BRUSHING = 6;

    @Shadow protected ServerLevel level;
    @Shadow @Final protected ServerPlayer player;
    @Shadow private BlockPos destroyPos;
    @Shadow private Direction destroyDirection;
    @Shadow private int destroyProgressStart;
    @Shadow private int gameTicks;

    @Inject(method = "tick", at = @At("HEAD"))
    private void playersVersus$brushByHand(CallbackInfo info) {
        int mining = this.gameTicks - this.destroyProgressStart;
        if (mining <= TICKS_TILL_BRUSHING || mining >= 36 || !this.player.isSwinging()) return;
        BlockState state = this.level.getBlockState(this.destroyPos);
        if (!(state.getBlock() instanceof BrushableBlock block)) return;
        BrushableBlockEntity brushed = this.level.getBlockEntity(this.destroyPos) instanceof BrushableBlockEntity there ? there : null;
        if (brushed == null) {
            brushed = (BrushableBlockEntity) block.newBlockEntity(this.destroyPos, state);
            brushed.setLootTable(BuiltInLootTables.DESERT_WELL_ARCHAEOLOGY, this.level.getSeed());
        }
        brushed.brush(this.level.getGameTime(), this.level, this.player, this.destroyDirection, this.player.getMainHandItem());
        brushed.checkReset(this.level);
    }
}
