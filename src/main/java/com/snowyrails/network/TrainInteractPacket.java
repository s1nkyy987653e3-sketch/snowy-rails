package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * A click on one of the virtual panels while the train is one entity:
 * panel 0 = throttle, 1 = brake, 2 = engine, 3 = sofa, 4 = cargo, 5 = bed, 6 = kitchen.
 */
public class TrainInteractPacket {
    public final int panel;
    public final float value;

    public TrainInteractPacket(int panel, float value) {
        this.panel = panel;
        this.value = value;
    }

    public static void encode(TrainInteractPacket p, FriendlyByteBuf buf) {
        buf.writeByte(p.panel);
        buf.writeFloat(p.value);
    }

    public static TrainInteractPacket decode(FriendlyByteBuf buf) {
        return new TrainInteractPacket(buf.readByte(), buf.readFloat());
    }

    public static void handle(TrainInteractPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) com.snowyrails.train.TrainInteraction.handle(c.getSender(), p.panel, p.value);
        });
        c.setPacketHandled(true);
    }
}
