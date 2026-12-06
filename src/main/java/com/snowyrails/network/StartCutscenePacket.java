package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** id 0 = death, 1 = depot arrival / win. */
public class StartCutscenePacket {
    public final int id;
    public final double trainX;

    public StartCutscenePacket(int id, double trainX) {
        this.id = id;
        this.trainX = trainX;
    }

    public static void encode(StartCutscenePacket p, FriendlyByteBuf buf) {
        buf.writeByte(p.id);
        buf.writeDouble(p.trainX);
    }

    public static StartCutscenePacket decode(FriendlyByteBuf buf) {
        return new StartCutscenePacket(buf.readByte(), buf.readDouble());
    }

    public static void handle(StartCutscenePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.cutscene.CutsceneManager.start(p.id, p.trainX)));
        c.setPacketHandled(true);
    }
}
