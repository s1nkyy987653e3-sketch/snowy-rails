package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** The client timeline of a cutscene reached its end. */
public class CutsceneDonePacket {
    public final int id;

    public CutsceneDonePacket(int id) {
        this.id = id;
    }

    public static void encode(CutsceneDonePacket p, FriendlyByteBuf buf) {
        buf.writeByte(p.id);
    }

    public static CutsceneDonePacket decode(FriendlyByteBuf buf) {
        return new CutsceneDonePacket(buf.readByte());
    }

    public static void handle(CutsceneDonePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) com.snowyrails.cutscene.CutsceneManager.serverFinish(p.id);
        });
        c.setPacketHandled(true);
    }
}
