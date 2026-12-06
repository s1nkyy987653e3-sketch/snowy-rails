package com.snowyrails.registry;

import com.snowyrails.block.entity.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.RegistryObject;

public final class SRBlockEntities {
    private SRBlockEntities() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    public static final RegistryObject<BlockEntityType<GaugePanelBlockEntity>> GAUGE_PANEL =
            SRRegistry.BLOCK_ENTITIES.register("gauge_panel", () -> BlockEntityType.Builder
                    .of(GaugePanelBlockEntity::new, SRBlocks.GAUGE_PANEL.get()).build(null));

    public static final RegistryObject<BlockEntityType<LeversBlockEntity>> LEVERS =
            SRRegistry.BLOCK_ENTITIES.register("levers", () -> BlockEntityType.Builder
                    .of(LeversBlockEntity::new, SRBlocks.LEVERS.get()).build(null));

    public static final RegistryObject<BlockEntityType<EngineBlockEntity>> ENGINE =
            SRRegistry.BLOCK_ENTITIES.register("engine", () -> BlockEntityType.Builder
                    .of(EngineBlockEntity::new, SRBlocks.ENGINE_BLOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<SofaBlockEntity>> SOFA =
            SRRegistry.BLOCK_ENTITIES.register("sofa", () -> BlockEntityType.Builder
                    .of(SofaBlockEntity::new, SRBlocks.SOFA.get()).build(null));

    public static final RegistryObject<BlockEntityType<KitchenBlockEntity>> KITCHEN =
            SRRegistry.BLOCK_ENTITIES.register("kitchen", () -> BlockEntityType.Builder
                    .of(KitchenBlockEntity::new, SRBlocks.KITCHEN.get()).build(null));

    public static final RegistryObject<BlockEntityType<BedBlockEntity>> BED =
            SRRegistry.BLOCK_ENTITIES.register("bed", () -> BlockEntityType.Builder
                    .of(BedBlockEntity::new, SRBlocks.BED_BLOCK.get()).build(null));

    public static final RegistryObject<BlockEntityType<CargoBlockEntity>> CARGO =
            SRRegistry.BLOCK_ENTITIES.register("cargo", () -> BlockEntityType.Builder
                    .of(CargoBlockEntity::new, SRBlocks.CARGO.get()).build(null));
}
