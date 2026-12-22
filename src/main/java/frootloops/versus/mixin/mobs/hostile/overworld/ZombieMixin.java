package frootloops.versus.mixin.mobs.hostile.overworld;

import frootloops.versus.mod.mobs.MobSpawning;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import frootloops.versus.mod.mobs.hostile.overworld.PaleZombieEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.UUID;

@Mixin(Zombie.class)
public abstract class ZombieMixin extends Monster {
    protected ZombieMixin(EntityType<? extends Monster> entityType, Level world) {
        super(entityType, world);
    }

    @Shadow
    protected boolean convertsInWater() {return true;}

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    /** A hurt zombie calls on every zombie around, zombified piglins too (vanilla leaves them out). */
    @ModifyArg(method = "addBehaviourGoals", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/goal/target/HurtByTargetGoal;setAlertOthers([Ljava/lang/Class;)Lnet/minecraft/world/entity/ai/goal/target/HurtByTargetGoal;"))
    private Class<?>[] playersVersus$alertAll(Class<?>[] toIgnore) {
        return new Class<?>[]{Pig.class};
    }

    @Inject(method = "createAttributes", at = @At("HEAD"), cancellable = true)
    private static void createZombieAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
        double followRange = 24.0;
        double mvtSpeed = 0.28;
        cir.setReturnValue(Monster.createMonsterAttributes()
                        .add(Attributes.FOLLOW_RANGE, followRange)
                        .add(Attributes.MOVEMENT_SPEED, mvtSpeed)
                        .add(Attributes.ATTACK_DAMAGE, 3.0)
                        .add(Attributes.ATTACK_KNOCKBACK, 1.1)
                        .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE));
    }

    /*
    @Override
    public boolean canSpawn(WorldAccess world, SpawnReason spawnReason) {
        if(spawnReason != SpawnReason.NATURAL) return super.canSpawn(world, spawnReason);
        BlockPos pos = this.getBlockPos();
        if(pos.getY() < -16) return false;
        if(world.getLightLevel(LightType.SKY, pos) > 4) return false;
        if(!world.getBlockState(pos.down()).isIn(MobSpawning.UNDEAD_OVERWORLD_SPAWNABLE)) return false;
        return super.canSpawn(world, spawnReason);
    }*/

    @Override
    public void pickUpItem(ServerLevel world, ItemEntity itemEntity) {
        if(itemEntity.getAge() > 160) super.pickUpItem(world, itemEntity);
    }


    // Overwrite, not an injection: zombies are armed from the mod's own table (worn tools by depth); vanilla's draws randomness first.
    @Overwrite
    @Override
    public void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance localDifficulty) {
        super.populateDefaultEquipmentSlots(random, localDifficulty);
        if(this.isBaby()) return;

        float difficulty = this.level().getDifficulty() == Difficulty.HARD ? 0.25f : 0.15f;
        ((Zombie)((Object)this)).setCanBreakDoors(true);
        if(!this.getClass().equals(Zombie.class)) return;
        if(random.nextBoolean()) return;

        float depth = Math.max(8.0f, 96.0f - (float)this.blockPosition().getY());
        float worldDepthExtraDifficulty = (depth * depth)/16384.0f;
        boolean haDifficultyBonusFromDepth = random.nextFloat() < (difficulty + worldDepthExtraDifficulty);

        int rand = random.nextInt(150);
        if (haDifficultyBonusFromDepth) this.playersVersus$armForTheDepths(random, rand, depth);
        else if(rand <= 55) this.playersVersus$carryMaterials(random, rand);
        else this.setHealth(16.0f);

        // Bit less attack damage when wielding weapons:
        if(this.getItemBySlot(EquipmentSlot.MAINHAND).isDamageableItem()) {
            AttributeInstance entityAttributeInstance = this.getAttribute(Attributes.ATTACK_DAMAGE);
            entityAttributeInstance.setBaseValue(1.0);
        }
    }

    /** Armour, worn and more of it the deeper; deep in caves more health, experience bottles sometimes, and a worn tool. */
    @Unique
    private void playersVersus$armForTheDepths(RandomSource random, int rand, float depth) {
        if(rand % 2 == 0 || rand % 7 == 0) this.playersVersus$wear(EquipmentSlot.CHEST, Items.IRON_CHESTPLATE, rand + 80);
        if(rand % 3 == 0 || rand % 8 == 0) this.playersVersus$wear(EquipmentSlot.LEGS, Items.IRON_LEGGINGS, rand + 80);
        if((rand % 4 == 0 || rand % 9 == 0) && this.getY() < 56) this.playersVersus$wear(EquipmentSlot.HEAD, Items.IRON_HELMET, rand + 80);
        if(rand % 5 == 0) this.playersVersus$wear(EquipmentSlot.FEET, Items.IRON_BOOTS, rand + 80);
        if(rand % 13 == 0 && depth > 64) {
            this.playersVersus$wear(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE, rand + 384);
            this.setDropChance(EquipmentSlot.CHEST, 0.08F);
        }

        boolean isDeepInCave = this.convertsInWater() && this.blockPosition().getY() < 28;
        if(isDeepInCave) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(24.0f);
            this.setHealth(24.0f);
        }

        if (isDeepInCave && rand % 23 == 0) {
            this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.EXPERIENCE_BOTTLE, 1 + random.nextInt(5)));
            this.setDropChance(EquipmentSlot.OFFHAND, 1F);
        }

        PaleZombieEntity.giveWornTool((Zombie) (Object) this, rand, isDeepInCave);
        if(rand < 90) this.setDropChance(EquipmentSlot.MAINHAND, 0.15F);
    }

    /** Building materials in the off hand, likely dropped. */
    @Unique
    private void playersVersus$carryMaterials(RandomSource random, int rand) {
        if(rand % 4 == 0) this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.OAK_LOG,  random.nextInt(4) + rand/4));
        else if(rand % 5 == 0) this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.OAK_PLANKS,  random.nextInt(12) + rand/2));
        else if(rand % 7 == 0) this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.BRICK,  random.nextInt(8) + rand));
        else if(rand % 11 == 0) this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.BRICK,  random.nextInt(6) + rand));
        else this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.COPPER_INGOT,  random.nextInt(4)));
        this.setDropChance(EquipmentSlot.OFFHAND, 0.8F);
    }

    @Unique
    private void playersVersus$wear(EquipmentSlot slot, Item item, int damage) {
        this.setItemSlot(slot, new ItemStack(item));
        this.getItemBySlot(slot).setDamageValue(damage);
    }

    /** 2% of zombies are babies (vanilla's 5%). */
    @ModifyConstant(method = "getSpawnAsBabyOdds", constant = @Constant(floatValue = 0.05F))
    private static float playersVersus$fewerBabies(float odds) {
        return 0.02F;
    }


    @Inject(method = "setBaby", at = @At(value = "TAIL"), cancellable = false)
    public void babiesArentNinjas(boolean baby, CallbackInfo info) {
        if (this.level() != null && !this.level().isClientSide()) {
            this.setHealth(12.0f);
        }
    }
}