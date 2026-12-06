package com.snowyrails.block.entity;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRBlockEntities;
import com.snowyrails.registry.SRParticles;
import com.snowyrails.registry.SRSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * HEART OF WARMTH "AURORA": 100 HP termocore. Blue pulse, steam, a brass hum.
 * Vandals hit it for 8 HP per strike; at 0 the run is lost instantly.
 */
public class CargoBlockEntity extends BlockEntity {
    private int pulseTick = 0;

    public CargoBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.CARGO.get(), pos, state);
    }

    public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, CargoBlockEntity be) {
        RunData d = RunData.get(level);
        be.pulseTick++;
        if (be.pulseTick % 5 == 0) {
            level.sendParticles(SRParticles.AURORA_GLOW.get(), pos.getX() + 1.0, pos.getY() + 1.2, pos.getZ() + 1.0,
                    2, 0.6, 0.5, 0.6, 0.02);
        }
        if (be.pulseTick % 9 == 0) {
            level.sendParticles(SRParticles.STEAM.get(), pos.getX() + 1.0, pos.getY() + 2.05, pos.getZ() + 1.0,
                    1, 0.55, 0.05, 0.55, 0.01);
        }
        if (be.pulseTick % 100 == 0) {
            level.playSound(null, pos, SRSounds.CARGO_PULSE.get(), SoundSource.BLOCKS, 0.55F, 0.8F);
        }
    }

    public static void pulse(Level level, RunData d) {
        if (level instanceof ServerLevel sl) {
            sl.playSound(null, BlockPos.containing(d.exactTrainX + 20, SRConfig.trainBaseY(), SRConfig.trainZ()),
                    SRSounds.CARGO_PULSE.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        }
    }

    /** Damage from vandals; returns the remaining HP. */
    public static int hit(ServerLevel level, BlockPos pos, int damage) {
        RunData d = RunData.get(level);
        d.cargoHP = Math.max(0, d.cargoHP - damage);
        d.setDirty();
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.8F, 0.6F);
        if (d.cargoHP <= 0 && !d.runLost) {
            d.runLost = true;
            d.setDirty();
            for (ServerPlayer sp : level.players()) {
                com.snowyrails.network.SRNetwork.CHANNEL.send(
                        net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> sp),
                        new com.snowyrails.network.StartCutscenePacket(0, d.exactTrainX));
            }
            com.snowyrails.cutscene.CutsceneManager.serverStartDeath(level, d);
        }
        return d.cargoHP;
    }

    public void clientTickPulse() {
        pulseTick++;
    }

    public float pulse(float partialTick) {
        return (float) ((Math.sin((pulseTick + partialTick) * 0.08D) + 1.0D) * 0.5D);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("pulse", pulseTick);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        pulseTick = tag.getInt("pulse");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = super.getUpdateTag();
        t.putInt("pulse", pulseTick);
        return t;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
