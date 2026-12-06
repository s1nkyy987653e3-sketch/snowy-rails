package com.snowyrails.network;

import com.snowyrails.SnowyRails;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class SRNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(SnowyRails.MOD_ID, "main"))
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(VERSION::equals)
            .serverAcceptedVersions(VERSION::equals)
            .simpleChannel();

    private SRNetwork() {}

    private static int id = 0;

    public static void init() {
        CHANNEL.registerMessage(id++, TrainStatePacket.class, TrainStatePacket::encode, TrainStatePacket::decode,
                TrainStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, TrainBlocksPacket.class, TrainBlocksPacket::encode, TrainBlocksPacket::decode,
                TrainBlocksPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, EngineStatePacket.class, EngineStatePacket::encode, EngineStatePacket::decode,
                EngineStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, ColdPacket.class, ColdPacket::encode, ColdPacket::decode,
                ColdPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, StartCutscenePacket.class, StartCutscenePacket::encode, StartCutscenePacket::decode,
                StartCutscenePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, TitlePacket.class, TitlePacket::encode, TitlePacket::decode,
                TitlePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(id++, ThrottlePacket.class, ThrottlePacket::encode, ThrottlePacket::decode,
                ThrottlePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, BrakePacket.class, BrakePacket::encode, BrakePacket::decode,
                BrakePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, EngineActionPacket.class, EngineActionPacket::encode, EngineActionPacket::decode,
                EngineActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, TrainInteractPacket.class, TrainInteractPacket::encode, TrainInteractPacket::decode,
                TrainInteractPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, ShootPacket.class, ShootPacket::encode, ShootPacket::decode,
                ShootPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, SubtitlePacket.class, SubtitlePacket::encode, SubtitlePacket::decode,
                SubtitlePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, CutsceneDonePacket.class, CutsceneDonePacket::encode, CutsceneDonePacket::decode,
                CutsceneDonePacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
}
