package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** FUEL = 0, REPAIR = 1, RESTART = 2. */
public class EngineActionPacket {
    public static final int FUEL = 0;
    public static final int REPAIR = 1;
    public static final int RESTART = 2;

    public final int action;

    public EngineActionPacket(int action) {
        this.action = action;
    }

    public static void encode(EngineActionPacket p, FriendlyByteBuf buf) {
        buf.writeByte(p.action);
    }

    public static EngineActionPacket decode(FriendlyByteBuf buf) {
        return new EngineActionPacket(buf.readByte());
    }

    public static void handle(EngineActionPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) com.snowyrails.train.EngineController.action(c.getSender(), p.action);
        });
        c.setPacketHandled(true);
    }
}
