package com.snowyrails.train;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.network.SRNetwork;
import com.snowyrails.network.TrainInteractPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Virtual panels while the train is a single entity: the client raytraces the local boxes
 * of the interactive blocks and sends {@link TrainInteractPacket}; the server re-checks the
 * distance and the panel bounds before it does anything.
 */
public final class TrainInteraction {
    public static final int PANEL_THROTTLE = 0;
    public static final int PANEL_BRAKE = 1;
    public static final int PANEL_ENGINE = 2;
    public static final int PANEL_SOFA = 3;
    public static final int PANEL_CARGO = 4;
    public static final int PANEL_BED = 5;
    public static final int PANEL_KITCHEN = 6;

    private TrainInteraction() {}

    /** Local boxes of the interactive blocks; also used by the client raytrace. */
    public static AABB panelBox(int panel) {
        return switch (panel) {
            case PANEL_THROTTLE -> new AABB(3.0, 1.0, -1.0, 4.0, 2.0, 1.0);
            case PANEL_BRAKE -> new AABB(5.0, 1.0, -1.0, 6.0, 2.0, 1.0);
            case PANEL_ENGINE -> new AABB(10.0, 1.0, -1.0, 12.0, 3.0, 2.0);
            case PANEL_SOFA -> new AABB(40.0, 1.0, -1.0, 44.0, 2.0, 1.0);
            case PANEL_CARGO -> new AABB(20.0, 1.0, -2.0, 22.0, 3.0, 0.0);
            case PANEL_BED -> new AABB(48.0, 1.0, -1.0, 52.0, 2.0, 1.0);
            case PANEL_KITCHEN -> new AABB(45.0, 1.0, -1.0, 47.0, 2.0, 1.0);
            default -> new AABB(0, 0, 0, 0, 0, 0);
        };
    }

    public static void handle(ServerPlayer player, int panel, float value) {
        ServerLevel level = player.serverLevel();
        RunData d = RunData.get(level);
        if (!d.trainAssembled) return;
        if (!d.isInsideTrain(player.getX(), player.getY(), player.getZ())) return;

        // re-check the hit on the server with the same local boxes
        Vec3 eye = player.getEyePosition();
        AABB box = panelBox(panel).move(d.exactTrainX, SRConfig.trainBaseY(), SRConfig.trainZ());
        if (!box.inflate(1.2D).contains(eye)) return;

        switch (panel) {
            case PANEL_THROTTLE -> EngineController.setThrottle(player, value);
            case PANEL_BRAKE -> EngineController.setBrake(player, value);
            case PANEL_ENGINE -> {
                if (value < -0.5F) EngineController.action(player, com.snowyrails.network.EngineActionPacket.FUEL);
                else EngineController.action(player, com.snowyrails.network.EngineActionPacket.RESTART);
            }
            case PANEL_SOFA -> seat(player, d, level, 44.2D);
            case PANEL_BED -> seat(player, d, level, 50.0D);
            case PANEL_CARGO -> com.snowyrails.block.entity.CargoBlockEntity.pulse(level, d);
            default -> { }
        }
    }

    private static void seat(ServerPlayer player, RunData d, ServerLevel level, double localX) {
        TrainContraptionEntity ent = TrainManager.getEntity(level, d);
        if (ent == null) return;
        if (player.getVehicle() != null) {
            player.stopRiding();
            return;
        }
        player.startRiding(ent, true);
        player.setPos(d.exactTrainX + localX, SRConfig.trainBaseY() + 1.0D, SRConfig.trainZ());
    }

    /** Client counterpart of the server re-check. */
    public static int pickPanel(double originX, double originY, double originZ, double ex, double ey, double ez) {
        Vec3 from = new Vec3(ex, ey, ez);
        for (int i = 0; i <= PANEL_KITCHEN; i++) {
            AABB box = panelBox(i).move(originX, originY, originZ);
            if (box.inflate(0.25D).contains(from)) return i;
        }
        return -1;
    }

    public static boolean standsOnTrain(Entity e, RunData d) {
        return d.isInsideTrain(e.getX(), e.getY(), e.getZ());
    }
}
