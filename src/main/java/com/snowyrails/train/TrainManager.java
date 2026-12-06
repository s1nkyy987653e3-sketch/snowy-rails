package com.snowyrails.train;

import com.snowyrails.SnowyRails;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.TrainBlocksPacket;
import com.snowyrails.registry.SRBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Server side owner of the train:
 *  - assemble: blocks -> snapshot -> contraption entity (riders and the cat are re-seated BEFORE the blocks vanish),
 *  - tick: kinematic integration (max 12 b/s, 0.5 b/s^2) plus the player carry,
 *  - disassemble: 8 stop ticks, snap to the rounded X, restore blocks with BlockEntity data.
 *
 * The train is NEVER moved by writing blocks every tick.
 */
public final class TrainManager {
    public static final String TRAIN_ENTITY_TAG = "SnowyRailsTrain";

    private TrainManager() {}

    // ==================================================================== kinematics

    public static void tick(ServerLevel level) {
        RunData d = RunData.get(level);
        if (!d.trainPlacedInWorld) return;
        d.tickCounter++;

        // ---- "distance travelled" for loot / raiders / gating is bookkept right here,
        // so it is current even if the once-per-second server task has not run yet
        int mile = (int) Math.floor(d.exactTrainX);
        if (mile > d.lastMaxDistanceX) d.lastMaxDistanceX = mile;

        double max = SRConfig.maxSpeed();
        double accel = SRConfig.accel();

        // ---- the engine rules the throttle: no fuel or dead engine = no motion
        boolean engineOk = d.engineRunning && d.fuelTicks > 0 && d.wearPercent < 100.0F;
        float targetThrottle = engineOk ? Mth(d.throttle) : 0.0F;

        if (targetThrottle > 0.0F && d.brake <= 0.0F) {
            d.velocityBps = (float) Math.min(max, d.velocityBps + accel * targetThrottle / 20.0D);
        }
        if (d.brake > 0.0F) {
            d.velocityBps = (float) Math.max(0.0D, d.velocityBps - accel * Math.max(0.35D, d.brake) / 20.0D);
        }
        if (targetThrottle <= 0.0F && d.brake <= 0.0F) {
            // coasting: the plain is icy but it is a train, it holds its speed in the simulation
            // unless the yeti stop field or the interlock kills it
            if (!engineOk) d.velocityBps = (float) Math.max(0.0D, d.velocityBps - accel / 20.0D);
        }

        // ---- yeti stop field
        if (!d.yetiDead && d.yetiSpawned) {
            double yetiX = getYetiX(level);
            if (!Double.isNaN(yetiX) && Math.abs(yetiX - d.exactTrainX) <= SRConfig.yetiStopFieldRadius()) {
                d.velocityBps = (float) Math.max(0.0D, d.velocityBps - accel * 2.0D / 20.0D);
                d.throttle = Math.min(d.throttle, 0.05F);
            }
        }

        // ---- integrate
        double prevX = d.exactTrainX;
        d.exactTrainX += d.velocityBps / 20.0D;
        double dx = d.exactTrainX - prevX;

        TrainContraptionEntity ent = getEntity(level, d);
        if (ent == null && d.trainAssembled) {
            // entity got unloaded / killed: rebuild from the snapshot, the run must not break
            ent = respawnEntity(level, d);
        }
        if (ent != null) {
            ent.applyServerState(d.exactTrainX, d.velocityBps);
            carryRidersAndPlayers(level, d, ent, dx);
        }

        // ---- disassembly countdown
        if (Math.abs(d.velocityBps) < 0.001F) {
            d.velocityBps = 0.0F;
            d.stopHoldTicks++;
            if (d.stopHoldTicks >= SRConfig.stopHoldTicks() && d.trainAssembled) {
                disassemble(level, d);
                d.stopHoldTicks = 0;
            }
        } else {
            d.stopHoldTicks = 0;
        }

        d.setDirty();
    }

    private static float Mth(float f) {
        return Math.max(0.0F, Math.min(1.0F, f));
    }

    /** X coordinate of the living yeti (NaN when it is not loaded). */
    private static double getYetiX(ServerLevel level) {
        for (Entity e : level.getEntities().getAll()) {
            if (e instanceof com.snowyrails.entity.YetiEntity yeti && yeti.isAlive()) {
                return yeti.getX();
            }
        }
        return Double.NaN;
    }

    // ==================================================================== assembly

    public static boolean assemble(ServerLevel level, RunData d) {
        if (d.trainAssembled) return true;
        int originX = (int) Math.round(d.exactTrainX);
        BlockPos origin = new BlockPos(originX, d.trainOrigin.getY(), d.trainOrigin.getZ());

        ListTag blocks = new ListTag();
        TrainSnapshot snap = new TrainSnapshot(SRConfig.trainLength(), 0);
        List<BlockPos> occupied = new ArrayList<>();
        Set<Long> filled = new HashSet<>();

        for (int lx = 0; lx < SRConfig.trainLength(); lx++) {
            for (int ly = 0; ly < 5; ly++) {
                for (int lz = -1; lz <= 1; lz++) {     // hull is 3 wide: z -1..+1
                    BlockPos p = origin.offset(lx, ly, lz);
                    LevelChunk chunk = level.getChunk(p.getX() >> 4, p.getZ() >> 4);
                    BlockState st = chunk.getBlockState(p);
                    if (st.isAir()) continue;
                    BlockEntity be = chunk.getBlockEntity(p, LevelChunk.EntityCreationType.CHECK);
                    CompoundTag beTag = null;
                    if (be != null) {
                        beTag = be.saveWithFullMetadata();
                        // keep "id": BlockEntity#load needs it to rebuild the ticker / valid state
                        beTag.remove("x");
                        beTag.remove("y");
                        beTag.remove("z");
                    } else if (st.getBlock() == SRBlocks.GAUGE_PANEL.get() || st.getBlock() == SRBlocks.LEVERS.get()
                            || st.getBlock() == SRBlocks.SOFA.get() || st.getBlock() == SRBlocks.KITCHEN.get()
                            || st.getBlock() == SRBlocks.BED_BLOCK.get()) {
                        // interactive blocks without a live block entity still need their static model
                        beTag = new CompoundTag();
                    }
                    CompoundTag cell = new CompoundTag();
                    cell.putInt("x", lx);
                    cell.putInt("y", ly);
                    cell.putInt("z", lz);
                    cell.put("state", NbtUtils.writeBlockState(st));
                    if (beTag != null) cell.put("be", beTag);
                    blocks.add(cell);
                    snap.entries.add(new TrainSnapshot.Entry(lx, ly, lz, st, beTag));
                    occupied.add(p);
                    filled.add(p.asLong());
                }
            }
        }
        d.savedTrainBlocks = blocks;
        d.trainOrigin = origin;
        d.trainAssembled = true;

        // 1) spawn the entity FIRST, then move everybody, and only then delete the blocks
        TrainContraptionEntity ent = respawnEntity(level, d);
        if (ent != null) {
            ent.setSnapshot(snap);
            com.snowyrails.data.TrainSnapshotStore.save(d, snap);
        }

        // 2) re-seat the players and the cat: they must not fall when the floor disappears
        Set<UUID> alreadyRiding = new HashSet<>();
        for (Entity rider : getEntity(level, d) != null ? new ArrayList<>(getEntity(level, d).getPassengers()) : List.<Entity>of()) {
            alreadyRiding.add(rider.getUUID());
        }
        com.snowyrails.entity.BlackCatEntity cat = com.snowyrails.entity.BlackCatEntity.findTrainCat(level);
        for (ServerPlayer sp : level.players()) {
            if (d.isInsideTrain(sp.getX(), sp.getY(), sp.getZ()) && !alreadyRiding.contains(sp.getUUID())) {
                sp.startRiding(getEntity(level, d), true);
            }
        }
        if (cat != null && !alreadyRiding.contains(cat.getUUID())) {
            cat.startRiding(getEntity(level, d), true);
            cat.setSitting(true);
        }

        // 3) clear the real blocks
        for (BlockPos p : occupied) {
            clearBlock(level, p);
        }
        TrainContraptionEntity sent = getEntity(level, d);
        if (sent != null) {
            for (ServerPlayer sp : level.players()) {
                SRNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                        new TrainBlocksPacket(d.entityUUID, TrainSnapshotStore.get(d)));
            }
        }
        d.setDirty();
        SnowyRails.LOG.debug("Train assembled at x={} blocks={}", originX, occupied.size());
        return true;
    }

    private static void clearBlock(ServerLevel level, BlockPos p) {
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof Clearable clearable) clearable.clearContent();
        level.removeBlockEntity(p);
        level.setBlock(p, Blocks.AIR.defaultBlockState(),
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
    }

    public static TrainContraptionEntity respawnEntity(ServerLevel level, RunData d) {
        if (d.entityUUID != null) {
            Entity old = level.getEntities().get(d.entityUUID);
            if (old instanceof TrainContraptionEntity tce) {
                tce.setPos(d.exactTrainX, d.trainOrigin.getY(), d.trainOrigin.getZ());
                return tce;
            }
        }
        TrainContraptionEntity ent = new TrainContraptionEntity(level, d.exactTrainX,
                d.trainOrigin.getY(), d.trainOrigin.getZ(), SRConfig.trainLength());
        TrainSnapshot snap = com.snowyrails.data.TrainSnapshotStore.get(d);
        ent.setSnapshot(snap);
        level.increaseMaxEntityRadius(SRConfig.entityRadius());
        level.addFreshEntity(ent);
        d.entityUUID = ent.getUUID();
        d.setDirty();
        return ent;
    }

    @Nullable
    public static TrainContraptionEntity getEntity(ServerLevel level, RunData d) {
        if (d.entityUUID == null) return null;
        Entity e = level.getEntities().get(d.entityUUID);
        return e instanceof TrainContraptionEntity t ? t : null;
    }

    // ==================================================================== disassembly

    public static void disassemble(ServerLevel level, RunData d) {
        if (!d.trainAssembled) {
            // still snap the field so a parked train is always block aligned
            return;
        }
        int originX = (int) Math.round(d.exactTrainX);
        d.exactTrainX = originX;
        BlockPos origin = new BlockPos(originX, d.trainOrigin.getY(), d.trainOrigin.getZ());

        // preload the chunks under the whole train so no block is lost
        for (int x = originX - 1; x <= originX + SRConfig.trainLength() + 1; x += 16) {
            for (int z = -3; z <= 3; z += 16) {
                level.getChunk(x >> 4, z >> 4);
            }
        }

        // riders leave the contraption before the floor turns back into blocks
        TrainContraptionEntity ent = getEntity(level, d);
        List<Entity> riders = ent == null ? List.of() : new ArrayList<>(ent.getPassengers());
        for (Entity rider : riders) {
            rider.stopRiding();
            rider.setPos(rider.getX(), SRConfig.trainBaseY() + 1, rider.getZ());
        }

        for (int i = 0; i < d.savedTrainBlocks.size(); i++) {
            CompoundTag cell = d.savedTrainBlocks.getCompound(i);
            int lx = cell.getInt("x"), ly = cell.getInt("y"), lz = cell.getInt("z");
            BlockPos p = origin.offset(lx, ly, lz);
            BlockState st = NbtUtils.readBlockState(level.registryAccess(), cell.getCompound("state"));
            level.setBlock(p, st, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (cell.contains("be")) {
                BlockEntity be = level.getBlockEntity(p);
                if (be != null) {
                    CompoundTag tag = cell.getCompound("be").copy();
                    tag.putString("id", net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE
                            .getKey(be.getType()).toString());
                    tag.putInt("x", p.getX());
                    tag.putInt("y", p.getY());
                    tag.putInt("z", p.getZ());
                    be.load(tag);
                    be.setChanged();
                }
            }
        }

        if (ent != null) level.removeEntity(ent, Entity.RemovalReason.DISCARDED);
        d.entityUUID = null;
        d.trainAssembled = false;
        d.setDirty();

        // the cat gets back on the sofa
        com.snowyrails.entity.BlackCatEntity cat = com.snowyrails.entity.BlackCatEntity.findTrainCat(level);
        if (cat != null) cat.setSitting(true);
    }

    // ==================================================================== riders

    private static void carryRidersAndPlayers(ServerLevel level, RunData d, TrainContraptionEntity ent, double dx) {
        // ---- riders (players in the cab and the cat on the sofa) follow the entity exactly
        for (Entity e : new ArrayList<>(ent.getPassengers())) {
            double px = e.getX();
            e.setPos(px, Math.max(e.getY(), SRConfig.trainBaseY() + 0.001D), e.getZ());
            e.resetFallDistance();
            e.setOnGround(true);
            // never teleport on the server: we only push the position and let the rider
            // packet do its own interpolation
        }
        if (Math.abs(dx) < 1.0E-7D) return;

        // ---- standing players are carried by their feet: no teleport, no xo rewrite
        for (ServerPlayer sp : level.players()) {
            if (sp.getVehicle() != null) continue;
            if (!d.isInsideTrain(sp.getX(), sp.getY(), sp.getZ())) continue;
            double floorY = SRConfig.trainBaseY() + 1.0D;   // the deck the player stands on
            double px = sp.getX() + dx;
            double py = Math.max(sp.getY(), floorY);
            sp.setPos(px, py, sp.getZ());
            sp.resetFallDistance();
            sp.setOnGround(true);
            if (sp.getY() < floorY) sp.setPos(px, floorY, sp.getZ());
        }
        for (Entity e : level.getEntities().getAll()) {
            if (e instanceof ServerPlayer) continue;
            if (e.getVehicle() != null) continue;
            if (!d.isInsideTrain(e.getX(), e.getY(), e.getZ())) continue;
            double px = e.getX() + dx;
            e.setPos(px, Math.max(e.getY(), SRConfig.trainBaseY()), e.getZ());
            e.resetFallDistance();
            e.setOnGround(true);
        }
    }

    public static void onPassengerChanged(TrainContraptionEntity ent) {
        // nothing yet: kept as an extension point for the cab camera
    }

    // ==================================================================== helpers

    /** World Y of the deck the player stands on (the train hull starts one block above its base). */
    public static double floorY() {
        return SRConfig.trainBaseY() + 1.0D;
    }

    public static boolean isTrainBlock(BlockState st) {
        return st.is(SRBlocks.CARGO.get()) || st.is(SRBlocks.ENGINE_BLOCK.get()) || st.is(SRBlocks.LEVERS.get())
                || st.is(SRBlocks.GAUGE_PANEL.get()) || st.is(SRBlocks.SOFA.get()) || st.is(SRBlocks.KITCHEN.get())
                || st.is(SRBlocks.BED_BLOCK.get()) || st.is(SRBlocks.TRAIN_WALL.get());
    }

    /** Preload chunks along a segment (used by disassembly and the reset manager). */
    public static void preload(ServerLevel level, int x0, int x1, int z0, int z1) {
        for (int x = Math.min(x0, x1) - 16; x <= Math.max(x0, x1) + 16; x += 16) {
            for (int z = Math.min(z0, z1) - 16; z <= Math.max(z0, z1) + 16; z += 16) {
                level.getChunk(new ChunkPos(x, z).x, new ChunkPos(x, z).z);
            }
        }
    }
}
