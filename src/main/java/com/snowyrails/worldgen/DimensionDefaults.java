package com.snowyrails.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.LevelStem;

/**
 * The custom dimension (data/snowyrails/dimension/snowy_passage.json) is written in the
 * vanilla shape: a dimension_type + an inlined generator. The mod boots into the overworld
 * and reshapes it, but tools/datapacks can also load the dedicated level. This helper
 * resolves the generator + biome holders for it.
 */
public final class DimensionDefaults {
    private DimensionDefaults() {}

    public static final ResourceLocation DIMENSION = new ResourceLocation("snowyrails", "snowy_passage");

    public static ChunkGenerator generator(MinecraftServer server) {
        var biomes = server.registryAccess().registryOrThrow(Registries.BIOME);
        Holder<net.minecraft.world.level.biome.Biome> biome = biomes.getHolderOrThrow(SRWorldgen.SNOWY_PASSAGE);
        Codec<? extends ChunkGenerator> codec = SRFeatures.SNOWY_PASSAGE.get();
        return new SnowyPassageGenerator(biome);
    }

    public static LevelStem stem(MinecraftServer server) {
        var dimTypes = server.registryAccess().registryOrThrow(Registries.DIMENSION_TYPE);
        var type = dimTypes.getHolderOrThrow(
                net.minecraft.resources.ResourceKey.create(Registries.DIMENSION_TYPE,
                        new ResourceLocation("snowyrails", "snowy_passage")));
        return new LevelStem(type, generator(server));
    }
}
