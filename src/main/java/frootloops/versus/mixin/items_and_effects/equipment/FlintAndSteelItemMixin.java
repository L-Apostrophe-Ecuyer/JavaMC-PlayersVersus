package frootloops.versus.mixin.items_and_effects.equipment;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(FlintAndSteelItem.class)
public abstract class FlintAndSteelItemMixin extends Item {

    public FlintAndSteelItemMixin(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player user, LivingEntity entity, InteractionHand hand) {
        if(entity.isAlive()) {
            entity.igniteForSeconds(2);
            entity.setLastHurtByMob(user);
            if (user != null) stack.hurtAndBreak(1, user, hand.asEquipmentSlot());
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

}
