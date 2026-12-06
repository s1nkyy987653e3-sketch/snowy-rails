package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** fuel / wear / running / cargo hp: drives the gauges and the emergency light. */
public class EngineStatePacket {
    public final int fuelTicks;
    public final float wearPercent;
    public final boolean running;
    public final int cargoHp;

    public EngineStatePacket(int fuelTicks, float wearPercent, boolean running, int cargoHp) {
        this.fuelTicks = fuelTicks;
        this.wearPercent = wearPercent;
        this.running = running;
        this.cargoHp = cargoHp;
    }

    public static void encode(EngineStatePacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.fuelTicks);
        buf.writeFloat(p.wearPercent);
        buf.writeBoolean(p.running);
        buf.writeVarInt(p.cargoHp);
    }

    public static EngineStatePacket decode(FriendlyByteBuf buf) {
        return new EngineStatePacket(buf.readVarInt(), buf.readFloat(), buf.readBoolean(), buf.readVarInt());
    }

    public static void handle(EngineStatePacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.client.TrainClientState.onEngineState(p)));
        c.setPacketHandled(true);
    }
}
