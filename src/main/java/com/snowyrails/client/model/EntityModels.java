package com.snowyrails.client.model;

import com.snowyrails.SnowyRails;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.EntityRenderersEvent;

/**
 * Layer locations. The models are procedural (no .json, no GeckoLib): the "definition" only
 * exists so the renderers share one identity and the eye height / shadow are consistent.
 */
public final class EntityModels {
    public static final ModelLayerLocation BLACK_CAT = layer("black_cat");
    public static final ModelLayerLocation RAIDER = layer("raider");
    public static final ModelLayerLocation YETI = layer("yeti");
    public static final ModelLayerLocation SURVIVOR = layer("survivor");
    public static final ModelLayerLocation BOULDER = layer("boulder");

    private EntityModels() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(SnowyRails.MOD_ID, name), "main");
    }

    public static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        // procedural models: nothing to bake, kept for the layer contract
    }
}
