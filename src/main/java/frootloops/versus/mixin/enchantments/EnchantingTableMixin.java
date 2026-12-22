package frootloops.versus.mixin.enchantments;

import frootloops.versus.mod.enchantments.EnchantRegistryHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.IdMap;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantingTableMixin extends AbstractContainerMenu {

    protected EnchantingTableMixin(@Nullable MenuType<?> type, int syncId, RandomSource random, Container inventory, int[] enchantmentPower, ContainerLevelAccess context, DataSlot seed, int[] enchantmentId, int[] enchantmentLevel) {
        super(type, syncId);
        this.random = random;
        this.enchantSlots = inventory;
        this.costs = enchantmentPower;
        this.access = context;
        this.enchantmentSeed = seed;
        this.enchantClue = enchantmentId;
        this.levelClue = enchantmentLevel;
    }

    @Shadow private final RandomSource random;
    @Shadow private final Container enchantSlots;
    @Shadow public final int[] costs;
    @Shadow public final int[] enchantClue;
    @Shadow public final int[] levelClue;
    @Shadow private final ContainerLevelAccess access;
    @Shadow private final DataSlot enchantmentSeed;

    /**
     * What a slot offers: when its roll has no enchantment, the next two seeds' rolls; a book gets the most important
     * of what it rolls (which the clue shows), not one of them at random.
     */
    @Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
    private void playersVersus$enchantments(RegistryAccess registries, ItemStack stack, int slot, int cost, CallbackInfoReturnable<List<EnchantmentInstance>> info) {
        List<EnchantmentInstance> list = this.generateEnchantments(registries, stack, slot, cost);
        if (list.isEmpty()) list = this.generateEnchantments(registries, stack, slot + 1, cost);
        if (list.isEmpty()) list = this.generateEnchantments(registries, stack, slot + 2, cost);
        info.setReturnValue(list);
    }

    @Shadow
    protected abstract List<EnchantmentInstance> getEnchantmentList(RegistryAccess registries, ItemStack stack, int slot, int cost);

    @Inject(method = "slotsChanged", at = @At(value = "TAIL"))
    private void updateUnavailableEnchantments(Container inventory, CallbackInfo ci) {
        if(inventory != this.enchantSlots) return;
        this.access.execute((world, pos) -> {
            List<EnchantmentInstance> list;
            ItemStack itemStack = inventory.getItem(0);
            if(!itemStack.isEmpty() && itemStack.isEnchantable()) {
                IdMap<Holder<Enchantment>> indexedIterable = world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).asHolderIdMap();
                for (int slotID = 0; slotID < 3; ++slotID) {
                    list = this.getEnchantmentList(world.registryAccess(), itemStack, slotID, this.costs[slotID]);
                    if (this.costs[slotID] <= 0 || list.isEmpty()) {
                        this.costs[slotID] = 0;
                        this.levelClue[slotID] = -1;
                        this.enchantClue[slotID] = -1;
                    }
                    else {
                        EnchantmentInstance enchantmentLevelEntry = EnchantRegistryHelper.getMostImportantEnchant(list);
                        this.enchantClue[slotID] = indexedIterable.getId(enchantmentLevelEntry.enchantment());
                        this.levelClue[slotID] = enchantmentLevelEntry.level();
                    }
                }
            }
            this.broadcastChanges();
        });
    }

    private List<EnchantmentInstance> generateEnchantments(RegistryAccess registryManager, ItemStack stack, int seedOffset, int level) {
        this.random.setSeed((long)(this.enchantmentSeed.get() + seedOffset));
        Optional<HolderSet.Named<Enchantment>> optional = registryManager.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE);
        if (optional.isEmpty()) {
            return List.of();
        } else {
            List<EnchantmentInstance> list = EnchantmentHelper.selectEnchantment(this.random, stack, level, ((HolderSet.Named)optional.get()).stream());
            if (stack.is(Items.BOOK) && list.size() > 1) {
                return List.of(EnchantRegistryHelper.getMostImportantEnchant(list));
            }
            return list;
        }
    }
}
