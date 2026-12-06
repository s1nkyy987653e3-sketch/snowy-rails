package com.snowyrails.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/** One biome, everywhere. */
public class SnowyPassageBiomeSource extends BiomeSource {
    public static final Codec<SnowyPassageBiomeSource> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            Biome.CODEC.fieldOf("biome").forGetter(b -> b.biome)
    ).apply(inst, SnowyPassageBiomeSource::new));

    private final Holder<Biome> biome;
    private final HolderSet<Biome> biomes;

    public SnowyPassageBiomeSource(Holder<Biome> biome) {
        this.biome = biome;
        this.biomes = HolderSet.direct(biome);
    }

    @Override
    protected Codec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return Stream.of(biome);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biome;
    }
}
