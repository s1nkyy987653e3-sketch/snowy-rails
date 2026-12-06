package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Authoritative train kinematics, 20 times per second. */
public class TrainStatePacket {
    public final double exactX;
    public final float velocityBps;
    public final boolean assembled;

    public TrainStatePacket(double exactX, float velocityBps, boolean assembled) {
        this.exactX = exactX;
        this.velocityBps = velocityBps;
        this.assembled = assembled;
    }

    public static void encode(TrainStatePacket p, FriendlyByteBuf buf) {
        buf.writeDouble(p.exactX);
        buf.writeFloat(p.velocityBps);
        buf.writeBoolean(p.assembled);
    }

    public static TrainStatePacket decode(FriendlyByteBuf buf) {
        return new TrainStatePacket(buf.readDouble(), buf.readFloat(), buf.readBoolean());
    }

    public static void handle(TrainStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.client.TrainClientState.onTrainState(p)));
        c.setPacketHandled(true);
    }
}
