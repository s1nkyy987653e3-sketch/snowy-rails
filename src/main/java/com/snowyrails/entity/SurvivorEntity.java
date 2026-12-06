package com.snowyrails.entity;

import com.snowyrails.registry.SREntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Depot survivor. Wanders inside the hangar, waves at the player, and during the win
 * cutscene carries AURORA (the cutscene moves them, not this class).
 */
public class SurvivorEntity extends PathfinderMob {
    private int waveTicks = 0;

    public SurvivorEntity(EntityType<? extends SurvivorEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new RandomStrollGoal(this, 0.6D));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (waveTicks > 0) waveTicks--;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide()) {
            waveTicks = 40;
            playSound(net.minecraft.sounds.SoundEvents.VILLAGER_YES, 0.7F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    public float wave(float partialTick) {
        return waveTicks > 0 ? (float) Math.sin((waveTicks + partialTick) * 0.5F) * 0.6F : 0.0F;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return null;
    }

    public static SurvivorEntity spawnAt(Level level, double x, double y, double z, float yaw) {
        SurvivorEntity s = new SurvivorEntity(SREntities.SURVIVOR.get(), level);
        s.moveTo(x, y, z, yaw, 0.0F);
        level.addFreshEntity(s);
        return s;
    }
}
