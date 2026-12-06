package com.snowyrails.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.snowyrails.config.SRConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.levelgen.GenerationStep;

import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * FLAT SNOW DESERT with a railway embankment.
 *
 * All geometry is written in {@link #fillFromNoise} on the provided async executor, with a
 * single MutableBlockPos for the whole chunk. Carvers, surface decoration and vanilla mob
 * spawning are deliberately empty. Every repetition uses {@code Math.floorMod} and a
 * deterministic integer hash - never a shared RandomSource.
 */
public class SnowyPassageGenerator extends ChunkGenerator {
    public static final com.mojang.serialization.MapCodec<SnowyPassageGenerator> CODEC =
            RecordCodecBuilder.mapCodec(inst -> inst.group(
                    Biome.CODEC.fieldOf("biome").forGetter(g -> g.biome)
            ).apply(inst, SnowyPassageGenerator::new));

    private static final BlockState SNOW_BLOCK = Blocks.SNOW_BLOCK.defaultBlockState();
    private static final BlockState SNOW_LAYER = Blocks.SNOW.defaultBlockState();
    private static final BlockState STONE = Blocks.STONE.defaultBlockState();
    private static final BlockState DIRT = Blocks.DIRT.defaultBlockState();
    private static final BlockState GRAVEL = Blocks.GRAVEL.defaultBlockState();
    private static final BlockState RAIL = Blocks.RAIL.defaultBlockState();
    private static final BlockState SLEEPER = Blocks.SPRUCE_PLANKS.defaultBlockState();
    private static final BlockState FENCE = Blocks.SPRUCE_FENCE.defaultBlockState();
    private static final BlockState LAMP = Blocks.LANTERN.defaultBlockState();
    private static final BlockState SPRUCE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();

    private final Holder<Biome> biome;
    private final HolderSet<Biome> biomes;

    /** The vanilla 4-arg constructor: biome source, noise settings, spawn settings, noise router. */
    public SnowyPassageGenerator(Holder<Biome> biome) {
        // 1.20.1 shape: (BiomeSource, Holder<NoiseGeneratorSettings>)
        super(new SnowyPassageBiomeSource(biome), com.snowyrails.worldgen.FlatNoiseSettings.create());
        this.biome = biome;
        this.biomes = HolderSet.direct(biome);
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        // the plan snapshot is immutable, so the snapshot call is thread safe
        final List<GeneratorDecoration> decor = StationDecor.build(chunk.getPos());
        return CompletableFuture.supplyAsync(() -> generate(chunk, decor), executor);
    }

    /** Deterministic per-chunk geometry, safe to run on a worker thread. */
    private ChunkAccess generate(ChunkAccess chunk, List<GeneratorDecoration> decor) {
        final int sea = SRConfig.plainY();
        final int railZ = SRConfig.railZ();
        final int lampSpacing = SRConfig.lampSpacing();
        final ChunkPos cp = chunk.getPos();
        final int baseX = cp.getMinBlockX();
        final int baseZ = cp.getMinBlockZ();
        final int minY = Math.max(chunk.getMinBuildHeight(), 0);
        final Cursor c = new Cursor();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = baseX + lx;
                int wz = baseZ + lz;
                int relZ = wz - SRConfig.trainZ();      // 0 = the centre line of the track
                int absZ = Math.abs(relZ);
                c.wx = wx;
                c.wz = wz;

                // ------------------------------------------------ plain: top block y=63, train floor y=66
                c.put(chunk, wx, minY, sea - 1, STONE);
                c.put(chunk, wx, sea, sea, SNOW_BLOCK);
                if (hash2(wx / 5, wz / 5) % 7 == 0) {
                    c.put(chunk, wx, sea + 2, sea + 2, SNOW_LAYER);
                }

                // ------------------------------------------------ railway
                if (absZ <= 3) {
                    c.put(chunk, wx, sea, sea + 1, GRAVEL);          // embankment y=63..64
                }
                if (absZ == railZ) {
                    c.put(chunk, wx, sea + 2, sea + 2, RAIL);        // rails y=65 at z=+-1
                }
                if (relZ == 0 && Math.floorMod(wx, 2) == 0) {
                    c.put(chunk, wx, sea + 2, sea + 2, SLEEPER);     // sleepers y=65 at z=0
                }

                // ------------------------------------------------ lamp posts every 24 blocks
                if (relZ == 5 && Math.floorMod(wx, lampSpacing) == 0) {
                    int poleBase = sea + 2;
                    c.put(chunk, wx, poleBase, poleBase + 3, FENCE);
                    chunk.setBlockState(c.pos.set(wx, poleBase + 4, wz), LAMP, false);
                }
            }
        }

        // sparse frozen spruce, kept away from the track corridor
        if (Math.abs(baseZ - SRConfig.trainZ()) > 24 && Math.floorMod(baseX, 3) == 0) {
            long hs = hash2(baseX, baseZ);
            if (hs % 23 == 0) {
                int tx = baseX + (int) Math.floorMod(hs >> 8, 16);
                int tz = baseZ + (int) Math.floorMod(hs >> 16, 16);
                if (Math.abs(tz - SRConfig.trainZ()) > 12) {
                    int trunk = 3 + (int) Math.floorMod(hs >> 24, 4);
                    for (int y = 2; y <= trunk + 1; y++) {
                        chunk.setBlockState(c.pos.set(tx, sea + y, tz), SPRUCE_LOG, false);
                    }
                    chunk.setBlockState(c.pos.set(tx, sea + trunk + 2, tz), SNOW_BLOCK, false);
                }
            }
        }

        // stations / izbas / panel blocks that touch this chunk
        for (GeneratorDecoration gd : decor) {
            gd.decorate(chunk, minY, sea);
        }

        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG, Heightmap.Types.OCEAN_FLOOR_WG));
        return chunk;
    }

    /** A single MutableBlockPos per chunk, exactly as required (no per-block allocation). */
    private static final class Cursor {
        final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int wx, wz;

        void put(ChunkAccess chunk, int x, int y0, int y1, BlockState state) {
            for (int y = y0; y <= y1; y++) {
                chunk.setBlockState(pos.set(x, y, wz), state, false);
            }
        }
    }

    /** Deterministic integer hash: used instead of RandomSource so generation stays parallel safe. */
    static long hash2(int x, int z) {
        long h = (long) x * 0x9E3779B97F4A7C15L ^ (long) z * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 29;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 32;
        return h == Long.MIN_VALUE ? 0L : Math.abs(h);
    }

    // ------------------------------------------------------------------ intentional no-ops

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // a flat plain has no caves to carve
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState,
                             ChunkAccess chunk) {
        // the snow surface is written directly in fillFromNoise
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        // raiders are spawned by the run script, not by the vanilla spawner
    }

    @Override
    public int getMinY() {
        return 0;                       // the plain starts at the world bottom
    }

    @Override
    public int getSeaLevel() {
        return SRConfig.plainY();       // 63
    }

    @Override
    public int getGenDepth() {
        return 384;                     // min_y 0, height 384
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        int sea = SRConfig.plainY();
        int rel = z - SRConfig.trainZ();
        int top = sea;                                      // snow surface
        if (Math.abs(rel) <= 3) top = sea + 2;              // embankment + rail head
        if (Math.floorMod(x, SRConfig.lampSpacing()) == 0 && rel == 5) top = sea + 5;
        return top;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int sea = SRConfig.plainY();
        int height = level.getHeight();
        BlockState[] states = new BlockState[height];
        for (int i = 0; i < height; i++) {
            int y = level.getMinBuildHeight() + i;
            int rel = z - SRConfig.trainZ();
            if (y < sea) states[i] = STONE;
            else if (y == sea) states[i] = Math.abs(rel) <= 3 ? GRAVEL : SNOW_BLOCK;
            else if (y <= sea + 1 && Math.abs(rel) <= 3) states[i] = GRAVEL;
            else states[i] = Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(level.getMinBuildHeight(), states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Snowy Rails flat plain: y=" + SRConfig.plainY() + " rails z=+-" + SRConfig.railZ()
                + " stations=" + StationSector.count());
    }

    public HolderSet<Biome> biomes() {
        return biomes;
    }

}
