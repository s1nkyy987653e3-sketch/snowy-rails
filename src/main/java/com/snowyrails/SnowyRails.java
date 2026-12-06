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
        SRBlocks.BLOCKS.register(bus);
        SRItems.ITEMS.register(bus);
        SREntities.ENTITIES.register(bus);
        SRBlockEntities.BLOCK_ENTITIES.register(bus);
        SRSounds.SOUNDS.register(bus);
        SRParticles.PARTICLES.register(bus);
        SRFeatures.CHUNK_GENERATORS.register(bus);
        SRCreativeTabs.TABS.register(bus);
        SRRegistry.EFFECTS.register(bus);

        bus.addListener(SnowyRails::commonSetup);
        bus.addListener(SRNetwork::register);
        bus.addListener(SRClient::clientSetup);
        bus.addListener(SRClient::registerRenderers);
        bus.addListener(SRClient::registerLayers);
        bus.addListener(SRClient::registerOverlays);
        bus.addListener(com.snowyrails.client.SRParticlesClient::register);

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SRConfig.SERVER_SPEC, "snowyrails-server.toml");
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, SRConfig.CLIENT_SPEC, "snowyrails-client.toml");

        MinecraftForge.EVENT_BUS.register(new com.snowyrails.event.ServerEvents());
        MinecraftForge.EVENT_BUS.register(new com.snowyrails.event.CommonEvents());
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.RegisterCommandsEvent e) ->
                com.snowyrails.command.SRCommands.register(e.getDispatcher()));
    }

    private static void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            SRNetwork.init();
            com.snowyrails.worldgen.SRWorldgen.init();
        });
        LOG.info("Snowy Rails: warming up the boiler.");
    }
}
