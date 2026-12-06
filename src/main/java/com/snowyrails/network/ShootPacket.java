package com.snowyrails.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server side hit-scan request: the client only says "I pulled the trigger". */
public class ShootPacket {
    public final float pitch;
    public final float yaw;
    public final boolean aimed;

    public ShootPacket(float pitch, float yaw, boolean aimed) {
        this.pitch = pitch;
        this.yaw = yaw;
        this.aimed = aimed;
    }

    public static void encode(ShootPacket p, FriendlyByteBuf buf) {
        buf.writeFloat(p.pitch);
        buf.writeFloat(p.yaw);
        buf.writeBoolean(p.aimed);
    }

    public static ShootPacket decode(FriendlyByteBuf buf) {
        return new ShootPacket(buf.readFloat(), buf.readFloat(), buf.readBoolean());
    }

    public static void handle(ShootPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) com.snowyrails.combat.WeaponHandler.serverShoot(c.getSender(), p.pitch, p.yaw, p.aimed);
        });
        c.setPacketHandled(true);
    }
}
