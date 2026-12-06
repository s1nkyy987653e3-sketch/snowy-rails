package com.snowyrails.data;

import com.snowyrails.config.SRConfig;
import com.snowyrails.worldgen.StationPlan;
import net.minecraft.server.level.ServerLevel;

/**
 * Creates / advances the run: initializes the first train placement, the station plan and
 * keeps the "distance travelled" bookmark used by the ResetManager.
 */
public final class RunDataManager {

    private RunDataManager() {}

    public static RunData bootstrap(ServerLevel level) {
        RunData d = RunData.get(level);
        if (!d.initialized) {
            d.worldSeed = level.getSeed();
            // the train waits on the rails ahead of the lobby, the player spawns behind it
            d.exactTrainX = SRConfig.trainStartX() + 1;
            d.trainOrigin = new net.minecraft.core.BlockPos(
                    SRConfig.trainStartX() + 1, SRConfig.trainBaseY(), SRConfig.trainZ());
            d.stationPlan = StationPlan.buildDefaultPlan(d.worldSeed, d.runSeedOffset);
            d.nextStationIndex = 0;
            d.nextStationX = StationPlan.stationXFor(d.worldSeed, d.runSeedOffset, d.stationPlan, 0);
            d.cargoHP = SRConfig.cargoMaxHp();
            d.initialized = true;
            d.setDirty();
        }
        return d;
    }

    /** Called every second : remember how far the train got in this run. */
    public static void trackProgress(RunData d) {
        int cur = (int) Math.floor(d.exactTrainX);
        if (cur > d.lastMaxDistanceX) {
            d.lastMaxDistanceX = cur;
            d.setDirty();
        }
    }

    public static int stationLevelFor(RunData d, int index) {
        if (d.stationPlan.length == 0) return 1;
        int planLevel = d.stationPlan[Math.floorMod(index, d.stationPlan.length)];
        return d.effectiveStationLevel(planLevel);
    }
}
