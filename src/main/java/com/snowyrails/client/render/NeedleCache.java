package com.snowyrails.client.render;

/** Last values the server sent for the two cab dials (see EngineStatePacket). */
public final class NeedleCache {
    public static float fuel = 0.0F;
    public static float wear = 1.0F;
    public static float pulse = 0.0F;

    private NeedleCache() {}

    public static void set(int fuelTicks, float wearPercent) {
        int capacity = Math.max(1, com.snowyrails.config.SRConfig.fuelTicksPerCoal() * 60);
        fuel = Math.max(0.0F, Math.min(1.0F, fuelTicks / (float) capacity));
        wear = Math.max(0.0F, Math.min(1.0F, wearPercent / 100.0F));
        pulse += 1.0F;
    }
}
