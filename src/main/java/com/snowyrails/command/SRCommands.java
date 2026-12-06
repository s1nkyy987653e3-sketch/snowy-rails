package com.snowyrails.command;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.train.TrainManager;
import com.snowyrails.worldgen.DepotBuilder;
import com.snowyrails.worldgen.ResetManager;
import com.snowyrails.worldgen.StructurePopulator;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

/** /snowyrails status|assemble|disassemble|reset|lost|win|fuel */
public final class SRCommands {
    private SRCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("snowyrails")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("start").executes(ctx -> {
                    // works in ANY world type: stamps the track, builds the train if needed and
                    // puts the player on the platform right behind it
                    ServerLevel level = ctx.getSource().getLevel();
                    RunData d = RunData.get(level);
                    int x0 = SRConfig.trainStartX();
                    StructurePopulator.restoreTrack(level, x0 - 24, x0 + SRConfig.trainLength() + 24);
                    if (!d.trainPlacedInWorld) {
                        ResetManager.placeFirstTrainIfNeeded(level);
                    } else {
                        com.snowyrails.train.TrainBuilder.buildTrain(level, d, x0);
                        d.exactTrainX = x0 + 1;
                        d.trainOrigin = new net.minecraft.core.BlockPos(x0 + 1, SRConfig.trainBaseY(), SRConfig.trainZ());
                        d.setDirty();
                    }
                    var sp = ctx.getSource().getPlayerOrException();
                    sp.teleportTo(x0 - 10 + 0.5D, SRConfig.trainBaseY() + 1.0D, SRConfig.trainZ() + 0.5D);
                    ctx.getSource().sendSuccess(() -> Component.translatable("snowyrails.msg.start_here"), false);
                    return 1;
                }))
                .then(Commands.literal("status").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal(String.format(
                            "x=%.2f v=%.2f assembled=%s fuel=%d wear=%.1f running=%s cargo=%d/%d stations=%d yeti=%s T=%d/%d/%d hidden=%d",
                            d.exactTrainX, d.velocityBps, d.trainAssembled, d.fuelTicks, d.wearPercent, d.engineRunning,
                            d.cargoHP, SRConfig.cargoMaxHp(), d.stationsVisited, d.yetiDead, d.hasT1 ? 1 : 0,
                            d.hasT2 ? 1 : 0, d.hasT3 ? 1 : 0, d.hiddenDeathTicks)), false);
                    return 1;
                }))
                .then(Commands.literal("assemble").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    TrainManager.assemble((ServerLevel) ctx.getSource().getLevel(), d);
                    return 1;
                }))
                .then(Commands.literal("disassemble").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    TrainManager.disassemble((ServerLevel) ctx.getSource().getLevel(), d);
                    return 1;
                }))
                .then(Commands.literal("fuel").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    d.fuelTicks += SRConfig.fuelTicksPerCoal() * 10;
                    d.engineRunning = true;
                    d.hiddenDeathTicks = 0;
                    d.setDirty();
                    return 1;
                }))
                .then(Commands.literal("repair").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    d.wearPercent = 0.0F;
                    d.setDirty();
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ResetManager.requestReset(ctx.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("lost").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    d.hiddenDeathTicks = SRConfig.hiddenDeathTicks();
                    d.engineRunning = false;
                    d.setDirty();
                    return 1;
                }))
                .then(Commands.literal("yeti").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    d.yetiSpawned = true;
                    com.snowyrails.entity.YetiEntity.spawnAt((ServerLevel) ctx.getSource().getLevel(),
                            net.minecraft.core.BlockPos.containing(d.exactTrainX + 20, SRConfig.plainY() + 3, SRConfig.trainZ()));
                    return 1;
                }))
                .then(Commands.literal("win").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    d.yetiDead = true;
                    d.setDirty();
                    DepotBuilder.openDepot((ServerLevel) ctx.getSource().getLevel(), d);
                    com.snowyrails.cutscene.CutsceneManager.serverStartWin((ServerLevel) ctx.getSource().getLevel(), d,
                            ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("stall").executes(ctx -> {
                    RunData d = RunData.get(ctx.getSource().getLevel());
                    d.fuelTicks = 0;
                    d.engineRunning = false;
                    d.setDirty();
                    return 1;
                }))
        );
    }
}
