package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Lever position 0..1 (server authoritative, clamped server side). */
public class ThrottlePacket {
    public final float throttle;

    public ThrottlePacket(float throttle) {
        this.throttle = throttle;
    }

    public static void encode(ThrottlePacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.throttle);
    }

    public static ThrottlePacket decode(FriendlyByteBuf buf) {
        return new ThrottlePacket(buf.readFloat());
    }

    public static void handle(ThrottlePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) com.snowyrails.train.EngineController.setThrottle(c.getSender(), p.throttle);
        });
        c.setPacketHandled(true);
    }
}
