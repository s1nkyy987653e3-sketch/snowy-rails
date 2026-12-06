package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * One cinematic / station line, as a subtitle under the letterbox.
 * The server owns the narration, the client only renders it.
 */
public class SubtitlePacket {
    public final String titleKey;
    public final String subKey;
    public final int ticks;

    public SubtitlePacket(String titleKey, int ticks) {
        this(titleKey, "", ticks);
    }

    public SubtitlePacket(String titleKey, String subKey, int ticks) {
        this.titleKey = titleKey == null ? "" : titleKey;
        this.subKey = subKey == null ? "" : subKey;
        this.ticks = ticks;
    }

    public static void encode(SubtitlePacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.titleKey, 200);
        buf.writeUtf(p.subKey, 200);
        buf.writeVarInt(p.ticks);
    }

    public static SubtitlePacket decode(FriendlyByteBuf buf) {
        return new SubtitlePacket(buf.readUtf(200), buf.readUtf(200), buf.readVarInt());
    }

    public static void handle(SubtitlePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.client.hud.SubtitleHud.show(p.titleKey, p.subKey, p.ticks)));
        c.setPacketHandled(true);
    }
}
