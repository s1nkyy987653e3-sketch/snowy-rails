package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Station announcements: subtitle text only (localized). */
public class TitlePacket {
    public final String key;
    public final String subKey;

    public TitlePacket(String key, String subKey) {
        this.key = key;
        this.subKey = subKey;
    }

    public static void encode(TitlePacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.key);
        buf.writeUtf(p.subKey);
    }

    public static TitlePacket decode(FriendlyByteBuf buf) {
        return new TitlePacket(buf.readUtf(), buf.readUtf());
    }

    public static void handle(TitlePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.client.hud.SubtitleHud.show(p.key, p.subKey)));
        c.setPacketHandled(true);
    }
}
