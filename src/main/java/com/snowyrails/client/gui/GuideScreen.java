package com.snowyrails.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The "as you play" screen: a dark wooden, riveted panel with the six rules of the run and
 * the control keys. Icicles hang from the top frame (photo reference), the text is warm
 * parchment on cold blue-black wood.
 *
 * Client only, opened by {@link com.snowyrails.item.GuideBook}.
 */
public class GuideScreen extends Screen {
    private static final ResourceLocation PANEL = new ResourceLocation("snowyrails", "textures/gui/gui_atlas.png");
    /** Atlas region of the wooden panel inside gui_atlas.png (u0, v0, u1, v1 in 256 px units). */
    private static final int U0 = 0, V0 = 0, U1 = 176, V1 = 200;

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 200;
    private static final int WARM = 0xE8D9B5;
    private static final int AMBER = 0xD9822B;
    private static final int FROST = 0x9FC4DC;

    /** One key per rule; the full keys are listed so the lang files can be checked statically. */
    private static final String[] RULE_KEYS = {
            "snowyrails.guide.line1", "snowyrails.guide.line2", "snowyrails.guide.line3",
            "snowyrails.guide.line4", "snowyrails.guide.line5", "snowyrails.guide.line6",
            "snowyrails.guide.line7", "snowyrails.guide.line8"
    };

    private final List<FormattedCharSequence> body = new ArrayList<>();

    public GuideScreen() {
        super(Component.translatable("snowyrails.guide.title"));
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new GuideScreen());
    }

    @Override
    protected void init() {
        body.clear();
        for (String key : RULE_KEYS) {
            // word wrap inside the panel, one blank line between the rules
            body.addAll(this.font.split(Component.translatable(key), PANEL_W - 48));
            body.add(FormattedCharSequence.EMPTY);
        }
    }

    private int left() {
        return (this.width - PANEL_W) / 2;
    }

    private int top() {
        return (this.height - PANEL_H) / 2;
    }

    @Override
    public void render(GuiGraphics gfx, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(gfx);
        int x = left(), y = top();

        RenderSystem.enableBlend();
        // wooden body, then a darker inner plate so the text always has contrast
        gfx.blit(PANEL, x, y, PANEL_W, PANEL_H, (float) U0, (float) V0, U1 - U0, V1 - V0, 256, 256);
        gfx.fill(x + 8, y + 26, x + PANEL_W - 8, y + PANEL_H - 10, 0xD91B2632);
        // riveted metal frame line + the warm lamp strip at the top
        gfx.fill(x + 8, y + 8, x + PANEL_W - 8, y + 10, 0xFF7DA0B8);
        gfx.fill(x + 8, y + PANEL_H - 8, x + PANEL_W - 8, y + PANEL_H - 6, 0xFF7DA0B8);
        gfx.fill(x + 8, y + 8, x + 10, y + PANEL_H - 8, 0xFF7DA0B8);
        gfx.fill(x + PANEL_W - 10, y + 8, x + PANEL_W - 8, y + PANEL_H - 8, 0xFF7DA0B8);
        gfx.fill(x + 12, y + 12, x + PANEL_W - 12, y + 16, 0xFFD9822B);

        // icicles hanging from the top frame (photo reference: snow and ice on every face)
        for (int i = 0; i < 14; i++) {
            int ix = x + 18 + i * 21;
            int len = 4 + (i * 7) % 9;
            gfx.fill(ix, y + 16, ix + 2, y + 16 + len, 0x88BFE4F5);
            gfx.fill(ix + 2, y + 16, ix + 3, y + 16 + len / 2, 0x55BFE4F5);
        }

        gfx.drawCenteredString(this.font, this.title, x + PANEL_W / 2, y + 20, WARM);
        gfx.drawString(this.font, Component.translatable("snowyrails.guide.subtitle"),
                x + 24, y + 34, FROST, false);

        int ty = y + 50;
        for (FormattedCharSequence line : body) {
            if (ty > y + PANEL_H - 22) break;
            // bullet marker for the first line of each rule
            gfx.drawString(this.font, line, x + 24, ty, WARM, false);
            ty += 10;
        }

        gfx.drawCenteredString(this.font, Component.translatable("snowyrails.guide.footer"),
                x + PANEL_W / 2, y + PANEL_H - 18, AMBER);
        RenderSystem.disableBlend();
        super.render(gfx, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
