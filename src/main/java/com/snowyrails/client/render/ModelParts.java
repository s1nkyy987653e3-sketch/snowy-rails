package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Minimal box renderer. Every custom 3D part of the mod (gauges, levers, engine, sofa,
 * kitchen, cargo, bed, guns, armour pieces, cat, raiders, yeti, survivors) is built from
 * these oriented cubes - no GeckoLib, no external model pipeline, everything procedural.
 *
 * The renderer works with a "pixel" unit: 16 px = 1 block, the same as BlockBench.
 */
public final class ModelParts {
    private ModelParts() {}

    public static final ResourceLocation BLOCK_ATLAS = TextureAtlas.LOCATION_BLOCKS;
    public static final ResourceLocation GUI_ATLAS = new ResourceLocation("snowyrails", "textures/gui/gui_atlas.png");

    /** Lit-by-lightmap sprite taken from the block atlas (vanilla textures), so we never need a custom atlas for cubes. */
    public static TextureAtlasSprite sprite(String blockTexturePath) {
        var atlas = Minecraft.getInstance().getTextureAtlas(BLOCK_ATLAS);
        return atlas.apply(new ResourceLocation(blockTexturePath));
    }

    /**
     * One axis aligned box in pixel units, positioned at (x0,y0,z0) with size (w,h,d).
     * UVs are taken from a vanilla sprite so the piece has real material grain.
     */
    public static void box(PoseStack pose, VertexConsumer vc, TextureAtlasSprite sprite,
                           float x0, float y0, float z0, float w, float h, float d,
                           int light, int overlay, float r, float g, float b, float a) {
        float x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        Matrix4f m = pose.last().pose();
        Matrix3f nrm = pose.last().normal();
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();

        // +Z (front)
        quad(vc, m, nrm, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, u0, v1, u1, v0, 0, 0, 1, light, overlay, r, g, b, a);
        // -Z (back)
        quad(vc, m, nrm, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, u1, v1, u0, v0, 0, 0, -1, light, overlay, r, g, b, a);
        // +X (right)
        quad(vc, m, nrm, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, u0, v1, u1, v0, 1, 0, 0, light, overlay, r, g, b, a);
        // -X (left)
        quad(vc, m, nrm, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u0, v1, u1, v0, -1, 0, 0, light, overlay, r, g, b, a);
        // +Y (top)
        quad(vc, m, nrm, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, u0, v1, u1, v0, 0, 1, 0, light, overlay, r, g, b, a);
        // -Y (bottom)
        quad(vc, m, nrm, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, u0, v0, u1, v1, 0, -1, 0, light, overlay, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nrm,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz,
                             float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz, int light, int overlay,
                             float r, float g, float b, float a) {
        vc.vertex(m, ax, ay, az).color(r, g, b, a).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(nrm, nx, ny, nz).endVertex();
        vc.vertex(m, bx, by, bz).color(r, g, b, a).uv(u1, v0).overlayCoords(overlay).uv2(light).normal(nrm, nx, ny, nz).endVertex();
        vc.vertex(m, cx, cy, cz).color(r, g, b, a).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(nrm, nx, ny, nz).endVertex();
        vc.vertex(m, dx, dy, dz).color(r, g, b, a).uv(u0, v1).overlayCoords(overlay).uv2(light).normal(nrm, nx, ny, nz).endVertex();
    }

    /** Full bright lightmap: emissive parts (gauge glass, AURORA pulse, lanterns). */
    public static int glow(int packedLight) {
        return LightTexture.pack(15, 15);
    }

    public static int overlay() {
        return OverlayTexture.NO_OVERLAY;
    }

    /** A thin brass ring approximated with 4 bars (used by both dials). */
    public static void ring(PoseStack pose, VertexConsumer vc, TextureAtlasSprite sprite,
                            float cx, float cy, float z, float radius, float thickness, int light,
                            float r, float g, float b, float a) {
        box(pose, vc, sprite, cx - radius, cy - radius, z, radius * 2, thickness, 0.5F, light, overlay(), r, g, b, a);
        box(pose, vc, sprite, cx - radius, cy + radius - thickness, z, radius * 2, thickness, 0.5F, light, overlay(), r, g, b, a);
        box(pose, vc, sprite, cx - radius, cy - radius, z, thickness, radius * 2, 0.5F, light, overlay(), r, g, b, a);
        box(pose, vc, sprite, cx + radius - thickness, cy - radius, z, thickness, radius * 2, 0.5F, light, overlay(), r, g, b, a);
    }

    /** Needle: rotated around Z, pivoted at its base. */
    public static void needle(PoseStack pose, VertexConsumer vc, TextureAtlasSprite sprite,
                              float px, float py, float pz, float length, float width, double angleRad,
                              int light, float r, float g, float b, float a) {
        pose.pushPose();
        pose.translate(px, py, pz);
        pose.mulPose(com.mojang.math.Axis.ZP.rotation((float) -angleRad));
        box(pose, vc, sprite, -width * 0.5F, 0, 0, width, length, 0.6F, light, overlay(), r, g, b, a);
        pose.popPose();
    }

    public static float deg(float f) {
        return f * Mth.DEG_TO_RAD;
    }
}
