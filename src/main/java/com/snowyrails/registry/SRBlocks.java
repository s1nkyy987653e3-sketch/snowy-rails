package com.snowyrails.registry;

import com.snowyrails.block.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.RegistryObject;

public final class SRBlocks {
    private SRBlocks() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    public static final RegistryObject<Block> STEEL_PLATE = SRRegistry.BLOCKS.register("steel_plate",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY)
                    .strength(6.0F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> SNOW_CUT_STEEL = SRRegistry.BLOCKS.register("snow_cut_steel",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(6.0F, 12.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> FROSTED_GLASS = SRRegistry.BLOCKS.register("frosted_glass",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.ICE)
                    .strength(0.6F).sound(SoundType.GLASS).noOcclusion()));

    public static final RegistryObject<Block> TRAIN_WALL = SRRegistry.BLOCKS.register("train_wall",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(5.0F, 8.0F).sound(SoundType.WOOD).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> TRAIN_FLOOR = SRRegistry.BLOCKS.register("train_floor",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(6.0F, 8.0F).sound(SoundType.WOOD).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> TRAIN_ROOF = SRRegistry.BLOCKS.register("train_roof",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(7.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    /** The coal / wear gauge pair seen from the first photo. */
    public static final RegistryObject<Block> GAUGE_PANEL = SRRegistry.BLOCKS.register("gauge_panel",
            () -> new GaugePanelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN)
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<LeversBlock> LEVERS = SRRegistry.BLOCKS.register("levers",
            () -> new LeversBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(4.0F).sound(SoundType.WOOD).noOcclusion()));

    public static final RegistryObject<Block> ENGINE_BLOCK = SRRegistry.BLOCKS.register("engine_block",
            () -> new EngineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(8.0F, 20.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Block> SOFA = SRRegistry.BLOCKS.register("sofa",
            () -> new SofaBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(3.0F).sound(SoundType.WOOL).noOcclusion()));

    public static final RegistryObject<Block> KITCHEN = SRRegistry.BLOCKS.register("kitchen",
            () -> new KitchenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(3.5F).sound(SoundType.WOOD).noOcclusion()));

    public static final RegistryObject<Block> BED_BLOCK = SRRegistry.BLOCKS.register("bed_block",
            () -> new BedBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOL)
                    .strength(1.0F).sound(SoundType.WOOD).noOcclusion()));

    public static final RegistryObject<CargoBlock> CARGO = SRRegistry.BLOCKS.register("cargo",
            () -> new CargoBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(12.0F, 1200.0F).sound(SoundType.METAL).lightLevel(s -> 11).noOcclusion()));

    public static final RegistryObject<Block> DEPOT_PLANK = SRRegistry.BLOCKS.register("depot_plank",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(4.0F).sound(SoundType.WOOD)));

    public static final RegistryObject<Block> DEPOT_BEAM = SRRegistry.BLOCKS.register("depot_beam",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(4.0F).sound(SoundType.WOOD)));

    public static final RegistryObject<Block> DEPOT_ROOF = SRRegistry.BLOCKS.register("depot_roof",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD)
                    .strength(4.0F).sound(SoundType.WOOD)));
}
