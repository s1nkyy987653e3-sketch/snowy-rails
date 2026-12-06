package com.snowyrails.cutscene;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.StartCutscenePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;
import java.util.Random;

/**
 * Two scripted sequences. The camera is only ever moved on the CLIENT through the
 * ViewportEvent camera, never with connection.teleport(); the server only broadcasts
 * the start and the narration lines.
 *
 * DEATH (15-20 s): camera above the stalled train, the light fades, snow thickens, the cat
 *   on the sofa, fade to black, then one of the eight narrator lines (chosen with
 *   {@code runSeedOffset}).
 * WIN: camera flies through the depot, survivors carry AURORA, the cat jumps to the light,
 *   the final line, credits.
 */
public final class CutsceneManager {
    public static final int ID_DEATH = 0;
    public static final int ID_WIN = 1;

    /** 8 narrator lines for the death scene, in order, indexed by the run offset. */
    public static final String[] DEATH_LINES = {
            "snowyrails.cutscene.death.1",
            "snowyrails.cutscene.death.2",
            "snowyrails.cutscene.death.3",
            "snowyrails.cutscene.death.4",
            "snowyrails.cutscene.death.5",
            "snowyrails.cutscene.death.6",
            "snowyrails.cutscene.death.7",
            "snowyrails.cutscene.death.8"
    };
    public static final String WIN_LINE = "snowyrails.cutscene.win.line";

    /** spline waypoints of the death camera, relative to the train X */
    public static final List<Vec3> DEATH_CAM = List.of(
            new Vec3(-10, 12, 14),
            new Vec3(4, 9, 10),
            new Vec3(24, 6, 6),
            new Vec3(41, 4.5, 3.2),
            new Vec3(52, 6, 9)
    );
    public static final List<Vec3> WIN_CAM = List.of(
            new Vec3(-14, 8, 6),
            new Vec3(0, 10, -8),
            new Vec3(22, 7, -14),
            new Vec3(44, 5, -6),
            new Vec3(64, 4, 8)
    );

    private CutsceneManager() {}

    // ------------------------------------------------------------------ server

    /** client entry point (called from StartCutscenePacket) */
    public static void start(int id, double trainX) {
        ClientCutsceneState.id = id;
        ClientCutsceneState.ticks = 0;
        ClientCutsceneState.trainX = trainX;
        ClientCutsceneState.duration = id == ID_DEATH ? SRConfig.deathCutsceneTicks() : SRConfig.winCutsceneTicks();
        ClientCutsceneState.letterbox = true;
        ClientCutsceneState.fade = 0.0D;
        ClientCutsceneState.subtitleKey = "";
        ClientCutsceneState.creditsKey = "";
    }

    public static void serverStartDeath(ServerLevel level, RunData d) {
        if (d.cutscenePlaying) return;
        d.cutscenePlaying = true;
        d.deaths++;
        d.setDirty();
        int lineIndex = Math.floorMod(d.runSeedOffset + d.deaths - 1, DEATH_LINES.length);
        StartCutscenePacket p = new StartCutscenePacket(ID_DEATH, d.exactTrainX);
        // the whole level goes dark for everyone (not only the overworld players):
        // the snowstorm hides the sun and the lamps of the train die with the engine
        level.setWeatherParameters(0, 6000, true, true);
        for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), p);
            sp.playNotifySound(com.snowyrails.registry.SRSounds.CUTSCENE_DEATH.get(), SoundSource.MASTER, 1.0F, 1.0F);
            sp.sendSystemMessage(Component.translatable(DEATH_LINES[lineIndex]));
        }
        for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            com.snowyrails.network.SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new com.snowyrails.network.SubtitlePacket(DEATH_LINES[lineIndex], 60));
        }
    }

    public static void serverStartWin(ServerLevel level, RunData d, ServerPlayer player) {
        if (d.winCutscenePlayed) return;
        d.winCutscenePlayed = true;
        d.setDirty();
        StartCutscenePacket p = new StartCutscenePacket(ID_WIN, d.exactTrainX);
        for (ServerPlayer sp : level.players()) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), p);
            sp.playNotifySound(com.snowyrails.registry.SRSounds.CUTSCENE_WIN.get(), SoundSource.MASTER, 1.0F, 1.0F);
        }
        // the survivors carry AURORA inside the depot: the narration is a subtitle, and the
        // weather clears for the first time in the whole run
        level.setWeatherParameters(6000, 0, false, false);
        for (ServerPlayer sp : level.getServer().getPlayerList().getPlayers()) {
            com.snowyrails.network.SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new com.snowyrails.network.SubtitlePacket(WIN_LINE, 80));
        }
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable(WIN_LINE), false);
    }

    /**
     * Client finished its timeline (the client tick sends {@link com.snowyrails.network.CutsceneDonePacket}).
     * The server then closes the run: credits for the win, a fresh reset for the death.
     */
    public static void serverFinish(int id) {
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        RunData d = RunData.get(server);
        d.cutscenePlaying = false;
        d.setDirty();
        if (id == ID_DEATH) {
            server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, server);
            d.runLost = false;
            d.engineRunning = false;
            d.fuelTicks = 0;
            d.hiddenDeathTicks = 0;
            d.velocityBps = 0.0F;
            d.throttle = 0.0F;
            d.brake = 0.0F;
            d.runSeedOffset++;
            d.stationPlan = com.snowyrails.worldgen.StationPlan.buildDefaultPlan(d.worldSeed, d.runSeedOffset);
            d.stationFlags = 0L;
            d.stationRaided = 0L;
            d.stationsVisited = 0;
            d.cargoHP = SRConfig.cargoMaxHp();
            d.yetiDead = false;
            d.yetiSpawned = false;
            d.depotReached = false;
            d.setDirty();
            com.snowyrails.worldgen.ResetManager.requestReset(server);
            for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
                sp.sendSystemMessage(Component.translatable("snowyrails.cutscene.death.again"));
            }
        } else {
            server.getPlayerList().broadcastSystemMessage(Component.translatable("snowyrails.cutscene.win.credits"), false);
        }
    }

    public static String pickLine(int runSeedOffset, int deaths) {
        Random r = new Random(runSeedOffset * 31L + deaths);
        return DEATH_LINES[r.nextInt(DEATH_LINES.length)];
    }
}
