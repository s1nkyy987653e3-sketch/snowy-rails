package com.snowyrails.train;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.EngineStatePacket;
import com.snowyrails.network.StartCutscenePacket;
import com.snowyrails.registry.SRBlocks;
import com.snowyrails.registry.SRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.PacketDistributor;

/**
 * All engine rules in one place:
 *  - coal = 90 s, idling burns 0.35x,
 *  - wear +100 % per 720 s of movement, +0.25x while idling, extra from vandals,
 *  - fuel 0 or wear >= 100 stall the engine: the train stops and the lights go out,
 *  - restart = hold right click on the engine for 4 s while fuel > 0 and wear < 100,
 *  - iron ingot repairs 25 %,
 *  - the HIDDEN 30 s death timer: it is never shown to the player, only the lights fade.
 */
public final class EngineController {

    private EngineController() {}

    // ------------------------------------------------------------------ actions

    public static void setThrottle(ServerPlayer player, float value) {
        if (player == null) return;
        RunData d = RunData.get(player.serverLevel());
        if (!canReachControls(player, d)) return;
        setThrottle(player.serverLevel(), value);
    }

    public static void setBrake(ServerPlayer player, float value) {
        if (player == null) return;
        RunData d = RunData.get(player.serverLevel());
        if (!canReachControls(player, d)) return;
        setBrake(player.serverLevel(), value);
    }

    /** Entry point for both the real lever block and the virtual panel of the moving train. */
    public static void setThrottle(net.minecraft.world.level.Level level, float value) {
        RunData d = RunData.get(level);
        d.throttle = clamp01(value);
        if (d.throttle > 0.02F && !d.trainAssembled && level instanceof ServerLevel sl) {
            // opening the throttle is what turns the parked train into the contraption
            TrainManager.assemble(sl, d);
        }
        d.setDirty();
    }

    public static void setBrake(net.minecraft.world.level.Level level, float value) {
        RunData d = RunData.get(level);
        d.brake = clamp01(value);
        d.setDirty();
    }

    private static boolean canReachControls(ServerPlayer player, RunData d) {
        return d.trainAssembled ? d.isInsideTrain(player.getX(), player.getY(), player.getZ())
                : Math.abs(player.getX() - d.exactTrainX) < SRConfig.trainLength() + 4
                  && Math.abs(player.getZ() - SRConfig.trainZ()) < 6;
    }

    public static void action(ServerPlayer player, int action) {
        if (player == null) return;
        ServerLevel level = player.serverLevel();
        RunData d = RunData.get(level);
        switch (action) {
            case com.snowyrails.network.EngineActionPacket.FUEL -> tryFuel(player, d);
            case com.snowyrails.network.EngineActionPacket.REPAIR -> tryRepair(player, d);
            case com.snowyrails.network.EngineActionPacket.RESTART -> tryRestart(player, d);
            default -> { }
        }
    }

    private static void tryFuel(ServerPlayer player, RunData d) {
        if (d.engineRunning && d.fuelTicks > SRConfig.fuelTicksPerCoal() * 20) return;
        ItemStack hand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!hand.is(Items.COAL) && !hand.is(Items.CHARCOAL)) hand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (!hand.is(Items.COAL) && !hand.is(Items.CHARCOAL)) return;
        hand.shrink(1);
        d.fuelTicks += SRConfig.fuelTicksPerCoal();
        d.setDirty();
        player.serverLevel().playSound(null, player.blockPosition(), SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.6F, 0.8F);
        sendState(d, player.serverLevel());
    }

    private static void tryRepair(ServerPlayer player, RunData d) {
        if (d.wearPercent <= 0.0F) return;
        ItemStack hand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!hand.is(Items.IRON_INGOT)) hand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (!hand.is(Items.IRON_INGOT)) return;
        hand.shrink(1);
        d.wearPercent = (float) Math.max(0.0D, d.wearPercent - SRConfig.ironRepairPercent());
        d.setDirty();
        player.serverLevel().playSound(null, player.blockPosition(), SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.5F, 1.4F);
        sendState(d, player.serverLevel());
    }

    /** Holding right click for 4 s is tracked by the item/block; this is the actual restart. */
    public static boolean tryRestart(ServerPlayer player, RunData d) {
        if (d.engineRunning) return false;
        if (d.fuelTicks <= 0 || d.wearPercent >= 100.0F) {
            d.hiddenDeathTicks = Math.max(d.hiddenDeathTicks, 1);
            return false;
        }
        d.engineRunning = true;
        d.hiddenDeathTicks = 0;
        d.runLost = false;
        d.setDirty();
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 1.0F, 0.7F);
        sendState(d, level);
        return true;
    }

    // ------------------------------------------------------------------ tick

    public static void tick(ServerLevel level, RunData d) {
        boolean moving = Math.abs(d.velocityBps) > 0.05F;

        if (d.engineRunning) {
            // ---- fuel
            double burn = moving ? 1.0D : SRConfig.idleFuelMultiplier();
            d.fuelAccumulator += burn;
            if (d.fuelAccumulator >= 1.0D) {
                int units = (int) d.fuelAccumulator;
                d.fuelAccumulator -= units;
                d.fuelTicks = Math.max(0, d.fuelTicks - units);
            }
            // ---- wear
            double wear = moving ? SRConfig.wearPerSecondMoving() : SRConfig.wearPerSecondIdle();
            d.wearPercent = (float) Math.min(100.0D, d.wearPercent + wear / 20.0D);

            if (d.fuelTicks <= 0 || d.wearPercent >= 100.0F) {
                stall(level, d);
            }
            d.hiddenDeathTicks = 0;
        } else {
            // ---- the hidden timer: never shown, only the light dies
            d.hiddenDeathTicks++;
            if (d.hiddenDeathTicks >= SRConfig.hiddenDeathTicks() && !d.runLost) {
                fail(level, d);
            }
        }

        // emergency: engine off = lights off (handled by the block light states + particles)
        if (level.getGameTime() % 20L == 0L) {
            sendState(d, level);
        }
        d.setDirty();
    }

    private static void stall(ServerLevel level, RunData d) {
        d.engineRunning = false;
        d.velocityBps = 0.0F;
        d.throttle = 0.0F;
        d.setDirty();
        level.playSound(null, new BlockPos((int) d.exactTrainX, SRConfig.trainBaseY(), SRConfig.trainZ()),
                SRSounds.ENGINE_STALL.get(), SoundSource.BLOCKS, 1.0F, 0.9F);
        if (d.hiddenDeathTicks <= 0) d.hiddenDeathTicks = 1;   // starts the countdown silently
        updateEmergencyLights(level, d, false);
        sendState(d, level);
    }

    /** HP/engine rules lost: start the death cutscene for every player on the train. */
    private static void fail(ServerLevel level, RunData d) {
        d.runLost = true;
        d.engineRunning = false;
        d.velocityBps = 0.0F;
        d.setDirty();
        StartCutscenePacket pkt = new StartCutscenePacket(0, d.exactTrainX);
        for (ServerPlayer sp : level.players()) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), pkt);
        }
        level.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.translatable("snowyrails.msg.engine_silent"), false);
        com.snowyrails.cutscene.CutsceneManager.serverStartDeath(level, d);
    }

    public static void updateEmergencyLights(ServerLevel level, RunData d, boolean on) {
        // lamps inside the train are real blocks while parked; while assembled the renderer
        // already uses the ENGAGED state, this only flips the physical lamps of a parked train
        if (d.trainAssembled) return;
        int x0 = (int) d.exactTrainX;
        for (int x = x0; x < x0 + SRConfig.trainLength(); x++) {
            for (int y = SRConfig.trainBaseY(); y < SRConfig.trainBaseY() + 4; y++) {
                for (int z = SRConfig.trainZ() - 2; z <= SRConfig.trainZ() + 2; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState st = level.getBlockState(p);
                    if (st.is(Blocks.LANTERN) && st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.HANGING)) {
                        if (!on) level.setBlock(p, st.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false), Block.UPDATE_CLIENTS);
                        else if (st.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT))
                            level.setBlock(p, st.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true), Block.UPDATE_CLIENTS);
                    } else if (st.is(SRBlocks.GAUGE_PANEL.get())) {
                        // the gauge panel knows it has to go dark
                        level.setBlock(p, st, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    private static void sendState(RunData d, ServerLevel level) {
        EngineStatePacket p = new EngineStatePacket(d.fuelTicks, d.wearPercent, d.engineRunning, d.cargoHP);
        SRNetwork.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), p);
    }

    private static float clamp01(float f) {
        return Math.max(0.0F, Math.min(1.0F, f));
    }
}
