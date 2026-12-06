package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Warmth for the snowflake HUD and the frost vignette. */
public class ColdPacket {
    public final float warmth01;
    public final int clothingTier;
    public final boolean freezing;

    public ColdPacket(float warmth01, int clothingTier, boolean freezing) {
        this.warmth01 = warmth01;
        this.clothingTier = clothingTier;
        this.freezing = freezing;
    }

    public static void encode(ColdPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.warmth01);
        buf.writeByte(p.clothingTier);
        buf.writeBoolean(p.freezing);
    }

    public static ColdPacket decode(FriendlyByteBuf buf) {
        return new ColdPacket(buf.readFloat(), buf.readByte(), buf.readBoolean());
    }

    public static void handle(ColdPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.client.ColdClientState.onPacket(p)));
        c.setPacketHandled(true);
    }
}
