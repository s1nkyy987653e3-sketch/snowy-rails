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
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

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
    /** 1.20.1 ChunkGenerator has exactly one constructor: (BiomeSource, Function&lt;Holder&lt;Biome&gt;, BiomeGenerationSettings&gt;). */
    public static final Codec<SnowyPassageGenerator> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.getBiomeSource()),
            Codec.LONG.optionalFieldOf("seed", 0L).forGetter(g -> g.seed)
    ).apply(inst, (source, seed) -> new SnowyPassageGenerator(source, seed)));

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

    private final long seed;

    public SnowyPassageGenerator(BiomeSource source, long seed) {
        super(source, holder -> BiomeGenerationSettings.EMPTY);
        this.seed = seed;
    }

    public SnowyPassageGenerator(Holder<Biome> biome) {
        this(new SnowyPassageBiomeSource(biome), 0L);
    }

    @Override
    protected Codec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState randomState,
                                                        StructureManager structureManager, ChunkAccess chunk) {
        final int sea = SRConfig.plainY();
        final int minY = chunk.getMinBuildHeight();
        final int baseX = chunk.getPos().getMinBlockX();
        final int baseZ = chunk.getPos().getMinBlockZ();
        final int railZ = SRConfig.railZ();
        final int lampSpacing = SRConfig.lampSpacing();
        final ChunkPos pos = chunk.getPos();
        final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = baseX + lx;
                int wz = baseZ + lz;
                int relZ = wz - SRConfig.trainZ();      // 0 = the centre line of the track
                int absZ = Math.abs(relZ);

                // ------------------------------------------------ plain: top block y=63, train floor y=66
                for (int y = minY; y < sea; y++) {
                    chunk.setBlockState(cursor.set(wx, y, wz), STONE, false);
                }
                chunk.setBlockState(cursor.set(wx, sea, wz), SNOW_BLOCK, false);
                if (hash2(wx / 5, wz / 5, seed) % 7 == 0) {
                    chunk.setBlockState(cursor.set(wx, sea + 1, wz), SNOW_LAYER, false);
                }

                // ------------------------------------------------ railway
                if (absZ <= 3) {
                    chunk.setBlockState(cursor.set(wx, sea, wz), GRAVEL, false);          // embankment y=63..64
                    chunk.setBlockState(cursor.set(wx, sea + 1, wz), GRAVEL, false);
                }
                if (absZ == railZ) {
                    chunk.setBlockState(cursor.set(wx, sea + 2, wz), RAIL, false);        // rails y=65 at z=+-1
                }
                if (relZ == 0 && Math.floorMod(wx, 2) == 0) {
                    chunk.setBlockState(cursor.set(wx, sea + 2, wz), SLEEPER, false);     // sleepers y=65 at z=0
                }

                // ------------------------------------------------ lamp posts every 24 blocks
                if (relZ == 5 && Math.floorMod(wx, lampSpacing) == 0) {
                    int poleBase = sea + 2;
                    for (int y = poleBase; y <= poleBase + 3; y++) {
                        chunk.setBlockState(cursor.set(wx, y, wz), FENCE, false);
                    }
                    chunk.setBlockState(cursor.set(wx, poleBase + 4, wz), LAMP, false);
                }
            }
        }

        // sparse frozen spruce, kept away from the track corridor
        if (Math.abs(baseZ - SRConfig.trainZ()) > 24 && Math.floorMod(baseX, 3) == 0) {
            long hs = hash2(baseX, baseZ, seed);
            if (hs % 23 == 0) {
                int tx = baseX + (int) Math.floorMod(hs >> 8, 16);
                int tz = baseZ + (int) Math.floorMod(hs >> 16, 16);
                if (Math.abs(tz - SRConfig.trainZ()) > 12) {
                    int trunk = 3 + (int) Math.floorMod(hs >> 24, 4);
                    for (int y = 2; y <= trunk + 1; y++) {
                        chunk.setBlockState(cursor.set(tx, sea + y, tz), SPRUCE_LOG, false);
                    }
                    chunk.setBlockState(cursor.set(tx, sea + trunk + 2, tz), SNOW_BLOCK, false);
                }
            }
        }

        // ---- structures of the station sector (izba / khrushchyovka), stamped chunk-locally
        for (GeneratorDecoration deco : StationDecor.build(pos)) {
            deco.decorate(chunk, minY, sea);
        }
        StationDecor.stampLobby(chunk);

        return CompletableFuture.completedFuture(chunk);
    }

    /** Deterministic integer hash (parallel safe, no RandomSource). */
    static long hash2(int x, int z, long salt) {
        long h = (long) x * 0x9E3779B97F4A7C15L ^ (long) z * 0xC2B2AE3D27D4EB4FL ^ salt;
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        return h & Long.MAX_VALUE;
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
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
        if (Math.abs(rel) <= 3) top = sea + 1;               // embankment
        if (Math.abs(rel) == SRConfig.railZ()) top = sea + 2; // rail head
        if (Math.floorMod(x, SRConfig.lampSpacing()) == 0 && rel == 5) top = sea + 5;
        return top;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        int sea = SRConfig.plainY();
        int height = level.getHeight();
        BlockState[] states = new BlockState[height];
        int rel = z - SRConfig.trainZ();
        for (int i = 0; i < height; i++) {
            int y = level.getMinBuildHeight() + i;
            if (y < sea) states[i] = STONE;
            else if (y == sea) states[i] = Math.abs(rel) <= 3 ? GRAVEL : SNOW_BLOCK;
            else if (y <= sea + 1 && Math.abs(rel) <= 3) states[i] = GRAVEL;
            else if (y == sea + 2 && Math.abs(rel) == SRConfig.railZ()) states[i] = RAIL;
            else states[i] = Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(level.getMinBuildHeight(), states);
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager,
                             StructureManager structureManager, ChunkAccess chunk, GenerationStep.Carving step) {
        // a flat plain has no caves to carve
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Snowy Rails flat plain: y=" + SRConfig.plainY() + " rails z=+-" + SRConfig.railZ()
                + " stations=" + StationSector.count());
    }
}
