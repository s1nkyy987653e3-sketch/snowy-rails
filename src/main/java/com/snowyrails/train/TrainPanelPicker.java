package com.snowyrails.train;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Virtual raytrace of the interactive panels while the train is one entity.
 * Purely local: the server re-validates the same boxes in {@link TrainInteraction#handle}.
 */
public final class TrainPanelPicker {
    private static final double REACH = 4.0D;

    private TrainPanelPicker() {}

    public static int pick(Minecraft mc, TrainContraptionEntity ent) {
        Player player = mc.player;
        if (player == null) return -1;
        var eye = player.getEyePosition();
        var dir = player.getViewVector(1.0F).normalize();
        var end = eye.add(dir.scale(REACH));
        double ox = ent.getRenderX(mc.getFrameTime());
        double oy = ent.getY();
        double oz = ent.getZ();
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int panel = 0; panel <= TrainInteraction.PANEL_KITCHEN; panel++) {
            var box = TrainInteraction.panelBox(panel).move(ox, oy, oz).inflate(0.4D);
            var hit = box.clip(eye, end);
            if (hit.isEmpty()) continue;
            double d = hit.get().distanceToSqr(eye);
            if (d < bestDist) {
                bestDist = d;
                best = panel;
            }
        }
        return best;
    }
}
