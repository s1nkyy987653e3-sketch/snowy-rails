package com.snowyrails;

import com.snowyrails.config.SRConfig;
import com.snowyrails.registry.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Snowy Rails - the last warm train across a frozen Soviet plain.
 *
 * All tunable numbers live in {@link SRConfig} (server config) except the purely
 * visual ones (client config).
 */
@Mod(SnowyRails.MOD_ID)
public class SnowyRails {
    public static final String MOD_ID = "snowyrails";
    public static final Logger LOG = LoggerFactory.getLogger("SnowyRails");

    public SnowyRails() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        // static blocks are lazy: DeferredRegister#register(bus) reads the map *when it fires*,
        // so every owner class has to be initialised before the registry events run
        SRBlocks.bootstrap();
        SRItems.bootstrap();
        SREntities.bootstrap();
        SRBlockEntities.bootstrap();
        SRSounds.bootstrap();
        SRParticles.bootstrap();
        SRCreativeTabs.bootstrap();
        SREffects.bootstrap();
        com.snowyrails.worldgen.SRFeatures.bootstrap();

        // every DeferredRegister lives in SRRegistry, the per-content classes only fill it
        SRRegistry.BLOCKS.register(bus);
        SRRegistry.ITEMS.register(bus);
        SRRegistry.ENTITIES.register(bus);
        SRRegistry.BLOCK_ENTITIES.register(bus);
        SRRegistry.SOUNDS.register(bus);
        SRRegistry.PARTICLES.register(bus);
        SRRegistry.TABS.register(bus);
        SRRegistry.EFFECTS.register(bus);
        SRRegistry.CHUNK_GENERATORS.register(bus);
        SRRegistry.BIOME_SOURCES.register(bus);

        bus.addListener(SnowyRails::commonSetup);
        bus.addListener(SnowyRails::entityAttributes);
        // client only: a dedicated server must never load these classes
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> {
                    bus.addListener(com.snowyrails.client.SRClient::clientSetup);
                    bus.addListener(com.snowyrails.client.SRClient::registerRenderers);
                    bus.addListener(com.snowyrails.client.SRClient::registerLayers);
                    bus.addListener(com.snowyrails.client.SRClient::registerOverlays);
                });

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SRConfig.SERVER_SPEC, "snowyrails-server.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SRConfig.CLIENT_SPEC, "snowyrails-client.toml");

        MinecraftForge.EVENT_BUS.register(new com.snowyrails.event.ServerEvents());
        MinecraftForge.EVENT_BUS.register(new com.snowyrails.event.CommonEvents());
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent e) ->
                com.snowyrails.command.SRCommands.register(e.getDispatcher()));
    }

    /**
     * Attribute suppliers are a mod-bus event in 1.20.1: registering them here is what makes
     * LivingEntity#createAttributes return something non-null.
     */
    private static void entityAttributes(final net.minecraftforge.event.entity.EntityAttributeCreationEvent event) {
        event.put(com.snowyrails.registry.SREntities.YETI.get(), com.snowyrails.entity.YetiEntity.createAttributes().build());
        event.put(com.snowyrails.registry.SREntities.RAIDER.get(), com.snowyrails.entity.RaiderEntity.createAttributes().build());
        event.put(com.snowyrails.registry.SREntities.SURVIVOR.get(), com.snowyrails.entity.SurvivorEntity.createAttributes().build());
        event.put(com.snowyrails.registry.SREntities.BLACK_CAT.get(), com.snowyrails.entity.BlackCatEntity.createAttributes().build());
    }

    private static void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            com.snowyrails.network.SRNetwork.init();
            com.snowyrails.worldgen.SRWorldgen.init();
        });
        LOG.info("Snowy Rails: warming up the boiler.");
    }
}
