package com.snowyrails.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.snowyrails.client.ColdClientState;
import com.snowyrails.config.SRConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * The only gameplay HUD of the mod: a snowflake and a cold bar (photo 7's thermometer body,
 * left of the hotbar). It never shows the hidden engine timer, fuel numbers or wear numbers -
 * those live on the 3D dials only.
 */
public class ColdHud implements IGuiOverlay {
    public static final ColdHud INSTANCE = new ColdHud();
    private static final ResourceLocation TEX = new ResourceLocation("snowyrails", "textures/gui/hud.png");
    private static final float SHEET = 64.0F;   // hud.png is 64x64: glass u0, sheen u12, flake u24

    @Override
    public void render(net.minecraftforge.client.gui.overlay.ForgeGui gui, GuiGraphics gfx, float partialTick,
                       int width, int height) {
        if (!SRConfig.hudEnabled()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator()) return;

        float warmth = ColdClientState.lerped(partialTick);
        int barH = 56;
        int x = width / 2 - 108;
        int y = height - 30 - barH;

        RenderSystem.enableBlend();
        // blit(sheet, x, y, u, v, w, h, texWidth, texHeight): the glass body at u=0
        gfx.blit(TEX, x, y, 0, 0, 12, barH, 64.0F, 64.0F);

        int fill = Math.round(barH * Math.max(0.0F, Math.min(1.0F, warmth)));
        int color = warmth > 0.5F ? 0xFF9FD8FF : (warmth > 0.2F ? 0xFF7DA0B8 : 0xFF3D6E8A);
        gfx.fill(x + 3, y + 2 + (barH - 4 - fill), x + 9, y + 2 + (barH - 4), color);
        // frost sheen on the glass (the overlay half of the sheet, u=12)
        gfx.blit(TEX, x, y, 12, 0, 12, barH, 64.0F, 64.0F);
        // snowflake badge at the bottom of the tube
        gfx.blit(TEX, x - 4, y + barH - 14, 24, 0, 20, 20, 64.0F, 64.0F);

        if (ColdClientState.freezing) {
            gfx.drawString(mc.font, net.minecraft.network.chat.Component.translatable("snowyrails.hud.cold"),
                    x + 18, y + 4, 0xBFE9FF, false);
        }
        RenderSystem.disableBlend();
    }
}
