package com.snowyrails.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

/** Static handles to the datapack entries of the frozen passage. */
public final class SRWorldgen {
    public static final ResourceKey<Biome> SNOWY_PASSAGE =
            ResourceKey.create(Registries.BIOME, new ResourceLocation("snowyrails", "snowy_passage"));
    public static final ResourceKey<net.minecraft.world.level.Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation("snowyrails", "snowy_passage"));

    private SRWorldgen() {}

    /** Called after the registries are frozen: nothing to do yet, the JSON drives everything. */
    public static void init() {
    }

    public static Holder<Biome> biome(net.minecraft.core.RegistryAccess access) {
        return access.registryOrThrow(Registries.BIOME).getHolderOrThrow(SNOWY_PASSAGE);
    }
}
