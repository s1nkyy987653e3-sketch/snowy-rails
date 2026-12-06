package com.snowyrails.client;

import com.snowyrails.network.ColdPacket;

/** Warmth for the snowflake HUD and the frost vignette. */
public final class ColdClientState {
    public static float warmth = 1.0F;
    public static float prevWarmth = 1.0F;
    public static int clothingTier = 0;
    public static boolean freezing = false;

    private ColdClientState() {}

    public static void onPacket(ColdPacket p) {
        prevWarmth = warmth;
        warmth = p.warmth01;
        clothingTier = p.clothingTier;
        freezing = p.freezing;
    }

    public static float lerped(float partialTick) {
        return prevWarmth + (warmth - prevWarmth) * partialTick;
    }

    public static float frost01(float partialTick) {
        return 1.0F - lerped(partialTick);
    }
}
