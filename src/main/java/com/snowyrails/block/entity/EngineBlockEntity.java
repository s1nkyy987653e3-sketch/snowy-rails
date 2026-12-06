package com.snowyrails.block.entity;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRBlockEntities;
import com.snowyrails.registry.SRParticles;
import com.snowyrails.registry.SRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Server sided engine brain. Holds the 4 second restart hold (a click never restarts
 * instantly) and pumps the steam of the exhaust.
 */
public class EngineBlockEntity extends BlockEntity {
    private int restartProgress = 0;
    private int tickCounter = 0;
    /** tick of the last right click, used to require a real 4 s HOLD (vanilla repeats use every 4 ticks) */
    private int lastUseTick = -100;

    public EngineBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.ENGINE.get(), pos, state);
    }

    /**
     * Holding right click on the engine. Vanilla repeats {@code use} every 4 ticks while the
     * button is held, so a gap of more than 6 ticks means the player let go and the hold
     * restarts from zero.
     */
    public void beginRestart(Level level, BlockPos pos, Player player) {
        RunData d = RunData.get(level);
        if (d.engineRunning) return;
        boolean holding = tickCounter - lastUseTick <= 6;
        lastUseTick = tickCounter;
        restartProgress = holding ? restartProgress + 4 : 4;
        if (restartProgress == 4) {
            level.playSound(null, pos, SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.4F, 1.6F);
        }
    }

    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        RunData d = RunData.get(level);
        tickCounter++;
        // a hold that is not refreshed decays
        if (restartProgress > 0 && tickCounter - lastUseTick > 6) {
            restartProgress = Math.max(0, restartProgress - 2);
        }
        if (restartProgress > 0) {
            if (restartProgress % 10 < 4) {
                level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
                        3, 0.15, 0.1, 0.15, 0.01);
            }
            if (restartProgress >= SRConfig.restartHoldTicks()) {
                restartProgress = 0;
                if (d.fuelTicks > 0 && d.wearPercent < 100.0F) {
                    d.engineRunning = true;
                    d.hiddenDeathTicks = 0;
                    d.setDirty();
                    level.playSound(null, pos, SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 1.0F, 0.7F);
                }
            }
        }
        if (d.engineRunning && tickCounter % 4 == 0) {
            level.sendParticles(SRParticles.STEAM.get(), pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5,
                    2, 0.2, 0.05, 0.2, 0.01);
        }
    }

    /** Client side steam, called from the block entity renderer. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, EngineBlockEntity be) {
        if (level.random.nextInt(3) == 0) {
            level.addParticle(SRParticles.STEAM.get(), pos.getX() + 0.5 + level.random.nextGaussian() * 0.15,
                    pos.getY() + 1.25, pos.getZ() + 0.5 + level.random.nextGaussian() * 0.15, 0, 0.03, 0);
        }
    }

    public float restartProgress01() {
        return Mth.clamp(restartProgress / (float) SRConfig.restartHoldTicks(), 0.0F, 1.0F);
    }
}
