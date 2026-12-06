package com.snowyrails.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * A structure that the flat generator stamps straight into the chunk it is currently
 * writing (no StructureStart / no extra passes, so it stays async and deterministic).
 *
 * Only chunk-safe geometry lives here: the buildings are built from pure math on the
 * placed block grid, every random value comes from a per-structure {@link java.util.Random}.
 * Interiors, loot and dungeons are streamed later by {@link StructurePopulator} on the
 * server thread once the chunk is accessible.
 */
public abstract class GeneratorDecoration {
    public final int centerX;
    public final int centerZ;
    public final int level;
    public final long seed;
    public final int index;

    protected GeneratorDecoration(int centerX, int centerZ, int level, long seed, int index) {
        this.centerX = centerX;
        this.centerZ = centerZ;
        this.level = level;
        this.seed = seed;
        this.index = index;
    }

    /** Stamp the part of this structure that falls inside {@code chunk}. */
    public abstract void decorate(ChunkAccess chunk, int minY, int sea);

    // -------------------------------------------------------------- helpers

    protected static final BlockState AIR = Blocks.AIR.defaultBlockState();
    protected static final BlockState SNOW = Blocks.SNOW_BLOCK.defaultBlockState();
    protected static final BlockState SNOW_LAYER = Blocks.SNOW.defaultBlockState();
    protected static final BlockState ICE = Blocks.PACKED_ICE.defaultBlockState();
    protected static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
    protected static final BlockState SPRUCE_PLANKS = Blocks.SPRUCE_PLANKS.defaultBlockState();
    protected static final BlockState DARK_OAK_PLANKS = Blocks.DARK_OAK_PLANKS.defaultBlockState();
    protected static final BlockState STRIPPED_SPRUCE = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
    protected static final BlockState STONE_BRICKS = Blocks.STONE_BRICKS.defaultBlockState();
    protected static final BlockState CRACKED_BRICKS = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    protected static final BlockState DEEPSLATE_BRICKS = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
    protected static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    protected static final BlockState RAIL = Blocks.RAIL.defaultBlockState();
    protected static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    protected static final BlockState IRON_BARS = Blocks.IRON_BARS.defaultBlockState();
    protected static final BlockState LANTERN = Blocks.LANTERN.defaultBlockState();
    protected static final BlockState CAMPFIRE = Blocks.CAMPFIRE.defaultBlockState();
    protected static final BlockState BARREL = Blocks.BARREL.defaultBlockState();
    protected static final BlockState CHEST = Blocks.CHEST.defaultBlockState();
}

/*
  Builder-style helpers shared by the generator (async, chunk-local writing).
 */
abstract class GeneratorWriter {
    protected final ChunkAccess chunk;
    protected final int minX, maxX, minZ, maxZ, minY, maxY;

    GeneratorWriter(ChunkAccess chunk) {
        this.chunk = chunk;
        this.minX = chunk.getPos().getMinBlockX();
        this.maxX = chunk.getPos().getMaxBlockX();
        this.minZ = chunk.getPos().getMinBlockZ();
        this.maxZ = chunk.getPos().getMaxBlockZ();
        this.minY = Math.max(chunk.getMinBuildHeight(), 0);
        this.maxY = chunk.getMaxBuildHeight() - 1;
    }

    protected boolean inside(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    private final net.minecraft.core.BlockPos.MutableBlockPos cursor = new net.minecraft.core.BlockPos.MutableBlockPos();

    protected void put(int x, int y, int z, BlockState state) {
        if (!inside(x, z) || y < minY || y > maxY) return;
        chunk.setBlockState(cursor.set(x, y, z), state, false);
    }
}
