package frootloops.versus.mixin.enchantments;

import frootloops.versus.mod.enchantments.AnvilSmithing;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(value = AnvilMenu.class, priority = 999)
public abstract class AnvilCostMixin extends ItemCombinerMenu {

    @Shadow
    private String itemName;

    @Shadow
    private int repairItemCountCost;

    @Shadow
    private final DataSlot cost = DataSlot.standalone();

    ItemStack toolStack;
    ItemStack repairStack;

    public AnvilCostMixin(@Nullable MenuType<?> type, int syncId, Inventory playerInventory, ContainerLevelAccess context, ItemCombinerMenuSlotDefinition forgingSlotsManager) {
        super(type, syncId, playerInventory, context, forgingSlotsManager);
    }

    // Overwrite, not an injection: the rule itself changes (a free result may be taken; vanilla demands a cost above 0), and it is one line either way.
    @Overwrite
    @Override
    public boolean mayPickup(Player player, boolean present) {
        return (player.getAbilities().instabuild || player.experienceLevel >= this.cost.get()) && !resultSlots.getItem(0).isEmpty();
    }

    @Redirect(method = "onTake", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;giveExperienceLevels(I)V"))
    public void levelsOnlyUsedWhenUsingBooks(Player player, int lvlCost) {
        if(repairStack.is(Items.ENCHANTED_BOOK)) {
            player.giveExperienceLevels(lvlCost);
            player.level().playSound(player, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.5f, 1f);
        }
    }


    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void createResult(CallbackInfo ci) {
        boolean isUpdatingName = isRenaming();
        boolean isUpdatingItems = (toolStack != inputSlots.getItem(0) || repairStack != inputSlots.getItem(1));
        if(!isUpdatingItems && !isUpdatingName) {
            ci.cancel();
            return;
        }

        repairItemCountCost = 1;
        toolStack = inputSlots.getItem(0);
        repairStack = inputSlots.getItem(1);

        ItemStack resultStack;
        if(isUpdatingItems || (isUpdatingName && !resultSlots.getItem(0).is(toolStack.getItem()))) resultStack = toolStack.copy();
        else resultStack = resultSlots.getItem(0);

        AnvilSmithing smithing = new AnvilSmithing(toolStack, repairStack, resultStack);
        boolean isRepairing = smithing.repair(isUpdatingItems);
        boolean isEnchanting = smithing.enchant(isUpdatingItems);
        repairItemCountCost = smithing.repairItemCountCost;
        if(smithing.newRepairCost > 0) resultStack.set(DataComponents.REPAIR_COST, smithing.newRepairCost);
        if(isUpdatingName) smithing.rename(itemName, isRepairing, isEnchanting);

        // UPDATE RESULT:
        if(smithing.canSmithResult) {
            resultSlots.setItem(0, resultStack);
            cost.set(Math.max(0, smithing.levelRequiredToSmith));
        }
        else {
            resultSlots.setItem(0, ItemStack.EMPTY);
            cost.set(0);
        }
        broadcastChanges();
        ci.cancel();
    }

    private boolean isRenaming() {
        if(inputSlots.getItem(0).isEmpty()) return false;
        if(StringUtil.isBlank(itemName)) return inputSlots.getItem(0).has(DataComponents.CUSTOM_NAME);
        return !itemName.equals(inputSlots.getItem(0).getHoverName().getString());
    }
}
