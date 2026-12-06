package com.snowyrails.entity;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SREntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The black cat of carriage 3. Eats nothing, never despawns, sleeps on the sofa
 * (local x = 44 on the train axis), rides the contraption while the train is moving and
 * is restored to the sofa after every disassembly.
 *
 * Eyes: yellow, always glowing a little (the renderer drives the emissive layer).
 */
public class BlackCatEntity extends Mob {
    public static final double SOFA_LOCAL_X = 40.5D;   // sofa spans local x 39..42
    private static final EntityDataAccessor<Boolean> DATA_SITTING =
            SynchedEntityData.defineId(BlackCatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SLEEPING =
            SynchedEntityData.defineId(BlackCatEntity.class, EntityDataSerializers.BOOLEAN);

    public float tailAngle;
    public float prevTailAngle;

    public BlackCatEntity(EntityType<? extends BlackCatEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setInvulnerable(false);
    }

    /** Without this the entity has no attribute map at all and the spawn crashes the server. */
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    public static BlackCatEntity create(ServerLevel level, double x, double y, double z) {
        BlackCatEntity cat = new BlackCatEntity(SREntities.BLACK_CAT.get(), level);
        cat.moveTo(x, y, z, 90.0F, 0.0F);
        cat.setSitting(true);
        cat.setSleeping(true);
        level.addFreshEntity(cat);
        return cat;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_SITTING, false);
        this.entityData.define(DATA_SLEEPING, false);
    }

    // The cat is a plain Mob (no PathfinderMob goal selector): it teleports back to the sofa
    // and otherwise only sits / sleeps / walks within a few blocks of the train.

    public boolean isSitting() { return this.entityData.get(DATA_SITTING); }
    public void setSitting(boolean b) { this.entityData.set(DATA_SITTING, b); }
    public boolean isSleeping() { return this.entityData.get(DATA_SLEEPING); }
    public void setSleeping(boolean b) { this.entityData.set(DATA_SLEEPING, b); }

    @Override
    public void tick() {
        super.tick();
        this.prevTailAngle = this.tailAngle;
        this.tailAngle += isSleeping() ? 0.005F : 0.09F;
        if (!level().isClientSide() && tickCount % 20 == 0) {
            RunData d = RunData.get(level());
            boolean onTrain = d.isInsideTrain(getX(), getY(), getZ());
            // the sofa is home: a stray cat walks back, and a riding cat never dismounts on its own
            if (!d.trainAssembled && !onTrain && !isSitting() && getVehicle() == null
                    && distanceToSqr(d.sofaX(), SRConfig.trainBaseY() + 1, d.trainZ()) < 400.0D) {
                double dx = d.sofaX() - getX();
                double dz = d.trainZ() - getZ();
                if (Math.abs(dx) + Math.abs(dz) < 6.0D) {
                    setSitting(true);
                    setSleeping(true);
                } else {
                    // a plain Mob has no pathfinding: it hops back towards the sofa
                    double step = 0.55D;
                    moveTo(getX() + Math.signum(dx) * step, SRConfig.trainBaseY() + 1.0D,
                            getZ() + Math.signum(dz) * step, getYRot(), getXRot());
                    setSitting(false);
                }
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sitting", isSitting());
        tag.putBoolean("Sleeping", isSleeping());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSitting(tag.getBoolean("Sitting"));
        setSleeping(tag.getBoolean("Sleeping"));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide()) {
            setSleeping(!isSleeping());
            playSound(net.minecraft.sounds.SoundEvents.CAT_PURR, 0.6F, 0.9F + random.nextFloat() * 0.2F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return isSleeping() ? null : net.minecraft.sounds.SoundEvents.CAT_AMBIENT;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return false;
    }

    @Override
    protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
        return 0.4F;
    }

    /** Finds the train cat (or the nearest black cat within the train area). */
    @Nullable
    public static BlackCatEntity findTrainCat(ServerLevel level) {
        RunData d = RunData.get(level);
        double minX = d.exactTrainX - 8;
        double maxX = d.exactTrainX + SRConfig.trainLength() + 8;
        AABB area = new AABB(minX, SRConfig.trainBaseY() - 4, SRConfig.trainZ() - 12,
                maxX, SRConfig.trainBaseY() + 12, SRConfig.trainZ() + 12);
        List<BlackCatEntity> cats = level.getEntitiesOfClass(BlackCatEntity.class, area);
        return cats.isEmpty() ? null : cats.get(0);
    }

    @Nullable
    public static BlackCatEntity findAny(ServerLevel level) {
        List<BlackCatEntity> cats = level.getEntitiesOfClass(BlackCatEntity.class,
                new AABB(-30000000, -64, -30000000, 30000000, 320, 30000000));
        return cats.isEmpty() ? null : cats.get(0);
    }

    public static BlackCatEntity spawnAtSofa(ServerLevel level, RunData d) {
        return create(level, d.exactTrainX + SOFA_LOCAL_X, SRConfig.trainBaseY() + 1.0D, SRConfig.trainZ() + 0.5D);
    }

    /** Never despawn, never suffocate inside the hull. */
    @Override
    public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource src) {
        if (src.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING)) return true;
        return super.isInvulnerableTo(src);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    public static boolean isTrainCat(Entity e) {
        return e instanceof BlackCatEntity;
    }
}
