package com.snowyrails.cutscene;

import net.minecraft.world.phys.Vec3;

/** Client side timeline: driven by CutsceneManager.start, consumed by the camera event and the overlay. */
public final class ClientCutsceneState {
    public static int id = -1;
    public static int ticks = 0;
    public static double trainX = 0.0D;
    public static int duration = 0;
    public static double fade = 0.0D;
    public static boolean letterbox = false;
    public static String subtitleKey = "";
    public static String creditsKey = "";

    private ClientCutsceneState() {}

    public static boolean active() {
        return id >= 0;
    }

    public static void clear() {
        id = -1;
        ticks = 0;
        fade = 0.0D;
        letterbox = false;
        subtitleKey = "";
        creditsKey = "";
    }

    public static Vec3 camera(int baseX, int baseY, int baseZ) {
        double t = duration <= 1 ? 0.0D : Math.min(1.0D, ticks / (double) duration);
        Vec3 offset = CatmullRom.sample(id == 0 ? CutsceneManager.DEATH_CAM : CutsceneManager.WIN_CAM, ease(t));
        return new Vec3(baseX + offset.x, baseY + offset.y, baseZ + offset.z);
    }

    public static Vec3 lookTarget(int baseX, int baseY, int baseZ) {
        double t = duration <= 0 ? 0.0D : Math.min(1.0D, ticks / (double) duration);
        if (id == 0) {
            // the oven, then the sofa, then the frozen window
            return new Vec3(baseX + 16 + t * 24, baseY + 2.4D, baseZ + 1.0D);
        }
        return new Vec3(baseX + 24 + t * 40, baseY + 3.0D, baseZ + 2.0D);
    }

    public static double ease(double t) {
        return t * t * (3.0D - 2.0D * t);
    }
}
