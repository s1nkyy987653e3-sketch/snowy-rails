package com.snowyrails.client;

import com.snowyrails.train.TrainContraptionEntity;
import net.minecraft.client.Minecraft;

/**
 * Client side carry of the standing players.
 *
 * This is the only place where a player position is written on the client, and it is done
 * EXACTLY the way the spec requires: {@code player.setPos(...)} without touching
 * {@code player.xo / xOld / xOldOld}, so {@code Mth.lerp(partialTick, xo, x)} keeps working
 * and the camera never stutters at 60-240 FPS.
 */
public final class TrainClientHandler {
    private TrainClientHandler() {}

    public static void carryStandingPlayers(Minecraft mc, TrainContraptionEntity ent) {
        if (mc.player == null) return;
        var player = mc.player;
        if (player.getVehicle() != null) return;
        double dx = ent.getRenderX() - ent.getPrevRenderX();
        if (Math.abs(dx) > 8.0D) dx = 0.0D;      // a teleport / reload jump is not a ride
        double trainY = ent.getY();
        double floorY = trainY + SRConfigFloor();
        // are we inside the hull?
        double lx = player.getX() - ent.getPrevRenderX();
        double lz = player.getZ() - ent.getZ();
        boolean inside = lx > -0.6D && lx < ent.getLength() + 0.6D && Math.abs(lz) < 1.6D
                && player.getY() > trainY - 1.5D && player.getY() < trainY + 6.0D;
        if (!inside) return;
        if (Math.abs(dx) < 1.0E-7D) return;
        player.setPos(player.getX() + dx, Math.max(player.getY(), floorY), player.getZ());
        player.setOnGround(true);
        player.resetFallDistance();
    }

    private static double SRConfigFloor() {
        // floor of the train is 1 block above its base position
        return 1.0D;
    }

    /** Wall containment: the player may not leave through the side walls (only the doors). */
    public static void containInTrain(Minecraft mc, TrainContraptionEntity ent) {
        if (mc.player == null) return;
        var p = mc.player;
        if (p.getVehicle() != null) return;
        double lx = p.getX() - ent.getRenderX();
        if (lx < -0.6D || lx > ent.getLength() + 0.6D) return;
        double lz = p.getZ() - ent.getZ();
        double limit = 1.55D;
        if (Math.abs(lz) > limit) {
            boolean door = isDoor(ent, (int) Math.floor(lx));
            if (!door) p.setPos(p.getX(), p.getY(), ent.getZ() + Math.signum(lz) * limit);
        }
    }

    private static boolean isDoor(TrainContraptionEntity ent, int lx) {
        int[] mids = {7, 21, 36, 51};
        for (int m : mids) {
            if (Math.abs(lx - m) <= 1) return true;
        }
        return false;
    }
}
