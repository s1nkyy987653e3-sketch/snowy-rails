package com.snowyrails.train;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * The whole train as one entity while it is moving.
 *
 * Anti-jitter contract:
 *  - {@link #lerpTo} is a no-op (vanilla position interpolation is lethal for a 58 block body),
 *  - the server sends its exact position with {@link com.snowyrails.network.TrainStatePacket},
 *  - the client predicts {@code x + velocity * 0.05} and corrects 14 % of the error per tick,
 *  - riders are moved by the entity itself in {@link #positionRiders}.
 */
public class TrainContraptionEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_LENGTH = SynchedEntityData.defineId(TrainContraptionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_VELOCITY = SynchedEntityData.defineId(TrainContraptionEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_ASSEMBLED = SynchedEntityData.defineId(TrainContraptionEntity.class, EntityDataSerializers.BOOLEAN);

    /** server: exact authoritative X. client: exact X as last received. */
    private double exactX;
    private float velocityBps;
    /** client only: previous render X for partial tick interpolation (and for rider deltas). */
    private double prevRenderX;
    private double renderX;
    /** client only: 1 tick of "we already applied the server packet this tick". */
    private boolean serverSyncThisTick;
    private int clientTicks;

    @Nullable private TrainSnapshot snapshot;

    public TrainContraptionEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.blocksBuilding = false;
        this.setNoGravity(true);
        this.ignoreExplosion();
        this.velocityBps = 0.0F;
    }

    public TrainContraptionEntity(Level level, double x, double y, double z, int length) {
        this(com.snowyrails.registry.SREntities.TRAIN_CONTRAPTION.get(), level);
        this.setPos(x, y, z);
        this.exactX = x;
        this.renderX = x;
        this.prevRenderX = x;
        this.xo = x;
        this.entityData.set(DATA_LENGTH, length);
        this.entityData.set(DATA_ASSEMBLED, true);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_LENGTH, SRConfig.trainLength());
        this.entityData.define(DATA_VELOCITY, 0.0F);
        this.entityData.define(DATA_ASSEMBLED, false);
    }

    // ------------------------------------------------------------------ data

    public int getLength() {
        return this.entityData.get(DATA_LENGTH);
    }

    public float getVelocityBps() {
        return this.entityData.get(DATA_VELOCITY);
    }

    public void setAssembled(boolean b) {
        this.entityData.set(DATA_ASSEMBLED, b);
    }

    public boolean isAssembled() {
        return this.entityData.get(DATA_ASSEMBLED);
    }

    public double getExactX() {
        return exactX;
    }

    public double getPrevRenderX() {
        return prevRenderX;
    }

    public double getRenderX() {
        return renderX;
    }

    /** Partial tick interpolated X for rendering; never touches player.xo. */
    public double getRenderX(float partialTick) {
        return Mth.lerp(partialTick, prevRenderX, renderX);
    }

    public void setSnapshot(@Nullable TrainSnapshot s) {
        this.snapshot = s;
    }

    @Nullable
    public TrainSnapshot getSnapshot() {
        return snapshot;
    }

    /** Server side: authoritative update, called every tick by TrainManager. */
    public void applyServerState(double x, float velocity) {
        this.exactX = x;
        this.velocityBps = velocity;
        this.entityData.set(DATA_VELOCITY, velocity);
        this.setPos(x, this.getY(), this.getZ());
        this.xo = x;
        syncBoundingBox();
    }

    /** Client side: the exact position that came over the wire. */
    public void applyClientState(double x, float velocity, boolean assembled) {
        this.exactX = x;
        this.velocityBps = velocity;
        this.entityData.set(DATA_VELOCITY, velocity);
        this.entityData.set(DATA_ASSEMBLED, assembled);
        this.serverSyncThisTick = true;

        double predicted = this.renderX + velocity * 0.05D;
        double err = x - predicted;
        double next = Math.abs(err) > SRConfig.snapDistance() ? x : predicted + err * SRConfig.lerpFactor();
        this.prevRenderX = this.renderX;
        this.renderX = next;
        moveTo(next, this.getY(), this.getZ());
        syncBoundingBox();
    }

    // ------------------------------------------------------------------ entity

    /** VANILLA INTERPOLATION IS DISABLED ON PURPOSE - the position is ours alone. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport) {
        // no-op: TrainStatePacket drives the movement
    }

    @Override
    public void lerpMotion(double x, double y, double z) {
        // no-op: the contraption never falls or gets pushed
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            tickClient();
        } else {
            tickServer();
        }
    }

    private void tickClient() {
        clientTicks++;
        if (clientTicks < 3) {
            com.snowyrails.client.TrainClientState.ensureEntityRadius(level());
        }
        double predicted = getX() + velocityBps * 0.05D;
        double err = exactX - predicted;
        double next = Math.abs(err) > SRConfig.snapDistance() ? exactX : predicted + err * SRConfig.lerpFactor();
        prevRenderX = renderX;
        renderX = next;
        xo = next;                      // riders use this delta, the player never does
        setPos(next, getY(), getZ());
        serverSyncThisTick = false;
        positionRiders();
    }

    private void tickServer() {
        RunData d = RunData.get(level());
        this.exactX = d.exactTrainX;
        this.velocityBps = d.velocityBps;
        entityData.set(DATA_VELOCITY, d.velocityBps);
        moveTo(d.exactTrainX, getY(), getZ());
        xo = d.exactTrainX;
        positionRiders();
    }

    /**
     * Moves every passenger / cat with the train. Riders are set directly, the standing
     * players are pushed by {@link TrainManager} (server) and {@link com.snowyrails.client.TrainClientHandler}
     * (client), always without touching player.xo/xOld.
     */
    private void positionRiders() {
        double dx = renderX - prevRenderX;
        if (Math.abs(dx) < 1.0E-7D) return;
        for (Entity e : getPassengers()) {
            e.setPos(e.getX() + dx, e.getY(), e.getZ());
            // NEVER rewrite player.xo: the camera lerps with it and would stutter.
            // Vanilla's own rider handling interpolates a seated player just fine.
            if (!(e instanceof net.minecraft.world.entity.player.Player)) {
                e.xo = e.getX() - dx;
                e.xOld = e.xo;
            }
            e.resetFallDistance();
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    /**
     * The whole 58 block carriage is one pickable hitbox: entity picking uses
     * {@code getBoundingBox().inflate(getPickRadius())} and our bounding box is already the
     * full train, so a right click anywhere on the hull reaches the entity.
     */
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        return false;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide()) com.snowyrails.train.TrainManager.onPassengerChanged(this);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide()) com.snowyrails.train.TrainManager.onPassengerChanged(this);
    }

    /** Flat floor collision - cheap, and it makes standing on a moving train work. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return trainBox();
    }

    /**
     * Entity#getBoundingBox() is final: the hitbox comes from the builder size (58 x 5).
     * The entity keeps itself in sync by calling setBoundingBox() from applyServerState /
     * applyClientState, so picking and culling both use the real train extent.
     */
    private void syncBoundingBox() {
        if (!level().isClientSide()) {
            setBoundingBox(trainBox());
        } else {
            setBoundingBox(trainBox());
        }
    }

    private AABB trainBox() {
        double x = getRenderX(1.0F);
        return new AABB(x - 0.5D, getY(), getZ() - 1.6D, x + getLength() + 0.5D, getY() + 5.0D, getZ() + 1.6D);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double dist) {
        return dist < 1024.0D * 1024.0D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.exactX = tag.getDouble("ExactX");
        this.renderX = this.exactX;
        this.prevRenderX = this.exactX;
        this.velocityBps = tag.getFloat("Velocity");
        this.xo = this.exactX;
        if (tag.contains("Snapshot")) {
            this.snapshot = TrainSnapshot.unwrap(tag.getCompound("Snapshot"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("ExactX", exactX);
        tag.putFloat("Velocity", velocityBps);
        if (snapshot != null) tag.put("Snapshot", snapshot.toTag());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    /** The train is never despawned by distance rules. */
    @Override
    public boolean isAlwaysTicking() {
        return true;
    }

    @Override
    public void checkDespawn() {
        // never
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    public UUID getUUIDForSave() {
        return getUUID();
    }

    public boolean canRide(Entity e) {
        return e instanceof Player || e instanceof com.snowyrails.entity.BlackCatEntity;
    }

    @Override
    protected boolean canAddPassenger(Entity p) {
        return getPassengers().size() < 6 && canRide(p);
    }

    @Override
    public void onRemovedFromWorld() {
        super.onRemovedFromWorld();
    }

    @Override
    public boolean isCurrentlyGlowing() {
        return false;
    }

    @Override
    public boolean isOnFire() {
        return false;
    }
}
