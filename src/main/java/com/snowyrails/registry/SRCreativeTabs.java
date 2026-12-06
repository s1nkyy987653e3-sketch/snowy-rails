package com.snowyrails.registry;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

public final class SRCreativeTabs {
    private SRCreativeTabs() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    public static final RegistryObject<CreativeModeTab> MAIN = SRRegistry.TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.snowyrails.main"))
            .icon(() -> new ItemStack(SRItems.PISTOL.get()))
            .displayItems((params, out) -> {
                out.accept(new ItemStack(SRBlocks.CARGO.get()));
                out.accept(new ItemStack(SRBlocks.ENGINE_BLOCK.get()));
                out.accept(new ItemStack(SRBlocks.LEVERS.get()));
                out.accept(new ItemStack(SRBlocks.GAUGE_PANEL.get()));
                out.accept(new ItemStack(SRBlocks.SOFA.get()));
                out.accept(new ItemStack(SRBlocks.KITCHEN.get()));
                out.accept(new ItemStack(SRBlocks.BED_BLOCK.get()));
                out.accept(new ItemStack(SRBlocks.STEEL_PLATE.get()));
                out.accept(new ItemStack(SRBlocks.SNOW_CUT_STEEL.get()));
                out.accept(new ItemStack(SRBlocks.TRAIN_WALL.get()));
                out.accept(new ItemStack(SRBlocks.TRAIN_FLOOR.get()));
                out.accept(new ItemStack(SRBlocks.TRAIN_ROOF.get()));
                out.accept(new ItemStack(SRBlocks.FROSTED_GLASS.get()));
                out.accept(new ItemStack(SRBlocks.DEPOT_PLANK.get()));
                out.accept(new ItemStack(SRBlocks.DEPOT_BEAM.get()));
                out.accept(new ItemStack(SRBlocks.DEPOT_ROOF.get()));
                out.accept(new ItemStack(SRItems.GUIDE.get()));
                out.accept(new ItemStack(SRItems.PISTOL.get()));
                out.accept(new ItemStack(SRItems.RIFLE.get()));
                out.accept(new ItemStack(SRItems.AMMO.get()));
                out.accept(new ItemStack(SRItems.MEDKIT.get()));
                out.accept(new ItemStack(SRItems.CANNED_BEEF.get()));
                out.accept(new ItemStack(SRItems.CANNED_SPRATS.get()));
                for (var it : new Object[]{SRItems.CLOTH_T1_HELMET, SRItems.CLOTH_T1_CHEST, SRItems.CLOTH_T1_LEGS, SRItems.CLOTH_T1_BOOTS,
                        SRItems.CLOTH_T2_HELMET, SRItems.CLOTH_T2_CHEST, SRItems.CLOTH_T2_LEGS, SRItems.CLOTH_T2_BOOTS,
                        SRItems.CLOTH_T3_HELMET, SRItems.CLOTH_T3_CHEST, SRItems.CLOTH_T3_LEGS, SRItems.CLOTH_T3_BOOTS}) {
                    out.accept(new ItemStack(((net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item>) it).get()));
                }
            }).build());
}
