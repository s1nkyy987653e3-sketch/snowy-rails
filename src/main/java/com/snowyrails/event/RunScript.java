package com.snowyrails.event;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.worldgen.DepotBuilder;
import com.snowyrails.worldgen.StationPlan;
import com.snowyrails.worldgen.StationSector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Turns the station plan into the actual ending of the run:
 * the last two plan entries are the YETI arena and the DEPOT.
 */
public final class RunScript {
    private RunScript() {}

    public static void tick(ServerLevel level, RunData d) {
        // depot is built as soon as the player gets close to the end of the plain
        int depotX = DepotBuilder.depotX(d);
        if (Math.abs(d.exactTrainX - depotX) < 400) {
            DepotBuilder.ensureBuilt(level, d);
        }

        // yeti arena
        int yetiIndex = -1;
        for (int i = 0; i < d.stationPlan.length; i++) {
            if (d.stationPlan[i] == StationPlan.YETI) {
                yetiIndex = i;
                break;
            }
        }
        if (yetiIndex >= 0 && !d.yetiSpawned && !d.yetiDead) {
            int yetiX = StationSector.stationX(yetiIndex);
            if (Math.abs(d.exactTrainX - yetiX) < 220) {
                com.snowyrails.entity.YetiEntity yeti = com.snowyrails.entity.YetiEntity.spawnAt(level,
                        new net.minecraft.core.BlockPos(yetiX + 24, SRConfig.plainY() + 3, SRConfig.trainZ()));
                if (yeti != null) {
                    d.yetiSpawned = true;
                    d.setDirty();
                    level.getServer().getPlayerList().broadcastSystemMessage(
                            net.minecraft.network.chat.Component.translatable("snowyrails.msg.yeti"), false);
                }
            }
        }

        // the depot only opens after the yeti; entering it triggers the win cutscene
        if (d.yetiDead && !d.depotReached && Math.abs(d.exactTrainX - depotX) < 40) {
            d.depotReached = true;
            d.setDirty();
            for (ServerPlayer sp : level.players()) {
                if (d.isInsideTrain(sp.getX(), sp.getY(), sp.getZ())
                        || Math.abs(sp.getX() - d.exactTrainX) < SRConfig.trainLength() + 8) {
                    com.snowyrails.cutscene.CutsceneManager.serverStartWin(level, d, sp);
                }
            }
        }
    }
}
