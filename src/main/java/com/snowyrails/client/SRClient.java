package com.snowyrails.client;

import com.snowyrails.client.hud.ColdHud;
import com.snowyrails.config.SRConfig;
import com.snowyrails.client.hud.FrostOverlay;
import com.snowyrails.client.hud.SubtitleHud;
import com.snowyrails.client.render.*;
import com.snowyrails.registry.SRBlockEntities;
import com.snowyrails.registry.SREntities;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import com.snowyrails.train.TrainContraptionRenderer;

/** Client bootstrapping: renderers, overlays, camera. Registered from the mod bus. */
public final class SRClient {
    private SRClient() {}

    public static void clientSetup(final FMLClientSetupEvent event) {
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        event.enqueueWork(() -> {
            BlockEntityRenderers.register(SRBlockEntities.GAUGE_PANEL.get(), GaugePanelRenderer::new);
            BlockEntityRenderers.register(SRBlockEntities.LEVERS.get(), LeversRenderer::new);
            BlockEntityRenderers.register(SRBlockEntities.ENGINE.get(), EngineRenderer::new);
            BlockEntityRenderers.register(SRBlockEntities.SOFA.get(), SofaRenderer::new);
            BlockEntityRenderers.register(SRBlockEntities.KITCHEN.get(), KitchenRenderer::new);
            BlockEntityRenderers.register(SRBlockEntities.BED.get(), BedRenderer::new);
            BlockEntityRenderers.register(SRBlockEntities.CARGO.get(), CargoRenderer::new);
        });
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SREntities.TRAIN_CONTRAPTION.get(), TrainContraptionRenderer::new);
        event.registerEntityRenderer(SREntities.BLACK_CAT.get(), BlackCatRenderer::new);
        event.registerEntityRenderer(SREntities.RAIDER.get(), RaiderRenderer::new);
        event.registerEntityRenderer(SREntities.YETI.get(), YetiRenderer::new);
        event.registerEntityRenderer(SREntities.SURVIVOR.get(), SurvivorRenderer::new);
        event.registerEntityRenderer(SREntities.BOULDER.get(), BoulderRenderer::new);
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        com.snowyrails.client.model.EntityModels.register(event);
    }

    public static void registerOverlays(net.minecraftforge.client.event.RegisterGuiOverlaysEvent event) {
        event.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id(),
                "cold_hud", (gui, gfx, partialTick, width, height) ->
                        ColdHud.INSTANCE.render(gui, gfx, partialTick, width, height));
        event.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id(),
                "frost_vignette", (gui, gfx, partialTick, width, height) ->
                        FrostOverlay.INSTANCE.render(gui, gfx, partialTick, width, height));
        event.registerAbove(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id(),
                "subtitles", (gui, gfx, partialTick, width, height) ->
                        SubtitleHud.INSTANCE.render(gfx, width, height, partialTick));
        event.registerAboveAll("cutscene_black", (gui, gfx, partialTick, width, height) -> {
            if (com.snowyrails.cutscene.ClientCutsceneState.active()) {
                double fade = com.snowyrails.cutscene.ClientCutsceneState.fade;
                if (fade > 0.0D) {
                    gfx.fill(0, 0, width, height, (int) (Math.min(0.92D, fade) * 255.0D) << 24);
                }
                if (SRConfig.letterbox()) {
                    int bar = Math.max(12, height / 10);
                    gfx.fill(0, 0, width, bar, 0xFF000000);
                    gfx.fill(0, height - bar, width, height, 0xFF000000);
                }
            }
        });
    }

    /** Client tick + camera + overlays all live in one small event handler. */
    public static final class ClientEvents {
        @SubscribeEvent
        public void onClientTick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
            if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.level == null) {
                TrainClientState.reset();
                return;
            }
            TrainClientState.ensureEntityRadius(mc.level);
            var ent = TrainClientState.findEntity(mc.level);
            if (ent != null) {
                TrainClientHandler.carryStandingPlayers(mc, ent);
                TrainClientHandler.containInTrain(mc, ent);
            }
            if (com.snowyrails.cutscene.ClientCutsceneState.active()) {
                com.snowyrails.cutscene.ClientCutsceneState.ticks++;
                int d = com.snowyrails.cutscene.ClientCutsceneState.duration;
                int t = com.snowyrails.cutscene.ClientCutsceneState.ticks;
                if (t >= d) {
                    int finished = com.snowyrails.cutscene.ClientCutsceneState.id;
                    com.snowyrails.cutscene.ClientCutsceneState.clear();
                    com.snowyrails.network.SRNetwork.CHANNEL.sendToServer(
                            new com.snowyrails.network.CutsceneDonePacket(finished));
                } else {
                    com.snowyrails.cutscene.ClientCutsceneState.fade = t > d * 0.75D ? (t - d * 0.75D) / (d * 0.25D) : 0.0D;
                }
            }
            SubtitleHud.tick();
        }

        @SubscribeEvent
        public void onCameraSetup(net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles event) {
            if (!com.snowyrails.cutscene.ClientCutsceneState.active()) return;
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null) return;
            int bx = (int) com.snowyrails.cutscene.ClientCutsceneState.trainX;
            int by = com.snowyrails.config.SRConfig.trainBaseY();
            int bz = com.snowyrails.config.SRConfig.trainZ();
            var eye = com.snowyrails.cutscene.ClientCutsceneState.camera(bx, by, bz);
            var target = com.snowyrails.cutscene.ClientCutsceneState.lookTarget(bx, by, bz);
            float[] rot = com.snowyrails.cutscene.CatmullRom.lookAt(eye, target);
            event.setYaw(rot[0]);
            event.setPitch(rot[1]);
        }

        @SubscribeEvent
        public void onInput(net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered event) {
            // right click on the moving train: raytrace the virtual panels and send the panel id
            if (!event.isAttack() && event.isUseItem()) {
                var mc = net.minecraft.client.Minecraft.getInstance();
                if (mc.player == null || mc.level == null) return;
                var ent = TrainClientState.findEntity(mc.level);
                if (ent == null) return;
                int panel = com.snowyrails.train.TrainPanelPicker.pick(mc, ent);
                if (panel >= 0) {
                    float value = panel == com.snowyrails.train.TrainInteraction.PANEL_THROTTLE
                            ? throttleValue(mc.player)
                            : panel == com.snowyrails.train.TrainInteraction.PANEL_BRAKE
                              ? throttleValue(mc.player) : 0.0F;
                    com.snowyrails.network.SRNetwork.CHANNEL.sendToServer(
                            new com.snowyrails.network.TrainInteractPacket(panel, value));
                    event.setCanceled(true);
                }
            }
        }

        private static float throttleValue(net.minecraft.client.player.LocalPlayer p) {
            // right click = up one notch, sneak + right click = down one notch
            return p.isShiftKeyDown() ? -1.0F : 1.0F;
        }

        /**
         * Camera POSITION for the cutscenes. 1.20.1 Forge has no position hook for the camera:
         * the only client-side way to move it is to push the render space around by the delta
         * between the eye we want and the eye the camera actually has, for the whole frame.
         * The yaw / pitch come from {@link #onCameraSetup(ComputeCameraAngles)}.
         */
        @SubscribeEvent
        public void onRenderStage(net.minecraftforge.client.event.RenderLevelStageEvent event) {
            if (event.getStage() != net.minecraftforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) return;
            if (!com.snowyrails.cutscene.ClientCutsceneState.active()) return;
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null) return;
            int bx = (int) com.snowyrails.cutscene.ClientCutsceneState.trainX;
            int by = SRConfig.trainBaseY();
            int bz = SRConfig.trainZ();
            var want = com.snowyrails.cutscene.ClientCutsceneState.camera(bx, by, bz);
            var have = event.getCamera().getPosition();
            event.getPoseStack().translate(have.x - want.x, have.y - want.y, have.z - want.z);
        }
    }
}
