package com.snowyrails.registry;

import com.snowyrails.item.*;
import net.minecraft.world.item.*;
import net.minecraftforge.registries.RegistryObject;

public final class SRItems {
    private SRItems() {}

    /** Forces class initialisation so every static registry entry exists before the RegisterEvent fires. */
    public static void bootstrap() {}

    public static final RegistryObject<Item> PISTOL = SRRegistry.ITEMS.register("pistol", PistolItem::new);
    public static final RegistryObject<Item> RIFLE = SRRegistry.ITEMS.register("rifle", RifleItem::new);
    /** Stack size is a fixed 16: item properties are built before the config is loaded. */
    public static final RegistryObject<Item> AMMO = SRRegistry.ITEMS.register("ammo",
            () -> new Item(new Item.Properties().stacksTo(16)));
    /** The starting item: the run manual (also the mod's "how to play" screen). */
    public static final RegistryObject<Item> GUIDE = SRRegistry.ITEMS.register("guide_book",
            () -> new com.snowyrails.item.GuideBook(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> MEDKIT = SRRegistry.ITEMS.register("medkit", MedkitItem::new);
    public static final RegistryObject<Item> CANNED_BEEF = SRRegistry.ITEMS.register("canned_beef",
            () -> new CannedFoodItem(6, 0.7F));
    public static final RegistryObject<Item> CANNED_SPRATS = SRRegistry.ITEMS.register("canned_sprats",
            () -> new CannedFoodItem(4, 0.9F));

    public static final RegistryObject<Item> CLOTH_T1_HELMET = SRRegistry.ITEMS.register("cloth_t1_helmet", () -> new ArmorItem(SRArmorMaterials.T1, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T1_CHEST = SRRegistry.ITEMS.register("cloth_t1_chest", () -> new ArmorItem(SRArmorMaterials.T1, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T1_LEGS = SRRegistry.ITEMS.register("cloth_t1_legs", () -> new ArmorItem(SRArmorMaterials.T1, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T1_BOOTS = SRRegistry.ITEMS.register("cloth_t1_boots", () -> new ArmorItem(SRArmorMaterials.T1, ArmorItem.Type.BOOTS, new Item.Properties()));

    public static final RegistryObject<Item> CLOTH_T2_HELMET = SRRegistry.ITEMS.register("cloth_t2_helmet", () -> new ArmorItem(SRArmorMaterials.T2, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T2_CHEST = SRRegistry.ITEMS.register("cloth_t2_chest", () -> new ArmorItem(SRArmorMaterials.T2, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T2_LEGS = SRRegistry.ITEMS.register("cloth_t2_legs", () -> new ArmorItem(SRArmorMaterials.T2, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T2_BOOTS = SRRegistry.ITEMS.register("cloth_t2_boots", () -> new ArmorItem(SRArmorMaterials.T2, ArmorItem.Type.BOOTS, new Item.Properties()));

    public static final RegistryObject<Item> CLOTH_T3_HELMET = SRRegistry.ITEMS.register("cloth_t3_helmet", () -> new ArmorItem(SRArmorMaterials.T3, ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T3_CHEST = SRRegistry.ITEMS.register("cloth_t3_chest", () -> new ArmorItem(SRArmorMaterials.T3, ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T3_LEGS = SRRegistry.ITEMS.register("cloth_t3_legs", () -> new ArmorItem(SRArmorMaterials.T3, ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> CLOTH_T3_BOOTS = SRRegistry.ITEMS.register("cloth_t3_boots", () -> new ArmorItem(SRArmorMaterials.T3, ArmorItem.Type.BOOTS, new Item.Properties()));

    // ------------------------------------------------------------------ block items
    @SuppressWarnings("unchecked")
    private static RegistryObject<BlockItem> fromBlock(RegistryObject<? extends net.minecraft.world.level.block.Block> b, String id) {
        return SRRegistry.ITEMS.register(id, () -> new BlockItem(b.get(), new Item.Properties()));
    }

    public static final RegistryObject<BlockItem> STEEL_PLATE = fromBlock(SRBlocks.STEEL_PLATE, "steel_plate");
    public static final RegistryObject<BlockItem> SNOW_CUT_STEEL = fromBlock(SRBlocks.SNOW_CUT_STEEL, "snow_cut_steel");
    public static final RegistryObject<BlockItem> TRAIN_WALL = fromBlock(SRBlocks.TRAIN_WALL, "train_wall");
    public static final RegistryObject<BlockItem> TRAIN_FLOOR = fromBlock(SRBlocks.TRAIN_FLOOR, "train_floor");
    public static final RegistryObject<BlockItem> TRAIN_ROOF = fromBlock(SRBlocks.TRAIN_ROOF, "train_roof");
    public static final RegistryObject<BlockItem> FROSTED_GLASS = fromBlock(SRBlocks.FROSTED_GLASS, "frosted_glass");
    public static final RegistryObject<BlockItem> GAUGE_PANEL = fromBlock(SRBlocks.GAUGE_PANEL, "gauge_panel");
    public static final RegistryObject<BlockItem> LEVERS = fromBlock(SRBlocks.LEVERS, "levers");
    public static final RegistryObject<BlockItem> ENGINE_BLOCK = fromBlock(SRBlocks.ENGINE_BLOCK, "engine_block");
    public static final RegistryObject<BlockItem> SOFA = fromBlock(SRBlocks.SOFA, "sofa");
    public static final RegistryObject<BlockItem> KITCHEN = fromBlock(SRBlocks.KITCHEN, "kitchen");
    public static final RegistryObject<BlockItem> BED_BLOCK = fromBlock(SRBlocks.BED_BLOCK, "bed_block");
    public static final RegistryObject<BlockItem> CARGO = fromBlock(SRBlocks.CARGO, "cargo");
    public static final RegistryObject<BlockItem> DEPOT_PLANK = fromBlock(SRBlocks.DEPOT_PLANK, "depot_plank");
    public static final RegistryObject<BlockItem> DEPOT_BEAM = fromBlock(SRBlocks.DEPOT_BEAM, "depot_beam");
    public static final RegistryObject<BlockItem> DEPOT_ROOF = fromBlock(SRBlocks.DEPOT_ROOF, "depot_roof");
}
