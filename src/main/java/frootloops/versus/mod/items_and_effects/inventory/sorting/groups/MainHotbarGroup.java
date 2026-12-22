package frootloops.versus.mod.items_and_effects.inventory.sorting.groups;

import frootloops.versus.mod.items_and_effects.brewing.CustomPotions;
import frootloops.versus.mod.items_and_effects.inventory.sorting.ItemOrdering;
import frootloops.versus.mod.items_and_effects.inventory.sorting.ItemSlot;
import frootloops.versus.mod.items_and_effects.inventory.sorting.ItemType;
import frootloops.versus.mod.items_and_effects.inventory.sorting.SortingDebug;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * The player's hotbar: one slot per role (main weapon, pickaxe, axe, extra weapon, food, potion, clutch item, light
 * and building block), plus the misc items that come with them.
 */
public class MainHotbarGroup extends SortingGroup {

    private static final float MAX_BLOCK_HARDNESS = 6.0F;
    ItemSlot mainWeaponSlot = null, pickaxeSlot = null, axeSlot = null, extraWeaponSlot = null, foodSlot = null, potionSlot = null, clutchItem = null, lightSlot = null, blockSlot = null;
    private boolean hasGoodPotion = false;
    private boolean hasExcellentPotion = false;
    private boolean isBlockSlotLocked = false;

    public MainHotbarGroup() {super("GROUP: MAIN_HOTBAR");}

    public boolean hasAtLeastOneConsumable(){
        return (this.foodSlot != null || this.potionSlot != null || (this.clutchItem != null && (this.clutchItem.itemType() == ItemType.TOTEMS || this.clutchItem.itemType() == ItemType.GAPPLES)));
    }

    public boolean hasCombatItems(){
        boolean hasAtLeastOneWeapon = (this.mainWeaponSlot != null || this.extraWeaponSlot != null || this.axeSlot != null);
        if(!hasAtLeastOneWeapon) return false;
        boolean hasAtLeastTwoWeapons = (this.mainWeaponSlot != null && this.extraWeaponSlot != null) || (this.axeSlot != null && this.extraWeaponSlot != null) || (this.mainWeaponSlot != null && this.axeSlot != null) || (this.pickaxeSlot != null && this.axeSlot != null);
        return this.hasAtLeastOneConsumable() || hasAtLeastTwoWeapons;
    }

    public boolean hasBuildingItems(){
        if(isBlockSlotLocked) return true;
        if(this.blockSlot == null) return false;

        BlockState blockState = ((BlockItem)blockSlot.stack().getItem()).getBlock().defaultBlockState();
        if(blockState.getBlock().defaultDestroyTime() > MAX_BLOCK_HARDNESS && !(blockState.getBlock().getExplosionResistance() == Blocks.OBSIDIAN.getExplosionResistance() && this.canHaveObsidianAsBlock())) {
            return false;
        }
        if(this.pickaxeSlot != null) {
            Tool pickaxeComponent = pickaxeSlot.stack().get(DataComponents.TOOL);
            if(pickaxeComponent.isCorrectForDrops(blockState)) return true;
        }
        if(this.axeSlot != null) {
            Tool axeComponent = axeSlot.stack().get(DataComponents.TOOL);
            if(axeComponent.isCorrectForDrops(blockState)) return true;
        }
        return false;
    }

    private boolean canHaveObsidianAsBlock() {
        if(this.pickaxeSlot == null || pickaxeSlot.stack().getMaxDamage() < 256) return false;
        return miscItems.size() > 0 && miscItems.containsItem(Items.END_CRYSTAL);
    }

    /**
     * Whether the hotbar holds a weapon or a tool to work with.
     */
    public boolean hasWeaponOrTool() {
        if(this.mainWeaponSlot != null || this.extraWeaponSlot != null || this.pickaxeSlot != null || this.axeSlot != null) return true;
        for(int i = 0; i < miscItems.size(); i++) if(miscItems.getSlot(i).isToolOrWeapon()) return true;
        return false;
    }

    public boolean hasPickaxe(){
        return (this.pickaxeSlot != null);
    }

    public boolean hasAxe(){
        return (this.axeSlot != null && axeSlot.itemType() == ItemType.AXE);
    }

    @Override
    public void addSlot(ItemSlot slot) {
        slot = tryAddingSlot(slot);
        if(slot != null) this.miscItems.add(slot);
    }

    @Override
    public boolean addSlots(List<ItemSlot> newSlots) {
        if(newSlots == null || newSlots.isEmpty()) return false;
        for (ItemSlot slot : newSlots) this.addSlot(slot);
        return true;
    }

    @Override
    public ItemType getItemType() {
        return ItemType.SWORD;
    }

    @Override
    public int getMaxNumRows() {
        int size = this.size();
        return size > 0 ? 1 + size/9 : 0;
    }

    @Override
    public ItemSlot tryInsertingSlot(ItemSlot slot) {
        return this.tryInsertingSlot(slot, false, false, false);
    }

    public ItemSlot tryInsertingSlot(ItemSlot slot, boolean isInDeepDark, boolean isInNether, boolean isInWater) {
        ItemStack stack = slot.stack();
        if(isMainWeapon(stack, isInDeepDark)) {
            if(this.isBetterMainWeapon(slot, isInDeepDark)) {
                ItemSlot replaced = this.mainWeaponSlot;
                this.mainWeaponSlot = slot;
                return this.logInsert(slot, replaced, "main weapon");
            }
        }
        else if(slot.isWeaponOrShield()) {
            if(this.extraWeaponSlot == null || ItemOrdering.shouldGoBefore(slot, extraWeaponSlot, true)) {
                ItemSlot replaced = this.extraWeaponSlot;
                this.extraWeaponSlot = slot;
                return this.logInsert(slot, replaced, "weapon");
            }
        }
        else if(slot.isFood()) {
            if(this.foodSlot == null || ItemOrdering.shouldGoBefore(slot, foodSlot)) {
                ItemSlot replaced = this.foodSlot;
                this.foodSlot = slot;
                return this.logInsert(slot, replaced, "food");
            }
        }
        else if(!this.hasExcellentPotion && stack.has(DataComponents.POTION_CONTENTS)) return this.tryInsertingPotion(slot, isInNether, isInWater);
        else if(isLightSource(stack)) {
            if(this.lightSlot == null || this.lightSlot.stack().getCount() < stack.getCount()) {
                ItemSlot replaced = this.lightSlot;
                this.lightSlot = slot;
                return this.logInsert(slot, replaced, "light source");
            }
        }
        else if(slot.itemType() == ItemType.TOTEMS && (this.clutchItem == null || this.clutchItem.itemType() != ItemType.TOTEMS)) return this.takeClutchItem(slot, "totem, for clutch item");
        else if(slot.itemType() == ItemType.GAPPLES && (this.clutchItem == null || ItemOrdering.shouldGoBefore(slot, clutchItem))) return this.takeClutchItem(slot, "gapple, for clutch item");
        else if(isInDeepDark && occludesVibrations(stack)) {
            if(blockSlot == null || blockSlot.stack().getCount() <= stack.getCount()) {
                ItemSlot replaced = this.blockSlot;
                this.blockSlot = slot;
                this.isBlockSlotLocked = true;
                return this.logInsert(slot, replaced, "deep dark block");
            }
        }
        else return this.tryInsertingClutchItem(slot, isInDeepDark, isInNether, isInWater);
        return slot;
    }

    /** Swords, and hoes in the deep dark, where they break sculk fast. */
    private static boolean isMainWeapon(ItemStack stack, boolean isInDeepDark) {
        return stack.is(ItemTags.SWORDS) || (isInDeepDark && stack.is(ItemTags.HOES));
    }

    private static boolean isLightSource(ItemStack stack) {
        return stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN);
    }

    private static boolean occludesVibrations(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock().defaultBlockState().is(BlockTags.OCCLUDES_VIBRATION_SIGNALS);
    }

    /** A sword beats the main weapon if it ranks before it; in the deep dark, a hoe beats any sword, and a sword no hoe. */
    private boolean isBetterMainWeapon(ItemSlot slot, boolean isInDeepDark) {
        if(this.mainWeaponSlot == null) return true;
        if(isInDeepDark) {
            boolean isInsertingHoe = slot.stack().is(ItemTags.HOES), holdsHoe = mainWeaponSlot.stack().is(ItemTags.HOES);
            if(isInsertingHoe && !holdsHoe) return true;
            if(!isInsertingHoe && holdsHoe) return false;
        }
        return ItemOrdering.shouldGoBefore(slot, mainWeaponSlot, true);
    }

    /**
     * The potion slot holds the best potion: an excellent one (long fire resistance, strong strength or swiftness; fire
     * resistance in the Nether, water breathing in water) over a good one, a good one over any other.
     */
    private ItemSlot tryInsertingPotion(ItemSlot slot, boolean isInNether, boolean isInWater) {
        Optional<Holder<Potion>> potionID = slot.stack().getComponents().get(DataComponents.POTION_CONTENTS).potion();
        if(potionID.isEmpty()) return slot;
        Holder<Potion> potion = potionID.get();
        boolean isExcellentPotion = isAny(potion, Potions.LONG_FIRE_RESISTANCE, Potions.STRONG_STRENGTH, Potions.STRONG_SWIFTNESS);
        boolean isGoodPotion = isExcellentPotion || isAny(potion, Potions.FIRE_RESISTANCE, Potions.STRENGTH, Potions.LONG_STRENGTH, Potions.SWIFTNESS, Potions.LONG_SWIFTNESS,
                Potions.HEALING, Potions.STRONG_HEALING, Potions.REGENERATION, Potions.STRONG_REGENERATION, Potions.LONG_REGENERATION, Potions.STRONG_TURTLE_MASTER,
                Potions.LONG_TURTLE_MASTER, CustomPotions.HASTE_STRONG);
        // Situational potions:
        if(isInNether) isExcellentPotion = isAny(potion, Potions.FIRE_RESISTANCE, CustomPotions.FIRE_RESISTANCE_STRONG);
        if(isInWater) isExcellentPotion = isAny(potion, Potions.WATER_BREATHING, Potions.LONG_WATER_BREATHING);
        if(this.potionSlot == null || (isExcellentPotion && !this.hasExcellentPotion) || (isGoodPotion && !this.hasGoodPotion)) {
            ItemSlot replaced = this.potionSlot;
            this.potionSlot = slot;
            this.hasGoodPotion = isGoodPotion || isExcellentPotion;
            this.hasExcellentPotion = isExcellentPotion;
            return this.logInsert(slot, replaced, "potion");
        }
        return slot;
    }

    @SafeVarargs
    private static boolean isAny(Holder<Potion> potion, Holder<Potion>... potions) {
        for(Holder<Potion> candidate : potions) if(potion == candidate) return true;
        return false;
    }

    /**
     * The clutch item: what saves a fall, or, where the place calls for it, what saves the player there (shears in the
     * deep dark, powder snow or a warped fungus on a stick in the Nether, a map or magma in water), which nothing else
     * replaces.
     */
    private ItemSlot tryInsertingClutchItem(ItemSlot slot, boolean isInDeepDark, boolean isInNether, boolean isInWater) {
        Predicate<ItemSlot> favoured;
        String role;
        if(isInDeepDark) { favoured = s -> s.itemType() == ItemType.SHEARS; role = "deep dark clutch item"; }
        else if(isInNether) { favoured = s -> s.stack().is(Items.POWDER_SNOW_BUCKET) || s.stack().is(Items.WARPED_FUNGUS_ON_A_STICK); role = "nether clutch item"; }
        else if(isInWater) { favoured = s -> s.stack().is(Items.FILLED_MAP) || s.stack().is(Items.MAGMA_BLOCK); role = "ocean clutch item"; }
        else { favoured = s -> false; role = "clutch item"; }
        if(favoured.test(slot)) return this.takeClutchItem(slot, role);
        if(slot.isUsedToClutch() && (clutchItem == null || (!favoured.test(clutchItem) && ItemOrdering.shouldGoBefore(slot, clutchItem)))) return this.takeClutchItem(slot, role);
        return slot;
    }

    private ItemSlot takeClutchItem(ItemSlot slot, String role) {
        ItemSlot replaced = this.clutchItem;
        this.clutchItem = slot;
        return this.logInsert(slot, replaced, role);
    }

    /** Logs a slot taking a role in the hotbar, and returns the slot it replaced. */
    private ItemSlot logInsert(ItemSlot slot, ItemSlot replaced, String role) {
        SortingDebug.log(() -> "              -> Inserting " + slot + " into " + this.GROUP_NAME + (replaced == null ? " as " + role : ", replacing " + replaced));
        return replaced;
    }

    private ItemSlot tryAddingSlot(ItemSlot slot) {
        slot = this.tryInsertingSlot(slot);
        if(slot != null) {
            if(slot.itemType() == ItemType.PICKAXE) {
                if(this.pickaxeSlot == null || ItemOrdering.shouldGoBefore(slot, pickaxeSlot)) {
                    ItemSlot slotToReplace = this.pickaxeSlot;
                    this.pickaxeSlot = slot;
                    return this.logInsert(slot, slotToReplace, "pickaxe");
                }
            }
            else if(slot.itemType() == ItemType.AXE) {
                if(this.axeSlot == null || ItemOrdering.shouldGoBefore(slot, axeSlot)) {
                    ItemSlot slotToReplace = this.axeSlot;
                    this.axeSlot = slot;
                    return this.logInsert(slot, slotToReplace, "axe");
                }
                else if(this.extraWeaponSlot == null || (extraWeaponSlot.itemType() == ItemType.AXE && ItemOrdering.shouldGoBefore(slot, extraWeaponSlot))) {
                    ItemSlot slotToReplace = this.extraWeaponSlot;
                    this.extraWeaponSlot = slot;
                    return this.logInsert(slot, slotToReplace, "special weapon");
                }
            }
            else if(slot.isToolOrWeapon()) {
                boolean mustBeWeapon = this.extraWeaponSlot == null || (slot.isWeapon() && !extraWeaponSlot.isWeapon());
                boolean cannotBeWeapon = !mustBeWeapon && extraWeaponSlot != null && extraWeaponSlot.isWeapon() && !slot.isWeapon();
                if(!cannotBeWeapon && (mustBeWeapon || ItemOrdering.shouldGoBefore(slot, extraWeaponSlot))) {
                    ItemSlot slotToReplace = this.extraWeaponSlot;
                    this.extraWeaponSlot = slot;
                    return this.logInsert(slot, slotToReplace, "extra weapon");
                }
            }
            else if(slot.itemType() == ItemType.BLOCK_FULL || slot.itemType() == ItemType.BLOCK_WORKSTATION) return this.tryTakingBlock(slot);
        }
        return slot;
    }

    /** The building block: the first full block, then any that ranks before it, unless it is wool or locked by the deep dark. */
    private ItemSlot tryTakingBlock(ItemSlot slot) {
        if(this.blockSlot == null) {
            this.blockSlot = slot;
            return this.logInsert(slot, null, "block");
        }
        else if(!isBlockSlotLocked && !blockSlot.stack().is(ItemTags.WOOL) && !ItemOrdering.shouldGoBefore(blockSlot, slot)) {
            ItemSlot oldBlockSlot = blockSlot;
            this.blockSlot = slot;
            return this.logInsert(slot, oldBlockSlot, "block");
        }
        return slot;
    }

    @Override
    protected void addSlotsToMisc(List<ItemSlot> newSlots) {
        for (ItemSlot slot : newSlots) {
            int pos = miscItems.add(slot);
            SortingDebug.log(() -> "              -> Inserting " + slot + " into " + this.GROUP_NAME + "'s misc items at pos " + pos + ": " + miscItems);
        }
    }

    private List<ItemSlot> takeImportantItems(int numSlotsToTake) {
        List<ItemSlot> slotsTaken = new ArrayList<>();
        if(this.mainWeaponSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(mainWeaponSlot);
            mainWeaponSlot = null;
            numSlotsToTake--;
        }
        if(this.pickaxeSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(pickaxeSlot);
            pickaxeSlot = null;
            numSlotsToTake--;
        }
        if(this.axeSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(axeSlot);
            axeSlot = null;
            numSlotsToTake--;
        }
        if(this.extraWeaponSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(extraWeaponSlot);
            extraWeaponSlot = null;
            numSlotsToTake--;
        }
        if(this.potionSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(potionSlot);
            potionSlot = null;
            numSlotsToTake--;
        }
        if(this.foodSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(foodSlot);
            foodSlot = null;
            numSlotsToTake--;
        }
        if(this.clutchItem != null && numSlotsToTake > 0) {
            slotsTaken.add(clutchItem);
            clutchItem = null;
            numSlotsToTake--;
        }
        if(this.lightSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(lightSlot);
            lightSlot = null;
            numSlotsToTake--;
        }
        if(this.blockSlot != null && numSlotsToTake > 0) {
            slotsTaken.add(blockSlot);
            blockSlot = null;
        }
        return slotsTaken;
    }

    @Override
    public List<ItemSlot> takeAllItems() {
        for (ItemSlot slot : this.takeImportantItems(Integer.MAX_VALUE)) this.miscItems.addBetween(slot, 0, miscItems.size());
        return miscItems.takeAll();
    }

    @Override
    public int getNextListSize() {
        return this.size();
    }

    @Override
    public List<ItemSlot> takeNextList() {
        return this.takeAllItems();
    }

    @Override
    public void tryFormingRows() {} // Do nothing!

    @Override
    public List<ItemSlot> takeFirstSlots(int numSlotsToTake, boolean splitUpSubgroups) {
        if(numSlotsToTake == this.size()) return this.takeAllItems();
        if(numSlotsToTake == this.size() - this.miscItems.size()) return this.takeImportantItems(numSlotsToTake);
        if(numSlotsToTake == this.miscItems.size()) return this.miscItems.takeAll();
        if(!splitUpSubgroups) return new ArrayList<>();

        List<ItemSlot> slotsTaken = this.takeImportantItems(numSlotsToTake);
        slotsTaken.addAll(this.miscItems.take(numSlotsToTake - slotsTaken.size()));
        return slotsTaken;
    }

    @Override
    public List<ItemSlot> tryTakingExactNumSlots(int numSlotsToTake, boolean withTools, boolean startFromEnd) {
        if(numSlotsToTake == this.size() || numSlotsToTake == 9) return this.takeAllItems();
        if(numSlotsToTake == this.size() - this.miscItems.size()) return this.takeImportantItems(numSlotsToTake);
        if(numSlotsToTake == this.miscItems.size()) return this.miscItems.takeAll();
        return new ArrayList<>();
    }

    /**
     * Drops what doesn't make a useful hotbar, and returns it to be sorted into the other groups.
     */
    public List<ItemSlot> keepOnlyEssentials() {
        List<ItemSlot> itemsToRemove = new ArrayList<>();
        boolean hasEnoughCombatItems = this.hasCombatItems();
        if(!hasEnoughCombatItems) {
            // The main weapon stays: without food or a second weapon, it's still the one to hold.
            SortingDebug.log(() -> "              -> Hotbar: Not enough combat items!");
            if(this.extraWeaponSlot != null) itemsToRemove.add(this.extraWeaponSlot);
            if(this.potionSlot != null) itemsToRemove.add(this.potionSlot);
            if(this.clutchItem != null) itemsToRemove.add(this.clutchItem);
            this.extraWeaponSlot = null;
            this.potionSlot = null;
            this.clutchItem = null;
        }
        boolean hasEnoughBuildingItems = this.hasBuildingItems();
        if(!hasEnoughBuildingItems && !isBlockSlotLocked) {
            SortingDebug.log(() -> "              -> Hotbar: Not enough building items!");
            if(this.blockSlot != null) itemsToRemove.add(this.blockSlot);
            this.blockSlot = null;
        }
        if(!hasEnoughCombatItems && !hasEnoughBuildingItems) { // No valid hotbar group
            SortingDebug.log(() -> "              -> Hotbar: Not enough items to make a good hotbar, sorting extras back into groups");
            if(this.lightSlot != null) itemsToRemove.add(this.lightSlot);
            this.lightSlot = null;
            if(this.miscItems.size() > 0) itemsToRemove.addAll(miscItems.takeAll());
        }
        if(this.miscItems.size() < 3 && this.size() != 9) itemsToRemove.addAll(miscItems.takeAll());
        return itemsToRemove;
    }

    /**
     * Gives back misc stacks, least important first, until the hotbar holds at most {@code maxSize} stacks.
     */
    public List<ItemSlot> trimTo(int maxSize) {
        List<ItemSlot> removed = new ArrayList<>();
        while(this.size() > maxSize && this.miscItems.size() > 0) removed.add(this.miscItems.removeLast());
        return removed;
    }

    @Override
    public int size() {
        int currentSize = 0;
        if(this.mainWeaponSlot != null) currentSize++;
        if(this.pickaxeSlot != null) currentSize++;
        if(this.axeSlot != null) currentSize++;
        if(this.extraWeaponSlot != null) currentSize++;
        if(this.foodSlot != null) currentSize++;
        if(this.potionSlot != null) currentSize++;
        if(this.clutchItem != null) currentSize++;
        if(this.lightSlot != null) currentSize++;
        if(this.blockSlot != null) currentSize++;
        return currentSize + this.miscItems.size();
    }

    @Override
    public String toString() {
        if( this.size() == 0 ) return "";
        StringBuilder hotBarOutput = new StringBuilder();
        if(this.mainWeaponSlot != null) hotBarOutput.append(this.mainWeaponSlot).append(" (Weapon), ");
        if(this.pickaxeSlot != null) hotBarOutput.append(this.pickaxeSlot).append(" (Pick), ");
        if(this.axeSlot != null) hotBarOutput.append(this.axeSlot).append(" (Axe), ");
        if(this.extraWeaponSlot != null) hotBarOutput.append(this.extraWeaponSlot).append(" (Special), ");
        if(this.foodSlot != null) hotBarOutput.append(this.foodSlot).append(" (Food), ");
        if(this.potionSlot != null) hotBarOutput.append(this.potionSlot).append(" (Potion), ");
        if(this.clutchItem != null) hotBarOutput.append(this.clutchItem).append(" (Clutch), ");
        if(this.lightSlot != null) hotBarOutput.append(this.lightSlot).append(" (Light), ");
        if(this.blockSlot != null) hotBarOutput.append(this.blockSlot).append(" (Block), ");
        String output = "\n              [ SORTED " + this.GROUP_NAME + " ] (Size: " + this.size() + ")\n";
        if(!hotBarOutput.isEmpty()) output += "              Hotbar List : " + hotBarOutput + "\n";
        if(this.miscItems.size() > 0) output += "              Other Items List: " + this.miscItems + "\n";
        return output;
    }
}
