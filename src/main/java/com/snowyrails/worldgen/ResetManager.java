package com.snowyrails.worldgen;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * Keeps the run repeatable: remembers how far the train got ({@code lastMaxDistanceX}),
 * bumps {@code runSeedOffset} on every restart (new station layout), kills the mobs,
 * clears the corridor startX..lastMaxDistanceX for z -45..45 and re-stamps the track.
 *
 * Everything runs in small slices so a very long run never freezes the server.
 */
public final class ResetManager {
    private static int cursor = Integer.MIN_VALUE;
    private static boolean active = false;

    private ResetManager() {}

    public static void onWorldStart(MinecraftServer server) {
        ServerLevel level = server.overworld();
        RunData d = com.snowyrails.data.RunDataManager.bootstrap(level);
        // ---- a new session = a new run: bump runSeedOffset, keep only the learned clothing tiers.
        // A first boot already has offset 0; every later boot of the same world moves on.
        boolean firstBoot = d.sessions == 0;
        d.sessions++;
        if (!firstBoot) d.runSeedOffset = d.runSeedOffset + 1;
        d.stationPlan = StationPlan.buildDefaultPlan(d.worldSeed != 0 ? d.worldSeed : level.getSeed(), d.runSeedOffset);
        d.nextStationIndex = 0;
        d.nextStationX = StationPlan.stationXFor(d.worldSeed, d.runSeedOffset, d.stationPlan, 0);
        d.stationFlags = 0L;
        d.stationsVisited = 0;
        d.cargoHP = SRConfig.cargoMaxHp();
        d.yetiDead = false;
        d.yetiSpawned = false;
        d.depotReached = false;
        d.depotBuilt = false;          // the new run builds its own depot
        d.runLost = false;
        d.cutscenePlaying = false;
        d.hiddenDeathTicks = 0;
        d.fuelTicks = 0;
        d.wearPercent = 0.0F;
        d.engineRunning = false;
        d.velocityBps = 0.0F;
        d.throttle = 0.0F;
        d.brake = 0.0F;
        d.setDirty();

        StationSector.refresh(d.worldSeed, d.runSeedOffset, d.stationPlan);
        StationDecor.publish(d.clothingTier(), d.runSeedOffset);
        cursor = Integer.MIN_VALUE;
        active = false;

        // ---- the train must always exist in real block form at session start
        if (!d.trainPlacedInWorld || !d.trainAssembled) {
            // the rails first, then the hull (buildTrain only writes the train volume)
            StructurePopulator.restoreTrack(level, SRConfig.trainStartX() - 16,
                    SRConfig.trainStartX() + SRConfig.trainLength() + 16);
            com.snowyrails.train.TrainBuilder.buildTrain(level, d, SRConfig.trainStartX());
            d.exactTrainX = SRConfig.trainStartX() + 1;
            d.trainOrigin = new BlockPos(SRConfig.trainStartX() + 1, SRConfig.trainBaseY(), SRConfig.trainZ());
            d.trainPlacedInWorld = true;
            d.trainAssembled = false;
            d.entityUUID = null;
            d.setDirty();
            igniteStart(level, d);
        }
        // the starting lobby is always cleared of trees around the train
        StructurePopulator.restoreTrack(level, SRConfig.trainStartX() - 24, SRConfig.trainStartX() + SRConfig.trainLength() + 24);
    }

    /**
     * The boiler starts lit with one piece of coal (90 s): enough to walk to the cab and learn
     * the levers, after that the fuel is the player's problem.
     */
    private static void igniteStart(ServerLevel level, RunData d) {
        d.engineRunning = true;
        d.fuelTicks = SRConfig.fuelTicksPerCoal();
        d.fuelAccumulator = 0.0D;
        d.hiddenDeathTicks = 0;
        d.wearPercent = 0.0F;
        d.restartHold = 0;
        d.cargoHP = SRConfig.cargoMaxHp();
        d.setDirty();
        com.snowyrails.train.EmergencyLight.apply(level, d);
        var snap = com.snowyrails.data.TrainSnapshotStore.get(d);
        if (snap != null) {
            com.snowyrails.network.SRNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.DIMENSION.with(level::dimension),
                    new com.snowyrails.network.TrainBlocksPacket(d.entityUUID, snap));
        }
    }

    /** Manual reset (/snowyrails reset): wipe the corridor, bump the offset, keep the run data. */
    public static void requestReset(MinecraftServer server) {
        ServerLevel level = server.overworld();
        RunData d = RunData.get(server);
        d.runSeedOffset++;
        d.stationPlan = StationPlan.buildDefaultPlan(d.worldSeed, d.runSeedOffset);
        d.stationFlags = 0L;
        d.stationRaided = 0L;
        d.stationsVisited = 0;
        d.cargoHP = SRConfig.cargoMaxHp();
        d.yetiDead = false;
        d.yetiSpawned = false;
        d.depotReached = false;
        d.depotBuilt = false;          // the new run builds its own depot
        d.runLost = false;
        d.cutscenePlaying = false;
        d.engineRunning = false;
        d.fuelTicks = 0;
        d.wearPercent = 0.0F;
        d.hiddenDeathTicks = 0;
        d.velocityBps = 0.0F;
        d.throttle = 0.0F;
        d.brake = 0.0F;
        // the train goes back to its parking spot as real blocks, wherever it was abandoned
        if (d.trainAssembled) {
            com.snowyrails.train.TrainManager.disassemble(level, d);
        }
        for (net.minecraft.world.entity.Entity e : level.getEntities().getAll()) {
            if (e instanceof com.snowyrails.train.TrainContraptionEntity) e.discard();
        }
        d.exactTrainX = SRConfig.trainStartX() + 1;
        d.trainOrigin = new BlockPos(SRConfig.trainStartX() + 1, SRConfig.trainBaseY(), SRConfig.trainZ());
        d.setDirty();
        StationSector.refresh(d.worldSeed, d.runSeedOffset, d.stationPlan);
        StationDecor.publish(d.clothingTier(), d.runSeedOffset);
        cursor = Math.min((int) d.exactTrainX, SRConfig.trainStartX());
        active = true;
        StructurePopulator.clearMobs(level, cursor, Math.max(cursor, d.lastMaxDistanceX));
    }

    public static boolean isActive() {
        return active;
    }

    /** Called once per server tick; writes a slice of the corridor. */
    public static void tick(ServerLevel level) {
        RunData d = RunData.get(level);
        if (!active) {
            StructurePopulator.tick(level, d);
            return;
        }
        int target = Math.max(d.lastMaxDistanceX, SRConfig.trainStartX() + 64);
        int end = Math.min(cursor + 48, target);
        if (cursor >= target) {
            active = false;
            cursor = Integer.MIN_VALUE;
            StructurePopulator.restoreTrack(level, SRConfig.trainStartX() - 16, target);
            level.getServer().getPlayerList().broadcastSystemMessage(
                    net.minecraft.network.chat.Component.translatable("snowyrails.msg.reset_done"), false);
            return;
        }
        StructurePopulator.clearCorridor(level, cursor, end);
        cursor = end + 1;
    }

    /** Places the train at its start X on world start (only the very first time). */
    public static void placeFirstTrainIfNeeded(ServerLevel level) {
        RunData d = RunData.get(level);
        if (d.trainPlacedInWorld) return;
        int x0 = SRConfig.trainStartX();
        // the rails and the embankment must exist before the hull: buildTrain only writes
        // the train volume, so the track under it comes from here
        com.snowyrails.worldgen.StructurePopulator.restoreTrack(level, x0 - 4, x0 + SRConfig.trainLength() + 4);
        com.snowyrails.train.TrainBuilder.buildTrain(level, d, x0);
        d.exactTrainX = x0 + 1;
        d.trainOrigin = new BlockPos(x0 + 1, SRConfig.trainBaseY(), SRConfig.trainZ());
        d.trainPlacedInWorld = true;
        igniteStart(level, d);
    }
}
