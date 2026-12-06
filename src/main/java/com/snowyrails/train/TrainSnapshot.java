package com.snowyrails.train;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * One immutable capture of the train blocks in local (train) coordinates.
 * Written on the server during assemble, shipped to clients as {@link com.snowyrails.network.TrainBlocksPacket},
 * and used by the renderer, the collision boxes and the virtual panel raytrace.
 */
public final class TrainSnapshot {
    /** A single block of the train, coordinates are local: x = 0..length-1, y = 0..4, z = -1..1. */
    public static final class Entry {
        public final int x, y, z;
        @Nullable public final BlockState state;
        public final CompoundTag beTag;
        /** true for blocks with a BlockEntity that has a static renderModel (gauges, levers, cargo, ...). */
        public final boolean interactive;
        public final BlockState renderState;

        /** 4-arg form kept for callers that do not care about the interactive flag. */
        public Entry(int x, int y, int z, @Nullable BlockState state) {
            this(x, y, z, state, (CompoundTag) null);
        }

        public Entry(int x, int y, int z, @Nullable BlockState state, @Nullable CompoundTag beTag) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.state = state;
            this.beTag = beTag == null ? new CompoundTag() : beTag;
            this.interactive = beTag != null && !beTag.isEmpty()
                    && InteractiveBlocks.isInteractive(state == null ? Blocks.AIR : state.getBlock());
            this.renderState = computeRender(state);
        }

        private static BlockState computeRender(@Nullable BlockState st) {
            if (st == null) return Blocks.AIR.defaultBlockState();
            BlockState out = st;
            if (out.hasProperty(BlockStateProperties.LIT)) out = out.setValue(BlockStateProperties.LIT, Boolean.TRUE);
            if (out.hasProperty(BlockStateProperties.OPEN)) out = out.setValue(BlockStateProperties.OPEN, Boolean.TRUE);
            if (out.hasProperty(BlockStateProperties.POWERED)) out = out.setValue(BlockStateProperties.POWERED, Boolean.FALSE);
            return out;
        }

        public boolean isEmpty() {
            return state == null || state.isAir();
        }

        public AABB localBox() {
            return new AABB(x, y, z, x + 1, y + 1, z + 1);
        }
    }

    public final List<Entry> entries = new ArrayList<>();
    public final int length;
    /** y of the floor inside the train, local */
    public final int floorY;

    public TrainSnapshot(int length, int floorY) {
        this.length = length;
        this.floorY = floorY;
    }

    // ------------------------------------------------------------------ io

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("length", length);
        tag.putInt("floorY", floorY);
        ListTag list = new ListTag();
        for (Entry e : entries) {
            CompoundTag c = new CompoundTag();
            c.putInt("x", e.x);
            c.putInt("y", e.y);
            c.putInt("z", e.z);
            if (e.state != null) c.put("state", NbtUtils.writeBlockState(e.state));
            if (!e.beTag.isEmpty()) c.put("be", e.beTag);
            list.add(c);
        }
        tag.put("blocks", list);
        return tag;
    }

    /**
     * Rebuilds the block list. Used by both the server (after assemble) and the client
     * (after the network packet) - the block entity tag is what makes a block interactive.
     */
    public static TrainSnapshot fromTag(CompoundTag tag) {
        TrainSnapshot s = new TrainSnapshot(tag.getInt("length"), tag.getInt("floorY"));
        ListTag list = tag.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.get(i);
            BlockState state = c.contains("state") ? NbtUtils.readBlockState(registryAccess(), c.getCompound("state")) : null;
            // entries that were captured from a block entity keep their tag (even an empty one)
            CompoundTag be = c.contains("be") ? c.getCompound("be") : null;
            s.entries.add(new Entry(c.getInt("x"), c.getInt("y"), c.getInt("z"), state, be));
        }
        return s;
    }

    private static net.minecraft.core.RegistryAccess registryAccess() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess();
        return net.minecraft.core.RegistryAccess.EMPTY;
    }

    // ------------------------------------------------------------------ helpers

    /** Localised world AABB of a single entry, given the current render position. */
    public AABB toWorld(AABB local, double originX, double originY, double originZ) {
        return local.move(originX, originY, originZ);
    }

    /** Floor collision: one flat box the length of the train (standing players walk on it). */
    public AABB floorBox(double originX, double originY, double originZ) {
        return new AABB(originX, originY + floorY, originZ - 2.0D,
                originX + length, originY + floorY + 0.02D, originZ + 2.0D);
    }

    /** Interior test in world space (a little padded so you do not freeze on the threshold). */
    public boolean containsWorld(double x, double y, double z, double originX, double originY, double originZ) {
        double lx = x - originX;
        double ly = y - originY;
        double lz = z - originZ;
        return lx >= -0.4D && lx <= length + 0.4D && ly >= floorY - 0.5D && ly <= floorY + 4.6D && lz >= -2.1D && lz <= 2.1D;
    }

    public static boolean isInteractiveState(BlockState st) {
        return st.getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED || st.getRenderShape() == RenderShape.INVISIBLE;
    }

    @Nullable
    public Entry entryAt(int x, int y, int z) {
        for (Entry e : entries) {
            if (e.x == x && e.y == y && e.z == z && !e.isEmpty()) return e;
        }
        return null;
    }

    public static Block blockOf(Entry e) {
        return e.state == null ? Blocks.AIR : e.state.getBlock();
    }

    public static boolean matches(BlockState a, Block b) {
        return a != null && a.getBlock() == b;
    }

    public static ListTag emptyList() {
        return new ListTag();
    }

    /** used by the manager to persist the snapshot next to the RunData */
    public static CompoundTag wrapForStorage(TrainSnapshot s) {
        return s == null ? new CompoundTag() : s.toTag();
    }

    public static TrainSnapshot unwrap(CompoundTag tag) {
        return tag == null || tag.isEmpty() ? null : fromTag(tag);
    }

    public static boolean beHasStaticRenderer(BlockEntity be) {
        return false; // resolved reflectively by the renderer through the block class
    }
}
