package com.snowyrails.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Cinematic subtitles (cutscenes, station titles). */
public class SubtitleHud {
    private static String titleKey = "";
    private static String subKey = "";
    private static int ticks = 0;
    public static final SubtitleHud INSTANCE = new SubtitleHud();

    public static void show(String key, String sub) {
        show(key, sub, 160);
    }

    public static void show(String key, String sub, int durationTicks) {
        titleKey = key == null ? "" : key;
        subKey = sub == null ? "" : sub;
        ticks = Math.max(20, durationTicks);
    }

    public static void tick() {
        if (ticks > 0) ticks--;
    }

    public void render(GuiGraphics gfx, int width, int height, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        int y = height - 46;
        if (ticks > 0 && !titleKey.isEmpty()) {
            Component t = Component.translatable(titleKey);
            int tw = mc.font.width(t);
            gfx.drawString(mc.font, t, (width - tw) / 2, y - 12, 0xE8E2D0, true);
            if (!subKey.isEmpty()) {
                Component s = Component.translatable(subKey);
                int sw = mc.font.width(s);
                gfx.drawString(mc.font, s, (width - sw) / 2, y, 0xC8A96B, true);
            }
        }
        if (com.snowyrails.cutscene.ClientCutsceneState.active()) {
            String line = com.snowyrails.cutscene.ClientCutsceneState.id == 0
                    ? com.snowyrails.cutscene.CutsceneManager.pickLine(
                            (int) (com.snowyrails.cutscene.ClientCutsceneState.trainX), 0)
                    : com.snowyrails.cutscene.CutsceneManager.WIN_LINE;
            Component c = Component.translatable(line);
            int w = mc.font.width(c);
            gfx.drawString(mc.font, c, (width - w) / 2, height - 58, 0xE8E2D0, true);
        }
    }
}
