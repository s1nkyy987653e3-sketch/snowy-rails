package com.snowyrails.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/**
 * The noise settings the flat generator links against.
 *
 * The mod never samples a noise router: {@link SnowyPassageGenerator#fillFromNoise} writes the
 * whole plain itself. A {@code ChunkGenerator} still has to call {@code super(...)} with a
 * settings holder, so we hand it the vanilla "dummy" settings held directly (no registry
 * lookup, no datapack entry, works on both sides).
 */
public final class FlatNoiseSettings {
    private FlatNoiseSettings() {}

    public static Holder<NoiseGeneratorSettings> create() {
        return Holder.direct(NoiseGeneratorSettings.dummy());
    }
}
