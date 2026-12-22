package frootloops.versus.mod.enchantments;

import net.fabricmc.fabric.api.item.v1.EnchantingContext;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/**
 * The mod's anvil: what a tool and a second item (a material, the same tool or a book) make, renamed or not, and what
 * it costs in levels. Each step changes the result and adds to its cost.
 */
public final class AnvilSmithing {

    private final ItemStack toolStack, repairStack;
    /** The stack the anvil gives. */
    public final ItemStack result;
    /** Whether the anvil gives anything. */
    public boolean canSmithResult = false;
    /** The result's repair cost, which the next use of the anvil starts from. */
    public int newRepairCost;
    /** The levels it takes. */
    public int levelRequiredToSmith;
    /** How many of the material a repair uses. */
    public int repairItemCountCost = 1;

    public AnvilSmithing(ItemStack toolStack, ItemStack repairStack, ItemStack result) {
        this.toolStack = toolStack;
        this.repairStack = repairStack;
        this.result = result;
        this.newRepairCost = Math.max(toolStack.getOrDefault(DataComponents.REPAIR_COST, 0), repairStack.getOrDefault(DataComponents.REPAIR_COST, 0));
        this.levelRequiredToSmith = newRepairCost;
    }

    /** Durability, from a material or a second tool. Returns whether the tool is repaired with its material or its like. */
    public boolean repair(boolean isUpdatingItems) {
        boolean isRepairing = isUpdatingItems && (toolStack.isDamageableItem() && toolStack.getDamageValue() > 0) && (toolStack.is(repairStack.getItem()) || toolStack.isValidRepairItem(repairStack));
        if(isRepairing) this.repairWithMaterial();
        else if (repairStack.is(toolStack.getItem()) && toolStack.getDamageValue() > 0) {
            int durabilityOnRepairStack = Math.min(repairStack.getMaxDamage() - repairStack.getDamageValue(), repairStack.getMaxDamage() / 4);
            int resultDamage = Math.max(toolStack.getDamageValue(), toolStack.getDamageValue() - durabilityOnRepairStack);
            if(durabilityOnRepairStack > 0) this.setRepaired(resultDamage);
        }
        return isRepairing;
    }

    /** Each material, or the second tool's durability, restores a chunk of the tool's, the smaller the more it was worked. */
    private void repairWithMaterial() {
        int toolUsesLeft = toolStack.getMaxDamage() - toolStack.getDamageValue();
        int repairUsesLeft = repairStack.isDamageableItem()? repairStack.getMaxDamage() - repairStack.getDamageValue(): 0;

        int durabilityRecoveryChunk = toolStack.getMaxDamage() * 3 / (10 + levelRequiredToSmith/2);
        int durabilityRecovered = repairUsesLeft + durabilityRecoveryChunk;
        int resultDamage = result.getMaxDamage() - (toolUsesLeft + durabilityRecovered);

        if(resultDamage > 0 && repairStack.getCount() > 1) {
            for (int i = 2; i <= repairStack.getCount(); i++) {
                resultDamage = resultDamage - durabilityRecoveryChunk;
                repairItemCountCost++;
                if(resultDamage <= 0) break;
            }
        }

        if (resultDamage < 0) resultDamage = 0;
        if (resultDamage < result.getDamageValue() && !result.isEmpty()) this.setRepaired(resultDamage);
    }

    private void setRepaired(int resultDamage) {
        newRepairCost = levelRequiredToSmith + repairItemCountCost;
        result.setDamageValue(resultDamage);
        levelRequiredToSmith += 1 + newRepairCost;
        canSmithResult = true;
    }

    /**
     * Enchantments, from a book or the same tool: higher levels replace lower ones, a book raises a level it matches,
     * and new enchantments are added where compatible. Returns whether the second item could enchant the tool.
     */
    public boolean enchant(boolean isUpdatingItems) {
        boolean isUsingBook = repairStack.is(Items.ENCHANTED_BOOK);
        boolean isEnchanting = isUpdatingItems && (isUsingBook || (toolStack.is(repairStack.getItem()) && repairStack.isEnchanted()));
        if(!isEnchanting) return false;
        ItemEnchantments.Mutable toolEnchantBuilder = new ItemEnchantments.Mutable(EnchantmentHelper.getEnchantmentsForCrafting(toolStack));
        ItemEnchantments repairEnchantmentComponent = EnchantmentHelper.getEnchantmentsForCrafting(repairStack);

        // For the end result:
        int numNewEnchantments = 0;
        int levelForEnchants = 1;

        // Check if we're merging with a higher level enchant:
        for (Holder<Enchantment> toolEnchant : toolEnchantBuilder.keySet()) {
            int levelTool = toolEnchantBuilder.getLevel(toolEnchant);
            int levelRepair = repairEnchantmentComponent.getLevel(toolEnchant);
            if(isUsingBook && levelRepair == levelTool) levelRepair = Math.min(toolEnchant.value().getMaxLevel(), levelRepair + 1); // Improve enchantments by combining them
            if(levelRepair > levelTool) {
                toolEnchantBuilder.set(toolEnchant, levelRepair);
                numNewEnchantments++;
            }
            if(isUsingBook) levelForEnchants += getLevelForApplying(toolEnchant, Math.clamp(1 + levelRepair - levelTool, 0, levelRepair));
            else levelForEnchants += getLevelForApplying(toolEnchant, Math.max(levelRepair, levelTool));
        }

        // Check if we're adding a new enchantment:
        boolean isEnchantingBook = toolStack.is(Items.ENCHANTED_BOOK);
        for (Holder<Enchantment> enchantmentHolder : repairEnchantmentComponent.keySet()) {
            int levelRepair = repairEnchantmentComponent.getLevel(enchantmentHolder);
            if(this.canAdd(toolEnchantBuilder, enchantmentHolder, isEnchantingBook)) {
                toolEnchantBuilder.upgrade(enchantmentHolder, levelRepair);
                levelForEnchants += getLevelForApplying(enchantmentHolder, levelRepair);
                numNewEnchantments++;
            }
        }

        // Set the enchantments for the result:
        if(numNewEnchantments > 0) {

            // High enchantability -> lower cost
            levelForEnchants -= getEnchantabilityRebate(toolStack, levelForEnchants);

            EnchantmentHelper.setEnchantments(result, toolEnchantBuilder.toImmutable());
            levelRequiredToSmith += Math.max(1, levelForEnchants);
            newRepairCost += numNewEnchantments;
            canSmithResult = true;
        }
        return true;
    }

    /** A new enchantment the tool can take, compatible with all it has (a book takes any). */
    private boolean canAdd(ItemEnchantments.Mutable toolEnchantBuilder, Holder<Enchantment> enchantmentHolder, boolean isEnchantingBook) {
        if(toolEnchantBuilder.getLevel(enchantmentHolder) != 0 || !(toolStack.canBeEnchantedWith(enchantmentHolder, EnchantingContext.ACCEPTABLE) || isEnchantingBook)) return false;
        for (Holder<Enchantment> toolEnchant : toolEnchantBuilder.keySet()) {
            if (toolEnchant.equals(enchantmentHolder) || (!Enchantment.areCompatible(enchantmentHolder, toolEnchant) && !isEnchantingBook)) return false;
        }
        return true;
    }

    /** A new name, or a name removed. Renaming alone is free with an empty second slot, and impossible with anything else in it. */
    public void rename(String itemName, boolean isRepairing, boolean isEnchanting) {
        if(!isRepairing && !isEnchanting && !repairStack.isEmpty()) {
            canSmithResult = false;
        }
        else if (itemName == null || StringUtil.isBlank(itemName)) {
            if (toolStack.has(DataComponents.CUSTOM_NAME)) {
                result.remove(DataComponents.CUSTOM_NAME);
                canSmithResult = true;
            }
        } else if (!itemName.equals(toolStack.getHoverName().getString())) {
            result.set(DataComponents.CUSTOM_NAME, Component.literal(itemName));
            canSmithResult = true;
        }
    }

    private static int getEnchantabilityRebate(ItemStack toolStack, int currentLevelRequired) {
        Enchantable ench = toolStack.getOrDefault(DataComponents.ENCHANTABLE, null);
        return (ench == null)? 0 : Math.min(currentLevelRequired - 1, ench.value()/2);
    }

    private static int getLevelForApplying(Holder<Enchantment> enchantment, int level) {
        if(enchantment == null || level == 0) return 0;
        int levelRequired = 0;
        // Compared by key: a Holder never equalled a ResourceKey, so these two costs never applied before 26.3.
        if(enchantment.is(Enchantments.MENDING)) levelRequired = 12;
        else if(enchantment.is(Enchantments.PROTECTION)) levelRequired = 6;
        else if(enchantment.is(EnchantmentTags.CURSE)) levelRequired = -12;
        levelRequired += Math.max(levelRequired + enchantment.value().getMinCost(level), enchantment.value().getAnvilCost());
        return Math.clamp(levelRequired, 3, 30);
    }
}
