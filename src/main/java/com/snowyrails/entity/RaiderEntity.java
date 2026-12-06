package com.snowyrails.entity;

import com.snowyrails.combat.WeaponHandler;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRItems;
import com.snowyrails.registry.SREntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * Bandit. Three ranks (1 = melee, 2 = pistol, 3 = armoured) and the VANDAL flag:
 * a vandal ignores the player and goes for the engine (+2 % wear per hit, tears
 * hull plating every 5 hits) and for AURORA (-8 HP per hit).
 */
public class RaiderEntity extends Monster {
    private static final EntityDataAccessor<Integer> DATA_RANK =
            SynchedEntityData.defineId(RaiderEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_VANDAL =
            SynchedEntityData.defineId(RaiderEntity.class, EntityDataSerializers.BOOLEAN);

    private int rangedCooldown = 0;
    private int hitCounter = 0;
    private int swingTicks = 0;

    public RaiderEntity(EntityType<? extends RaiderEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 42.0D)
                .add(Attributes.ARMOR, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.15D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_RANK, 1);
        this.entityData.define(DATA_VANDAL, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getRank() { return this.entityData.get(DATA_RANK); }
    public boolean isVandal() { return this.entityData.get(DATA_VANDAL); }

    public void configure(int rank, boolean vandal) {
        this.entityData.set(DATA_RANK, rank);
        this.entityData.set(DATA_VANDAL, vandal);
        var hp = getAttribute(Attributes.MAX_HEALTH);
        var dmg = getAttribute(Attributes.ATTACK_DAMAGE);
        var armor = getAttribute(Attributes.ARMOR);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (hp != null && dmg != null && armor != null && speed != null) {
            switch (rank) {
                case 1 -> { hp.setBaseValue(20); dmg.setBaseValue(3); armor.setBaseValue(0); speed.setBaseValue(0.28D); }
                case 2 -> {
                    hp.setBaseValue(24); dmg.setBaseValue(4); armor.setBaseValue(2); speed.setBaseValue(0.30D);
                    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SRItems.PISTOL.get()));
                }
                default -> {
                    hp.setBaseValue(30); dmg.setBaseValue(6); armor.setBaseValue(6); speed.setBaseValue(0.31D);
                    setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SRItems.RIFLE.get()));
                    setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                    setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                }
            }
            setHealth(getMaxHealth());
        }
        if (vandal) {
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            setCustomName(net.minecraft.network.chat.Component.translatable("snowyrails.raider.vandal"));
            setCustomNameVisible(true);
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, MobSpawnType type,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (getRank() == 1 && !isVandal()) configure(1, false);
        return super.finalizeSpawn(level, diff, type, data, tag);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (rangedCooldown > 0) rangedCooldown--;
        if (swingTicks > 0) swingTicks--;

        if (isVandal()) {
            tickVandal();
        } else if (getRank() >= 2) {
            tickRanged();
        }
    }

    // ------------------------------------------------------------------ vandal behaviour

    private void tickVandal() {
        RunData d = RunData.get(level());
        // walk to the nearest sabotage target: cargo (carriage 2) or the engine (carriage 1)
        double trainX = d.exactTrainX;
        double targetX = trainX + 21.0D;            // AURORA, carriage 2 (local x 20..21)
        double engineX = trainX + 12.0D;            // engine block, carriage 1 (local x 12)
        boolean nearCargo = Math.abs(getX() - targetX) < Math.abs(getX() - engineX);
        double goalX = nearCargo ? targetX : engineX;
        this.getNavigation().moveTo(goalX, SRConfig.trainBaseY(), SRConfig.trainZ(), 1.1D);

        if (distanceToSqr(goalX, SRConfig.trainBaseY(), SRConfig.trainZ()) < 6.0D && swingTicks <= 0) {
            swingTicks = 20;
            hitCounter++;
            if (nearCargo && swingTicks == 20) {
                com.snowyrails.block.entity.CargoBlockEntity.hit((ServerLevel) level(),
                        net.minecraft.core.BlockPos.containing(targetX, SRConfig.trainBaseY(), SRConfig.trainZ()),
                        SRConfig.cargoHitDamage());
                swing(0.8F);
            } else {
                d.wearPercent = Math.min(100.0F, d.wearPercent + (float) SRConfig.vandalWearPerHit());
                d.setDirty();
                swing(0.9F);
                if (hitCounter % 5 == 0) tearPlating((ServerLevel) level(), d);
            }
        }
    }

    private void swing(float pitch) {
        this.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        playSound(SoundEvents.PLAYER_ATTACK_CRIT, 0.8F, pitch);
    }

    /** every 5 hits the hull loses a plate around the engine bay */
    private void tearPlating(ServerLevel level, RunData d) {
        int x = (int) Math.floor(d.exactTrainX + 9 + random.nextInt(5));
        int z = SRConfig.trainZ() + (random.nextBoolean() ? 1 : -1);
        for (int y = SRConfig.trainBaseY() + 1; y <= SRConfig.trainBaseY() + 2; y++) {
            net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(x, y, z);
            if (!level.getBlockState(p).isAir()) {
                level.destroyBlock(p, true);
            }
        }
        level.playSound(null, x, SRConfig.trainBaseY(), z, SoundEvents.ITEM_BREAK, net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 0.5F);
    }

    // ------------------------------------------------------------------ ranged behaviour

    private void tickRanged() {
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        double dist = distanceToSqr(target);
        if (dist > 4.0D && dist < 42.0D * 42.0D && rangedCooldown <= 0) {
            if (getSensing().hasLineOfSight(target)) {
                rangedCooldown = 30;
                WeaponHandler.npcShoot((ServerLevel) level(), this, target, getRank() >= 3 ? 6.0D : 4.0D);
                swingTicks = 6;
            }
        }
        if (dist < 3.0D) {
            doHurtTarget(target);
        }
    }

    public void onShotBy(Player player) {
        setTarget(player);
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return dist > 240.0D;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rank", getRank());
        tag.putBoolean("Vandal", isVandal());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        configure(tag.getInt("Rank"), tag.getBoolean("Vandal"));
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource src) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }

    public static void spawnWave(ServerLevel level, int x, int z, int levelTier, int count, float vandalChance) {
        for (int i = 0; i < count; i++) {
            RaiderEntity raider = new RaiderEntity(SREntities.RAIDER.get(), level);
            boolean vandal = level.random.nextFloat() < vandalChance;
            int rank = levelTier >= 3 ? 3 : (levelTier >= 2 ? 2 : 1);
            raider.configure(rank, vandal);
            double ox = x + level.random.nextGaussian() * 12;
            double oz = z + level.random.nextGaussian() * 12;
            raider.moveTo(ox, SRConfig.plainY() + 3, SRConfig.trainZ() + oz, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(raider);
        }
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(0.5D);
    }
}
