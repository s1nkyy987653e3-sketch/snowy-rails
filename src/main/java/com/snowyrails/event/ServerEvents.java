package com.snowyrails.event;

import com.snowyrails.SnowyRails;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.data.RunDataManager;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.TrainBlocksPacket;
import com.snowyrails.network.TrainStatePacket;
import com.snowyrails.train.EngineController;
import com.snowyrails.train.TrainManager;
import com.snowyrails.worldgen.ResetManager;
import com.snowyrails.worldgen.StationDecor;
import com.snowyrails.worldgen.StationSector;
import com.snowyrails.worldgen.StructurePopulator;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

/**
 * All server side glue: one place that owns the tick order
 * (train -> engine -> cold -> stations -> reset) and the world bootstrapping.
 */
public class ServerEvents {
    private static int packetTimer = 0;

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        MinecraftServer server = event.getServer();
        ResetManager.onWorldStart(server);
        ServerLevel overworld = server.overworld();
        RunData d = RunData.get(overworld);
        StationSector.refresh(d.worldSeed, d.runSeedOffset, d.stationPlan);
        SnowyRails.LOG.info("Snowy Rails run started (seed offset {})", d.runSeedOffset);
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        ServerLevel overworld = event.getServer().overworld();
        // survival by default, spawn in the lobby behind the parked train
        MinecraftServer srv = event.getServer();
        srv.setDefaultGameType(net.minecraft.world.level.GameType.SURVIVAL);
        srv.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY)
                .set(true, srv);
        overworld.setDefaultSpawnPos(new net.minecraft.core.BlockPos(
                SRConfig.trainStartX() - 12, SRConfig.plainY() + 3, SRConfig.trainZ()), 0.0F);
        ResetManager.placeFirstTrainIfNeeded(overworld);
        RunData d = RunData.get(overworld);
        // ensure the cat exists even after a reload
        if (com.snowyrails.entity.BlackCatEntity.findTrainCat(overworld) == null) {
            com.snowyrails.entity.BlackCatEntity.spawnAtSofa(overworld, d);
        }
    }

    @SubscribeEvent
    public void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel sl && sl.dimension() == Level.OVERWORLD) {
            RunData d = RunDataManager.bootstrap(sl);
            StationSector.refresh(d.worldSeed, d.runSeedOffset, d.stationPlan);
            StationDecor.publish(d.clothingTier(), d.runSeedOffset);
            levelCache = sl;
        }
    }

    private static ServerLevel levelCache;

    @SubscribeEvent
    public void onServerTick(final ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server == null) return;
        ServerLevel level = server.overworld();
        RunData d = RunData.get(level);
        if (!d.trainPlacedInWorld) return;

        // ---- 1) kinematics + assembly/disassembly (Mode B takes over when VS2 is present)
        if (!com.snowyrails.train.ValkyrienTrainEngine.available()) TrainManager.tick(level);
        // ---- 2) engine, fuel, wear, hidden timer
        EngineController.tick(level, d);
        // ---- 3) cold for every player
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (sp.level() == level) com.snowyrails.cold.ColdSystem.tick(level, sp);
        }
        // ---- 4) stations, loot and raiders near the train
        StructurePopulator.tick(level, d);
        // ---- 5) run script: yeti arena, depot, reset slices
        com.snowyrails.event.RunScript.tick(level, d);
        // ---- 6) optional VS2 drive (60 Hz physics callback, no-op without the mod)
        com.snowyrails.train.ValkyrienTrainEngine.physTick(level, d.exactTrainX);

        // ---- 7) the AURORA panel/engine restart of a moving train was validated by TrainInteraction
        ResetManager.tick(level);

        // ---- network: 20 Hz train state, plus the initial snapshot for late joiners
        packetTimer++;
        if (packetTimer % 1 == 0) {
            TrainStatePacket p = new TrainStatePacket(d.exactTrainX, d.velocityBps, d.trainAssembled);
            SRNetwork.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), p);
        }
        if (packetTimer % 100 == 0) {
            RunDataManager.trackProgress(d);
        }
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        ServerLevel level = sp.serverLevel();
        RunData d = RunData.get(level);
        SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new TrainStatePacket(d.exactTrainX, d.velocityBps, d.trainAssembled));
        var snap = com.snowyrails.data.TrainSnapshotStore.get(d);
        if (snap != null) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new TrainBlocksPacket(d.entityUUID, snap));
        }
        SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new com.snowyrails.network.EngineStatePacket(d.fuelTicks, d.wearPercent, d.engineRunning, d.cargoHP));
        SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new com.snowyrails.network.ColdPacket(1.0F, d.clothingTier(), false));
        com.snowyrails.cold.ColdSystem.state(sp);

        // ---- entry point: a fresh run hands out the waybill, basic clothes and coal,
        //      so the player is never dropped into the blizzard empty handed
        giveStarterKit(sp);
    }

    private static void giveStarterKit(ServerPlayer sp) {
        if (sp.getPersistentData().getBoolean("snowyrails_startkit")) return;
        sp.getPersistentData().putBoolean("snowyrails_startkit", true);
        var inv = sp.getInventory();
        ItemStack[] kit = {
                new ItemStack(com.snowyrails.registry.SRItems.GUIDE.get()),
                new ItemStack(com.snowyrails.registry.SRItems.CLOTH_T1_HELMET.get()),
                new ItemStack(com.snowyrails.registry.SRItems.CLOTH_T1_CHEST.get()),
                new ItemStack(com.snowyrails.registry.SRItems.CLOTH_T1_LEGS.get()),
                new ItemStack(com.snowyrails.registry.SRItems.CLOTH_T1_BOOTS.get()),
                new ItemStack(net.minecraft.world.item.Items.COAL, 8),
                new ItemStack(com.snowyrails.registry.SRItems.CANNED_BEEF.get(), 2)
        };
        for (ItemStack stack : kit) {
            if (!inv.add(stack)) sp.drop(stack, false);
        }
        sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("snowyrails.msg.start"), false);
        // a short title card: the run starts the moment the player can see the train
        SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new com.snowyrails.network.TitlePacket("snowyrails.title.start", "snowyrails.subtitle.start"));
    }

    @SubscribeEvent
    public void onPlayerLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            com.snowyrails.cold.ColdSystem.removePlayer(sp.getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer oldP && event.getEntity() instanceof ServerPlayer newP) {
            com.snowyrails.cold.ColdSystem.onPlayerClone(oldP, newP);
        }
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel sl
                && event.getEntity() instanceof com.snowyrails.train.TrainContraptionEntity) {
            sl.increaseMaxEntityRadius(SRConfig.entityRadius());
        }
    }

    /** Re-publishes the plan/tier to the chunk generator (called when a station is furnished). */
    public static void refreshGeneratorSnapshot(ServerLevel level, RunData d) {
        StationSector.refresh(d.worldSeed, d.runSeedOffset, d.stationPlan);
        StationDecor.publish(d.clothingTier(), d.runSeedOffset);
    }
}
