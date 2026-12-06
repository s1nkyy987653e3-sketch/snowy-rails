package com.snowyrails.block.entity;

import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The gauge pair. Purely visual: fuel and wear only ever reach the player through the
 * 3D dials, never through a HUD.
 *
 * The renderer entry point used by both the block entity renderer and the train contraption
 * renderer is {@code com.snowyrails.client.render.GaugePanelRenderer#renderDials(...)} so the same dials work while the
 * train is a single entity.
 */
public class GaugePanelBlockEntity extends BlockEntity {
    public float displayFuel = 0.0F;
    public float displayWear = 1.0F;
    private float targetFuel = 0.0F;
    private float targetWear = 1.0F;
    private boolean running = false;

    public GaugePanelBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.GAUGE_PANEL.get(), pos, state);
    }

    public void onTap(Level level, BlockPos pos, Player player) {
        RunData d = RunData.get(level);
        int capacity = Math.max(1, com.snowyrails.config.SRConfig.fuelTicksPerCoal() * 60);
        targetFuel = Math.min(1.0F, d.fuelTicks / (float) capacity);
        targetWear = Math.min(1.0F, d.wearPercent / 100.0F);
        running = d.engineRunning;
        setChanged();
        player.displayClientMessage(Component.translatable("snowyrails.gauge.readback"), true);
    }

    /** Client side easing of the needles, driven by the block entity renderer tick. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, GaugePanelBlockEntity be) {
        be.displayFuel += (be.targetFuel - be.displayFuel) * 0.12F;
        be.displayWear += (be.targetWear - be.displayWear) * 0.12F;
    }

    public float needleFuel() { return displayFuel; }
    public float needleWear() { return displayWear; }
    public boolean isRunning() { return running; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("displayFuel", targetFuel);
        tag.putFloat("displayWear", targetWear);
        tag.putBoolean("running", running);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        targetFuel = tag.getFloat("displayFuel");
        targetWear = tag.contains("displayWear") ? tag.getFloat("displayWear") : 1.0F;
        running = tag.getBoolean("running");
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag t = super.getUpdateTag();
        t.putFloat("displayFuel", targetFuel);
        t.putFloat("displayWear", targetWear);
        t.putBoolean("running", running);
        return t;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
