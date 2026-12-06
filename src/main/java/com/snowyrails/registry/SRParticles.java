package com.snowyrails.registry;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.RegistryObject;

public final class SRParticles {
    private SRParticles() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    public static final RegistryObject<SimpleParticleType> STEAM = SRRegistry.PARTICLES.register("steam",
            () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> AURORA_GLOW = SRRegistry.PARTICLES.register("aurora_glow",
            () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> FROST_MOTE = SRRegistry.PARTICLES.register("frost_mote",
            () -> new SimpleParticleType(false));
}
