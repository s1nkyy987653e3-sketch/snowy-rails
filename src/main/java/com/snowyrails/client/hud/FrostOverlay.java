package com.snowyrails.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.snowyrails.client.ColdClientState;
import com.snowyrails.config.SRConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Photo 6 as a screen effect: the frost creeps in from the edges (top / bottom / sides),
 * drawn with ADD blending and alpha 0..1 driven by the warmth value.
 */
public class FrostOverlay implements IGuiOverlay {
    public static final FrostOverlay INSTANCE = new FrostOverlay();
    public static final ResourceLocation VIGNETTE = new ResourceLocation("snowyrails", "textures/gui/frost_vignette.png");

    @Override
    public void render(net.minecraftforge.client.gui.overlay.ForgeGui gui, GuiGraphics gfx, float partialTick,
                       int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        float frost = ColdClientState.frost01(partialTick) * (float) SRConfig.vignetteStrength();
        if (frost <= 0.02F) return;

        RenderSystem.enableBlend();
        RenderSystem.blendFunc(net.minecraft.client.renderer.GlStateManager.SourceFactor.SRC_ALPHA,
                net.minecraft.client.renderer.GlStateManager.DestFactor.ONE);      // ADD
        gfx.setColor(0.72F, 0.88F, 1.0F, Math.min(1.0F, frost));
        gfx.blit(VIGNETTE, 0, 0, 0, 0, width, height, width, height);
        gfx.setColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }
}
