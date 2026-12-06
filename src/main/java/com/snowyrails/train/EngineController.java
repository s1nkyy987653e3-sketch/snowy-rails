package com.snowyrails.train;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.network.EngineStatePacket;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.StartCutscenePacket;
import com.snowyrails.registry.SRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.network.PacketDistributor;

/**
 * All engine rules in one place:
 *  - coal = 90 s, idling burns 0.35x (the fuel burn NEVER stops while parked),
 *  - wear +100 % per 720 s of movement, +0.25x while idling, extra from vandals,
 *  - fuel 0 or wear >= 100 stall the engine: the train stops and the light goes out,
 *  - restart = hold right click on the engine for 4 s while fuel > 0 and wear < 100,
 *  - iron ingot repairs 25 %,
 *  - the HIDDEN 30 s death timer: never shown to the player, only the lamps fade.
 */
public final class EngineController {

    private EngineController() {}

    // ------------------------------------------------------------------ levers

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
        // the panel sends +1 / -1 notches, the block sends an absolute 0..1 value
        if (value == 1.0F || value == -1.0F) {
            d.throttle = clamp01(d.throttle + value * 0.2F);
        } else {
            d.throttle = clamp01(value);
        }
        if (d.throttle > 0.02F && !d.trainAssembled && level instanceof ServerLevel sl) {
            // opening the throttle is what turns the parked train into the contraption
            if (!ValkyrienTrainEngine.available() || !ValkyrienTrainEngine.assemble(sl, d)) {
                TrainManager.assemble(sl, d);
            }
        }
        d.setDirty();
    }

    public static void setBrake(net.minecraft.world.level.Level level, float value) {
        RunData d = RunData.get(level);
        if (value == 1.0F || value == -1.0F) {
            d.brake = clamp01(d.brake + value * 0.25F);
        } else {
            d.brake = clamp01(value);
        }
        d.setDirty();
    }

    private static boolean canReachControls(ServerPlayer player, RunData d) {
        return d.trainAssembled ? d.isInsideTrain(player.getX(), player.getY(), player.getZ())
                : Math.abs(player.getX() - d.exactTrainX) < SRConfig.trainLength() + 4
                  && Math.abs(player.getZ() - SRConfig.trainZ()) < 6;
    }

    // ------------------------------------------------------------------ actions

    public static void action(ServerPlayer player, int action) {
        if (player == null) return;
        ServerLevel level = player.serverLevel();
        RunData d = RunData.get(level);
        switch (action) {
            case com.snowyrails.network.EngineActionPacket.FUEL -> tryFuel(player, d, level);
            case com.snowyrails.network.EngineActionPacket.REPAIR -> tryRepair(player, d, level);
            case com.snowyrails.network.EngineActionPacket.RESTART -> tryRestart(player, d, level);
            default -> { }
        }
    }

    private static void tryFuel(ServerPlayer player, RunData d, ServerLevel level) {
        ItemStack hand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!hand.is(Items.COAL) && !hand.is(Items.CHARCOAL)) hand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (!hand.is(Items.COAL) && !hand.is(Items.CHARCOAL)) return;
        hand.shrink(1);
        d.fuelTicks += SRConfig.fuelTicksPerCoal();
        d.setDirty();
        level.playSound(null, player.blockPosition(), SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.6F, 0.8F);
        sendState(d, level);
    }

    private static void tryRepair(ServerPlayer player, RunData d, ServerLevel level) {
        if (d.wearPercent <= 0.0F) return;
        ItemStack hand = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!hand.is(Items.IRON_INGOT)) hand = player.getItemInHand(InteractionHand.OFF_HAND);
        if (!hand.is(Items.IRON_INGOT)) return;
        hand.shrink(1);
        d.wearPercent = (float) Math.max(0.0D, d.wearPercent - SRConfig.ironRepairPercent());
        d.setDirty();
        level.playSound(null, player.blockPosition(), SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.5F, 1.4F);
        sendState(d, level);
    }

    /** The 4 s hold is tracked by the engine block entity; this is the actual restart. */
    public static boolean tryRestart(ServerPlayer player, RunData d, ServerLevel level) {
        if (d.engineRunning) return false;
        if (d.fuelTicks <= 0 || d.wearPercent >= 100.0F) return false;
        d.engineRunning = true;
        d.hiddenDeathTicks = 0;
        d.setDirty();
        level.playSound(null, player.blockPosition(), SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 1.0F, 0.7F);
        EmergencyLight.apply(level, d);
        sendState(d, level);
        return true;
    }

    /** Direct restart used by the virtual engine panel of the moving train. */
    public static boolean restartFromPanel(ServerLevel level, RunData d) {
        if (d.engineRunning || d.fuelTicks <= 0 || d.wearPercent >= 100.0F) return false;
        d.engineRunning = true;
        d.hiddenDeathTicks = 0;
        d.setDirty();
        level.playSound(null, new BlockPos((int) d.exactTrainX + 52, SRConfig.trainBaseY(), SRConfig.trainZ()),
                SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 1.0F, 0.7F);
        sendState(d, level);
        return true;
    }

    // ------------------------------------------------------------------ tick

    public static void tick(ServerLevel level, RunData d) {
        boolean moving = Math.abs(d.velocityBps) > 0.05F;
        boolean lightDirty = false;

        if (d.engineRunning) {
            // ---- fuel: burns always, 0.35x while standing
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
                lightDirty = true;
            }
            d.hiddenDeathTicks = 0;
        } else {
            // ---- the hidden timer: never shown, only the light dies
            d.hiddenDeathTicks++;
            if (d.hiddenDeathTicks == 1) lightDirty = true;
            if (d.hiddenDeathTicks >= SRConfig.hiddenDeathTicks() && !d.runLost) {
                fail(level, d);
            }
        }

        if (lightDirty) EmergencyLight.apply(level, d);
        if (level.getGameTime() % 20L == 0L) sendState(d, level);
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
        EmergencyLight.apply(level, d);
        sendState(d, level);
    }

    /** The run is lost (engine timer or AURORA destroyed): start the death cutscene. */
    public static void fail(ServerLevel level, RunData d) {
        if (d.runLost) return;
        d.runLost = true;
        d.engineRunning = false;
        d.velocityBps = 0.0F;
        d.throttle = 0.0F;
        d.setDirty();
        EmergencyLight.apply(level, d);
        for (ServerPlayer sp : level.players()) {
            SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new StartCutscenePacket(0, d.exactTrainX));
        }
        com.snowyrails.cutscene.CutsceneManager.serverStartDeath(level, d);
    }

    private static void sendState(RunData d, ServerLevel level) {
        EngineStatePacket p = new EngineStatePacket(d.fuelTicks, d.wearPercent, d.engineRunning, d.cargoHP);
        SRNetwork.CHANNEL.send(PacketDistributor.DIMENSION.with(level::dimension), p);
    }

    private static float clamp01(float f) {
        return Math.max(0.0F, Math.min(1.0F, f));
    }
}
