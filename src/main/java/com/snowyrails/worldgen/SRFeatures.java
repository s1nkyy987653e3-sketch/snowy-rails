package com.snowyrails.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The custom chunk generator codec. Registered on the vanilla CHUNK_GENERATOR registry so a
 * datapack dimension can say {@code "type": "snowyrails:snowy_passage"}.
 */
public final class SRFeatures {
    public static final DeferredRegister<Codec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, "snowyrails");

    public static final RegistryObject<Codec<? extends ChunkGenerator>> SNOWY_PASSAGE =
            CHUNK_GENERATORS.register("snowy_passage", () -> SnowyPassageGenerator.CODEC);

    private SRFeatures() {}

    /** Forces class initialisation so the generator codec is registered. */
    public static void bootstrap() {}

    public static void init() {
        // touch the class so the deferred register is populated before the bus event fires
        SNOWY_PASSAGE.getId();
    }
}
