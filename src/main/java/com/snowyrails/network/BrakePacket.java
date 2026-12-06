package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Brake lever 0..1. */
public class BrakePacket {
    public final float brake;

    public BrakePacket(float brake) {
        this.brake = brake;
    }

    public static void encode(BrakePacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.brake);
    }

    public static BrakePacket decode(FriendlyByteBuf buf) {
        return new BrakePacket(buf.readFloat());
    }

    public static void handle(BrakePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) com.snowyrails.train.EngineController.setBrake(c.getSender(), p.brake);
        });
        c.setPacketHandled(true);
    }
}
