package com.snowyrails.data;

import com.snowyrails.config.SRConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * The whole run lives here: train kinematics, engine, cargo, gating and world progress.
 * Everything is server authoritative and persisted in the overworld's data storage.
 *
 * Train kinematic fields are intentionally {@code public} and mutated every tick by
 * {@link com.snowyrails.train.TrainManager}; callers must call {@link #setDirty()} when
 * they change something outside of that loop.
 */
public class RunData extends SavedData {
    public static final String DATA_NAME = "snowyrails_run";

    // ------------------------------------------------------------ train
    public double exactTrainX = SRConfig.trainStartX();
    public BlockPos trainOrigin = new BlockPos(SRConfig.trainStartX(), SRConfig.trainBaseY(), SRConfig.trainZ());
    public float velocityBps = 0.0F;
    public float throttle = 0.0F;
    public float brake = 0.0F;
    public boolean trainAssembled = false;
    @Nullable public UUID entityUUID = null;
    public ListTag savedTrainBlocks = new ListTag();
    public boolean trainPlacedInWorld = false;
    public int stopHoldTicks = 0;
    /** raw nbt of the assembled snapshot (see TrainSnapshotStore) */
    @Nullable public CompoundTag clientSnapshotTag = null;

    // ------------------------------------------------------------ engine
    public int fuelTicks = 0;
    public float wearPercent = 0.0F;
    public boolean engineRunning = false;
    public int hiddenDeathTicks = 0;
    /** ticks since world start, used for wear/fuel deltas on the server */
    public long tickCounter = 0L;
    public double fuelAccumulator = 0.0D;
    /** progress of the 4 s restart hold while standing at the engine */
    public int restartHold = 0;

    // ------------------------------------------------------------ progress
    public boolean hasT1 = false;
    public boolean hasT2 = false;
    public boolean hasT3 = false;
    public int stationsVisited = 0;
    public int cargoHP = SRConfig.cargoMaxHp();
    public boolean yetiDead = false;
    public boolean yetiSpawned = false;
    public boolean depotReached = false;
    public boolean depotBuilt = false;
    public boolean runLost = false;
    public boolean cutscenePlaying = false;
    public boolean winCutscenePlayed = false;
    public int lastMaxDistanceX = 0;
    public int runSeedOffset = 0;
    /** how many times this world was booted (first boot = 0), drives the run offset. */
    public int sessions = 0;
    public int deaths = 0;
    public int[] stationPlan = new int[0];
    public int nextStationIndex = 0;
    public int nextStationX = 0;
    public long worldSeed = 0L;
    public boolean initialized = false;
    /** Bit-set of stations whose loot was already rolled. */
    public long stationFlags = 0L;
    /** Bit-set of stations whose raider wave already spawned. */
    public long stationRaided = 0L;

    public RunData() {}

    // ------------------------------------------------------------ storage

    public static RunData get(Level level) {
        if (!(level instanceof ServerLevel sl)) throw new IllegalStateException("RunData is server side only");
        return get(sl.getServer());
    }

    public static RunData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(RunData::load, RunData::new, DATA_NAME);
    }

    public static RunData load(CompoundTag tag) {
        RunData d = new RunData();
        d.exactTrainX = tag.getDouble("exactTrainX");
        d.trainOrigin = BlockPos.of(tag.getLong("trainOrigin"));
        d.velocityBps = tag.getFloat("velocityBps");
        d.throttle = tag.getFloat("throttle");
        d.brake = tag.getFloat("brake");
        d.trainAssembled = tag.getBoolean("trainAssembled");
        if (tag.hasUUID("entityUUID")) d.entityUUID = tag.getUUID("entityUUID");
        d.savedTrainBlocks = tag.getList("savedTrainBlocks", Tag.TAG_COMPOUND);
        d.trainPlacedInWorld = tag.getBoolean("trainPlacedInWorld");
        d.stopHoldTicks = tag.getInt("stopHoldTicks");
        if (tag.contains("clientSnapshotTag")) d.clientSnapshotTag = tag.getCompound("clientSnapshotTag");

        d.fuelTicks = tag.getInt("fuelTicks");
        d.wearPercent = tag.getFloat("wearPercent");
        d.engineRunning = tag.getBoolean("engineRunning");
        d.hiddenDeathTicks = tag.getInt("hiddenDeathTicks");
        d.tickCounter = tag.getLong("tickCounter");
        d.fuelAccumulator = tag.getDouble("fuelAccumulator");

        d.hasT1 = tag.getBoolean("hasT1");
        d.hasT2 = tag.getBoolean("hasT2");
        d.hasT3 = tag.getBoolean("hasT3");
        d.stationsVisited = tag.getInt("stationsVisited");
        d.cargoHP = tag.contains("cargoHP") ? tag.getInt("cargoHP") : SRConfig.cargoMaxHp();
        d.yetiDead = tag.getBoolean("yetiDead");
        d.yetiSpawned = tag.getBoolean("yetiSpawned");
        d.depotReached = tag.getBoolean("depotReached");
        d.runLost = tag.getBoolean("runLost");
        d.cutscenePlaying = tag.getBoolean("cutscenePlaying");
        d.winCutscenePlayed = tag.getBoolean("winCutscenePlayed");
        d.lastMaxDistanceX = tag.getInt("lastMaxDistanceX");
        d.runSeedOffset = tag.getInt("runSeedOffset");
        d.deaths = tag.getInt("deaths");
        d.stationPlan = tag.getIntArray("stationPlan");
        d.nextStationIndex = tag.getInt("nextStationIndex");
        d.nextStationX = tag.getInt("nextStationX");
        d.worldSeed = tag.getLong("worldSeed");
        d.initialized = tag.getBoolean("initialized");
        d.depotBuilt = tag.getBoolean("depotBuilt");
        d.sessions = tag.getInt("sessions");
        d.stationFlags = tag.getLong("stationFlags");
        d.stationRaided = tag.getLong("stationRaided");
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putDouble("exactTrainX", exactTrainX);
        tag.putLong("trainOrigin", trainOrigin.asLong());
        tag.putFloat("velocityBps", velocityBps);
        tag.putFloat("throttle", throttle);
        tag.putFloat("brake", brake);
        tag.putBoolean("trainAssembled", trainAssembled);
        if (entityUUID != null) tag.putUUID("entityUUID", entityUUID);
        tag.put("savedTrainBlocks", savedTrainBlocks);
        tag.putBoolean("trainPlacedInWorld", trainPlacedInWorld);
        tag.putInt("stopHoldTicks", stopHoldTicks);
        if (clientSnapshotTag != null) tag.put("clientSnapshotTag", clientSnapshotTag);

        tag.putInt("fuelTicks", fuelTicks);
        tag.putFloat("wearPercent", wearPercent);
        tag.putBoolean("engineRunning", engineRunning);
        tag.putInt("hiddenDeathTicks", hiddenDeathTicks);
        tag.putLong("tickCounter", tickCounter);
        tag.putDouble("fuelAccumulator", fuelAccumulator);

        tag.putBoolean("hasT1", hasT1);
        tag.putBoolean("hasT2", hasT2);
        tag.putBoolean("hasT3", hasT3);
        tag.putInt("stationsVisited", stationsVisited);
        tag.putInt("cargoHP", cargoHP);
        tag.putBoolean("yetiDead", yetiDead);
        tag.putBoolean("yetiSpawned", yetiSpawned);
        tag.putBoolean("depotReached", depotReached);
        tag.putBoolean("runLost", runLost);
        tag.putBoolean("cutscenePlaying", cutscenePlaying);
        tag.putBoolean("winCutscenePlayed", winCutscenePlayed);
        tag.putInt("lastMaxDistanceX", lastMaxDistanceX);
        tag.putInt("runSeedOffset", runSeedOffset);
        tag.putInt("deaths", deaths);
        tag.putIntArray("stationPlan", stationPlan);
        tag.putInt("nextStationIndex", nextStationIndex);
        tag.putInt("nextStationX", nextStationX);
        tag.putLong("worldSeed", worldSeed);
        tag.putBoolean("initialized", initialized);
        tag.putBoolean("depotBuilt", depotBuilt);
        tag.putInt("sessions", sessions);
        tag.putLong("stationFlags", stationFlags);
        tag.putLong("stationRaided", stationRaided);
        return tag;
    }

    // ------------------------------------------------------------ convenience

    public void setDirty() {
        super.setDirty();
    }

    /** 1..3, halved if the current set is not complete (must be checked by the caller). */
    public int clothingTier() {
        if (hasT3) return 3;
        if (hasT2) return 2;
        if (hasT1) return 1;
        return 0;
    }

    /**
     * Plan stage gating: a station of level L may only be generated when the player owns
     * the clothing of the previous tier. Otherwise the station stays at the current level.
     */
    public int effectiveStationLevel(int planLevel) {
        int tier = clothingTier();
        if (planLevel >= 3 && tier < 3) return Math.max(1, tier);
        if (planLevel >= 2 && tier < 2) return Math.max(1, tier);
        return Math.max(1, planLevel);
    }

    public boolean isStationFlagged(int index) {
        if (index < 0 || index > 62) return false;
        return (stationFlags & (1L << index)) != 0L;
    }

    public void flagStation(int index) {
        if (index < 0 || index > 62) return;
        stationFlags |= (1L << index);
        setDirty();
    }

    public boolean isStationRaided(int index) {
        if (index < 0 || index > 62) return false;
        return (stationRaided & (1L << index)) != 0L;
    }

    /** {@code raided == false} flags the loot, {@code true} flags the raider wave. */
    public void flagStation(int index, boolean raided) {
        if (index < 0 || index > 62) return;
        if (raided) stationRaided |= (1L << index);
        else stationFlags |= (1L << index);
        setDirty();
    }

    public boolean isStationLooted(int index) {
        return isStationFlagged(index);
    }

    public int trainZ() {
        return SRConfig.trainZ();
    }

    /** world X of the cat's sofa spot (local x 39..42, it sits at 40.5) */
    public double sofaX() {
        return exactTrainX + 40.5D;
    }

    public double trainAabbMinX() { return exactTrainX - 0.35D; }
    public double trainAabbMaxX() { return exactTrainX + SRConfig.trainLength() + 0.35D; }
    public double trainAabbMinZ() { return SRConfig.trainZ() - 1.4D; }
    public double trainAabbMaxZ() { return SRConfig.trainZ() + 1.4D; }
    public double trainAabbMinY() { return SRConfig.trainBaseY() - 0.2D; }
    public double trainAabbMaxY() { return SRConfig.trainBaseY() + 5.2D; }

    /** Warm interior test used by the cold system (train and buildings are handled elsewhere). */
    public boolean isInsideTrain(double x, double y, double z) {
        return x >= trainAabbMinX() && x <= trainAabbMaxX()
                && y >= trainAabbMinY() && y <= trainAabbMaxY()
                && z >= trainAabbMinZ() && z <= trainAabbMaxZ();
    }
}
