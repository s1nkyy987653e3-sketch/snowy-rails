package com.snowyrails.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** The assembled block snapshot (only sent on assemble / world join). */
public class TrainBlocksPacket {
    public final UUID entityId;
    public final CompoundTag snapshot;

    public TrainBlocksPacket(UUID entityId, com.snowyrails.train.TrainSnapshot snap) {
        this.entityId = entityId;
        this.snapshot = snap == null ? new CompoundTag() : snap.toTag();
    }

    public TrainBlocksPacket(UUID id, CompoundTag snap) {
        this.entityId = id;
        this.snapshot = snap;
    }

    public static void encode(TrainBlocksPacket p, FriendlyByteBuf buf) {
        buf.writeUUID(p.entityId);
        buf.writeNbt(p.snapshot);
    }

    public static TrainBlocksPacket decode(FriendlyByteBuf buf) {
        UUID id = buf.readUUID();
        CompoundTag tag = buf.readNbt();
        return new TrainBlocksPacket(id, tag == null ? new CompoundTag() : tag);
    }

    public static void handle(TrainBlocksPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.snowyrails.client.TrainClientState.onTrainBlocks(p)));
        c.setPacketHandled(true);
    }
}
